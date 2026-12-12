package com.redsaludandina.shared.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.EncryptionMethod;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWEAlgorithm;
import com.nimbusds.jose.JWEHeader;
import com.nimbusds.jose.JWEObject;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.Payload;
import com.nimbusds.jose.crypto.RSADecrypter;
import com.nimbusds.jose.crypto.RSAEncrypter;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.text.ParseException;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * JWT anidado (RFC 7519 §5.2, RFC 7516): se firma con RS256 y luego se cifra con RSA-OAEP-256 y
 * A256GCM. La clave pública se imprime; la privada no sale de la prueba. Cognito, en producción,
 * sigue emitiendo un JWS que el resource server verifica con su JWKS.
 *
 * Qué demuestra esta prueba (JWT, firma y cifrado):
 * - Firma JWS RS256 con una clave RSA de 2048 bits (como Cognito). Los claims imitan un access token de
 *   Cognito: iss, sub, exp, iat, jti, token_use=access, client_id, scope, username.
 * - Cifrado JWE: el JWS se mete como payload de un JWE con RSA-OAEP-256 (cifra la clave de contenido) y
 *   A256GCM (cifra el contenido, con autenticación). Resultado: 5 partes separadas por punto, y el {@code
 *   sub} no se ve en claro.
 * - Verificación: descifrar con la clave privada de cifrado y validar la firma con {@code NimbusJwtDecoder}
 *   (el mismo decodificador que usa Spring Security en SecurityConfiguration).
 * - Seguridad: un token cifrado para otra clave o firmado por otra clave se rechaza; solo se aceptan los
 *   algoritmos esperados (evita ataques de "alg confusion").
 * - Integración: {@code AuthenticatedUserResolver} obtiene el usuario desde el JWT verificado.
 */
class JwtVerificationTest {

    private static final String ISSUER = "https://cognito-idp.us-east-1.amazonaws.com/local-pool";

    private static final String CLIENT_ID = "redsalud-local";

    /**
     * En Cognito el {@code sub} es un UUID del pool; el id de identity viaja en {@code username}.
     */
    private static final String SUBJECT = "6f1c2d3e-0000-4000-8000-000000000001";

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void anEncryptedTokenHidesTheSubjectUntilItIsDecrypted() throws Exception {
        RSAKey signing = signingKey();
        RSAKey encryption = encryptionKey();
        String token = encrypt(sign(signing, "med-1", Instant.now().plusSeconds(300)), encryption);
        System.out.println("JWE: " + token);
        System.out.println("PUBLIC_SIG: " + signing.toPublicJWK().toJSONString());
        System.out.println("PUBLIC_ENC: " + encryption.toPublicJWK().toJSONString());

        assertThat(token.split("\\.")).hasSize(5);
        assertThat(token).doesNotContain("med-1");
        assertThat(signing.toPublicJWK().isPrivate()).isFalse();
        assertThat(encryption.toPublicJWK().isPrivate()).isFalse();
        Jwt jwt = verify(token, encryption, signing);

        assertThat(jwt.getSubject()).isEqualTo(SUBJECT);
        assertThat(jwt.getClaimAsString("username")).isEqualTo("med-1");
        assertThat(jwt.getIssuer()).hasToString(ISSUER);
        assertThat(jwt.getClaimAsString("token_use")).isEqualTo("access");
    }

    @Test
    void aTokenEncryptedForAnotherKeyIsRejected() throws Exception {
        String token = encrypt(sign(signingKey(), "med-1", Instant.now().plusSeconds(300)), encryptionKey());

        assertThatThrownBy(() -> decrypt(token, encryptionKey())).isInstanceOf(JOSEException.class);
    }

    @Test
    void aDecryptedTokenSignedByAnotherKeyIsRejected() throws Exception {
        RSAKey encryption = encryptionKey();
        String token = encrypt(sign(signingKey(), "med-1", Instant.now().plusSeconds(300)), encryption);
        SignedJWT signed = decrypt(token, encryption);

        assertThatThrownBy(() -> decoder(signingKey()).decode(signed.serialize())).isInstanceOf(JwtException.class);
    }

    @Test
    void theResolverReadsTheUsernameFromTheVerifiedJwt() throws Exception {
        RSAKey signing = signingKey();
        RSAKey encryption = encryptionKey();
        Jwt jwt = verify(encrypt(sign(signing, "med-1", Instant.now().plusSeconds(300)), encryption), encryption, signing);
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        AuthenticatedUserResolver resolver = new AuthenticatedUserResolver(false);

        Object userId = resolver.resolveArgument(userParameter(), null, null, null);

        assertThat(userId).isEqualTo("med-1");
    }

