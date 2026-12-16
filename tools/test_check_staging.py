import tempfile
import unittest
import zipfile
from pathlib import Path

import check_staging


class CheckStagingTest(unittest.TestCase):
    def found(self, content):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "a.klib"
            with zipfile.ZipFile(path, "w") as archive:
                archive.writestr("default/manifest", content)
            return check_staging.machine_paths(path)

    def test_reports_paths_of_the_build_machine(self):
        for text in ("-isysroot /Applications/Xcode.app/SDK", "-F/Applications/Xcode.app", "\x12/Users/me/a.kt"):
            self.assertEqual(self.found(text), ["a.klib!default/manifest"], text)

    def test_accepts_sdk_relative_and_apple_internal_paths(self):
        self.assertEqual(self.found("-I=/usr/include/libxml2 CC=/AppleInternal/x~SU/Applications/Xcode.app"), [])

    def test_missing_module_is_an_error(self):
        with tempfile.TemporaryDirectory() as folder:
            (Path(folder) / check_staging.GROUP).mkdir(parents=True)
            errors, count = check_staging.check(Path(folder), "0.1.0-rc.1", ["lsm"])
        self.assertEqual((count, len(errors)), (0, 1))


if __name__ == "__main__":
    unittest.main()
