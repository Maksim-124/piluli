"""Check the two packaged release variants, including unsigned CI outputs."""
from pathlib import Path
from zipfile import ZipFile
import hashlib
import json
import os
import re
import subprocess

sdk = Path(os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT") or Path.home() / "Android/Sdk")
tools = sdk / "build-tools/36.0.0"
outputs = Path(__file__).resolve().parents[1] / "app/build/outputs/apk"


def check(variant):
    directory = outputs / variant / "release"
    meta = json.loads((directory / "output-metadata.json").read_text())
    element, = meta["elements"]
    apk = directory / element["outputFile"]
    manifest = subprocess.check_output(
        [tools / "aapt2", "dump", "xmltree", apk, "--file", "AndroidManifest.xml"], text=True
    )
    expected_package = {"rustore": "ru.piluli.app", "github": "ru.piluli.app.beta"}[variant]
    if meta["applicationId"] != expected_package or f'package="{expected_package}"' not in manifest:
        raise SystemExit(f"Unexpected package in {apk} (expected {expected_package})")
    if "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" in manifest:
        raise SystemExit(f"Unexpected battery exemption request in {apk}")
    for item in ("android.permission.INTERNET", "android.permission.REQUEST_INSTALL_PACKAGES",
                 "androidx.core.content.FileProvider"):
        if (item in manifest) != (variant == "github"):
            raise SystemExit(f"Unexpected manifest configuration for {item} in {apk}")
    with ZipFile(apk) as archive:
        dex = b"".join(archive.read(name) for name in archive.namelist() if name.endswith(".dex"))
        for marker in (b"ru/piluli/app/data/UpdateRepository", b"ru/piluli/app/ui/updates/UpdatesScreen",
                       b"ru/piluli/app/util/ApkInstaller", b"raw.githubusercontent.com/Maksim-124"):
            if (marker in dex) != (variant == "github"):
                raise SystemExit(f"Unexpected updater configuration for {marker} in {apk}")

    for marker in (b"/DiagnosticsScreenKt;", b"/DiagnosticsViewModel;"):
        if marker not in dex:
            raise SystemExit(f"Reminder diagnostics missing from {apk}: {marker.decode()}")
    certificate = None
    if not apk.name.endswith("-unsigned.apk"):
        report = subprocess.check_output([tools / "apksigner", "verify", "--print-certs", apk], text=True)
        certificate, = re.findall(r"certificate SHA-256 digest: ([0-9a-f]+)", report)
    print(apk.name, hashlib.sha256(apk.read_bytes()).hexdigest(), certificate or "unsigned")
    name = element["versionName"]
    suffix = {"rustore": " RuStore Альфа", "github": " Бета"}[variant]
    if not name.endswith(suffix):
        raise SystemExit(f"Unexpected version name for {variant}: {name} (expected suffix '{suffix}')")
    name = name[:-len(suffix)]
    return element["versionCode"], name, certificate


if __name__ == "__main__":
    if check("rustore") != check("github"):
        raise SystemExit("Distribution versions or signing certificates differ")
