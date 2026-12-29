# Статус сборки и проверки

Дата: 29 декабря 2026.

## Текущая бета: Мои Пилюли 1.5.2 Бета (сборка 18)

- Ветка: `futures`, тег `v1.5.2-beta`, Pre-release GitHub:
  <https://github.com/Maksim-124/piluli/releases/tag/v1.5.2-beta>.
- Package: `ru.piluli.app.beta`, versionCode **18**, versionName «1.5.2 Бета»,
  название в лаунчере «Мои Пилюли Бета».
- APK `piluli-1.5.2-beta.apk` — 12 928 718 байт, SHA-256
  `6d255f57275c54dbb89933612821ddff85bdc3497f89808e8a359272fd3faffa`.
- `update.json` в ветке `futures`: versionCode 18, versionName «1.5.2 Бета».
- **94 unit-теста** в каждом варианте, 0 падений; `lintGithubDebug` и
  `lintRustoreDebug` — 0 ошибок, 0 предупреждений; release-сборки обоих
  вариантов и `check-distribution.py` прошли.
- [Что нового](RELEASE_NOTES_v1.5.2_beta.md).

## Предыдущая бета: Мои Пилюли 1.5.1 Бета (сборка 17)

- Ветка: `futures`, тег `v1.5.1-beta`, Pre-release GitHub:
  <https://github.com/Maksim-124/piluli/releases/tag/v1.5.1-beta>.
- Package: `ru.piluli.app.beta`, versionCode **17**, versionName «1.5.1 Бета».
- APK `piluli-1.5.1-beta.apk` — 12 929 634 байта, SHA-256
  `b8b376ecc16153ab7ef7d5fd4266f6367fa2b41fcbda2774a983997f5332b00b`.
- 89 unit-тестов в каждом варианте, lint 0/0.
- [Что нового](RELEASE_NOTES_v1.5.1_beta.md).

## Предыдущая бета: Мои Пилюли 1.5.0 Бета (сборка 16)

- Ветка: `futures`, тег `v1.5.0-beta.1`, Pre-release GitHub:
  <https://github.com/Maksim-124/piluli/releases/tag/v1.5.0-beta.1>.
- Package: `ru.piluli.app.beta`, versionCode **16**, versionName «1.5.0 Бета».
- APK `piluli-1.5.0-beta.apk` — 12 906 898 байт, SHA-256
  `968e39e27bea509448c297c90a6c9e9cace42cdfd93386b4bc6b00b638012250`.
- 89 unit-тестов в каждом варианте, lint 0/0.
- [Что нового](RELEASE_NOTES_v1.5.0_beta.md).

## Стабильный релиз: Мои Пилюли 1.5.0 RuStore Альфа (16)

Версия опубликована в RuStore в режиме альфа-тестирования 28 декабря 2026.
[Результаты проверки и оставшиеся шаги](rustore/QA.md) · [Материалы RuStore](rustore/LISTING.md) · [Что нового](RELEASE_NOTES_v1.5.0.md).

- Package: `ru.piluli.app`, versionCode **16**.
- versionName: «1.5.0 RuStore Альфа» для RuStore, «1.5.0» для GitHub.
- **87 unit-тестов** в каждом варианте, 0 падений.
- `lintGithubDebug` и `lintRustoreDebug` — **0 ошибок**, 0 предупреждений (No issues found).
- Подписанные APK:
  - `app-rustore-release.apk` — 12 783 726 байт, SHA-256
    `0d5a827bf80c162fa39ce8f9c356fe3b8250467edf15402a1b56c10299b051e9`;
  - `app-github-release.apk` — 12 834 782 байта, SHA-256
    `50a4268feed65556f01ce9d96247bc1418a94f8e806d3ce2de34344ddd77cd33`.
- Сборка обоих вариантов в debug, debugAndroidTest и release прошла через
  build-queue; в CI включена проверка вариантов, она прошла локально.
- Репозиторий опубликован: <https://github.com/Maksim-124/piluli> (публичный).
- GitHub Release: <https://github.com/Maksim-124/piluli/releases/tag/v1.5.0>.
- Старый репозиторий `piluli-updates` удалён; для бета-сборок заводится ветка
  `futures` со встроенным загрузчиком обновлений.

## Предыдущий релиз 1.4.7a

