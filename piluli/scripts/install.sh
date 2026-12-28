#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

ADB="${ADB:-$HOME/Android/Sdk/platform-tools/adb}"
APK="${1:-app/build/outputs/apk/github/debug/app-github-debug.apk}"
PACKAGE="${PACKAGE:-ru.piluli.app.beta.debug}"

if [[ ! -x "$ADB" ]]; then
  echo "adb не найден: $ADB"
  echo "Укажи путь: ADB=/path/to/adb $0"
  exit 1
fi

if [[ ! -f "$APK" ]]; then
  echo "APK не найден: $APK"
  echo "Сначала собери: ~/.local/bin/build-queue mise exec -- ./gradlew :app:assembleGithubDebug"
  exit 1
fi

if ! "$ADB" devices | awk 'NR>1 && $2=="device" {found=1} END{exit !found}'; then
  echo "Телефон не найден. Включи отладку по USB и разреши доступ."
  "$ADB" devices -l
  exit 1
fi

"$ADB" install -r "$APK"
"$ADB" shell monkey -p "$PACKAGE" -c android.intent.category.LAUNCHER 1 >/dev/null
echo "Готово: $PACKAGE установлено и запущено."
