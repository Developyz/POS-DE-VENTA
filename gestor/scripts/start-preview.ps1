param([string]$JavaHome = $env:JAVA_HOME)
$ErrorActionPreference = 'Stop'
$projectDirectory = Split-Path $PSScriptRoot -Parent
$existing = Get-CimInstance Win32_Process | Where-Object {
    $_.Name -in @('java.exe','javaw.exe') -and $_.CommandLine -match 'pos\.Launcher' -and
    ($_.CommandLine.Contains($projectDirectory) -or $_.CommandLine.Contains('demo\preview-builds'))
}
if ($existing) { throw 'El POS ya está abierto. Cierra la ventana normalmente antes de iniciar otra versión; no se descartará ninguna venta automáticamente.' }
[xml]$previewPom = Get-Content -LiteralPath (Join-Path $projectDirectory 'pom.xml') -Raw
$jarPath = Join-Path $projectDirectory ('target\' + $previewPom.project.artifactId + '-' + $previewPom.project.version + '.jar')
$dependencyPath = Join-Path $projectDirectory 'target\receipt-runtime-lib'
if (!(Test-Path -LiteralPath $jarPath) -or !(Test-Path -LiteralPath $dependencyPath)) { throw 'Primero genera el JAR y prepara las dependencias de ejecución.' }
if (!$JavaHome) {
    $javaCommand = Get-Command javaw.exe -ErrorAction Stop
    $JavaHome = Split-Path (Split-Path $javaCommand.Source -Parent) -Parent
}
$javawPath = Join-Path $JavaHome 'bin\javaw.exe'
if (!(Test-Path -LiteralPath $javawPath)) { throw 'No se encontró javaw.exe en JavaHome.' }
$buildHash = (Get-FileHash -LiteralPath $jarPath -Algorithm SHA256).Hash.Substring(0,20)
$bundleDirectory = Join-Path $env:LOCALAPPDATA ('demo\preview-builds\' + $buildHash)
if (!(Test-Path -LiteralPath (Join-Path $bundleDirectory 'ready'))) {
    New-Item -ItemType Directory -Path $bundleDirectory -Force | Out-Null
    Copy-Item -LiteralPath $jarPath -Destination (Join-Path $bundleDirectory 'gestor.jar')
    $librariesDirectory = Join-Path $bundleDirectory 'lib'
    New-Item -ItemType Directory -Path $librariesDirectory -Force | Out-Null
    Get-ChildItem -LiteralPath $dependencyPath -Filter '*.jar' | Copy-Item -Destination $librariesDirectory
    Set-Content -LiteralPath (Join-Path $bundleDirectory 'ready') -Value $buildHash
}
# The app is closed, so a complete backup can be made before Flyway upgrades the local schema.
$dataDirectory = Join-Path $env:APPDATA 'demo'
$databasePath = Join-Path $dataDirectory 'pos_tienda.db'
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss-fff'
if (Test-Path -LiteralPath $databasePath) {
    $backupDirectory = Join-Path $dataDirectory 'backups'
    New-Item -ItemType Directory -Path $backupDirectory -Force | Out-Null
    Copy-Item -LiteralPath $databasePath -Destination (Join-Path $backupDirectory ('pos_tienda-before-preview-' + $stamp + '.db'))
}
$logsDirectory = Join-Path $bundleDirectory 'logs'
New-Item -ItemType Directory -Path $logsDirectory -Force | Out-Null
$appClassPath = (Join-Path $bundleDirectory 'gestor.jar') + ';' + (Join-Path $bundleDirectory 'lib\*')
$appArguments = '--enable-native-access=ALL-UNNAMED -cp "' + $appClassPath + '" pos.Launcher'
$process = Start-Process -FilePath $javawPath -ArgumentList $appArguments -WorkingDirectory $bundleDirectory -WindowStyle Normal -PassThru `
    -RedirectStandardOutput (Join-Path $logsDirectory ($stamp + '.stdout.log')) -RedirectStandardError (Join-Path $logsDirectory ($stamp + '.stderr.log'))
Write-Output ('POS iniciado. PID: ' + $process.Id + '. Versión aislada: ' + $bundleDirectory)
