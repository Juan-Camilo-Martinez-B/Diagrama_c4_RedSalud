# Aplica database-roles.sql en Aurora con el usuario maestro y comprueba los permisos de redsalud_app.
#
# La red de Aurora solo acepta conexiones desde las tareas ECS del monolito, asi que el SQL corre en una tarea temporal
# de Fargate. Las contrasenas llegan a esa tarea desde Secrets Manager: no pasan por este equipo ni se
# imprimen. Se puede repetir: sirve para crear los usuarios y para aplicar una contrasena rotada.
#
#   powershell -ExecutionPolicy Bypass -File deploy\aurora\apply-database-roles.ps1
$ErrorActionPreference = 'Stop'

$region = 'us-east-1'
$cluster = 'ClusterMonolito'
$dbHost = 'diplomado-aurora.cluster-c0xwc8ecywqr.us-east-1.rds.amazonaws.com'
$family = 'aurora-database-roles'
$logGroup = '/ecs/Monolito'

function Invoke-Aws {
    $output = & aws @args --region $region
    if ($LASTEXITCODE -ne 0) { throw "Fallo: aws $($args[0]) $($args[1])" }
    $output
}

function Get-SecretArn([string] $name) {
    Invoke-Aws secretsmanager describe-secret --secret-id $name --query ARN --output text
}

$user = (Invoke-Aws sts get-caller-identity --query Arn --output text).Split('/')[-1]
$master = Get-SecretArn 'redsalud-andina/aurora'
$migrator = Get-SecretArn 'redsalud-andina/aurora-migrator'
$app = Get-SecretArn 'redsalud-andina/aurora-app'

# El SQL viaja en base64 para no depender de las comillas de cada shell.
$sql = [Convert]::ToBase64String([IO.File]::ReadAllBytes((Join-Path $PSScriptRoot 'database-roles.sql')))
$script = @"
set -e
export PGHOST=$dbHost PGDATABASE=appdb PGSSLMODE=require PGCONNECT_TIMEOUT=60
echo $sql | base64 -d > /tmp/roles.sql
PGUSER="`$MASTER_USER" PGPASSWORD="`$MASTER_PASSWORD" psql -At -f /tmp/roles.sql
PGUSER=redsalud_migrator PGPASSWORD="`$MIGRATOR_PASSWORD" psql -Atc "SELECT 'Entra como ' || current_user"
export PGUSER=redsalud_app PGPASSWORD="`$APP_PASSWORD"
psql -Atc "SELECT 'Entra como ' || current_user || ' y lee ' || count(*) || ' usuarios' FROM identity.user_account"
if psql -Atc "BEGIN; ALTER TABLE episode.outbox ADD COLUMN probe int; ROLLBACK" 2>/dev/null; then
  echo 'ERROR: redsalud_app puede modificar tablas'; exit 1
fi
echo 'redsalud_app no puede modificar tablas'
"@ -replace "`r", ''

$definition = @{
    family                  = $family
    requiresCompatibilities = @('FARGATE')
    networkMode             = 'awsvpc'
    cpu                     = '256'
    memory                  = '512'
    executionRoleArn        = 'arn:aws:iam::215152115229:role/redsalud-monolito-database-admin'
    containerDefinitions    = @(@{
            name             = 'psql'
            image            = 'public.ecr.aws/docker/library/postgres:17-alpine'
            essential        = $true
            entryPoint       = @('sh', '-c')
            command          = @($script)
            secrets          = @(
                @{ name = 'MASTER_USER'; valueFrom = "${master}:username::" },
                @{ name = 'MASTER_PASSWORD'; valueFrom = "${master}:password::" },
                @{ name = 'MIGRATOR_PASSWORD'; valueFrom = "${migrator}:password::" },
                @{ name = 'APP_PASSWORD'; valueFrom = "${app}:password::" })
            logConfiguration = @{
                logDriver = 'awslogs'
                options   = @{ 'awslogs-group' = $logGroup; 'awslogs-region' = $region; 'awslogs-stream-prefix' = 'roles' }
            }
        })
}

$file = [IO.Path]::GetTempFileName()
$taskDefinition = $null
try {
    [IO.File]::WriteAllText($file, ($definition | ConvertTo-Json -Depth 10))
    $taskDefinition = Invoke-Aws ecs register-task-definition --cli-input-json "file://$file" --query taskDefinition.taskDefinitionArn --output text

    $network = 'awsvpcConfiguration={subnets=[subnet-069688789ca51a406,subnet-03edc5c0a375fa39c],securityGroups=[sg-001a3457a39c9fce9],assignPublicIp=ENABLED}'
    $task = Invoke-Aws ecs run-task --cluster $cluster --launch-type FARGATE --task-definition $taskDefinition --network-configuration $network --tags "key=Estudiante,value=$user" --query 'tasks[0].taskArn' --output text
    Write-Host 'Tarea temporal en marcha; espero a que termine...'
    Invoke-Aws ecs wait tasks-stopped --cluster $cluster --tasks $task

    $exitCode = Invoke-Aws ecs describe-tasks --cluster $cluster --tasks $task --query 'tasks[0].containers[0].exitCode' --output text
    Invoke-Aws logs get-log-events --log-group-name $logGroup --log-stream-name "roles/psql/$($task.Split('/')[-1])" --start-from-head --query 'events[].[message]' --output text
    if ($exitCode -ne '0') { throw "La tarea termino con codigo $exitCode" }
}
finally {
    Remove-Item $file -ErrorAction SilentlyContinue
    if ($taskDefinition) { Invoke-Aws ecs deregister-task-definition --task-definition $taskDefinition --query taskDefinition.status --output text | Out-Null }
}
