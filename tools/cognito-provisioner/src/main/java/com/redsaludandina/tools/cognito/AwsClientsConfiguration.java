package com.redsaludandina.tools.cognito;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import tools.jackson.databind.json.JsonMapper;

/**
 * Clientes de AWS con la cadena de credenciales por defecto (perfil del AWS CLI, variables de entorno o rol).
 * Nunca se leen claves desde archivos del repositorio.
 */
@Configuration
class AwsClientsConfiguration {

    @Bean(destroyMethod = "close")
    CognitoIdentityProviderClient cognito(ProvisionerProperties properties) {
        return CognitoIdentityProviderClient.builder().region(Region.of(properties.region())).build();
    }

    @Bean(destroyMethod = "close")
    SecretsManagerClient secretsManager(ProvisionerProperties properties) {
        return SecretsManagerClient.builder().region(Region.of(properties.region())).build();
    }

    @Bean
    UserPoolProvisioner userPoolProvisioner(CognitoIdentityProviderClient cognito) {
        return new UserPoolProvisioner(cognito);
    }

    @Bean
    GroupProvisioner groupProvisioner(CognitoIdentityProviderClient cognito) {
        return new GroupProvisioner(cognito);
    }

    @Bean
    DemoUserProvisioner demoUserProvisioner(CognitoIdentityProviderClient cognito) {
        return new DemoUserProvisioner(cognito);
    }

    @Bean
    DemoPasswords demoPasswords() {
        return new DemoPasswords();
    }

    @Bean
    PasswordVault passwordVault(SecretsManagerClient secretsManager) {
        return new PasswordVault(secretsManager, JsonMapper.builder().build());
    }
}
