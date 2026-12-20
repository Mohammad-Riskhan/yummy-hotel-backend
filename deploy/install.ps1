# Builds both apps and installs Yummy POS on this PC. Run it again to update; data and settings stay.
# Needs MySQL 8, Java 17 and Node.js. Admin rights are not needed.
param(
    [string]$InstallDir = 'C:\YummyPOS',
    [string]$Database = 'yummy_pos',
    [int]$Port = 8090,
    # Only for a new database without users. At least 8 characters.
    [string]$AdminPassword,
    # For a practice installation: no shortcuts, automatic start or daily backup.
    [switch]$Practice,
    [switch]$SkipBuild
)
. (Join-Path $PSScriptRoot 'common.ps1')
$backend = Split-Path $PSScriptRoot
$frontend = Join-Path (Split-Path $backend) 'yummy_pos'
$settingsFile = Join-Path $InstallDir 'local.properties'

function New-Secret([int]$Length) {
    $bytes = New-Object byte[] ($Length * 2)
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    return ([Convert]::ToBase64String($bytes) -replace '[^A-Za-z0-9]', '').Substring(0, $Length)
}

function Invoke-Build([string]$Folder, [string]$Command) {
    Push-Location $Folder
    try {
        & $env:ComSpec /c $Command
        if ($LASTEXITCODE -ne 0) { throw "Build failed: $Command" }
    } finally { Pop-Location }
}

# An icon file that holds one PNG picture.
function New-AppIcon([string]$Path) {
    Add-Type -AssemblyName System.Drawing
    $bitmap = New-Object Drawing.Bitmap 64, 64
    $graphics = [Drawing.Graphics]::FromImage($bitmap)
    $graphics.Clear([Drawing.Color]::FromArgb(181, 64, 22))
    $graphics.TextRenderingHint = 'AntiAlias'
    $font = New-Object Drawing.Font 'Segoe UI', 40, ([Drawing.FontStyle]::Bold), ([Drawing.GraphicsUnit]::Pixel)
    $format = New-Object Drawing.StringFormat
    $format.Alignment = 'Center'
    $format.LineAlignment = 'Center'
    $graphics.DrawString('Y', $font, [Drawing.Brushes]::White, (New-Object Drawing.RectangleF 0, 0, 64, 64), $format)
    $png = New-Object IO.MemoryStream
    $bitmap.Save($png, [Drawing.Imaging.ImageFormat]::Png)
    $header = [byte[]](0, 0, 1, 0, 1, 0, 64, 64, 0, 0, 1, 0, 32, 0) + [BitConverter]::GetBytes([int]$png.Length) + [BitConverter]::GetBytes([int]22)
    [IO.File]::WriteAllBytes($Path, $header + $png.ToArray())
}

function New-Shortcut([string]$Path, [string]$Arguments) {
    $shortcut = (New-Object -ComObject WScript.Shell).CreateShortcut($Path)
    $shortcut.TargetPath = "$env:SystemRoot\System32\WindowsPowerShell\v1.0\powershell.exe"
    $shortcut.Arguments = '-NoProfile -WindowStyle Hidden -ExecutionPolicy Bypass -File "{0}\scripts\start.ps1" {1}' -f $InstallDir, $Arguments
    $shortcut.WorkingDirectory = $InstallDir
    $shortcut.IconLocation = "$InstallDir\yummy-pos.ico"
    $shortcut.WindowStyle = 7
    $shortcut.Save()
}

if ($Database -notmatch '^\w+$') { throw 'Use only letters, numbers and _ in the database name.' }
if (-not (Test-Port 3306)) { throw 'MySQL is not running.' }

# 1. Build
if (-not $SkipBuild) {
    Invoke-Build $frontend 'npm run build'
    Invoke-Build $backend '.\mvnw.cmd -q package -DskipTests'
}
$war = Join-Path $backend 'target\yummy_pos_bk-0.0.1-SNAPSHOT.war'

# 2. The folder holds passwords and sales data, so other Windows users cannot open it.
$isUpdate = Test-Path $settingsFile
New-Item -ItemType Directory -Force $InstallDir, "$InstallDir\scripts", "$InstallDir\backups", "$InstallDir\data\menu-images" | Out-Null
& icacls.exe $InstallDir /inheritance:r /grant:r "${env:USERNAME}:(OI)(CI)F" '*S-1-5-18:(OI)(CI)F' '*S-1-5-32-544:(OI)(CI)F' | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'The folder could not be protected.' }

