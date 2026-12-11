# Run the isolated load-test runner. Does not accept a database URL.
# Usage:
#   powershell -ExecutionPolicy Bypass -File .\scripts\load-test\Invoke-TmpLoadRunner.ps1 migrate
#   powershell -ExecutionPolicy Bypass -File .\scripts\load-test\Invoke-TmpLoadRunner.ps1 smoke

[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [ValidateSet("migrate", "smoke")]
    [string] $Command
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$root = Resolve-Path (Join-Path $PSScriptRoot "..\..")
$jar = Join-Path $root "tmp-load-runner\target\tmp-load-runner-0.1.0-SNAPSHOT.jar"
if (-not (Test-Path -LiteralPath $jar)) {
    throw "Runner jar not found: $jar. Build tmp-load-runner first."
}

& java -jar $jar $Command
exit $LASTEXITCODE
