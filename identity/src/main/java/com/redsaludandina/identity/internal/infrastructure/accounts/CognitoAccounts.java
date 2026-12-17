package com.redsaludandina.identity.internal.infrastructure.accounts;

import com.redsaludandina.identity.internal.application.InvalidCodeException;
import com.redsaludandina.identity.internal.application.InvalidCredentialsException;
import com.redsaludandina.identity.internal.application.TooManyAttemptsException;
import com.redsaludandina.identity.internal.application.port.CredentialStore;
import com.redsaludandina.identity.internal.application.port.SessionIssuer;
import com.redsaludandina.identity.internal.application.query.SessionView;
import com.redsaludandina.shared.domain.Require;
import java.util.Map;
import java.util.function.Supplier;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AttributeType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AuthFlowType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AuthenticationResultType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.CodeMismatchException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ExpiredCodeException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.InvalidParameterException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.InvalidPasswordException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.LimitExceededException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.NotAuthorizedException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.PasswordResetRequiredException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.TooManyFailedAttemptsException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.TooManyRequestsException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserNotConfirmedException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserNotFoundException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserStatusType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UsernameExistsException;

/**
 * Credenciales y sesiones en el user pool de Cognito. Cognito guarda la contraseña y envía los códigos.
 *
 * Registrarse, iniciar sesión y usar códigos son operaciones públicas del cliente de aplicación. Las tres
 * Admin* usan el rol de la tarea ECS (deploy/identity/accounts.yml). Patrón: Adapter; traduce los errores de
 * Cognito a los de la aplicación.
 */
public final class CognitoAccounts implements CredentialStore, SessionIssuer {

    /** Único grupo que se obtiene registrándose; está en el catálogo del aprovisionador. */
    static final String PATIENT_GROUP = "pacientes";

    private final CognitoIdentityProviderClient cognito;
    private final String userPoolId;
    private final String clientId;

    public CognitoAccounts(CognitoIdentityProviderClient cognito, String userPoolId, String clientId) {
        this.cognito = Require.notNull(cognito, "cognito");
        this.userPoolId = Require.text(userPoolId, "redsalud.security.cognito-user-pool");
        this.clientId = Require.text(clientId, "redsalud.security.cognito-client-id");
    }

    @Override
    public void signUp(String userId, String email, String password) {
        translate(() -> {
            try {
                return cognito.signUp(request -> request.clientId(clientId).username(userId).password(password)
                        .userAttributes(AttributeType.builder().name("email").value(email).build()));
            } catch (UsernameExistsException retried) {
                // El id es aleatorio: si ya existe, lo creó un reintento del SDK de esta misma petición.
                return null;
            } catch (NotAuthorizedException closed) {
                throw new IllegalStateException("El user pool no permite el registro abierto", closed);
            }
        });
    }

    @Override
    public void confirm(String userId, String code) {
        translate(() -> {
            try {
                return cognito.confirmSignUp(request -> request.clientId(clientId).username(userId)
                        .confirmationCode(code));
            } catch (NotAuthorizedException | CodeMismatchException | ExpiredCodeException rejected) {
                return requireConfirmed(userId);
            }
        });
    }

    /**
     * Un código ya usado se rechaza igual que uno equivocado. Si la cuenta está confirmada, alguien ya demostró
     * que el correo es suyo y solo falta terminar el registro en identity.
     */
    private UserStatusType requireConfirmed(String userId) {
        UserStatusType status = cognito.adminGetUser(request -> request.userPoolId(userPoolId).username(userId))
                .userStatus();
        if (status != UserStatusType.CONFIRMED) {
            throw new InvalidCodeException();
        }
        return status;
    }

    @Override
    public void resendCode(String userId) {
        translate(() -> cognito.resendConfirmationCode(request -> request.clientId(clientId).username(userId)));
    }

    @Override
    public void grantPatientGroup(String userId) {
        translate(() -> cognito.adminAddUserToGroup(request -> request.userPoolId(userPoolId).username(userId)
                .groupName(PATIENT_GROUP)));
    }

    @Override
    public void requestPasswordReset(String userId) {
        translate(() -> cognito.forgotPassword(request -> request.clientId(clientId).username(userId)));
    }

    @Override
    public void resetPassword(String userId, String code, String password) {
        translate(() -> cognito.confirmForgotPassword(request -> request.clientId(clientId).username(userId)
                .confirmationCode(code).password(password)));
        translate(() -> cognito.adminUserGlobalSignOut(request -> request.userPoolId(userPoolId).username(userId)));
    }

    @Override
    public void revoke(String refreshToken) {
        translate(() -> cognito.revokeToken(request -> request.clientId(clientId).token(refreshToken)));
    }

    @Override
    public SessionView login(String userId, String password) {
        return session(AuthFlowType.USER_PASSWORD_AUTH, Map.of("USERNAME", userId, "PASSWORD", password));
    }

    @Override
    public SessionView refresh(String refreshToken) {
        return session(AuthFlowType.REFRESH_TOKEN_AUTH, Map.of("REFRESH_TOKEN", refreshToken));
    }

    /** Sin resultado, Cognito pide un paso más (por ejemplo, cambiar una contraseña temporal): no hay sesión. */
    private SessionView session(AuthFlowType flow, Map<String, String> parameters) {
        AuthenticationResultType result = translate(() -> cognito.initiateAuth(request -> request.clientId(clientId)
                .authFlow(flow).authParameters(parameters))).authenticationResult();
        if (result == null) {
            throw new InvalidCredentialsException();
        }
        return new SessionView(result.accessToken(), result.refreshToken(), result.tokenType(), result.expiresIn());
    }

    private static <T> T translate(Supplier<T> call) {
        try {
            return call.get();
        } catch (CodeMismatchException | ExpiredCodeException wrongCode) {
            throw new InvalidCodeException();
        } catch (TooManyRequestsException | LimitExceededException | TooManyFailedAttemptsException limited) {
            throw new TooManyAttemptsException();
        } catch (NotAuthorizedException | UserNotFoundException | UserNotConfirmedException
                 | PasswordResetRequiredException rejected) {
            throw new InvalidCredentialsException();
        } catch (InvalidPasswordException | InvalidParameterException invalid) {
            throw new IllegalArgumentException("Cognito rechazó los datos enviados", invalid);
        }
    }
}
