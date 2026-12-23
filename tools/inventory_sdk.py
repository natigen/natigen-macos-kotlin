#!/usr/bin/env python3
"""Inventory public SDK framework candidates without copying any header contents."""
import argparse
import json
import re
import subprocess
from pathlib import Path

from header_identity import CRYPTEX, sdk_header_identity

TARGETS = ("macos_arm64", "macos_x64")
KOTLIN_VERSION = "2.5.0"
OBJC = re.compile(r"(?m)^\s*@(?:interface|protocol|class|import)\b")
CPP = re.compile(r"(?m)^\s*(?:namespace\b|template\s*<|class\s+\w+\s*[:{])")


def command(*args):
    return subprocess.check_output(args, text=True).strip()


def inside(path, root):
    return path.resolve().is_relative_to(root.resolve())


def language(path):
    if path.suffix in {".hh", ".hpp", ".hxx"}:
        return "c++-candidate"
    text = path.read_text(errors="replace")
    objc, cpp = bool(OBJC.search(text)), bool(CPP.search(text))
    if objc and cpp:
        return "mixed-objc-c++-candidate"
    if objc:
        return "objective-c-candidate"
    if cpp:
        return "c++-candidate"
    return "c-candidate"


def platform_libraries(home):
    result = {}
    prefix = "org.jetbrains.kotlin.native.platform."
    for target in TARGETS:
        folder = home / "klib" / "platform" / target
        result[target] = ({p.name.removeprefix(prefix) for p in folder.iterdir() if p.name.startswith(prefix)} if folder.is_dir() else None)
    return result


def platform_providers(home):
    """Map each framework and usr/include header to the installed platform KLIBs that contain it."""
    framework_result = {}
    standalone_result = {}
    prefix = "org.jetbrains.kotlin.native.platform."
    for target in TARGETS:
        frameworks = {}
        standalone = {}
        folder = home / "klib" / "platform" / target
        for manifest in sorted(folder.glob(f"{prefix}*/default/manifest")):
            provider = manifest.parent.parent.name.removeprefix(prefix)
            for line in manifest.read_text().splitlines():
                if not line.startswith("includedHeaders="):
                    continue
                for header in line.removeprefix("includedHeaders=").split():
                    kind, owner, name = sdk_header_identity(header) or (None, None, None)
                    if kind == "standalone":
                        standalone.setdefault(name, set()).add(provider)
                    elif kind == "framework":
                        frameworks.setdefault(owner, {}).setdefault(name, set()).add(provider)
        framework_result[target] = frameworks
        standalone_result[target] = standalone
    return framework_result, standalone_result


def header_rows(headers, deduplicate_aliases=False):
    result = []
    for path in sorted(headers.rglob("*")):
        if path.suffix not in {".h", ".hh", ".hpp", ".hxx"} or not path.is_file():
            continue
        relative = path.relative_to(headers)
        if not inside(path, headers) or any(part.startswith("_") or "private" in part.lower() for part in relative.parts):
            result.append({"name": relative.as_posix(), "status": "excluded", "reason": "private-named header or outside public Headers"})
            continue
        if deduplicate_aliases and path.is_symlink():
            canonical = path.resolve().relative_to(headers.resolve())
            if canonical != relative:
                result.append({"name": relative.as_posix(), "status": "alias", "alias_of": canonical.as_posix(), "reason": "standalone header resolves to another SDK header"})
                continue
        result.append({"name": relative.as_posix(), "language_hint": language(path), "status": "candidate-not-validated"})
    return result


def module_map_names(root):
    return [p.relative_to(root).as_posix() for p in sorted(root.rglob("*.modulemap")) if p.is_file() and inside(p, root) and not any(part.startswith("_") or "private" in part.lower() for part in p.relative_to(root).parts)]


