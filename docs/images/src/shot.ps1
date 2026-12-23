param([string]$page, [int]$w, [int]$h, [string]$out, [double]$scale = 1)
$edge = 'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe'
$prof = Join-Path $env:TEMP ("anibasic-edge-" + [guid]::NewGuid().ToString('N'))
$url = if ($page -match '^[a-z]+://') { $page } else { 'file:///' + (((Resolve-Path $page).Path -replace '\\', '/') -replace ' ', '%20') }
$outFull = [System.IO.Path]::GetFullPath($out)
$a = @('--headless=new', '--disable-gpu', '--hide-scrollbars', '--no-first-run', '--disable-extensions', '--allow-file-access-from-files', "--force-device-scale-factor=$scale", "--window-size=$w,$h", "--user-data-dir=`"$prof`"", "--screenshot=`"$outFull`"", "`"$url`"")
$p = Start-Process -FilePath $edge -ArgumentList $a -PassThru -WindowStyle Hidden
if (-not $p.WaitForExit(90000)) { $p.Kill(); Write-Output 'edge timeout' }
Start-Sleep -Milliseconds 300
if (Test-Path -LiteralPath $outFull) { $f = Get-Item -LiteralPath $outFull; Write-Output "$($f.Name) $($f.Length) bytes ($w x $h @ $scale)" } else { Write-Output "NO OUTPUT for $page" }
Remove-Item -Recurse -Force $prof -ErrorAction SilentlyContinue
