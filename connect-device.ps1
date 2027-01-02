<#
.SYNOPSIS
    Build, install and launch AliveTasks over wireless ADB, or manage the connection.
.EXAMPLE
    .\connect-device.ps1
.EXAMPLE
    .\connect-device.ps1 -Mode Release
.EXAMPLE
    .\connect-device.ps1 -Mode Staging
.EXAMPLE
    .\connect-device.ps1 7
.EXAMPLE
    .\connect-device.ps1 8
.EXAMPLE
    .\connect-device.ps1 -Mode Connect -Serial '192.168.1.42:38961'
.EXAMPLE
    .\connect-device.ps1 -Mode Pair -Serial '192.168.1.42:38961'
#>
[CmdletBinding()]
param(
    [Parameter(Position = 0)]
    [ValidateSet('Debug', 'Release', 'Staging', 'Devices', 'Connect', 'Pair', 'Discover', 'CleanDebug', 'CleanRelease', '1', '2', '3', '4', '5', '6', '7', '8', '9')]
    [string]$Mode,
    [string]$Serial,
    [switch]$BuildOnly
)

$ErrorActionPreference = 'Stop'

# Fresh Windows installations may have JDK 17 installed but JAVA_HOME is not
# available in the PowerShell process that launches this script.
if (!$env:JAVA_HOME -or !(Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin\java.exe') -PathType Leaf)) {
    $jdkCandidates = @(
        "$env:ProgramFiles\Eclipse Adoptium",
        "$env:ProgramFiles\Java",
        "$env:LOCALAPPDATA\Programs\Eclipse Adoptium"
    )
    $jdkMatches = foreach ($root in $jdkCandidates) {
        if (Test-Path -LiteralPath $root -PathType Container) {
            Get-ChildItem -LiteralPath $root -Directory -ErrorAction SilentlyContinue |
                Where-Object { Test-Path -LiteralPath (Join-Path $_.FullName 'bin\java.exe') -PathType Leaf }
        }
    }
    $jdk = $jdkMatches | Sort-Object FullName -Descending | Select-Object -First 1
    if (!$jdk -and (Test-Path -LiteralPath "$env:ProgramFiles\Android\Android Studio\jbr\bin\java.exe" -PathType Leaf)) {
        $jdk = Get-Item -LiteralPath "$env:ProgramFiles\Android\Android Studio\jbr"
    }
    if ($jdk) {
        $env:JAVA_HOME = $jdk.FullName
        $env:Path = "$(Join-Path $env:JAVA_HOME 'bin');$env:Path"
    }
}

$modes = [ordered]@{
    '1' = 'Debug'
    '2' = 'Release'
    '3' = 'Devices'
    '4' = 'Connect'
    '5' = 'Pair'
    '6' = 'Discover'
    '7' = 'CleanDebug'
    '8' = 'CleanRelease'
    '9' = 'Staging'
}

if (!$PSBoundParameters.ContainsKey('Mode')) {
    $choices = if ($BuildOnly) { @('1', '2', '7', '8', '9') } else { $modes.Keys }
    foreach ($number in $choices) {
        $label = if ($number -in '7', '8') {
            $buildType = if ($number -eq '7') { 'Debug' } else { 'Release' }
            if ($BuildOnly) { "Clean cache and build $buildType" } else { "Clean cache, build and install $buildType" }
        } else { $modes[$number] }
        Write-Host "  [$number] $label"
    }
    do {
        $choice = (Read-Host 'Choose a mode').Trim()
        if ($choice -notin $choices) { Write-Host 'Enter one of the listed numbers.' }
    } until ($choice -in $choices)
    $Mode = $choice
}
if ($modes.Contains($Mode)) { $Mode = $modes[$Mode] }

function Find-Adb {
    foreach ($sdk in @(
        $env:ANDROID_HOME,
        $env:ANDROID_SDK_ROOT,
        "$env:LOCALAPPDATA\Android\Sdk",
        "$env:USERPROFILE\AppData\Local\Android\Sdk"
    ) | Select-Object -Unique) {
        if ($sdk) {
            $candidate = Join-Path $sdk 'platform-tools\adb.exe'
            if (Test-Path -LiteralPath $candidate -PathType Leaf) { return $candidate }
        }
    }
    return (Get-Command adb.exe -CommandType Application -ErrorAction Stop).Source
}

function Invoke-Adb {
    & $adb @args
    if ($LASTEXITCODE -ne 0) { throw "ADB $($args[0]) failed (exit $LASTEXITCODE)." }
}

function Get-WirelessDevices {
    $devices = @(Invoke-Adb devices -l)
    foreach ($line in $devices) {
        if ($line -match '^(?<serial>\S*(?::\d+|\._adb-tls-connect\._tcp\.?))\s+device(?:\s|$)') {
            $Matches.serial
        }
    }
}

function Invoke-AdbPairing([string]$PairAddress, [Security.SecureString]$SecureCode) {
    # Pass exactly six ASCII digits and LF. A PowerShell native pipeline can add a CR
    # or encoding prefix to the line read by adb. Keep the code off the command line.
    $process = [Diagnostics.Process]::new()
    try {
        $code = ([System.Net.NetworkCredential]::new('', $SecureCode)).Password
        if ($code -notmatch '^[0-9]{6}\z') { throw 'The pairing code must be exactly six digits.' }
        $inputBytes = [Text.Encoding]::ASCII.GetBytes($code + [char]10)
        $process.StartInfo.FileName = $adb
        $process.StartInfo.Arguments = "pair $PairAddress"
        $process.StartInfo.UseShellExecute = $false
        $process.StartInfo.CreateNoWindow = $true
        $process.StartInfo.RedirectStandardInput = $true
        $process.StartInfo.RedirectStandardOutput = $true
        $process.StartInfo.RedirectStandardError = $true
        # Windows PowerShell's .NET Framework may emit a UTF-8 BOM at Start(), even
        # when writing to BaseStream. Newer runtimes support a process-local encoding.
        $encoding = [Text.UTF8Encoding]::new($false)
        if ($process.StartInfo.PSObject.Properties['StandardInputEncoding']) {
            $process.StartInfo.StandardInputEncoding = $encoding
            [void]$process.Start()
        } else {
            $originalEncoding = [Console]::InputEncoding
            try {
                [Console]::InputEncoding = $encoding
                [void]$process.Start()
            } finally {
                [Console]::InputEncoding = $originalEncoding
            }
        }
        $stdout = $process.StandardOutput.ReadToEndAsync()
        $stderr = $process.StandardError.ReadToEndAsync()
        $stream = $process.StandardInput.BaseStream
        $stream.Write($inputBytes, 0, $inputBytes.Length)
        $stream.Close()
        $process.WaitForExit()
        $output = ($stdout.Result + ' ' + $stderr.Result).Replace($code, '******').Trim()
        $output = ($output -replace '^Enter pairing code:\s*', '').Trim()
        if ($process.ExitCode -ne 0 -or $output -notmatch 'Successfully paired') {
            throw "Could not pair with $PairAddress. $output Open 'Pair device with pairing code' again and use its current port and code. Leave that screen open until pairing finishes."
        }
        Write-Host $output
    } finally {
        if ($inputBytes) { [Array]::Clear($inputBytes, 0, $inputBytes.Length) }
        $code = $null
        $process.Dispose()
    }
}

function Resolve-WirelessAddress([string]$Address) {
    if ($Address -match '^(?<octet>\d{1,3}):(?<port>\d{1,5})$' -and [int]$Matches.octet -le 255) {
        $Address = "192.168.1.$([int]$Matches.octet):$($Matches.port)"
    }
    if ($Address -notmatch '^(?:[\w.-]+|\[[\da-fA-F:]+\]):\d+$') {
        throw 'Enter the device address in host:port format.'
    }
    return $Address
}

function Connect-WirelessDevice([string]$Address, [switch]$Pair) {
    if (!$Address) { $Address = (Read-Host 'Main Wireless debugging address (example: 42:38961 or 192.168.1.42:38961)').Trim() }
    $Address = Resolve-WirelessAddress $Address
    if ($Pair) {
        $deviceHost = $Address -replace ':\d+$', ''
        $prompt = 'Pairing screen port or address (example: 39655 or 42:39655)'
        $detected = @()
        try {
            $detected = @(Get-WirelessAdvertisements -Pairing | ForEach-Object Address |
                Where-Object { ($_ -replace ':\d+$', '') -eq $deviceHost } | Sort-Object -Unique)
        } catch {
            Write-Verbose 'Wireless discovery unavailable. Enter the port shown on the phone.'
        }
        if ($detected.Count -eq 1) { $prompt += " [Enter for $($detected[0])]" }
        $pairAddress = (Read-Host $prompt).Trim()
        if (!$pairAddress -and $detected.Count -eq 1) { $pairAddress = $detected[0] }
        if ($pairAddress -match '^\d{1,5}$') {
            $pairAddress = "${deviceHost}:$pairAddress"
        }
        $pairAddress = Resolve-WirelessAddress $pairAddress
        if (($pairAddress -replace ':\d+$', '') -ne $deviceHost) {
            throw "The pairing and connection addresses must refer to the same phone ($deviceHost)."
        }
        if ($pairAddress -eq $Address) {
            throw "The pairing screen uses a separate port. Use the port next to the six-digit code."
        }
        if ($detected.Count -eq 1 -and $pairAddress -ne $detected[0]) {
            Write-Warning "ADB advertises $($detected[0]) for pairing. Check the port on the phone before entering the code."
        }
        Write-Host "Pairing with $pairAddress and connecting to $Address..."
        $secureCode = Read-Host 'Six-digit pairing code' -AsSecureString
        try {
            Invoke-AdbPairing -PairAddress $pairAddress -SecureCode $secureCode
        } finally {
            $secureCode.Dispose()
        }
    }
    Invoke-Adb connect $Address | ForEach-Object { Write-Host $_ }
    return $Address
}

function Get-WirelessAdvertisements([switch]$Pairing) {
    $service = if ($Pairing) { 'pairing' } else { 'connect' }
    Invoke-Adb mdns services | ForEach-Object {
        if ($_ -match '^\s*(?<name>\S+)\s+_adb-tls-(?<service>pairing|connect)\._tcp\.?\s+(?<address>\S+:\d+)\s*$' -and
            $Matches.service -eq $service) {
            [pscustomobject]@{ Name = $Matches.name; Address = $Matches.address }
        }
    }
}

function Select-WirelessDevice([string[]]$Devices) {
    if ($Devices.Count -gt 1) {
        try {
            foreach ($record in Get-WirelessAdvertisements) {
                if ($record.Address -in $Devices) {
                    $alias = "$($record.Name)._adb-tls-connect._tcp"
                    $Devices = @($Devices | Where-Object { $_.TrimEnd('.') -ne $alias })
                }
            }
        } catch {
            Write-Warning 'Could not match discovery names to IP addresses.'
        }
    }
    if ($Devices.Count -eq 1) { return $Devices[0] }
    for ($i = 0; $i -lt $Devices.Count; $i++) {
        Write-Host "  [$($i + 1)] $($Devices[$i])"
    }
    do {
        $index = 0
        $choice = Read-Host 'Choose a connected device, or 0 to cancel'
    } until ([int]::TryParse($choice, [ref]$index) -and $index -ge 0 -and $index -le $Devices.Count)
    if ($index -gt 0) { return $Devices[$index - 1] }
}

function Find-WirelessAddress {
    $addresses = @(Get-WirelessAdvertisements | ForEach-Object Address | Sort-Object -Unique)
    if ($addresses.Count -eq 0) {
        Write-Warning 'ADB discovery found no phone. Turn on Wireless debugging, or enter the address manually.'
        return
    }
    if ($addresses.Count -eq 1) { return $addresses[0] }
    for ($i = 0; $i -lt $addresses.Count; $i++) {
        Write-Host "  [$($i + 1)] $($addresses[$i])"
    }
    do {
        $index = 0
        $choice = Read-Host 'Choose a discovered address, or 0 to cancel'
    } until ([int]::TryParse($choice, [ref]$index) -and $index -ge 0 -and $index -le $addresses.Count)
    if ($index -gt 0) { return $addresses[$index - 1] }
}

function Wait-WirelessDevice([string]$Address) {
    for ($attempt = 0; $attempt -lt 8; $attempt++) {
        if ($Address -in @(Get-WirelessDevices)) { return $true }
        Start-Sleep -Milliseconds 500
    }
    return $false
}

function Read-WirelessConnection([string]$Address, [switch]$DiscoverFirst) {
    Write-Host 'No authorized wireless device is connected.'
    while ($true) {
        if ($DiscoverFirst) {
            $choice = '4'
            $DiscoverFirst = $false
        } else {
            $choice = (Read-Host '[1] Connect  [2] Pair and connect  [3] Cancel  [4] Discover').Trim()
        }
        if ($choice -eq '3') { return }
        if ($choice -notin '1', '2', '4') { continue }
        if ($choice -eq '4') {
            $Address = Find-WirelessAddress
            if (!$Address) { continue }
        }
        try {
            $connected = Connect-WirelessDevice -Address $Address -Pair:($choice -eq '2')
            if (Wait-WirelessDevice $connected) { return $connected }
            Write-Warning "Wireless device '$connected' did not come online. Check the address on the phone or pair again."
        } catch {
            Write-Warning $_.Exception.Message
        }
        $Address = $null
    }
}

function Install-WirelessApk([string]$Address, [string]$ApkPath) {
    # Capture ADB's diagnostic output to distinguish a lost connection from an APK rejection.
    $ErrorActionPreference = 'Continue'
    $result = & $adb -s $Address install -r --no-streaming $ApkPath 2>&1
    $installExit = $LASTEXITCODE
    $result | ForEach-Object { Write-Host "$_" }
    if ($installExit -eq 0) { return $true }
    if (($result -join "`n") -match 'device offline|device .*not found|no devices|Error: closed|connection reset|transport.*closed') { return $false }
    throw "ADB could not install the APK on '$Address' (exit $installExit)."
}

if ($Mode -in 'Devices', 'Connect', 'Pair', 'Discover') {
    if ($BuildOnly) { throw '-BuildOnly applies to Debug, Release, Staging, CleanDebug and CleanRelease.' }
    $adb = Find-Adb
    if ($Mode -eq 'Discover') {
        $Serial = Read-WirelessConnection -DiscoverFirst
        if (!$Serial) { return }
    } elseif ($Mode -ne 'Devices') {
        $Serial = Connect-WirelessDevice -Address $Serial -Pair:($Mode -eq 'Pair')
        if (!(Wait-WirelessDevice $Serial)) {
            throw "Wireless device '$Serial' did not come online. Check Wireless debugging or use Pair."
        }
    }
    Invoke-Adb devices -l
    return
}

if (($Mode -in 'Release', 'CleanRelease') -and !(Test-Path -LiteralPath (Join-Path $PSScriptRoot 'app/release-signing.properties') -PathType Leaf)) {
    throw 'A signed release APK requires app/release-signing.properties.'
}

if (!$BuildOnly) {
    $adb = Find-Adb
    $devices = @(Get-WirelessDevices)
    if ($devices.Count -eq 0) {
        $Serial = Read-WirelessConnection $Serial
        if (!$Serial) { return }
        $devices = @($Serial)
    }
    if ($Serial) {
        if ($Serial -notin $devices) { throw "Wireless device '$Serial' is not connected and authorized." }
    } else {
        $Serial = Select-WirelessDevice $devices
        if (!$Serial) { return }
    }
}

$cleanBuild = $Mode -in 'CleanDebug', 'CleanRelease'
$variant = ($Mode -replace '^Clean', '').ToLowerInvariant()
$task = ':app:assemble' + [char]::ToUpperInvariant($variant[0]) + $variant.Substring(1)
$apk = Join-Path $PSScriptRoot "app\build\outputs\apk\$variant\app-$variant.apk"
Push-Location -LiteralPath $PSScriptRoot
try {
    $gradleArgs = @($task, '--console=plain')
    if ($cleanBuild) {
        $projectRoot = (Resolve-Path -LiteralPath $PSScriptRoot).ProviderPath
        $cachePath = Join-Path $projectRoot '.gradle'
        if (Test-Path -LiteralPath $cachePath) {
            $cache = Get-Item -LiteralPath $cachePath -Force
            if ($cache.FullName -ne $cachePath -or !$cache.PSIsContainer -or
                ($cache.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
                throw "Unexpected project cache path: $cachePath"
            }
            Write-Host 'Clearing the project Gradle cache...' -ForegroundColor Cyan
            Remove-Item -LiteralPath $cache.FullName -Recurse -Force
        }
        $gradleArgs = @('clean', $task, '--console=plain', '--no-build-cache', '--no-configuration-cache')
    }
    Write-Host "Building $variant APK..." -ForegroundColor Cyan
    & '.\gradlew.bat' @gradleArgs
    if ($LASTEXITCODE -ne 0) { throw "Gradle failed (exit $LASTEXITCODE)." }
    if (!(Test-Path -LiteralPath $apk -PathType Leaf)) {
        throw "Expected APK not found: $apk. Release installs require the local release signing configuration."
    }
    if (!$BuildOnly) {
        $apkMetadata = Get-Content -LiteralPath (Join-Path (Split-Path -Parent $apk) 'output-metadata.json') -Raw | ConvertFrom-Json
        if (!$apkMetadata.applicationId) { throw "No application ID found for the $variant APK." }
        $launchComponent = "$($apkMetadata.applicationId)/com.example.alivetasks.MainActivity"
        Write-Host "Installing on $Serial..." -ForegroundColor Cyan
        if (!(Install-WirelessApk $Serial $apk)) {
            Write-Warning 'Wireless ADB dropped. Waiting for the device to reconnect.'
            if (!(Wait-WirelessDevice $Serial)) {
                $Serial = Read-WirelessConnection
                if (!$Serial) { Write-Host "APK built: $apk"; return }
            }
            Write-Host "Retrying installation on $Serial without rebuilding..." -ForegroundColor Cyan
            if (!(Install-WirelessApk $Serial $apk)) {
                throw "Wireless ADB dropped again. The APK is available at '$apk'."
            }
        }
        Write-Host "Opening AliveTasks on $Serial..." -ForegroundColor Cyan
        $launchResult = @(Invoke-Adb -s $Serial shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $launchComponent)
        $launchResult | ForEach-Object { Write-Host $_ }
        if (($launchResult -join "`n") -notmatch '(?m)^Status:\s+ok\s*$') {
            throw "APK installed, but AliveTasks could not be opened on '$Serial'."
        }
    }
    Write-Host "APK: $apk" -ForegroundColor Green
} finally {
    Pop-Location
}
