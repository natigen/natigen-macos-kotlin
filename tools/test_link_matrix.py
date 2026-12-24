import unittest
from verify_link_matrix import verify_scope


class LinkMatrixTests(unittest.TestCase):
    def test_requires_target_headers_and_actual_symbol(self):
        item = {'link_symbols': ['fixture']}
        fields = {'native_targets': 'macos_arm64', 'interop': 'true', 'includedHeaders': 'usr/include/fixture.h'}
        row = verify_scope('sample', item, fields, {'_fixture'}, 'macos_arm64')
        self.assertEqual(row['status'], 'generated-compiled-linked')
        self.assertEqual(row['runtime'], 'not-assessed-by-this-matrix')
        for target, symbols in [('macos_x64', {'_fixture'}), ('macos_arm64', set())]:
            with self.assertRaises(ValueError):
                verify_scope('sample', item, fields, symbols, target)
        with self.assertRaises(ValueError):
            verify_scope('sample', {}, fields, {'_fixture'}, 'macos_arm64')
        with self.assertRaises(ValueError):
            verify_scope('sample', item, {**fields, 'includedHeaders': '/local/path.h'}, {'_fixture'}, 'macos_arm64')


    def test_header_only_scopes_require_defined_evidence(self):
        fields = {'native_targets': 'macos_arm64', 'interop': 'true', 'includedHeaders': 'usr/include/fixture.h'}
        for mode in ('defined-bridge', 'layout-only'):
            item = {'link_mode': mode, 'defined_symbols': ['fixture']}
            row = verify_scope('sample', item, fields, set(), 'macos_arm64', {'_fixture'})
            self.assertEqual(row['native_imports'], [])
            self.assertEqual(row['defined_symbols'], ['fixture'])
            with self.assertRaises(ValueError):
                verify_scope('sample', item, fields, {'_fixture'}, 'macos_arm64', set())
            with self.assertRaises(ValueError):
                verify_scope('sample', {**item, 'link_symbols': ['pretend']}, fields, set(), 'macos_arm64', {'_fixture'})

    def test_arm64_only_scope_needs_no_symbol_on_intel(self):
        item = {'link_symbols': ['fixture'], 'arm64_only': True}
        fields = {'native_targets': 'macos_x64', 'interop': 'true', 'includedHeaders': 'usr/include/fixture.h'}
        self.assertEqual(verify_scope('sample', item, fields, set(), 'macos_x64')['status'], 'generated-compiled-empty')
        with self.assertRaises(ValueError):
            verify_scope('sample', item, {**fields, 'native_targets': 'macos_arm64'}, set(), 'macos_arm64')


if __name__ == '__main__':
    unittest.main()
