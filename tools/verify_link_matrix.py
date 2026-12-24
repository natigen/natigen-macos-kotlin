#!/usr/bin/env python3
"""Check each generated KLIB target and actual linked sample imports, without claiming runtime."""
import argparse
import json
import subprocess
import zipfile
from pathlib import Path

TARGETS = ('macos_arm64', 'macos_x64')


def manifest_fields(content):
    return dict(line.split('=', 1) for line in content.splitlines() if '=' in line)


def verify_scope(module, item, fields, imported, target, defined=None):
    if fields.get('native_targets') != target or fields.get('interop') != 'true':
        raise ValueError(f'{module}: missing generated cinterop for {target}')
    included = fields.get('includedHeaders', '').split()
    if not included or any(h.startswith('/') for h in included):
        raise ValueError(f'{module}: missing or non-portable included-header evidence')
    mode = item.get('link_mode', 'native-import')
    expected = item.get('link_symbols', [])
    expected_defined = item.get('defined_symbols', [])
    if item.get('arm64_only') and target == 'macos_x64':
        # The headers declare nothing for Intel, so there is no symbol to look for.
        mode, expected, expected_defined, status = 'arm64-only', [], [], 'generated-compiled-empty'
    elif mode == 'native-import':
        if not expected or expected_defined:
            raise ValueError(f'{module}: no representative native imports specified')
        missing = sorted(symbol for symbol in expected if f'_{symbol}' not in imported)
        if missing:
            raise ValueError(f'{module}: missing sample native imports {missing}')
        status = 'generated-compiled-linked'
    elif mode in {'defined-bridge', 'layout-only'}:
        if expected or not expected_defined:
            raise ValueError(f'{module}: missing explicit defined fixture/bridge evidence')
        defined = defined or set()
        missing = sorted(symbol for symbol in expected_defined if symbol not in defined and f'_{symbol}' not in defined)
        if missing:
            raise ValueError(f'{module}: missing linked bridge/fixture symbols {missing}')
        status = 'generated-compiled-linked-inline-bridge' if mode == 'defined-bridge' else 'generated-compiled-linked-layout-fixture'
    else:
        raise ValueError(f'{module}: unknown link evidence mode {mode}')
    return {'module': module, 'included_headers': included, 'native_imports': expected,
            'defined_symbols': expected_defined, 'mode': mode, 'status': status, 'runtime': 'not-assessed-by-this-matrix'}


def read_scope_manifest(root, module, target):
    if target == 'macos_arm64':
        path = root / module / 'build/classes/kotlin/macosArm64/main/cinterop' / f'{module}-cinterop-{module}/default/manifest'
        return path.read_text()
    with zipfile.ZipFile(root / '.build/legacy' / f'{module}.klib') as library:
        return library.read('default/manifest').decode()


def verify(root, target):
    catalog = json.loads((root / 'tools/frameworks.json').read_text())
    binary = root / ('sample/build/bin/macosArm64/debugExecutable/sample.kexe' if target == 'macos_arm64' else '.build/legacy/sample.kexe')
    architecture = subprocess.check_output(['xcrun', 'lipo', '-archs', str(binary)], text=True).strip()
    if architecture != {'macos_arm64': 'arm64', 'macos_x64': 'x86_64'}[target]:
        raise ValueError(f'sample architecture mismatch: {architecture}')
    imported = {line.split()[-1] for line in subprocess.check_output(['xcrun', 'nm', '-u', str(binary)], text=True).splitlines() if line.strip()}
    defined = {line.split()[-1] for line in subprocess.check_output(['xcrun', 'nm', '-U', str(binary)], text=True).splitlines() if line.strip()}
    rows = [verify_scope(module, item, manifest_fields(read_scope_manifest(root, module, target)), imported, target, defined)
            for module, item in sorted(catalog.items())]
    return {'schema': 2, 'target': target, 'scope': 'Representative compile/link evidence only, separate from semantic runtime tests; header-only modes do not claim SDK imports',
            'generated_scopes': len(rows), 'native_imports': sum(len(row['native_imports']) for row in rows),
            'defined_bridge_symbols': sum(len(row['defined_symbols']) for row in rows if row['mode'] == 'defined-bridge'),
            'layout_fixture_symbols': sum(len(row['defined_symbols']) for row in rows if row['mode'] == 'layout-only'), 'scopes': rows}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--target', choices=TARGETS, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    root = Path(__file__).resolve().parent.parent
    report = verify(root, args.target)
    content = json.dumps(report, indent=2, sort_keys=True) + '\n'
    if args.check:
        if args.output.read_text() != content:
            raise SystemExit('link matrix is stale')
    else:
        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_text(content)
    print(f"PASS {args.target}: {report['generated_scopes']} generated scopes, {report['native_imports']} actual native imports, {report['defined_bridge_symbols']} inline bridges, {report['layout_fixture_symbols']} layout fixtures")


if __name__ == '__main__':
    main()
