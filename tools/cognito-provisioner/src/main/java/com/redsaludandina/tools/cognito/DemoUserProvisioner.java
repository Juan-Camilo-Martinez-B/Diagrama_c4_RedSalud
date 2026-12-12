package com.redsaludandina.tools.cognito;

import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.MessageActionType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserNotFoundException;

/**
 * Crea los usuarios de ejemplo con el mismo username que su id en identity (pac-1, med-1, ...), de modo que
 * el claim {@code username} del access token identifica al usuario sin tablas de correspondencia.
 *
 * No se envía correo de bienvenida ({@code SUPPRESS}) y la contraseña queda permanente, así el usuario no
 * queda en FORCE_CHANGE_PASSWORD y puede obtener un token de inmediato.
 */
final class DemoUserProvisioner {

    private final CognitoIdentityProviderClient cognito;

    DemoUserProvisioner(CognitoIdentityProviderClient cognito) {
        this.cognito = cognito;
    }

    /**
     * Garantiza que el usuario exista y tenga la contraseña indicada. Devuelve si esta ejecución lo creó.
     */
    boolean ensureUser(String poolId, String username, String password) {
        boolean created = !exists(poolId, username);
        if (created) {
            cognito.adminCreateUser(request -> request
                    .userPoolId(poolId)
                    .username(username)
                    .messageAction(MessageActionType.SUPPRESS));
        }
        cognito.adminSetUserPassword(request -> request
                .userPoolId(poolId)
                .username(username)
                .password(password)
                .permanent(true));
        return created;
    }

    private boolean exists(String poolId, String username) {
        try {
            cognito.adminGetUser(request -> request.userPoolId(poolId).username(username));
            return true;
        } catch (UserNotFoundException missing) {
            return false;
        }
    }
}
