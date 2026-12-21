# Saves the database and menu photos in one zip file and keeps 30 days.
# Also copies it to every other drive that has a folder called "YummyPOS-Backup".
. (Join-Path $PSScriptRoot 'common.ps1')
$appDir = Split-Path $PSScriptRoot
$backupDir = Join-Path $appDir 'backups'
$keepDays = 30
$work = Join-Path $env:TEMP ('yummy-pos-' + [guid]::NewGuid())

function Write-Log([string]$Text) {
    $line = '{0:yyyy-MM-dd HH:mm:ss}  {1}' -f (Get-Date), $Text
    Write-Host $line
    Add-Content (Join-Path $backupDir 'backup.log') $line -Encoding UTF8
}

# The new file is never removed, even when the clock of the PC is wrong.
function Remove-OldBackups([string]$Folder, [string]$NewName) {
    Get-ChildItem $Folder -Filter $BackupPattern |
        Where-Object { $_.Name -ne $NewName -and $_.LastWriteTime -lt (Get-Date).AddDays(-$keepDays) } |
        Remove-Item
}

try {
    New-Item -ItemType Directory -Force $backupDir, $work | Out-Null
    $settings = Read-Settings $appDir
    if (-not (Wait-Port 3306 120)) { throw 'MySQL is not running.' }

    $sql = Join-Path $work 'database.sql'
    Invoke-MySqlTool 'mysqldump' $settings['DB_USERNAME'] $settings['DB_PASSWORD'] @('--single-transaction',
        '--no-tablespaces', '--hex-blob', '--default-character-set=utf8mb4', "--result-file=$sql", $settings['Database'])
    # mysqldump writes this line only when it has finished.
    if ((Get-Content $sql -Tail 1) -notmatch '^-- Dump completed') { throw 'The database copy is not complete.' }
    $photos = Join-Path $appDir 'data\menu-images'
    if (Test-Path $photos) { Copy-Item $photos (Join-Path $work 'menu-images') -Recurse }

    $name = 'yummy-pos-{0:yyyy-MM-dd_HHmmss}.zip' -f (Get-Date)
    $file = Join-Path $backupDir $name
    Compress-Archive (Join-Path $work '*') $file
    Remove-OldBackups $backupDir $name
    Write-Log "Saved $name"

    $copies = 0
    foreach ($drive in Get-PSDrive -PSProvider FileSystem | Where-Object { $_.Root -ne "$env:SystemDrive\" }) {
        $target = Join-Path $drive.Root 'YummyPOS-Backup'
        if (Test-Path $target) {
            Copy-Item $file $target
            if ((Get-FileHash (Join-Path $target $name)).Hash -ne (Get-FileHash $file).Hash) { throw "The copy on $target is damaged." }
            Remove-OldBackups $target $name
            Write-Log "Copied to $target"
            $copies++
        }
    }
    if ($copies -eq 0) { Write-Log 'No external copy: no other drive has a YummyPOS-Backup folder.' }
} catch {
    Write-Log "FAILED: $($_.Exception.Message)"
    exit 1
} finally {
    Remove-Item $work -Recurse -Force -ErrorAction SilentlyContinue
}
