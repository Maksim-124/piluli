# Пилюли

[![Android CI](https://github.com/Maksim-124/piluli/actions/workflows/android.yml/badge.svg)](https://github.com/Maksim-124/piluli/actions/workflows/android.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-26-5E7A62)

Спокойный офлайн-трекер ежедневного приёма таблеток на непрерывный 28-дневный
курс для Android.

**Piluli** is a calm, offline 28-day pill tracker for Android, built with Kotlin
and Jetpack Compose.

> Приложение помогает не забывать об отметках, но не заменяет инструкцию к
> препарату или консультацию врача.

## Скриншоты

| Сегодня | Бургунди |
|:---:|:---:|
| <img src="docs/screenshots/today-dark.png" width="260" alt="Экран Сегодня"> | <img src="docs/screenshots/burgundy-today.png" width="260" alt="Тема Бургунди"> |
| **Календарь** | **Оформление** |
| <img src="docs/screenshots/calendar-light.png" width="260" alt="Календарь"> | <img src="docs/screenshots/appearance.png" width="260" alt="Оформление и темы"> |
| **Диагностика** | **Нативное уведомление** |
| <img src="docs/screenshots/diagnostics.png" width="260" alt="Диагностика напоминаний"> | <img src="docs/screenshots/notification-lock.png" width="260" alt="Уведомление на экране блокировки"> |
| **Онбординг** | **Настройки** |
| <img src="docs/screenshots/welcome-dark.png" width="260" alt="Онбординг"> | <img src="docs/screenshots/settings-dark.png" width="260" alt="Настройки"> |
| **Обновления** | **Ручная проверка** |
| <img src="docs/screenshots/updates.png" width="260" alt="Экран обновлений"> | Проверка только по кнопке, SHA-256 и установка поверх текущей версии. |

Данные на скриншотах демонстрационные.

## Возможности

- **Экран «Сегодня»** — текущий день курса, большая кнопка отметки, серия,
  визуальная сетка 28 дней.
- **Календарь** — история по месяцам, пропуски, исправление прошлых дней с
  подтверждением. Месяцы листаются свайпом; на слабых устройствах автоматически
  включается лёгкая анимация, режим можно выбрать в «Оформлении».
- **Прошлые дни курса** — если курс начался раньше, дни до сегодняшнего
  считаются принятыми по умолчанию. Любой день можно открыть и снять отметку.
- **Непрерывный курс** — 28 дней, затем сразу новый; дата начала настраивается.
- **Нативные напоминания** — точный будильник, high-importance уведомление со
  звуком и вибрацией, кнопки «Выпила» и «Через 15 мин», повторы каждые 15 минут
  до трёх раз.
- **Восстановление после перезагрузки** — через `BOOT_COMPLETED` и
  перепланирование (с учётом ограничений OEM).
- **Диагностика напоминаний** — статусы разрешений, масштаб системных анимаций,
  журнал событий и тест «через 1 минуту» для проверки на заблокированном экране.
- **Обновления** — ручная проверка через публичный манифест, скачивание APK,
  SHA-256 и системный установщик. Без фоновых запросов и аналитики.
- **Приватность** — данные только на телефоне, без аккаунтов и облака.
  `INTERNET` используется только для ручной проверки обновлений.
- **Темы** — «Шалфей» и «Бургунди», каждая со светлой и тёмной версией;
  переключение в настройках.

## Статус

- Опубликованная версия: **1.2.0**, сборка 4 (3 декабря 2026).
- `minSdk 26` (Android 8.0+), `targetSdk 35`, 32 unit-теста,
  `lintDebug` — 0 ошибок.
- Проверено на реальном Android 11 (POCO C40): онбординг, отметки, календарь
  со свайпом, точный будильник на заблокированном экране, действия в
  уведомлении, обновление с миграцией базы, диагностика, обе темы.
- v1.2: прошлые дни курса по умолчанию; лёгкая анимация календаря (3,7% janky
  frames против 12,6% у pager на POCO); полный цикл обновления через
  staging-манифест и отказ при неверной SHA-256.
- Honor / MagicOS 10 — проверка запланирована; диагностический экран и
  инструкции по автозапуску уже готовы.
- APK и обновления: [piluli-updates](https://github.com/Maksim-124/piluli-updates/releases/latest) ·
  [v1.2.0](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.2.0).
- Исходники остаются в приватном [Maksim-124/piluli](https://github.com/Maksim-124/piluli).

## Технологии

| Слой | Решение |
|------|---------|
| Язык | Kotlin 2.1 |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Архитектура | MVVM, Coroutines/Flow, ручной DI |
| Хранение | Room + DataStore Preferences |
| Напоминания | AlarmManager, NotificationCompat, BroadcastReceiver |
| Сборка | Gradle 8.11.1, AGP 8.9, JDK 21 |
| Минимум | Android 8.0 (API 26) |

## Архитектура

```
UI (Compose)
 ├─ Today / Calendar / Settings / Appearance / Diagnostics / Updates
 ├─ Onboarding, HorizontalPager, economy swipe, custom themes
 ├─ ViewModel + StateFlow
 └─ Navigation Compose
Domain
 ├─ CourseCalendar — дни курса, статусы, серия
 ├─ ThemePreferences — тема и режим
 ├─ CalendarAnimation — авто/страницы/лёгкая
 ├─ UpdateInfo — манифест обновления
 ├─ Diagnostics — типы событий
 └─ DateUtils
Data
 ├─ Room: IntakeEntity, DiagnosticEventEntity
 ├─ DataStore: UserSettings
 └─ Repositories: Intake / Settings / Diagnostics / Updates
Platform
 ├─ ReminderScheduler (AlarmManager)
 ├─ ReminderReceiver / ReminderActionReceiver
 ├─ BootReceiver
 ├─ NotificationHelper
 └─ FileProvider + системный установщик APK
```

Подробнее: [технический план](docs/TECHNICAL_PLAN.md).

## Сборка

Нужны JDK 21, Android SDK 35 и Gradle wrapper (идёт в проекте). В репозитории
есть `mise.toml` для JDK/Gradle:

```bash
mise install
cd piluli
mise exec -- ./gradlew :app:assembleDebug
```

APK: `piluli/app/build/outputs/apk/debug/app-debug.apk`.

Проверки:

```bash
cd piluli
./scripts/check.sh
# или
mise exec -- ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Release-сборка требует локальный `keystore.properties` и keystore; они не
попадают в репозиторий:

```bash
mise exec -- ./gradlew :app:assembleRelease
```

## Установка

По USB (если разрешена отладка):

```bash
cd piluli
./scripts/install.sh
# или
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Debug ставится как `ru.piluli.app.debug` и может жить рядом с release. Для
установки release-APK через скрипт:

```bash
PACKAGE=ru.piluli.app ./scripts/install.sh app/build/outputs/apk/release/app-release.apk
```

Вручную: скопировать APK на телефон, открыть файловым менеджером и разрешить
установку из неизвестного источника.

Debug и release подписаны разными ключами — обновить одну сборку другой без
удаления нельзя.

## Обновления

Проверка запускается только вручную: **Настройки → Обновления**. Приложение
читает публичный `update.json`, скачивает APK по HTTPS, проверяет SHA-256 и
передаёт файл системному установщику. Подпись APK проверяет Android, поэтому
файл с другим ключом установить нельзя. Данные и настройки сохраняются.

Основной репозиторий остаётся приватным; публикуется только release-only
репозиторий `Maksim-124/piluli-updates` с манифестом и APK. Последняя версия:
[piluli-updates/releases/latest](https://github.com/Maksim-124/piluli-updates/releases/latest).
Фоновых запросов, аналитики и передачи личных данных нет. Подробнее:
[обновления](docs/UPDATES.md).

## Уведомления и разрешения

- `POST_NOTIFICATIONS` — запрашивается в онбординге на Android 13+.
- `SCHEDULE_EXACT_ALARM` — специальный доступ на Android 12+; без него
  используется неточный будильник и показывается предупреждение.
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` — кнопка в настройках.
- `RECEIVE_BOOT_COMPLETED` — восстановление будильника после перезагрузки.
- `INTERNET` — только ручная проверка и загрузка обновлений.
- `REQUEST_INSTALL_PACKAGES` — системный установщик обновления.

### Диагностика

В настройках есть раздел **«Помощь с напоминаниями»**: статусы разрешений,
журнал событий и кнопка теста через 1 минуту. На Honor журнал покажет, во
сколько реально сработал будильник и когда появилось уведомление.

### Xiaomi / MIUI

Включить **«Автозапуск»** для приложения и снять ограничения батареи. Без
автозапуска MIUI не доставляет `BOOT_COMPLETED`, и будильник не восстановится
до ручного запуска приложения.

### Honor / MagicOS

- Settings → Battery → App launch → «Пилюли» → **Manage manually**:
  включить **Auto-launch**, **Secondary launch**, **Run in background**.
- Apps → «Пилюли» → Battery → **Unrestricted**.
- Разрешить уведомления и точные будильники.
- После перезагрузки проверить, что будильник восстановился.

## Приватность

- `INTERNET` объявлен только для ручной проверки и загрузки обновлений.
  Фоновых сетевых запросов нет.
- Нет аккаунтов, рекламы, аналитики и crash-репортинга.
- `allowBackup="false"`: данные не уходят в облачный бэкап Android.
- Напоминание видно на экране блокировки; это можно ограничить в системных
  настройках уведомлений.

## Структура репозитория

```
.
├── docs/                    # продукт, дизайн, техплан, QA, скриншоты
├── piluli/                  # Android-проект
│   ├── app/src/main/java/ru/piluli/app
│   ├── app/src/test
│   └── scripts/
├── mise.toml                # JDK 21 + Gradle
└── README.md
```

## Документация

- [Продукт](docs/PRODUCT.md) — сценарии, требования, границы.
- [Дизайн](docs/DESIGN.md) — палитра, типографика, экраны, motion.
- [Технический план](docs/TECHNICAL_PLAN.md) — архитектура, данные, будильники.
- [Обновления](docs/UPDATES.md) — манифест, SHA-256, публикация и staging.
- [Статус проверки](docs/STATUS.md) — что уже протестировано.
- [QA-чек-лист](docs/QA_CHECKLIST.md) — ручная проверка на телефоне.
- [Contributing](CONTRIBUTING.md) — как собирать и присылать изменения.
- [Changelog](CHANGELOG.md) — история версий.

## Roadmap

- v1.2: ручные обновления из приложения, лёгкая анимация календаря.
- v1.3: экспорт/импорт резервной копии, блокировка приложения, виджет.
- v1.4: несколько препаратов и разных схем, напоминания для нескольких приёмов,
  заметки и статистика.
- Локализация RU/EN.
- Проверка и полировка Honor/MagicOS.

## Лицензия

Код — [MIT](LICENSE). Шрифты Lora и Manrope — SIL Open Font License 1.1;
AndroidX/Compose/Room и другие зависимости — Apache 2.0. Подробности:
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
