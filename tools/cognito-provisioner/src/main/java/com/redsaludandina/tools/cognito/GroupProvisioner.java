package com.redsaludandina.tools.cognito;

import com.redsaludandina.tools.cognito.ProvisionerProperties.GroupSpec;
import java.util.List;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.GroupType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ResourceNotFoundException;

/**
 * Crea los grupos del pool o actualiza su descripción y precedencia si ya existen. Los grupos no llevan rol
 * de IAM: solo sirven para que el access token diga a qué actor pertenece el usuario.
 */
final class GroupProvisioner {

    private final CognitoIdentityProviderClient cognito;

    GroupProvisioner(CognitoIdentityProviderClient cognito) {
        this.cognito = cognito;
    }

    /**
     * Devuelve si esta ejecución creó el grupo.
     */
    boolean ensureGroup(String poolId, GroupSpec group) {
        if (exists(poolId, group.name())) {
            cognito.updateGroup(request -> request.userPoolId(poolId).groupName(group.name())
                    .description(group.description()).precedence(group.precedence()));
            return false;
        }
        cognito.createGroup(request -> request.userPoolId(poolId).groupName(group.name())
                .description(group.description()).precedence(group.precedence()));
        return true;
    }

    /**
     * Deja al usuario solo en {@code group}: lo agrega si falta y lo saca de los demás grupos, así un cambio
     * de actor en el catálogo no le deja permisos viejos.
     */
    void ensureMembership(String poolId, String username, String group) {
        List<String> current = cognito.adminListGroupsForUser(request -> request.userPoolId(poolId).username(username))
                .groups().stream().map(GroupType::groupName).toList();
        if (!current.contains(group)) {
            cognito.adminAddUserToGroup(request -> request.userPoolId(poolId).username(username).groupName(group));
        }
        current.stream().filter(other -> !other.equals(group)).forEach(other -> cognito.adminRemoveUserFromGroup(
                request -> request.userPoolId(poolId).username(username).groupName(other)));
    }

    private boolean exists(String poolId, String groupName) {
        try {
            cognito.getGroup(request -> request.userPoolId(poolId).groupName(groupName));
            return true;
        } catch (ResourceNotFoundException missing) {
            return false;
        }
    }
}
