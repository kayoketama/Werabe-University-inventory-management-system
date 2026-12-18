<#
.SYNOPSIS
    Launches the Werabe University Inventory Management System (WUMS) JavaFX desktop client
    using Apache Derby Embedded 10.17.1.0.

.DESCRIPTION
    Configures Derby Embedded environment variables safely (without modifying or deleting any
    existing database directory or credentials) and launches the application via Maven Wrapper.
#>
[CmdletBinding()]
param(
    [string]$DatabasePath = "werabe_inventory",
    [switch]$SkipJavaCheck
)

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Push-Location $ProjectRoot

try {
    Write-Host "============================================================" -ForegroundColor Cyan
    Write-Host "  WUMS - Werabe University Inventory Management System" -ForegroundColor Cyan
    Write-Host "  Database Mode: Apache Derby Embedded 10.17.1.0" -ForegroundColor Cyan
    Write-Host "============================================================" -ForegroundColor Cyan
    Write-Host ""

    if (-not $SkipJavaCheck) {
        $javaCmd = Get-Command java -ErrorAction SilentlyContinue
        if (-not $javaCmd) {
            Write-Host "[ERROR] 'java' was not found on PATH." -ForegroundColor Red
            Write-Host "Please install JDK 21 and set JAVA_HOME + PATH before running this script." -ForegroundColor Yellow
            Write-Host "Example (PowerShell):" -ForegroundColor Yellow
            Write-Host '  $env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21..."' -ForegroundColor Gray
            Write-Host '  $env:Path = "$env:JAVA_HOME\bin;$env:Path"' -ForegroundColor Gray
            exit 1
        }

        if (-not $env:JAVA_HOME) {
            Write-Host "[WARN] JAVA_HOME is not set. Maven Wrapper works best when JAVA_HOME points to JDK 21." -ForegroundColor Yellow
        } else {
            Write-Host "[INFO] JAVA_HOME = $env:JAVA_HOME" -ForegroundColor DarkGray
        }
    }

    if (-not (Test-Path ".\mvnw.cmd")) {
        Write-Host "[ERROR] Maven Wrapper (mvnw.cmd) was not found in: $ProjectRoot" -ForegroundColor Red
        exit 1
    }

    # Resolve a single consistent absolute Derby path so Maven, PowerShell, and NetBeans share one DB
    if ([System.IO.Path]::IsPathRooted($DatabasePath)) {
        $resolvedDbPath = $DatabasePath
    } else {
        $normalizedRel = $DatabasePath -replace '^[.][\\/]', ''
        $resolvedDbPath = [System.IO.Path]::GetFullPath((Join-Path $ProjectRoot $normalizedRel))
    }

    # Configure Derby Embedded runtime environment variables
    $env:DB_TYPE = "derby"
    $env:DERBY_MODE = "embedded"
    $env:DERBY_DATABASE = $resolvedDbPath
    $env:DERBY_AUTO_INIT = "true"
    $env:WUMS_DEV_MODE = "true"

    Write-Host "[INFO] DB_TYPE         = $env:DB_TYPE" -ForegroundColor Green
    Write-Host "[INFO] DERBY_MODE      = $env:DERBY_MODE" -ForegroundColor Green
    Write-Host "[INFO] DERBY_DATABASE  = $env:DERBY_DATABASE" -ForegroundColor Green
    Write-Host "[INFO] DERBY_AUTO_INIT = $env:DERBY_AUTO_INIT" -ForegroundColor Green
    Write-Host "[INFO] WUMS_DEV_MODE   = $env:WUMS_DEV_MODE" -ForegroundColor Green
    Write-Host ""

    # Non-destructive check for an active Derby lock file
    $lockFile = Join-Path $resolvedDbPath "db.lck"
    if (Test-Path $lockFile) {
        Write-Host "[WARN] Lock file detected: $lockFile" -ForegroundColor Yellow
        Write-Host "[WARN] Another process (e.g., NetBeans Services DB browser or another WUMS instance)" -ForegroundColor Yellow
        Write-Host "       may currently hold the Derby database open (SQLState XSDB6 / XJ040)." -ForegroundColor Yellow
        Write-Host "       Do NOT delete db.lck while another process is running; disconnect/close it first." -ForegroundColor Yellow
        Write-Host ""
    }

    if (-not (Test-Path $resolvedDbPath)) {
        Write-Host "[INFO] Database directory '$resolvedDbPath' does not exist yet." -ForegroundColor DarkCyan
        Write-Host "       Apache Derby will create and initialize it automatically on first launch." -ForegroundColor DarkCyan
        Write-Host ""
    } else {
        Write-Host "[INFO] Existing database directory found: $resolvedDbPath (preserved, not overwritten)." -ForegroundColor DarkCyan
        Write-Host ""
    }

    Write-Host "[INFO] Starting JavaFX application via .\mvnw.cmd javafx:run ..." -ForegroundColor Cyan
    & .\mvnw.cmd javafx:run
    $exitCode = $LASTEXITCODE

    if ($exitCode -ne 0) {
        Write-Host ""
        Write-Host "============================================================" -ForegroundColor Red
        Write-Host "  WUMS launch failed (exit code: $exitCode)" -ForegroundColor Red
        Write-Host "============================================================" -ForegroundColor Red
        Write-Host "Troubleshooting checklist:" -ForegroundColor Yellow
        Write-Host "  1. Confirm JDK 21 is installed and JAVA_HOME points to it (run: java -version)." -ForegroundColor Gray
        Write-Host "  2. If you see XSDB6 or XJ040 ('Another instance of Derby may have already booted'):" -ForegroundColor Gray
        Write-Host "     Close any other WUMS window and disconnect Derby in NetBeans Services." -ForegroundColor Gray
        Write-Host "  3. If dependencies could not be downloaded, verify internet access and retry." -ForegroundColor Gray
        Write-Host "  4. Check derby.log in this folder (if created) for Derby engine details." -ForegroundColor Gray
        Write-Host "  5. Run .\test-wums-derby.ps1 to inspect unit/integration test diagnostics." -ForegroundColor Gray
        exit $exitCode
    }

    Write-Host ""
    Write-Host "[INFO] WUMS closed normally (exit code: 0)." -ForegroundColor Green
    exit 0
}
finally {
    Pop-Location
}
