<#
.SYNOPSIS
    Connect to Android device via Wireless ADB (Pair + Connect or Connect only).
    Supports Android 11+ wireless debugging.
#>

[CmdletBinding()]
param()

$ErrorActionPreference = "Continue"

# ─────────────────────────────────────────
# 1. Locate ADB — prefer SDK, fallback to PATH
# ─────────────────────────────────────────
$adbCandidates = @(
    "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe",
    "C:\Users\$env:USERNAME\Downloads\platform-tools\adb.exe",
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
    Write-Host ""
    Write-Host " [ERROR] adb.exe not found!" -ForegroundColor Red
    Write-Host "  → Install Android SDK platform-tools or add adb.exe to PATH." -ForegroundColor Yellow
    Write-Host ""
    exit 1
}

# ─────────────────────────────────────────
# 2. Kill stale ADB server to avoid version conflicts
# ─────────────────────────────────────────
Write-Host ""
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "   AliveTasks  •  Wireless ADB Connector  " -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "  ADB : $adbPath" -ForegroundColor DarkGray
Write-Host ""

Write-Host "Restarting ADB server (clears stale connections)..." -ForegroundColor DarkGray
& $adbPath kill-server 2>&1 | Out-Null
Start-Sleep -Milliseconds 600
& $adbPath start-server 2>&1 | Out-Null
Start-Sleep -Milliseconds 400

# ─────────────────────────────────────────
# 3. Device IP
# ─────────────────────────────────────────
$ipPrefix = "192.168.1."
Write-Host "  On your phone: Settings → Developer Options → Wireless Debugging" -ForegroundColor DarkGray
Write-Host ""
do {
    $lastOctet = (Read-Host "  Last IP segment (${ipPrefix}___)").Trim()
} until ($lastOctet -match '^[0-9]{1,3}$' -and [int]$lastOctet -le 255)
$deviceIp = "$ipPrefix$([int]$lastOctet)"

# ─────────────────────────────────────────
# 4. Action menu
# ─────────────────────────────────────────
Write-Host ""
Write-Host "  What would you like to do?" -ForegroundColor Yellow
Write-Host "    [1]  Pair + Connect   (first time, needs pairing code + 2 ports)"
Write-Host "    [2]  Connect only     (already paired, just enter the main port)"
Write-Host "    [3]  Show connected devices"
Write-Host ""
$choice = Read-Host "  Choose [1/2/3]  (default: 2)"
if ([string]::IsNullOrWhiteSpace($choice)) { $choice = "2" }

# ─────────────────────────────────────────
# Helper: pretty result line
# ─────────────────────────────────────────
function Show-Result($label, $output) {
    Write-Host ""
    Write-Host "  → $label" -ForegroundColor Cyan
    $output | ForEach-Object { Write-Host "    $_" }
}

