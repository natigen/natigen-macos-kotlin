#!/usr/bin/env python3
"""Generate a reviewed public framework's cinterop definition from a local SDK."""
import argparse
import json
import subprocess
import sys
import tempfile
from pathlib import Path

CATALOG = Path(__file__).with_name("frameworks.json")
# Declared in a header, exported by no library: a call would only fail in the user's own link. See check_exports.py.
UNEXPORTED = Path(__file__).with_name("unexported_functions.json")
# Oldest macOS that Kotlin/Native 2.5.0 builds for. Natigen warns about every API that is newer.
MINIMUM_MACOS = "12.0"
TARGETS = {"macos_arm64": "arm64-apple-macos", "macos_x64": "x86_64-apple-macos"}


def header_filter(selected):
    """Name exactly the reviewed headers, so a module never takes a header owned by another module or platform.*.

    cinterop matches the name as spelled in the #include. Framework headers include each other as
    <Framework/name.h>, while Natigen lists its inputs by the bare name.
    """
    # Some headers have no include guard, so they cannot be inputs next to the header that includes them.
    headers = [*selected.get("headers", [selected["header"]]), *selected.get("included_headers", [])]
    names = set(headers)
    if selected.get("header_root") != "sdk_include":
        names |= {f"{selected['framework'].split('/')[-1]}/{name}" for name in headers}
    return sorted(names)


def portable(definition, sdk, header_names=None):
    """Drop this machine's SDK location: cinterop copies compilerOpts into the published KLIB manifest.

    cinterop always passes the -isysroot of the active SDK itself, and clang resolves "-I=" against it.
    """
    root = sdk.resolve()
    lines, inputs = [], []
    for line in definition.splitlines():
        if line.startswith("compilerOpts = "):
            flags, kept = line.removeprefix("compilerOpts = ").split(), []
            while flags:
                flag = flags.pop(0)
                if flag == "-isysroot":
                    flags.pop(0)
                elif flag.startswith("-I/"):
                    kept.append(f"-I=/{Path(flag[2:]).resolve().relative_to(root)}")
                elif not flag.startswith(("-F/", "--target=")):  # cinterop passes its own target
                    kept.append(flag)
            line = " ".join(["compilerOpts =", *dict.fromkeys(kept)])
        elif line.startswith("headers = "):
            inputs = line.removeprefix("headers = ").split()
        elif header_names and line.startswith("headerFilter = "):
            line = " ".join(["headerFilter =", *sorted({*header_names, *inputs})])
        if str(sdk) in line or str(root) in line or "/Applications/" in line or "/Users/" in line:
            raise RuntimeError(f"Machine path left in definition: {line}")
        lines.append(line)
    return "\n".join(lines) + "\n"


def header_root(selected, sdk):
    """Folder that the module's header names are relative to."""
    if selected.get("header_root") == "sdk_include":
        return sdk / "usr" / "include"
    root = sdk / "System/Library/Frameworks"
    parts = selected["framework"].split("/")
    for part in parts[:-1]:
        root /= f"{part}.framework/Frameworks"
    return root / f"{parts[-1]}.framework/Headers"


def run_worker(natigen, module, driver, headers, sdk, target, compiler_opts, linker_opts, excluded):
    """Ask Natigen for one definition. The request has no package, linker options or functions to leave out."""
    request = {"contract_version": 1, "base_dir": str(sdk), "name": module, "output": "generated", "platforms": {"macos": {
        "driver": driver, "headers": list(map(str, headers)), "sysroot": str(sdk),
        "compiler_options": [f"--target={TARGETS[target]}{MINIMUM_MACOS}", *compiler_opts]}}}
    result = subprocess.run([natigen, "--worker"], input=json.dumps(request), capture_output=True, text=True)
    response = json.loads(result.stdout) if result.stdout.strip() else {}
    for item in response.get("diagnostics", []):
        print(f"{module}: {item['severity']}: {item['message']}", file=sys.stderr)
    if result.returncode:
        raise RuntimeError(f"Natigen worker failed for {module}: {result.stderr.strip()}")
    definition = next(item["content"] for item in response["files"] if item["path"].endswith(f"/{module}.def"))
    return with_options(definition, f"dev.pyrlyn.macos.{module}", linker_opts, excluded)


def with_options(definition, package, linker_opts, excluded):
    lines = []
    for line in definition.splitlines():
        key, _, value = line.partition(" = ")
        if key == "excludedFunctions":
            excluded = [*value.split(), *excluded]
        elif key not in ("package", "linkerOpts"):
            lines.append(line)
    lines += [f"package = {package}", f"linkerOpts = {' '.join(linker_opts)}"]
    if excluded:
        lines.append(f"excludedFunctions = {' '.join(sorted(set(excluded)))}")
    return "\n".join(lines) + "\n"


def generate(module, natigen, target, output, check=False):
    catalog = json.loads(CATALOG.read_text())
    selected = catalog[module]
    sdk = Path(subprocess.check_output(["xcrun", "--sdk", "macosx", "--show-sdk-path"], text=True).strip())
    frameworks = sdk / "System" / "Library" / "Frameworks"
    framework = selected["framework"]
    boundary = sdk / "usr" / "include" if selected.get("header_root") == "sdk_include" else frameworks
    root = header_root(selected, sdk)
    headers = [root / name for name in selected.get("headers", [selected["header"]])]
    if not root.resolve().is_relative_to(boundary.resolve()) or not boundary.resolve().is_relative_to(sdk.resolve()) or not headers or any(not header.is_file() or not header.resolve().is_relative_to(root.resolve()) for header in headers):
        raise RuntimeError(f"Reviewed public header missing: {module}")
    if subprocess.check_output([natigen, "--version"], text=True).strip() != "natigen 0.2.0":
        raise RuntimeError("Expected Natigen 0.2.0")
    output.parent.mkdir(parents=True, exist_ok=True)
    compiler_opts = ["-isysroot", str(sdk), f"-F{frameworks}", *selected.get("compiler_opts", [])]
    include_root = sdk / "usr" / "include"
    for relative in selected.get("sdk_include_dirs", []):
        directory = include_root / relative
        if not directory.is_dir() or not directory.resolve().is_relative_to(include_root.resolve()):
            raise RuntimeError(f"Reviewed SDK include directory missing: {module}")
        compiler_opts.append(f"-I{directory}")
    excluded = [*selected.get("excluded_functions", []), *json.loads(UNEXPORTED.read_text()).get(module, [])]
    linker_opts = selected.get("linker_opts", ["-framework", framework])
    # The Objective-C driver also binds C functions that take a block.
    raw = run_worker(natigen, module, selected.get("language", "c"), headers, sdk, target, compiler_opts, linker_opts, excluded)
    content = portable(raw, sdk, header_filter(selected))
    if not check:
        output.write_text(content)
    elif not output.is_file() or output.read_text() != content:
        raise SystemExit(f"{output} is stale; regenerate it")


def main(default_module=None):
    parser = argparse.ArgumentParser(description=__doc__)
    if default_module is None:
        parser.add_argument("--module", choices=tuple(json.loads(CATALOG.read_text())), required=True)
    parser.add_argument("--natigen", required=True)
    parser.add_argument("--target", choices=tuple(TARGETS), required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    generate(default_module or args.module, args.natigen, args.target, args.output, args.check)


if __name__ == "__main__":
    main()
