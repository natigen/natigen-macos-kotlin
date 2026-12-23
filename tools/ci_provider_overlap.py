#!/usr/bin/env python3
"""Check actual generated KLIB/provider metadata; never read or publish SDK header bytes."""
import argparse
from collections import defaultdict
import json
from pathlib import Path
import re
import zipfile

from header_identity import sdk_header_identity as identity


def fields(text):
    return dict(line.split('=', 1) for line in text.splitlines() if '=' in line)


def installed(native_home, target):
    providers = defaultdict(set)
    manifests = sorted((native_home / 'klib' / 'platform' / target).glob('*/default/manifest'))
    if not manifests:
        raise ValueError(f'No installed platform manifests for {target}')
    for manifest in manifests:
        data = fields(manifest.read_text())
        for header in data.get('includedHeaders', '').split():
            key = identity(header)
            if key is not None:
                providers[key].add(data.get('unique_name', manifest.parent.parent.name))
    return providers, len(manifests)


def generated_manifest(repo, module, target):
    if target == 'macos_arm64':
        path = repo / module / 'build/classes/kotlin/macosArm64/main/cinterop' / f'{module}-cinterop-{module}/default/manifest'
        return fields(path.read_text())
    path = repo / '.build/legacy' / f'{module}.klib'
    with zipfile.ZipFile(path) as klib:
        return fields(klib.read('default/manifest').decode())


def verify(repo, native_home, target):
    catalog = repo / 'tools/frameworks.json'
    modules = sorted(json.loads(catalog.read_text())) if catalog.is_file() else ['lsm']
    if not modules or any(re.fullmatch(r'[a-z][a-z0-9]*', name) is None for name in modules):
        raise ValueError('Invalid generated module catalog')
    providers, provider_count = installed(native_home, target)
    generated = defaultdict(set)
    for module in modules:
        data = generated_manifest(repo, module, target)
        if data.get('native_targets') != target or data.get('interop') != 'true':
            raise ValueError(f'{module}: wrong generated target/type')
        if module == 'lsm' and 'org.jetbrains.kotlin.native.platform.CoreFoundation' not in data.get('depends', '').split():
            raise ValueError('LSM must reuse installed CoreFoundation provider')
        headers = data.get('includedHeaders', '').split()
        if not headers:
            raise ValueError(f'{module}: no included-header metadata')
        for header in headers:
            key = identity(header)
            if key is None:
                raise ValueError(f'{module}: non-portable/unmapped generated header identity')
            generated[key].add(module)
    duplicates = {key: sorted(owners) for key, owners in generated.items() if len(owners) > 1}
    overlap = {key: sorted(providers[key]) for key in generated.keys() & providers.keys()}
    if duplicates or overlap:
        raise ValueError(f'duplicate generated owners={duplicates}; overlap with platform providers={overlap}')
    print(f'PASS {target}: {len(modules)} generated providers, {len(generated)} unique header identities, '
          f'{provider_count} platform manifests; zero overlaps')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--repo-root', type=Path, default=Path.cwd())
    parser.add_argument('--native-home', type=Path, required=True)
    parser.add_argument('--target', choices=('macos_arm64', 'macos_x64'), required=True)
    args = parser.parse_args()
    verify(args.repo_root, args.native_home, args.target)


if __name__ == '__main__':
    main()
