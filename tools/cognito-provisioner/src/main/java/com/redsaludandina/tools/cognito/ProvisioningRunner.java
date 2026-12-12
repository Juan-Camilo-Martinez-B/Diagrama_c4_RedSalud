package com.redsaludandina.tools.cognito;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Orquesta el aprovisionamiento: pool, cliente, grupos, contraseñas y usuarios con su grupo, en ese orden. Al
 * terminar imprime los valores que necesita la tarea ECS (ids públicos, nunca contraseñas).
 */
@Component
class ProvisioningRunner implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(ProvisioningRunner.class);

    private final ProvisionerProperties properties;
    private final UserPoolProvisioner pools;
    private final GroupProvisioner groups;
    private final DemoUserProvisioner users;
    private final PasswordVault vault;
    private final DemoPasswords passwords;

    ProvisioningRunner(ProvisionerProperties properties, UserPoolProvisioner pools, GroupProvisioner groups,
                       DemoUserProvisioner users, PasswordVault vault, DemoPasswords passwords) {
        this.properties = properties;
        this.pools = pools;
        this.groups = groups;
        this.users = users;
        this.vault = vault;
        this.passwords = passwords;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        ProvisionedResource pool = pools.ensurePool(properties);
        LOG.info("User pool {}: {}", pool.id(), pool.status());
        ProvisionedResource client = pools.ensureClient(pool.id(), properties);
        LOG.info("Cliente de aplicación {}: {}", client.id(), client.status());

        properties.groups().forEach(group -> LOG.info("Grupo {}: {}", group.name(),
                groups.ensureGroup(pool.id(), group) ? "creado" : "ya existía, actualizado"));

        Map<String, String> stored = passwordsForAllUsers();
        properties.users().forEach((username, group) -> {
            boolean created = users.ensureUser(pool.id(), username, stored.get(username));
            groups.ensureMembership(pool.id(), username, group);
            LOG.info("Usuario {} en {}: {}", username, group, created ? "creado" : "ya existía, sincronizado");
        });

        LOG.info("Listo. Contraseñas en el secreto {}.", properties.passwordsSecret());
        LOG.info("Variables para la tarea ECS: REDSALUD_COGNITO_USER_POOL={} REDSALUD_COGNITO_CLIENT_ID={}",
                pool.id(), client.id());
        LOG.info("Emisor de los tokens: https://cognito-idp.{}.amazonaws.com/{}", properties.region(), pool.id());
    }

    /**
     * Lee las contraseñas guardadas y genera solo las que falten; guarda el secreto únicamente si cambió.
     */
    private Map<String, String> passwordsForAllUsers() {
        Map<String, String> stored = vault.load(properties.passwordsSecret());
        boolean changed = false;
        for (String username : properties.users().keySet()) {
            if (!stored.containsKey(username)) {
                stored.put(username, passwords.next());
                changed = true;
            }
        }
        if (changed) {
            vault.save(properties.passwordsSecret(), stored);
        }
        return stored;
    }
}
