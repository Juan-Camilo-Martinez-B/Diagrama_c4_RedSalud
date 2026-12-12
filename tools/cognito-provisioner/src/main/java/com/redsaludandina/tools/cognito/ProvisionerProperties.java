package com.redsaludandina.tools.cognito;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Parámetros del pool (prefijo {@code provisioner}). Los valores por defecto están en application.properties
 * y se pueden sobrescribir con argumentos ({@code --provisioner.pool-name=...}) o variables de entorno.
 *
 * @param region               región de AWS donde vive el pool
 * @param poolName             nombre del pool; se usa para encontrarlo en ejecuciones siguientes
 * @param clientName           nombre del cliente de aplicación público (sin secreto)
 * @param passwordsSecret      secreto de Secrets Manager donde se guardan las contraseñas de los usuarios
 * @param users                usernames de ejemplo; coinciden con los ids de identity.user_account
 * @param accessTokenValidity  vigencia del access token y del ID token
 * @param refreshTokenValidity vigencia del refresh token
 */
@ConfigurationProperties("provisioner")
public record ProvisionerProperties(String region, String poolName, String clientName, String passwordsSecret,
                                    List<String> users, Duration accessTokenValidity,
                                    Duration refreshTokenValidity) {

    public ProvisionerProperties {
        Objects.requireNonNull(region, "provisioner.region es obligatorio");
        Objects.requireNonNull(poolName, "provisioner.pool-name es obligatorio");
        Objects.requireNonNull(clientName, "provisioner.client-name es obligatorio");
        Objects.requireNonNull(passwordsSecret, "provisioner.passwords-secret es obligatorio");
        Objects.requireNonNull(accessTokenValidity, "provisioner.access-token-validity es obligatorio");
        Objects.requireNonNull(refreshTokenValidity, "provisioner.refresh-token-validity es obligatorio");
        users = users == null ? List.of() : List.copyOf(users);
    }
}
