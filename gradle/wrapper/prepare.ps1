# Verify the Gradle launcher on every invocation, including offline uses.
$ErrorActionPreference = 'Stop'
$expected = '423cb469ccc0ecc31f0e4e1c309976198ccb734cdcbb7029d4bda0f18f57e8d9'
$url = 'https://raw.githubusercontent.com/gradle/gradle/v9.2.1/gradle/wrapper/gradle-wrapper.jar'
$jar = Join-Path $PSScriptRoot 'gradle-wrapper.jar'

function Confirm-GradleWrapperHash([string]$Path) {
    if ((Get-FileHash -Algorithm SHA256 -LiteralPath $Path).Hash -ne $expected) {
        throw "Gradle wrapper SHA-256 mismatch in $Path"
    }
}

if (Test-Path -LiteralPath $jar -PathType Leaf) {
    Confirm-GradleWrapperHash $jar
} else {
    $temp = Join-Path $PSScriptRoot ("gradle-wrapper.tmp." + [guid]::NewGuid())
    try {
        Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $temp -TimeoutSec 60
        Confirm-GradleWrapperHash $temp
        Move-Item -LiteralPath $temp -Destination $jar
    } finally {
        if (Test-Path -LiteralPath $temp) {
            Remove-Item -LiteralPath $temp
        }
    }
}
