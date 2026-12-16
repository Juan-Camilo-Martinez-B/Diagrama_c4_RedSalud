package com.redsaludandina.identity.internal.infrastructure.accounts;

import com.redsaludandina.identity.internal.application.InvalidCodeException;
import com.redsaludandina.identity.internal.application.InvalidCredentialsException;
import com.redsaludandina.identity.internal.application.port.CredentialStore;
import com.redsaludandina.identity.internal.application.port.SessionIssuer;
import com.redsaludandina.identity.internal.application.query.SessionView;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cuentas en memoria para el perfil local, donde no hay Cognito ni correo. El código siempre es
 * {@link #CODE} y los tokens son de adorno: en local la API no los exige y el usuario llega en X-User-Id.
 *
 * Solo se crea con {@code redsalud.security.cognito=false} (IdentityConfiguration).
 */
public final class LocalAccounts implements CredentialStore, SessionIssuer {

    public static final String CODE = "000000";
    private static final int EXPIRES_IN = 3600;

    private final Map<String, String> pending = new ConcurrentHashMap<>();
    private final Map<String, String> confirmed = new ConcurrentHashMap<>();
    private final Map<String, String> sessions = new ConcurrentHashMap<>();

    @Override
    public void signUp(String userId, String email, String password) {
        pending.put(userId, password);
    }

    @Override
    public void confirm(String userId, String code) {
        requireCode(code);
        String password = pending.remove(userId);
        if (password != null) {
            confirmed.put(userId, password);
        }
    }

    @Override
    public void resendCode(String userId) {
        // El código local no cambia.
    }

    @Override
    public void grantPatientGroup(String userId) {
        // Sin Cognito no hay grupos.
    }

    @Override
    public void requestPasswordReset(String userId) {
        // El código local no cambia.
    }

    @Override
    public void resetPassword(String userId, String code, String password) {
        requireCode(code);
        confirmed.put(userId, password);
        sessions.values().removeIf(userId::equals);
    }

    @Override
    public void revoke(String refreshToken) {
        sessions.remove(refreshToken);
    }

    @Override
    public SessionView login(String userId, String password) {
        if (!password.equals(confirmed.get(userId))) {
            throw new InvalidCredentialsException();
        }
        String refreshToken = UUID.randomUUID().toString();
        sessions.put(refreshToken, userId);
        return session(refreshToken);
    }

    @Override
    public SessionView refresh(String refreshToken) {
        if (!sessions.containsKey(refreshToken)) {
            throw new InvalidCredentialsException();
        }
        return session(null);
    }

    private static SessionView session(String refreshToken) {
        return new SessionView("local-" + UUID.randomUUID(), refreshToken, "Bearer", EXPIRES_IN);
    }

    private static void requireCode(String code) {
        if (!CODE.equals(code)) {
            throw new InvalidCodeException();
        }
    }
}
