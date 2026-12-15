#!/usr/bin/env python3
"""Package unmodified AtomicFU 0.23.2 classes as an automatic module for KFF 4.x."""
import argparse
import hashlib
import io
import json
from pathlib import Path
import urllib.request
import zipfile

UPSTREAM = 'https://repo.maven.apache.org/maven2/org/jetbrains/kotlinx/atomicfu-jvm/0.23.2/atomicfu-jvm-0.23.2.jar'
SOURCE_SHA256 = '101ff43ff563fca167af5ade98c3b69bf569010eab745013b84d8955034d3b3c'
PATCH_VERSION = '0.23.2.1'
ROOT = Path(__file__).resolve().parent
LICENSES = {
    'LICENSE.txt': ('https://www.apache.org/licenses/LICENSE-2.0.txt', 'cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30'),
    'NOTICE.txt': ('https://raw.githubusercontent.com/Kotlin/kotlinx.atomicfu/0.23.2/LICENSE.txt', 'f4def61b03500df363b99b1781d37b345d335129d33e28d7193de2e6bdb33e96'),
}

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--source-jar', type=Path, help='Existing upstream JAR; otherwise download the fixed official source.')
parser.add_argument('--proxy', help='Optional HTTP(S) proxy URL.')
args = parser.parse_args()
opener = urllib.request.build_opener(urllib.request.ProxyHandler({'http': args.proxy, 'https': args.proxy})) if args.proxy else urllib.request.build_opener()
source = args.source_jar.read_bytes() if args.source_jar else opener.open(UPSTREAM, timeout=60).read()
if hashlib.sha256(source).hexdigest() != SOURCE_SHA256:
    raise SystemExit('Unexpected upstream AtomicFU SHA-256; refusing to rebuild.')

destination = ROOT.parent / f'maven/org/jetbrains/kotlinx/atomicfu-jvm/{PATCH_VERSION}'
destination.mkdir(parents=True, exist_ok=True)
output = destination / f'atomicfu-jvm-{PATCH_VERSION}.jar'
removed = []
with zipfile.ZipFile(io.BytesIO(source)) as original:
    content = {}
    original_classes = {}
    for entry in original.infolist():
        if entry.filename.rsplit('/', 1)[-1] == 'module-info.class':
            removed.append(entry.filename)
            continue
        data = original.read(entry)
        content[entry.filename] = data
        if entry.filename.endswith('.class'):
            original_classes[entry.filename] = data
    if removed != ['META-INF/versions/9/module-info.class']:
        raise SystemExit('Upstream module descriptors changed: ' + repr(removed))
    manifest = content['META-INF/MANIFEST.MF'].decode('utf-8').replace('\r\n', '\n').rstrip('\n')
    content['META-INF/MANIFEST.MF'] = (manifest + '\nAutomatic-Module-Name: kotlinx.atomicfu\n\n').replace('\n', '\r\n').encode()
    for name, (url, expected) in LICENSES.items():
        path = ROOT / name
        data = path.read_bytes() if path.exists() else opener.open(url, timeout=60).read()
        if hashlib.sha256(data).hexdigest() != expected:
            raise SystemExit('Unexpected license SHA-256: ' + name)
        path.write_bytes(data)
        content['META-INF/' + name] = data
    content['META-INF/forge-kff-backport.txt'] = (
        'AtomicFU 0.23.2.1 is a local Forge/Kotlin for Forge compatibility patch of 0.23.2.\n'
        'Only Java module descriptors were removed; the original module name is preserved as\n'
        'Automatic-Module-Name. All library class bytes and public packages are unchanged.\n'
        f'Upstream SHA-256: {SOURCE_SHA256}\n'
    ).encode()
    with zipfile.ZipFile(output, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as rebuilt:
        for name, data in sorted(content.items()):
            entry = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0))
            entry.compress_type = zipfile.ZIP_DEFLATED
            rebuilt.writestr(entry, data, compresslevel=9)

with zipfile.ZipFile(output) as rebuilt:
    assert not any(n.rsplit('/', 1)[-1] == 'module-info.class' for n in rebuilt.namelist())
    assert all(rebuilt.read(name) == data for name, data in original_classes.items())

pom = f'''<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>org.jetbrains.kotlinx</groupId>
  <artifactId>atomicfu-jvm</artifactId>
  <version>{PATCH_VERSION}</version>
  <name>AtomicFU - local Forge KFF automatic-module backport</name>
  <description>Unmodified AtomicFU 0.23.2 classes with its module descriptor replaced by Automatic-Module-Name.</description>
  <url>https://github.com/Kotlin/kotlinx.atomicfu</url>
  <licenses><license><name>Apache License, Version 2.0</name><url>https://www.apache.org/licenses/LICENSE-2.0.txt</url><distribution>repo</distribution></license></licenses>
  <developers><developer><id>JetBrains</id><name>JetBrains Team</name></developer></developers>
  <dependencies><dependency><groupId>org.jetbrains.kotlin</groupId><artifactId>kotlin-stdlib</artifactId><version>1.9.21</version><scope>runtime</scope></dependency></dependencies>
</project>
'''
output.with_suffix('.pom').write_text(pom, encoding='utf-8', newline='\n')
audit = {
    'upstream': UPSTREAM, 'sourceSHA256': SOURCE_SHA256,
    'artifact': f'org.jetbrains.kotlinx:atomicfu-jvm:{PATCH_VERSION}',
    'outputSHA256': hashlib.sha256(output.read_bytes()).hexdigest(),
    'automaticModuleName': 'kotlinx.atomicfu', 'removed': removed,
    'unchangedClassCount': len(original_classes),
    'licenses': {name: {'url': value[0], 'sha256': value[1]} for name, value in LICENSES.items()},
}
(ROOT / 'provenance.json').write_text(json.dumps(audit, indent=2) + '\n', encoding='utf-8')
print(json.dumps(audit, indent=2))
