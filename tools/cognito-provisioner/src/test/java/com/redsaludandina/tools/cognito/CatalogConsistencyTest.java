package com.redsaludandina.tools.cognito;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;

/**
 * El catálogo de Cognito (application.yml) y los perfiles de identity (migraciones de db/local/identity) se
 * mantienen a mano en dos lugares. Esta prueba falla si se separan: mismo conjunto de usuarios y cada grupo
 * de Cognito corresponde al rol de identity.
 */
class CatalogConsistencyTest {

    private static final Path IDENTITY_PROFILES = Path.of("../../identity/src/main/resources/db/local/identity");

    private static final Map<String, String> ROLE_OF_GROUP = Map.of(
            "pacientes", "PATIENT",
            "medicos-rurales", "RURAL_DOCTOR",
            "especialistas", "SPECIALIST",
            "gestores-red", "NETWORK_MANAGER",
            "auditores", "AUDITOR",
            "administrativos", "ADMINISTRATOR");

    private static final Pattern USER_ROW = Pattern.compile(
            "INSERT INTO identity\\.user_account \\(id, role[^)]*\\) VALUES \\('([^']+)', '([A-Z_]+)'");

    @Test
    void everyCognitoUserHasTheMatchingIdentityProfile() throws IOException {
        ProvisionerProperties catalog = catalog();
        Map<String, String> identity = identityRoles();

        assertThat(catalog.groupNames()).containsExactlyInAnyOrderElementsOf(ROLE_OF_GROUP.keySet());
        assertThat(catalog.users().keySet()).containsExactlyInAnyOrderElementsOf(identity.keySet());
        catalog.users().forEach((username, group) -> assertThat(identity.get(username))
                .as("rol de %s en identity", username).isEqualTo(ROLE_OF_GROUP.get(group)));
    }

    private static ProvisionerProperties catalog() throws IOException {
        StandardEnvironment environment = new StandardEnvironment();
        new YamlPropertySourceLoader().load("catalog", new ClassPathResource("application.yml"))
                .forEach(environment.getPropertySources()::addLast);
        return new Binder(ConfigurationPropertySources.get(environment))
                .bind("provisioner", ProvisionerProperties.class).get();
    }

    private static Map<String, String> identityRoles() throws IOException {
        Map<String, String> roles = new TreeMap<>();
        try (Stream<Path> files = Files.list(IDENTITY_PROFILES)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".sql")).toList()) {
                Matcher row = USER_ROW.matcher(Files.readString(file, StandardCharsets.UTF_8));
                while (row.find()) {
                    roles.put(row.group(1), row.group(2));
                }
            }
        }
        return roles;
    }
}
