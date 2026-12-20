# Replaces the database and menu photos with those of a backup. The current data is backed up first.
param([string]$File, [switch]$Confirmed)
. (Join-Path $PSScriptRoot 'common.ps1')
$appDir = Split-Path $PSScriptRoot
$work = Join-Path $env:TEMP ('yummy-pos-' + [guid]::NewGuid())

try {
    if (-not $File) {
        $backups = @(Get-ChildItem (Join-Path $appDir 'backups') -Filter $BackupPattern | Sort-Object Name -Descending)
        if ($backups.Count -eq 0) { throw 'There are no backups.' }
        for ($i = 0; $i -lt $backups.Count; $i++) { Write-Host ('{0,3}  {1}' -f ($i + 1), $backups[$i].Name) }
        $number = 0
        $answer = Read-Host 'Number of the backup'
        if (-not [int]::TryParse($answer, [ref]$number) -or $number -lt 1 -or $number -gt $backups.Count) { throw 'That number is not in the list.' }
        $File = $backups[$number - 1].FullName
    }
    if (-not $Confirmed) {
        Write-Host "Everything entered after this backup will be removed: $File" -ForegroundColor Yellow
        if ((Read-Host 'Type RESTORE to continue') -cne 'RESTORE') { throw 'Stopped. Nothing was changed.' }
    }

    # Check the file before anything is changed.
    try { Expand-Archive $File $work } catch { throw 'This backup file is damaged. Nothing was changed.' }
    $sql = Join-Path $work 'database.sql'
    if (-not (Test-Path $sql) -or (Get-Content $sql -Tail 1) -notmatch '^-- Dump completed') { throw 'This backup file is damaged. Nothing was changed.' }

    $settings = Read-Settings $appDir
    $user = $settings['DB_USERNAME']
    $password = $settings['DB_PASSWORD']
    $database = $settings['Database']

    Stop-App $appDir
    & powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $PSScriptRoot 'backup.ps1')
    if ($LASTEXITCODE -ne 0) { throw 'The current data could not be backed up, so nothing was changed.' }

    Invoke-MySqlTool 'mysql' $user $password @('-e', "DROP DATABASE IF EXISTS $database; CREATE DATABASE $database CHARACTER SET utf8mb4;")
    Invoke-MySqlTool 'mysql' $user $password @('--default-character-set=utf8mb4', $database) $sql

    $photos = Join-Path $appDir 'data\menu-images'
    if (Test-Path $photos) { Remove-Item $photos -Recurse -Force }
    if (Test-Path (Join-Path $work 'menu-images')) { Copy-Item (Join-Path $work 'menu-images') $photos -Recurse }

    & powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $PSScriptRoot 'start.ps1')
    if ($LASTEXITCODE -ne 0) { throw 'The data is restored, but Yummy POS did not start.' }
    Write-Host "Restored $File" -ForegroundColor Green
} catch {
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
} finally {
    Remove-Item $work -Recurse -Force -ErrorAction SilentlyContinue
}
