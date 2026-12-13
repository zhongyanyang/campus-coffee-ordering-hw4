$ErrorActionPreference = 'Stop'
$workspace = Split-Path $PSScriptRoot -Parent
$maven = & (Join-Path $PSScriptRoot 'Get-Maven.ps1')
Push-Location $workspace
try {
    & $maven -q -f backend/pom.xml test
    if ($LASTEXITCODE -ne 0) { throw 'Backend tests failed.' }
    Push-Location frontend
    try {
        npm.cmd run build
        if ($LASTEXITCODE -ne 0) { throw 'Frontend build failed.' }
        Write-Host 'Browser tests need both servers running on 8084 and 5184, with payment credentials unset.'
        npx.cmd playwright install chromium
        if ($LASTEXITCODE -ne 0) { throw 'Browser installation failed.' }
        npm.cmd run test:e2e
        if ($LASTEXITCODE -ne 0) { throw 'Browser tests failed.' }
    } finally { Pop-Location }
} finally { Pop-Location }
