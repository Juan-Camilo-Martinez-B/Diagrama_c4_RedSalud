package com.redsaludandina.identity.internal.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.redsaludandina.identity.internal.application.command.ConfirmSignUpCommand;
import com.redsaludandina.identity.internal.application.command.ConfirmSignUpHandler;
import com.redsaludandina.identity.internal.application.command.SignUpCommand;
import com.redsaludandina.identity.internal.application.command.SignUpHandler;
import com.redsaludandina.identity.internal.application.port.SignUpRepository;
import com.redsaludandina.identity.internal.application.port.UserRepository;
import com.redsaludandina.identity.internal.application.query.LoginHandler;
import com.redsaludandina.identity.internal.application.query.LoginQuery;
import com.redsaludandina.identity.internal.domain.model.EmailAddress;
import com.redsaludandina.identity.internal.domain.model.Role;
import com.redsaludandina.identity.internal.domain.model.SignUp;
import com.redsaludandina.identity.internal.domain.model.User;
import com.redsaludandina.identity.internal.infrastructure.accounts.LocalAccounts;
import com.redsaludandina.shared.application.DirectUnitOfWork;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Registro, confirmación e inicio de sesión con dobles en memoria. */
class SignUpFlowTest {

    private static final String EMAIL = "ana@example.com";
    private static final String PASSWORD = "Clave-segura-2026";

    private final Map<String, SignUp> pending = new HashMap<>();
    private final Map<String, User> users = new HashMap<>();
    private final Map<String, String> emails = new HashMap<>();
    private final LocalAccounts accounts = new LocalAccounts();
    private boolean databaseDown;

    private final SignUpRepository signUps = new SignUpRepository() {
        @Override
        public void add(SignUp signUp) {
            pending.put(signUp.id(), signUp);
        }

        @Override
        public Optional<SignUp> findById(String signUpId) {
            return Optional.ofNullable(pending.get(signUpId));
        }

        @Override
        public void removeAll(EmailAddress email) {
            pending.values().removeIf(signUp -> signUp.email().equals(email));
        }
    };

    private final UserRepository profiles = new UserRepository() {
        @Override
        public Optional<User> findById(String userId) {
            return Optional.ofNullable(users.get(userId));
        }

        @Override
        public void add(User user, EmailAddress email) {
            if (databaseDown) {
                throw new IllegalStateException("Aurora no responde");
            }
            users.put(user.id(), user);
            emails.put(email.value(), user.id());
        }
    };

    private final SignUpHandler signUp = new SignUpHandler(email -> Optional.ofNullable(emails.get(email)), signUps,
            accounts, new DirectUnitOfWork(), Clock.systemUTC());
    private final ConfirmSignUpHandler confirm = new ConfirmSignUpHandler(signUps, profiles, accounts,
            new DirectUnitOfWork());
    private final LoginHandler login = new LoginHandler(email -> Optional.ofNullable(emails.get(email)), accounts);

    @Test
    void aConfirmedEmailBecomesAPatientWhoCanLogIn() {
        String id = register(" Ana@Example.com ", PASSWORD);
        assertThatThrownBy(() -> login.handle(new LoginQuery(EMAIL, PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);

        confirm.handle(new ConfirmSignUpCommand(id, LocalAccounts.CODE));

        assertThat(users.get(id).role()).isEqualTo(Role.PATIENT);
        assertThat(users.get(id).attributes().relatedPatients()).isEmpty();
        assertThat(pending).isEmpty();
        assertThat(login.handle(new LoginQuery(EMAIL, PASSWORD)).accessToken()).isNotBlank();
    }

    @Test
    void aWrongCodeCreatesNothing() {
        String id = register(EMAIL, PASSWORD);

        assertThatThrownBy(() -> confirm.handle(new ConfirmSignUpCommand(id, "123456")))
                .isInstanceOf(InvalidCodeException.class);
        assertThat(users).isEmpty();
    }

    @Test
    void anAlreadyRegisteredEmailIsNotRevealed() {
        confirm.handle(new ConfirmSignUpCommand(register(EMAIL, PASSWORD), LocalAccounts.CODE));

        String second = register(EMAIL, "Otra-clave-2026");

        assertThat(pending).isEmpty();
        assertThatThrownBy(() -> confirm.handle(new ConfirmSignUpCommand(second, LocalAccounts.CODE)))
                .isInstanceOf(InvalidCodeException.class);
    }

    @Test
    void anotherPersonsAttemptDoesNotChangeTheOwnersPassword() {
        String owner = register(EMAIL, PASSWORD);
        register(EMAIL, "Clave-de-un-intruso-1");

        confirm.handle(new ConfirmSignUpCommand(owner, LocalAccounts.CODE));

        assertThat(login.handle(new LoginQuery(EMAIL, PASSWORD)).accessToken()).isNotBlank();
        assertThatThrownBy(() -> login.handle(new LoginQuery(EMAIL, "Clave-de-un-intruso-1")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void repeatingTheConfirmationFinishesAnInterruptedSignUp() {
        String id = register(EMAIL, PASSWORD);
        ConfirmSignUpCommand command = new ConfirmSignUpCommand(id, LocalAccounts.CODE);
        databaseDown = true;
        assertThatThrownBy(() -> confirm.handle(command)).isInstanceOf(IllegalStateException.class);

        databaseDown = false;
        confirm.handle(command);
        confirm.handle(command);

        assertThat(users).containsOnlyKeys(id);
    }

    @Test
    void theIdOfAnExistingUserCannotBeConfirmed() {
        assertThatThrownBy(() -> confirm.handle(new ConfirmSignUpCommand("pac-1", LocalAccounts.CODE)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void weakPasswordsAndMalformedEmailsAreRejected() {
        assertThatThrownBy(() -> register(EMAIL, "sin-mayusculas-1")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> register(EMAIL, "Corta-1")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> register("sin-arroba", PASSWORD)).isInstanceOf(IllegalArgumentException.class);
        assertThat(pending).isEmpty();
    }

    private String register(String email, String password) {
        SignUpCommand command = SignUpCommand.withNewId(email, password);
        signUp.handle(command);
        return command.signUpId();
    }
}
