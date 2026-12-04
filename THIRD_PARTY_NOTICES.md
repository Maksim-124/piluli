# Third-party notices

Проект использует следующие открытые компоненты. Полные тексты лицензий —
в каталоге [`licenses/`](licenses/).

## Шрифты

- **Lora** — SIL Open Font License 1.1.
  Источник: <https://github.com/google/fonts/tree/main/ofl/lora>
- **Manrope** — SIL Open Font License 1.1.
  Источник: <https://github.com/google/fonts/tree/main/ofl/manrope>

Шрифты включены в APK как ресурсы. Тексты лицензий:
[`licenses/Lora-OFL.txt`](licenses/Lora-OFL.txt) и
[`licenses/Manrope-OFL.txt`](licenses/Manrope-OFL.txt).

## Фотографии

- **Lavender field** — Annie Spratt, Unsplash. Посвящено общественному
  достоянию (CC0 1.0), источник:
  <https://commons.wikimedia.org/wiki/File:Lavender_field_(Unsplash).jpg>.
  Для темы «Лаванда» изображение обрезано, уменьшено и размыто.

## AndroidX и Jetpack

- AndroidX Core, Activity Compose, Lifecycle, Navigation Compose
- Jetpack Compose, Material 3, Material Icons
- Room, DataStore

Лицензия: Apache License 2.0.
<https://www.apache.org/licenses/LICENSE-2.0>

## Kotlin и Gradle

- Kotlin, Kotlin Coroutines — Apache License 2.0.
- Gradle, Android Gradle Plugin — Apache License 2.0.
- KSP — Apache License 2.0.

Текст Apache 2.0: [`licenses/Apache-2.0.txt`](licenses/Apache-2.0.txt).

## Иконки

- Material Icons (AndroidX) — Apache License 2.0.
- Иконка приложения и ботанические мотивы — оригинальные ассеты проекта,
  распространяются вместе с кодом по MIT, если не указано иное.

## Примечание

Список отражает основные зависимости. Полный список артефактов и их лицензий
можно получить командой:

```bash
cd piluli
./gradlew :app:dependencies
```
