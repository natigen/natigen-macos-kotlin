import json
import tempfile
import unittest
from pathlib import Path

from generate_framework import CATALOG, header_filter, portable, with_options


class PortableDefinitionTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.sdk = Path(folder.name).resolve() / "MacOSX27.2.sdk"
        (self.sdk / "usr/include/libxml2").mkdir(parents=True)
        self.alias = self.sdk.with_name("MacOSX.sdk")
        self.alias.symlink_to(self.sdk)

    def test_include_directories_become_sysroot_relative(self):
        raw = f"headers = a.h\ncompilerOpts = -isysroot {self.sdk} -F{self.sdk}/F -I{self.alias}/usr/include/libxml2 -fblocks\n"
        self.assertEqual(portable(raw, self.sdk), "headers = a.h\ncompilerOpts = -I=/usr/include/libxml2 -fblocks\n")

    def test_path_outside_the_sdk_is_rejected(self):
        with self.assertRaises(ValueError):
            portable("compilerOpts = -I/opt/include\n", self.sdk)

    def test_machine_path_elsewhere_is_rejected(self):
        with self.assertRaises(RuntimeError):
            portable(f"linkerOpts = -L{self.sdk}/usr/lib\n", self.sdk)

    def test_target_is_left_to_cinterop(self):
        self.assertEqual(portable("compilerOpts = --target=arm64-apple-macos -DA=1\n", self.sdk), "compilerOpts = -DA=1\n")

    def test_header_filter_lists_reviewed_headers_and_inputs(self):
        raw = "headers = a.h sub.h\nheaderFilter = a.h\n"
        self.assertEqual(portable(raw, self.sdk, ["dir/sub.h", "a.h"]), "headers = a.h sub.h\nheaderFilter = a.h dir/sub.h sub.h\n")


class WorkerDefinitionTest(unittest.TestCase):
    def test_package_linker_options_and_exclusions_come_from_the_catalog(self):
        raw = "language = Objective-C\npackage = kit\nlinkerOpts = -framework Kit\nexcludedFunctions = b\n"
        self.assertEqual(with_options(raw, "dev.kit", ["-weak_framework", "Kit"], ["c", "a", "b"]),
                         "language = Objective-C\npackage = dev.kit\nlinkerOpts = -weak_framework Kit\nexcludedFunctions = a b c\n")


class CatalogTest(unittest.TestCase):
    def test_framework_headers_match_both_include_spellings(self):
        self.assertEqual(header_filter({"framework": "Carbon/Help", "header": "Help.h", "included_headers": ["AppleHelp.h"]}),
                         ["AppleHelp.h", "Help.h", "Help/AppleHelp.h", "Help/Help.h"])

    def test_library_headers_keep_their_path(self):
        self.assertEqual(header_filter({"framework": "PAM", "header": "security/pam_appl.h", "header_root": "sdk_include"}), ["security/pam_appl.h"])

    def test_modules_come_after_the_modules_they_depend_on(self):
        seen = set()
        for module, item in json.loads(CATALOG.read_text()).items():
            self.assertLessEqual(set(item.get("depends", [])), seen, module)
            seen.add(module)


if __name__ == "__main__":
    unittest.main()
