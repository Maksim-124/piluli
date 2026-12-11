# Пилюли

[![Android CI](https://github.com/Maksim-124/piluli/actions/workflows/android.yml/badge.svg)](https://github.com/Maksim-124/piluli/actions/workflows/android.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-26-5E7A62)

Спокойный офлайн-трекер лекарств для Android: несколько курсов, задачи-
напоминания, календарь и настраиваемые темы. Kotlin и Jetpack Compose.

**Piluli** is a calm, offline medication tracker for Android with multiple
courses, reminder tasks, a calendar and customizable themes.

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

Данные на скриншотах демонстрационные. Скриншоты показывают v1.2.0; экраны
1.3 появятся после стабилизации.

## Возможности

- **Несколько курсов** — название, препарат, цвет, дата начала, длительность,
  несколько приёмов в день и разные расписания. Курсы сворачиваются, завершаются
  досрочно, уходят в архив и восстанавливаются.
- **Главная карточка приёма** — одна карточка «Таблетка ждёт» наверху
  «Курсов», кольца прогресса по каждому курсу и легенда. Если ждут несколько
  доз, кнопка открывает выбор курса и дозы.
- **Задачи-напоминания** — разовые задачи с описанием, датой, временем и цветом.
  Можно добавить любое количество напоминаний, у каждого — своя дата и время.
  Выполнение подтверждается в списке и календаре; выполненные задачи уходят в
  архив.
- **Календарь** — точки курсов и задач (до трёх и `+N`), заливка принятых дней,
  контур пропусков и нижний лист на выбранную дату. В компактном календаре на
  главном экране отмечаются прошедшие и сегодняшние дни, а будущие
  запланированные дни не показываются. Календарь листается свайпом; полный —
  на вкладке «Календарь».
- **Прошлые дни курса** — если курс начался раньше, дни до сегодняшнего
  считаются принятыми по умолчанию. Любой день можно открыть и снять отметку.
- **Нативные напоминания** — точный будильник, high-importance уведомление со
  звуком и вибрацией, кнопки «Выпила» и «Через 15 мин», повторы каждые 15 минут
  до трёх раз.
- **Восстановление после перезагрузки** — через `BOOT_COMPLETED` и
  перепланирование (с учётом ограничений OEM).
- **Диагностика напоминаний** — статусы разрешений, масштаб системных анимаций,
  журнал событий и тест «через 1 минуту» для проверки на заблокированном экране.
- **Темы** — «Шалфей», «Бургундия» и «Лаванда» со светлой и тёмной версиями.
  Встроенный редактор позволяет менять семь цветовых ролей, настраивать
  предустановленные темы, создавать свои, выбирать своё фоновое изображение,
  регулировать прозрачность карточек и пользоваться современным цветовым
  пикером с палитрой, спектром, HEX/RGB и набором своих цветов.
- **Обновления** — ручная проверка через публичный манифест, скачивание APK,
  SHA-256 и системный установщик. Без фоновых запросов и аналитики.
- **Приватность** — данные только на телефоне, без аккаунтов и облака.
  `INTERNET` используется только для ручной проверки обновлений.

## Статус

- Опубликованная версия: **1.4.5**, сборка 12 (11 декабря 2026).
- `minSdk 26` (Android 8.0+), `targetSdk 35`, 42 unit-теста,
  `lintDebug` — 0 ошибок, 77 предупреждений.
- Проверено на реальном Android 11 (POCO C40): онбординг, отметки, несколько
  курсов, задачи, календарь со свайпом, точный будильник на заблокированном
  экране, действия в уведомлении, обновление с миграцией базы, диагностика,
  «Шалфей», «Бургундия», «Лаванда», свой фон, редактор тем, новый цветовой
  пикер и миграция напоминаний.
- v1.3: несколько курсов и доз, задачи-напоминания, новый календарь, общая
  карточка приёма с кольцами, «Лаванда», свой фон и настройка прозрачности.
- v1.4: цветовой пикер в стиле современных палитр, принятые дни в компактном
  календаре и произвольные напоминания задач.
- v1.4.1: после отметки снимаются повторные будильники и уведомление;
  очищаются старые будильники 1.2.0.
- v1.4.2: календарь получил собственный фон и непрозрачную карточку сетки,
  цифры дней стали контрастными.
- v1.4.3: онбординг можно пропустить без создания курса; календарь снова
  показывает фон темы, сетка остаётся непрозрачной; статус-бар прозрачный,
  фон идёт непрерывно без отдельной полосы.
- v1.4.4: карточка календаря снова наследует прозрачность карточек темы;
  цифры крупнее и с ореолом для читаемости на фото-фоне.
- v1.4.5: уведомление задачи больше не завершает задачу; кнопки «Закрыть» и
  «Напомнить позже», завершение — только вручную в приложении.
- v1.2: прошлые дни курса по умолчанию; лёгкая анимация календаря (3,7% janky
  frames против 12,6% у pager на POCO); полный цикл обновления через
  staging-манифест и отказ при неверной SHA-256.
- Honor / MagicOS 10 — проверка запланирована; диагностический экран и
  инструкции по автозапуску уже готовы.
- APK и обновления: [piluli-updates](https://github.com/Maksim-124/piluli-updates/releases/latest) ·
  [v1.4.5](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.5).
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
 ├─ Courses / Tasks / CalendarV2 / Settings / Appearance / ThemeEditor
 ├─ Onboarding, compact calendar, dose picker, custom theme editor
 ├─ ViewModel + StateFlow
 └─ Navigation Compose
Domain
 ├─ CourseModels / CourseDayCalculator — курсы, дозы, статусы, прогресс
 ├─ TaskModels — задачи, напоминания, выполнение
 ├─ ThemeDefinition — цвета темы и пользовательские темы
 ├─ CalendarAnimation — авто/страницы/лёгкая
 ├─ UpdateInfo — манифест обновления
 ├─ Diagnostics — типы событий
 └─ DateUtils
Data
 ├─ Room v5: CourseEntity, CourseIntakeEntity, CourseSkipEntity, TaskEntity,
 │  TaskReminderEntity
 ├─ DataStore: UserSettings, active theme, custom themes/palette JSON
 └─ Repositories: Course / Task / Settings / Diagnostics / Updates
Platform
 ├─ ReminderScheduler (AlarmManager)
 ├─ ReminderReceiver / ReminderActionReceiver
 ├─ BootReceiver
 ├─ NotificationHelper
 └─ FileProvider + системный установщик APK
```

Подробнее: [технический план](docs/TECHNICAL_PLAN.md) и
[темы/редактор палитры](docs/THEMES.md).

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
