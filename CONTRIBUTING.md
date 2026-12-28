# Contributing

Спасибо, что хочешь помочь проекту. Это небольшое Android-приложение, поэтому
главные правила простые: не ломать офлайн-приватность, не коммитить секреты и
проверять изменения на реальном устройстве.

## Требования

- JDK 21 (в репозитории есть `mise.toml`).
- Android SDK 36 с `platforms;android-36`, `build-tools;36.0.0`,
  `platform-tools`.
- Для проверки собранных вариантов используется Python 3.
- Gradle wrapper идёт в проекте, отдельно ставить Gradle не нужно.

```bash
mise install
cd piluli
```

`local.properties` с `sdk.dir=...` создаётся локально и не коммитится. Также
можно задать `ANDROID_HOME`.

## Сборка и проверки

```bash
cd piluli
~/.local/bin/build-queue mise exec -- ./gradlew :app:assembleRustoreDebug
~/.local/bin/build-queue ./scripts/check.sh
```

`scripts/check.sh` запускает unit-тесты, lint, debug и release. Для подписи release нужны
локальный `keystore.properties` и keystore. В CI проверяются неподписанные APK.

Ручной чек-лист: [docs/QA_CHECKLIST.md](docs/QA_CHECKLIST.md).

## Архитектура и стиль

- Kotlin, Jetpack Compose, Material 3, MVVM, Coroutines/Flow.
- В RuStore и общей части приложения никаких сетевых вызовов и разрешения `INTERNET`.
- Новые экраны — в `ui/`, данные — в `data/`, чистая логика — в `domain/`.
- Строки — в `res/values/strings.xml`; русский интерфейс.
- Для дат использовать `java.time`, но избегать длинных паттернов
  `DateTimeFormatter` (`EEEE`, `LLLL`): на Android 11 они падают. В проекте
  используются `TextStyle` и `getDisplayName`.
- Доступность: content descriptions, зоны нажатия 48dp, контраст, поддержка
  увеличенного шрифта.
- Тёмная и светлая темы должны оставаться рабочими.

## Коммиты и ветки

- Ветка по умолчанию — `main`.
- Коммиты в стиле Conventional Commits: `feat:`, `fix:`, `docs:`, `test:`,
  `chore:`, `refactor:`.
- Один коммит — одна логическая правка.
- Перед PR: `~/.local/bin/build-queue ./scripts/check.sh` и ручная проверка на телефоне.

## Секреты

Никогда не коммитить:

- `keystore.properties`;
- `*.jks` / `*.keystore`;
- `local.properties`;
- `dist/` и `*.apk`;
- `build/`, `.gradle/`, `.idea/`.

Они уже в `.gitignore`. Если секрет попал в историю — сразу отозвать ключ и
переписать историю.

## Медицинский дисклеймер

Приложение не даёт медицинских рекомендаций. В issues и документации не стоит
обещать медицинскую точность или замену инструкции к препарату. Пожалуйста,
уважай приватность: не прикладывай личные данные и реальные медицинские
назначения к публичным issues/PR.
