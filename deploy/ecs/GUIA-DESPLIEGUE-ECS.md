# Despliegue de RedSalud Andina en AWS ECS (Fargate) detrás de un ALB

> **Lo que está desplegado hoy (cuenta DIPLOMADO_1).** La VPC de la organización solo tiene subredes
> públicas (sin NAT), así que se usó la variante "subred pública cerrada por grupo de seguridad": la tarea
> tiene IP pública solo para descargar la imagen, y su grupo de seguridad `monolito-ecs` únicamente acepta
> el puerto 8080 desde el grupo del balanceador. Recursos: clúster `ClusterMonolito`, servicio
> `Monolito-service-u80loyl8`, definición de tarea `Monolito`, balanceador interno `alb-monolito-interno`
> → grupo de destino `tg-monolito-interno` (tipo IP, 8080, `/actuator/health`). CloudFront termina TLS con un
> certificado de confianza y llega al ALB por la red privada
> ([`deploy/cloudfront/https-edge.yml`](../cloudfront/https-edge.yml); README, *HTTPS con certificado de confianza*).
>
> **Para publicar una versión nueva** sigue [PUBLICAR-IMAGEN-ECR.md](PUBLICAR-IMAGEN-ECR.md)
> (etiquetas `latest` + `X.Y.Z` y "Forzar nueva implementación"). Esta guía queda como referencia para
> montar el entorno desde cero.

El monolito modular se empaqueta en **un solo JAR de Spring Boot** (`app/target/redsalud-andina.jar`)
que contiene los siete módulos. Ese JAR va en **una imagen**, que corre en **un contenedor** y escucha
el puerto `8080`.

```
Internet
   │  HTTP :80
   ▼
┌──────────────────────── VPC 10.0.0.0/16 ─────────────────────────────────┐
│  Subred PÚBLICA (2 AZ)   ALB  (sg-alb: 80 desde 0.0.0.0/0)                 │
│                          NAT Gateway (salida a Internet de las privadas)   │
│        │ HTTP :8080 (solo desde sg-alb)                                    │
│        ▼                                                                   │
│  Subred PRIVADA (2 AZ)   Tarea Fargate (sin IP pública, sg-ecs)            │
│                          ┌─ contenedor redsalud-andina ─────────────────┐  │
│                          │ java -jar redsalud-andina.jar  (:8080)        │  │
│                          │  identity · scheduling · episode · prescription│  │
│                          │  referral · legacy · insights   (un proceso)  │  │
│                          └───────────────────────────────────────────────┘  │
└───────────────────────────────────────────────────────────────────────────┘
```

Rutas expuestas (todas en el mismo puerto): `/api/access-checks`, `/scheduling/slots`, `/episodes`,
`/prescriptions`, `/referrals`, `/legacy/history`, `/insights/...` y `/actuator/health`.

Archivos que participan:

| Archivo | Para qué |
| --- | --- |
| `app/pom.xml` | Módulo que junta los 7 contextos y produce `redsalud-andina.jar`. |
| `Dockerfile` | Compila el JAR (etapa maven) y lo corre sobre un JRE 21. |
| `deploy/ecs/task-definition.json` | Definición de tarea Fargate (1 vCPU, 2 GB). |
| `postman/RedSalud-Andina-aws.postman_environment.json` | Entorno Postman que apunta al ALB. |

---

## 0. Probar el JAR y la imagen en tu PC

```powershell
mvn -DskipTests package -pl app -am
java -jar app/target/redsalud-andina.jar --spring.profiles.active=local
```

O con Docker:

```powershell
docker build -t redsalud-andina:local .
docker run --rm --name redsalud --cpus 1 --memory 2g -p 9080:8080 redsalud-andina:local
```

En unos 15 s `http://localhost:9080/actuator/health` responde `UP`. Importa la colección Postman con el
entorno `RedSalud Andina - AWS`; para probar en local deja vacío `cognitoClientId` y cambia su variable `baseUrl` a `http://localhost:9080`.

> Perfil: la imagen usa por defecto `SPRING_PROFILES_ACTIVE=local` (H2 en memoria; los eventos entre
> módulos se entregan dentro del mismo proceso). En `ClusterMonolito` la tarea usa `aurora` (Aurora
> PostgreSQL, el resto en proceso; ver el README). Para producción completa se cambia a `aws` y se pasan
> las variables `REDSALUD_*` (Aurora, SQS, S3, Cognito). Ver §11.

---

## 1. Variables para los comandos

Abre PowerShell con AWS CLI v2 configurado (`aws configure`) y define:

```powershell
$REGION  = "us-east-1"
$ACCOUNT = (aws sts get-caller-identity --query Account --output text)
$REPO    = "redsalud-andina"
$TAG     = "1.0.0"
$IMAGE   = "$ACCOUNT.dkr.ecr.$REGION.amazonaws.com/${REPO}:$TAG"
```

---

## 2. Red: VPC con subredes públicas y privadas

Consola → **VPC → Create VPC → "VPC and more"**:

