# Cómo publicar una nueva versión del monolito en AWS (ECR + ECS)

Esta guía es para el equipo: cómo construir la imagen Docker del monolito, subirla a ECR con la
convención de versiones acordada y hacer que ECS la empiece a usar.

> **El camino normal ya es automático.** Cada merge a `main` construye la imagen, la sube a ECR con las
> etiquetas `<sha del commit>` y `latest`, registra una revisión nueva de la definición de tarea con la
> imagen fijada por digest y actualiza el servicio (ver la sección CI/CD del README). Las versiones `X.Y.Z`
> se marcan con un tag de git `vX.Y.Z` y el rollback se hace desde **Actions → CD → Run workflow**.
>
> Usa esta guía manual solo como respaldo, por ejemplo si GitHub Actions no está disponible. Si publicas
> a mano, ten en cuenta que el CD registra revisiones que apuntan a un digest fijo: forzar una nueva
> implementación sobre esa revisión vuelve a bajar la misma imagen, no `latest`. Para una publicación
> manual registra una revisión que use `:latest` o, mejor, sube el cambio por PR.

## Convención de versiones

| Etiqueta | Para qué | ¿Se sobrescribe? |
| --- | --- | --- |
| **`latest`** | La que usa ECS. Siempre apunta a la última versión publicada. | Sí, en cada publicación. |
| **`X.Y.Z`** (p. ej. `1.0.1`) | Registro de cada versión, para saber qué corre y poder volver atrás. | No: cada número se usa una sola vez. |

Cada publicación sube **la misma imagen con las dos etiquetas**: `latest` y su número de versión.

- El repositorio de ECR tiene la mutabilidad de etiquetas en **MUTABLE**. Eso permite que `latest`
  se mueva a la imagen nueva. No lo cambies a INMUTABLE.
- La definición de tarea de ECS apunta a `:latest`. Para publicar una versión **no hace falta** crear
  una nueva revisión de la definición de tarea.
- Antes de elegir el número, revisa cuál fue el último en ECR (paso 6) y súbelo: `1.0.1`, `1.0.2`, …
  Usa `1.1.0` si agregaste funcionalidades y `2.0.0` si rompiste la API.

## Datos del entorno

| Dato | Valor |
| --- | --- |
| Cuenta AWS | `215152115229` (DIPLOMADO_1) |
| Región | `us-east-1` |
| Repositorio ECR | `redsalud-andina-b` |
| URI de la imagen | `215152115229.dkr.ecr.us-east-1.amazonaws.com/redsalud-andina-b` |
| Clúster ECS | `ClusterMonolito` |
| Servicio ECS | `Monolito-service-u80loyl8` |
| Definición de tarea | `Monolito` (imagen `...redsalud-andina-b:latest`, puerto 8080) |
| Balanceador | `https://alb-monolito-358104231.us-east-1.elb.amazonaws.com` (HTTPS en 443; el puerto 80 redirige con 301) |
| Certificado | ACM `61da9575-7de5-477e-b5f6-f051104a9f3d`, **autofirmado** importado, vence 2027-12-12 |

---

## 0. Requisitos (una sola vez por equipo de cómputo)

1. **Docker Desktop** instalado y encendido.
2. **AWS CLI v2**:

   ```powershell
   winget install -e --id Amazon.AWSCLI
   ```

   Cierra y vuelve a abrir PowerShell después de instalarla.
3. **Tu propia clave de acceso IAM.** Cada persona usa la suya; nunca compartas claves.
   - Consola → **IAM → Usuarios →** *tu usuario* → pestaña **Credenciales de seguridad** →
     **Crear clave de acceso** → caso de uso **Interfaz de línea de comandos (CLI)**.
   - Guarda el `.csv`: la clave secreta **solo se muestra una vez**.
4. Configura el CLI:

   ```powershell
   aws configure
   ```

   Pon tu Access Key ID, tu Secret Access Key, la región `us-east-1` y el formato `json`.
