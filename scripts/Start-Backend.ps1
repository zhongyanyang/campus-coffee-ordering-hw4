param([switch]$SkipBuild)
$ErrorActionPreference = 'Stop'
$workspace = Split-Path $PSScriptRoot -Parent
$maven = & (Join-Path $PSScriptRoot 'Get-Maven.ps1')
Push-Location $workspace
try {
    docker compose up -d --wait mysql
    if ($LASTEXITCODE -ne 0) { throw 'MySQL startup failed. Start Docker Desktop first.' }
    if (!$SkipBuild) {
        & $maven -q -f backend/pom.xml -DskipTests package
        if ($LASTEXITCODE -ne 0) { throw 'Backend build failed.' }
    }
    java '-Dfile.encoding=UTF-8' -jar backend/target/campus-coffee-1.0.0.jar '--spring.config.additional-location=optional:file:./backend/config/application.local.yml'
} finally { Pop-Location }
