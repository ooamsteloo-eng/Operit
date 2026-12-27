"""Compile and link the app's localized strings only, then inspect the Android resource table."""
import argparse
import json
from pathlib import Path
import re
import subprocess
import sys
import tempfile
from xml.etree import ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/main/res"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--aapt2", required=True, type=Path)
    parser.add_argument("--android-jar", required=True, type=Path)
    args = parser.parse_args()
    subprocess.run([sys.executable, str(Path(__file__).with_name("check_russian.py")), "--strict"], check=True)
    expected = set()
    with tempfile.TemporaryDirectory() as tmp:
        work = Path(tmp)
        manifest = work / "AndroidManifest.xml"
        manifest.write_text(
            '<manifest xmlns:android="http://schemas.android.com/apk/res/android" '
            'package="com.ai.assistance.operit"><uses-sdk android:minSdkVersion="26"/>'
            '<application android:localeConfig="@xml/locales_config"/></manifest>',
            encoding="utf8",
        )
        linked = work / "table.zip"
        for file in sorted((RES / "values-ru").glob("*.xml")):
            expected.update(node.attrib["name"] for node in ET.parse(file).findall("string"))
            for qualifier in ("values", "values-en", "values-ru"):
                subprocess.run([args.aapt2, "compile", RES / qualifier / file.name, "-o", work], check=True)
        subprocess.run([args.aapt2, "compile", RES / "xml/locales_config.xml", "-o", work], check=True)
        subprocess.run([args.aapt2, "link", "-I", args.android_jar, "--manifest", manifest,
                        "-o", linked, *sorted(work.glob("*.flat"))], check=True)
        dump = subprocess.check_output([args.aapt2, "dump", "resources", linked]).decode("utf8")

    entries = {}
    key = None
    for line in dump.splitlines():
        name = re.match(r"\s*resource 0x[0-9a-f]+ string/(\w+)", line)
        if name:
            key = name[1]
        if key and line.startswith('      (ru) "'):
            entries[key] = line.strip()[6:-1]
            key = None
    if entries.keys() != expected:
        raise ValueError(f"Compiled Russian resource mismatch: {sorted(expected ^ entries.keys())[:20]}")
    examples = {
        "nav_settings": "Настройки",
        "attributes_example": 'Например, id="example" class="test"',
        "conversation_media_image_link": '<link type="image" id="%1$s">Изображение</link>',
        "mnn_assistant": "Assistant: ",
        "ai_message_result_prefix": "[Результат: ",
        "comma_separator": ", ",
        "web_session_userscript_connects": "@connect",
    }
    for name, value in examples.items():
        if entries[name] != value:
            raise ValueError(f"Unexpected compiled text in {name}")
    if json.loads(entries["workflow_trigger_config_json_placeholder"]) != {"key": "value"}:
        raise ValueError("Missing quotes in workflow JSON")
    if json.loads(entries["speech_services_http_request_body_placeholder"]) != {"text": "{text}"}:
        raise ValueError("Invalid TTS JSON")
    print(f"AAPT2: {len(entries)} Russian strings linked, literal and JSON checks passed")


if __name__ == "__main__":
    main()
