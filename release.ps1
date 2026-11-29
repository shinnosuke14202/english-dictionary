param(
    [Parameter(Mandatory=$false)]
    [string]$Version = "1.3.2",

    [Parameter(Mandatory=$false)]
    [string]$Notes = "Fixed UI bugs and updated dictionary features."
)

$ErrorActionPreference = "Continue"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "🚀 Lexicon Auto Build & Release Script" -ForegroundColor Cyan
Write-Host "Target Version: v$Version" -ForegroundColor Yellow
Write-Host "========================================" -ForegroundColor Cyan

$VersionTag = if ($Version.StartsWith("v")) { $Version } else { "v$Version" }
$VersionNum = $VersionTag.TrimStart("v")

$Utf8NoBom = New-Object System.Text.UTF8Encoding $false

# 1. Update AppUpdateManager.kt
$UpdateManagerFile = "app/src/main/java/com/example/dictionary/utils/AppUpdateManager.kt"
if (Test-Path $UpdateManagerFile) {
    $fullPath = (Get-Item $UpdateManagerFile).FullName
    $content = [System.IO.File]::ReadAllText($fullPath)
    $content = $content -replace 'const val CURRENT_VERSION_TAG = "v.*"', "const val CURRENT_VERSION_TAG = ""$VersionTag"""
    [System.IO.File]::WriteAllText($fullPath, $content, $Utf8NoBom)
    Write-Host "✅ Updated AppUpdateManager.kt to $VersionTag" -ForegroundColor Green
}

# 2. Update build.gradle.kts
$GradleFile = "app/build.gradle.kts"
if (Test-Path $GradleFile) {
    $fullPath = (Get-Item $GradleFile).FullName
    $content = [System.IO.File]::ReadAllText($fullPath)
    $content = $content -replace 'versionName = ".*"', "versionName = ""$VersionNum"""
    [System.IO.File]::WriteAllText($fullPath, $content, $Utf8NoBom)
    Write-Host "✅ Updated build.gradle.kts to $VersionNum" -ForegroundColor Green
}

# 3. Build APK with gradlew.bat (Windows Native)
Write-Host "🔨 Building Debug APK via gradlew.bat..." -ForegroundColor Yellow
cmd.exe /c "gradlew.bat :app:assembleDebug"

if ($LASTEXITCODE -ne 0) {
    Write-Host "❌ Gradle build failed!" -ForegroundColor Red
    exit $LASTEXITCODE
}

# 4. Copy and verify dictionary.apk
if (Test-Path -Path "app/build/outputs/apk/debug/app-debug.apk") {
    Copy-Item -Path "app/build/outputs/apk/debug/app-debug.apk" -Destination "app/build/outputs/apk/debug/dictionary.apk" -Force
    Write-Host "✅ APK Built Successfully at app/build/outputs/apk/debug/dictionary.apk" -ForegroundColor Green
} else {
    Write-Host "❌ Could not find output APK at app/build/outputs/apk/debug/app-debug.apk" -ForegroundColor Red
    exit 1
}

# 5. Git Commit, Tag & Push
Write-Host "📦 Committing and Tagging $VersionTag in Git..." -ForegroundColor Yellow
git add .
git commit -m "release: $VersionTag - $Notes"
git tag -f -a $VersionTag -m "Release $VersionTag - $Notes"
git push origin main --tags -f

# 6. Upload directly via GitHub CLI (gh) if installed
if (Get-Command gh -ErrorAction SilentlyContinue) {
    Write-Host "🚀 Publishing $VersionTag release & dictionary.apk to GitHub via gh CLI..." -ForegroundColor Yellow
    gh release create $VersionTag "app/build/outputs/apk/debug/dictionary.apk" --title "$VersionTag" --notes "$Notes"
    if ($LASTEXITCODE -ne 0) {
        gh release upload $VersionTag "app/build/outputs/apk/debug/dictionary.apk" --clobber
    }
    Write-Host "🎉 Release $VersionTag & dictionary.apk uploaded successfully!" -ForegroundColor Green
} else {
    Write-Host "🎉 Git Tag $VersionTag pushed!" -ForegroundColor Green
    Write-Host "👉 Local APK Location: app/build/outputs/apk/debug/dictionary.apk" -ForegroundColor Yellow
}

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "View Release: https://github.com/shinnosuke14202/english-dictionary/releases" -ForegroundColor Yellow
Write-Host "========================================" -ForegroundColor Cyan
