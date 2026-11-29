param(
    [Parameter(Mandatory=$false)]
    [string]$Version = "1.3.2",

    [Parameter(Mandatory=$false)]
    [string]$Notes = "Fixed UI bugs and improved dictionary features."
)

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "🚀 Lexicon Auto Build & Release Script" -ForegroundColor Cyan
Write-Host "Target Version: v$Version" -ForegroundColor Yellow
Write-Host "========================================" -ForegroundColor Cyan

$VersionTag = "v$Version"

# 1. Update AppUpdateManager.kt
$UpdateManagerFile = "app/src/main/java/com/example/dictionary/utils/AppUpdateManager.kt"
if (Test-Path $UpdateManagerFile) {
    (Get-Content $UpdateManagerFile) -replace 'const val CURRENT_VERSION_TAG = "v.*"', "const val CURRENT_VERSION_TAG = ""$VersionTag""" | Set-Content $UpdateManagerFile
}

# 2. Update build.gradle.kts
$GradleFile = "app/build.gradle.kts"
if (Test-Path $GradleFile) {
    (Get-Content $GradleFile) -replace 'versionName = ".*"', "versionName = ""$Version""" | Set-Content $GradleFile
}

Write-Host "✅ Updated version tags to $VersionTag in source code." -ForegroundColor Green

# 3. Build APK
Write-Host "🔨 Building APK via Gradle..." -ForegroundColor Yellow
./gradlew :app:assembleDebug

if ($LASTEXITCODE -ne 0) {
    Write-Host "❌ Build failed! Aborting release." -ForegroundColor Red
    exit $LASTEXITCODE
}

# 4. Prepare APK Output
$ApkPath = "app/build/outputs/apk/debug/app-debug.apk"
$TargetApk = "app/build/outputs/apk/debug/dictionary.apk"
if (Test-Path $ApkPath) {
    Copy-Item -Path $ApkPath -Destination $TargetApk -Force
}

Write-Host "✅ APK Built Successfully: $TargetApk" -ForegroundColor Green

# 5. Git Commit, Tag & Push
Write-Host "📦 Creating Git Tag $VersionTag..." -ForegroundColor Yellow
git add .
git commit -m "release: $VersionTag - $Notes"
git tag -a $VersionTag -m "Release $VersionTag - $Notes"
git push origin main --tags

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "🎉 Success! Pushed tag $VersionTag to GitHub." -ForegroundColor Green
Write-Host "GitHub Actions will build and publish dictionary.apk automatically to:" -ForegroundColor Green
Write-Host "https://github.com/shinnosuke14202/english-dictionary/releases" -ForegroundColor Yellow
Write-Host "========================================" -ForegroundColor Cyan
