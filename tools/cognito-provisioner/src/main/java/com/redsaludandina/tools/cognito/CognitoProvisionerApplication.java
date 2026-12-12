package com.redsaludandina.tools.cognito;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Aprovisionador del user pool de Cognito del monolito. Corre una vez desde la línea de comandos con las
 * credenciales AWS de quien lo ejecuta, deja el pool listo y termina; no se despliega ni entra en la imagen.
 *
 * Es idempotente: si el pool, el cliente o un usuario ya existen, los reutiliza. Volver a ejecutarlo solo
 * completa lo que falte.
 */
@SpringBootApplication
@EnableConfigurationProperties(ProvisionerProperties.class)
public class CognitoProvisionerApplication {

    public static void main(String[] args) {
        SpringApplication.run(CognitoProvisionerApplication.class, args);
    }
}
