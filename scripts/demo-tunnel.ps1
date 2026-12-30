<#
.SYNOPSIS
  Đưa EventHub lên internet để demo qua Cloudflare Tunnel, có HTTPS.
.DESCRIPTION
  Máy này chạy backend và giao diện; Cloudflare chuyển tiếp địa chỉ công khai vào giao diện.
  Không có -Hostname: Cloudflare cấp địa chỉ https://....trycloudflare.com, đổi mỗi lần chạy, không cần tài khoản.
  Có -Hostname: dùng tên miền riêng, địa chỉ cố định. Cần tạo tunnel trước, xem README mục "Tên miền riêng".
  Địa chỉ hết tác dụng khi dừng script (Ctrl+C). Chỉ dùng với dữ liệu demo:
  ai có link đều đăng nhập được bằng tài khoản demo ghi trong README.
.EXAMPLE
  .\scripts\demo-tunnel.ps1 -ResetData
  Nạp lại dữ liệu demo rồi chạy. XÓA TOÀN BỘ database "eventhub" đang có.
.EXAMPLE
  $env:MYSQL_PWD = 'mat-khau'; .\scripts\demo-tunnel.ps1
  Chạy với dữ liệu đang có, MySQL có mật khẩu.
.EXAMPLE
  .\scripts\demo-tunnel.ps1 -Hostname eventhub.example.com
  Chạy ở tên miền riêng qua tunnel tên "eventhub" (đổi tên tunnel bằng -TunnelName).
#>
[CmdletBinding()]
param(
    [string]$DbHost = '127.0.0.1',
    [int]$DbPort = 3306,
    [string]$DbUser = 'root',
    [int]$ApiPort = 8090,
    [int]$WebPort = 5174,
    [string]$Hostname,
    [string]$TunnelName = 'eventhub',
    [string]$Cloudflared = 'cloudflared',
    [string]$Mysql = 'mysql',
    [switch]$ResetData,
    [switch]$Rebuild
)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$logs = Join-Path $root 'backend\target\demo-logs'
$children = @()

function Assert-Command([string]$Name, [string]$Hint) {
    if (-not (Get-Command $Name -ErrorAction SilentlyContinue)) { throw "Không tìm thấy '$Name'. $Hint" }
}

function Assert-PortFree([int]$Port) {
    if (Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue) {
        throw "Cổng $Port đang có chương trình khác dùng. Chọn cổng khác bằng -ApiPort hoặc -WebPort."
    }
}

function Start-Child([string]$Name, [string]$File, [string[]]$Arguments, [string]$WorkDir) {
    $process = Start-Process -FilePath $File -ArgumentList $Arguments -WorkingDirectory $WorkDir -PassThru -NoNewWindow `
        -RedirectStandardOutput (Join-Path $logs "$Name.out.log") -RedirectStandardError (Join-Path $logs "$Name.err.log")
    $null = $process.Handle
    $script:children += [pscustomobject]@{ Name = $Name; Process = $process }
}

function Wait-Until([string]$What, [int]$Seconds, [scriptblock]$Check) {
    for ($i = 0; $i -lt $Seconds; $i++) {
        foreach ($child in $script:children) {
            if ($child.Process.HasExited) { throw "'$($child.Name)' đã dừng khi đang chờ $What. Xem log trong $logs" }
        }
        try { $value = & $Check; if ($value) { return $value } } catch { Write-Verbose "$_" }
        Start-Sleep -Seconds 1
    }
    throw "Quá $Seconds giây mà $What chưa sẵn sàng. Xem log trong $logs"
}

function Test-Url([string]$Url) {
    (Invoke-WebRequest -UseBasicParsing -TimeoutSec 10 -Uri $Url).StatusCode -eq 200
}

if ($Hostname -and $Hostname -notmatch '^([a-z0-9]([a-z0-9-]*[a-z0-9])?\.)+[a-z]{2,}$') {
    throw "Hostname '$Hostname' không hợp lệ. Chỉ ghi tên miền, không có https:// hay dấu /."
}
if ($Mysql -eq 'mysql' -and -not (Get-Command $Mysql -ErrorAction SilentlyContinue)) {
    $found = Get-ChildItem "$env:ProgramFiles\MySQL\MySQL Server 8*\bin\mysql.exe" -ErrorAction SilentlyContinue | Select-Object -Last 1
    if ($found) { $Mysql = $found.FullName }
}
Assert-Command $Cloudflared 'Cài: winget install --id Cloudflare.cloudflared, rồi mở lại cửa sổ PowerShell.'
Assert-Command 'java' 'Cần JDK 21.'
Assert-Command 'node' 'Cần Node.js 20 trở lên.'
Assert-PortFree $ApiPort
Assert-PortFree $WebPort

if ($ResetData) {
    Assert-Command $Mysql 'Chỉ đường dẫn tới mysql.exe bằng -Mysql.'
    Write-Host "Nạp lại dữ liệu demo vào ${DbHost}:$DbPort ..."
    foreach ($name in 'schema', 'seed', 'demo') {
        $file = (Join-Path $root "docs\sql\$name.sql") -replace '\\', '/'
        & $Mysql --default-character-set=utf8mb4 "-h$DbHost" "-P$DbPort" "-u$DbUser" -e "source $file"
        if ($LASTEXITCODE -ne 0) { throw "Nạp $name.sql không thành công. MySQL có mật khẩu thì đặt `$env:MYSQL_PWD trước khi chạy." }
    }
}