- Nombre: `redsalud`
- IPv4 CIDR: `10.0.0.0/16`
- Availability Zones: **2** (el ALB exige al menos dos)
- Public subnets: **2** · Private subnets: **2**
- NAT gateways: **In 1 AZ** (las tareas privadas necesitan salida para bajar la imagen de ECR y enviar logs)
- VPC endpoints: S3 Gateway (opcional, gratis)

Anota los IDs: `vpc-…`, las 2 subredes públicas y las 2 privadas.

```powershell
$VPC        = "vpc-xxxxxxxx"
$PUB_A      = "subnet-aaaa"; $PUB_B  = "subnet-bbbb"
$PRIV_A     = "subnet-cccc"; $PRIV_B = "subnet-dddd"
```

> Alternativa sin NAT: endpoints de interfaz `ecr.api`, `ecr.dkr`, `logs` y el gateway de `s3`. Sale
> más barato solo si la tarea no necesita ningún otro acceso a Internet.

---

## 3. Grupos de seguridad

Dos grupos: el ALB acepta el mundo; la tarea **solo** acepta al ALB.

```powershell
$SG_ALB = aws ec2 create-security-group --group-name redsalud-alb --description "ALB publico" --vpc-id $VPC --query GroupId --output text
aws ec2 authorize-security-group-ingress --group-id $SG_ALB --protocol tcp --port 80 --cidr 0.0.0.0/0

$SG_ECS = aws ec2 create-security-group --group-name redsalud-ecs --description "Tareas ECS privadas" --vpc-id $VPC --query GroupId --output text
aws ec2 authorize-security-group-ingress --group-id $SG_ECS --protocol tcp --port 8080 --source-group $SG_ALB
```

---

## 4. Repositorio ECR y subida de la imagen

```powershell
aws ecr create-repository --repository-name $REPO --image-scanning-configuration scanOnPush=true --region $REGION
aws ecr get-login-password --region $REGION | docker login --username AWS --password-stdin "$ACCOUNT.dkr.ecr.$REGION.amazonaws.com"
docker build --platform linux/amd64 -t $IMAGE .
docker push $IMAGE
```

`--platform linux/amd64` asegura que la imagen coincida con `cpuArchitecture: X86_64` de la tarea.

---

## 5. Rol de ejecución y grupo de logs

