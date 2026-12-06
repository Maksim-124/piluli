# Технический план: «Пилюли»

## 1. Платформа и версии

| Компонент | Версия | Почему |
|-----------|--------|--------|
| JDK | Temurin 21 | LTS, ставится через mise |
| Gradle | 8.11.1 (wrapper) | совместим с AGP 8.9 |
| AGP | 8.9.2 | стабильная ветка, compileSdk 35 |
| Kotlin | 2.1.10 | Compose compiler plugin встроен |
| Compose BOM | 2025.02.00 | проверенный набор Compose/Material 3 |
| KSP | 2.1.10-1.0.29 | Room codegen |
| Room | 2.6.1 | локальная БД |
| DataStore | 1.1.2 | настройки |
| Navigation Compose | 2.8.7 | навигация |
| minSdk / targetSdk | 26 / 35 | Android 8.0+, современные требования |
| applicationId | `ru.piluli.app` | можно менять до релиза |

Инструменты установлены локально:

- JDK: `~/.local/share/mise/installs/java/21.0.13.1+2.0.LTS`
- Gradle: `~/.local/share/mise/installs/gradle/8.14.8` (генерирует wrapper 8.11.1)
- Android SDK: `~/Android/Sdk` (platform-tools 37.0.3, platform 35, build-tools 35.0.0)
- `mise.toml` в корне проекта фиксирует Java/Gradle.

## 2. Архитектура

Один модуль `:app`, MVVM, ручной DI. Без Hilt и без сетевого слоя.

```
UI (Compose)
 ├─ TodayScreen / CalendarScreen / SettingsScreen / OnboardingScreen
 ├─ ViewModel (StateFlow<UiState>, события)
 └─ Navigation Compose
Domain
 ├─ CourseCalendar — расчёт дня курса, статусов, серии
 └─ DateUtils — локализация дат, epochDay
Data
 ├─ Room: IntakeEntity, IntakeDao
 ├─ DataStore: UserSettings
 └─ IntakeRepository / SettingsRepository
Platform
 ├─ ReminderScheduler (AlarmManager)
 ├─ ReminderReceiver (уведомление)
 ├─ MarkTakenReceiver (действия из уведомления)
 ├─ BootReceiver (reboot/time change)
 └─ NotificationHelper (канал, стиль)
```

**Почему без Hilt:** маленькое приложение, ручной `AppContainer` даёт меньше
зависимостей и быстрее сборку.

**Почему без WorkManager:** ежедневное напоминание должно быть точным.
WorkManager не гарантирует минуту, AlarmManager с `setExactAndAllowWhileIdle` —
гарантирует (при разрешении).

## 3. Данные

### Room

```kotlin
@Entity(tableName = "intake")
data class IntakeEntity(
    @PrimaryKey val epochDay: Long,
    val takenAtMillis: Long,
    val retroactive: Boolean,
)
```

- Одна запись = один день, когда таблетка была отмечена.
- Пропуск **не хранится**: он вычисляется как «день в прошлом, записи нет».
- `epochDay` — `LocalDate.toEpochDay()`, не зависит от времени суток.
- `retroactive` — отметка сделана позже самого дня (для честной подписи).

### DataStore

```kotlin
data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val startEpochDay: Long = LocalDate.now().toEpochDay(),
    val reminderHour: Int = 21,
    val reminderMinute: Int = 0,
    val repeatsEnabled: Boolean = true,
)
```

Дата начала и время меняются в настройках; после изменения планировщик
пересоздаёт будильники.

### Расчёт курса

- `courseIndex(day) = floorDiv(day - start, 28) + 1`
- `dayInCourse(day) = floorMod(day - start, 28) + 1`
- День 29 → курс 2, день 1. Курсы непрерывные.
- До `start` — статус `BEFORE_START`, после — `UPCOMING`.

### Статусы дня

```kotlin
enum class DayStatus { TAKEN, MISSED, TODAY_PENDING, TODAY_TAKEN, UPCOMING, BEFORE_START }
```

- `TAKEN` — есть запись;
- `MISSED` — прошлый день без записи;
- `TODAY_PENDING` — сегодня, записи нет;
- `TODAY_TAKEN` — сегодня, запись есть;
- `UPCOMING` — будущий день;
- `BEFORE_START` — до начала курса.

Серия считается по подряд идущим `TAKEN`/`TODAY_TAKEN` дням, начиная с сегодня
(если сегодня отмечено) или со вчера (если сегодня ещё нет).

## 4. Напоминания

### Канал

