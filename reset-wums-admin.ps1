<#
.SYNOPSIS
    Safely inspects or resets the administrator password in the existing local
    Apache Derby Embedded database WITHOUT deleting data or touching MySQL.

.DESCRIPTION
    Uses the project's existing PasswordUtil (jBCrypt cost 10) via AdminPasswordResetTool.
    Creates an online Derby backup before updating ONLY password_hash for username 'admin'.
    Never prints, logs, or passes the plaintext password as a command-line argument.

.PARAMETER Username
    Administrator username to recover (default: admin).

.PARAMETER DatabasePath
    Path to the Derby database folder. Defaults to <project-root>\werabe_inventory.

.PARAMETER DryRun
    Inspects the database path, existing admin record, and inventory counts without changing anything.
#>
[CmdletBinding()]
param(
    [string]$Username = "admin",
    [string]$DatabasePath = "",
    [switch]$DryRun
)

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Push-Location $ProjectRoot

$classpathFile = Join-Path $env:TEMP ("wums-cp-" + [guid]::NewGuid().ToString("N") + ".txt")
$previousResetPass = $env:WUMS_RESET_ADMIN_PASSWORD

try {
    Write-Host "============================================================" -ForegroundColor Cyan
    Write-Host "  WUMS - Safe Derby Administrator Password Recovery" -ForegroundColor Cyan
    Write-Host "============================================================" -ForegroundColor Cyan
    Write-Host ""

    if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
        Write-Host "[ERROR] 'java' was not found on PATH. Install JDK 21 and set JAVA_HOME." -ForegroundColor Red
        exit 1
    }

    if (-not (Test-Path ".\mvnw.cmd")) {
        Write-Host "[ERROR] Maven Wrapper (mvnw.cmd) was not found in: $ProjectRoot" -ForegroundColor Red
        exit 1
    }

    if ([string]::IsNullOrWhiteSpace($DatabasePath)) {
        $resolvedDb = Join-Path $ProjectRoot "werabe_inventory"
    } elseif ([System.IO.Path]::IsPathRooted($DatabasePath)) {
        $resolvedDb = $DatabasePath
    } else {
        $resolvedDb = [System.IO.Path]::GetFullPath((Join-Path $ProjectRoot $DatabasePath))
    }

    if (-not (Test-Path $resolvedDb -PathType Container)) {
        Write-Host "[ERROR] Derby database directory not found: $resolvedDb" -ForegroundColor Red
        Write-Host "Refusing to create a new empty database. Check the path and retry." -ForegroundColor Yellow
        exit 3
    }

    $lockFile = Join-Path $resolvedDb "db.lck"
    if (Test-Path $lockFile) {
        Write-Host "[WARN] Lock file detected: $lockFile" -ForegroundColor Yellow
        Write-Host "       Close any running WUMS window and disconnect Derby in NetBeans Services first." -ForegroundColor Yellow
        Write-Host "       Do NOT delete db.lck while another process is running." -ForegroundColor Yellow
        Write-Host ""
    }

    Write-Host "[INFO] Target Derby DB : $resolvedDb" -ForegroundColor Green
    Write-Host "[INFO] Target Username : $Username" -ForegroundColor Green
    Write-Host "[INFO] Auto-Init       : false (will never recreate or re-seed tables)" -ForegroundColor DarkCyan
    Write-Host ""

    # Force Derby Embedded against the exact resolved path with auto-init disabled
    $env:DB_TYPE = "derby"
    $env:DERBY_MODE = "embedded"
    $env:DERBY_DATABASE = $resolvedDb
    $env:DERBY_AUTO_INIT = "false"

    Write-Host "[INFO] Compiling project classes and resolving Maven classpath..." -ForegroundColor Cyan
    & .\mvnw.cmd -q -DskipTests compile dependency:build-classpath "-Dmdep.outputFile=$classpathFile"
    if ($LASTEXITCODE -ne 0) {
        Write-Host "[ERROR] Maven compile/classpath build failed (exit code: $LASTEXITCODE)." -ForegroundColor Red
        exit $LASTEXITCODE
    }

    $deps = (Get-Content -Raw $classpathFile).Trim()
    $cp = (Join-Path $ProjectRoot "target\classes") + ";" + $deps

    $toolArgs = @("--username=$Username")
    if ($DryRun) {
        $toolArgs += "--dry-run"
    } else {
        $secure1 = Read-Host "Enter new password for '$Username' (min 8 chars)" -AsSecureString
        $secure2 = Read-Host "Confirm new password for '$Username'" -AsSecureString

        $bstr1 = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure1)
        $bstr2 = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure2)
        try {
            $plain1 = [System.Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr1)
            $plain2 = [System.Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr2)
        }
        finally {
            [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr1)
            [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr2)
        }

        if ($plain1 -ne $plain2) {
            Write-Host "[ERROR] Passwords do not match. No changes were made." -ForegroundColor Red
            exit 2
        }
        if ($plain1.Length -lt 8) {
            Write-Host "[ERROR] Password must be at least 8 characters long. No changes were made." -ForegroundColor Red
            exit 2
        }

        # Pass ONLY via transient process environment variable (never CLI args or stdout)
        $env:WUMS_RESET_ADMIN_PASSWORD = $plain1
        $plain1 = $null
        $plain2 = $null
    }

    Write-Host ""
    & java -cp $cp com.werabe.inventory.util.AdminPasswordResetTool @toolArgs
    exit $LASTEXITCODE
}
finally {
    if ($null -eq $previousResetPass) {
        Remove-Item Env:WUMS_RESET_ADMIN_PASSWORD -ErrorAction SilentlyContinue
    } else {
        $env:WUMS_RESET_ADMIN_PASSWORD = $previousResetPass
    }
    if (Test-Path $classpathFile) {
        Remove-Item $classpathFile -Force -ErrorAction SilentlyContinue
    }
    Pop-Location
}
