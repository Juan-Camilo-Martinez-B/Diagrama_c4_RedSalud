package com.redsaludandina.tools.cognito;

import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Parámetros del pool (prefijo {@code provisioner}). Los valores por defecto están en application.yml y se
 * pueden sobrescribir con argumentos ({@code --provisioner.pool-name=...}) o variables de entorno.
 *
 * @param region               región de AWS donde vive el pool
 * @param poolName             nombre del pool; se usa para encontrarlo en ejecuciones siguientes
 * @param clientName           nombre del cliente de aplicación público (sin secreto)
 * @param passwordsSecret      secreto de Secrets Manager donde se guardan las contraseñas de los usuarios
 * @param groups               grupos del pool: uno por actor del caso de negocio
 * @param users                username (= id en identity.user_account) a su grupo
 * @param accessTokenValidity  vigencia del access token y del ID token
 * @param refreshTokenValidity vigencia del refresh token
 */
@ConfigurationProperties("provisioner")
public record ProvisionerProperties(String region, String poolName, String clientName, String passwordsSecret,
                                    List<GroupSpec> groups, Map<String, String> users, Duration accessTokenValidity,
                                    Duration refreshTokenValidity) {

    public ProvisionerProperties {
        Objects.requireNonNull(region, "provisioner.region es obligatorio");
        Objects.requireNonNull(poolName, "provisioner.pool-name es obligatorio");
        Objects.requireNonNull(clientName, "provisioner.client-name es obligatorio");
        Objects.requireNonNull(passwordsSecret, "provisioner.passwords-secret es obligatorio");
        Objects.requireNonNull(accessTokenValidity, "provisioner.access-token-validity es obligatorio");
        Objects.requireNonNull(refreshTokenValidity, "provisioner.refresh-token-validity es obligatorio");
        groups = groups == null ? List.of() : List.copyOf(groups);
        users = users == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(users));
        requireKnownGroups(groups, users);
    }

    /**
     * Nombres de los grupos declarados.
     */
    public Set<String> groupNames() {
        return groups.stream().map(GroupSpec::name).collect(Collectors.toUnmodifiableSet());
    }

    private static void requireKnownGroups(List<GroupSpec> groups, Map<String, String> users) {
        Set<String> names = groups.stream().map(GroupSpec::name).collect(Collectors.toSet());
        users.forEach((username, group) -> {
            if (!names.contains(group)) {
                throw new IllegalArgumentException("El usuario " + username + " usa el grupo " + group
                        + ", que no está en provisioner.groups");
            }
        });
    }

    /**
     * Grupo de Cognito.
     *
     * @param name        nombre; es el valor que llega en {@code cognito:groups}
     * @param description para quién es el grupo
     * @param precedence  orden entre grupos (menor = más prioritario); no da permisos por sí misma
     */
    public record GroupSpec(String name, String description, int precedence) {

        public GroupSpec {
            Objects.requireNonNull(name, "El grupo necesita un nombre");
        }
    }
}