- ID: `pill_reminder_v1`
- importance `IMPORTANCE_HIGH`
- звук системного уведомления, вибрация, lights
- `setShowBadge(true)`, lockscreen visibility public
- создаётся один раз в `Application`

### Ежедневный будильник

1. `ReminderScheduler.scheduleNext()` читает настройки и БД.
2. Если сегодня ещё не отмечено и время впереди — ставит `setExactAndAllowWhileIdle`
   на сегодня.
3. Иначе — на завтра.
4. `PendingIntent` ведёт в `ReminderReceiver` с `targetEpochDay` и `repeatIndex=0`.

### Получатель

`ReminderReceiver`:

- проверяет, отмечен ли `targetEpochDay`;
- если отмечен — тихо завершается и планирует следующий день;
- если нет — строит/обновляет уведомление;
- если повторы включены и `repeatIndex < 3` — ставит ещё один будильник через
  15 минут с тем же `targetEpochDay` и `repeatIndex+1`;
- всегда планирует следующий ежедневный будильник.

`targetEpochDay` в extras важен для напоминаний около полуночи: действие
«Выпила» отметит именно тот день, о котором было уведомление.

### Действия

- **«Выпила»** → `MarkTakenReceiver`:
  - пишет запись в Room (retroactive, если день не сегодня);
  - отменяет уведомление и все повторы для этого дня;
  - планирует следующий ежедневный будильник.
- **«Через 15 мин»** → ставит повторный будильник, закрывает текущее уведомление.
- Тап по уведомлению → `MainActivity` с action `OPEN_TODAY`.

### Восстановление

`BootReceiver` на `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`,
`MY_PACKAGE_REPLACED`:

- заново планирует ежедневный будильник;
- если сегодняшнее время уже прошло и отметки нет — ставит напоминание через
  минуту, чтобы не потерять день.

`Application.onCreate` тоже вызывает `scheduleNext()` (на случай обновления
приложения или убитого процесса).

### Разрешения

- `POST_NOTIFICATIONS` (33+) — runtime, запрос в онбординге и настройках.
- `SCHEDULE_EXACT_ALARM` (31+) — special access, кнопка в настройках.
  Если нет — fallback на `setAndAllowWhileIdle` + предупреждение.
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` — кнопка в настройках.
- `RECEIVE_BOOT_COMPLETED` — обычное.
- `VIBRATE` — обычное.
- `INTERNET` — только ручная проверка и загрузка обновлений.
- `REQUEST_INSTALL_PACKAGES` — запуск системного установщика APK.
- `FileProvider` (`${applicationId}.fileprovider`) отдаёт скачанный APK из
  `cache/updates/`; путь описан в `res/xml/file_paths.xml`.

### Ограничения OEM

Xiaomi/Samsung/Huawei могут убивать будильники. В настройках есть раздел
«Надёжность» со статусами и переходами в системные настройки. Это лучше, чем
обещать невозможное.

## 5. UI и состояние

- `TodayViewModel`: `combine(settings, intakes, refreshTrigger)` → `TodayUiState`.
- `CalendarViewModel`: месяц, выбранный день, все отметки, вычисленные ячейки.
- `SettingsViewModel`: настройки + статусы разрешений + текущий курс.
- `OnboardingViewModel`: шаг, дата, время, завершение.
- `collectAsStateWithLifecycle()`.
- Обновление «сегодня» — при `ON_RESUME` и раз в минуту, пока экран открыт.

Навигация:

```
today ⇄ calendar
   ↘ settings (back)
