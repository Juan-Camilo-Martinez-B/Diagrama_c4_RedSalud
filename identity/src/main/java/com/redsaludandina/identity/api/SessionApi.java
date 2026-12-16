package com.redsaludandina.identity.api;

import com.redsaludandina.identity.internal.application.command.LogoutCommand;
import com.redsaludandina.identity.internal.application.command.RequestPasswordResetCommand;
import com.redsaludandina.identity.internal.application.command.ResetPasswordCommand;
import com.redsaludandina.identity.internal.application.query.LoginQuery;
import com.redsaludandina.identity.internal.application.query.RefreshSessionQuery;
import com.redsaludandina.identity.internal.application.query.SessionView;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.application.cqrs.QueryHandler;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Inicio, renovación y cierre de sesión, y recuperación de la contraseña. Público: quien llama aún no tiene
 * un access token vigente. El que se obtiene aquí es el mismo de Cognito que exige el resto de la API.
 */
@RestController
@RequestMapping("/auth")
public class SessionApi {

    private final QueryHandler<LoginQuery, SessionView> login;
    private final QueryHandler<RefreshSessionQuery, SessionView> refresh;
    private final CommandHandler<LogoutCommand> logout;
    private final CommandHandler<RequestPasswordResetCommand> requestReset;
    private final CommandHandler<ResetPasswordCommand> resetPassword;

    public SessionApi(QueryHandler<LoginQuery, SessionView> login,
                      QueryHandler<RefreshSessionQuery, SessionView> refresh, CommandHandler<LogoutCommand> logout,
                      CommandHandler<RequestPasswordResetCommand> requestReset,
                      CommandHandler<ResetPasswordCommand> resetPassword) {
        this.login = login;
        this.refresh = refresh;
        this.logout = logout;
        this.requestReset = requestReset;
        this.resetPassword = resetPassword;
    }

    @PreAuthorize("permitAll()")
    @PostMapping("/login")
    SessionView login(@RequestBody LoginRequest request) {
        return login.handle(new LoginQuery(request.user(), request.password()));
    }

    @PreAuthorize("permitAll()")
    @PostMapping("/refresh")
    SessionView refresh(@RequestBody RefreshTokenRequest request) {
        return refresh.handle(new RefreshSessionQuery(request.refreshToken()));
    }

    @PreAuthorize("permitAll()")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@RequestBody RefreshTokenRequest request) {
        logout.handle(new LogoutCommand(request.refreshToken()));
    }

    /** Responde lo mismo exista o no la cuenta. */
    @PreAuthorize("permitAll()")
    @PostMapping("/password-recovery")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void requestReset(@RequestBody PasswordRecoveryRequest request) {
        requestReset.handle(new RequestPasswordResetCommand(request.email()));
    }

    @PreAuthorize("permitAll()")
    @PostMapping("/password-reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resetPassword(@RequestBody PasswordResetRequest request) {
        resetPassword.handle(new ResetPasswordCommand(request.email(), request.code(), request.newPassword()));
    }

    /** {@code user} es el correo de la cuenta o el id de un usuario de ejemplo (med-1). */
    public record LoginRequest(String user, String password) {
    }

    /** Refresh token que entregó el inicio de sesión. */
    public record RefreshTokenRequest(String refreshToken) {
    }

    /** Correo de la cuenta que se quiere recuperar. */
    public record PasswordRecoveryRequest(String email) {
    }

    /** Código recibido por correo y la contraseña nueva. */
    public record PasswordResetRequest(String email, String code, String newPassword) {
    }
}
