$ErrorActionPreference = 'Stop'
$workspace = Split-Path $PSScriptRoot -Parent
$mavenDirectory = Join-Path $workspace '.tools/apache-maven-3.9.12'
$mavenCommand = Join-Path $mavenDirectory 'bin/mvn.cmd'
if (!(Test-Path -LiteralPath $mavenCommand)) {
    $toolDirectory = Join-Path $workspace '.tools'
    New-Item -ItemType Directory -Path $toolDirectory -Force | Out-Null
    $download = 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.12/apache-maven-3.9.12-bin.zip'
    $archive = Join-Path $toolDirectory 'maven.zip'
    Invoke-WebRequest -Uri $download -OutFile $archive
    $expected = ((Invoke-WebRequest -Uri ($download + '.sha512')).Content.Trim() -split '\s+')[0]
    $actual = (Get-FileHash -LiteralPath $archive -Algorithm SHA512).Hash
    if ($actual -ine $expected) { throw 'Maven checksum mismatch.' }
    Expand-Archive -LiteralPath $archive -DestinationPath $toolDirectory -Force
}
return $mavenCommand
