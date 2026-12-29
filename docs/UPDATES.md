# Обновления версии GitHub

Этот механизм исключён из сборки RuStore. Обе версии используют один пакет и ключ. Для перехода без удаления данных установите совместимую версию с большим versionCode.

Обновления «Пилюлей» устроены как ручная проверка без фоновых запросов. В
публичном репозитории `Maksim-124/piluli` лежат исходники и стабильные APK в
GitHub Releases, а бета-сборки со встроенным загрузчиком обновлений публикуются
в ветке `futures`. Отдельного репозитория `piluli-updates` больше нет.

## Схема

```
Maksim-124/piluli           публичный: исходники, CI, документация, GitHub Releases со стабильными APK
Maksim-124/piluli/futures   ветка с бета-сборками и update.json для встроенных обновлений
```

В ветке `futures` вариант `github` собирается с суффиксом версии « Бета», всегда содержит загрузчик обновлений, ставится рядом с основной (`ru.piluli.app.beta`) и называется в лаунчере «Мои Пилюли Бета». Текущая бета — 1.5.2 (сборка 18):
`https://github.com/Maksim-124/piluli/releases/tag/v1.5.2-beta`.

В ветке `futures` лежат только:

- `update.json`;
- бета-APK в GitHub Releases репозитория `Maksim-124/piluli`.

Приложение из ветки `futures` обращается к
`https://raw.githubusercontent.com/Maksim-124/piluli/futures/update.json`
только после нажатия **«Проверить обновления»** в
**Настройки → Обновления**. Фоновых проверок, периодических запросов и аналитики
нет.

## Первая установка

Стабильный релиз:
`https://github.com/Maksim-124/piluli/releases/latest`.

1. Открыть ссылку на телефоне **в Chrome** (не в приложении GitHub).
2. Скачать подписанный APK из Assets.
3. Разрешить браузеру установку неизвестных приложений и нажать «Установить».
4. Дальше обновления доступны в **Настройках → Обновления**.

Аккаунт GitHub не нужен.

## Формат update.json

```json
{
  "versionCode": 18,
  "versionName": "1.5.2 Бета",
  "apkUrl": "https://github.com/Maksim-124/piluli/releases/download/v1.5.2-beta/piluli-1.5.2-beta.apk",
  "sha256": "6d255f57275c54dbb89933612821ddff85bdc3497f89808e8a359272fd3faffa",
  "sizeBytes": 12928718,
  "notes": "Осветление фона, случайные цвета темы и исправление выбора своей иконки."
}
```

- `versionCode` сравнивается с `BuildConfig.VERSION_CODE`; обновление
  предлагается только если значение больше. Для пересборки той же версии
  увеличивается только `versionCode`, `versionName` может оставаться прежним.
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
~/.local/bin/build-queue mise exec -- ./gradlew :app:assembleGithubDebug -PqaSuffix=.qaupdate \
  -PappVersionCode=3 \
  -PappVersionName=1.2.0 \
  -PupdateManifestUrl=http://127.0.0.1:8000/update.json
adb install -r app/build/outputs/apk/github/debug/app-github-debug.apk
```

Собрать APK следующей версии:

```bash
~/.local/bin/build-queue mise exec -- ./gradlew :app:assembleGithubDebug -PqaSuffix=.qaupdate -PappVersionCode=4 -PappVersionName=1.2.1
cp app/build/outputs/apk/github/debug/app-github-debug.apk /tmp/opencode/staging/piluli-debug.apk
```

Положить рядом `update.json` с `apkUrl: http://127.0.0.1:8000/piluli-debug.apk`,
запустить сервер и пробросить порт:

```bash
cd /tmp/opencode/staging
python3 -m http.server 8000 --bind 127.0.0.1
adb reverse tcp:8000 tcp:8000
```

Этот пример использует отдельный пакет с суффиксом `.qaupdate` и разрешает cleartext только
в debug. Release-сборка всегда требует HTTPS.

Проверить отказ: подставить в `update.json` неверный `sha256` — приложение
должно показать «SHA-256 не совпадает» и не запускать установщик.

## Публикация обновления

Публикация выполняется только после явного подтверждения владельца
(«да, релизим»). До этого разрешены коммиты, PR, CI и staging-проверка.

Порядок после подтверждения:

1. Поднять `versionCode`/`versionName` в `piluli/app/build.gradle.kts`.
2. Обновить `CHANGELOG.md` и release notes.
3. Собрать `:app:assembleGithubRelease`, прогнать тесты и lint, установить на POCO.
4. Посчитать SHA-256 и размер APK.
5. Создать GitHub Release в `Maksim-124/piluli` (для бета-сборки — с тем же
   `versionCode`, что и `update.json`) и загрузить APK.
6. В ветке `futures` обновить `update.json` (versionCode, versionName, URL,
   SHA-256, размер, заметки).
7. Проверить обновление с предыдущей версии на телефоне.
