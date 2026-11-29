##############################################################
#  WebToApp - Complete Auto Setup Script
#  Instructions: 
#    1. Get Client ID from Google Console (Web Application type)
#    2. Paste it when prompted OR run: .\setup.ps1 -GoogleClientId "YOUR_ID"
#    3. Script will update all files + build the Release AAB
##############################################################

param(
    [string]$GoogleClientId = ""
)

$projectRoot  = if ($PSScriptRoot) { $PSScriptRoot } else { (Get-Location).Path }
$appSrcPath   = "$projectRoot\app\src\main\java\com\webtoapp\core\auth\GoogleSignInHelper.kt"
$serverConfig = "$projectRoot\server\app\config.py"
$serverEnvFile = "$projectRoot\server\.env"

Write-Host ""
Write-Host "╔══════════════════════════════════════════════╗" -ForegroundColor Cyan
Write-Host "║    WebToApp - Auto Setup & Build Script      ║" -ForegroundColor Cyan
Write-Host "╚══════════════════════════════════════════════╝" -ForegroundColor Cyan
Write-Host ""

# ─── Step 1: Get Google Client ID ───────────────────────────
if ($GoogleClientId -eq "") {
    Write-Host "📋 STEP 1: Enter Your Google Web Client ID" -ForegroundColor Yellow
    Write-Host "   Go to: console.cloud.google.com → APIs & Services → Credentials" -ForegroundColor Gray
    Write-Host "   Click CREATE → OAuth Client ID → Application type: Web application" -ForegroundColor Gray
    Write-Host "   Name: WebToApp Server → CREATE → Copy the Client ID shown" -ForegroundColor Gray
    Write-Host ""
    $GoogleClientId = Read-Host "   Paste your Web Client ID here"
}

if ($GoogleClientId -eq "" -or -not $GoogleClientId.Contains(".apps.googleusercontent.com")) {
    Write-Host "❌ Invalid Client ID! Must end with .apps.googleusercontent.com" -ForegroundColor Red
    exit 1
}

Write-Host "✅ Client ID: $GoogleClientId" -ForegroundColor Green
Write-Host ""

# ─── Step 2: Update GoogleSignInHelper.kt ───────────────────
Write-Host "📱 STEP 2: Updating Android app (GoogleSignInHelper.kt)..." -ForegroundColor Yellow
$ktContent  = Get-Content $appSrcPath -Raw -Encoding UTF8
$ktUpdated  = $ktContent -replace 'const val WEB_CLIENT_ID = "[^"]*"', "const val WEB_CLIENT_ID = `"$GoogleClientId`""
Set-Content -Path $appSrcPath -Value $ktUpdated -Encoding UTF8 -NoNewline
Write-Host "   ✅ GoogleSignInHelper.kt updated!" -ForegroundColor Green

# ─── Step 3: Update server config.py ────────────────────────
Write-Host "🖥️  STEP 3: Updating Server config (config.py)..." -ForegroundColor Yellow
$cfgContent = Get-Content $serverConfig -Raw -Encoding UTF8
$cfgUpdated = $cfgContent -replace 'GOOGLE_CLIENT_ID: str = os\.getenv\("GOOGLE_CLIENT_ID", "[^"]*"\)', "GOOGLE_CLIENT_ID: str = os.getenv(`"GOOGLE_CLIENT_ID`", `"$GoogleClientId`")"
Set-Content -Path $serverConfig -Value $cfgUpdated -Encoding UTF8 -NoNewline
Write-Host "   ✅ config.py updated!" -ForegroundColor Green

# ─── Step 4: Create server .env file ────────────────────────
Write-Host "⚙️  STEP 4: Creating server .env file..." -ForegroundColor Yellow
$randomSecret = -join ((65..90) + (97..122) + (48..57) | Get-Random -Count 64 | ForEach-Object {[char]$_})
$envContent = @"
SECRET_KEY=$randomSecret
DATABASE_URL=sqlite:///./webtoapp.db
GOOGLE_CLIENT_ID=$GoogleClientId
ACCESS_TOKEN_EXPIRE_MINUTES=10080
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USER=your-email@gmail.com
SMTP_PASSWORD=your-app-password
"@
Set-Content -Path $serverEnvFile -Value $envContent -Encoding UTF8
Write-Host "   ✅ server/.env created!" -ForegroundColor Green

# ─── Step 5: Build Release AAB ──────────────────────────────
Write-Host ""
Write-Host "🏗️  STEP 5: Building Release AAB (3-5 min)..." -ForegroundColor Yellow
Write-Host "   Package: com.creativemind.webtoapp  |  Version: 1.1.0 (code 4)" -ForegroundColor Gray
Write-Host ""
Set-Location $projectRoot
& ".\gradlew.bat" bundleRelease
if ($LASTEXITCODE -eq 0) {
    $aabPath = "$projectRoot\app\build\outputs\bundle\release\app-release.aab"
    $sizeMB  = [math]::Round((Get-Item $aabPath).Length / 1MB, 1)
    Write-Host ""
    Write-Host "   ✅ AAB Build SUCCESS!" -ForegroundColor Green
    Write-Host "   📦 File: $aabPath  ($sizeMB MB)" -ForegroundColor Cyan
} else {
    Write-Host "   ⚠️  Build failed - check output above" -ForegroundColor Red
}

# ─── Summary ────────────────────────────────────────────────
Write-Host ""
Write-Host "╔══════════════════════════════════════════════╗" -ForegroundColor Cyan
Write-Host "║              SETUP COMPLETE ✅               ║" -ForegroundColor Green
Write-Host "╚══════════════════════════════════════════════╝" -ForegroundColor Cyan
Write-Host ""
Write-Host "📋 Next Steps:" -ForegroundColor White
Write-Host "  1. Play Console pe upload karo:" -ForegroundColor Gray
Write-Host "     app\build\outputs\bundle\release\app-release.aab" -ForegroundColor Cyan
Write-Host "  2. Store assets upload karo: store-assets\ folder se" -ForegroundColor Gray
Write-Host "  3. Server deploy karo: render.yaml ready hai, GitHub push karo" -ForegroundColor Gray
Write-Host ""
