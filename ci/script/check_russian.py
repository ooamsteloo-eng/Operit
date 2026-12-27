"""Audit Russian resources from the repository root. Use --strict for release builds."""
import argparse
import json
from collections import Counter
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2] / 'app/src/main'
TOKEN = re.compile(r'%(?:\d+\$)?[-+# 0,(<]*\d*(?:\.\d+)?[a-zA-Z%]|\{[\w.]+\}|\\[nrt]')
CYR = re.compile('[А-Яа-яЁё]')
HAN = re.compile('[一-鿿]')


def strings(locale, filename='strings.xml'):
    root = ET.parse(ROOT / 'res' / ('values' + locale) / filename)
    result = {}
    for element in root.findall('string'):
        key = element.attrib['name']
        if key in result:
            raise ValueError(f'Duplicate key {key}')
        result[key] = ''.join(element.itertext())
    return result, root



def reference_text(key, original):
    # Keep literal @ directives, JSON and whitespace intact after Android parsing.
    if original.startswith('@'):
        return '\\' + original
    value = re.sub(r'(?<!\\)"', r'\\"', original)
    if value != value.strip():
        value = '"' + value + '"'
    return value


def invariants():
    catalog = json.loads(Path(__file__).with_name('russian_invariants.json').read_text(encoding='utf8'))
    keys = [k for entries in catalog.values() for k in entries]
    if len(keys) != len(set(keys)):
        raise ValueError('Duplicate invariant key')
    return catalog, set(keys) - set(catalog['voice']) - set(catalog['date'])


def extra_strings(source, errors):
    seen = set(source)
    for file in sorted((ROOT / 'res/values-ru').glob('*.xml')):
        if file.name == 'strings.xml':
            continue
        base, en, ru = [strings(locale, file.name)[0] for locale in ('', '-en', '-ru')]
        errors.extend(sorted(seen.intersection(base)))
        seen.update(base)
        errors.extend(sorted((base.keys() ^ ru.keys()) | (base.keys() ^ en.keys())))
        for key in base.keys() & en.keys() & ru.keys():
            if not CYR.search(ru[key]) or HAN.search(ru[key]) or ru[key] == en[key]:
                errors.append(key)
            if any(Counter(TOKEN.findall(base[key])) != Counter(TOKEN.findall(v)) for v in (ru[key], en[key])):
                errors.append(key)
        print(file.name, len(ru), '/', len(base))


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
    catalog, fixed = invariants()
    errors = sorted(set().union(*map(set, catalog.values())) - source.keys())
    dates = {'date_format_pattern': 'd MMMM yyyy', 'date_format_chinese': 'dd.MM.yyyy'}
    for key, value in ru.items():
        if key not in source or not value.strip():
            errors.append(key)
        elif Counter(TOKEN.findall(value)) != Counter(TOKEN.findall(source[key])):
            errors.append(key)
        elif key in fixed:
            if value != reference_text(key, english.get(key, source[key])):
                errors.append(key)
        elif key in dates:
            if value != dates[key]:
                errors.append(key)
        elif value == english.get(key) or not CYR.search(value):
            errors.append(key)
        elif key in catalog['voice']:
            if HAN.findall(value) != HAN.findall(english[key]):
                errors.append(key)
        elif HAN.search(value):
            errors.append(key)
    ack = ru.get('a11y_wizard_risk_acknowledgment', '')
    for key in ('accessibility_risk_warning_input', 'accessibility_risk_warning_input_error'):
        if not ack or ack not in ru.get(key, ''):
            errors.append(key)
    if 'agreement_serious_content' in ru:
        tags = r'<[^>]+>'
        if re.findall(tags, ru['agreement_serious_content']) != re.findall(tags, english['agreement_serious_content']):
            errors.append('agreement_serious_content')
    print('Preserved reference strings:', len(fixed & ru.keys()), 'Russian date patterns:', len(dates.keys() & ru.keys()))
    for group in base.findall('plurals'):
        key = group.attrib['name']
        expected = Counter(TOKEN.findall(group.findtext("item[@quantity='other']", '')))
        items = localized.findall(f"plurals[@name='{key}']/item")
        if {item.get('quantity') for item in items} != {'one', 'few', 'many', 'other'}:
            errors.append(key)
        elif any(Counter(TOKEN.findall(i.text or '')) != expected for i in items):
            errors.append(key)
    extra_strings(source, errors)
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