# ─────────────────────────────────────────
# OPTION 1: Pair then Connect
# ─────────────────────────────────────────
if ($choice -eq "1") {
    Write-Host ""
    Write-Host "──────────────────────────────────────────" -ForegroundColor DarkGray
    Write-Host "  STEP 1 of 2 — PAIRING" -ForegroundColor Green
    Write-Host "──────────────────────────────────────────" -ForegroundColor DarkGray
    Write-Host "  On phone: tap 'Pair device with pairing code'" -ForegroundColor DarkGray
    Write-Host "  You will see a 6-digit code AND a pairing port (e.g. 39655)." -ForegroundColor DarkGray
    Write-Host ""

    # Pairing port
    $pairPort = ""
    while ([string]::IsNullOrWhiteSpace($pairPort)) {
        $pairPort = (Read-Host "  Pairing port (e.g. 39655)").Trim()
    }

    # Pairing code
    $pairCode = ""
    while ([string]::IsNullOrWhiteSpace($pairCode) -or $pairCode.Length -ne 6) {
        $raw = (Read-Host "  6-digit pairing code (e.g. 436302)").Trim()
        # Strip any accidental spaces
        $pairCode = $raw -replace '\s', ''
        if ($pairCode.Length -ne 6) {
            Write-Host "  [!] Code must be exactly 6 digits. Try again." -ForegroundColor Yellow
            $pairCode = ""
        }
    }

    Write-Host ""
    Write-Host "  Pairing $deviceIp`:$pairPort ..." -ForegroundColor Cyan

    # Run adb pair — code as separate arg (ADB 1.0.41 accepts it on CLI)
    $pairResult = & $adbPath pair "${deviceIp}:${pairPort}" $pairCode 2>&1
    Show-Result "Pair result" $pairResult

    # Check for success
    $pairSuccess = ($pairResult | Where-Object { $_ -match "Successfully paired" }) -ne $null
    if (-not $pairSuccess) {
        Write-Host ""
        Write-Host "  [WARN] Pairing may not have succeeded. Possible reasons:" -ForegroundColor Yellow
        Write-Host "    • Wrong pairing port (use the port under 'Pair device with pairing code'," -ForegroundColor Yellow
        Write-Host "      NOT the port on the main Wireless Debugging screen)" -ForegroundColor Yellow
        Write-Host "    • Code expired — codes refresh every ~60 s, try again quickly" -ForegroundColor Yellow
        Write-Host "    • Phone screen turned off mid-pairing" -ForegroundColor Yellow
        Write-Host ""
        $retry = Read-Host "  Retry pairing? [y/N]"
        if ($retry -match "^[Yy]") {
            Write-Host "  → Re-run this script and try option 1 again." -ForegroundColor Cyan
            exit 0
        }
    }

    Write-Host ""
    Write-Host "──────────────────────────────────────────" -ForegroundColor DarkGray
    Write-Host "  STEP 2 of 2 — CONNECTING" -ForegroundColor Green
    Write-Host "──────────────────────────────────────────" -ForegroundColor DarkGray
    Write-Host "  On phone: look at the MAIN Wireless Debugging screen." -ForegroundColor DarkGray
    Write-Host "  Use the port shown next to 'IP address & Port' (e.g. 37893)." -ForegroundColor DarkGray
    Write-Host ""

    $mainPort = ""
    while ([string]::IsNullOrWhiteSpace($mainPort)) {
        $mainPort = (Read-Host "  Main port (e.g. 37893)").Trim()
    }

    Write-Host ""
    Write-Host "  Connecting $deviceIp`:$mainPort ..." -ForegroundColor Cyan
    $connResult = & $adbPath connect "${deviceIp}:${mainPort}" 2>&1
    Show-Result "Connect result" $connResult
}

# ─────────────────────────────────────────
# OPTION 2: Connect only
# ─────────────────────────────────────────
elseif ($choice -eq "2") {
    Write-Host ""
    Write-Host "──────────────────────────────────────────" -ForegroundColor DarkGray
    Write-Host "  CONNECTING" -ForegroundColor Green
    Write-Host "──────────────────────────────────────────" -ForegroundColor DarkGray
    Write-Host "  Use the port shown on 'IP address & Port' on the Wireless Debugging screen." -ForegroundColor DarkGray
    Write-Host ""

    $mainPort = ""
    while ([string]::IsNullOrWhiteSpace($mainPort)) {
        $mainPort = (Read-Host "  Main port (e.g. 37893)").Trim()
    }

    Write-Host ""
    Write-Host "  Connecting $deviceIp`:$mainPort ..." -ForegroundColor Cyan
    $connResult = & $adbPath connect "${deviceIp}:${mainPort}" 2>&1
    Show-Result "Connect result" $connResult
}

# ─────────────────────────────────────────
# OPTION 3: Devices list only
# ─────────────────────────────────────────
# (falls through to the final devices listing below)

# ─────────────────────────────────────────
# 5. Always show device list at the end
# ─────────────────────────────────────────
Write-Host ""
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "  Connected Devices:" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
& $adbPath devices -l
Write-Host ""