> El monolito ya no usa este rol: tiene el suyo, `redsalud-monolito-execution`
> ([README, Roles y alarmas](../../README.md#roles-y-alarmas)). Este paso queda como referencia general.

El rol `ecsTaskExecutionRole` permite a ECS bajar la imagen de ECR y escribir en CloudWatch. Si tu
cuenta no lo tiene:

```powershell
'{"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"Service":"ecs-tasks.amazonaws.com"},"Action":"sts:AssumeRole"}]}' | Out-File -Encoding ascii trust.json
aws iam create-role --role-name ecsTaskExecutionRole --assume-role-policy-document file://trust.json
aws iam attach-role-policy --role-name ecsTaskExecutionRole --policy-arn arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy
```

```powershell
aws logs create-log-group --log-group-name /ecs/redsalud-andina --region $REGION
aws logs put-retention-policy --log-group-name /ecs/redsalud-andina --retention-in-days 7 --region $REGION
```

> En AWS Academy / Learner Lab no puedes crear roles: usa el rol `LabRole` y ponlo como
> `executionRoleArn` (y `taskRoleArn`) en la definición de tarea.

---

## 6. Target group y balanceador (ALB)

El target group es de tipo **ip** (obligatorio con Fargate/awsvpc) y revisa `/actuator/health`, que
responde 200 cuando la aplicación (con sus siete módulos) está arriba.

```powershell
$TG = aws elbv2 create-target-group --name redsalud-tg --protocol HTTP --port 8080 --vpc-id $VPC `
  --target-type ip --health-check-path /actuator/health --health-check-interval-seconds 15 `
  --healthy-threshold-count 2 --unhealthy-threshold-count 3 --matcher HttpCode=200 `
  --query "TargetGroups[0].TargetGroupArn" --output text

$ALB = aws elbv2 create-load-balancer --name redsalud-alb --scheme internet-facing --type application `
  --subnets $PUB_A $PUB_B --security-groups $SG_ALB --query "LoadBalancers[0].LoadBalancerArn" --output text

aws elbv2 create-listener --load-balancer-arn $ALB --protocol HTTP --port 80 `
  --default-actions Type=forward,TargetGroupArn=$TG
```

El ALB va en las subredes **públicas**; las tareas, en las **privadas**.

---

## 7. Cluster ECS

```powershell
aws ecs create-cluster --cluster-name redsalud-cluster --capacity-providers FARGATE --region $REGION
```

(Consola: **ECS → Clusters → Create cluster → AWS Fargate (serverless)**.)

---

## 8. Definición de tarea

`deploy/ecs/task-definition.json` tiene los valores del despliegue actual (cuenta `215152115229`,
repositorio `redsalud-andina-b`, imagen `:latest`). Si montas otro entorno, cambia la cuenta, el
repositorio y el rol, y regístrala:

```powershell
aws ecs register-task-definition --cli-input-json file://deploy/ecs/task-definition.json --region $REGION
```

Puntos clave de la definición:

- `cpu 1024 / memory 3072`: el monolito usa ~350 MB en reposo; la JVM toma hasta el 75 % de la memoria.
- `portMappings 8080`: el único puerto que ve el ALB.
- `healthCheck.startPeriod 90`: margen para el arranque (unos 15 s) antes de contar fallos.

---

## 9. Servicio ECS conectado al ALB, en red privada

```powershell
aws ecs create-service --cluster redsalud-cluster --service-name redsalud-svc `
  --task-definition redsalud-andina --desired-count 1 --launch-type FARGATE `
  --network-configuration "awsvpcConfiguration={subnets=[$PRIV_A,$PRIV_B],securityGroups=[$SG_ECS],assignPublicIp=DISABLED}" `
  --load-balancers "targetGroupArn=$TG,containerName=redsalud-andina,containerPort=8080" `
  --health-check-grace-period-seconds 90 --region $REGION
```

En consola: **Cluster → Services → Create** → Launch type FARGATE → Networking: VPC `redsalud`,
subredes **privadas**, SG `redsalud-ecs`, *Public IP* **apagado** → Load balancing: Application Load
Balancer existente `redsalud-alb`, listener 80, target group `redsalud-tg`.

> **¿Por qué `desired-count 1`?** Con el perfil `local` cada tarea guarda sus datos en H2 en memoria.
> Con dos tareas el ALB repartiría las peticiones y cada una vería datos distintos. Para escalar
> horizontalmente usa el perfil `aws` (Aurora + SQS compartidos, §11).

---

## 10. Verificar

```powershell
$DNS = aws elbv2 describe-load-balancers --load-balancer-arns $ALB --query "LoadBalancers[0].DNSName" --output text
curl.exe "http://$DNS/actuator/health"
aws elbv2 describe-target-health --target-group-arn $TG --query "TargetHealthDescriptions[].TargetHealth.State"
```

En Postman, en el entorno `RedSalud Andina - AWS`, pon `baseUrl = http://<DNS>` y corre la
colección completa.

Si el target queda `unhealthy`, mira los logs: **CloudWatch → Log groups → /ecs/redsalud-andina**
(cada línea lleva el logger del módulo, p. ej. `c.r.episode...`).

| Síntoma | Causa habitual |
| --- | --- |
| La tarea no arranca: `CannotPullContainerError` | Subred privada sin NAT ni endpoints de ECR. |
| Target `unhealthy` con `Request timed out` | `sg-ecs` no permite 8080 desde `sg-alb`. |
| La tarea se reinicia en bucle | Arranque > 90 s o falta memoria: revisa logs, sube CPU/memoria. |
| 502 en el ALB | El contenedor aún arranca o la aplicación cayó. |

---

## 11. Actualizar y pasar a perfil `aws`

Nueva versión: ver [PUBLICAR-IMAGEN-ECR.md](PUBLICAR-IMAGEN-ECR.md). En resumen, se construye la
imagen con dos etiquetas (`X.Y.Z` y `latest`), se suben ambas y se fuerza una nueva implementación del
servicio. La definición de tarea apunta a `:latest`, así que no hace falta crear otra revisión. El
repositorio de ECR debe tener la mutabilidad de etiquetas en **MUTABLE**.

```powershell
aws ecs update-service --cluster ClusterMonolito --service Monolito-service-u80loyl8 --force-new-deployment --region $REGION
```

ECS hace un *rolling update*: levanta la tarea nueva, espera a que el ALB la vea sana y apaga la vieja.

Perfil `aws` (datos persistentes, permite `desired-count > 1`): en `environment` de la definición pon
`SPRING_PROFILES_ACTIVE=aws` y las variables `REDSALUD_DB_URL`, `REDSALUD_SQS_EVENTS`,
`REDSALUD_SQS_PHARMACY`, `REDSALUD_S3_AUDIT`, `REDSALUD_AUDIT_RETENTION`, `REDSALUD_COGNITO_USER_POOL`,
`REDSALUD_LEGACY_URL`, `REDSALUD_AWS_REGION`. Los usuarios y contraseñas de la base
(`REDSALUD_DB_USER`, `REDSALUD_DB_PASSWORD`, `REDSALUD_DB_MIGRATOR_USER`, `REDSALUD_DB_MIGRATOR_PASSWORD`) van en
`secrets` desde Secrets Manager, no en `environment`, y la tarea necesita un `taskRoleArn` con permisos
sobre SQS y S3.

---

## 12. Apagar todo (para no pagar)

El NAT Gateway y el ALB cobran por hora aunque no haya tráfico.

```powershell
aws ecs update-service --cluster redsalud-cluster --service redsalud-svc --desired-count 0
aws ecs delete-service --cluster redsalud-cluster --service redsalud-svc --force
aws ecs delete-cluster --cluster redsalud-cluster
aws elbv2 delete-load-balancer --load-balancer-arn $ALB
aws elbv2 delete-target-group --target-group-arn $TG
aws ecr delete-repository --repository-name $REPO --force
```

Después borra la VPC desde la consola (**VPC → Your VPCs → Delete**), que elimina NAT, subredes y
grupos de seguridad.
