param(
    [string]$Version = "",
    [switch]$Push
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$versionFile = Join-Path $root "version.properties"

if (-not (Test-Path $versionFile)) {
    throw "Khong tim thay $versionFile"
}

$lines = Get-Content $versionFile
$code = 1
$name = "1.0"
foreach ($line in $lines) {
    if ($line -match "^VERSION_CODE=(\d+)$") { $code = [int]$Matches[1] }
    if ($line -match "^VERSION_NAME=(.+)$") { $name = $Matches[1].Trim() }
}

$nextCode = $code + 1
if ([string]::IsNullOrWhiteSpace($Version)) {
    $parts = $name.Split('.')
    if ($parts.Count -ge 2) {
        $major = [int]$parts[0]
        $minor = [int]$parts[1] + 1
        $nextName = "$major.$minor"
    } else {
        $nextName = "$name.1"
    }
} else {
    $nextName = $Version.Trim().TrimStart('v')
}

@(
    "VERSION_CODE=$nextCode"
    "VERSION_NAME=$nextName"
) | Set-Content -Path $versionFile -Encoding UTF8

$tag = "v$nextName"
Write-Output "Da cap nhat version.properties: VERSION_CODE=$nextCode, VERSION_NAME=$nextName (tag: $tag)"

if ($Push) {
    Push-Location $root
    try {
        git add version.properties
        git commit -m "chore: bump version to $tag"
        git tag -a $tag -m "Release $tag"
        git push origin main --tags
    } finally {
        Pop-Location
    }
} else {
    Write-Output "De tao release tren GitHub, hay chay:"
    Write-Output "  git add version.properties"
    Write-Output "  git commit -m `"chore: bump version to $tag`""
    Write-Output "  git tag -a $tag -m `"Release $tag`""
    Write-Output "  git push origin main --tags"
}