- Ветка: `main`, теги `v1.4.7a-build.14` и `v1.4.7a`.
- Package: `ru.piluli.app`, versionCode **14**, versionName **1.4.7a**.
- Release 1.4.7a опубликован 28 декабря 2026:
  [piluli-updates v1.4.7a](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.7a).
- Публичный манифест:
  [update.json](https://raw.githubusercontent.com/Maksim-124/piluli-updates/main/update.json).
- Debug: `ru.piluli.app.debug`, versionName `1.4.7a-debug`.
- `:app:testDebugUnitTest` — **83 теста**, 0 падений.
- `:app:lintDebug` — **0 ошибок**, 0 предупреждений (No issues found).
- `:app:assembleDebug` и `:app:assembleRelease` — успешно; APK подписан
  ключом `CN=Piluli`.
- `:app:assembleDebugAndroidTest` — успешно.
- SHA-256 release APK:
  `a2bc208fab24ffb1a0075002a22ed959abb97e481592710a5e0ae84a396916d6`.
- Размер: **12 852 822 байта**.

## v1.4.7a: что вошло

- Ползунок размытия своего фонового изображения 0–100% в редакторе тем,
  живой предпросмотр, сохранение в теме.
- Размытие — кроссплатформенный чистый Kotlin box blur по `Bitmap`, без
  RenderScript и новых зависимостей (работает на Android 11 / API 30).
- Старые темы без поля `backgroundBlur` читаются как 0%; встроенный
  фото-фон «Лаванды» не меняется.
- Убраны переключатель «Фото-фон „Лаванда“» из редактора тем и поле
  `photoBackground`; старые темы с этим ключом читаются без ошибок (ключ
  игнорируется), встроенный фото-фон «Лаванды» остаётся, своё изображение
  его заменяет.

## Проверено (1.4.7a)

- 83 unit-теста, `lintDebug` без ошибок и предупреждений; debug, release и
  androidTest сборки успешны, release APK подписан ключом `CN=Piluli`,
  versionName 1.4.7a, versionCode 14.
- На POCO C40 (Android 11) проверены:
  - ползунок «Размытие фона» появляется после выбора своего изображения;
  - живой предпросмотр при 0%, 50% и 97%;
  - сохранение темы с размытием 50–60%, применение фона на экранах
    приложения;
  - сохранение темы и размытия после force-stop и перезапуска;
  - старая тема с `photoBackground` в JSON грузится без ошибок;
  - в редакторе тем нет строки «Фото-фон „Лаванда“»;
  - у темы «Лаванда» встроенный фото-фон остался.

## Предыдущий релиз 1.4.6

- Ветка: `main`, теги `v1.4.6-build.13` и `v1.4.6`.
- Package: `ru.piluli.app`, versionCode **13**, versionName **1.4.6**.
- Release 1.4.6 опубликован 28 декабря 2026:
  [piluli-updates v1.4.6](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.6).
- Публичный манифест:
  [update.json](https://raw.githubusercontent.com/Maksim-124/piluli-updates/main/update.json).
- Debug: `ru.piluli.app.debug`, versionName `1.4.6-debug`.
- `:app:testDebugUnitTest` — **73 теста**, 0 падений.
- `:app:lintDebug` — **0 ошибок**, 0 предупреждений (No issues found).
- `:app:assembleDebug` и `:app:assembleRelease` — успешно; APK подписан
  ключом `CN=Piluli`.
- `:app:assembleDebugAndroidTest` — успешно.
- SHA-256 release APK:
  `bb197a07e3b42377ead8b92ebd457d8829f4d84c12cd32e6c71bbe7f0d9d0a63`.
- Размер: **12 852 782 байта**.
- Room schema v6 сгенерирован:
  `piluli/app/schemas/ru.piluli.app.data.local.AppDatabase/6.json`.

## v1.4.6: что вошло

- Индикаторы ●/○ под датами полного и компактного календаря, раздельно по
  дозам, «+N» при >8, задачи отдельными маркерами.
- Мини-календарь — только текущие и будущие неархивированные курсы; большой
  календарь — все курсы, включая завершённые и архивные, с историей.
- Просмотр архива и отметки архивных курсов не реактивируют напоминания
  (`Course.shouldScheduleReminders`).
- Исправлена автоматическая отметка дозы после полуночи; массовая отметка
  прошлых дней — только до даты добавления курса (`createdEpochDay`).
- Миграция БД v5→v6 сохраняет историю существующих курсов.
- Онбординг без плашки «28 дней» и без «из 28» в текстах.
- Исправлена вёрстка степпера «Сколько приёмов в день» в редакторе курса:
  кнопки «−/+» и счётчик помещаются на экране 360dp.

## Проверено (1.4.6)

- 73 unit-теста, `lintDebug` без ошибок и предупреждений; debug, release и
  androidTest сборки успешны, release APK подписан ключом `CN=Piluli`.
- На POCO C40 (Android 11) проверены:
  - миграция БД v5→v6 с сохранением курса и истории приёмов;
  - индикаторы ●/○ обновляются при отметке и отмене дозы;
  - переходы месяцев, мини-календарь скрывает архивный курс, большой
    календарь показывает архивный курс с историей;
  - просмотр архива не реактивирует будильники (6→6); явное «Вернуть из
    архива» возвращает курс и планирует напоминания (6→7);
  - force-stop и перезапуск сохраняют данные;
  - исправленная вёрстка степпера доз: создание курса с 2 дозами, частичный
    приём ●○, кнопки и счётчик в карточке на ширине 360dp;
  - онбординг на чистом debug-профиле: нет плашки «28 дней» и «из 28»
    (очищался только `ru.piluli.app.debug` с разрешения владельца).

## Предыдущий релиз 1.4.5

- Ветка: `main`, теги `v1.4.5-build.12` и `v1.4.5`.
- Package: `ru.piluli.app`, versionCode **12**, versionName **1.4.5**.
- Release 1.4.5 опубликован 11 декабря 2026:
  [piluli-updates v1.4.5](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.5).
- Публичный манифест:
  [update.json](https://raw.githubusercontent.com/Maksim-124/piluli-updates/main/update.json).
- Debug: `ru.piluli.app.debug`, versionName `1.4.5-debug`.
- `:app:testDebugUnitTest` — **42 теста**, 0 падений.
- `:app:lintDebug` — **0 ошибок**, 77 предупреждений.
- `:app:assembleDebug` и `:app:assembleRelease` — успешно; APK подписан
  ключом `CN=Piluli`.
- SHA-256 release APK:
  `91ccc2be5d4e4290b308278f2ea210baff758a2cf0e6c26e6317ba4fecd1a196`.
- Размер: **12 811 590 байт**.

## v1.4.5: что исправлено

- Уведомление задачи больше не завершает задачу: кнопка «Готово» заменена на
  «Закрыть», вторая кнопка — «Напомнить позже».
- «Закрыть» скрывает только текущее уведомление; задача остаётся активной,
  остальные напоминания продолжают работать.
- Завершение задачи — только вручную в списке или календаре.
- Уведомления, созданные до обновления, при нажатии «Готово» также только
  закрываются.

## Проверено (1.4.5)

- 42 unit-теста, `lintDebug` без ошибок.
- Debug и release сборки успешны, release APK подписан.
- Сценарий уведомления на устройстве — после установки обновления
  (ADB не используется, пока телефон занят другим агентом).

## Предыдущий релиз 1.4.4

- Ветка: `main`, теги `v1.4.4-build.11` и `v1.4.4`.
- Package: `ru.piluli.app`, versionCode **11**, versionName **1.4.4**.
- Release 1.4.4 опубликован 7 декабря 2026:
  [piluli-updates v1.4.4](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.4).
- Публичный манифест:
  [update.json](https://raw.githubusercontent.com/Maksim-124/piluli-updates/main/update.json).
- Debug: `ru.piluli.app.debug`, versionName `1.4.4-debug`.
- `:app:testDebugUnitTest` — **42 теста**, 0 падений.
- `:app:lintDebug` — **0 ошибок**, 68 предупреждений.
- `:app:assembleRelease` — успешно, установлено на POCO.
- SHA-256 release APK:
  `dc65b20de4de417c230ff77a8fd8d89c4e7882db419e5ae955702e28af00d2ac`.
- Размер: **12 811 510 байт**.

## v1.4.4: что исправлено

- Карточка календаря снова наследует общую прозрачность карточек из темы
  (40–100%), а не остаётся непрозрачной поверх фото-фона.
- Карточка приведена к общему стилю `SectionCard`: радиус 28dp и обводка как
  у остальных секционных карточек.
- Номера дней увеличены, получили более плотное начертание и мягкий ореол
  цвета карточки для читаемости на фото-фоне.

## Проверено на POCO C40 (Android 11)

- Календарь в светлой и тёмной теме при прозрачности 41%, 84% и 100%.
- Цифры дней читаются на фото-фоне; нижний лист дня, свайп месяцев и
  «Сегодня» работают.
- Данные и темы при обновлении сохраняются.

## Предыдущий релиз 1.4.3

- Ветка: `main`, теги `v1.4.3-build.10` и `v1.4.3`.
- Package: `ru.piluli.app`, versionCode **10**, versionName **1.4.3**.
- Release 1.4.3 опубликован 6 декабря 2026:
  [piluli-updates v1.4.3](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.3).
- Публичный манифест:
  [update.json](https://raw.githubusercontent.com/Maksim-124/piluli-updates/main/update.json).
- Debug: `ru.piluli.app.debug`, versionName `1.4.3-debug`.
- `:app:testDebugUnitTest` — **42 теста**, 0 падений.
- `:app:lintDebug` — **0 ошибок**, 68 предупреждений.
- `:app:assembleRelease` — успешно, установлено на POCO.
- SHA-256 release APK:
  `de122dda4cc774b7ba3758be798dc3aa07ca9ecd334e453dc03428a7f98dd5e4`.
- Размер: **12 811 510 байт**.

## v1.4.3: что исправлено

- В онбординге можно пропустить создание первого курса.
- После пропуска создаётся пустой список курсов, курс добавляется позже.
- Календарь снова наследует фон темы/пользовательское фото.
- Сетка календаря остаётся на непрозрачной карточке с контрастными цифрами.
- Верхняя системная панель полностью прозрачная: только значки поверх
  контента/фото, без отдельной цветной полосы.
- Фон темы/фото рисуется один раз на уровне приложения и идёт непрерывно
  под прозрачный статус-бар, без отдельной полосы и шва.

## Проверено на POCO C40 (Android 11)

- Календарь с фото-фоном «Лаванды» и непрозрачной карточкой; цифры отчётливые.
- Статус-бар прозрачный, фото идёт непрерывно под ним, отдельной полосы/шва нет.
- Онбординг с пропуском проверен по коду; для чистого запуска нужен новый
  профиль/устройство.

## Предыдущий релиз 1.4.2

- Ветка: `main`, теги `v1.4.2-build.9` и `v1.4.2`.
- Package: `ru.piluli.app`, versionCode **9**, versionName **1.4.2**.
- Release 1.4.2 опубликован 6 декабря 2026:
  [piluli-updates v1.4.2](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.2).
- Публичный манифест:
  [update.json](https://raw.githubusercontent.com/Maksim-124/piluli-updates/main/update.json).
- Debug: `ru.piluli.app.debug`, versionName `1.4.2-debug`.
- `:app:testDebugUnitTest` — **42 теста**, 0 падений.
- `:app:lintDebug` — **0 ошибок**, 68 предупреждений.
- `:app:assembleRelease` — успешно, установлено на POCO.
- SHA-256 release APK:
  `eabf21475aceb86d8acfa90f52714fb695b76c735032594e2b050ccd5b38e1be`.
- Размер: **12 811 062 байта**.

## v1.4.2: что исправлено

- Календарь на третьей вкладке использует отдельный непрозрачный фон и
  карточку сетки.
- Номера дней — контрастный `onSurface`.
- Сегодняшний день — `primaryContainer` с обводкой.
- Общий фото-фон и пользовательское изображение больше не влияют на
  читаемость календаря.

## Проверено на POCO C40 (Android 11)

- Цифры календаря отчётливо видны на светлом фоне.
- Карточка сетки непрозрачная, сегодняшний день выделен.
- Свайп месяцев, стрелки и нижний лист работают.

## Предыдущий релиз 1.4.1

- Ветка: `main`, теги `v1.4.1-build.8` и `v1.4.1`.
- Package: `ru.piluli.app`, versionCode **8**, versionName **1.4.1**.
- Release 1.4.1 опубликован 5 декабря 2026:
  [piluli-updates v1.4.1](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.1).
- Публичный манифест:
  [update.json](https://raw.githubusercontent.com/Maksim-124/piluli-updates/main/update.json).
- Debug: `ru.piluli.app.debug`, versionName `1.4.1-debug`.
- `:app:testDebugUnitTest` — **42 теста**, 0 падений.
- `:app:lintDebug` — **0 ошибок**, 68 предупреждений.
- `:app:assembleRelease` — успешно, установлено на POCO.
- SHA-256 release APK:
  `67aa63fbf094bceda5bd7308716f0086f0383a95015000097ee99e11b13d905a`.
- Размер: **12 811 062 байта**.

## v1.4.1: что исправлено

- Отметка дозы в приложении отменяет все повторы и уведомление.
- Сработавший после отметки повтор подавляется.
- При запуске/обновлении очищаются старые будильники 1.2.0.
- Настройки больше не создают старые ежедневные напоминания.

## Проверено на POCO C40 (Android 11)

- В 21:00 пришло уведомление Vitamin D.
- После отметки в приложении уведомление исчезло.
- Alarm на 21:15 не появился, следующие будильники — 6 декабря.
- Старых `ReminderReceiver`-будильников 1.2.0 в `dumpsys alarm` нет.
- Тестовая отметка снята, данные восстановлены.

## Предыдущий релиз 1.4.0

- Ветка: `main`, теги `v1.4.0-build.7` и `v1.4.0`.
- Package: `ru.piluli.app`, versionCode **7**, versionName **1.4.0**.
- Release 1.4.0 опубликован 5 декабря 2026:
  [piluli-updates v1.4.0](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.0).
- Публичный манифест:
  [update.json](https://raw.githubusercontent.com/Maksim-124/piluli-updates/main/update.json).
- Debug: `ru.piluli.app.debug`, versionName `1.4.0-debug`.
- `:app:testDebugUnitTest` — **42 теста**, 0 падений.
- `:app:lintDebug` — **0 ошибок**, 68 предупреждений.
- `:app:assembleRelease` — успешно, установлено на POCO.
- SHA-256 release APK:
  `f8e471d5b92d569e27673ff13e6312d4f73cba9b04f0c1691453a29903ff75d8`.
- Размер: **12 811 062 байта**.

## v1.4: что вошло

- Новый цветовой пикер: насыщенность/яркость, оттенок, HEX/RGB, основная
  палитра, дополнительные цвета и сохранение своих цветов.
- Компактный календарь показывает принятые дни в прошлом и сегодня, но не
  рисует будущие запланированные дни.
- Напоминания задач стали произвольными: своя дата и время у каждого,
  количество не ограничено; каскад «за дни / за часы / в момент» убран.
- Room schema v5: таблица `task_reminder`; миграция 4→5 проверена на POCO.

## Проверено на POCO C40 (Android 11)

- Миграция старых задач: «за день» и «за час» превратились в отдельные
  абсолютные напоминания.
- Добавление напоминания с датой 6 декабря, планирование alarm-clock и
  удаление старого напоминания.
- Новый цветовой пикер, выбор цвета, сохранение в набор.
- Компактный календарь: 1–5 декабря отмечены, будущие дни без точек.

## Предыдущий релиз 1.3.0

- Ветка: `main`, теги `v1.3.0-build.6` и `v1.3.0`.
- Package: `ru.piluli.app`, versionCode **6**, versionName **1.3.0**.
- Release 1.3.0 опубликован 5 декабря 2026:
  [piluli-updates v1.3.0](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.3.0).
- Публичный манифест:
  [update.json](https://raw.githubusercontent.com/Maksim-124/piluli-updates/main/update.json).
- Debug: `ru.piluli.app.debug`, versionName `1.3.0-debug`.
- `:app:testDebugUnitTest` — **41 тест**, 0 падений.
- `:app:lintDebug` — **0 ошибок**, 66 предупреждений.
- `:app:assembleRelease` — успешно, установлено на POCO.
- SHA-256 release APK:
  `90a8184cc7f5a41bea92e93920c2c71a01bc855648f25da722000c0ed415526f`.
- Размер: **12 778 294 байта**.

## v1.3: что вошло

- Несколько курсов с разными датами, длительностью, расписаниями, цветами,
  несколькими дозами в день, досрочным завершением и архивом.
- Задачи-напоминания с каскадом «за дни / за часы / в момент», подтверждением
  выполнения и архивом.
- Новый календарь с точками курсов и задач, `+N`, нижним листом и компактным
  свайп-календарём на главном экране.
- Одна главная карточка «Таблетка ждёт» с кольцами всех курсов, легендой и
  выбором дозы.
- Тема «Лаванда» со светлой/тёмной версией, фото-фоном и полупрозрачными
  карточками.
- Редактор тем: семь цветовых ролей, отдельные светлая/тёмная палитры,
  изменение предустановленных тем, свои темы, сброс и удаление.
- Собственное фоновое изображение с уменьшением до 1920 px и сохранением
  внутри приложения.
- Прозрачность карточек от 40% до 100% с живым предпросмотром.
- Room schema v4; старые данные мигрируют в «Мой курс».

## Проверено на POCO C40 (Android 11)

- Два курса и две дозы, кольца и выбор дозы.
- Задачи и календарь.
- «Лаванда», фото-фон, прозрачные карточки.
- Изменение «Лаванды», сохранение, пометка «изменена», сброс к исходной.
- Создание, переименование и удаление своей темы.
- Выбор своего фона (лес), предпросмотр, сохранение и удаление при сбросе.
- Прозрачность карточек 41% и возврат к 84%.
- Живое изменение прозрачности в редакторе без сохранения.
- Возврат к предустановленной «Лаванде» после тестов.

## Предыдущий релиз 1.2.0

- Ветка: `main`, тег исходников сборки 5 — `v1.2.0-build.5`.
- Package: `ru.piluli.app`, versionCode **5**, versionName **1.2.0**.
- Release 1.2.0 опубликован 3 декабря 2026:
  [piluli-updates v1.2.0](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.2.0).
- Публичный манифест:
  [update.json](https://raw.githubusercontent.com/Maksim-124/piluli-updates/main/update.json).
- Debug: `ru.piluli.app.debug`, versionName `1.2.0-debug`.

## Сборка v1.2.0

- `:app:assembleDebug` — успешно.
- `:app:testDebugUnitTest` — **32 теста**, 0 падений (на момент релиза).
- `:app:lintDebug` — 0 ошибок, 55 предупреждений (на момент релиза).
- `:app:assembleRelease` — успешно, APK подписан локальным ключом.
- minSdk 26, targetSdk 35, compileSdk 35.
- Release подпись: APK Signature Scheme v2, сертификат `CN=Piluli`.
- SHA-256 release APK:
  `70ccf96896c68fab46fd4aa285dab54266b0c2ed871a8b1e3108492a552d0f34`
  (12 354 992 байта).

Манифест release содержит `INTERNET`, `REQUEST_INSTALL_PACKAGES` и
`FileProvider` — только для ручной проверки и установки обновлений. Фоновых
сетевых запросов, аналитики и рекламы нет.

## v1.2: прошлые дни курса

- Если дата начала курса в прошлом, все дни от неё до вчерашнего считаются
  принятыми по умолчанию. Сегодня остаётся «ждёт отметки».
- Ручное снятие сохраняется в таблице `intake_skip` (Room v3) и после
  перезапуска остаётся пропуском.
- Повторная отметка удаляет исключение и создаёт явную отметку.
- Сброс истории создаёт пропуски на прошлые дни, чтобы они не стали снова
  «принятыми по умолчанию».
- Проверено на POCO: старт 28 ноября → 5 прошлых дней приняты, 28 ноября
  снято → «Нет отметки», возвращено → «Отмечено задним числом».

## v1.2: анимация календаря

- Добавлены режимы **«Авто / Страницы / Лёгкая»** в «Оформлении».
- «Авто» выбирает лёгкий свайп при объёме памяти меньше 4 ГБ.
- В диагностике показывается системный масштаб анимаций.
- Замеры `gfxinfo` на POCO C40 (Android 11, 720×1650, 60 Гц, 3.8 ГБ),
  одинаковые свайпы 800 мс:
  - лёгкая анимация — **9 janky из 245 кадров (3,7%)**;
  - `HorizontalPager` — **45 из 356 (12,6%)**.
- Масштаб анимаций системы — 1.0×. Battery Saver выключен
  (`settings get global low_power` = 0); `dumpsys power` на MIUI показывает
  ложный флаг «Battery Saver is currently: ON».
- При быстрых fling-жестах pager на POCO доходит до ~42%, поэтому AUTO на
  этом устройстве выбирает лёгкий режим.

## v1.2: обновления

- Экран **Настройки → Обновления**: текущая версия, ручная проверка,
  доступная версия и заметки, размер, прогресс, установка.
- Проверка выполняется только по кнопке. Приложение читает публичный
  `update.json`, скачивает APK по HTTPS, проверяет SHA-256, отдаёт файл через
  `FileProvider` системному установщику.
- Полный цикл проверен на POCO C40 через staging-манифест и `adb reverse`:
  `1.2.0-debug → 1.2.1-debug`. Данные и настройки сохранились.
- Проверен отказ при неверной SHA-256: приложение показало
  «SHA-256 не совпадает», файл удалён, установщик не запущен.
- Разрешение «Установка неизвестных приложений» выдано debug-приложению;
  системный установщик MIUI проверил APK и обновил приложение.
- После публикации release-сборка 1.2.0 на POCO прочитала боевой
  `update.json` и показала «Установлена последняя версия».
- Build 5: `ReminderScheduler` переведён на `setAlarmClock`; это должно
  разбудить Honor даже на заблокированном экране. Проверка на Honor — за
  владельцем; на POCO во время сборки проверить не удалось (телефон был
  отключён).

## Проверено на тестовом телефоне

Устройство: POCO C40 (220333QPG), Android 11 (MIUI), 720×1650.

- Обновление **1.0.0 → 1.1.0** поверх установленной release-сборки.
- Миграция Room 1→2 и 2→3, сохранение отметок и настроек.
- Онбординг, главный экран, календарь, настройки.
- **Свайп календаря**: месяцы листаются пальцем, стрелки и «Сегодня»
  синхронизированы.
- **Темы**: «Шалфей» и «Бургунди», светлая/тёмная/системная; выбор
  сохраняется, логотип и карточки перекрашиваются.
- **Диагностика**: статусы, журнал, тест через 1 минуту.
  Журнал показал `Тест запланирован → Будильник сработал → Уведомление
  показано → Закрыто`.
- **Прошлые дни курса**: приняты по умолчанию, снимаются и возвращаются
  вручную; миграция 2→3 сохранила данные.
- **Точный daily-будильник** перепланируется на 20:05.
- **Обновления**: staging-цикл и отказ по SHA-256 (см. выше).
- **Honor/MagicOS**: лог показал, что `setExactAndAllowWhileIdle` доставлялся
  после разблокировки; build 5 переводит напоминания на `setAlarmClock`.
- Ранее проверены: нативное уведомление на заблокированном экране,
  «Выпила», повторы, перезагрузка с автозапуском.

Крашей и ANR нет. Случайная тестовая отметка, появившаяся во время замеров,
удалена; данные курса восстановлены (4 отметки, день 5).

## Ещё не проверено

- **Honor / MagicOS 10**: установка, runtime-разрешения Android 13+,
  exact alarm Android 12+, задержка будильника на заблокированном экране,
  автозапуск MagicOS.
- Кнопка «Через 15 мин» в уведомлении (код общий с автоматическими повторами;
  повторы планируются корректно).
- Крупный системный шрифт на экранах 1.4 и в редакторе тем.
- Тёмная версия пользовательской темы, созданной с нуля.
- Редактор тем и цветовой пикер на маленьком экране с крупным шрифтом.
- Своё фоновое изображение в тёмной теме и на очень светлом фото.
- Фактическое срабатывание напоминания задачи на заблокированном экране после
  1.4; планирование alarm-clock проверено через `dumpsys alarm`.
- Полный цикл обновления с версии 1.2.0 (build 3) на build 4 через боевой
  `update.json` — проверит владелец на втором телефоне; на POCO проверен
  staging-цикл и миграция.

## Артефакты

- `piluli/app/build/outputs/apk/rustore/release/app-rustore-release.apk` — APK
  **1.5.0 RuStore Альфа** (build 16), 12 783 726 байт, SHA-256
  `0d5a827bf80c162fa39ce8f9c356fe3b8250467edf15402a1b56c10299b051e9`;
  опубликован в RuStore (альфа).
- `piluli/app/build/outputs/apk/github/release/app-github-release.apk` — APK
  **1.5.0** (build 16), 12 834 782 байта, SHA-256
  `50a4268feed65556f01ce9d96247bc1418a94f8e806d3ce2de34344ddd77cd33`.
- `piluli/app/build/outputs/apk/release/app-release.apk` — release-сборка
  **1.4.7a** (build 14), опубликована в
  [piluli-updates v1.4.7a](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.7a).
- `dist/piluli-1.4.7a.apk` — APK сборки 14, опубликован.
- `update.json` — публичный манифест обновлений (versionCode 14, 1.4.7a).
- `piluli/app/build/outputs/apk/release/app-release.apk` — release-сборка
  **1.4.6** (build 13), опубликована в
  [piluli-updates v1.4.6](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.6).
- `dist/piluli-1.4.6.apk` — APK сборки 13, опубликован.
- `update.json` — публичный манифест обновлений (versionCode 13, 1.4.6).
- `piluli/app/build/outputs/apk/release/app-release.apk` версии 1.4.5
  (build 12) опубликована в
  [piluli-updates v1.4.5](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.5).
- `dist/piluli-1.4.5.apk` — APK сборки 12, опубликован.
- `piluli/app/build/outputs/apk/release/app-release.apk` версии 1.4.4
  (build 11) опубликована в
  [piluli-updates v1.4.4](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.4).
- `dist/piluli-1.4.4.apk` — APK сборки 11, опубликован.
- `piluli/app/build/outputs/apk/release/app-release.apk` версии 1.4.3
  (build 10) опубликована в
  [piluli-updates v1.4.3](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.3).
- `dist/piluli-1.4.3.apk` — предыдущий APK сборки 10.
- `piluli/app/build/outputs/apk/release/app-release.apk` версии 1.4.2
  (build 9) опубликована в
  [piluli-updates v1.4.2](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.2).
- `dist/piluli-1.4.2.apk` — APK сборки 9, опубликован.
- `piluli/app/build/outputs/apk/release/app-release.apk` версии 1.4.1
  (build 8) опубликована в
  [piluli-updates v1.4.1](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.1).
- `dist/piluli-1.4.1.apk` — предыдущий APK сборки 8.
- `piluli/app/build/outputs/apk/release/app-release.apk` версии 1.4.0
  (build 7) опубликована в
  [piluli-updates v1.4.0](https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.0).
- `dist/piluli-1.4.0.apk` — предыдущий APK сборки 7.
- `dist/piluli-1.3.0.apk` — предыдущий APK сборки 6.
- `dist/piluli-1.2.0.apk` — предыдущий APK сборки 5.
- `dist/piluli-1.1.0.apk` — подписанный release v1.1.0.
- `dist/piluli-1.0.0.apk` — предыдущий release.
- `dist/piluli-1.1.0-debug.apk` — debug.
- `dist/SHA256SUMS.txt` — контрольные суммы.
- GitHub Release v1.5.0: <https://github.com/Maksim-124/piluli/releases/tag/v1.5.0>
  (`piluli-1.5.0.apk`, 12 783 726 байт, SHA-256
  `0d5a827bf80c162fa39ce8f9c356fe3b8250467edf15402a1b56c10299b051e9`).
- GitHub Release v1.4.7a: `https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.7a`.
- GitHub Release v1.4.6: `https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.6`.
- GitHub Release v1.4.5: `https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.5`.
- GitHub Release v1.4.4: `https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.4`.
- GitHub Release v1.4.3: `https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.3`.
- GitHub Release v1.4.2: `https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.2`.
- GitHub Release v1.4.1: `https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.1`.
- GitHub Release v1.4.0: `https://github.com/Maksim-124/piluli-updates/releases/tag/v1.4.0`.
- GitHub Release v1.3.0: `https://github.com/Maksim-124/piluli-updates/releases/tag/v1.3.0`.
- GitHub Release v1.2.0: `https://github.com/Maksim-124/piluli-updates/releases/tag/v1.2.0`.

## Известные ограничения

- Приложение не может физически проверить факт приёма; оно фиксирует
  подтверждение и показывает пропуски.
- Звук зависит от режима телефона, DND и настроек канала.
- После перезагрузки OEM-прошивки (MIUI, MagicOS) могут не запускать
  `BOOT_COMPLETED` без разрешения автозапуска. Инструкция для Honor —
  в QA_CHECKLIST.
- Force-stop отменяет будильники до следующего запуска — ограничение Android.
- Тихая установка обновления невозможна: системный установщик требует
  подтверждение и проверяет подпись APK.
- R8/minify выключен; release APK ~12 МБ.
