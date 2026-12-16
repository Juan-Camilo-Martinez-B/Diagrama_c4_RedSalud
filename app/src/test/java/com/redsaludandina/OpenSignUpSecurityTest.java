package com.redsaludandina;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.Filter;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.NotAuthorizedException;

/**
 * Con el registro abierto, tener un token del pool ya no basta: sin grupo no se entra, ni siquiera con el
 * nombre de un médico que exista en identity.
 */
@SpringBootTest(properties = {
        "redsalud.security.cognito=true",
        "redsalud.security.cognito-client-id=client",
        "redsalud.security.cognito-user-pool=pool",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://example.test/pool",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=https://example.test/pool/jwks.json",
        "spring.datasource.url=jdbc:h2:mem:open-sign-up;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("local")
class OpenSignUpSecurityTest {

    private static final String ACCESS_CHECK = """
            {"userId": "med-1", "resource": "EPISODE", "patientId": "pac-1", "centerId": "centro-a"}
            """;

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private JwtDecoder decoder;

    @MockitoBean
    private CognitoIdentityProviderClient cognito;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
    }

    @Test
    void aTokenWithoutGroupsEntersNowhere() throws Exception {
        when(decoder.decode(anyString())).thenReturn(token(List.of()));

        mvc.perform(post("/api/access-checks").header("Authorization", "Bearer t")
                .contentType(MediaType.APPLICATION_JSON).content(ACCESS_CHECK)).andExpect(status().isForbidden());
    }

    @Test
    void aTokenWithAGroupIsAccepted() throws Exception {
        when(decoder.decode(anyString())).thenReturn(token(List.of("medicos-rurales")));

        mvc.perform(post("/api/access-checks").header("Authorization", "Bearer t")
                .contentType(MediaType.APPLICATION_JSON).content(ACCESS_CHECK)).andExpect(status().isNoContent());
    }

    @Test
    @SuppressWarnings("unchecked")
    void accountsArePublicEvenWithAnExpiredTokenAndTheRestIsNot() throws Exception {
        when(decoder.decode(anyString())).thenThrow(new BadJwtException("vencido"));
        when(cognito.initiateAuth(any(Consumer.class))).thenThrow(NotAuthorizedException.builder().build());

        mvc.perform(post("/auth/logout").header("Authorization", "Bearer vencido")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"refreshToken\": \"r\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"user\": \"med-1\", \"password\": \"mala\"}")).andExpect(status().isUnauthorized());
        mvc.perform(get("/scheduling/slots?specialistId=esp-1")).andExpect(status().isUnauthorized());
    }

    private static Jwt token(List<String> groups) {
        return Jwt.withTokenValue("t").header("alg", "RS256").subject("uuid").claim("username", "med-1")
                .claim("cognito:groups", groups).build();
    }
}