$findJar = { Get-ChildItem (Join-Path $root 'backend\target') -Filter 'event-hub-backend-*.jar' -ErrorAction SilentlyContinue | Select-Object -First 1 }
if ($Rebuild -or -not (& $findJar)) {
    Write-Host 'Build backend ...'
    & (Join-Path $root 'backend\mvnw.cmd') -q -B -f (Join-Path $root 'backend\pom.xml') -DskipTests package
    if ($LASTEXITCODE -ne 0) { throw 'Build backend không thành công.' }
}
if ($Rebuild -or -not (Test-Path (Join-Path $root 'frontend\dist\index.html'))) {
    Write-Host 'Build giao diện ...'
    Push-Location (Join-Path $root 'frontend')
    try {
        if (-not (Test-Path 'node_modules')) {
            & npm.cmd ci
            if ($LASTEXITCODE -ne 0) { throw 'npm ci không thành công.' }
        }
        & npm.cmd run build
        if ($LASTEXITCODE -ne 0) { throw 'Build giao diện không thành công.' }
    } finally { Pop-Location }
}

New-Item -ItemType Directory -Force $logs | Out-Null
$backendDir = Join-Path $root 'backend'
$frontendDir = Join-Path $root 'frontend'
$changed = 'SPRING_DATASOURCE_URL', 'SPRING_DATASOURCE_USERNAME', 'SPRING_DATASOURCE_PASSWORD', 'APP_JWT_SECRET',
    'APP_FRONTEND_URL', 'APP_CORS_ORIGINS', 'VITE_PROXY_TARGET', 'VITE_ALLOWED_HOST'
$saved = @{}
foreach ($name in $changed) { $saved[$name] = [Environment]::GetEnvironmentVariable($name) }

try {
    # Mở tunnel trước vì backend cần biết địa chỉ công khai để cho phép đăng nhập từ đó.
    Write-Host 'Kết nối Cloudflare ...'
    $target = "http://127.0.0.1:$WebPort"
    $tunnelArgs = if ($Hostname) { 'tunnel', '--no-autoupdate', 'run', '--url', $target, $TunnelName } else { 'tunnel', '--no-autoupdate', '--url', $target }
    Start-Child 'cloudflared' $Cloudflared $tunnelArgs $root
    $url = Wait-Until 'địa chỉ Cloudflare' 60 {
        $text = Get-Content (Join-Path $logs 'cloudflared.err.log') -Raw
        if ($Hostname) { if ($text -match 'Registered tunnel connection') { "https://$Hostname" } }
        elseif ($text -match 'https://(?!api\.)[a-z0-9-]+\.trycloudflare\.com') { $Matches[0] }
    }

    $env:SPRING_DATASOURCE_URL = "jdbc:mysql://${DbHost}:$DbPort/eventhub?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8"
    $env:SPRING_DATASOURCE_USERNAME = $DbUser
    $env:SPRING_DATASOURCE_PASSWORD = "$env:MYSQL_PWD"
    if (-not $env:APP_JWT_SECRET) {
        $bytes = New-Object byte[] 48
        [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
        $env:APP_JWT_SECRET = [Convert]::ToBase64String($bytes)
    }
    $env:APP_FRONTEND_URL = $url
    $env:APP_CORS_ORIGINS = "$url,http://localhost:$WebPort"
    $env:VITE_PROXY_TARGET = "http://127.0.0.1:$ApiPort"
    $env:VITE_ALLOWED_HOST = $Hostname

    Write-Host 'Khởi động backend và giao diện ...'
    $jar = (& $findJar).FullName
    Start-Child 'backend' 'java' @('-Dfile.encoding=UTF-8', '-Dstdout.encoding=UTF-8', '-jar', "`"$jar`"",
        "--server.port=$ApiPort", '--server.address=127.0.0.1', "--app.cors.origins=$env:APP_CORS_ORIGINS") $backendDir
    Start-Child 'frontend' 'node' @('node_modules/vite/bin/vite.js', 'preview', '--host', '127.0.0.1', '--port', "$WebPort", '--strictPort') $frontendDir
    $null = Wait-Until 'hệ thống' 120 { Test-Url "http://127.0.0.1:$WebPort/api/v1/home" }
    try { $null = Wait-Until 'địa chỉ công khai' 60 { Test-Url "$url/api/v1/home" } }
    catch { Write-Warning "Chưa mở được địa chỉ công khai từ máy này, thường do DNS chưa cập nhật. Thử lại sau vài phút; nếu vẫn không được, xem README mục Xử lý sự cố." }

    Write-Host ''
    Write-Host "  Địa chỉ demo:  $url" -ForegroundColor Green
    Write-Host "  Trên máy này:  http://localhost:$WebPort"
    Write-Host "  Log:           $logs"
    Write-Host '  Nhấn Ctrl+C để dừng.'
    while ($true) {
        foreach ($child in $children) {
            if ($child.Process.HasExited) { throw "'$($child.Name)' đã dừng. Xem log trong $logs" }
        }
        Start-Sleep -Seconds 5
    }
} finally {
    foreach ($child in $children) {
        if (-not $child.Process.HasExited) { Stop-Process -Id $child.Process.Id -Force -ErrorAction SilentlyContinue }
    }
    foreach ($name in $changed) { [Environment]::SetEnvironmentVariable($name, $saved[$name]) }
}
