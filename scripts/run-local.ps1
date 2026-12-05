# Compila los siete JAR y abre un proceso por servicio, con el perfil local.
$ErrorActionPreference = "Stop"
$jdk = "C:\Program Files\Java\jdk-21"
if (Test-Path $jdk) {
    $env:JAVA_HOME = $jdk
    $env:Path = "$jdk\bin;" + $env:Path
}

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

Write-Host "Compilando los servicios..."
mvn -DskipTests package
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$services = @(
    @{ Name = "identity";     Port = 8081 },
    @{ Name = "scheduling";   Port = 8082 },
    @{ Name = "episode";      Port = 8083 },
    @{ Name = "prescription"; Port = 8088 },
    @{ Name = "referral";     Port = 8085 },
    @{ Name = "legacy";       Port = 8086 },
    @{ Name = "insights";     Port = 8087 }
)

foreach ($service in $services) {
    $dir = Join-Path $root "$($service.Name)\target"
    $jarName = "$($service.Name)-0.0.1-SNAPSHOT-boot.jar"
    if (-not (Test-Path (Join-Path $dir $jarName))) {
        throw "No está el JAR ejecutable: $(Join-Path $dir $jarName)"
    }
    $start = New-Object System.Diagnostics.ProcessStartInfo
    $start.FileName = "powershell.exe"
    $start.Arguments = "-NoExit -Command `"java -jar $jarName --spring.profiles.active=local`""
    $start.WorkingDirectory = $dir
    $start.UseShellExecute = $true
    [void][System.Diagnostics.Process]::Start($start)
    Write-Host "$($service.Name) -> http://localhost:$($service.Port)"
}

Write-Host "Identidad tiene que responder antes de que episodio o legado autoricen."
