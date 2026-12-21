# Starts Yummy POS if it is not running. With -Open it also opens the browser and shows problems.
param([switch]$Open)
. (Join-Path $PSScriptRoot 'common.ps1')
$appDir = Split-Path $PSScriptRoot

try {
    $port = [int](Read-Settings $appDir)['server.port']
    if (-not (Get-AppProcess $appDir)) {
        # MySQL can still be starting when Windows has just started.
        if (-not (Wait-Port 3306 120)) { throw 'MySQL is not running. Restart the PC and try again.' }
        $java = (Get-Content (Join-Path $appDir 'java-path.txt') -Raw).Trim()
        $arguments = '-Xmx512m', '-jar', ('"{0}"' -f (Get-WarPath $appDir)), '--spring.profiles.active=prod'
        Start-Process $java -ArgumentList $arguments -WorkingDirectory $appDir -WindowStyle Hidden
    }
    if (-not (Wait-Port $port 120)) { throw "Yummy POS did not start. See the files in $appDir\logs." }
} catch {
    if ($Open) { Show-Message $_.Exception.Message 'Error' } else { Write-Error $_ -ErrorAction Continue }
    exit 1
}

if ($Open) {
    Start-Process "http://localhost:$port"
    $newest = Get-ChildItem (Join-Path $appDir 'backups') -Filter $BackupPattern | Sort-Object LastWriteTime | Select-Object -Last 1
    if (-not $newest -or $newest.LastWriteTime -lt (Get-Date).AddDays(-2)) {
        Show-Message "There is no backup from the last 2 days. Open $appDir and run `"Back up now`"."
    }
}
