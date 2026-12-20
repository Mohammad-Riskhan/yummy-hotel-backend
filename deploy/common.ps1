# Shared by the other scripts. They run from the "scripts" folder of the installed app.
$ErrorActionPreference = 'Stop'

$BackupPattern = 'yummy-pos-*.zip'

# Values of local.properties, plus the database name and the port.
function Read-Settings([string]$AppDir) {
    $settings = @{}
    foreach ($line in Get-Content (Join-Path $AppDir 'local.properties')) {
        if ($line -match '^\s*([^#=\s]+)\s*=(.*)$') { $settings[$Matches[1]] = $Matches[2].Trim() }
    }
    if ($settings['DB_URL'] -notmatch '/(\w+)\?') { throw 'DB_URL in local.properties has no database name.' }
    $settings['Database'] = $Matches[1]
    return $settings
}

function Get-WarPath([string]$AppDir) { return Join-Path $AppDir 'yummy-pos.war' }

# Finds only the app of this folder, never another Java program.
function Get-AppProcess([string]$AppDir) {
    $war = Get-WarPath $AppDir
    return Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'" |
        Where-Object { $_.CommandLine -and $_.CommandLine.Contains($war) }
}

function Stop-App([string]$AppDir) {
    foreach ($process in @(Get-AppProcess $AppDir)) {
        Stop-Process -Id $process.ProcessId -Force
        Wait-Process -Id $process.ProcessId -Timeout 20 -ErrorAction SilentlyContinue
    }
}

function Test-Port([int]$Port) {
    $client = New-Object Net.Sockets.TcpClient
    try { $client.Connect('localhost', $Port); return $true } catch { return $false } finally { $client.Close() }
}

function Wait-Port([int]$Port, [int]$Seconds) {
    $end = (Get-Date).AddSeconds($Seconds)
    while ((Get-Date) -lt $end) {
        if (Test-Port $Port) { return $true }
        Start-Sleep -Seconds 1
    }
    return $false
}

function Find-MySqlTool([string]$Name) {
    $tool = Get-Item "$env:ProgramFiles\MySQL\MySQL Server *\bin\$Name.exe" -ErrorAction SilentlyContinue |
        Sort-Object FullName | Select-Object -Last 1
    if (-not $tool) { throw "$Name.exe was not found in $env:ProgramFiles\MySQL." }
    return $tool.FullName
}

# Runs a MySQL program. The password goes through the environment, so it is not visible in the process list.
function Invoke-MySqlTool([string]$Name, [string]$User, [string]$Password, [string[]]$Arguments, [string]$InputFile) {
    $tool = Find-MySqlTool $Name
    $env:MYSQL_PWD = $Password
    try {
        if ($InputFile) {
            # A pipe would change the text encoding, so the program reads the file itself.
            $process = Start-Process $tool -ArgumentList (@("-u$User") + $Arguments) -RedirectStandardInput $InputFile -NoNewWindow -Wait -PassThru
            $code = $process.ExitCode
        } else {
            & $tool "-u$User" @Arguments
            $code = $LASTEXITCODE
        }
        if ($code -ne 0) { throw "$Name stopped with error $code." }
    } finally {
        Remove-Item Env:MYSQL_PWD
    }
}

function Show-Message([string]$Text, [string]$Icon = 'Warning') {
    Add-Type -AssemblyName System.Windows.Forms
    [void][Windows.Forms.MessageBox]::Show($Text, 'Yummy POS', 'OK', $Icon)
}
