# El Ghetto 507 - instala el servidor en Windows (VPS o PC siempre encendida)
# Uso, en PowerShell como administrador, dentro de esta carpeta:
#   powershell -ExecutionPolicy Bypass -File .\instalar-windows.ps1 -Dominio ghetto507.htspanama.net
param([string]$Dominio = "ghetto507.htspanama.net", [int]$Puerto = 8080)
$ErrorActionPreference = "Stop"
$aqui = Split-Path -Parent $MyInvocation.MyCommand.Path
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$admin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
if (-not $admin) { Write-Host "Abre PowerShell con clic derecho > Ejecutar como administrador y repite." -ForegroundColor Yellow; exit 1 }

Write-Host "1/5 Node.js"
$node = (Get-Command node -ErrorAction SilentlyContinue).Source
if (-not $node) {
  if (Get-Command winget -ErrorAction SilentlyContinue) { winget install -e --id OpenJS.NodeJS.LTS --accept-source-agreements --accept-package-agreements; $node = "$env:ProgramFiles\nodejs\node.exe" }
  if (-not $node -or -not (Test-Path $node)) { Write-Host "Instala Node.js LTS desde https://nodejs.org y vuelve a correr esto." -ForegroundColor Yellow; exit 1 }
}
Push-Location $aqui
& (Join-Path (Split-Path $node) "npm.cmd") install --omit=dev --no-audit --no-fund
if ($LASTEXITCODE -ne 0) { Pop-Location; Write-Host "npm install fallo. Revisa el mensaje de arriba." -ForegroundColor Red; exit 1 }
Pop-Location

Write-Host "2/5 Configuracion"
$cfg = Join-Path $aqui "config.json"
if (-not (Test-Path $cfg)) {
  $c = Get-Content (Join-Path $aqui "config.ejemplo.json") -Raw | ConvertFrom-Json
  $c.direccion = "https://$Dominio"
  [IO.File]::WriteAllText($cfg, ($c | ConvertTo-Json -Depth 5), (New-Object Text.UTF8Encoding $false))
}

Write-Host "3/5 Caddy (pone el certificado HTTPS solo)"
$ocupa = Get-NetTCPConnection -State Listen -LocalPort 80,443 -ErrorAction SilentlyContinue | ForEach-Object { (Get-Process -Id $_.OwningProcess).ProcessName } | Where-Object { $_ -ne "caddy" } | Sort-Object -Unique
$caddy = Join-Path $aqui "caddy.exe"
if ($ocupa) {
  Write-Host "Los puertos 80 o 443 ya los usa: $($ocupa -join ', ')." -ForegroundColor Yellow
  Write-Host "No se toca ese programa. Agrega ahi el sitio $Dominio con proxy a http://127.0.0.1:$Puerto y WebSocket activo en /ws (en IIS: URL Rewrite + ARR + WebSocket)." -ForegroundColor Yellow
} elseif (-not (Test-Path $caddy)) {
  Invoke-WebRequest "https://caddyserver.com/api/download?os=windows&arch=amd64" -OutFile $caddy -UseBasicParsing
}
[IO.File]::WriteAllText((Join-Path $aqui "Caddyfile"), "$Dominio {`n  encode gzip`n  reverse_proxy 127.0.0.1:$Puerto`n}`n", (New-Object Text.UTF8Encoding $false))

Write-Host "4/5 Arranque automatico"
function Tarea($nombre, $exe, $arg) {
  $a = New-ScheduledTaskAction -Execute $exe -Argument $arg -WorkingDirectory $aqui
  $t = New-ScheduledTaskTrigger -AtStartup
  $s = New-ScheduledTaskSettingsSet -RestartCount 99 -RestartInterval (New-TimeSpan -Minutes 1) -ExecutionTimeLimit ([TimeSpan]::Zero) -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries
  $p = New-ScheduledTaskPrincipal -UserId "SYSTEM" -RunLevel Highest
  if (Get-ScheduledTask -TaskName $nombre -ErrorAction SilentlyContinue) { Stop-ScheduledTask -TaskName $nombre -ErrorAction SilentlyContinue; Start-Sleep 2 }
  Register-ScheduledTask -TaskName $nombre -Action $a -Trigger $t -Settings $s -Principal $p -Force | Out-Null
  Start-ScheduledTask -TaskName $nombre
}
Tarea "ElGhetto507-Juego" $env:ComSpec "/c set PORT=$Puerto&& `"$node`" servidor.js >> servidor.log 2>&1"
if (-not $ocupa) {
  foreach ($q in 80, 443) { if (-not (Get-NetFirewallRule -DisplayName "ElGhetto507-$q" -ErrorAction SilentlyContinue)) { New-NetFirewallRule -DisplayName "ElGhetto507-$q" -Direction Inbound -Protocol TCP -LocalPort $q -Action Allow | Out-Null } }
  Tarea "ElGhetto507-Caddy" $caddy "run --config Caddyfile"
}

Write-Host "5/5 Prueba"
Start-Sleep 5
try { Invoke-RestMethod "http://127.0.0.1:$Puerto/api/estado" | Out-Null; Write-Host "El juego esta encendido en este equipo." -ForegroundColor Green } catch { Write-Host "El juego no respondio. Mira servidor.log" -ForegroundColor Red }
if (-not $ocupa) { Start-Sleep 20; try { Invoke-RestMethod "https://$Dominio/api/estado" | Out-Null; Write-Host "Listo: https://$Dominio" -ForegroundColor Green } catch { Write-Host "https://$Dominio todavia no responde. Revisa que el subdominio apunte a la IP de este servidor y que el proveedor tenga abiertos los puertos 80 y 443." -ForegroundColor Yellow } }
