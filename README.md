# RedSalud Andina

[![CI](https://github.com/Juan-Camilo-Martinez-B/Diagrama_c4_RedSalud/actions/workflows/ci.yml/badge.svg)](https://github.com/Juan-Camilo-Martinez-B/Diagrama_c4_RedSalud/actions/workflows/ci.yml) [![CD](https://github.com/Juan-Camilo-Martinez-B/Diagrama_c4_RedSalud/actions/workflows/cd.yml/badge.svg)](https://github.com/Juan-Camilo-Martinez-B/Diagrama_c4_RedSalud/actions/workflows/cd.yml)

Teleconsulta rural para 14 centros y 9 especialistas. Es un **monolito modular**: siete contextos delimitados, cada uno en su propio módulo Maven, que Spring Boot empaqueta en **un solo JAR ejecutable** (`app/target/redsalud-andina.jar`). Un módulo no ve el dominio, la aplicación ni la infraestructura de otro: eso lo impide el compilador, porque ese código no está en su classpath, y lo vuelven a comprobar **Spring Modulith** (límites entre módulos) y **ArchUnit** (capas dentro de cada módulo).

## Estructura del repositorio

| Carpeta | Qué contiene |
| --- | --- |
| `app/` | El monolito: junta los siete módulos y produce el JAR único que se despliega. |
| `identity/` … `insights/` | Un módulo por contexto delimitado. |
| `shared/`, `identity-api/` | Núcleo de plataforma y el contrato publicado de identidad. |
| `architecture/` | Pruebas de arquitectura: Spring Modulith y ArchUnit. No se despliega. |
| `tools/cognito-provisioner/` | Herramienta Java (Spring Boot + AWS SDK) que crea el user pool de Cognito, su cliente y los usuarios de ejemplo. No se despliega. |
| `.github/` | CI/CD con GitHub Actions: pruebas y arquitectura en cada PR, despliegue automático a ECS al hacer merge a `main`. |
| `deploy/iam/` | Políticas IAM de permisos mínimos: el rol OIDC con el que GitHub despliega y el aprovisionador de Cognito. |
| `deploy/identity/` | Permisos del rol de la tarea sobre el user pool de Cognito (CloudFormation). |
| `deploy/storage/` | Bucket, clave KMS y rol de tarea de los adjuntos clínicos. |
| `deploy/operations/` | Roles de ejecución exclusivos del monolito, alarmas de CloudWatch y limpieza de imágenes en ECR. |
| `deploy/aurora/` | Usuarios de base de datos con permisos mínimos y el script que los aplica en Aurora. |
| `Dockerfile`, `deploy/ecs/` | Imagen del JAR único, [guía de despliegue en ECS con ALB](deploy/ecs/GUIA-DESPLIEGUE-ECS.md) y [cómo publicar una versión nueva en ECR (`latest` + `X.Y.Z`)](deploy/ecs/PUBLICAR-IMAGEN-ECR.md). |
| `postman/` | Colección y entornos (local y ALB). |
| `docs/` | Documentación: ADR, auditoría, BPMN, diagramas C4 y DDD, caso de uso y la presentación. `docs/modulith/` tiene los diagramas C4 y el canvas de cada módulo, generados desde el código. |

## Monolito: un JAR, un proceso

```powershell
mvn -DskipTests package -pl app -am
java -jar app/target/redsalud-andina.jar --spring.profiles.active=local
```

Todo responde en `http://localhost:8080` (salud en `/actuator/health`). Los eventos entre módulos se entregan dentro del proceso; cada módulo conserva su propio esquema en la misma base (`ModuleMigrations` corre Flyway una vez por esquema, con las migraciones en `db/migration/<modulo>`).

Imagen Docker:

```powershell
docker build -t redsalud-andina .
docker run --rm -p 8080:8080 redsalud-andina
```

En Postman, usa el entorno `RedSalud-Andina-aws.postman_environment.json` cuyo `baseUrl` apunta a la URL pública de CloudFront; cámbialo si el monolito corre en otro sitio.

Subir una versión nueva a AWS es automático: cada merge a `main` construye la imagen y la despliega en ECS (sección [CI/CD](#cicd)). El procedimiento manual queda como respaldo en [deploy/ecs/PUBLICAR-IMAGEN-ECR.md](deploy/ecs/PUBLICAR-IMAGEN-ECR.md).

Cada módulo todavía puede arrancarse solo, como servicio, con su JAR `-boot` y su puerto propio (tabla siguiente y `scripts/run-local.ps1`).

## Módulos (y su puerto cuando corren como servicio aparte)

| Servicio | Puerto local | Qué hace |
| --- | --- | --- |
| identity | 8081 | Perfiles, roles y la decisión de acceso. `POST /api/access-checks` responde 204 o 403. |
| scheduling | 8082 | Cupos del especialista y su reserva. |
| episode | 8083 | Atención clínica, adjuntos y sincronización offline. |
| prescription | 8088 | Receta y el aviso a la farmacia. |
| referral | 8085 | Interconsulta entre el centro rural y el especialista. |
| legacy | 8086 | Historial del sistema anterior, leído a través de su capa anticorrupción. |
| insights | 8087 | Quién vio un recurso, quién fue rechazado y los indicadores de uso. |

El módulo `shared` es el núcleo de plataforma: reloj, unidad de trabajo, outbox, inbox, serialización de eventos y seguridad. No atiende un caso de uso. `identity-api` es el único contrato Java entre servicios: el cliente con el que episodio y legado piden autorización. `architecture` no se despliega; corre Spring Modulith y ArchUnit sobre los JAR de los demás.

## Dentro de cada servicio

```
com.redsaludandina.<servicio>.api                          controladores HTTP
com.redsaludandina.<servicio>.internal.application         comandos y consultas
com.redsaludandina.<servicio>.internal.domain              modelo y reglas
com.redsaludandina.<servicio>.internal.infrastructure      persistencia, mensajería, ACL
```

La API puede llamar a la aplicación. No puede depender del dominio ni de la infraestructura. El dominio no usa Spring ni JPA. La aplicación no usa Spring, JPA ni infraestructura. Otro módulo solo puede usar lo que este expone como interfaz con nombre y aquel declaró (siguiente sección).

El JAR ejecutable lleva el clasificador `boot`. El JAR sin clasificador es el que compilan los demás módulos y el que lee ArchUnit.

```
java -jar identity/target/identity-0.0.1-SNAPSHOT-boot.jar --spring.profiles.active=local
```

## Límites entre módulos (Spring Modulith)

Para Spring Modulith cada subpaquete directo de `com.redsaludandina` es un **módulo**. Cada uno declara en su `package-info.java` con quién puede hablar, y lo que expone se marca con `@NamedInterface`:

```java
@ApplicationModule(
        displayName = "Episodio clínico",
        allowedDependencies = {
                "shared :: domain", "shared :: application", "shared :: cqrs", "shared :: messaging",
                "shared :: events", "shared :: messaging-infrastructure", "shared :: outbox", "shared :: web",
                "identity :: client"
        })
package com.redsaludandina.episode;
```

- **`shared` no es abierto.** Expone nueve interfaces con nombre: bloques de dominio y aplicación (`domain`, `application`, `cqrs`, `messaging`), el Lenguaje Publicado (`events`) y la infraestructura común (`messaging-infrastructure`, `outbox`, `inbox`, `web`). La configuración de AWS y el cableado interno no los puede usar nadie más.
- **Identidad publica solo `identity :: client`**, el cliente de `POST /api/access-checks`. Lo usan episodio y legado.
- Ningún módulo puede depender de `legacy`, y `shared` no puede depender de ningún módulo.

El porqué de esta división (cómo lo hacen Shopify, Kamil Grzybek y la guía del patrón Shared Kernel) está en el [ADR-005](docs/adr/ADR-005-spring-modulith.md).

Los diagramas de `docs/modulith/` (`components.puml` con todos los módulos, `module-<nombre>.puml` y `module-<nombre>.adoc` por módulo) los regenera `mvn test`. Si cambian los límites, el diagrama cambia en el mismo PR.

## Cómo se hablan

Cada escritura deja el evento en el outbox del servicio, dentro de la misma transacción. Un relevo lo publica cada 2 segundos.

En local el bus entrega el evento a los consumidores del mismo proceso y después hace `POST /api/events` a los servicios suscritos. El receptor lo entrega a sus consumidores y no lo reenvía. Si el suscriptor no responde, el mensaje sigue en el outbox y el relevo lo reintenta. El inbox del suscriptor descarta el duplicado.

| Evento | Quién lo publica | Quién lo recibe |
| --- | --- | --- |
| SlotBooked | scheduling | referral, insights |
| PatientAttended | episode | referral, insights |
| ClinicalRead | episode, legacy | insights |
| ClinicalValueDiscarded | episode | insights |
| AccessDenied | identity | insights |
| ReferralRequested, ReferralClosed | referral | insights |
| PrescriptionSigned | prescription | la farmacia del mismo proceso |

La autorización no es un evento. Episodio y legado llaman `POST /api/access-checks` en identidad. Identidad evalúa la política en su propia transacción: si niega, el `AccessDenied` ya quedó registrado cuando responde 403.

Con el perfil `aws` el mismo outbox publica en SQS FIFO (grupo `contexto:agregado`). La farmacia pasa a otra cola SQS. La auditoría de insights pasa a S3 Object Lock. Los JWT los emite Cognito. El dominio no cambia.

## Recorrido de una teleconsulta

1. El especialista publica cupos y el médico rural reserva uno. La interconsulta se entera de la reserva cuando llega `SlotBooked`.
2. El médico abre el episodio. El servicio pide autorización a identidad con el paciente y el centro, y deja `ClinicalRead` para la auditoría.
3. La atención puede cerrarse en línea o llegar después, en un lote offline con `Idempotency-Key`. El mismo lote devuelve la misma respuesta. Otro cuerpo con la misma clave responde 422. Lo clínico se fusiona por last-writer-wins y el valor descartado viaja en `ClinicalValueDiscarded`. Un cupo o una firma que exigen el servidor vuelven `REQUIRES_SERVER`.
4. La receta se redacta y se firma. La farmacia de ese mismo servicio la recibe.
5. La interconsulta se cierra cuando el paciente fue atendido.
6. El historial previo se lee en legado. La respuesta trae `X-Data-Freshness`: copia vigente, copia vencida que se refresca, o el legado directo. Si el legado no responde y hay copia vieja, se conserva esa copia.
7. Insights responde quién vio el recurso, quién fue rechazado y el detalle del conflicto. El administrador no tiene acceso clínico; su intento queda como `ACCESS_DENIED`.

## Arranque local

Hace falta JDK 21. En PowerShell, desde esta carpeta:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
.\scripts\run-local.ps1
```

El script compila los JAR y abre una ventana por servicio, con el perfil `local`. Ese perfil usa H2 en memoria, los usuarios de la red del caso (`med-1` … `med-14`, `esp-1` … `esp-9`, `pac-1` … `pac-10`, `ges-1`, `ges-2`, `aud-1`, `admin-1`) y credenciales de AWS ficticias para firmar URLs de adjuntos sin salir a la red.

Para un solo servicio:

```powershell
mvn -pl identity spring-boot:run "-Dspring-boot.run.profiles=local"
```

La salud de cada uno está en `http://localhost:<puerto>/actuator/health`.

Identidad tiene que estar arriba antes de que episodio o legado autoricen. Si un suscriptor arranca tarde, el outbox reintenta solo.

## Pruebas

```powershell
mvn test
```

Cada módulo trae sus pruebas de dominio. `architecture` trabaja **por módulos, no por paquetes**: todas sus reglas salen del modelo de Spring Modulith (`Modules`), así que ninguna prueba repite a mano la lista de contextos y un módulo nuevo queda cubierto solo.

| Prueba | Qué revisa |
| --- | --- |
| `ModularityTest` | `ApplicationModules.verify()`: sin ciclos, sin usar el interior de otro módulo y solo dependencias declaradas. |
| `ModuleImportsTest` | Lee los `import` del código fuente y resuelve cada uno al módulo dueño del tipo. Si cruza de módulo, el tipo debe estar en una interfaz con nombre declarada. Atrapa constantes copiadas por el compilador (`import static`) e imports con comodín, que el bytecode no muestra. |
| `CqrsAndHexagonalTest` | Por módulo: dominio puro, aplicación sin frameworks, la API no ve el interior, entidades JPA en infraestructura y las interfaces con nombre no filtran tipos internos. Además, CQRS: los comandos no devuelven datos y las consultas no tocan el lado de escritura. |
| `AntiCorruptionLayerTest` | La capa anticorrupción no sale de legado y ningún módulo depende de legado. |
| `ModuleDocumentationTest` | Regenera `docs/modulith/`. |

Checkstyle corta el build si un método supera complejidad ciclomática 5.

Postman está en `postman/`. Se importan por separado la colección `RedSalud-Andina.postman_collection.json` y el entorno `RedSalud-Andina-local.postman_environment.json`. El entorno seleccionado aporta la URL de cada servicio. La colección se ejecuta en orden, con los siete procesos en marcha. Las peticiones que dependen de un evento esperan `relayWaitMs` (5 s).

## CI/CD

Todo cambio entra a `main` por pull request. `main` está protegida: no se puede hacer merge hasta que pasan los tres checks del CI, y no se permite `push --force`.

```
PR a main ──► CI ─┬─ Pruebas de los modulos              (dominio, Checkstyle, arranque del monolito)
                  ├─ Arquitectura (Spring Modulith + ArchUnit)   (límites entre módulos, capas, docs/modulith)
                  └─ Imagen Docker                        (el Dockerfile construye)
                         │ los tres en verde
merge a main ──► CD ──► CI otra vez ──► imagen a ECR (<sha> + latest) ──► revisión nueva de la
                         definición de tarea (imagen por digest) ──► ECS rolling update ──► smoke test
```

**Arquitectura como puerta de entrada.** El check de arquitectura corre `ModularityTest`, `ModuleImportsTest` y las reglas de capas por módulo. Un PR que acopla un módulo con el interior de otro, que usa un módulo sin declararlo o que rompe la pureza del dominio no puede entrar. También falla si los límites cambiaron y el PR no trae los diagramas de `docs/modulith` regenerados.

**El clúster carga solo la última versión.** ECS no vuelve a leer `latest` por su cuenta, así que el CD no depende de esa etiqueta: registra una revisión nueva de [`deploy/ecs/task-definition.json`](deploy/ecs/task-definition.json) con la imagen fijada por su digest (`…@sha256:…`) y actualiza el servicio `Monolito-service-u80loyl8`. Así cada revisión dice exactamente qué imagen corre. Si la tarea nueva no queda sana detrás del ALB, el *circuit breaker* del servicio vuelve solo a la revisión anterior y el workflow falla.

| Quiero… | Cómo |
| --- | --- |
| Desplegar | Merge del PR a `main`. Tarda unos minutos; el avance se ve en **Actions → CD**. |
| Marcar una versión oficial | `git tag v1.1.0` sobre un commit de `main` ya desplegado y `git push origin v1.1.0`. La imagen de ese commit recibe la etiqueta `1.1.0` en ECR, sin reconstruirla. |
| Volver a una versión anterior | **Actions → CD → Run workflow**, con la etiqueta de la imagen (SHA completo del commit o `X.Y.Z`). |
| Cambiar CPU, memoria o variables del contenedor | Editar `deploy/ecs/task-definition.json` en un PR; el siguiente despliegue la registra. |

**Seguridad.** GitHub no guarda llaves de AWS. El job de despliegue pide un token OIDC y asume el rol `github-actions-redsalud-deploy`, que solo acepta el environment `production` de este repositorio. Ese environment solo admite `main` y los tags `v*`. El rol solo puede subir imágenes a `redsalud-andina-b` y actualizar el servicio del monolito: otro clúster, otro repositorio o borrar recursos quedan negados. La configuración que no es secreta (región, clúster, servicio, URL) son *variables* del repositorio. El rol se crea o actualiza con:

```powershell
powershell -ExecutionPolicy Bypass -File deploy\iam\setup-github-oidc.ps1
```

**Smoke test por HTTPS.** Al terminar cada despliegue, el CD exige `200` con `"status":"UP"` en `https://doc782qwgzkfb.cloudfront.net/actuator/health` (variable `APP_URL` del repositorio). El certificado se valida con las CA públicas, sin excepciones.

### HTTPS con certificado de confianza

```
navegador ──HTTPS──► CloudFront ──VPC Origin (red privada, HTTP)──► ALB interno ──► tarea ECS :8080
```

La URL pública es **https://doc782qwgzkfb.cloudfront.net**. Ninguna CA emite certificados públicos para `*.elb.amazonaws.com`, así que un ALB expuesto con ese nombre solo puede usar uno autofirmado y el navegador advierte. CloudFront trae un certificado de Amazon para su propio dominio y lo renueva solo.

- **El tramo interno va por HTTP y no pasa por internet.** CloudFront tampoco acepta certificados autofirmados en el origen. Por eso llega por un *VPC Origin* a un ALB interno, sin dirección pública, en subredes sin ruta de salida. Su grupo de seguridad solo admite a CloudFront.
- **Sin caché.** Las respuestas son datos clínicos por usuario: la distribución usa `CachingDisabled` y reenvía `Authorization` y los demás encabezados. También agrega HSTS y redirige HTTP a HTTPS.

Todo está en [`deploy/cloudfront/https-edge.yml`](deploy/cloudfront/https-edge.yml). La cuenta exige la etiqueta `Estudiante` con el usuario de quien crea el recurso:

```powershell
$user = (aws sts get-caller-identity --query Arn --output text).Split('/')[-1]
aws cloudformation deploy --region us-east-1 --stack-name redsalud-monolito-https --template-file deploy\cloudfront\https-edge.yml --tags "Estudiante=$user"
```

El servicio ECS debe tener asociado el grupo de destino `tg-monolito-interno` (salida `TargetGroupArn` del stack). No borres el stack sin quitarlo antes del servicio.

Dependabot propone cada semana actualizaciones de las acciones, de Maven y de la imagen base, y cada una pasa por el mismo CI.

## Datos

Cada servicio es dueño de su esquema (`identity`, `scheduling`, `episode`, `prescription`, `referral`, `legacy`, `insights`). Flyway guarda su historial dentro de ese esquema, así varios servicios pueden compartir una base Aurora sin pisarse. En local cada proceso usa su propia base H2.

El monolito tiene tres perfiles:

| Perfil | Base de datos | Eventos, farmacia, auditoría, seguridad | Dónde se usa |
| --- | --- | --- | --- |
| `local` | H2 en memoria | En proceso, sin Cognito | Desarrollo y pruebas |
| `aurora` | Aurora PostgreSQL | En proceso, con Cognito (JWT) | La tarea ECS actual (`ClusterMonolito`) |
| `aws` | Aurora PostgreSQL | SQS, S3 Object Lock y Cognito | Cuando existan esos recursos |

Los perfiles `aurora` y `aws` no traen valores por defecto: si falta una variable, la aplicación no arranca en vez de caer en H2 sin avisar.

### Aurora en ECS

La tarea se conecta al clúster `diplomado-aurora` (base `appdb`) con TLS (`sslmode=require`). Toda la configuración vive en [`deploy/ecs/task-definition.json`](deploy/ecs/task-definition.json) y la aplica el CD; un cambio hecho a mano en la consola lo borra el siguiente despliegue.

- `REDSALUD_DB_URL` va en `environment`. Los usuarios y contraseñas van en `secrets` y salen de Secrets Manager. Nunca están en el repositorio ni en la definición de tarea.
- La tarea usa su propio rol, `redsalud-monolito-execution`, que solo descarga la imagen del monolito, escribe en `/ecs/Monolito` y lee los secretos de `redsalud_app` y `redsalud_migrator`. No puede leer el del maestro ([Roles y alarmas](#roles-y-alarmas)).
- Aurora Serverless v2 se pausa sin conexiones y tarda unos 15 s en reanudar; Flyway, que abre la primera conexión, y Hikari reintentan hasta unos 2 minutos.
- Flyway es el único dueño del esquema. La aplicación no arranca si `spring.jpa.hibernate.ddl-auto` (o `SPRING_JPA_HIBERNATE_DDL_AUTO`) vale algo distinto de `none` o `validate` ([`SchemaOwnershipGuard`](app/src/main/java/com/redsaludandina/SchemaOwnershipGuard.java)): una revisión creada a mano con `update` convirtió todas las columnas de texto de Aurora a `varchar(255)`, y las migraciones `V2`/`V1100__restore_column_types` las devolvieron a su tipo.
- Flyway crea un esquema por módulo. Con el perfil `aurora` también aplica los perfiles de ejemplo de `identity` (rol, centro, especialidad), cuyos ids coinciden con los usuarios de Cognito.

**Usuarios de base de datos.** La aplicación no entra con el usuario maestro. Cada uno tiene solo los permisos que necesita ([`database-roles.sql`](deploy/aurora/database-roles.sql)):

| Usuario | Secreto | Quién lo usa | Permisos |
| --- | --- | --- | --- |
| `redsalud_app` | `redsalud-andina/aurora-app` | La aplicación (Hikari) | Leer y escribir filas de los siete esquemas. No puede crear, modificar, vaciar ni borrar tablas, ni ver el historial de Flyway. |
| `redsalud_migrator` | `redsalud-andina/aurora-migrator` | Flyway, al arrancar | Dueño de los siete esquemas: crea y modifica tablas, y puede crear el esquema de un módulo nuevo. |
| `postgres` | `redsalud-andina/aurora` | Administración manual | Maestro del clúster. La tarea del monolito no recibe su contraseña. |

Las tablas que crean las migraciones nuevas quedan accesibles para `redsalud_app` sin hacer nada más. Las dos contraseñas llegan a la misma tarea ECS: esto limita lo que puede hacer una falla de la aplicación, como una inyección SQL, pero no a quien controle el contenedor. Separarlas del todo exige correr Flyway en una tarea aparte.

El grupo de seguridad de Aurora solo admite conexiones de red desde las tareas del monolito, así que este script aplica el SQL en una tarea temporal de Fargate y comprueba los permisos. Es idempotente:

```powershell
powershell -ExecutionPolicy Bypass -File deploy\aurora\apply-database-roles.ps1
```

El clúster también tiene activa la **Data API**, que ejecuta SQL por HTTPS sin pasar por ese grupo de seguridad. Exige credenciales de AWS con permiso `rds-data` y lectura de uno de los secretos. El monolito no la usa.

**Hasta dónde llega el rollback.** El de **Actions → CD** sirve desde la versión `c15de71` (PR #16), la primera que usa estos usuarios. Una imagen anterior correría Flyway con `redsalud_app`, sin permisos para migrar: la tarea no arrancaría y el *circuit breaker* volvería a la revisión en curso. Para deshacer un cambio más antiguo, reviértelo con un commit nuevo.

**Rotar una contraseña.** Los secretos no rotan solos: la tarea lee la contraseña al arrancar y una rotación automática la dejaría sin poder abrir conexiones nuevas. Para rotar la de `redsalud_app` (o la de `redsalud_migrator`, cambiando el nombre y el usuario), genera una nueva en el secreto, aplícala en Aurora y fuerza un despliegue. Nunca se imprime:

```powershell
$pw = aws secretsmanager get-random-password --password-length 40 --exclude-punctuation --query RandomPassword --output text
$json = (@{username = "redsalud_app"; password = $pw} | ConvertTo-Json -Compress) -replace '"', '\"'
aws secretsmanager put-secret-value --secret-id redsalud-andina/aurora-app --secret-string $json --query Name
Remove-Variable pw, json
powershell -ExecutionPolicy Bypass -File deploy\aurora\apply-database-roles.ps1
aws ecs update-service --cluster ClusterMonolito --service Monolito-service-u80loyl8 --force-new-deployment
```

La del maestro se cambia igual en el secreto `redsalud-andina/aurora` (usuario `postgres`), pero se aplica con `aws rds modify-db-cluster --master-user-password` y no necesita desplegar.

### Roles y alarmas

[`deploy/operations/roles-and-alarms.yml`](deploy/operations/roles-and-alarms.yml) crea dos roles separados, para que la contraseña maestra no esté al alcance del servicio:

| Rol | Quién lo usa | Secretos que lee |
| --- | --- | --- |
| `redsalud-monolito-execution` | La tarea del monolito | `aurora-app` y `aurora-migrator` |
| `redsalud-monolito-database-admin` | `apply-database-roles.ps1` | Los anteriores y el del maestro |

GitHub Actions solo puede entregar a ECS el primero y el rol de tarea `redsalud-monolito-task` ([Adjuntos en S3](#adjuntos-en-s3)).

| Alarma | Se activa cuando |
| --- | --- |
| `monolito-sin-tareas-sanas` | No hay ninguna tarea sana durante 3 minutos |
| `monolito-errores-5xx` | La aplicación responde 5 o más errores 5xx en 5 minutos |
| `monolito-memoria-alta` | La tarea usa más del 85 % de la memoria durante 10 minutos |
| `monolito-aurora-al-limite` | Aurora usa más del 90 % de su capacidad máxima durante 15 minutos |

Todas avisan al tema SNS `redsalud-monolito-alarmas`. Para recibirlas por correo, cada persona se suscribe y acepta el mensaje de confirmación; las direcciones no se guardan en el repositorio:

```powershell
aws sns subscribe --region us-east-1 --topic-arn arn:aws:sns:us-east-1:215152115229:redsalud-monolito-alarmas --protocol email --notification-endpoint TU_CORREO
```

Para aplicar un cambio en la plantilla:

```powershell
$user = (aws sts get-caller-identity --query Arn --output text).Split('/')[-1]
aws cloudformation deploy --region us-east-1 --stack-name redsalud-monolito-operaciones --template-file deploy\operations\roles-and-alarms.yml --capabilities CAPABILITY_NAMED_IAM --tags "Estudiante=$user" "Project=RedSalud-Andina"
```

**Imágenes.** El repositorio `redsalud-andina-b` de ECR analiza las vulnerabilidades de los paquetes del sistema de cada imagen al subirla (no las de las librerías Java) y conserva las 30 más recientes ([`ecr-lifecycle-policy.json`](deploy/operations/ecr-lifecycle-policy.json)). El `Dockerfile` instala los parches de Ubuntu en cada construcción, con una capa que el pipeline renueva cada día.

### Adjuntos en S3

Los exámenes e imágenes no pasan por la API: el dispositivo los envía directo a S3 con un enlace temporal que firma el servidor.

```
1. GET  /episodes/{id}/attachments/{adjunto}/upload-link?sha256=...   la API autoriza y firma el enlace
2. PUT  <enlace>, con los encabezados que devolvió el paso 1          el archivo va directo a S3
3. POST /episodes/{id}/attachments                                    la API lo asocia al episodio
4. GET  /episodes/{id}/attachments/{adjunto}?reason=...               audita la lectura y firma la descarga
```

[`deploy/storage/attachments.yml`](deploy/storage/attachments.yml) crea el bucket `redsalud-monolito-attachments-<cuenta>`, su clave KMS y el rol `redsalud-monolito-task`, con el que la tarea firma los enlaces.

- **Enlaces de 10 minutos.** Llevan firmados el cifrado KMS y la huella SHA-256: S3 rechaza un archivo distinto al anunciado.
- **Un adjunto no se reemplaza.** S3 responde 412 si ya existe. Una corrección se sube como adjunto nuevo. Si una subida se reintenta y devuelve 412, el archivo ya había llegado.
- **Permisos mínimos.** El rol solo lee y escribe bajo `episodes/`; no puede listar ni borrar.
- **Bucket.** Privado, solo HTTPS, cifrado y con versiones; las versiones reemplazadas o eliminadas se borran a los 30 días. El bucket y la clave se conservan aunque se borre el stack.

Límites actuales: el enlace no fija un tamaño máximo, y la API no comprueba que el archivo haya llegado a S3 al asociarlo, porque en modo sin conexión puede subirse después.

```powershell
$user = (aws sts get-caller-identity --query Arn --output text).Split('/')[-1]
aws cloudformation deploy --region us-east-1 --stack-name redsalud-monolito-adjuntos --template-file deploy\storage\attachments.yml --capabilities CAPABILITY_NAMED_IAM --tags "Estudiante=$user" "Project=RedSalud-Andina"
```

## Autenticación con Cognito (JWT)

Con los perfiles `aurora` y `aws`, toda petición exige un access token de Cognito, salvo `/auth/...` (registro e inicio de sesión) y `/actuator/health`, que consultan el ALB y el health check de la tarea. Cognito emite el token; el monolito es un *resource server* sin estado que solo lo verifica. La autorización tiene dos capas: el **grupo de Cognito** decide qué operaciones puede invocar cada actor, e `identity` decide la parte fina (rol, centro, paciente relacionado) y la audita.

**Qué se valida en cada petición** ([`SecurityConfiguration`](shared/src/main/java/com/redsaludandina/shared/infrastructure/web/SecurityConfiguration.java)):

| Comprobación | Por qué |
| --- | --- |
| Firma RS256 contra el JWKS público del pool | Que el token lo emitió este pool y no fue alterado. |
| Emisor (`iss`) y vigencia (`exp`) | Que no viene de otro pool y no ha vencido. |
| `token_use = access` | El ID token también está firmado, pero describe al usuario; no autoriza llamadas a la API. |
| `client_id` del cliente configurado | El access token de Cognito no trae `aud`; así no se aceptan tokens de otra aplicación del pool. |

El usuario autenticado sale del claim `username`, no de `sub`: en Cognito `sub` es un UUID del pool, mientras que `identity` guarda a cada usuario por su id (`med-1`, `esp-1`...). El aprovisionador crea cada usuario con ese id como username. Con Cognito activo, el encabezado `X-User-Id` se ignora, así nadie puede hacerse pasar por otro.

Episode y legacy piden autorización a `identity` por HTTP (`POST /api/access-checks`). Esa llamada reenvía el access token ya verificado de la petición en curso, así `identity` autentica con la misma identidad del usuario.

### Grupos y acceso por endpoint

Cada actor del caso es un grupo del pool. El grupo llega en el claim `cognito:groups` del access token y se convierte en la autoridad `GROUP_<nombre>` ([`CognitoGroupsConverter`](shared/src/main/java/com/redsaludandina/shared/infrastructure/web/CognitoGroupsConverter.java)). Cada endpoint declara con `@PreAuthorize` qué grupos acepta. Esa seguridad por método solo se activa con Cognito ([`MethodSecurityConfiguration`](shared/src/main/java/com/redsaludandina/shared/infrastructure/web/MethodSecurityConfiguration.java)); el perfil `local` no la aplica.

| Grupo | Rol en `identity` | Usuarios |
| --- | --- | --- |
| `medicos-rurales` | `RURAL_DOCTOR` | `med-1` … `med-14`, uno por centro (`centro-a` … `centro-n`) |
| `especialistas` | `SPECIALIST` | `esp-1` … `esp-9`: Cardiología, Pediatría, Ginecología y obstetricia, Medicina interna, Dermatología, Psiquiatría, Neurología, Endocrinología, Ortopedia y traumatología |
| `pacientes` | `PATIENT` | `pac-1` … `pac-10`; `med-k` y `esp-k` tienen relacionado a `pac-k` |
| `gestores-red` | `NETWORK_MANAGER` | `ges-1`, `ges-2` |
| `auditores` | `AUDITOR` | `aud-1` |
| `administrativos` | `ADMINISTRATOR` | `admin-1` |

| Operación | Grupos |
| --- | --- |
| Publicar cupos de agenda | especialistas, gestores-red |
| Reservar cupo | medicos-rurales, gestores-red |
| Consultar cupos | medicos-rurales, especialistas, gestores-red |
| Abrir episodio, adjuntar, enlace de subida, sincronizar modo degradado | medicos-rurales |
| Registrar atención, cerrar episodio | medicos-rurales, especialistas |
| Recetas: crear, agregar medicamento, firmar | especialistas |
| Estado de la receta | especialistas, medicos-rurales |
| Solicitar interconsulta | medicos-rurales, gestores-red |
| Cerrar interconsulta | gestores-red, especialistas |
| Alertas de interconsultas, indicadores de uso | gestores-red |
| Registro de accesos | auditores |
| Leer episodio, adjunto o historia del legado | cualquier usuario con grupo |
| Registro, inicio de sesión y recuperación (`/auth/...`) | público |
| `/api/events` | nadie (el monolito entrega los eventos en proceso) |

El grupo es solo la primera capa. Leer o modificar un episodio existente (notas, adjuntos, cierre) exige además que `identity` autorice el acceso a **ese** episodio: un médico rural necesita que sea de su centro y tener relación con el paciente; un especialista, la relación con el paciente. Si no, la API responde 403 y la negación queda auditada.

En la sincronización sin conexión la regla se aplica a cada cambio por separado: el que no tiene acceso sale `REJECTED` con código `FORBIDDEN`, para que el dispositivo no lo reintente, y los demás del lote se guardan. Abrir un episodio nuevo solo exige el grupo.

Las lecturas clínicas quedan abiertas a cualquier usuario con grupo a propósito: la decide `identity`, que niega a quien no tiene relación con el paciente (y por rol a gestores, auditores y administrativos) y **deja ese intento en el registro de accesos**. Si el grupo cortara antes, el intento no quedaría auditado.

Dos pruebas mantienen esto en orden. [`EndpointAuthorizationTest`](architecture/src/test/java/com/redsaludandina/architecture/EndpointAuthorizationTest.java) exige que todo endpoint tenga `@PreAuthorize` y que solo nombre grupos del catálogo. [`CatalogConsistencyTest`](tools/cognito-provisioner/src/test/java/com/redsaludandina/tools/cognito/CatalogConsistencyTest.java) comprueba que los usuarios de Cognito y los perfiles de `identity` (migraciones de `db/local/identity`, cargadas en Aurora por Flyway) sean los mismos y que cada grupo corresponda al rol.

### Registro e inicio de sesión

`identity` publica las operaciones de cuenta. Cognito guarda la contraseña, envía los códigos y emite los tokens; Aurora guarda el correo y el perfil. La contraseña nunca se guarda en la base.

| Operación (`POST`) | Qué hace | Respuesta |
| --- | --- | --- |
| `/auth/sign-up` | Registra un correo y envía el código | 202 con `signUpId` |
| `/auth/sign-up/{signUpId}/code` | Reenvía el código | 202 |
| `/auth/sign-up/{signUpId}/confirmation` | Confirma el código, da el grupo `pacientes` y crea el perfil | 204 |
| `/auth/login` | Entra con el correo, o con el id de un usuario de ejemplo (`med-1`) | 200 con los tokens |
| `/auth/refresh` | Entrega otro access token | 200 |
| `/auth/logout` | Revoca el refresh token | 204 |
| `/auth/password-recovery` | Envía un código para cambiar la contraseña | 202 |
| `/auth/password-reset` | Cambia la contraseña y cierra las sesiones abiertas | 204 |

Un código equivocado o vencido responde 409 `INVALID_CODE`; unas credenciales rechazadas, 401; demasiados intentos, 429.

- **Solo se registran pacientes.** Médicos, especialistas y demás personal los crea el aprovisionador.
- **El id lo genera el servidor.** Un paciente lee la historia que lleva su id, así que no puede elegirlo.
- **Cada registro lleva su propio `signUpId`.** Si alguien registra el correo de otra persona, no cambia la contraseña ni el intento de su dueño.
- **Un correo ya registrado recibe la misma respuesta** que uno nuevo, para no revelar quién tiene cuenta.
- **Sin grupo no se entra.** El cliente de Cognito es público y cualquiera puede crear una cuenta directamente en el pool; como el grupo lo pone `identity` al confirmar, esa cuenta recibe 403 en toda la API.
- **Confirmar se puede repetir.** Cognito y Aurora no comparten transacción: si algo falla a mitad, reenviar la confirmación termina el registro.

Límites actuales: el correo incluido en Cognito permite unos 50 envíos al día (para más hace falta Amazon SES); tras cerrar sesión, el access token ya emitido sirve hasta que vence (60 minutos); y un paciente nuevo no tiene médicos relacionados, porque aún no hay una operación para crear esa relación.

En el perfil `local` no hay Cognito ni correo: las cuentas viven en memoria y el código siempre es `000000`.

Los permisos del rol de la tarea sobre el pool están en [`deploy/identity/accounts.yml`](deploy/identity/accounts.yml):

```powershell
aws cloudformation deploy --stack-name redsalud-monolito-cuentas --template-file deploy/identity/accounts.yml --parameter-overrides UserPoolId=us-east-1_mqBxduh5C --capabilities CAPABILITY_IAM --tags Project=RedSalud-Andina Estudiante=<tu-usuario-IAM>
```

Para probar el registro en Postman, escribe `signUpEmail` y `signUpPassword` en el entorno, envía *Sign up*, copia en `signUpCode` el código que llega al correo y envía *Confirm sign up* y *Login*. Sin esos valores, la carpeta 09 omite el registro y prueba la sesión con el médico de ejemplo.

### Crear o actualizar el pool

El pool lo crea [`tools/cognito-provisioner`](tools/cognito-provisioner), una aplicación Spring Boot de línea de comandos con AWS SDK v2. Usa las credenciales del AWS CLI de quien lo ejecuta (permisos mínimos en [`deploy/iam/cognito-provisioner-policy.json`](deploy/iam/cognito-provisioner-policy.json)). Es idempotente: si el cliente, un grupo o un usuario ya existen, los reutiliza; si el pool existe, le aplica la configuración del código; y deja a cada usuario solo en el grupo que dice el catálogo ([`application.yml`](tools/cognito-provisioner/src/main/resources/application.yml)).

```powershell
mvn -B -pl tools/cognito-provisioner -am package -DskipTests
java -jar tools/cognito-provisioner/target/cognito-provisioner.jar
```

| Recurso | Valor | Configuración |
| --- | --- | --- |
| User pool | `redsalud-andina-monolith` (`us-east-1_mqBxduh5C`) | Registro abierto con código al correo, username sin distinguir mayúsculas, contraseñas de 12+ caracteres con los cuatro tipos, recuperación por correo verificado, protección contra borrado. |
| Cliente | `redsalud-andina-api` (`artokg9jfrpu5r3v8gul30c1h`) | Público, sin secreto. `USER_PASSWORD_AUTH`, SRP y refresh. Access token de 60 min, refresh de 24 h. Oculta si un usuario existe y permite revocar tokens. |
| Grupos | Los 6 de la tabla anterior | Sin rol de IAM: solo identifican al actor. |
| Usuarios | Los 37 de la red del caso | Mismo id que en `identity`. Contraseñas generadas y guardadas en el secreto `redsalud-andina/cognito-demo-users`; nunca se imprimen. |

Los ids del pool y del cliente son públicos y van en `environment` de [`deploy/ecs/task-definition.json`](deploy/ecs/task-definition.json) (`REDSALUD_COGNITO_USER_POOL`, `REDSALUD_COGNITO_CLIENT_ID`).

### Obtener un token

La contraseña se lee del secreto sin mostrarla:

```powershell
$pw = (aws secretsmanager get-secret-value --secret-id redsalud-andina/cognito-demo-users --query SecretString --output text | ConvertFrom-Json)."med-1"
$token = aws cognito-idp initiate-auth --client-id artokg9jfrpu5r3v8gul30c1h --auth-flow USER_PASSWORD_AUTH --auth-parameters "USERNAME=med-1,PASSWORD=$pw" --query AuthenticationResult.AccessToken --output text
Remove-Variable pw
curl.exe -H "Authorization: Bearer $token" "https://doc782qwgzkfb.cloudfront.net/legacy/history/pac-1?centerId=centro-a&reason=control"
```

**En Postman**, importa la colección y el entorno `RedSalud Andina - AWS` de [`postman/`](postman). El entorno ya apunta a la API desplegada. Copia el secreto completo y pégalo como *valor actual* (no el inicial, que se exporta) de `cognitoPasswords`:

```powershell
aws secretsmanager get-secret-value --region us-east-1 --secret-id redsalud-andina/cognito-demo-users --query SecretString --output text | Set-Clipboard
```

Un script de la colección pide a Cognito el access token del usuario de cada petición y lo reutiliza hasta un minuto antes de vencer. Cada petición usa un usuario del grupo que la operación exige: las alertas e indicadores van como `ges-1`, el registro de accesos como `aud-1` y las recetas como `esp-1`. `no-profile` no existe en Cognito, así que sus pruebas esperan 401 en vez del 403 local. Ejecuta la colección en orden desde `00 Setup`; cada corrida crea datos de prueba en Aurora.

## Decisiones

- [ADR-001](docs/adr/ADR-001-limites-de-modulo.md) — un servicio por contexto, con API e interior.
- [ADR-002](docs/adr/ADR-002-acl-legado.md) — el legado se lee por un puerto; solo su adaptador conoce el sistema anterior.
- [ADR-003](docs/adr/ADR-003-idempotencia-y-conflictos.md) — la clave de idempotencia sobrevive al reinicio y el conflicto clínico conserva los dos valores.
- [ADR-004](docs/adr/ADR-004-auditoria.md) — toda lectura y toda denegación se pueden consultar.
- [ADR-005](docs/adr/ADR-005-spring-modulith.md) — límites por módulo con Spring Modulith y un núcleo compartido con interfaces con nombre.

La consulta SQL del reporte está en `docs/audit/quien-vio.sql`. Corre contra la base del servicio insights. Un ejemplo de la respuesta HTTP está en `docs/audit/salida-ejemplo.txt`.

La señalización de video no vive aquí: su latencia (≤ 300 ms) es otro atributo de calidad.
