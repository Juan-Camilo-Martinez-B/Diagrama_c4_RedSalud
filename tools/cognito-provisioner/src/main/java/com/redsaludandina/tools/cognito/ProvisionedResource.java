package com.redsaludandina.tools.cognito;

/**
 * Id de un recurso de Cognito y si esta ejecución lo creó o ya existía; solo sirve para el resumen.
 */
record ProvisionedResource(String id, boolean created) {

    static ProvisionedResource created(String id) {
        return new ProvisionedResource(id, true);
    }

    static ProvisionedResource existing(String id) {
        return new ProvisionedResource(id, false);
    }

    String status() {
        return created ? "creado" : "ya existía";
    }
}
