param (
    [switch]$BumpVersion = $false
)

Write-Host "🚀 Запуск скрипта релиза AvitoSearcherV2" -ForegroundColor Cyan

# 1. Очистка кэша Gradle (Решает проблему с застреванием старого BuildConfig)
Write-Host "🧹 Очистка старых билдов и кэша..." -ForegroundColor Yellow
.\gradlew clean

# 2. Сборка нового APK без использования кэша
Write-Host "📦 Сборка release APK (--no-build-cache)..." -ForegroundColor Yellow
.\gradlew assembleRelease --no-build-cache

if ($LASTEXITCODE -eq 0) {
    Write-Host "✅ Сборка успешно завершена!" -ForegroundColor Green
    Write-Host "📁 APK находится по пути: app\build\outputs\apk\release\app-release.apk" -ForegroundColor Green
    Write-Host ""
    Write-Host "⚠️ НЕ ЗАБУДЬТЕ:" -ForegroundColor Red
    Write-Host "1. Обновить параметры latest_app_version_code и update_url в Firebase Remote Config." -ForegroundColor Yellow
    Write-Host "2. Добавить описание изменений в CHANGELOG.md." -ForegroundColor Yellow
} else {
    Write-Host "❌ Ошибка при сборке APK." -ForegroundColor Red
}
