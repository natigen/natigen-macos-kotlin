import tempfile
import unittest
from pathlib import Path
from inventory_sdk import framework_rows, platform_providers, header_rows


class InventoryTests(unittest.TestCase):
    def test_public_inventory_stays_inside_scope(self):
        with tempfile.TemporaryDirectory() as temp:
            sdk = Path(temp)
            root = sdk / 'System' / 'Library' / 'Frameworks'
            headers = root / 'Visible.framework' / 'Headers'
            headers.mkdir(parents=True)
            (headers / 'C.h').write_text('int visible(void);')
            (headers / 'ObjC.h').write_text('@interface Foo')
            (headers / 'Private.h').write_text('private')
            (sdk / 'outside.h').write_text('outside')
            (headers / 'Outside.h').symlink_to(sdk / 'outside.h')
            (root / '_Internal.framework').mkdir()
            (root / 'Empty.framework' / 'Versions').mkdir(parents=True)
            secret = sdk / 'System' / 'Library' / 'PrivateFrameworks' / 'Secret.framework'
            secret.mkdir(parents=True)
            (root / 'Outside.framework').symlink_to(secret)
            nested = root / 'Visible.framework' / 'Frameworks' / 'Child.framework' / 'Headers'
            nested.mkdir(parents=True)
            (nested / 'Child.hpp').write_text('class Child {};')
            modules = root / 'Visible.framework' / 'Modules'
            modules.mkdir()
            (modules / 'module.modulemap').write_text('framework module Visible {}')
            (modules / 'private.modulemap').write_text('private module secret {}')
            rows = {r['framework']: r for r in framework_rows(root, {'macos_arm64': {'Visible'}, 'macos_x64': None})}
            self.assertNotIn('Secret', rows)
            self.assertNotIn('Empty', rows)
            self.assertEqual(rows['Outside']['status'], 'excluded')
            self.assertEqual(rows['_Internal']['status'], 'excluded')
            row = rows['Visible']
            self.assertEqual(row['targets'], {'macos_arm64': 'builtin-module-present', 'macos_x64': 'unsupported-by-toolchain'})
            self.assertEqual(row['module_maps'], ['module.modulemap'])
            h = {header['name']: header for header in row['headers']}
            self.assertEqual(h['C.h']['language_hint'], 'c-candidate')
            self.assertEqual(h['ObjC.h']['language_hint'], 'objective-c-candidate')
            self.assertEqual(h['Outside.h']['status'], 'excluded')
            self.assertEqual(h['Private.h']['status'], 'excluded')
            self.assertEqual(rows['Visible/Child']['headers'][0]['language_hint'], 'c++-candidate')
            self.assertNotIn(temp, str(rows))
            self.assertEqual(list(rows), [r['framework'] for r in framework_rows(root, {'macos_arm64': {'Visible'}, 'macos_x64': None})])


    def test_transitive_platform_provider_detection(self):
        with tempfile.TemporaryDirectory() as temp:
            home = Path(temp)
            manifest = home / 'klib/platform/macos_arm64/org.jetbrains.kotlin.native.platform.App/default/manifest'
            manifest.parent.mkdir(parents=True)
            manifest.write_text('includedHeaders=System/Library/Frameworks/Colors.framework/Versions/A/Headers/Colors.h System/Library/PrivateFrameworks/Secret.framework/Headers/Secret.h\n')
            providers, _ = platform_providers(home)
            self.assertEqual(providers['macos_arm64'], {'Colors': {'Colors.h': {'App'}}})
            root = home / 'SDK/Frameworks'
            header = root / 'Colors.framework/Headers/Colors.h'
            header.parent.mkdir(parents=True)
            header.write_text('int color(void);')
            header.with_name('Extra.h').write_text('int extra(void);')
            row = framework_rows(root, {'macos_arm64': {'App'}, 'macos_x64': None}, providers)[0]
            self.assertEqual(row['targets']['macos_arm64'], 'builtin-transitive-header-present')
            self.assertEqual(row['builtin_header_providers']['macos_arm64'], ['App'])
            self.assertEqual(row['headers_without_provider'], {'macos_arm64': ['Extra.h']})
            self.assertEqual(row['targets']['macos_x64'], 'unsupported-by-toolchain')


    def test_cryptex_framework_is_public_and_matches_its_klib_path(self):
        with tempfile.TemporaryDirectory() as temp:
            sdk = Path(temp) / 'SDK'
            cryptex = 'System/Cryptexes/OS/System/Library/Frameworks/Web.framework'
            header = sdk / cryptex / 'Versions/A/Headers/Web.h'
            header.parent.mkdir(parents=True)
            header.write_text('int web(void);')
            (sdk / cryptex / 'Headers').symlink_to('Versions/A/Headers')
            root = sdk / 'System/Library/Frameworks'
            root.mkdir(parents=True)
            (root / 'Web.framework').symlink_to(sdk / cryptex)
            manifest = Path(temp) / 'klib/platform/macos_arm64/org.jetbrains.kotlin.native.platform.Web/default/manifest'
            manifest.parent.mkdir(parents=True)
            manifest.write_text(f'includedHeaders={cryptex}/Versions/A/Headers/Web.h\n')
            providers, _ = platform_providers(Path(temp))
            row = framework_rows(root, {'macos_arm64': {'Web'}, 'macos_x64': None}, providers)[0]
            self.assertEqual(row['status'], 'candidate')
            self.assertEqual(row['headers_without_provider'], {'macos_arm64': []})


    def test_framework_alias_and_standalone_providers(self):
        with tempfile.TemporaryDirectory() as temp:
            home = Path(temp)
            root = home / 'SDK/Frameworks'
            header = root / 'Colors.framework/Headers/Colors.h'
            header.parent.mkdir(parents=True)
            header.write_text('int color(void);')
            nested = root / 'App.framework/Frameworks'
            nested.mkdir(parents=True)
            (nested / 'Colors.framework').symlink_to(root / 'Colors.framework')
            rows = {r['framework']: r for r in framework_rows(root, {'macos_arm64': {'Colors'}, 'macos_x64': None})}
            alias = rows['App/Colors']
            self.assertEqual(alias['status'], 'alias')
            self.assertEqual(alias['alias_of'], 'Colors')
            self.assertEqual(alias['headers'], [])
            self.assertEqual(alias['targets']['macos_arm64'], 'alias-of-canonical')
            manifest = home / 'klib/platform/macos_arm64/org.jetbrains.kotlin.native.platform.posix/default/manifest'
            manifest.parent.mkdir(parents=True)
            manifest.write_text('includedHeaders=usr/include/stdlib.h System/Library/Frameworks/Foo.framework/Headers/Foo.h\n')
            self.assertEqual(platform_providers(home)[1]['macos_arm64'], {'stdlib.h': {'posix'}})


    def test_standalone_header_aliases_are_not_candidates(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            (root / 'curses.h').write_text('int test(void);')
            (root / 'ncurses.h').symlink_to(root / 'curses.h')
            rows = {h['name']: h for h in header_rows(root, deduplicate_aliases=True)}
            self.assertEqual(rows['curses.h']['status'], 'candidate-not-validated')
            self.assertEqual(rows['ncurses.h']['status'], 'alias')
            self.assertEqual(rows['ncurses.h']['alias_of'], 'curses.h')


if __name__ == '__main__':
    unittest.main()
