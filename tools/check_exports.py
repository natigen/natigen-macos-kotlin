#!/usr/bin/env python3
"""Check that every C function and Objective-C class a module declares is exported by the libraries it links, against the SDK's .tbd stubs.

A function without a symbol compiles and only fails in the user's own link, so the generator excludes those listed in
unexported_functions.json. --write adds new findings to that file for review; without it any finding fails.
A class cannot be excluded, so a class without a symbol always fails.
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

CLASS = "_OBJC_CLASS_$_"
ARCHITECTURES = {"arm64-macos", "arm64e-macos"}


@lru_cache(maxsize=None)
def exports(stub):
    """Symbols of a stub, and the libraries it re-exports."""
    symbols, reexports = set(), set()
    for block in re.split(r"\n\s*- targets:", stub.read_text())[1:]:
        targets, _, rest = block.partition("]")
        if not ARCHITECTURES & {target.strip(" [") for target in targets.replace("\n", " ").split(",")}:
            continue
        for name, body in re.findall(r"\b(symbols|weak-symbols|objc-classes|libraries):\s*\[(.*?)\]", rest, re.S):
            values = {value.strip().strip("'\"") for value in body.replace("\n", " ").split(",")}
            if name == "objc-classes":
                values = {CLASS + value for value in values}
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
        if flag in ("-framework", "-weak_framework"):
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


def properties_of(module):
    definition = Path(module, "build/generated", f"{module}.def").read_text()
    return dict(line.split(" = ", 1) for line in definition.splitlines() if " = " in line)


def clang(module, selected, sdk, body, *arguments):
    """Compile the module's headers, followed by the body, with the options of its definition."""
    properties = properties_of(module)
    flags = [flag.replace("-I=", f"-I{sdk}") for flag in properties.get("compilerOpts", "").split()]
    with tempfile.TemporaryDirectory() as temporary:
        source = Path(temporary) / ("module.m" if selected.get("language") == "objc" else "module.c")
        source.write_text("".join(f"#include <{name}>\n" for name in properties["headers"].split()) + body)
        return subprocess.run(["xcrun", "clang", "-target", TARGETS["macos_arm64"], "-isysroot", str(sdk), *flags, *arguments,
                               "-fsyntax-only", str(source)], capture_output=True, text=True)


def unavailable(module, selected, sdk, expressions):
    """Names that the headers mark unavailable on macOS, or only declare forward there: cinterop leaves those out itself."""
    if not expressions:
        return set()
    body = "void probe(void) {\n" + "".join(f"(void){expression};\n" for expression in expressions.values()) + "}\n"
    errors = clang(module, selected, sdk, body, "-ferror-limit=0", "-Werror=receiver-forward-class").stderr
    names = re.findall(r"error: (?:receiver )?'(\w+)' is (?:unavailable|a forward class)", errors)
    return {name for name in names if name in expressions}


def declared(module, selected, sdk):
    """Functions without a body and classes in the module's own headers, with their linker names."""
    objc = selected.get("language") == "objc"
    skipped = set(properties_of(module).get("excludedFunctions", "").split())
    root = header_root(selected, sdk)
    own = {str((root / name).resolve()) for name in [*selected.get("headers", [selected["header"]]), *selected.get("included_headers", [])]}
    # The AST does not tell "@class Name;" from a definition.
    defined = {name for path in own for name in re.findall(r"@interface\s+(\w+)\s*[:<]", Path(path).read_text(errors="replace"))} if objc else set()
    dump = clang(module, selected, sdk, "", "-w", "-Xclang", "-ast-dump=json")
    if dump.returncode:
        raise RuntimeError(f"{module}: {dump.stderr[-2000:]}")
    functions, classes, inline, file = {}, {}, set(), None
    for node in json.loads(dump.stdout)["inner"]:
        # clang names a file only when it differs from the previous location, in document order.
        own_location, declared_in = node.get("loc", {}), None
        for location in locations(node):
            file = location.get("file", file)
            if location is own_location.get("expansionLoc", own_location):
                declared_in = file
        if node["kind"] not in ("FunctionDecl", "ObjCInterfaceDecl") or not declared_in or str(Path(declared_in).resolve()) not in own:
            continue
        kinds = {child["kind"] for child in node.get("inner", [])}
        if node["kind"] == "ObjCInterfaceDecl":
            if node["name"] in defined:
                classes[node["name"]] = CLASS + node["name"]
        elif "CompoundStmt" in kinds:
            inline.add(node["name"])
        elif node["name"] not in skipped and not node["name"].startswith("__builtin_") and "UnavailableAttr" not in kinds:
            functions[node["name"]] = node.get("mangledName", node["name"])
    return {name: symbol for name, symbol in functions.items() if name not in inline}, classes


def unexported(module, selected, sdk):
    available = linked_symbols(sdk, linked_stubs(selected, sdk))
    functions, classes = declared(module, selected, sdk)

    def without_symbol(declarations):
        return sorted(name for name, symbol in declarations.items() if symbol not in available and f"_{symbol}" not in available)
    missing_functions, missing_classes = without_symbol(functions), without_symbol(classes)
    hidden = unavailable(module, selected, sdk, {name: f"&{name}" for name in missing_functions} | {name: f"[{name} class]" for name in missing_classes})
    return (len(functions), [name for name in missing_functions if name not in hidden],
            len(classes), [name for name in missing_classes if name not in hidden])


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--write", action="store_true")
    args = parser.parse_args()
    catalog, reviewed = json.loads(CATALOG.read_text()), json.loads(UNEXPORTED.read_text())
    sdk = Path(subprocess.check_output(["xcrun", "--sdk", "macosx", "--show-sdk-path"], text=True).strip())
    total, total_classes, findings, missing_classes = 0, 0, {}, []
    with ThreadPoolExecutor(2) as pool:
        for module, (count, names, class_count, class_names) in zip(catalog, pool.map(lambda item: unexported(*item, sdk), catalog.items())):
            total += count
            total_classes += class_count
            missing_classes += [f"{module}.{name}" for name in class_names]
            if names:
                findings[module] = names
                print(f"{module}: {len(names)} of {count} functions have no symbol: {' '.join(names[:8])}")
    if missing_classes:
        raise SystemExit(f"Classes without a symbol: {' '.join(missing_classes)}")
    if args.write:
        merged = {module: sorted({*reviewed.get(module, []), *findings.get(module, [])}) for module in catalog if module in reviewed or module in findings}
        UNEXPORTED.write_text(json.dumps(merged, indent=2) + "\n")
    elif findings:
        raise SystemExit("Unexported functions; review them and run with --write")
    print(f"PASS: {total} functions and {total_classes} classes checked" if not findings else f"{total} functions checked, {sum(map(len, findings.values()))} added")


if __name__ == "__main__":
    main()