    /**
     * Paso completo: JWE → descifrar → JWS firmado → verificar firma y claims con NimbusJwtDecoder.
     */
    private static Jwt verify(String token, RSAKey encryption, RSAKey signing) throws Exception {
        return decoder(signing).decode(decrypt(token, encryption).serialize());
    }

    private static RSAKey signingKey() throws JOSEException {
        return new RSAKeyGenerator(2048).keyID("sig-key").keyUse(KeyUse.SIGNATURE).algorithm(JWSAlgorithm.RS256).generate();
    }

    private static RSAKey encryptionKey() throws JOSEException {
        return new RSAKeyGenerator(2048)
                .keyID("enc-key")
                .keyUse(KeyUse.ENCRYPTION)
                .algorithm(JWEAlgorithm.RSA_OAEP_256)
                .generate();
    }

    private static NimbusJwtDecoder decoder(RSAKey key) throws JOSEException {
        return NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build();
    }

    /**
     * Firma los claims con la clave privada RSA (RS256). Equivale a lo que hace Cognito al emitir.
     */
    private static SignedJWT sign(RSAKey key, String username, Instant expiresAt) throws JOSEException {
        SignedJWT jwt = new SignedJWT(header(key), claims(username, expiresAt));
        jwt.sign(new RSASSASigner(key));
        return jwt;
    }

    /**
     * JWT anidado: el JWS completo es el contenido del JWE (cty=JWT), cifrado con la clave pública.
     */
    private static String encrypt(SignedJWT signed, RSAKey key) throws JOSEException {
        JWEObject jwe = new JWEObject(encryptionHeader(key), new Payload(signed));
        jwe.encrypt(new RSAEncrypter(key.toRSAPublicKey()));
        return jwe.serialize();
    }

    /**
     * Descifra con la clave privada; antes valida la cabecera para aceptar solo RSA-OAEP-256/A256GCM.
     */
    private static SignedJWT decrypt(String token, RSAKey key) throws JOSEException, ParseException {
        JWEObject jwe = JWEObject.parse(token);
        requireSupported(jwe.getHeader());
        jwe.decrypt(new RSADecrypter(key));
        return requireSigned(jwe.getPayload().toSignedJWT());
    }

    private static void requireSupported(JWEHeader header) throws JOSEException {
        boolean supported = JWEAlgorithm.RSA_OAEP_256.equals(header.getAlgorithm())
                && EncryptionMethod.A256GCM.equals(header.getEncryptionMethod())
                && "JWT".equals(header.getContentType());
        if (!supported) {
            throw new JOSEException("Algoritmo de cifrado no permitido");
        }
    }

    private static SignedJWT requireSigned(SignedJWT signed) throws JOSEException {
        if (signed == null || !JWSAlgorithm.RS256.equals(signed.getHeader().getAlgorithm())) {
            throw new JOSEException("El contenido cifrado no es un JWT firmado con RS256");
        }
        return signed;
    }

    private static JWSHeader header(RSAKey key) {
        return new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build();
    }

    private static JWEHeader encryptionHeader(RSAKey key) {
        return new JWEHeader.Builder(JWEAlgorithm.RSA_OAEP_256, EncryptionMethod.A256GCM)
                .contentType("JWT")
                .keyID(key.getKeyID())
                .build();
    }

    /**
     * Claims con la forma de un access token de Cognito (token_use=access, client_id, scope).
     */
    private static JWTClaimsSet claims(String username, Instant expiresAt) {
        Instant issuedAt = expiresAt.minusSeconds(300);
        return new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .subject(SUBJECT)
                .jwtID(UUID.randomUUID().toString())
                .issueTime(Date.from(issuedAt))
                .expirationTime(Date.from(expiresAt))
                .claim("auth_time", issuedAt.getEpochSecond())
                .claim("token_use", "access")
                .claim("client_id", CLIENT_ID)
                .claim("scope", "openid")
                .claim("username", username)
                .build();
    }

    private static MethodParameter userParameter() throws NoSuchMethodException {
        return new MethodParameter(Probe.class.getDeclaredMethod("endpoint", String.class), 0);
    }

    private static final class Probe {
        @SuppressWarnings("unused")
        void endpoint(@AuthenticatedUser String userId) {
        }
    }
}
