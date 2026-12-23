param([switch]$Keep)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
# New project namespace for this invocation only.
$project = "xuetu-qa-" + (Get-Date -Format 'yyyyMMddHHmmss') + "-" + ([guid]::NewGuid().ToString('N').Substring(0, 6))
$compose = @('-p', $project, '-f', (Join-Path $root 'compose.yaml'), '-f', (Join-Path $root 'compose.test.yaml'))
$base = 'http://localhost:29888'
Push-Location $root
try {
    Write-Host "Starting isolated test project: $project"
    docker compose @compose up -d --build --wait
    if ($LASTEXITCODE -ne 0) { throw "Unable to start test project" }

    & (Join-Path $PSScriptRoot 'smoke-test.ps1') -BaseUrl $base
    node (Join-Path $PSScriptRoot 'integration-test.mjs') $base
    if ($LASTEXITCODE -ne 0) { throw "Integration tests failed" }
    node (Join-Path $PSScriptRoot 'role-resource-test.mjs') $base
    if ($LASTEXITCODE -ne 0) { throw "Role assistant and course resource tests failed" }
    node (Join-Path $PSScriptRoot 'attachment-test.mjs') $base
    if ($LASTEXITCODE -ne 0) { throw "Business attachment tests failed" }
    node (Join-Path $PSScriptRoot 'final-features-test.mjs') $base
    if ($LASTEXITCODE -ne 0) { throw "Planning, approvals, warnings and analytics tests failed" }
    node (Join-Path $PSScriptRoot 'concurrency-test.mjs') $base
    if ($LASTEXITCODE -ne 0) { throw "Concurrency tests failed" }

    node (Join-Path $PSScriptRoot 'middleware-test.mjs') $base $project
    if ($LASTEXITCODE -ne 0) { throw "Middleware tests failed" }

    node (Join-Path $PSScriptRoot 'knowledge-recovery-test.mjs') $base $project
    if ($LASTEXITCODE -ne 0) { throw "Knowledge recovery tests failed" }

    Write-Host "All isolated API checks passed." -ForegroundColor Green
} finally {
    if ($Keep) {
        Write-Host "Retained project $project at $base. To remove it, run:"
        Write-Host "docker compose -p $project -f compose.yaml -f compose.test.yaml down -v"
    } else {
        docker compose @compose down -v
    }
    Pop-Location
}
