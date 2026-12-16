#!/usr/bin/env python3
"""Check staged Maven artifacts: complete module set, Central-ready POMs, no machine paths."""
import json
import re
import sys
import zipfile
from pathlib import Path
from xml.etree import ElementTree

GROUP = Path("io/github/pyrlyn/macos")
POM = {"m": "http://maven.apache.org/POM/4.0.0"}
REQUIRED = ("name", "description", "url", "licenses/m:license/m:name", "developers/m:developer/m:name", "scm/m:url")
# Only paths that start here: Net-SNMP's public header quotes Apple's own /AppleInternal/.../Applications/ build flags.
MACHINE_PATH = re.compile(rb"(?:(?<![\w.~-])|(?<=-[FIL]))/(?:Applications|Users|private)/|\.konan/")


def machine_paths(path):
    """Names of entries in an archive (or the file itself) that contain an absolute local path."""
    if not zipfile.is_zipfile(path):
        return [path.name] if MACHINE_PATH.search(path.read_bytes()) else []
    with zipfile.ZipFile(path) as archive:
        return [f"{path.name}!{name}" for name in archive.namelist() if MACHINE_PATH.search(archive.read(name))]


def check(staging, version, modules):
    errors = []
    expected = {name for module in modules for name in (module, f"{module}-macosarm64")}
    actual = {path.name for path in (staging / GROUP).iterdir() if path.is_dir()}
    if actual != expected:
        errors.append(f"artifact set differs: {sorted(actual ^ expected)}")
    for artifact in sorted(actual & expected):
        folder = staging / GROUP / artifact / version
        pom = ElementTree.parse(folder / f"{artifact}-{version}.pom")
        errors += [f"{artifact}: POM lacks {field}" for field in REQUIRED if not pom.findtext(f"m:{field}", namespaces=POM)]
        for suffix in ("-sources.jar", "-javadoc.jar"):
            if not (folder / f"{artifact}-{version}{suffix}").is_file():
                errors.append(f"{artifact}: missing {suffix}")
        for path in folder.iterdir():
            errors += [f"{artifact}: machine path in {name}" for name in machine_paths(path)]
    return errors, len(actual)


def main():
    staging, version = Path(sys.argv[1]), sys.argv[2]
    tools = Path(__file__).resolve().parent
    modules = list(json.loads((tools / "frameworks.json").read_text()))
    if (tools.parent / "permissions/build.gradle.kts").is_file():
        modules.append("permissions")
    errors, count = check(staging, version, modules)
    if errors:
        raise SystemExit("\n".join(errors))
    print(f"PASS {count} staged artifacts, version {version}")


if __name__ == "__main__":
    main()
