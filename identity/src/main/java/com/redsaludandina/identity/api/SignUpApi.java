package com.redsaludandina.identity.api;

import com.redsaludandina.identity.internal.application.command.ConfirmSignUpCommand;
import com.redsaludandina.identity.internal.application.command.ResendSignUpCodeCommand;
import com.redsaludandina.identity.internal.application.command.SignUpCommand;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Registro de pacientes con correo verificado. Público: quien se registra todavía no tiene token
 * (SecurityConfiguration abre POST /auth/**).
 */
@RestController
@RequestMapping("/auth/sign-up")
public class SignUpApi {

    private final CommandHandler<SignUpCommand> signUp;
    private final CommandHandler<ConfirmSignUpCommand> confirm;
    private final CommandHandler<ResendSignUpCodeCommand> resendCode;

    public SignUpApi(CommandHandler<SignUpCommand> signUp, CommandHandler<ConfirmSignUpCommand> confirm,
                     CommandHandler<ResendSignUpCodeCommand> resendCode) {
        this.signUp = signUp;
        this.confirm = confirm;
        this.resendCode = resendCode;
    }

    /** Responde lo mismo si el correo ya tiene cuenta. El id devuelto se usa para confirmar. */
    @PreAuthorize("permitAll()")
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    SignUpResponse signUp(@RequestBody SignUpRequest request) {
        SignUpCommand command = SignUpCommand.withNewId(request.email(), request.password());
        signUp.handle(command);
        return new SignUpResponse(command.signUpId());
    }

    @PreAuthorize("permitAll()")
    @PostMapping("/{signUpId}/code")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void resendCode(@PathVariable String signUpId) {
        resendCode.handle(new ResendSignUpCodeCommand(signUpId));
    }

    /** Se puede repetir: si la cuenta ya quedó creada, vuelve a responder 204. */
    @PreAuthorize("permitAll()")
    @PostMapping("/{signUpId}/confirmation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void confirm(@PathVariable String signUpId, @RequestBody ConfirmationRequest request) {
        confirm.handle(new ConfirmSignUpCommand(signUpId, request.code()));
    }

    /** Correo y contraseña de la cuenta nueva. */
    public record SignUpRequest(String email, String password) {
    }

    /** Id del registro pendiente. */
    public record SignUpResponse(String signUpId) {
    }

    /** Código recibido por correo. */
    public record ConfirmationRequest(String code) {
    }
}
