# Crea (o actualiza) el acceso de GitHub Actions a AWS sin llaves guardadas en GitHub.
#
# 1. Proveedor OIDC de GitHub en la cuenta (una sola vez por cuenta; si ya existe, no lo toca).
# 2. Rol github-actions-redsalud-deploy, que solo puede asumir el environment "production" de este repo.
#    El repo usa el claim sub inmutable de GitHub (usuario@id/repo@id), que no cambia si se renombra el
#    repositorio; se consulta con: gh api repos/<owner>/<repo>/actions/oidc/customization/sub
# 3. Politica en linea con permisos minimos: subir imagenes al repositorio ECR del monolito, registrar
#    definiciones de tarea y desplegar SOLO el servicio Monolito-service-u80loyl8.
#
# Es idempotente: se puede volver a ejecutar para aplicar cambios en los JSON de esta carpeta.
# Uso, desde la raiz del repositorio y con el AWS CLI autenticado:
#   powershell -ExecutionPolicy Bypass -File deploy\iam\setup-github-oidc.ps1

$ErrorActionPreference = "Stop"

$AccountId   = "215152115229"
$ProviderUrl = "token.actions.githubusercontent.com"
$ProviderArn = "arn:aws:iam::${AccountId}:oidc-provider/$ProviderUrl"
$RoleName    = "github-actions-redsalud-deploy"
$PolicyName  = "deploy-monolith-to-ecs"
$Here        = Split-Path -Parent $MyInvocation.MyCommand.Path
$TrustPolicy = "file://" + (Join-Path $Here "github-oidc-trust-policy.json")
$DeployPolicy = "file://" + (Join-Path $Here "github-deploy-policy.json")

function Test-AwsResource([scriptblock] $Command) {
    $previous = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    & $Command *> $null
    $exists = ($LASTEXITCODE -eq 0)
    $ErrorActionPreference = $previous
    return $exists
}

$caller = aws sts get-caller-identity --query Account --output text
if ($caller -ne $AccountId) {
    throw "El AWS CLI apunta a la cuenta $caller; se esperaba $AccountId."
}

if (Test-AwsResource { aws iam get-open-id-connect-provider --open-id-connect-provider-arn $ProviderArn }) {
    Write-Host "Proveedor OIDC de GitHub ya existe: $ProviderArn"
} else {
    aws iam create-open-id-connect-provider --url "https://$ProviderUrl" --client-id-list sts.amazonaws.com | Out-Null
    Write-Host "Proveedor OIDC de GitHub creado: $ProviderArn"
}

if (Test-AwsResource { aws iam get-role --role-name $RoleName }) {
    aws iam update-assume-role-policy --role-name $RoleName --policy-document $TrustPolicy
    Write-Host "Rol $RoleName ya existia: politica de confianza actualizada."
} else {
    aws iam create-role --role-name $RoleName `
        --description "GitHub Actions (environment production) despliega el monolito RedSalud en ECS" `
        --assume-role-policy-document $TrustPolicy `
        --max-session-duration 3600 | Out-Null
    Write-Host "Rol $RoleName creado."
}

aws iam put-role-policy --role-name $RoleName --policy-name $PolicyName --policy-document $DeployPolicy
Write-Host "Politica $PolicyName aplicada."

$roleArn = aws iam get-role --role-name $RoleName --query Role.Arn --output text
Write-Host ""
Write-Host "Listo. Guarda este ARN en la variable AWS_ROLE_ARN del repositorio en GitHub:"
Write-Host "  $roleArn"
