package com.redsaludandina.identity.internal.infrastructure.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.redsaludandina.identity.internal.application.InvalidCodeException;
import com.redsaludandina.identity.internal.application.InvalidCredentialsException;
import com.redsaludandina.identity.internal.application.TooManyAttemptsException;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminAddUserToGroupRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminGetUserResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.CodeMismatchException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ExpiredCodeException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.InitiateAuthResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.LimitExceededException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.NotAuthorizedException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserStatusType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UsernameExistsException;

/** Traducción entre la aplicación y Cognito. Los métodos del SDK reciben un Consumer del builder. */
@SuppressWarnings("unchecked")
class CognitoAccountsTest {

    private final CognitoIdentityProviderClient cognito = mock(CognitoIdentityProviderClient.class);
    private final CognitoAccounts accounts = new CognitoAccounts(cognito, "pool", "client");

    @Test
    void loginReturnsTheTokens() {
        when(cognito.initiateAuth(any(Consumer.class))).thenReturn(InitiateAuthResponse.builder()
                .authenticationResult(result -> result.accessToken("a").refreshToken("r").tokenType("Bearer")
                        .expiresIn(3600)).build());

        assertThat(accounts.login("med-1", "clave").accessToken()).isEqualTo("a");
        assertThat(accounts.login("med-1", "clave")).hasToString("SessionView[tokens ocultos]");
    }

    @Test
    void aRejectedLoginOrAPendingChallengeGivesNoSession() {
        when(cognito.initiateAuth(any(Consumer.class))).thenThrow(NotAuthorizedException.builder().build())
                .thenReturn(InitiateAuthResponse.builder().challengeName("NEW_PASSWORD_REQUIRED").build());

        assertThatThrownBy(() -> accounts.login("med-1", "mala")).isInstanceOf(InvalidCredentialsException.class);
        assertThatThrownBy(() -> accounts.login("med-1", "temporal")).isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void codeAndLimitErrorsAreTranslated() {
        when(cognito.confirmSignUp(any(Consumer.class))).thenThrow(CodeMismatchException.builder().build());
        when(cognito.adminGetUser(any(Consumer.class)))
                .thenReturn(AdminGetUserResponse.builder().userStatus(UserStatusType.UNCONFIRMED).build());
        when(cognito.resendConfirmationCode(any(Consumer.class))).thenThrow(LimitExceededException.builder().build());

        assertThatThrownBy(() -> accounts.confirm("id", "1")).isInstanceOf(InvalidCodeException.class);
        assertThatThrownBy(() -> accounts.resendCode("id")).isInstanceOf(TooManyAttemptsException.class);
    }

    @Test
    void confirmingTwiceIsAcceptedOnlyIfCognitoAlreadyConfirmedTheUser() {
        when(cognito.confirmSignUp(any(Consumer.class))).thenThrow(ExpiredCodeException.builder().build());
        when(cognito.adminGetUser(any(Consumer.class)))
                .thenReturn(AdminGetUserResponse.builder().userStatus(UserStatusType.CONFIRMED).build())
                .thenReturn(AdminGetUserResponse.builder().userStatus(UserStatusType.UNCONFIRMED).build());

        assertThatCode(() -> accounts.confirm("id", "1")).doesNotThrowAnyException();
        assertThatThrownBy(() -> accounts.confirm("id", "1")).isInstanceOf(InvalidCodeException.class);
    }

    @Test
    void aRetriedSignUpThatAlreadyCreatedTheUserIsNotAnError() {
        when(cognito.signUp(any(Consumer.class))).thenThrow(UsernameExistsException.builder().build());

        assertThatCode(() -> accounts.signUp("id", "ana@example.com", "Clave-segura-2026")).doesNotThrowAnyException();
    }

    @Test
    void signingUpOnlyGrantsThePatientGroup() {
        accounts.grantPatientGroup("id");

        ArgumentCaptor<Consumer<AdminAddUserToGroupRequest.Builder>> request = ArgumentCaptor.forClass(Consumer.class);
        verify(cognito).adminAddUserToGroup(request.capture());
        AdminAddUserToGroupRequest.Builder builder = AdminAddUserToGroupRequest.builder();
        request.getValue().accept(builder);
        assertThat(builder.build().groupName()).isEqualTo("pacientes");
    }

    @Test
    void resettingThePasswordClosesOpenSessions() {
        accounts.resetPassword("id", "1", "Clave-segura-2026");

        verify(cognito).adminUserGlobalSignOut(any(Consumer.class));
    }
}
