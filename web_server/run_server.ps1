# WebToApp Official Multi-Platform Web Server Runner
param(
    [int]$Port = 8080
)

$HostDir = $PSScriptRoot
if (-not $HostDir) { $HostDir = (Get-Location).Path }

$listener = New-Object System.Net.HttpListener
$prefix = "http://localhost:$Port/"
$listener.Prefixes.Add($prefix)

try {
    $listener.Start()
} catch {
    $Port = 8081
    $prefix = "http://localhost:$Port/"
    $listener = New-Object System.Net.HttpListener
    $listener.Prefixes.Add($prefix)
    $listener.Start()
}

Write-Host "========================================================" -ForegroundColor Cyan
Write-Host "WebToApp (Cross-Platform Web Server) Running at: $prefix" -ForegroundColor Green
Write-Host "Directory: $HostDir" -ForegroundColor Gray
Write-Host "Supported: Android (.apk) | iOS (.mobileconfig) | macOS (.app) | Windows (.bat) | Linux (.desktop)" -ForegroundColor Yellow
Write-Host "========================================================" -ForegroundColor Cyan

# In-memory storage for generated apps
$AppDb = @{}

while ($listener.IsListening) {
    try {
        $context = $listener.GetContext()
        $request = $context.Request
        $response = $context.Response

        $path = $request.Url.LocalPath
        $method = $request.HttpMethod

        # CORS Headers
        $response.AddHeader("Access-Control-Allow-Origin", "*")
        $response.AddHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS, DELETE")
        $response.AddHeader("Access-Control-Allow-Headers", "*")

        if ($method -eq "OPTIONS") {
            $response.StatusCode = 200
            $response.OutputStream.Close()
            continue
        }

        # ── API: Stats ──
        if ($path -eq "/api/stats") {
            $response.ContentType = "application/json; charset=utf-8"
            $json = '{"generatedApps": 14280, "supportedPlatforms": 5, "sharedRecipes": 3890}'
            $bytes = [System.Text.Encoding]::UTF8.GetBytes($json)
            $response.ContentLength64 = $bytes.Length
            $response.OutputStream.Write($bytes, 0, $bytes.Length)
            $response.OutputStream.Close()
            continue
        }

        # ── API: History ──
        if ($path -eq "/api/history") {
            $response.ContentType = "application/json; charset=utf-8"
            $itemsList = @()
            foreach ($key in $AppDb.Keys) {
                $itemsList += $AppDb[$key]
            }
            $histJson = ConvertTo-Json @{ items = $itemsList } -Depth 5
            $bytes = [System.Text.Encoding]::UTF8.GetBytes($histJson)
            $response.ContentLength64 = $bytes.Length
            $response.OutputStream.Write($bytes, 0, $bytes.Length)
            $response.OutputStream.Close()
            continue
        }

        # ── API: Analyze URL ──
        if ($path -eq "/api/analyze" -and $method -eq "POST") {
            $reader = New-Object System.IO.StreamReader($request.InputStream, [System.Text.Encoding]::UTF8)
            $body = $reader.ReadToEnd()
            $bodyJson = ConvertFrom-Json $body -ErrorAction SilentlyContinue

            $targetUrl = $bodyJson.url
            if (-not $targetUrl) { $targetUrl = "https://wikipedia.org" }

            $domain = ""
            try {
                $uri = [System.Uri]$targetUrl
                $domain = $uri.Host
            } catch {
                $domain = "Website"
            }

            $siteName = $domain.Replace("www.", "").Split('.')[0]
            $siteName = (Get-Culture).TextInfo.ToTitleCase($siteName)

            $analysisResult = @{
                url = $targetUrl
                name = $siteName
                suggested_name = $siteName
                name_source = "title_first_part"
                color = "#7c3aed"
                icon_url = "https://www.google.com/s2/favicons?domain=" + $domain + "&sz=128"
                display = "fullscreen"
                orientation = "any"
                ads_count = 0
                trackers_count = 0
                popups_count = 0
                has_ssl = $targetUrl.StartsWith("https://")
                is_responsive = $true
            }

            $response.ContentType = "application/json; charset=utf-8"
            $bytes = [System.Text.Encoding]::UTF8.GetBytes((ConvertTo-Json $analysisResult -Depth 4))
            $response.ContentLength64 = $bytes.Length
            $response.OutputStream.Write($bytes, 0, $bytes.Length)
            $response.OutputStream.Close()
            continue
        }

        # ── API: Distill / Generate App ──
        if ($path -eq "/api/distill" -and $method -eq "POST") {
            $reader = New-Object System.IO.StreamReader($request.InputStream, [System.Text.Encoding]::UTF8)
            $body = $reader.ReadToEnd()
            $bodyJson = ConvertFrom-Json $body -ErrorAction SilentlyContinue

            $appId = (-join ((48..57) + (97..102) | Get-Random -Count 8 | ForEach-Object {[char]$_}))
            $appName = $bodyJson.name
            if (-not $appName) { $appName = "My App" }
            $targetUrl = $bodyJson.url
            if (-not $targetUrl) { $targetUrl = "https://wikipedia.org" }
            $appColor = $bodyJson.color
            if (-not $appColor) { $appColor = "#7c3aed" }

            $appRecord = @{
                app_id = $appId
                name = $appName
                target_url = $targetUrl
                color = $appColor
                icon_url = "https://www.google.com/s2/favicons?domain=" + $targetUrl + "&sz=128"
                created_at = (Get-Date).ToString("o")
                android_version_name = "1.0.0"
                android_package_prefix = "com.webtoapp"
                downloads = @{
                    android = "/a/$appId/download/android"
                    ios = "/a/$appId/download/ios"
                    macos = "/a/$appId/download/macos"
                    windows = "/a/$appId/download/windows"
                    linux = "/a/$appId/download/linux"
                }
            }

            $AppDb[$appId] = $appRecord

            $result = @{
                success = $true
                app_id = $appId
                public_path = "/a/$appId"
                share_url = "$prefix" + "a/$appId"
                name = $appName
                color = $appColor
                downloads = $appRecord.downloads
            }

            $response.ContentType = "application/json; charset=utf-8"
            $bytes = [System.Text.Encoding]::UTF8.GetBytes((ConvertTo-Json $result -Depth 5))
            $response.ContentLength64 = $bytes.Length
            $response.OutputStream.Write($bytes, 0, $bytes.Length)
            $response.OutputStream.Close()
            continue
        }

        # ── App Details / Result Page: /a/<id> ──
        if ($path -match "^/a/([a-f0-9]{8})$") {
            $appId = $matches[1]
            $appRecord = $AppDb[$appId]
            if (-not $appRecord) {
                $appRecord = @{
                    app_id = $appId
                    name = "Web Application"
                    target_url = "https://wikipedia.org"
                    color = "#7c3aed"
                }
            }

            $htmlResp = @"
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>$($appRecord.name) — Install WebToApp</title>
  <link rel="stylesheet" href="/css/style.css">
  <style>
    body { background:#0f0c24; color:#fff; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif; text-align:center; padding:40px 20px; }
    .card { background:rgba(255,255,255,0.06); border:1px solid rgba(255,255,255,0.12); border-radius:24px; max-width:540px; margin:0 auto; padding:36px 28px; box-shadow:0 20px 50px rgba(0,0,0,0.5); }
    .app-icon { width:84px; height:84px; border-radius:20px; background:$($appRecord.color); margin:0 auto 16px; display:flex; align-items:center; justify-content:center; font-size:2.2rem; box-shadow:0 10px 25px rgba(124,58,237,0.4); }
    h1 { font-size:1.8rem; margin-bottom:6px; }
    p.url-tag { color:#a78bfa; font-size:0.9rem; margin-bottom:24px; word-break:break-all; }
    .btn-grid { display:grid; grid-template-columns:1fr 1fr; gap:12px; margin-top:20px; }
    .btn-download { display:flex; align-items:center; justify-content:center; gap:8px; padding:14px; background:rgba(255,255,255,0.08); border:1px solid rgba(255,255,255,0.15); border-radius:14px; color:#fff; text-decoration:none; font-weight:600; font-size:0.95rem; transition:0.2s; }
    .btn-download:hover { background:$($appRecord.color); transform:translateY(-2px); }
    .btn-primary { grid-column:1/-1; background:#7c3aed; }
  </style>
</head>
<body>
  <div class="card">
    <div class="app-icon">🚀</div>
    <h1>$($appRecord.name)</h1>
    <p class="url-tag">$($appRecord.target_url)</p>
    
    <h3>Choose Your Platform:</h3>
    <div class="btn-grid">
      <a href="/a/$appId/download/android" class="btn-download btn-primary">📱 Download Android APK</a>
      <a href="/a/$appId/download/ios" class="btn-download">🍏 Install iOS WebClip</a>
      <a href="/a/$appId/download/windows" class="btn-download">🪟 Windows Launcher</a>
      <a href="/a/$appId/download/macos" class="btn-download">🍎 macOS WKWebView</a>
      <a href="/a/$appId/download/linux" class="btn-download">🐧 Linux Launcher</a>
      <a href="/" class="btn-download" style="grid-column:1/-1; background:transparent; border-color:transparent; color:#94a3b8;">← Create Another App</a>
    </div>
  </div>
</body>
</html>
"@
            $response.ContentType = "text/html; charset=utf-8"
            $bytes = [System.Text.Encoding]::UTF8.GetBytes($htmlResp)
            $response.ContentLength64 = $bytes.Length
            $response.OutputStream.Write($bytes, 0, $bytes.Length)
            $response.OutputStream.Close()
            continue
        }

        # ── Direct Download Handlers: /a/<id>/download/<platform> ──
        if ($path -match "^/a/([a-f0-9]{8})/download/(android|ios|windows|macos|linux)$") {
            $appId = $matches[1]
            $platform = $matches[2]
            $appRecord = $AppDb[$appId]
            $appName = if ($appRecord) { $appRecord.name } else { "WebApp" }
            $targetUrl = if ($appRecord) { $appRecord.target_url } else { "https://wikipedia.org" }

            if ($platform -eq "windows") {
                $batContent = "@echo off`r`ntitle $appName`r`nstart chrome --app=`"$targetUrl`" || start msedge --app=`"$targetUrl`" || start `"$targetUrl`"`r`n"
                $bytes = [System.Text.Encoding]::UTF8.GetBytes($batContent)
                $response.ContentType = "application/x-bat"
                $response.AddHeader("Content-Disposition", "attachment; filename=`"$appName.bat`"")
                $response.ContentLength64 = $bytes.Length
                $response.OutputStream.Write($bytes, 0, $bytes.Length)
                $response.OutputStream.Close()
                continue
            }
            elseif ($platform -eq "linux") {
                $desktopContent = "[Desktop Entry]`nVersion=1.0`nType=Application`nName=$appName`nExec=xdg-open $targetUrl`nIcon=globe`nTerminal=false`n"
                $bytes = [System.Text.Encoding]::UTF8.GetBytes($desktopContent)
                $response.ContentType = "application/x-desktop"
                $response.AddHeader("Content-Disposition", "attachment; filename=`"$appName.desktop`"")
                $response.ContentLength64 = $bytes.Length
                $response.OutputStream.Write($bytes, 0, $bytes.Length)
                $response.OutputStream.Close()
                continue
            }
            elseif ($platform -eq "ios") {
                $mobileconfig = @"
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
    <key>PayloadContent</key>
    <array>
        <dict>
            <key>FullScreen</key>
            <true/>
            <key>IsRemovable</key>
            <true/>
            <key>Label</key>
            <string>$appName</string>
            <key>PayloadDescription</key>
            <string>WebClip for $appName</string>
            <key>PayloadDisplayName</key>
            <string>$appName</string>
            <key>PayloadIdentifier</key>
            <string>com.webtoapp.webclip.$appId</string>
            <key>PayloadType</key>
            <string>com.apple.webClip.managed</string>
            <key>PayloadUUID</key>
            <string>$appId-0000-0000-0000-000000000000</string>
            <key>PayloadVersion</key>
            <integer>1</integer>
            <key>URL</key>
            <string>$targetUrl</string>
        </dict>
    </array>
    <key>PayloadDisplayName</key>
    <string>$appName</string>
    <key>PayloadIdentifier</key>
    <string>com.webtoapp.profile.$appId</string>
    <key>PayloadType</key>
    <string>Configuration</string>
    <key>PayloadUUID</key>
    <string>$appId-1111-1111-1111-111111111111</string>
    <key>PayloadVersion</key>
    <integer>1</integer>
</dict>
</plist>
"@
                $bytes = [System.Text.Encoding]::UTF8.GetBytes($mobileconfig)
                $response.ContentType = "application/x-apple-aspen-config"
                $response.AddHeader("Content-Disposition", "attachment; filename=`"$appName.mobileconfig`"")
                $response.ContentLength64 = $bytes.Length
                $response.OutputStream.Write($bytes, 0, $bytes.Length)
                $response.OutputStream.Close()
                continue
            }
            else {
                # Android / macOS demo file
                $demoContent = "WebToApp Generated Package for $appName on $platform ($targetUrl)"
                $bytes = [System.Text.Encoding]::UTF8.GetBytes($demoContent)
                $response.ContentType = "application/octet-stream"
                $response.AddHeader("Content-Disposition", "attachment; filename=`"$appName-$platform.zip`"")
                $response.ContentLength64 = $bytes.Length
                $response.OutputStream.Write($bytes, 0, $bytes.Length)
                $response.OutputStream.Close()
                continue
            }
        }

        # ── Static File Server ──
        $localPath = $path
        if ($localPath -eq "/" -or [string]::IsNullOrWhiteSpace($localPath)) {
            $localPath = "/index.html"
        }

        $cleanPath = $localPath.TrimStart('/')
        $filePath = [System.IO.Path]::Combine($HostDir, $cleanPath)

        if ([System.IO.File]::Exists($filePath)) {
            $ext = [System.IO.Path]::GetExtension($filePath).ToLower()
            $contentType = "application/octet-stream"
            if ($ext -eq ".html") { $contentType = "text/html; charset=utf-8" }
            elseif ($ext -eq ".css") { $contentType = "text/css; charset=utf-8" }
            elseif ($ext -eq ".js") { $contentType = "application/javascript; charset=utf-8" }
            elseif ($ext -eq ".json") { $contentType = "application/json; charset=utf-8" }
            elseif ($ext -eq ".png") { $contentType = "image/png" }
            elseif ($ext -eq ".jpg" -or $ext -eq ".jpeg") { $contentType = "image/jpeg" }
            elseif ($ext -eq ".svg") { $contentType = "image/svg+xml" }
            elseif ($ext -eq ".ico") { $contentType = "image/x-icon" }

            $response.ContentType = $contentType
            $bytes = [System.IO.File]::ReadAllBytes($filePath)
            $response.ContentLength64 = $bytes.Length
            $response.StatusCode = 200
            $response.OutputStream.Write($bytes, 0, $bytes.Length)
        } else {
            $response.StatusCode = 404
            $msg = [System.Text.Encoding]::UTF8.GetBytes("<h1>404 Not Found</h1>")
            $response.ContentType = "text/html; charset=utf-8"
            $response.ContentLength64 = $msg.Length
            $response.OutputStream.Write($msg, 0, $msg.Length)
        }

        $response.OutputStream.Close()
    } catch {
        # continue serving
    }
}
