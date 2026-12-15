#!/usr/bin/env python3
"""Rebuild the Minecraft 1.20.1 FreeType bindings without changing bundled natives.
Usage: python rebuild.py --javac <JDK17/bin/javac> --classpath-file <classpath.txt>
The classpath must contain LWJGL 3.3.1, JNA 5.12.1, and jsr305 annotations.
"""
import argparse
from pathlib import Path
import hashlib
import os
import subprocess
import tempfile
import zipfile

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--javac', default='javac')
parser.add_argument('--classpath-file', type=Path, required=True)
args = parser.parse_args()
root = Path(__file__).resolve().parent
bundle = root.parent / 'maven/com/lowdragmc/backport/lwjgl-freetype-bundled/3.3.3/lwjgl-freetype-bundled-3.3.3.jar'
if not bundle.is_file():
    raise SystemExit('The original native bundle must exist: ' + str(bundle))
classpath = args.classpath_file.read_text(encoding='utf-8').strip().replace('\\', '/')
sources = sorted(p for p in (root / 'src/main/java').rglob('*.java') if p.name != 'module-info.java')
with tempfile.TemporaryDirectory(prefix='ldlib2-freetype-') as temp:
    temp = Path(temp)
    classes = temp / 'classes'
    classes.mkdir()
    compile_args = ['--release', '17', '-encoding', 'UTF-8', '-proc:none', '-classpath', '"' + classpath + '"', '-d', '"' + classes.as_posix() + '"']
    compile_args.extend('"' + p.as_posix() + '"' for p in sources)
    arg_file = temp / 'javac.args'
    arg_file.write_text('\n'.join(compile_args), encoding='utf-8')
    subprocess.run([args.javac, '@' + str(arg_file)], check=True)
    replacements = {p.relative_to(classes).as_posix(): p.read_bytes() for p in classes.rglob('*.class')}
    target = bundle.with_suffix('.rebuild.tmp')
    with zipfile.ZipFile(bundle) as original, zipfile.ZipFile(target, 'w', zipfile.ZIP_DEFLATED) as output:
        for entry in original.infolist():
            if entry.filename in replacements or entry.filename.endswith('module-info.class'):
                continue
            output.writestr(entry, original.read(entry))
        for name, contents in sorted(replacements.items()):
            info = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            output.writestr(info, contents)
    os.replace(target, bundle)
print('Rebuilt ' + str(bundle))
print('SHA-256 ' + hashlib.sha256(bundle.read_bytes()).hexdigest())
