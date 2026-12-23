#!/usr/bin/env python3
"""Check that every C function a module declares is exported by the libraries it links, against the SDK's .tbd stubs.

A function without a symbol compiles and only fails in the user's own link, so the generator excludes those listed in
unexported_functions.json. --write adds new findings to that file for review; without it any finding fails.
"""
import argparse
import json
import re
import subprocess
import tempfile
from concurrent.futures import ThreadPoolExecutor
from functools import lru_cache
from pathlib import Path

from generate_framework import CATALOG, TARGETS, UNEXPORTED, header_root

ARCHITECTURES = {"arm64-macos", "arm64e-macos"}


@lru_cache(maxsize=None)
def exports(stub):
    """Symbols of a stub, and the libraries it re-exports."""
    symbols, reexports = set(), set()
    for block in re.split(r"\n\s*- targets:", stub.read_text())[1:]:
        targets, _, rest = block.partition("]")
        if not ARCHITECTURES & {target.strip(" [") for target in targets.replace("\n", " ").split(",")}:
            continue
        for name, body in re.findall(r"\b(symbols|weak-symbols|libraries):\s*\[(.*?)\]", rest, re.S):
            values = {value.strip().strip("'\"") for value in body.replace("\n", " ").split(",")}
            (reexports if name == "libraries" else symbols).update(values)
    return symbols, reexports


def linked_symbols(sdk, stubs):
    found, seen = set(), set()
    while stubs:
        stub = stubs.pop()
        if stub in seen or not stub.is_file():
            continue
        seen.add(stub)
        symbols, reexports = exports(stub)
        found |= symbols
        for name in reexports:
            path = sdk / name.lstrip("/")
            stubs.append(path.with_name(path.name.removesuffix(".dylib") + ".tbd"))
    return found


def linked_stubs(selected, sdk):
    stubs, flags = [sdk / "usr/lib/libSystem.tbd"], list(selected.get("linker_opts", ["-framework", selected["framework"]]))
    while flags:
        flag = flags.pop(0)
        if flag == "-framework":
            name = flags.pop(0)
            stubs.append(sdk / f"System/Library/Frameworks/{name}.framework/{name}.tbd")
        else:
            stubs.append(sdk / f"usr/lib/lib{flag.removeprefix('-l')}.tbd")
    missing = [str(stub) for stub in stubs if not stub.is_file()]
    if missing:
        raise RuntimeError(f"No stub library: {missing}")
    return stubs


def locations(value):
    if isinstance(value, dict):
        if "line" in value or "file" in value or "offset" in value:
            yield value
        for key, child in value.items():
            if key != "includedFrom":
                yield from locations(child)
    elif isinstance(value, list):
        for child in value:
            yield from locations(child)


def declared_functions(module, selected, sdk):
    """Functions without a body in the module's own headers, with their linker names."""
    definition = Path(module, "build/generated", f"{module}.def").read_text()
    properties = dict(line.split(" = ", 1) for line in definition.splitlines() if " = " in line)
    skipped = set(properties.get("excludedFunctions", "").split())
    root = header_root(selected, sdk)
    own = {str((root / name).resolve()) for name in [*selected.get("headers", [selected["header"]]), *selected.get("included_headers", [])]}
    with tempfile.TemporaryDirectory() as temporary:
        source = Path(temporary) / "module.c"
        source.write_text("".join(f"#include <{name}>\n" for name in properties["headers"].split()))
        flags = [flag.replace("-I=", f"-I{sdk}") for flag in properties.get("compilerOpts", "").split()]
        dump = subprocess.run(["xcrun", "clang", "-target", TARGETS["macos_arm64"], "-isysroot", str(sdk), *flags, "-w", "-Xclang", "-ast-dump=json",
                               "-fsyntax-only", str(source)], capture_output=True, text=True)
    if dump.returncode:
        raise RuntimeError(f"{module}: {dump.stderr[-2000:]}")
    found, inline, file = {}, set(), None
    for node in json.loads(dump.stdout)["inner"]:
        # clang names a file only when it differs from the previous location, in document order.
        own_location, declared_in = node.get("loc", {}), None
        for location in locations(node):
            file = location.get("file", file)
            if location is own_location.get("expansionLoc", own_location):
                declared_in = file
        if node["kind"] != "FunctionDecl" or not declared_in or str(Path(declared_in).resolve()) not in own:
            continue
        kinds = {child["kind"] for child in node.get("inner", [])}
        if "CompoundStmt" in kinds:
            inline.add(node["name"])
        elif node["name"] not in skipped and not node["name"].startswith("__builtin_") and "UnavailableAttr" not in kinds:
            found[node["name"]] = node.get("mangledName", node["name"])
    return {name: symbol for name, symbol in found.items() if name not in inline}


def unexported(module, selected, sdk):
    available = linked_symbols(sdk, linked_stubs(selected, sdk))
    functions = declared_functions(module, selected, sdk)
    return len(functions), sorted(name for name, symbol in functions.items() if symbol not in available and f"_{symbol}" not in available)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--write", action="store_true")
    args = parser.parse_args()
    catalog, reviewed = json.loads(CATALOG.read_text()), json.loads(UNEXPORTED.read_text())
    sdk = Path(subprocess.check_output(["xcrun", "--sdk", "macosx", "--show-sdk-path"], text=True).strip())
    total, findings = 0, {}
    with ThreadPoolExecutor(2) as pool:
        for module, (count, names) in zip(catalog, pool.map(lambda item: unexported(*item, sdk), catalog.items())):
            total += count
            if names:
                findings[module] = names
                print(f"{module}: {len(names)} of {count} functions have no symbol: {' '.join(names[:8])}")
    if args.write:
        merged = {module: sorted({*reviewed.get(module, []), *findings.get(module, [])}) for module in catalog if module in reviewed or module in findings}
        UNEXPORTED.write_text(json.dumps(merged, indent=2) + "\n")
    elif findings:
        raise SystemExit("Unexported functions; review them and run with --write")
    print(f"PASS: {total} functions checked" if not findings else f"{total} functions checked, {sum(map(len, findings.values()))} added")


if __name__ == "__main__":
    main()
