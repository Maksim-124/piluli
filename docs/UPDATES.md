# Обновления приложения

Обновления «Пилюлей» устроены как ручная проверка без фоновых запросов. Основной
репозиторий с кодом остаётся приватным, а для обновлений используется отдельный
публичный репозиторий только с манифестом и APK.

## Схема

```
Maksim-124/piluli           приватный: исходники, CI, документация
Maksim-124/piluli-updates   публичный: update.json + APK в Releases
```

Публичный репозиторий не содержит исходников и личных данных. В нём лежат только:

- `update.json` в ветке `main`;
- подписанный APK в GitHub Releases.

Приложение обращается к
`https://raw.githubusercontent.com/Maksim-124/piluli-updates/main/update.json`
только после нажатия **«Проверить обновления»** в
**Настройки → Обновления**. Фоновых проверок, периодических запросов и аналитики
нет.

## Формат update.json

```json
{
  "versionCode": 4,
  "versionName": "1.2.0",
  "apkUrl": "https://github.com/Maksim-124/piluli-updates/releases/download/v1.2.0/piluli-1.2.0.apk",
  "sha256": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
  "sizeBytes": 12582912,
  "notes": "Лёгкая анимация календаря и ручная проверка обновлений."
}
```

- `versionCode` сравнивается с `BuildConfig.VERSION_CODE`; обновление
  предлагается только если значение больше.
- `apkUrl` должен быть HTTPS. HTTP разрешён только в debug-сборке для staging.
- `sha256` — контрольная сумма APK в нижнем регистре.
- `sizeBytes` — размер для показа и прогресса; `0` допустим.
- `notes` — короткий текст изменений.

## Проверка и установка

1. Пользователь нажимает «Проверить обновления».
2. Приложение скачивает манифест, сравнивает `versionCode`.
3. Если версия новее, показывает номер, размер и заметки.
4. По кнопке «Скачать обновление» APK загружается в
   `cache/updates/piluli-<versionCode>.apk`.
5. После загрузки считается SHA-256. При несовпадении файл удаляется, установка
   не запускается.
6. APK отдаётся системному установщику через `FileProvider`
   (`${applicationId}.fileprovider`, путь `cache/updates/`).
7. Android проверяет подпись APK и показывает системный экран обновления.
   Данные приложения сохраняются.

Тихая установка sideload-приложения невозможна. При первом обновлении Android
попросит разрешить установку из этого приложения
(`REQUEST_INSTALL_PACKAGES` / «Установка неизвестных приложений»). Дальше
системный установщик попросит одно подтверждение.

## Безопасность

- Манифест и APK загружаются только по HTTPS в release-сборке.
- SHA-256 защищает от повреждения и подмены файла при загрузке.
- Главная защита — подпись APK: Android не установит файл, подписанный другим
  ключом, поверх текущего приложения.
- `INTERNET` объявлен только для ручной проверки и загрузки обновлений. Других
  сетевых вызовов в приложении нет.
- Никакой аналитики, аккаунтов, рекламы и передачи медицинских данных.

## Staging-проверка без публикации

Полный цикл можно проверить локально, не создавая публичный репозиторий:

```bash
cd piluli
./gradlew :app:assembleDebug \
  -PappVersionCode=3 \
  -PappVersionName=1.2.0 \
  -PupdateManifestUrl=http://127.0.0.1:8000/update.json
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Собрать APK следующей версии:

```bash
./gradlew :app:assembleDebug -PappVersionCode=4 -PappVersionName=1.2.1
cp app/build/outputs/apk/debug/app-debug.apk /tmp/opencode/staging/piluli-debug.apk
```

Положить рядом `update.json` с `apkUrl: http://127.0.0.1:8000/piluli-debug.apk`,
запустить сервер и пробросить порт:

```bash
cd /tmp/opencode/staging
python3 -m http.server 8000 --bind 127.0.0.1
adb reverse tcp:8000 tcp:8000
```

Debug-сборка имеет `applicationIdSuffix ".debug"` и разрешает cleartext только
в debug. Release-сборка всегда требует HTTPS.

Проверить отказ: подставить в `update.json` неверный `sha256` — приложение
должно показать «SHA-256 не совпадает» и не запускать установщик.

## Публикация обновления

Публикация выполняется только после явного подтверждения владельца
(«да, релизим»). До этого разрешены коммиты, PR, CI и staging-проверка.

Порядок после подтверждения:

1. Поднять `versionCode`/`versionName` в `piluli/app/build.gradle.kts`.
2. Обновить `CHANGELOG.md` и release notes.
3. Собрать `:app:assembleRelease`, прогнать тесты и lint, установить на POCO.
4. Посчитать SHA-256 и размер APK.
5. Создать GitHub Release в `Maksim-124/piluli-updates` и загрузить APK.
6. Обновить `update.json` (versionCode, versionName, URL, SHA-256, размер,
   заметки).
7. Проверить обновление с предыдущей версии на телефоне.
