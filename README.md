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

| Сегодня | Календарь |
|:---:|:---:|
| <img src="docs/screenshots/today-dark.png" width="260" alt="Экран Сегодня"> | <img src="docs/screenshots/calendar-light.png" width="260" alt="Календарь"> |
| **Онбординг** | **Настройки** |
| <img src="docs/screenshots/welcome-dark.png" width="260" alt="Онбординг"> | <img src="docs/screenshots/settings-dark.png" width="260" alt="Настройки"> |
| **Светлая тема** | **Нативное уведомление** |
| <img src="docs/screenshots/today-light.png" width="260" alt="Светлая тема"> | <img src="docs/screenshots/notification-lock.png" width="260" alt="Уведомление на экране блокировки"> |

Данные на скриншотах демонстрационные.

## Возможности

- **Экран «Сегодня»** — текущий день курса, большая кнопка отметки, серия,
  визуальная сетка 28 дней.
- **Календарь** — история по месяцам, пропуски, исправление прошлых дней с
  подтверждением.
- **Непрерывный курс** — 28 дней, затем сразу новый; дата начала настраивается.
- **Нативные напоминания** — точный будильник, high-importance уведомление со
  звуком и вибрацией, кнопки «Выпила» и «Через 15 мин», повторы каждые 15 минут
  до трёх раз.
- **Восстановление после перезагрузки** — через `BOOT_COMPLETED` и
  перепланирование (с учётом ограничений OEM).
- **Приватность** — данные только на телефоне, без аккаунтов, облака,
  аналитики и разрешения `INTERNET`.
- **Темы** — светлая и тёмная, собственный «природный» стиль.

## Статус

- Версия: **1.0.0**, `minSdk 26` (Android 8.0+), `targetSdk 35`.
- 19 unit-тестов, `lintDebug` — 0 ошибок.
- Проверено на реальном Android 11: онбординг, отметки, календарь, точный
  будильник на заблокированном экране, действия в уведомлении, перезагрузка,
  светлая и тёмная темы.
- Honor / MagicOS 10 — проверка запланирована; инструкции по автозапуску и
  батарее уже добавлены.
- APK: [GitHub Releases](https://github.com/Maksim-124/piluli/releases) ·
  [v1.0.0](https://github.com/Maksim-124/piluli/releases/tag/v1.0.0).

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
 ├─ Today / Calendar / Settings / Onboarding
 ├─ ViewModel + StateFlow
 └─ Navigation Compose
Domain
 ├─ CourseCalendar — дни курса, статусы, серия
 └─ DateUtils
Data
 ├─ Room: IntakeEntity / IntakeDao
 ├─ DataStore: UserSettings
 └─ IntakeRepository / SettingsRepository
Platform
 ├─ ReminderScheduler (AlarmManager)
 ├─ ReminderReceiver
 ├─ ReminderActionReceiver
 ├─ BootReceiver
 └─ NotificationHelper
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

Вручную: скопировать APK на телефон, открыть файловым менеджером и разрешить
установку из неизвестного источника.

Debug и release подписаны разными ключами — поверх одной сборки нельзя
поставить другую без удаления приложения.

## Уведомления и разрешения

- `POST_NOTIFICATIONS` — запрашивается в онбординге на Android 13+.
- `SCHEDULE_EXACT_ALARM` — специальный доступ на Android 12+; без него
  используется неточный будильник и показывается предупреждение.
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` — кнопка в настройках.
- `RECEIVE_BOOT_COMPLETED` — восстановление будильника после перезагрузки.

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

- В манифесте **нет** разрешения `INTERNET`.
- Нет аккаунтов, серверов, рекламы, аналитики и crash-репортинга.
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
- [Статус проверки](docs/STATUS.md) — что уже протестировано.
- [QA-чек-лист](docs/QA_CHECKLIST.md) — ручная проверка на телефоне.
- [Contributing](CONTRIBUTING.md) — как собирать и присылать изменения.
- [Changelog](CHANGELOG.md) — история версий.

## Roadmap

- v1.1: экспорт/импорт резервной копии, блокировка приложения, виджет.
- v1.2: несколько препаратов и разных схем, напоминания для нескольких приёмов.
- Локализация RU/EN.
- Проверка и полировка Honor/MagicOS.

## Лицензия

Код — [MIT](LICENSE). Шрифты Lora и Manrope — SIL Open Font License 1.1;
AndroidX/Compose/Room и другие зависимости — Apache 2.0. Подробности:
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
