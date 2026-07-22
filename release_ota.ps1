param (
    [string]$ChangeLogEntry = "Автоматический релиз новой версии"
)

$buildFile = "app\build.gradle.kts"
$changelogFile = "CHANGELOG.md"

Write-Host "🚀 Запуск автоматизированного OTA-релиза..." -ForegroundColor Cyan

# 1. Читаем текущие версии
$content = Get-Content $buildFile
$versionCodeLine = $content | Select-String "versionCode\s*=\s*(\d+)"
$versionNameLine = $content | Select-String 'versionName\s*=\s*"([^"]+)"'

if ($versionCodeLine -and $versionNameLine) {
    $currentCode = [int]$versionCodeLine.Matches[0].Groups[1].Value
    $currentName = $versionNameLine.Matches[0].Groups[1].Value
    
    $newCode = $currentCode + 1
    
    # Парсим versionName (например 1.0.1 -> 1.0.2)
    $versionParts = $currentName.Split('.')
    if ($versionParts.Length -eq 3) {
        $patch = [int]$versionParts[2] + 1
        $newName = "$($versionParts[0]).$($versionParts[1]).$patch"
    } elseif ($versionParts.Length -eq 2) {
        $patch = [int]$versionParts[1] + 1
        $newName = "$($versionParts[0]).$patch"
    } else {
        $newName = "$currentName.1"
    }

    Write-Host "⬆️ Повышение версии: $currentName ($currentCode) -> $newName ($newCode)" -ForegroundColor Yellow
    
    # Заменяем в build.gradle.kts
    $content = $content -replace "versionCode\s*=\s*$currentCode", "versionCode = $newCode"
    $content = $content -replace 'versionName\s*=\s*"([^"]+)"', "versionName = `"$newName`""
    $content | Set-Content $buildFile

    # Ожидание 2 секунды, чтобы Gradle гарантированно увидел изменение файла (ошибка кэша timestamp)
    Start-Sleep -Seconds 2

    # 2. Обновляем CHANGELOG
    Write-Host "📝 Запись в CHANGELOG..." -ForegroundColor Yellow
    $today = Get-Date -Format "yyyy-MM-dd"
    $newChangelog = "## Версия $newName ($today)`n* $ChangeLogEntry`n`n"
    $existingChangelog = Get-Content $changelogFile -Raw
    # Вставляем после заголовка (первой строки)
    $existingChangelog = $existingChangelog -replace "(# История изменений \(Changelog\)\r?\n)", "`$1`n$newChangelog"
    Set-Content -Path $changelogFile -Value $existingChangelog -NoNewline

    # 3. Сборка
    Write-Host "🧹 Очистка старых билдов и кэша..." -ForegroundColor Yellow
    .\gradlew clean --no-configuration-cache
    
    Write-Host "📦 Сборка release APK (--no-build-cache)..." -ForegroundColor Yellow
    .\gradlew assembleRelease --no-build-cache

    if ($LASTEXITCODE -eq 0) {
        Write-Host "✅ Сборка успешно завершена!" -ForegroundColor Green
        Write-Host "📁 APK готов к раздаче: app\build\outputs\apk\release\app-release.apk" -ForegroundColor Green
        Write-Host ""
        Write-Host "========================================" -ForegroundColor Cyan
        Write-Host "🚀 АВТОМАТИЧЕСКАЯ ПУБЛИКАЦИЯ В FIREBASE..." -ForegroundColor Cyan
        python deploy_ota.py
        Write-Host "========================================" -ForegroundColor Cyan
    } else {
        Write-Host "❌ Ошибка при сборке APK. Откатываю версии назад." -ForegroundColor Red
        $content = $content -replace "versionCode\s*=\s*$newCode", "versionCode = $currentCode"
        $content = $content -replace 'versionName\s*=\s*"([^"]+)"', "versionName = `"$currentName`""
        $content | Set-Content $buildFile
    }

} else {
    Write-Host "❌ Не удалось найти versionCode или versionName в файле $buildFile" -ForegroundColor Red
}