def framework_rows(root, builtins, providers=None):
    providers = providers or {target: {} for target in TARGETS}
    # Some public frameworks are links into the OS cryptex, which is still the public SDK surface.
    roots = (root, root.parents[2] / CRYPTEX / "System/Library/Frameworks")

    def public(path):
        return any(inside(path, base) for base in roots)

    def visit(container, prefix=""):
        if not container.is_dir() or not public(container):
            return
        for framework in sorted(container.glob("*.framework")):
            name = framework.stem
            identity = f"{prefix}{name}"
            row = {"framework": identity, "module": name, "headers": [], "module_maps": []}
            row["builtin_header_providers"] = {target: sorted(set().union(*providers[target].get(identity, {}).values())) for target in TARGETS}
            row["targets"] = {target: ("unsupported-by-toolchain" if builtins[target] is None else "builtin-module-present" if name in builtins[target] else "builtin-transitive-header-present" if row["builtin_header_providers"][target] else "not-tested") for target in TARGETS}
            if name.startswith("_") or not public(framework):
                row.update(status="excluded", reason="underscore implementation module or outside public framework root")
                row["targets"] = {target: "excluded" for target in TARGETS}
                yield row
                continue
            canonical = "/".join(part.removesuffix(".framework") for part in framework.resolve().parts if part.endswith(".framework"))
            if canonical != identity:
                row.update(status="alias", alias_of=canonical, reason="framework path resolves to another SDK framework; avoid duplicate generation")
                row["targets"] = {target: "unsupported-by-toolchain" if builtins[target] is None else "alias-of-canonical" for target in TARGETS}
                yield row
                continue
            if not any(p.is_file() or p.is_symlink() for p in framework.rglob("*")):
                # Empty installer leftovers (e.g. CLLogEntry.framework/Versions on some Xcode 27B52
                # installs) differ between hosts and carry no API: omit them so the snapshot is host-independent.
                continue
            headers = framework / "Headers"
            if headers.is_dir() and public(headers):
                row["headers"] = header_rows(headers)
                # A provider of one header says nothing about the others, so the gap is listed by header.
                row["headers_without_provider"] = {target: [h["name"] for h in row["headers"] if h["status"] == "candidate-not-validated" and h["name"] not in providers[target].get(identity, {})] for target in TARGETS if builtins[target] is not None}
            modules = framework / "Modules"
            if modules.is_dir() and public(modules):
                row["module_maps"] = [p.name for p in sorted(modules.glob("*.modulemap")) if "private" not in p.name.lower() and p.is_file() and inside(p, modules)]
            if any(h["status"] == "candidate-not-validated" for h in row["headers"]) or row["module_maps"]:
                row.update(status="candidate", reason="public SDK layout; documentation, availability and symbol coverage not yet validated")
            else:
                row.update(status="excluded", reason="no public C/Objective-C/C++ header or public module map found")
            yield row
            yield from visit(framework / "Frameworks", f"{identity}/")
    return list(visit(root))


def inventory(sdk, native_home, natigen):
    root = sdk / "System" / "Library" / "Frameworks"
    if not root.is_dir():
        raise FileNotFoundError("SDK public frameworks directory missing")
    version_output = subprocess.check_output([str(native_home / "bin" / "konanc"), "-version"], text=True, stderr=subprocess.STDOUT)
    if f"Kotlin/Native: {KOTLIN_VERSION}" not in version_output:
        raise RuntimeError(f"Expected Kotlin/Native {KOTLIN_VERSION}")
    libs = platform_libraries(native_home)
    providers, standalone_providers = platform_providers(native_home)
    rows = framework_rows(root, libs, providers)
    standalone = sdk / "usr" / "include"
    standalone_headers = header_rows(standalone, deduplicate_aliases=True) if standalone.is_dir() and inside(standalone, sdk) else []
    standalone_maps = module_map_names(standalone) if standalone.is_dir() and inside(standalone, sdk) else []
    for header in standalone_headers:
        header["builtin_header_providers"] = {t: sorted(standalone_providers[t].get(header.get("alias_of", header["name"]), set()) | standalone_providers[t].get(header["name"], set())) for t in TARGETS}
    return {
        "schema": 5,
        "scope": "Public framework and usr/include layout candidates; no private frameworks or SDK contents",
        "versions": {"xcode": command("xcodebuild", "-version").splitlines(), "sdk": command("xcrun", "--sdk", "macosx", "--show-sdk-version"), "kotlin_native": KOTLIN_VERSION, "natigen": command(natigen, "--version")},
        "summary": {"framework_rows": len(rows), "candidate_frameworks": sum(r["status"] == "candidate" for r in rows), "framework_aliases": sum(r["status"] == "alias" for r in rows), "header_candidates": sum(h["status"] == "candidate-not-validated" for r in rows for h in r["headers"]), "standalone_header_aliases": sum(h["status"] == "alias" for h in standalone_headers), "standalone_header_candidates": sum(h["status"] == "candidate-not-validated" for h in standalone_headers), "standalone_module_maps": len(standalone_maps), "standalone_builtin_header_rows": {t: sum(bool(h["builtin_header_providers"][t]) for h in standalone_headers) if libs[t] is not None else None for t in TARGETS}, "platform_libraries": {t: len(libs[t]) if libs[t] is not None else None for t in TARGETS}, "transitive_framework_rows": {t: sum(r["targets"][t] == "builtin-transitive-header-present" for r in rows) if libs[t] is not None else None for t in TARGETS}},
        "frameworks": rows,
        "standalone": {"root": "usr/include", "headers": standalone_headers, "module_maps": standalone_maps, "targets": {t: "unsupported-by-toolchain" if libs[t] is None else "not-tested" for t in TARGETS}},
    }


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--native-home", required=True, type=Path)
    p.add_argument("--natigen", required=True)
    p.add_argument("--output", required=True, type=Path)
    args = p.parse_args()
    sdk = Path(command("xcrun", "--sdk", "macosx", "--show-sdk-path"))
    manifest = inventory(sdk, args.native_home, args.natigen)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(manifest, indent=2, sort_keys=True) + "\n")
    print(json.dumps(manifest["summary"], sort_keys=True))


if __name__ == "__main__":
    main()
