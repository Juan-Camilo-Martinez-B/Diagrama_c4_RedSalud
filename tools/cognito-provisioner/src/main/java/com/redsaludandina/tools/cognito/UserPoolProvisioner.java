package com.redsaludandina.tools.cognito;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminCreateUserConfigType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AccountRecoverySettingType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.DefaultEmailOptionType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.DeletionProtectionType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ExplicitAuthFlowsType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ListUserPoolClientsResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ListUserPoolsResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.PasswordPolicyType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.PreventUserExistenceErrorTypes;
import software.amazon.awssdk.services.cognitoidentityprovider.model.RecoveryOptionNameType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.RecoveryOptionType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.TimeUnitsType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.TokenValidityUnitsType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserPoolClientDescription;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserPoolDescriptionType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserPoolMfaType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserPoolPolicyType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserPoolType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserAttributeUpdateSettingsType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UsernameConfigurationType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.VerificationMessageTemplateType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.VerifiedAttributeType;

/**
 * Crea o reutiliza el user pool y su cliente de aplicación.
 *
 * Decisiones de seguridad del pool:
 * - Registro abierto con correo verificado por código. Una cuenta nueva no da acceso por sí sola: el grupo
 *   {@code pacientes} y el perfil los pone identity al confirmar el código, y sin grupo la API responde 403.
 *   El personal clínico lo sigue dando de alta este aprovisionador.
 * - Inicio de sesión por username (el id de identity), sin distinguir mayúsculas.
 * - Política de contraseña de 12+ caracteres con mayúsculas, minúsculas, números y símbolos.
 * - Recuperación de cuenta por el correo verificado. Cambiar el correo exige verificar el nuevo.
 * - Protección contra borrado accidental.
 *
 * El cliente es público (sin secreto) porque lo usan Postman y curl: permite USER_PASSWORD_AUTH, SRP y
 * refresh, oculta si un usuario existe y permite revocar refresh tokens.
 */
final class UserPoolProvisioner {

    private static final int MAX_RESULTS = 60;
    private static final int MIN_PASSWORD_LENGTH = 12;
    private static final int TEMPORARY_PASSWORD_DAYS = 3;
    private static final int AUTH_SESSION_MINUTES = 3;

    private final CognitoIdentityProviderClient cognito;

    UserPoolProvisioner(CognitoIdentityProviderClient cognito) {
        this.cognito = cognito;
    }

    /**
     * Devuelve el id del pool llamado {@code poolName}: si existe le aplica esta configuración y si no, lo
     * crea. Falla si hay más de uno con ese nombre, porque no se puede saber cuál usar.
     */
    ProvisionedResource ensurePool(ProvisionerProperties properties) {
        return findPool(properties.poolName())
                .map(this::updatePool)
                .orElseGet(() -> ProvisionedResource.created(createPool(properties)));
    }

    /**
     * Devuelve el id del cliente llamado {@code clientName} dentro del pool; si no existe lo crea.
     */
    ProvisionedResource ensureClient(String poolId, ProvisionerProperties properties) {
        return findClient(poolId, properties.clientName())
                .map(ProvisionedResource::existing)
                .orElseGet(() -> ProvisionedResource.created(createClient(poolId, properties)));
    }

    private Optional<String> findPool(String poolName) {
        List<String> matches = new ArrayList<>();
        String nextToken = null;
        do {
            String token = nextToken;
            ListUserPoolsResponse page = cognito.listUserPools(request -> request.maxResults(MAX_RESULTS).nextToken(token));
            page.userPools().stream()
                    .filter(pool -> poolName.equals(pool.name()))
                    .map(UserPoolDescriptionType::id)
                    .forEach(matches::add);
            nextToken = page.nextToken();
        } while (nextToken != null);
        return singleOrEmpty(matches, "user pools llamados " + poolName);
    }

    private Optional<String> findClient(String poolId, String clientName) {
        List<String> matches = new ArrayList<>();
        String nextToken = null;
        do {
            String token = nextToken;
            ListUserPoolClientsResponse page = cognito.listUserPoolClients(
                    request -> request.userPoolId(poolId).maxResults(MAX_RESULTS).nextToken(token));
            page.userPoolClients().stream()
                    .filter(client -> clientName.equals(client.clientName()))
                    .map(UserPoolClientDescription::clientId)
                    .forEach(matches::add);
            nextToken = page.nextToken();
        } while (nextToken != null);
        return singleOrEmpty(matches, "clientes llamados " + clientName);
    }

    private static Optional<String> singleOrEmpty(List<String> matches, String description) {
        if (matches.size() > 1) {
            throw new IllegalStateException("Hay " + matches.size() + " " + description + ": " + matches
                    + ". Deja uno solo o cambia el nombre en la configuración.");
        }
        return matches.stream().findFirst();
    }

