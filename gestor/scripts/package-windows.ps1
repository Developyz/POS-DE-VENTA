[CmdletBinding()]
param(
    [ValidateSet('msi', 'exe', 'app-image')]
    [string]$PackageType = 'msi',
    [string]$JdkHome = $env:JAVA_HOME,
    [string]$MavenCommand = 'mvn.cmd',
    [string]$IconPath,
    [string[]]$VerificationArguments = @()
)

$ErrorActionPreference = 'Stop'

if ([Environment]::OSVersion.Platform -ne [PlatformID]::Win32NT) {
    throw 'Este script solo genera paquetes para Windows.'
}

$projectRoot = Split-Path -Parent $PSScriptRoot
$pomPath = Join-Path $projectRoot 'pom.xml'
[xml]$pom = Get-Content -Raw -Path $pomPath
$namespaceManager = [System.Xml.XmlNamespaceManager]::new($pom.NameTable)
$namespaceManager.AddNamespace('m', 'http://maven.apache.org/POM/4.0.0')

function Get-PomValue([string]$path) {
    $node = $pom.SelectSingleNode($path, $namespaceManager)
    if ($null -eq $node -or [string]::IsNullOrWhiteSpace($node.InnerText)) {
        throw "Falta el valor requerido en pom.xml: $path"
    }
    return $node.InnerText.Trim()
}

$appName = Get-PomValue '/m:project/m:name'
$groupId = Get-PomValue '/m:project/m:groupId'
$artifactId = Get-PomValue '/m:project/m:artifactId'
$appVersion = Get-PomValue '/m:project/m:version'
$mainClass = Get-PomValue '/m:project/m:properties/m:app.mainClass'
if ($appVersion -notmatch '^\d+(\.\d+){1,3}$') {
    throw "La versión '$appVersion' no es válida para jpackage; usa una versión numérica."
}

if ([string]::IsNullOrWhiteSpace($JdkHome)) {
    $javaOutput = (& $env:ComSpec /d /c 'java -XshowSettings:properties -version 2>&1' | Out-String)
    if ($javaOutput -match 'java\.home\s*=\s*(.+)') {
        $JdkHome = $matches[1].Trim()
    } else {
        throw 'No se pudo determinar JAVA_HOME. Proporciona -JdkHome o configura JAVA_HOME.'
    }
}
$JdkHome = (Resolve-Path $JdkHome).Path
$javaExe = Join-Path $JdkHome 'bin\java.exe'
$jlinkExe = Join-Path $JdkHome 'bin\jlink.exe'
$jdepsExe = Join-Path $JdkHome 'bin\jdeps.exe'
$jpackageExe = Join-Path $JdkHome 'bin\jpackage.exe'
foreach ($toolPath in @($javaExe, $jlinkExe, $jdepsExe, $jpackageExe)) {
    if (-not (Test-Path $toolPath)) {
        throw "No se encontró una herramienta del JDK: $toolPath"
    }
}
$jdkVersionOutput = (& $jlinkExe --version | Out-String)
if ($jdkVersionOutput -notmatch '^25(?:\.|$)') {
    throw 'El empaquetado requiere JDK 25 para incluir el runtime LTS esperado.'
}
$env:JAVA_HOME = $JdkHome
$env:PATH = "$(Join-Path $JdkHome 'bin');$env:PATH"

$maven = Get-Command $MavenCommand -ErrorAction Stop
$targetDirectory = Join-Path $projectRoot 'target'
$inputDirectory = Join-Path $targetDirectory 'jpackage-input'
$libraryDirectory = Join-Path $inputDirectory 'lib'
$runtimeDirectory = Join-Path $targetDirectory 'jpackage-runtime'
$outputDirectory = Join-Path $targetDirectory 'installer'
$testDataDirectory = Join-Path $targetDirectory 'package-test-data'
$appJarName = "$artifactId-$appVersion.jar"
$appJar = Join-Path $targetDirectory $appJarName

