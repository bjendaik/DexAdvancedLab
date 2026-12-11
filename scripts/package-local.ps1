param(
    [string]$Gradle = "",
    [string]$FromApks = "",
    [switch]$SkipBuild
)
$ErrorActionPreference = "Stop"
$repo = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
Set-Location $repo

$modules = @("bypass", "displaycontrol", "phonemirror", "multimonitor", "dexweb", "batterymonitor", "displayinventory")
$code = "10"
$version = "1.0.0-beta01"
$out = Join-Path $repo "dist-local"

if (-not $SkipBuild -and -not $FromApks) {
    if (-not $Gradle) {
        $cmd = Get-Command gradle -ErrorAction SilentlyContinue
        if (-not $cmd) { throw "gradle not found. Pass -Gradle <path-to-gradle.bat>." }
        $Gradle = $cmd.Source
    }
    $tasks = @(":app:assembleDebug") + ($modules | ForEach-Object { ":$($_):assembleDebug" })
    & $Gradle "-PincludeMockModules=false" @tasks "--console=plain"
    if ($LASTEXITCODE -ne 0) { throw "Gradle build failed." }
}

if (Test-Path $out) { Remove-Item $out -Recurse -Force }
New-Item -ItemType Directory -Path $out | Out-Null

if ($FromApks) {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [System.IO.Compression.ZipFile]::OpenRead((Resolve-Path $FromApks))
    $wanted = @("base") + $modules
    try {
        foreach ($entry in $zip.Entries) {
            if ($entry.FullName -match '^splits/([a-z]+)-master\.apk$' -and $wanted -contains $matches[1]) {
                $target = Join-Path $out "DexAdvancedLab-$($matches[1]).apk"
                [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $target, $true)
            }
        }
    } finally { $zip.Dispose() }
    foreach ($id in $wanted) {
        if (-not (Test-Path (Join-Path $out "DexAdvancedLab-$id.apk"))) { throw "APK set is missing module '$id'." }
    }
} else {
    Copy-Item "app\build\outputs\apk\debug\app-debug.apk" (Join-Path $out "DexAdvancedLab-base.apk")
    foreach ($module in $modules) {
        Copy-Item "$module\build\outputs\apk\debug\$module-debug.apk" (Join-Path $out "DexAdvancedLab-$module.apk")
    }
}

$sdk = $env:ANDROID_HOME
if (-not $sdk) { $sdk = $env:ANDROID_SDK_ROOT }
$aapt = $null
if ($sdk) {
    $aapt = Get-ChildItem (Join-Path $sdk "build-tools") -Directory -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending |
        ForEach-Object { Join-Path $_.FullName "aapt2.exe" } |
        Where-Object { Test-Path $_ } |
        Select-Object -First 1
}

function Assert-Apk([string]$apk, [string]$split) {
    if (-not $aapt) { return }
    $badging = & $aapt dump badging $apk 2>$null
    if (-not ($badging -match "versionCode='$code'")) { throw "${apk}: expected versionCode $code" }
    if ($split -eq "base") {
        if (-not ($badging -match "launchable-activity:")) { throw "${apk}: base has no launcher activity" }
    } else {
        if (-not ($badging -match "split='$split'")) { throw "${apk}: expected split '$split'" }
        if ($badging -match "launchable-activity:") { throw "${apk}: split must not declare a launcher activity" }
    }
}

Assert-Apk (Join-Path $out "DexAdvancedLab-base.apk") "base"
$catalogModules = @()
foreach ($module in $modules) {
    $apk = Join-Path $out "DexAdvancedLab-$module.apk"
    Assert-Apk $apk $module
    $meta = Get-Content (Join-Path $module "module.json") -Raw | ConvertFrom-Json
    $resources = @()
    if ($meta.resources) { $resources = @($meta.resources) }
    elseif ($meta.resourceRequests) { $resources = @($meta.resourceRequests) }
    $hash = (Get-FileHash $apk -Algorithm SHA256).Hash.ToLowerInvariant()
    $catalogModules += [ordered]@{
        id        = $module
        filename  = "DexAdvancedLab-$module.apk"
        version   = $version
        minSdk    = 31
        resources = $resources
        size      = (Get-Item $apk).Length
        sha256    = $hash
    }
}

$baseCert = $null
$apksigner = $null
if ($sdk -and $aapt) {
    $apksigner = Join-Path (Split-Path $aapt) "apksigner.bat"
    if (Test-Path $apksigner) {
        $verify = & $apksigner verify --print-certs (Join-Path $out "DexAdvancedLab-base.apk") 2>$null
        $certLine = ($verify | Select-String "certificate SHA-256 digest:" | Select-Object -First 1).Line
        if ($certLine) { $baseCert = ($certLine -replace ".*digest: ", "").Trim() }
    }
}

$catalog = [ordered]@{
    schemaVersion     = 2
    hostId            = "com.dexadvanced.app.lab"
    sdkApiVersion     = 1
    buildId           = "local"
    hostVersionCode   = [int]$code
    hostSigningSha256 = $baseCert
    modules           = $catalogModules
}
$catalog | ConvertTo-Json -Depth 6 | Set-Content (Join-Path $out "catalog.json") -Encoding UTF8

Get-ChildItem $out -Filter *.apk | Get-FileHash -Algorithm SHA256 |
    ForEach-Object { "$($_.Hash.ToLowerInvariant())  $([System.IO.Path]::GetFileName($_.Path))" } |
    Set-Content (Join-Path $out "SHA256SUMS.txt") -Encoding ASCII

$mode = if ($baseCert) { "debug/temporary Lab signature" } else { "unknown (aapt2 unavailable)" }
@(
    "Version: $version (versionCode $code)",
    "Signing: $mode",
    "Signer SHA-256: $baseCert",
    "Built from: $(git rev-parse HEAD)",
    "Modules: $($modules -join ', ')",
    "",
    "Install base first, then optional splits with adb install-multiple or the host installer."
) | Set-Content (Join-Path $out "BUILD-INFO.txt") -Encoding UTF8

Copy-Item "docs\TEST-RC1.md" (Join-Path $out "TEST-RC1.md")
Write-Host "Packaged $($modules.Count + 1) APKs into $out"