    private String createPool(ProvisionerProperties properties) {
        return cognito.createUserPool(request -> request
                        .poolName(properties.poolName())
                        .usernameConfiguration(UsernameConfigurationType.builder().caseSensitive(false).build())
                        .policies(UserPoolPolicyType.builder().passwordPolicy(passwordPolicy()).build())
                        .adminCreateUserConfig(openSignUp())
                        .autoVerifiedAttributes(VerifiedAttributeType.EMAIL)
                        .userAttributeUpdateSettings(verifyEmailBeforeUpdate())
                        .verificationMessageTemplate(emailedCode())
                        .accountRecoverySetting(recoveryByVerifiedEmail())
                        .mfaConfiguration(UserPoolMfaType.OFF)
                        .deletionProtection(DeletionProtectionType.ACTIVE)
                        .userPoolTags(Map.of("Project", "RedSalud-Andina", "ManagedBy", "cognito-provisioner")))
                .userPool()
                .id();
    }

    /**
     * UpdateUserPool devuelve a su valor por defecto todo lo que no se envía: por eso manda la configuración
     * completa y conserva las etiquetas y el plan que el pool ya tenía.
     */
    private ProvisionedResource updatePool(String poolId) {
        UserPoolType current = cognito.describeUserPool(request -> request.userPoolId(poolId)).userPool();
        cognito.updateUserPool(request -> request
                .userPoolId(poolId)
                .policies(UserPoolPolicyType.builder().passwordPolicy(passwordPolicy()).build())
                .adminCreateUserConfig(openSignUp())
                .autoVerifiedAttributes(VerifiedAttributeType.EMAIL)
                .userAttributeUpdateSettings(verifyEmailBeforeUpdate())
                .verificationMessageTemplate(emailedCode())
                .accountRecoverySetting(recoveryByVerifiedEmail())
                .mfaConfiguration(UserPoolMfaType.OFF)
                .deletionProtection(DeletionProtectionType.ACTIVE)
                .userPoolTier(current.userPoolTier())
                .userPoolTags(current.userPoolTags()));
        return ProvisionedResource.existing(poolId);
    }

    private String createClient(String poolId, ProvisionerProperties properties) {
        return cognito.createUserPoolClient(request -> request
                        .userPoolId(poolId)
                        .clientName(properties.clientName())
                        .generateSecret(false)
                        .explicitAuthFlows(ExplicitAuthFlowsType.ALLOW_USER_PASSWORD_AUTH,
                                ExplicitAuthFlowsType.ALLOW_USER_SRP_AUTH,
                                ExplicitAuthFlowsType.ALLOW_REFRESH_TOKEN_AUTH)
                        .accessTokenValidity((int) properties.accessTokenValidity().toMinutes())
                        .idTokenValidity((int) properties.accessTokenValidity().toMinutes())
                        .refreshTokenValidity((int) properties.refreshTokenValidity().toHours())
                        .tokenValidityUnits(TokenValidityUnitsType.builder()
                                .accessToken(TimeUnitsType.MINUTES)
                                .idToken(TimeUnitsType.MINUTES)
                                .refreshToken(TimeUnitsType.HOURS)
                                .build())
                        .authSessionValidity(AUTH_SESSION_MINUTES)
                        .preventUserExistenceErrors(PreventUserExistenceErrorTypes.ENABLED)
                        .enableTokenRevocation(true))
                .userPoolClient()
                .clientId();
    }

    private static PasswordPolicyType passwordPolicy() {
        return PasswordPolicyType.builder()
                .minimumLength(MIN_PASSWORD_LENGTH)
                .requireUppercase(true)
                .requireLowercase(true)
                .requireNumbers(true)
                .requireSymbols(true)
                .temporaryPasswordValidityDays(TEMPORARY_PASSWORD_DAYS)
                .build();
    }

    private static AdminCreateUserConfigType openSignUp() {
        return AdminCreateUserConfigType.builder().allowAdminCreateUserOnly(false).build();
    }

    private static UserAttributeUpdateSettingsType verifyEmailBeforeUpdate() {
        return UserAttributeUpdateSettingsType.builder()
                .attributesRequireVerificationBeforeUpdate(VerifiedAttributeType.EMAIL).build();
    }

    /** Cognito usa el mismo mensaje para confirmar el registro y para recuperar la contraseña. */
    private static VerificationMessageTemplateType emailedCode() {
        return VerificationMessageTemplateType.builder()
                .defaultEmailOption(DefaultEmailOptionType.CONFIRM_WITH_CODE)
                .emailSubject("Tu código de RedSalud Andina")
                .emailMessage("Tu código de RedSalud Andina es {####}. Si no lo pediste, ignora este correo.")
                .build();
    }

    private static AccountRecoverySettingType recoveryByVerifiedEmail() {
        return AccountRecoverySettingType.builder()
                .recoveryMechanisms(RecoveryOptionType.builder().name(RecoveryOptionNameType.VERIFIED_EMAIL).priority(1).build())
                .build();
    }
}
