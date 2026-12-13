$ErrorActionPreference = 'Stop'
$workspace = Split-Path $PSScriptRoot -Parent
Push-Location (Join-Path $workspace 'frontend')
try {
    if (!(Test-Path -LiteralPath 'node_modules')) {
        npm.cmd ci --no-audit --no-fund
        if ($LASTEXITCODE -ne 0) { throw 'Frontend dependency installation failed.' }
    }
    npm.cmd run dev
} finally { Pop-Location }
