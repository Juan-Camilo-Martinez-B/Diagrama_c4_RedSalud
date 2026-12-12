package com.redsaludandina.tools.cognito;

import java.util.Map;
import java.util.TreeMap;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.ResourceNotFoundException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Guarda las contraseñas de los usuarios de ejemplo en un secreto de Secrets Manager como JSON
 * {@code {"med-1": "...", ...}}. Así nunca pasan por la consola, el repositorio ni los logs, y quien tenga
 * permiso de IAM sobre el secreto puede consultarlas para pedir un token.
 *
 * Reutilizar el secreto en cada ejecución mantiene la idempotencia: las contraseñas existentes no cambian.
 */
final class PasswordVault {

    private static final TypeReference<Map<String, String>> PASSWORDS = new TypeReference<>() {
    };

    private final SecretsManagerClient secretsManager;
    private final JsonMapper json;

    PasswordVault(SecretsManagerClient secretsManager, JsonMapper json) {
        this.secretsManager = secretsManager;
        this.json = json;
    }

    /**
     * Contraseñas guardadas; vacío si el secreto todavía no existe.
     */
    Map<String, String> load(String secretName) {
        try {
            String value = secretsManager.getSecretValue(request -> request.secretId(secretName)).secretString();
            return new TreeMap<>(json.readValue(value, PASSWORDS));
        } catch (ResourceNotFoundException missing) {
            return new TreeMap<>();
        }
    }

    /**
     * Crea el secreto o guarda una versión nueva con todas las contraseñas.
     */
    void save(String secretName, Map<String, String> passwords) {
        String value = json.writeValueAsString(new TreeMap<>(passwords));
        try {
            secretsManager.putSecretValue(request -> request.secretId(secretName).secretString(value));
        } catch (ResourceNotFoundException missing) {
            secretsManager.createSecret(request -> request
                    .name(secretName)
                    .description("Contraseñas de los usuarios de ejemplo del pool de Cognito de RedSalud Andina")
                    .secretString(value)
                    .tags(tag -> tag.key("Project").value("RedSalud-Andina")));
        }
    }
}
