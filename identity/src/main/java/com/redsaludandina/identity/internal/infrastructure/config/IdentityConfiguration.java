package com.redsaludandina.identity.internal.infrastructure.config;

import com.redsaludandina.identity.internal.application.command.AuthorizeAccessHandler;
import com.redsaludandina.identity.internal.application.command.ConfirmSignUpHandler;
import com.redsaludandina.identity.internal.application.command.LogoutHandler;
import com.redsaludandina.identity.internal.application.command.RequestPasswordResetHandler;
import com.redsaludandina.identity.internal.application.command.ResendSignUpCodeHandler;
import com.redsaludandina.identity.internal.application.command.ResetPasswordHandler;
import com.redsaludandina.identity.internal.application.command.SignUpHandler;
import com.redsaludandina.identity.internal.application.port.CredentialStore;
import com.redsaludandina.identity.internal.application.port.SessionIssuer;
import com.redsaludandina.identity.internal.application.query.LoginHandler;
import com.redsaludandina.identity.internal.application.query.RefreshSessionHandler;
import com.redsaludandina.identity.internal.domain.service.AccessPolicy;
import com.redsaludandina.identity.internal.infrastructure.accounts.CognitoAccounts;
import com.redsaludandina.identity.internal.infrastructure.accounts.LocalAccounts;
import com.redsaludandina.identity.internal.infrastructure.persistence.IdentityOutboxRecord;
import com.redsaludandina.identity.internal.infrastructure.persistence.IdentityOutboxRepository;
import com.redsaludandina.identity.internal.infrastructure.persistence.JpaAccountDirectory;
import com.redsaludandina.identity.internal.infrastructure.persistence.JpaSignUpRepository;
import com.redsaludandina.identity.internal.infrastructure.persistence.JpaUserRepository;
import com.redsaludandina.identity.internal.infrastructure.persistence.SignUpJpaRepository;
import com.redsaludandina.identity.internal.infrastructure.persistence.UserJpaRepository;
import com.redsaludandina.shared.application.UnitOfWork;
import com.redsaludandina.shared.application.messaging.EventBusPort;
import com.redsaludandina.shared.application.messaging.OutboxPort;
import com.redsaludandina.shared.application.messaging.OutboxRecorder;
import com.redsaludandina.shared.application.messaging.OutboxRelay;
import com.redsaludandina.shared.infrastructure.messaging.EventSerializer;
import com.redsaludandina.shared.infrastructure.persistence.outbox.JpaOutbox;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;

/**
 * Cableado del contexto Identidad y acceso.
 *
 * Composition Root del servicio: aquí, y solo aquí, se conectan los puertos con sus adaptadores
 * (JpaUserRepository, JpaOutbox) y se crean los handlers sin anotaciones de Spring en la aplicación.
 */
@Configuration
public class IdentityConfiguration {

    static final String CONTEXT = "identity";

    @Bean
    AuthorizeAccessHandler authorizeAccessHandler(UserJpaRepository users, IdentityOutboxRepository outbox,
                                                  EventSerializer serializer, UnitOfWork unitOfWork, Clock clock) {
        return new AuthorizeAccessHandler(new JpaUserRepository(users), new AccessPolicy(), unitOfWork,
                new OutboxRecorder(CONTEXT, outbox(outbox, serializer), clock), clock);
    }

    /**
     * Relevo del outbox de identity: publica AccessDenied (ruta a insights en
     * application-local.properties).
     */
    @Bean
    OutboxRelay identityOutboxRelay(IdentityOutboxRepository outbox, EventSerializer serializer, EventBusPort bus,
                                    Clock clock) {
        return new OutboxRelay(outbox(outbox, serializer), bus, clock);
    }

    /** Cuentas en Cognito cuando la API exige sus tokens. */
    @Bean
    @ConditionalOnProperty(name = "redsalud.security.cognito", havingValue = "true")
    CognitoAccounts cognitoAccounts(CognitoIdentityProviderClient cognito,
                                    @Value("${redsalud.security.cognito-user-pool}") String userPoolId,
                                    @Value("${redsalud.security.cognito-client-id}") String clientId) {
        return new CognitoAccounts(cognito, userPoolId, clientId);
    }

    /** Cuentas en memoria para el perfil local. */
    @Bean
    @ConditionalOnProperty(name = "redsalud.security.cognito", havingValue = "false", matchIfMissing = true)
    LocalAccounts localAccounts() {
        return new LocalAccounts();
    }

    @Bean
    SignUpHandler signUpHandler(UserJpaRepository users, SignUpJpaRepository signUps, CredentialStore credentials,
                                UnitOfWork unitOfWork, Clock clock) {
        return new SignUpHandler(new JpaAccountDirectory(users), new JpaSignUpRepository(signUps), credentials,
                unitOfWork, clock);
    }

    @Bean
    ConfirmSignUpHandler confirmSignUpHandler(SignUpJpaRepository signUps, UserJpaRepository users,
                                              CredentialStore credentials, UnitOfWork unitOfWork) {
        return new ConfirmSignUpHandler(new JpaSignUpRepository(signUps), new JpaUserRepository(users), credentials,
                unitOfWork);
    }

    @Bean
    ResendSignUpCodeHandler resendSignUpCodeHandler(SignUpJpaRepository signUps, CredentialStore credentials) {
        return new ResendSignUpCodeHandler(new JpaSignUpRepository(signUps), credentials);
    }

    @Bean
    RequestPasswordResetHandler requestPasswordResetHandler(UserJpaRepository users, CredentialStore credentials) {
        return new RequestPasswordResetHandler(new JpaAccountDirectory(users), credentials);
    }

    @Bean
    ResetPasswordHandler resetPasswordHandler(UserJpaRepository users, CredentialStore credentials) {
        return new ResetPasswordHandler(new JpaAccountDirectory(users), credentials);
    }

    @Bean
    LogoutHandler logoutHandler(CredentialStore credentials) {
        return new LogoutHandler(credentials);
    }

    @Bean
    LoginHandler loginHandler(UserJpaRepository users, SessionIssuer sessions) {
        return new LoginHandler(new JpaAccountDirectory(users), sessions);
    }

    @Bean
    RefreshSessionHandler refreshSessionHandler(SessionIssuer sessions) {
        return new RefreshSessionHandler(sessions);
    }

    private static OutboxPort outbox(IdentityOutboxRepository repository, EventSerializer serializer) {
        return new JpaOutbox<>(repository, IdentityOutboxRecord::new, serializer);
    }
}
