"""Check the three UI catalogs without a device, SDK, Gradle or provider credentials."""
from pathlib import Path
from collections import Counter
import re
import xml.etree.ElementTree as ET

res = Path(__file__).resolve().parents[1] / 'android/app/src/main/res'
def catalog(suffix):
    path = res / ('values' + suffix) / 'strings.xml'
    strings = {}
    for element in ET.parse(path).getroot().findall('string'):
        key, text = element.attrib['name'], ''.join(element.itertext()).strip('" ')
        if not text or key in strings:
            raise ValueError(f'{path}: duplicate or empty string {key}')
        strings[key] = Counter(re.findall(r'%\d+\$[sdf]', text))
    return strings

base = catalog('')
for suffix in ['-en', '-ja']:
    other = catalog(suffix)
    errors = sorted(key for key in base.keys() | other.keys() if base.get(key) != other.get(key))
    if errors:
        raise ValueError(f'{suffix}: mismatched keys or placeholders: {errors}')
print(f'OK: {len(base)} strings per language, matching placeholders in zh, en, ja.')
