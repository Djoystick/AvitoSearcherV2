import os
import sys
import re
import json
import requests
from google.oauth2 import service_account
from google.auth.transport.requests import Request

# 1. Читаем актуальную версию
gradle_file = r"app\build.gradle.kts"
if not os.path.exists(gradle_file):
    print(f"❌ Ошибка: файл {gradle_file} не найден.")
    sys.exit(1)

with open(gradle_file, "r", encoding="utf-8") as f:
    content = f.read()

version_code = re.search(r'versionCode\s*=\s*(\d+)', content).group(1)
version_name = re.search(r'versionName\s*=\s*"([^"]+)"', content).group(1)
print(f"📦 Версия сборки: {version_name} ({version_code})")

# 2. Читаем GitHub токен
github_token_path = "github-token.txt"
if not os.path.exists(github_token_path):
    print(f"❌ Ошибка: Файл '{github_token_path}' не найден!")
    print("Создайте Personal Access Token на GitHub (repo права) и сохраните его в github-token.txt")
    sys.exit(1)

with open(github_token_path, "r", encoding="utf-8") as f:
    github_token = f.read().strip()

# 3. Создаем релиз на GitHub и загружаем APK
apk_path = r"app\build\outputs\apk\release\app-release.apk"
if not os.path.exists(apk_path):
    print(f"❌ Ошибка: APK не найден по пути {apk_path}")
    sys.exit(1)

github_repo = "Djoystick/AvitoSearcherV2"
release_tag = f"v{version_name}"

print(f"🐙 Создание релиза {release_tag} на GitHub...")
github_headers = {
    "Authorization": f"token {github_token}",
    "Accept": "application/vnd.github.v3+json"
}

# 3.1 Создаем релиз
release_data = {
    "tag_name": release_tag,
    "name": f"Avito Searcher V2 {version_name}",
    "body": "Автоматический OTA релиз",
    "draft": False,
    "prerelease": False
}
release_response = requests.post(
    f"https://api.github.com/repos/{github_repo}/releases",
    headers=github_headers,
    json=release_data
)

if release_response.status_code == 422:
    print("⚠️ Релиз с таким тегом уже существует, попробуем загрузить в него...")
    # Получаем существующий релиз
    releases = requests.get(f"https://api.github.com/repos/{github_repo}/releases/tags/{release_tag}", headers=github_headers).json()
    release_id = releases["id"]
    upload_url = releases["upload_url"].split("{")[0]
elif release_response.status_code == 201:
    release_json = release_response.json()
    release_id = release_json["id"]
    upload_url = release_json["upload_url"].split("{")[0]
else:
    print(f"❌ Ошибка создания релиза: {release_response.text}")
    sys.exit(1)

# 3.2 Загружаем APK как asset
print("⬆️ Загрузка APK файла в GitHub Release...")
upload_headers = {
    "Authorization": f"token {github_token}",
    "Content-Type": "application/vnd.android.package-archive"
}
with open(apk_path, "rb") as f:
    asset_response = requests.post(
        f"{upload_url}?name=app-release.apk",
        headers=upload_headers,
        data=f
    )

if asset_response.status_code not in (201, 202):
    print(f"❌ Ошибка загрузки APK: {asset_response.text}")
    sys.exit(1)

download_url = asset_response.json()["browser_download_url"]
print(f"✅ APK успешно загружен на GitHub! Ссылка: {download_url}")

# 4. Обновление Firebase Remote Config
print("🔌 Обновление Firebase Remote Config...")
firebase_key_path = "firebase-key.json"
if not os.path.exists(firebase_key_path):
    print(f"❌ Ошибка: Файл '{firebase_key_path}' не найден!")
    sys.exit(1)

creds = service_account.Credentials.from_service_account_file(
    firebase_key_path,
    scopes=['https://www.googleapis.com/auth/firebase.remoteconfig']
)
creds.refresh(Request())
token = creds.token
project_id = creds.project_id

url = f"https://firebaseremoteconfig.googleapis.com/v1/projects/{project_id}/remoteConfig"
headers = {
    'Authorization': f'Bearer {token}',
    'Accept-Encoding': 'gzip'
}
response = requests.get(url, headers=headers)
response.raise_for_status()
template = response.json()
etag = response.headers.get('ETag', '*')

if 'parameters' not in template:
    template['parameters'] = {}

template['parameters']['latest_app_version_code'] = {
    'defaultValue': {'value': str(version_code)},
    'valueType': 'STRING'
}
template['parameters']['latest_app_version_name'] = {
    'defaultValue': {'value': str(version_name)},
    'valueType': 'STRING'
}
template['parameters']['update_url'] = {
    'defaultValue': {'value': download_url},
    'valueType': 'STRING'
}

put_headers = {
    'Authorization': f'Bearer {token}',
    'Content-Type': 'application/json',
    'If-Match': etag
}

put_response = requests.put(url, headers=put_headers, json=template)
put_response.raise_for_status()

print(f"✅ Успех! ОТА обновление {version_name} ({version_code}) полностью опубликовано через GitHub!")
