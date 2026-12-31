param(
    [string]$Abi = 'arm64-v8a'
)

$ErrorActionPreference = 'Stop'

$repoRoot = Split-Path -Parent $PSScriptRoot
Set-Location $repoRoot

$javaExe = (Get-Command java).Source
$env:JAVA_HOME = Split-Path (Split-Path $javaExe -Parent) -Parent
if (-not $env:ANDROID_HOME) {
    $env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
}

Write-Host "Building Ayana release ($Abi) from $repoRoot..."
.\gradlew.bat assembleRelease "-PaeriAbi=$Abi" --no-daemon
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$buildGradle = Get-Content (Join-Path $repoRoot 'app\build.gradle.kts') -Raw
$verMatch = [regex]::Match($buildGradle, 'val appVersion\s*=\s*"([^"]+)"')
$version = if ($verMatch.Success) { $verMatch.Groups[1].Value } else { '1.0.0' }

$srcApk = Join-Path $repoRoot 'app\build\outputs\apk\release\app-release.apk'
if (-not (Test-Path $srcApk)) { throw "APK not found at $srcApk" }

$rilisDir = Join-Path $repoRoot 'rilis'
New-Item -ItemType Directory -Force -Path $rilisDir | Out-Null
$outApk = Join-Path $rilisDir "ayana-$version-$Abi.apk"
Copy-Item -Path $srcApk -Destination $outApk -Force

$btDir = Get-ChildItem (Join-Path $env:ANDROID_HOME 'build-tools') -Directory | Sort-Object Name -Descending | Select-Object -First 1
if (-not $btDir) { throw 'Android SDK build-tools not found' }

Write-Host '--- aapt2 dump badging ---'
& (Join-Path $btDir.FullName 'aapt2.exe') dump badging $outApk | Select-String -Pattern '^(package:|sdkVersion:|targetSdkVersion:|application-label:|native-code:)'

Write-Host '--- apksigner verify ---'
& java -jar (Join-Path $btDir.FullName 'lib\apksigner.jar') verify --verbose --print-certs $outApk
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$sha = (Get-FileHash -Path $outApk -Algorithm SHA256).Hash.ToLower()
$sumFile = "$outApk.sha256"
[System.IO.File]::WriteAllText($sumFile, "$sha  $(Split-Path $outApk -Leaf)`n", [System.Text.UTF8Encoding]::new($false))

$fi = Get-Item $outApk
Write-Host ("Built & Verified: {0} ({1:N2} MB)" -f $fi.FullName, ($fi.Length / 1MB))
Write-Host "SHA-256: $sha"
