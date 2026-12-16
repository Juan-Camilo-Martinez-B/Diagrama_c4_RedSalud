package com.redsaludandina.identity.internal.application.port;

/**
 * Quien guarda las contraseñas y envía los códigos por correo (puerto de salida). identity nunca las guarda.
 *
 * Implementaciones: CognitoAccounts (perfiles aurora y aws) y LocalAccounts (perfil local).
 */
public interface CredentialStore {

    /** Crea las credenciales sin confirmar y envía el código al correo. */
    void signUp(String userId, String email, String password);

    /** Se puede repetir: confirmar una cuenta ya confirmada no falla. */
    void confirm(String userId, String code);

    void resendCode(String userId);

    /** Da el único grupo que se obtiene registrándose. Se puede repetir. */
    void grantPatientGroup(String userId);

    void requestPasswordReset(String userId);

    /** Cambia la contraseña y cierra las sesiones abiertas. */
    void resetPassword(String userId, String code, String password);

    void revoke(String refreshToken);
}
