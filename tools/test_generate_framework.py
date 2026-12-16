import tempfile
import unittest
from pathlib import Path

from generate_framework import portable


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


if __name__ == "__main__":
    unittest.main()
