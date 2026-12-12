package com.redsaludandina.shared.infrastructure.web;

import java.util.Optional;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * Resuelve {@link AuthenticatedUser}: el claim {@code username} del access token de Cognito o, solo si se
 * permite (perfil local), el encabezado {@link Headers#USER}.
 *
 * Por qué {@code username} y no {@code sub}: en Cognito {@code sub} es un UUID que genera el pool, mientras
 * que identity guarda a cada usuario con su id (med-1, esp-1...). El username de Cognito es ese mismo id
 * (lo garantiza el aprovisionador), así el token se relaciona con identity sin tablas de correspondencia.
 *
 * JWT / Cognito: con {@code redsalud.security.cognito=true} Spring Security (resource server OAuth2) ya
 * validó la firma del token contra el JWKS de Cognito, el emisor ({@code issuer-uri}) y la expiración antes
 * de llegar aquí; este resolver solo toma el claim {@code username}. El encabezado X-User-Id se ignora en ese
 * modo (acceptLocalHeader=false), así nadie puede suplantar a otro usuario. Probado en {@code
 * JwtVerificationTest#theResolverReadsTheUsernameFromTheVerifiedJwt}.
 */
public final class AuthenticatedUserResolver implements HandlerMethodArgumentResolver {

    static final String USERNAME_CLAIM = "username";

    private final boolean acceptLocalHeader;

    public AuthenticatedUserResolver(boolean acceptLocalHeader) {
        this.acceptLocalHeader = acceptLocalHeader;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(AuthenticatedUser.class) && parameter.getParameterType() == String.class;
    }

    /**
     * Orden de búsqueda: primero el JWT verificado; si no hay y el modo local lo permite, el encabezado.
     * Sin ninguno → UnauthenticatedException → HTTP 401.
     */
    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer model, NativeWebRequest request,
                                  WebDataBinderFactory binderFactory) {
        return fromJwt().or(() -> fromLocalHeader(request)).orElseThrow(UnauthenticatedException::new);
    }

    /**
     * Lee el {@code username} del JwtAuthenticationToken que dejó el filtro BearerTokenAuthenticationFilter.
     */
    private static Optional<String> fromJwt() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication instanceof JwtAuthenticationToken token
                ? Optional.ofNullable(token.getToken().getClaimAsString(USERNAME_CLAIM)).filter(user -> !user.isBlank())
                : Optional.empty();
    }

    private Optional<String> fromLocalHeader(NativeWebRequest request) {
        return acceptLocalHeader
                ? Optional.ofNullable(request.getHeader(Headers.USER)).map(String::strip).filter(user -> !user.isEmpty())
                : Optional.empty();
    }
}
