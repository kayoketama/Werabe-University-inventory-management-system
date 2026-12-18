<#
.SYNOPSIS
    Runs the WUMS Maven test suite using the Maven Wrapper (mvnw.cmd) and reports
    the exact exit codes for each build scope.

.PARAMETER Scope
    Which Maven project to test:
      - all   (default): runs both the root standalone JavaFX project and the multi-module parent.
      - root           : runs only .\mvnw.cmd clean test.
      - multi          : runs only .\mvnw.cmd -f .\werabe-inventory-parent\pom.xml clean test.
#>
[CmdletBinding()]
param(
    [ValidateSet("all", "root", "multi")]
    [string]$Scope = "all"
)

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Push-Location $ProjectRoot

function Invoke-MavenTests {
    param(
        [string]$Label,
        [string[]]$MvnArgs
    )

    Write-Host ""
    Write-Host "------------------------------------------------------------" -ForegroundColor Cyan
    Write-Host "  Running: $Label" -ForegroundColor Cyan
    Write-Host "  Command: .\mvnw.cmd $($MvnArgs -join ' ')" -ForegroundColor DarkGray
    Write-Host "------------------------------------------------------------" -ForegroundColor Cyan

    & .\mvnw.cmd @MvnArgs
    $code = $LASTEXITCODE

    if ($code -eq 0) {
        Write-Host "[PASS] $Label (exit code: $code)" -ForegroundColor Green
    } else {
        Write-Host "[FAIL] $Label (exit code: $code)" -ForegroundColor Red
    }

    return $code
}

try {
    Write-Host "============================================================" -ForegroundColor Cyan
    Write-Host "  WUMS - Apache Derby & Maven Test Suite" -ForegroundColor Cyan
    Write-Host "  Scope: $Scope" -ForegroundColor Cyan
    Write-Host "============================================================" -ForegroundColor Cyan

    $javaCmd = Get-Command java -ErrorAction SilentlyContinue
    if (-not $javaCmd) {
        Write-Host "[ERROR] 'java' was not found on PATH. Install JDK 21 and set JAVA_HOME." -ForegroundColor Red
        exit 1
    }

    if (-not (Test-Path ".\mvnw.cmd")) {
        Write-Host "[ERROR] Maven Wrapper (mvnw.cmd) was not found in: $ProjectRoot" -ForegroundColor Red
        exit 1
    }

    # Ensure tests use isolated Derby test settings without touching existing .\werabe_inventory
    $env:WUMS_DEV_MODE = "true"

    $results = @()

    if ($Scope -eq "all" -or $Scope -eq "root") {
        $rootCode = Invoke-MavenTests -Label "Standalone JavaFX Project (root pom.xml)" -MvnArgs @("clean", "test")
        $results += [PSCustomObject]@{ Target = "root (pom.xml)"; ExitCode = $rootCode }
    }

    if ($Scope -eq "all" -or $Scope -eq "multi") {
        if (Test-Path ".\werabe-inventory-parent\pom.xml") {
            $multiCode = Invoke-MavenTests -Label "Multi-Module Parent (werabe-inventory-parent)" -MvnArgs @("-f", ".\werabe-inventory-parent\pom.xml", "clean", "test")
            $results += [PSCustomObject]@{ Target = "multi-module (werabe-inventory-parent/pom.xml)"; ExitCode = $multiCode }
        } else {
            Write-Host "[ERROR] .\werabe-inventory-parent\pom.xml not found." -ForegroundColor Red
            $results += [PSCustomObject]@{ Target = "multi-module (werabe-inventory-parent/pom.xml)"; ExitCode = 1 }
        }
    }

    Write-Host ""
    Write-Host "============================================================" -ForegroundColor Cyan
    Write-Host "  Test Summary" -ForegroundColor Cyan
    Write-Host "============================================================" -ForegroundColor Cyan

    $overallExitCode = 0
    foreach ($r in $results) {
        $status = if ($r.ExitCode -eq 0) { "PASS" } else { "FAIL" }
        $color = if ($r.ExitCode -eq 0) { "Green" } else { "Red" }
        Write-Host ("  [{0}] {1} -> exit code {2}" -f $status, $r.Target, $r.ExitCode) -ForegroundColor $color
        if ($r.ExitCode -ne 0) {
            $overallExitCode = $r.ExitCode
        }
    }

    if ($overallExitCode -ne 0) {
        Write-Host ""
        Write-Host "Tips:" -ForegroundColor Yellow
        Write-Host "  - Confirm JDK 21 is active (java -version) and JAVA_HOME is set." -ForegroundColor Gray
        Write-Host "  - Inspect Surefire reports in target\surefire-reports\ or module target directories." -ForegroundColor Gray
        Write-Host "  - Check derby.log if a Derby test failed to boot." -ForegroundColor Gray
    }

    exit $overallExitCode
}
finally {
    Pop-Location
}