onboarding — вне NavHost, показывается по флагу
```

## 6. Тестирование

### Unit (JVM)

- `CourseCalendarTest`:
  - день 1, день 28, день 29;
  - статусы `MISSED`/`UPCOMING`/`TODAY_PENDING`;
  - серия через границу курса;
  - до начала курса;
  - расчёт прогресса курса.

### Сборка

- `assembleDebug`
- `lintDebug`
- `testDebugUnitTest`
- `assembleRelease` с локальной подписью.

### Ручная проверка на телефоне

1. Онбординг: дата в прошлом, время, разрешения.
2. Отметка сегодня, отмена, повторная отметка.
3. Перезапуск приложения — данные на месте.
4. Календарь: исправление прошлого дня, подтверждение.
5. Тестовое уведомление; кнопки «Выпила» и «Через 15 мин».
6. Смена времени напоминания.
7. Перезагрузка телефона — будильник восстанавливается.
8. День 29 (подмена даты на телефоне) — новый курс.
9. Тёмная тема, крупный шрифт.

## 7. Сборка и подпись

- Debug APK для установки.
- Release: `keystore.properties` (gitignored) + `piluli-release.jks`.
  Если файла нет — release собирается без подписи.
- `versionCode 5`, `versionName 1.2.0` (сборка 5 опубликована 3 декабря 2026;
  внутренний номер увеличен для обновления поверх предыдущей публикации).
- Debug: `applicationIdSuffix ".debug"`, cleartext разрешён только в debug для
  staging-проверки обновлений.
- R8 пока выключен (маленькое приложение, проще отлаживать). Включим перед
  публикацией.

## 8. Риски

| Риск | Митигация |
|------|-----------|
| OEM убивает точные будильники | раздел «Надёжность», инструкции, fallback, тест на устройстве |
| Пользователь запретил уведомления | баннер на «Сегодня» + статус в настройках |
| Нет разрешения exact alarm | неточный будильник + предупреждение |
| Смена часового пояса | `TIMEZONE_CHANGED` → перепланирование |
| Отметка около полуночи | `targetEpochDay` в уведомлении |
| Случайное изменение даты начала | подтверждение и пояснение |
| Потеря данных | всё локально; в следующих версиях — экспорт |

## 9. Этапы

1. **Каркас:** Gradle, ресурсы, тема, шрифты, иконка.
2. **Данные:** Room, DataStore, репозитории, расчёт курса.
3. **UI:** онбординг, «Сегодня», календарь, настройки.
4. **Уведомления:** канал, AlarmManager, receivers, permissions.
5. **Полировка:** анимации, тёмная тема, доступность, пустые состояния.
6. **Проверка:** unit-тесты, сборка, установка на телефон, сценарии.

## 10. Обновление v1.1

### 10.1 Темы

- `AppTheme` (`SAGE`, `BURGUNDY`) и `ThemeMode` (`SYSTEM`, `LIGHT`, `DARK`)
  хранятся в DataStore (`theme`, `theme_mode`).
- `PiluliTheme(theme, darkTheme)` выбирает одну из четырёх цветовых схем.
- `PillMark` рисует капсулу и лист на Canvas цветами активной темы; растровых
  логотипов в UI больше нет.
- Экран `AppearanceScreen` + `AppearanceViewModel`; переход из
  «Настройки → Оформление».

### 10.2 Свайп календаря

- `HorizontalPager` с диапазоном 2000–2099 (1200 страниц).
- `pageForMonth` / `monthForPage` через `ChronoUnit.MONTHS`.
- `LaunchedEffect(state.month)` синхронизирует pager со стрелками и «Сегодня».
- `snapshotFlow { pagerState.settledPage }` обновляет месяц в ViewModel.
- Высота pager фиксирована на 6 строк, чтобы не было скачков между 5- и
  6-недельными месяцами.
- Сетка месяца вычисляется в UI из `takenDays`, `startDate`, `today`,
  `selectedDate`; ViewModel хранит только выбранный месяц/день и статусы.

### 10.3 Диагностика

- Room v2: таблица `diagnostic_event` (`id`, `timestampMillis`, `type`,
  `message`), миграция 1→2.
- `DiagnosticsRepository` + `DiagnosticLogger`; события пишут
  `ReminderScheduler`, `ReminderReceiver`, `ReminderActionReceiver`,
  `BootReceiver`, `Application`.
- `DiagnosticsViewModel` собирает статусы разрешений, канала, exact alarm,
  батареи и журнал; `buildReport()` формирует текст для буфера обмена.
- Тест «через 1 минуту» использует тот же `ReminderReceiver` с
  `isTest=true`; данные не меняются.
- На Android 11 exact alarm показывается как «Не требуется»; на Honor
  диагностика покажет фактическое время срабатывания.

### 10.4 Ограничения проверки

- POCO C40 (Android 11) не воспроизводит exact alarm permission Android 12+
  и OEM-блокировку Honor.
- ADB-ввод на MIUI заблокирован без SIM/аккаунта; жесты проверяются вручную,
  автоматизация — через instrumentation-тесты при необходимости.

## 11. Обновление v1.2

### 11.1 Анимация календаря

- `CalendarAnimation` (`AUTO`, `PAGER`, `ECONOMY`) хранится в DataStore
  (`calendar_animation`).
- `AUTO` выбирает `ECONOMY`, если `ActivityManager.MemoryInfo.totalMem`
  меньше 4 ГБ; явный выбор пользователя имеет приоритет.
- `PAGER`: `HorizontalPager`, `beyondViewportPageCount = 1`.
- `ECONOMY`: один месяц без второй страницы; горизонтальный drag двигает
  сетку, после порога 36 dp месяц меняется без тяжёлой анимации.
- Диагностика читает `Settings.Global.ANIMATOR_DURATION_SCALE` и показывает
  масштаб; при значении не 1.0× выводится подсказка.
- Замеры на POCO C40 (720×1650, 60 Гц, 3.8 ГБ), одинаковые свайпы 800 мс:
  `ECONOMY` — 3,7% janky frames, `PAGER` — 12,6%. При быстрых fling-жестах
  pager доходит до ~42%, поэтому на слабых устройствах AUTO выбирает лёгкий
  режим.

### 11.2 Ручные обновления

- Публичный release-only репозиторий `Maksim-124/piluli-updates`:
  `update.json` + APK в GitHub Releases. Исходники остаются в приватном
  `Maksim-124/piluli`.
- `BuildConfig.UPDATE_MANIFEST_URL` задаётся Gradle-свойством
  `updateManifestUrl`; по умолчанию — raw-URL публичного репозитория.
- `UpdateRepository`: HTTPS-only в release, таймауты, разбор JSON, загрузка с
  прогрессом, SHA-256; при несовпадении файл удаляется.
- `UpdatesViewModel`: состояния Idle / Checking / UpToDate / Available /
  Downloading / Ready / Failed; проверка только по кнопке.
- `UpdatesScreen`: текущая версия, заметки, размер, прогресс, кнопки проверки,
  загрузки и установки; при отсутствии разрешения открывается системный экран
  «Установка неизвестных приложений».
- `ApkInstaller`: `FileProvider` + `Intent.ACTION_VIEW` с MIME
  `application/vnd.android.package-archive`. Тихая установка невозможна,
  системный установщик проверяет подпись.
- Debug-сборка (`applicationIdSuffix ".debug"`) разрешает cleartext для
  локального staging через `adb reverse`; release всегда требует HTTPS.
- Полный цикл проверен на POCO C40: `1.2.0-debug → 1.2.1-debug`, данные
  сохранились; неверная SHA-256 отклонена.

Подробнее: [UPDATES.md](UPDATES.md).

### 11.3 Прошлые дни курса по умолчанию

- `CourseCalendar.effectiveTakenDays(today, start, takenDays, skippedDays)`
  добавляет все дни от `start` до `today - 1`, кроме `skippedDays`.
  Явные отметки имеют приоритет над исключениями.
- `TodayViewModel` и `CalendarViewModel` используют эффективный набор для
  статусов, серии, прогресса и сетки 28 дней.
- Room v3: таблица `intake_skip` (`epochDay`, `skippedAtMillis`), миграция 2→3.
- `IntakeRepository.undo(date)`: для прошлого дня удаляет явную отметку и
  добавляет исключение; для сегодняшнего — просто удаляет отметку.
- `IntakeRepository.markTaken(date)`: удаляет исключение и создаёт явную
  отметку с временем.
- `IntakeRepository.clear(start)`: очищает отметки и исключения, затем ставит
  пропуски на все прошлые дни, сохраняя смысл «Сбросить историю».
- В карточке дня без явной отметки показывается «Принято по умолчанию»;
  кнопка «Убрать отметку» работает и для таких дней.

### 11.4 Надёжный будильник на Honor

- Диагностика Honor показала: `setExactAndAllowWhileIdle` с `exact=true`
  доставлялся только после разблокировки (цель 18:33:30 → `ALARM_FIRED`
  18:36:05).
- `ReminderScheduler` переведён на `AlarmManager.setAlarmClock` с
  `AlarmClockInfo`. Это системный будильник, который MagicOS не должен
  откладывать в Doze; в статусбаре появляется значок ближайшего будильника.
- При отсутствии разрешения exact alarm остаётся fallback на
  `setAndAllowWhileIdle`; ошибка `SecurityException` логируется.
- В журнал добавлен параметр `mode=alarm-clock`.

## 12. Обновление v1.3: несколько курсов, задачи и темы

### 12.1 Данные

Room schema **v4**:

| Таблица | Назначение |
|---------|------------|
| `intake` | старые отметки одного курса |
| `intake_skip` | старые ручные пропуски |
| `course` | курс: расписание, дозы, цвет, архив, завершение |
| `course_intake` | отметка дозы курса: `courseId + epochDay + doseIndex` |
| `course_skip` | снятая доза курса |
| `task` | задача: дата, время, цвет, каскад напоминаний, выполнение, архив |
| `diagnostic_event` | журнал напоминаний |

Миграция `3 → 4` создаёт таблицы курсов, доз и задач. Старые данные
`intake`/`intake_skip` остаются и при первом запуске превращаются в курс
«Мой курс».

### 12.2 Расчёт курса

`CourseDayCalculator` — чистый домен без Android:

- `CourseSchedule`: ежедневно, по дням недели, интервал, курс с отдыхом;
- `doseTimes` и `dosesPerDay`;
- статусы дня: принято, пропуск, сегодня ждёт, сегодня принято, впереди, до
  начала;
- прогресс: `takenDays / totalDays`; для бессрочного — текущий 28-дневный
  блок;
- видимые дни для сетки и полного календаря.

### 12.3 Напоминания

`ScheduleEngine` планирует:

- дозы курсов через `AlarmManager.setAlarmClock`;
- задачи с каскадом «за дни / за часы / в момент»;
- повторы и snooze;
- восстановление после `BOOT_COMPLETED`, смены времени и часового пояса.

Уведомление содержит `courseId`, `epochDay`, `doseIndex` или `taskId`, поэтому
действие «Выпила»/«Готово» отмечает конкретную запись, а не «первую
попавшуюся».

### 12.4 Темы

- Семь базовых ролей хранятся в `ThemeColors` (`#RRGGBB`).
- `SettingsRepository` сериализует пользовательские темы в JSON внутри
  DataStore.
