# Loads key=value pairs from repo-root .env into the current PowerShell process.
# Does not print secret values. Safe to run before mvn spring-boot:run / exec:java.
param(
    [string]$EnvFile = (Join-Path (Split-Path $PSScriptRoot -Parent) ".env")
)

if (-not (Test-Path $EnvFile)) {
    Write-Host "No .env found at $EnvFile"
    Write-Host "Copy .env.example to .env and fill in local values (file is gitignored)."
    exit 1
}

$loaded = 0
Get-Content $EnvFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -eq "" -or $line.StartsWith("#")) { return }
    $eq = $line.IndexOf("=")
    if ($eq -lt 1) { return }
    $name = $line.Substring(0, $eq).Trim()
    $value = $line.Substring($eq + 1).Trim()
    if (($value.StartsWith('"') -and $value.EndsWith('"')) -or ($value.StartsWith("'") -and $value.EndsWith("'"))) {
        $value = $value.Substring(1, $value.Length - 2)
    }
    Set-Item -Path "Env:$name" -Value $value
    $loaded++
}

Write-Host "Loaded $loaded variable(s) from .env into this shell (values not shown)."
Write-Host "Start backend:  mvn -pl backend spring-boot:run"
Write-Host "Start desktop:  mvn -pl desktop exec:java"