5. Comprueba que entraste a la cuenta correcta:

   ```powershell
   aws sts get-caller-identity
   ```

   Debe mostrar `"Account": "215152115229"` y tu usuario en el `Arn`.

> Nunca subas claves de AWS al repositorio, a Postman ni a capturas de pantalla. Al terminar el curso,
> desactiva o elimina tu clave en IAM.

---

## 1. Abrir PowerShell en la raíz del repositorio

```powershell
cd <ruta-donde-clonaste>\Diagrama_c4_RedSalud
git pull
```

En esta carpeta deben estar el `Dockerfile` y el `pom.xml` raíz.

## 2. Definir las variables de esta publicación

Cambia `VERSION` por el número nuevo:

```powershell
$REGISTRY = "215152115229.dkr.ecr.us-east-1.amazonaws.com"
$IMAGE    = "$REGISTRY/redsalud-andina-b"
$VERSION  = "1.0.1"
```

## 3. Iniciar sesión de Docker en ECR

```powershell
$pass = aws ecr get-login-password --region us-east-1
docker login --username AWS --password $pass $REGISTRY
```

Debe responder `Login Succeeded`. El aviso `WARNING! Using --password via the CLI is insecure` es
normal. La sesión dura **12 horas**.

> **No uses** `aws ecr get-login-password | docker login --password-stdin ...` en Windows PowerShell 5.1:
> la tubería daña el token y Docker responde `400 Bad Request`. En PowerShell 7 o en Git Bash sí
> funciona.

## 4. Construir la imagen

```powershell
docker build --platform linux/amd64 -t "${IMAGE}:$VERSION" -t "${IMAGE}:latest" .
```

- `--platform linux/amd64` es **obligatorio**: la tarea de ECS corre en `Linux/X86_64`. Si se omite
  en un Mac con chip Apple, la tarea falla con `exec format error`.
- Los dos `-t` ponen las dos etiquetas (`X.Y.Z` y `latest`) a la misma imagen.
- El `.` final indica que el contexto es la carpeta actual. No lo olvides.
- El `Dockerfile` compila con Maven dentro de Docker: no necesitas Java ni Maven instalados.

Al final debe aparecer `naming to ...redsalud-andina-b:latest done`, sin líneas `ERROR`.

**Opcional, pero recomendado:** probarla localmente antes de subirla.

```powershell
docker run --rm -p 9080:8080 "${IMAGE}:latest"
```

Abre `http://localhost:9080/actuator/health`: debe responder `{"status":"UP"}`. Detén el contenedor
con `Ctrl + C`.

## 5. Subir las dos etiquetas

```powershell
docker push "${IMAGE}:$VERSION"
docker push "${IMAGE}:latest"
```

El segundo push es casi instantáneo (`Layer already exists`): solo mueve la etiqueta `latest`. Cada
push termina con `digest: sha256:...`.

## 6. Verificar en ECR

```powershell
aws ecr describe-images --repository-name redsalud-andina-b --region us-east-1 --query "imageDetails[?imageTags].[join(',',imageTags),imagePushedAt]" --output table
```

`latest` y tu `X.Y.Z` deben aparecer **en la misma fila**: son la misma imagen.

> Además de la imagen con etiquetas, Docker Desktop sube entradas sin etiqueta (el manifiesto por
> arquitectura y metadatos de procedencia). Son normales y cuelgan de la imagen etiquetada.

## 7. Hacer que ECS use la imagen nueva

**ECS no vuelve a leer `latest` por su cuenta.** Al arrancar una tarea, resuelve `latest` a un digest
fijo (`sha256:...`) y se queda con él. Para que tome la imagen nueva hay que **forzar una nueva
implementación**.

Por consola: **ECS → Clústeres → `ClusterMonolito` → Servicios → `Monolito-service-u80loyl8` →
Actualizar servicio →** marca **Forzar nueva implementación** → **Actualizar**.

