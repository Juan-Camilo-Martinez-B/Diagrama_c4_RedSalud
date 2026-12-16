package com.redsaludandina.tools.cognito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.redsaludandina.tools.cognito.ProvisionerProperties.GroupSpec;
import java.util.Arrays;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminListGroupsForUserResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminSetUserPasswordRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.CreateUserPoolClientRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.CreateUserPoolClientResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.CreateUserPoolRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.CreateUserPoolResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.DeletionProtectionType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.DescribeUserPoolResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ExplicitAuthFlowsType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.GroupType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ListUserPoolClientsResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ListUserPoolsResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ResourceNotFoundException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserNotFoundException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserPoolClientDescription;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserPoolDescriptionType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UpdateUserPoolRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.VerifiedAttributeType;

/**
 * Comprueba la idempotencia con un cliente de Cognito simulado: crea lo que falta y reutiliza lo que existe.
 */
class ProvisioningRunnerTest {

    private static final ProvisionerProperties PROPERTIES = new ProvisionerProperties("us-east-1", "pool", "api",
            "secret", List.of(new GroupSpec("medicos-rurales", "Médicos", 20), new GroupSpec("pacientes", "Pacientes", 50)),
            Map.of("med-1", "medicos-rurales", "pac-1", "pacientes"), Duration.ofMinutes(60), Duration.ofHours(24));

    private final CognitoIdentityProviderClient cognito = mock(CognitoIdentityProviderClient.class);
    private final PasswordVault vault = mock(PasswordVault.class);

    @Test
    void anEmptyAccountGetsAPoolAClientAndEveryUser() {
        poolsListed();
        clientsListed();
        when(cognito.createUserPool(any(Consumer.class))).thenReturn(
                CreateUserPoolResponse.builder().userPool(pool -> pool.id("us-east-1_new")).build());
        when(cognito.createUserPoolClient(any(Consumer.class))).thenReturn(
                CreateUserPoolClientResponse.builder().userPoolClient(client -> client.clientId("client-new")).build());
        when(cognito.adminGetUser(any(Consumer.class))).thenThrow(UserNotFoundException.builder().build());
        when(cognito.getGroup(any(Consumer.class))).thenThrow(ResourceNotFoundException.builder().build());
        groupsOfUser();
        when(vault.load("secret")).thenReturn(new TreeMap<>());

        runner().run(null);

        verify(cognito, times(2)).createGroup(any(Consumer.class));
        verify(cognito, times(2)).adminAddUserToGroup(any(Consumer.class));

        CreateUserPoolRequest pool = captured(CreateUserPoolRequest.class, "createUserPool");
        assertThat(pool.adminCreateUserConfig().allowAdminCreateUserOnly()).isFalse();
        assertThat(pool.autoVerifiedAttributes()).containsExactly(VerifiedAttributeType.EMAIL);
        assertThat(pool.usernameConfiguration().caseSensitive()).isFalse();
        CreateUserPoolClientRequest client = captured(CreateUserPoolClientRequest.class, "createUserPoolClient");
        assertThat(client.generateSecret()).isFalse();
        assertThat(client.explicitAuthFlows()).contains(ExplicitAuthFlowsType.ALLOW_USER_PASSWORD_AUTH)
                .doesNotContain(ExplicitAuthFlowsType.ALLOW_ADMIN_USER_PASSWORD_AUTH);
        assertThat(client.accessTokenValidity()).isEqualTo(60);
        verify(cognito, times(2)).adminCreateUser(any(Consumer.class));
        verify(vault).save(eq("secret"), anyMap());
    }

    @Test
    void existingResourcesAreReusedAndStoredPasswordsKept() {
        poolsListed(UserPoolDescriptionType.builder().id("us-east-1_old").name("pool").build());
        clientsListed(UserPoolClientDescription.builder().clientId("client-old").clientName("api").build());
        when(cognito.describeUserPool(any(Consumer.class))).thenReturn(DescribeUserPoolResponse.builder()
                .userPool(pool -> pool.userPoolTags(Map.of("Estudiante", "alguien"))).build());
        when(vault.load("secret")).thenReturn(new TreeMap<>(Map.of("med-1", "Stored-1!aaaaaaaaaaaaaaa",
                "pac-1", "Stored-2!aaaaaaaaaaaaaaa")));
        groupsOfUser();

        runner().run(null);

        UpdateUserPoolRequest pool = capturedUpdate();
        assertThat(pool.adminCreateUserConfig().allowAdminCreateUserOnly()).isFalse();
        assertThat(pool.deletionProtection()).isEqualTo(DeletionProtectionType.ACTIVE);
        assertThat(pool.userPoolTags()).containsEntry("Estudiante", "alguien");
        verify(cognito, never()).createGroup(any(Consumer.class));
        verify(cognito, times(2)).updateGroup(any(Consumer.class));
        verify(cognito, never()).createUserPool(any(Consumer.class));
        verify(cognito, never()).createUserPoolClient(any(Consumer.class));
        verify(cognito, never()).adminCreateUser(any(Consumer.class));
        verify(vault, never()).save(any(), anyMap());
        AdminSetUserPasswordRequest password = capturedPasswords().getFirst();
        assertThat(password.userPoolId()).isEqualTo("us-east-1_old");
        assertThat(password.permanent()).isTrue();
    }

