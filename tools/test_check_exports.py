import tempfile
import unittest
from pathlib import Path

from check_exports import linked_symbols

STUB = """--- !tapi-tbd
install-name:    '/usr/lib/lib{name}.dylib'
reexported-libraries:
  - targets:         [ arm64-macos ]
    libraries:       [ '/usr/lib/libinner.dylib' ]
exports:
  - targets:         [ x86_64-macos, arm64-macos,
                       arm64e-macos ]
    symbols:         [ _shared, '_with$SUFFIX',
                       _wrapped ]
    objc-classes:    [ Shared ]
  - targets:         [ x86_64-macos ]
    symbols:         [ _intel_only ]
...
"""


class LinkedSymbolsTest(unittest.TestCase):
    def test_exports_of_the_library_and_its_reexports_for_arm64(self):
        with tempfile.TemporaryDirectory() as folder:
            sdk = Path(folder)
            (sdk / "usr/lib").mkdir(parents=True)
            (sdk / "usr/lib/libouter.tbd").write_text(STUB.replace("{name}", "outer"))
            (sdk / "usr/lib/libinner.tbd").write_text(STUB.replace("{name}", "inner").replace("_shared", "_inner"))
            symbols = linked_symbols(sdk, [sdk / "usr/lib/libouter.tbd"])
        self.assertEqual(symbols, {"_shared", "_inner", "_with$SUFFIX", "_wrapped", "_OBJC_CLASS_$_Shared"})


if __name__ == "__main__":
    unittest.main()