- `CustomThemeColors` собирает `ColorScheme`: контейнеры и вторичные роли
  вычисляются смешением с фоном, `on*` выбирается по яркости.
- `MainActivity` выбирает тему по `activeThemeId`: сначала ищет
  `CustomTheme`, затем предустановленную.
- Изменённый пресет — это `CustomTheme` с `id = preset_<NAME>`; сброс удаляет
  запись.
- `LocalPhotoBackground` включает встроенный фото-фон, `LocalThemedActions` —
  третичный акцент для кнопок и заголовков «Лаванды» и своих тем.
- `LocalCustomBackground` передаёт имя пользовательского фона,
  `LocalCardAlpha` — прозрачность карточек.
- `ThemeBackgroundStore` импортирует изображение через `GetContent`, уменьшает
  до 1920 px, поворачивает по EXIF, сохраняет JPEG в
  `files/theme_backgrounds/` и кэширует bitmap в `LruCache`.

### 12.5 UI

- `CoursesScreen` — общая карточка приёма, кольца, легенда, выбор дозы,
  компактный календарь, карточки курсов.
- `TasksScreen` — раскрытие, редактирование, подтверждение выполнения, архив.
- `CalendarV2Screen` — точки, `+N`, нижний лист, подтверждение задач.
- `AppearanceScreen` — предустановленные темы, «Мои темы», режим, анимация.
- `ThemeEditorScreen` — роли, светлая/тёмная палитра, HEX/RGB, фото-фон,
  предпросмотр, сохранение/сброс/удаление.

