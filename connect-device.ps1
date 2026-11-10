<#
.SYNOPSIS
    Connect to Android mobile device via Wireless ADB (Pair + Connect or Connect only).
#>

[CmdletBinding()]
param()

$ErrorActionPreference = "Continue"

# 1. Locate ADB
$adbCandidates = @(
    "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe",
    "C:\Users\arjun\Downloads\platform-tools\adb.exe",
    "adb.exe"
)

$adbPath = $null
foreach ($candidate in $adbCandidates) {
    if (Test-Path $candidate -ErrorAction SilentlyContinue) {
        $adbPath = $candidate
        break
    }
    $cmd = Get-Command $candidate -ErrorAction SilentlyContinue
    if ($cmd) {
        $adbPath = $cmd.Source
        break
    }
}

if (-not $adbPath) {
    Write-Host "[ERROR] adb.exe could not be found! Please verify Android SDK platform-tools." -ForegroundColor Red
    exit 1
}

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "   AliveTasks Wireless ADB Connector      " -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "Using ADB: $adbPath" -ForegroundColor DarkGray
Write-Host ""

# 2. Ask for Device IP (Default: 192.168.1.39)
$defaultIp = "192.168.1.39"
$inputIp = Read-Host "Enter Device IP (Press Enter for [$defaultIp])"
$deviceIp = if ([string]::IsNullOrWhiteSpace($inputIp)) { $defaultIp } else { $inputIp.Trim() }

Write-Host ""
Write-Host "Select an action:" -ForegroundColor Yellow
Write-Host "  [1] Pair and Connect (New 6-digit code + pairing port, then connect)"
Write-Host "  [2] Connect only     (Already paired, just enter current main port)"
$choice = Read-Host "Choose option [1 or 2] (Default: 1)"

if ([string]::IsNullOrWhiteSpace($choice)) {
    $choice = "1"
}

if ($choice -eq "1") {
    Write-Host "`n--- STEP 1: PAIRING ---" -ForegroundColor Green
    $pairPort = Read-Host "Enter Pairing Port (e.g. 39655)"
    while ([string]::IsNullOrWhiteSpace($pairPort)) {
        $pairPort = Read-Host "Pairing Port cannot be empty. Enter Pairing Port"
    }
    
    $pairCode = Read-Host "Enter 6-digit Pairing Code (e.g. 436302)"
    while ([string]::IsNullOrWhiteSpace($pairCode)) {
        $pairCode = Read-Host "Pairing Code cannot be empty. Enter Pairing Code"
    }

    Write-Host "`nPairing with ${deviceIp}:${pairPort} using code ${pairCode}..." -ForegroundColor Cyan
    & $adbPath pair "${deviceIp}:${pairPort}" $pairCode

    Write-Host "`n--- STEP 2: CONNECTING ---" -ForegroundColor Green
    $mainPort = Read-Host "Enter Main Port (from 'IP address & Port' on main screen, e.g. 37893)"
    while ([string]::IsNullOrWhiteSpace($mainPort)) {
        $mainPort = Read-Host "Main Port cannot be empty. Enter Main Port"
    }

    Write-Host "`nConnecting to ${deviceIp}:${mainPort}..." -ForegroundColor Cyan
    & $adbPath connect "${deviceIp}:${mainPort}"
}
else {
    Write-Host "`n--- CONNECTING ---" -ForegroundColor Green
    $mainPort = Read-Host "Enter Main Port (from 'IP address & Port', e.g. 37893)"
    while ([string]::IsNullOrWhiteSpace($mainPort)) {
        $mainPort = Read-Host "Main Port cannot be empty. Enter Main Port"
    }

    Write-Host "`nConnecting to ${deviceIp}:${mainPort}..." -ForegroundColor Cyan
    & $adbPath connect "${deviceIp}:${mainPort}"
}

Write-Host "`n==========================================" -ForegroundColor Cyan
Write-Host "Connected Devices:" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
& $adbPath devices -l
Write-Host ""