# 3. Own database login that can use only this database, and own secrets
if (-not $isUpdate) {
    $development = @{}
    $file = Join-Path $backend 'local.properties'
    if (Test-Path $file) { foreach ($line in Get-Content $file) { if ($line -match '^(DB_\w+)=(.*)$') { $development[$Matches[1]] = $Matches[2].Trim() } } }
    $root = $development['DB_USERNAME']
    $rootPassword = $development['DB_PASSWORD']
    if (-not $root) { $root = 'root'; $rootPassword = Read-Host 'Password of the MySQL user root' }

    $login = "${Database}_app"
    $password = New-Secret 32
    # In a grant, _ means any letter unless it has a backslash.
    $name = $Database -replace '_', '\_'
    $sql = Join-Path $env:TEMP ('yummy-pos-' + [guid]::NewGuid() + '.sql')
    try {
        [IO.File]::WriteAllText($sql, @"
CREATE USER IF NOT EXISTS '$login'@'localhost' IDENTIFIED BY '$password';
ALTER USER '$login'@'localhost' IDENTIFIED BY '$password';
GRANT ALL PRIVILEGES ON ``$name``.* TO '$login'@'localhost';
"@)
        Invoke-MySqlTool 'mysql' $root $rootPassword @() $sql
    } finally { Remove-Item $sql -ErrorAction SilentlyContinue }

    [IO.File]::WriteAllLines($settingsFile, [string[]]@(
        '# Settings of the installed app. Keep this file private.',
        "DB_URL=jdbc:mysql://localhost:3306/${Database}?createDatabaseIfNotExist=true&connectionTimeZone=UTC",
        "DB_USERNAME=$login", "DB_PASSWORD=$password",
        "JWT_SECRET=$(New-Secret 48)",
        "server.port=$Port",
        "ADMIN_PASSWORD=$AdminPassword"))
}

# 4. Program files
$java = Get-Item "$env:ProgramFiles\Java\*17*\bin\javaw.exe" -ErrorAction SilentlyContinue | Select-Object -Last 1
if (-not $java) { throw "Java 17 was not found in $env:ProgramFiles\Java." }
Copy-Item (Join-Path $PSScriptRoot '*.ps1') "$InstallDir\scripts" -Exclude 'install.ps1' -Force
if ($isUpdate) {
    # The new version may change the database, so there must be a way back.
    & powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$InstallDir\scripts\backup.ps1"
    if ($LASTEXITCODE -ne 0) { throw 'The backup failed, so the app was not updated.' }
}
Stop-App $InstallDir
[IO.File]::WriteAllText("$InstallDir\java-path.txt", $java.FullName)
Copy-Item $war (Get-WarPath $InstallDir) -Force
if (Test-Path "$InstallDir\web") { Remove-Item "$InstallDir\web" -Recurse -Force }
Copy-Item (Join-Path $frontend 'dist') "$InstallDir\web" -Recurse
foreach ($tool in @(@('Back up now', 'backup'), @('Restore a backup', 'restore'))) {
    [IO.File]::WriteAllText("$InstallDir\$($tool[0]).cmd", "@powershell -NoProfile -ExecutionPolicy Bypass -File `"%~dp0scripts\$($tool[1]).ps1`"`r`n@pause`r`n")
}

# 5. Shortcuts, start at Windows login, and the daily backup
if (-not $Practice) {
    New-AppIcon "$InstallDir\yummy-pos.ico"
    New-Shortcut (Join-Path ([Environment]::GetFolderPath('Desktop')) 'Yummy POS.lnk') '-Open'
    New-Shortcut (Join-Path ([Environment]::GetFolderPath('Startup')) 'Yummy POS.lnk') ''

    $action = New-ScheduledTaskAction -Execute 'powershell.exe' -WorkingDirectory $InstallDir `
        -Argument ('-NoProfile -WindowStyle Hidden -ExecutionPolicy Bypass -File "{0}\scripts\backup.ps1"' -f $InstallDir)
    # After closing time. If the PC is off then, it runs when the PC is next used.
    $trigger = New-ScheduledTaskTrigger -Daily -At '04:30'
    $options = New-ScheduledTaskSettingsSet -StartWhenAvailable -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries
    Register-ScheduledTask 'Yummy POS backup' -Action $action -Trigger $trigger -Settings $options -Force | Out-Null
}

# 6. Start and check
& powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$InstallDir\scripts\start.ps1"
if ($LASTEXITCODE -ne 0) { throw 'Yummy POS did not start.' }
Write-Host "Yummy POS is installed in $InstallDir and runs on http://localhost:$((Read-Settings $InstallDir)['server.port'])" -ForegroundColor Green