### 12.6 Проверки

- 41 unit-тест: расчёт курсов, расписаний, прогресса, задач, каскадов,
  форматирования.
- `lintDebug` — 0 ошибок.
- `assembleRelease` — успешно, установка поверх предыдущей версии сохраняет
  данные.

## 13. Обновление v1.4: напоминания, календарь и пикер

### 13.1 Room v5

Добавлена таблица `task_reminder`:

| Поле | Назначение |
|------|------------|
| `id` | идентификатор напоминания |
| `taskId` | ссылка на `task` с `ON DELETE CASCADE` |
| `dateEpochDay` | дата напоминания |
| `timeMinutes` | время напоминания |

Миграция `4 → 5`:

- создаёт таблицу и индекс;
- переносит `reminderAtTime` в напоминание на дату/время задачи;
- пересчитывает `reminderHoursBefore` и `reminderDaysBefore` в абсолютные
  дату и время;
- удаляет дубликаты по `taskId + dateEpochDay + timeMinutes`.

Старые колонки `reminderDaysBefore`, `reminderHoursBefore`, `reminderAtTime`
остаются в `task` для совместимости схемы, но приложение их больше не читает.

### 13.2 Планировщик

`ScheduleEngine` планирует отдельный alarm-clock на каждое напоминание.
`TaskReminderReceiver` получает `taskId` и `reminderId`; уведомление и snooze
привязаны к конкретному напоминанию. При сохранении задачи старые alarm-clock
отменяются по старой версии задачи, поэтому удалённые напоминания не остаются
висеть.