Por CLI:

```powershell
aws ecs update-service --cluster ClusterMonolito --service Monolito-service-u80loyl8 --force-new-deployment --region us-east-1 --query "service.deployments[0].rolloutState"
```

ECS hace un *rolling update*: arranca la tarea nueva, espera a que el balanceador la vea **healthy**
y luego apaga la vieja. Mientras dura verás **2 tareas en ejecución**; es normal. Tarda de 2 a 6
minutos, por los 5 minutos de drenado del grupo de destino.

## 8. Comprobar el despliegue

```powershell
aws ecs describe-services --cluster ClusterMonolito --services Monolito-service-u80loyl8 --region us-east-1 --query "services[0].deployments[].[status,runningCount,rolloutState]" --output table
```

Debe quedar una sola fila: `PRIMARY | 1 | COMPLETED`.

En el navegador:

```
https://alb-monolito-358104231.us-east-1.elb.amazonaws.com/actuator/health
```

> El certificado es **autofirmado** (ACM no emite certificados públicos para un nombre
> `*.elb.amazonaws.com`), así que el navegador avisa "La conexión no es privada": entra en
> *Configuración avanzada → Continuar*. Con `curl` usa `-k`; en Postman desactiva *SSL certificate
> verification*. Si se consigue un dominio propio, pide un certificado ACM con validación DNS y
> reemplázalo en el listener 443 para quitar el aviso.

---

## Volver a una versión anterior (rollback)

Mueve `latest` a la versión buena y fuerza la implementación:

```powershell
$IMAGE = "215152115229.dkr.ecr.us-east-1.amazonaws.com/redsalud-andina-b"
docker pull "${IMAGE}:1.0.0"
docker tag "${IMAGE}:1.0.0" "${IMAGE}:latest"
docker push "${IMAGE}:latest"
aws ecs update-service --cluster ClusterMonolito --service Monolito-service-u80loyl8 --force-new-deployment --region us-east-1
```

## Problemas frecuentes

| Síntoma | Causa | Solución |
| --- | --- | --- |
| `docker login` → `400 Bad Request` | Tubería de PowerShell 5.1 | Usa la variable `$pass` del paso 3. |
| `no basic auth credentials` / `token has expired` en el push | Pasaron más de 12 h desde el login | Repite el paso 3. |
| `denied: ... not authorized to perform ecr:...` | Tu usuario IAM no tiene permiso | Pídelo al profesor o administrador de la cuenta. |
| `failed to connect to the docker API` | Docker Desktop apagado | Ábrelo y espera a que diga *Engine running*. |
| La tarea queda en `STOPPED` con `CannotPullContainerError` | La imagen o la etiqueta no existen, o la tarea no tiene salida a Internet | Revisa el paso 6; la tarea debe tener IP pública. |
| La tarea arranca y se reinicia en bucle | La app no pasa `/actuator/health` | Revisa los logs en **CloudWatch → `/ecs/Monolito`**. |
| Subiste la imagen pero la app no cambió | No forzaste la implementación | Haz el paso 7. |
| El sitio da `503` | El servicio está en 0 tareas o la tarea aún arranca | Revisa el servicio; espera a que el destino esté *healthy*. |

## Detener y encender el servicio

Para pausarlo, **no detengas la tarea**: el servicio la relanzaría. Baja el servicio a 0 tareas:

```powershell
aws ecs update-service --cluster ClusterMonolito --service Monolito-service-u80loyl8 --desired-count 0 --region us-east-1
```

Para encenderlo, `--desired-count 1`. La tarea usa el perfil `aurora`: los datos viven en Aurora y se
conservan al apagarla. Aurora Serverless v2 se pausa sola sin conexiones y la primera tarea tarda unos
segundos más en arrancar mientras reanuda. El balanceador sigue cobrando aunque el
servicio esté en 0.
