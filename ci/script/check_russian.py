"""Audit Russian resources from the repository root. Use --strict for release builds."""
import argparse
from collections import Counter
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2] / 'app/src/main'
TOKEN = re.compile(r'%(?:\d+\$)?[-+# 0,(<]*\d*(?:\.\d+)?[a-zA-Z%]|\{[\w.]+\}|\\[nrt]')
CYR = re.compile('[А-Яа-яЁё]')
HAN = re.compile('[一-鿿]')


def strings(locale):
    root = ET.parse(ROOT / 'res' / ('values' + locale) / 'strings.xml')
    result = {}
    for element in root.findall('string'):
        key = element.attrib['name']
        if key in result:
            raise ValueError(f'Duplicate key {key}')
        result[key] = ''.join(element.itertext())
    return result, root


def main():
    sys.stdout.reconfigure(encoding='utf-8')
    parser = argparse.ArgumentParser()
    parser.add_argument('--strict', action='store_true')
    parser.add_argument('--missing', action='store_true')
    parser.add_argument('--scan-ui', action='store_true')
    args = parser.parse_args()
    source, base = strings('')
    english, _ = strings('-en')
    ru, localized = strings('-ru')
    missing = source.keys() - ru.keys()
    errors = []
    for key, value in ru.items():
        if key not in source or not value.strip() or HAN.search(value):
            errors.append(key)
        elif Counter(TOKEN.findall(value)) != Counter(TOKEN.findall(source[key])):
            errors.append(key)
        elif value not in {'Operit AI', 'CSV'} and (
                value == english.get(key) or not CYR.search(value)):
            errors.append(key)
    for group in base.findall('plurals'):
        key = group.attrib['name']
        expected = Counter(TOKEN.findall(group.findtext("item[@quantity='other']", '')))
        items = localized.findall(f"plurals[@name='{key}']/item")
        if {item.get('quantity') for item in items} != {'one', 'few', 'many', 'other'}:
            errors.append(key)
        elif any(Counter(TOKEN.findall(i.text or '')) != expected for i in items):
            errors.append(key)
    if args.missing:
        print('\n'.join(sorted(missing)))
    if args.scan_ui:
        pattern = re.compile(r'(?:\bText\s*\(\s*|(?:text|title|contentDescription)\s*=\s*)"([^"\n]+)"')
        for path in sorted((ROOT / 'java').rglob('*.kt')):
            for number, line in enumerate(path.read_text(encoding='utf8').splitlines(), 1):
                match = pattern.search(line)
                if match and re.search('[一-鿿]|[a-zA-Z]{3}', match[1]):
                    print(f'{path.relative_to(ROOT)}:{number} {match[1]}')
    print(f'ru {len(ru)}/{len(source)} missing {len(missing)} errors {errors}')
    return int(bool(errors or (args.strict and missing)))


if __name__ == '__main__':
    raise SystemExit(main())
