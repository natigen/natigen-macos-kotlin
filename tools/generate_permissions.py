#!/usr/bin/env python3
"""Generate the permissions definition: its header lives in this repository, so it is not in the SDK catalog."""
import argparse
import subprocess
from pathlib import Path

from generate_framework import TARGETS, run_worker

HEADER = Path(__file__).resolve().parent.parent / "permissions/src/nativeInterop/cinterop/natigen_permissions.h"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--natigen", required=True)
    parser.add_argument("--target", choices=tuple(TARGETS), required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    sdk = Path(subprocess.check_output(["xcrun", "--sdk", "macosx", "--show-sdk-path"], text=True).strip())
    definition = run_worker(args.natigen, "permissions.raw", "c", [HEADER], sdk, args.target, ["-isysroot", str(sdk)],
                            ["-framework", "ApplicationServices"], [])
    # compilerOpts holds only paths of this machine, and cinterop would copy them into the published KLIB.
    kept = [line for line in definition.splitlines() if not line.startswith("compilerOpts")]
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text("\n".join(kept) + "\n")


if __name__ == "__main__":
    main()