    @Test
    void aUserMovedToAnotherGroupLeavesTheOldOne() {
        GroupProvisioner groups = new GroupProvisioner(cognito);
        groupsOfUser("pacientes");

        groups.ensureMembership("pool-id", "med-1", "medicos-rurales");

        verify(cognito).adminAddUserToGroup(any(Consumer.class));
        verify(cognito).adminRemoveUserFromGroup(any(Consumer.class));
    }

    @Test
    void aUserAlreadyInItsGroupIsLeftAlone() {
        GroupProvisioner groups = new GroupProvisioner(cognito);
        groupsOfUser("medicos-rurales");

        groups.ensureMembership("pool-id", "med-1", "medicos-rurales");

        verify(cognito, never()).adminAddUserToGroup(any(Consumer.class));
        verify(cognito, never()).adminRemoveUserFromGroup(any(Consumer.class));
    }

    @Test
    void aUserInAnUnknownGroupIsRejected() {
        assertThatThrownBy(() -> new ProvisionerProperties("us-east-1", "pool", "api", "secret",
                List.of(new GroupSpec("pacientes", "Pacientes", 50)), Map.of("med-1", "medicos"),
                Duration.ofMinutes(60), Duration.ofHours(24)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("medicos");
    }

    @Test
    void twoPoolsWithTheSameNameStopTheRun() {
        poolsListed(UserPoolDescriptionType.builder().id("a").name("pool").build(),
                UserPoolDescriptionType.builder().id("b").name("pool").build());

        assertThatThrownBy(() -> runner().run(null)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("2 user pools");
    }

    private ProvisioningRunner runner() {
        return new ProvisioningRunner(PROPERTIES, new UserPoolProvisioner(cognito), new GroupProvisioner(cognito),
                new DemoUserProvisioner(cognito), vault, new DemoPasswords());
    }

    @SuppressWarnings("unchecked")
    private void groupsOfUser(String... groups) {
        when(cognito.adminListGroupsForUser(any(Consumer.class))).thenReturn(AdminListGroupsForUserResponse.builder()
                .groups(Arrays.stream(groups).map(name -> GroupType.builder().groupName(name).build()).toList())
                .build());
    }

    @SuppressWarnings("unchecked")
    private void poolsListed(UserPoolDescriptionType... pools) {
        when(cognito.listUserPools(any(Consumer.class))).thenReturn(ListUserPoolsResponse.builder().userPools(pools).build());
    }

    @SuppressWarnings("unchecked")
    private void clientsListed(UserPoolClientDescription... clients) {
        when(cognito.listUserPoolClients(any(Consumer.class)))
                .thenReturn(ListUserPoolClientsResponse.builder().userPoolClients(clients).build());
    }

    /**
     * Los métodos del SDK reciben un Consumer del builder; se aplica a un builder real para ver la petición.
     */
    @SuppressWarnings("unchecked")
    private <T> T captured(Class<T> type, String method) {
        ArgumentCaptor<Consumer> captor = ArgumentCaptor.forClass(Consumer.class);
        switch (method) {
            case "createUserPool" -> verify(cognito).createUserPool(captor.capture());
            case "createUserPoolClient" -> verify(cognito).createUserPoolClient(captor.capture());
            default -> throw new IllegalArgumentException(method);
        }
        Object builder = type == CreateUserPoolRequest.class
                ? CreateUserPoolRequest.builder() : CreateUserPoolClientRequest.builder();
        captor.getValue().accept(builder);
        return type.cast(type == CreateUserPoolRequest.class
                ? ((CreateUserPoolRequest.Builder) builder).build()
                : ((CreateUserPoolClientRequest.Builder) builder).build());
    }

    @SuppressWarnings("unchecked")
    private UpdateUserPoolRequest capturedUpdate() {
        ArgumentCaptor<Consumer> captor = ArgumentCaptor.forClass(Consumer.class);
        verify(cognito).updateUserPool(captor.capture());
        UpdateUserPoolRequest.Builder builder = UpdateUserPoolRequest.builder();
        captor.getValue().accept(builder);
        return builder.build();
    }

    @SuppressWarnings("unchecked")
    private List<AdminSetUserPasswordRequest> capturedPasswords() {
        ArgumentCaptor<Consumer> captor = ArgumentCaptor.forClass(Consumer.class);
        verify(cognito, times(2)).adminSetUserPassword(captor.capture());
        return captor.getAllValues().stream().map(consumer -> {
            AdminSetUserPasswordRequest.Builder builder = AdminSetUserPasswordRequest.builder();
            consumer.accept(builder);
            return builder.build();
        }).toList();
    }
}