# Never recursively remove a computed directory outside this build's target.
function Assert-BuildTargetPath([string]$candidate) {
    $buildRoot = [IO.Path]::GetFullPath($targetDirectory).TrimEnd('\') + '\'
    $resolved = [IO.Path]::GetFullPath($candidate)
    if (-not $resolved.StartsWith($buildRoot, [StringComparison]::OrdinalIgnoreCase)) {
        throw "La ruta calculada sale de target: $resolved"
    }
    if (Test-Path -LiteralPath $resolved) {
        $item = Get-Item -LiteralPath $resolved -Force
        if (($item.Attributes -band [IO.FileAttributes]::ReparsePoint) -ne 0) {
            throw "No se permite borrar una ruta de compilación enlazada: $resolved"
        }
    }
    return $resolved
}
$testDataDirectory = Assert-BuildTargetPath $testDataDirectory
$runtimeDirectory = Assert-BuildTargetPath $runtimeDirectory


$previousAppData = $env:APPDATA
try {
    $env:APPDATA = $testDataDirectory
    $mavenArguments = @(
        '-f', $pomPath,
        '-B',
        'clean',
        'verify',
        'org.apache.maven.plugins:maven-dependency-plugin:3.11.0:copy-dependencies',
        '-DincludeScope=runtime',
        "-DoutputDirectory=$libraryDirectory"
    )
    $mavenArguments += $VerificationArguments
    & $maven.Source @mavenArguments
    if ($LASTEXITCODE -ne 0) {
        throw "Maven terminó con código $LASTEXITCODE."
    }
} finally {
    $env:APPDATA = $previousAppData
    if (Test-Path $testDataDirectory) {
        $testDataDirectory = Assert-BuildTargetPath $testDataDirectory
        Remove-Item -LiteralPath $testDataDirectory -Recurse -Force
    }
}

if (-not (Test-Path $appJar)) {
    throw "No se generó el archivo principal: $appJar"
}
Copy-Item -Path $appJar -Destination $inputDirectory

$dependencyJars = @(Get-ChildItem $libraryDirectory -Filter '*.jar' | ForEach-Object {
    $_.FullName
})
foreach ($module in @('base', 'graphics', 'controls', 'fxml')) {
    if (-not (Get-ChildItem $libraryDirectory -Filter "javafx-$module-*-win.jar")) {
        throw "No se encontró JavaFX para Windows: javafx-$module"
    }
}
$classPath = $dependencyJars -join [IO.Path]::PathSeparator
$moduleOutput = & $jdepsExe -q --multi-release 25 --print-module-deps `
    --ignore-missing-deps --class-path $classPath $appJar
if ($LASTEXITCODE -ne 0) {
    throw "jdeps terminó con código $LASTEXITCODE."
}
$modules = ($moduleOutput | Select-Object -Last 1).Trim()
if ([string]::IsNullOrWhiteSpace($modules)) {
    throw 'jdeps no pudo determinar los módulos requeridos para el runtime.'
}
# jdeps cannot infer locale providers and every reflective/native dependency.
$modules = (($modules -split ',') + @('jdk.localedata', 'jdk.charsets', 'jdk.crypto.ec', 'jdk.zipfs', 'jdk.unsupported') | Sort-Object -Unique) -join ','

if (Test-Path $runtimeDirectory) {
    $runtimeDirectory = Assert-BuildTargetPath $runtimeDirectory
    Remove-Item -LiteralPath $runtimeDirectory -Recurse -Force
}
& $jlinkExe --module-path (Join-Path $JdkHome 'jmods') `
    --add-modules $modules `
    --strip-debug --no-header-files --no-man-pages --compress=zip-6 `
    --output $runtimeDirectory
if ($LASTEXITCODE -ne 0) {
    throw "jlink terminó con código $LASTEXITCODE."
}

if ([string]::IsNullOrWhiteSpace($IconPath)) {
    Add-Type -AssemblyName System.Drawing
    $pngPath = Join-Path $targetDirectory "$appName-icon.png"
    $generatedIconPath = Join-Path $targetDirectory "$appName-icon.ico"
    $bitmap = [System.Drawing.Bitmap]::new(256, 256)
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $font = [System.Drawing.Font]::new(
        'Segoe UI',
        58,
        [System.Drawing.FontStyle]::Bold,
        [System.Drawing.GraphicsUnit]::Pixel)
    $format = [System.Drawing.StringFormat]::new()
    $format.Alignment = [System.Drawing.StringAlignment]::Center
    $format.LineAlignment = [System.Drawing.StringAlignment]::Center
    try {
        $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
        $graphics.Clear([System.Drawing.Color]::FromArgb(24, 49, 82))
        $graphics.FillEllipse(
            [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(40, 169, 210)),
            20, 20, 216, 216)
        $graphics.DrawString(
            'POS',
            $font,
            [System.Drawing.Brushes]::White,
            [System.Drawing.RectangleF]::new(0, 0, 256, 256),
            $format)
        $bitmap.Save($pngPath, [System.Drawing.Imaging.ImageFormat]::Png)

        $pngBytes = [IO.File]::ReadAllBytes($pngPath)
        $iconStream = [IO.File]::Create($generatedIconPath)
        $writer = [IO.BinaryWriter]::new($iconStream)
        try {
            $writer.Write([UInt16]0)
            $writer.Write([UInt16]1)
            $writer.Write([UInt16]1)
            $writer.Write([byte]0)
            $writer.Write([byte]0)
            $writer.Write([byte]0)
            $writer.Write([byte]0)
            $writer.Write([UInt16]1)
            $writer.Write([UInt16]32)
            $writer.Write([UInt32]$pngBytes.Length)
            $writer.Write([UInt32]22)
            $writer.Write($pngBytes)
        } finally {
            $writer.Dispose()
        }
    } finally {
        $format.Dispose()
        $font.Dispose()
        $graphics.Dispose()
        $bitmap.Dispose()
    }
    $IconPath = $generatedIconPath
} elseif (-not (Test-Path $IconPath) -or [IO.Path]::GetExtension($IconPath) -ne '.ico') {
    throw 'IconPath debe apuntar a un archivo .ico existente.'
}

New-Item -Path $outputDirectory -ItemType Directory -Force | Out-Null
$jpackageArguments = @(
    '--type', $PackageType,
    '--name', $appName,
    '--app-version', $appVersion,
    '--vendor', $groupId,
    '--input', $inputDirectory,
    '--main-jar', $appJarName,
    '--main-class', $mainClass,
    '--runtime-image', $runtimeDirectory,
    '--icon', (Resolve-Path $IconPath).Path,
    '--dest', $outputDirectory,
    '--java-options', '--enable-native-access=ALL-UNNAMED'
)
if ($PackageType -ne 'app-image') {
    $jpackageArguments += @(
        '--win-upgrade-uuid', '949f4a64-679c-4ec9-9317-12d67de0158b',
        '--win-menu',
        '--win-menu-group', $appName,
        '--win-shortcut'
    )
}
& $jpackageExe @jpackageArguments
if ($LASTEXITCODE -ne 0) {
    throw "jpackage terminó con código $LASTEXITCODE."
}

$artifactPath = if ($PackageType -eq 'app-image') {
    Join-Path $outputDirectory $appName
} else {
    $extension = if ($PackageType -eq 'msi') { '.msi' } else { '.exe' }
    Join-Path $outputDirectory "$appName-$appVersion$extension"
}
if (-not (Test-Path $artifactPath)) {
    throw "jpackage no generó el artefacto esperado: $artifactPath"
}

Write-Output "Paquete generado en: $outputDirectory"