### 13.3 Компактный календарь

`markersFor` в `CoursesScreen` фильтрует будущие статусы (`UPCOMING`,
`BEFORE_START`, `REST`). Прошлые и сегодняшние дни показываются как:

- заливка — принято;
- приглушённая заливка — частично;
- контур — пропуск/сегодня ждёт.

### 13.4 Цветовой пикер и набор цветов

- `ThemeEditorScreen` содержит полноэкранный `Dialog` с Canvas:
  насыщенность/яркость, оттенок, HEX/RGB.
- HSV считается через `android.graphics.Color.colorToHSV`/`HSVToColor`.
- Основная палитра — константа `BASIC_PALETTE`.
- Дополнительные цвета хранятся в DataStore (`custom_palette`, JSON-массив).
- `SettingsRepository.addPaletteColor` добавляет цвет в начало, убирает
  дубликаты и ограничивает набор 16 цветами.

## 14. Патч 1.4.1: повторные будильники

### 14.1 Причина

- Отметка дозы из приложения сохраняла `course_intake`, но не отменяла уже
  поставленные повторные alarm-clock (`repeatIndex 1..3`) и уведомление.
- `rescheduleAll()` планировал только `repeatIndex 0` на следующий день,
  оставляя «хвосты».
- Старые будильники `ReminderScheduler` из 1.2.0 (`REQUEST_DAILY`,
  `CATCH_UP`, `REPEAT`) не очищались при обновлении и использовали старую
  таблицу `intake`.

### 14.2 Исправление

- `ScheduleEngine.cancelDoseReminders(courseId, doseIndex)` отменяет все
  повторы 0..3 и уведомление.
- `markDoseFromApp()` используется всеми отметками из приложения; для
  прошлой даты текущее уведомление не трогается.
- `onCourseAlarm()` при уже принятой дозе отменяет повторы, уведомление и
  планирует следующий день.
- `rescheduleAll()` сначала снимает старые alarm-clock курса.
- `PiluliApplication.start()` очищает старые будильники и уведомления 1.2.0.
- Старый `ReminderReceiver` оставлен только для тестового уведомления;
  обычные старые срабатывания игнорируются и логируются.

## 15. Патч 1.4.2: читаемость календаря

### 15.1 Причина

- Третий экран использовал общий `BotanicalBackground` с фото и
  полупрозрачными элементами.
- Номера дней рисовались цветом `onSurfaceVariant` прямо поверх фона без
  собственной подложки. На светлом фото контраст был недостаточным.

### 15.2 Исправление

- Добавлен `CalendarBackground`: непрозрачный фон темы без фото и
  пользовательского изображения; только мягкие цветовые круги.
- Сетка недель и дней помещена в непрозрачную `Surface`-карточку с рамкой.
- Номера дней используют `onSurface`; сегодняшний день — заливку
  `primaryContainer` и обводку `primary`.
- Подписи дней недели больше не используют дополнительную прозрачность.

## 16. Патч 1.4.3: необязательный курс и фон календаря

### 16.1 Онбординг

- `OnboardingViewModel.skip()` завершает онбординг без вызова
  `ensureDefaultCourse()`.
- `completeOnboarding()` сохраняет дату/время по умолчанию и ставит
  `onboardingCompleted = true`.
- Дополнительно вызывается `markCoursesMigrated()`, чтобы
  `LegacyCourseMigrator` не создал «Мой курс» после пропуска.
- Старые пользователи не видят онбординг повторно; их данные не меняются.

### 16.2 Календарь

- Экран снова использует `BotanicalBackground`, поэтому наследует фон темы и
  пользовательское изображение.
- Сетка остаётся на непрозрачной `Surface`-карточке.
- Номера дней используют `onSurface`; сегодняшний день — `primaryContainer`
  с обводкой.

### 16.3 Системные панели

- `statusBarColor` и `navigationBarColor` полностью прозрачные; отдельной
  цветной полосы нет.
- Светлые/тёмные иконки выбираются по яркости фона темы.
- Для навигационной панели отключено системное принудительное затемнение
  (`isNavigationBarContrastEnforced = false`), чтобы сохранить fullscreen.
- `PiluliApp` оборачивает `Scaffold` в `BotanicalBackground`, а вложенные
  `BotanicalBackground` на экранах становятся no-op через
  `LocalBackgroundPainted`. Поэтому фон рисуется один раз и идёт непрерывно
  под прозрачный статус-бар, без отдельной полосы и шва.
