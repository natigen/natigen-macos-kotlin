#!/usr/bin/env python3
"""Give every public framework and standalone header group of the SDK inventory one final status."""
import argparse
import json
from collections import Counter
from fnmatch import fnmatchcase
from pathlib import Path

ORDER = ("waiting", "generated", "platform", "not-bindable")


def owners(catalog):
    """Map every reviewed header to the module that generates it."""
    found = {}
    for module, item in catalog.items():
        area = "include" if item.get("header_root") == "sdk_include" else f"frameworks/{item['framework']}"
        for name in {*item.get("headers", [item["header"]]), *item.get("included_headers", [])}:
            path = f"{area}/{name}"
            if path in found:
                raise ValueError(f"{path} belongs to both {found[path]} and {module}")
            found[path] = module
    return found


def classify(manifest, catalog, rules):
    generated, used = owners(catalog), set()

    def reviewed(path):
        for index, rule in enumerate(rules):
            if any(fnmatchcase(path, pattern) for pattern in rule["paths"]):
                used.add(index)
                return {"status": rule["status"], "reason": rule["reason"]}
        raise ValueError(f"No final status for {path}")

    def header(path, provided):
        if path in generated:
            return {"status": "generated", "module": generated[path]}
        return {"status": "platform"} if provided else reviewed(path)

    def row(name, headers):
        statuses = Counter(item["status"] for item in headers.values())
        reasons = {}
        for item in headers.values():
            if "reason" in item:
                reasons.setdefault(item["status"], {}).setdefault(item["reason"], 0)
                reasons[item["status"]][item["reason"]] += 1
        return {"name": name, "status": next(status for status in ORDER if statuses[status]), "headers": dict(statuses),
                "modules": sorted({item["module"] for item in headers.values() if "module" in item}), "reasons": reasons}

    frameworks, aliases = [], []
    for entry in manifest["frameworks"]:
        name = entry["framework"]
        if entry["status"] == "alias":
            aliases.append((name, entry["alias_of"]))
            continue
        # The inventory also lists private-named headers; they are never bound.
        names = [item["name"] for item in entry["headers"] if item["status"] == "candidate-not-validated"]
        # A rule for the bare framework name decides the whole framework.
        whole = any(f"frameworks/{name}" in rule["paths"] for rule in rules)
        if whole or entry["status"] == "excluded" or not names:
            result = reviewed(f"frameworks/{name}")
            frameworks.append({"name": name, "status": result["status"], "headers": {result["status"]: len(names)} if names else {},
                               "modules": [], "reasons": {result["status"]: {result["reason"]: len(names)}}})
            continue
        missing = set(entry["headers_without_provider"]["macos_arm64"])
        frameworks.append(row(name, {item: header(f"frameworks/{name}/{item}", item not in missing) for item in names}))
    by_name = {item["name"]: item for item in frameworks}
    frameworks += [{**by_name[target], "name": name, "alias_of": target} for name, target in aliases]

    groups = {}
    for item in manifest["standalone"]["headers"]:
        if item["status"] == "candidate-not-validated":
            name = item["name"]
            groups.setdefault(name.split("/")[0], {})[name] = header(f"include/{name}", bool(item["builtin_header_providers"]["macos_arm64"]))
    stale = [rules[index]["reason"] for index in range(len(rules)) if index not in used]
    if stale:
        raise ValueError(f"Rules that match nothing: {stale}")
    libraries = [row(name, headers) for name, headers in groups.items()]

    def total(rows):
        headers = Counter()
        for item in rows:
            if "alias_of" not in item:
                headers.update(item["headers"])
        return {"rows": len(rows), "status": dict(Counter(item["status"] for item in rows)), "headers": dict(headers)}

    return {"schema": 1, "sdk": manifest["versions"]["sdk"],
            "scope": "Final binding status by header; generated means the whole header went through cinterop, not that every call was run",
            "summary": {"frameworks": total(frameworks), "standalone": total(libraries)},
            "frameworks": sorted(frameworks, key=lambda item: item["name"]), "standalone": sorted(libraries, key=lambda item: item["name"])}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    root = Path(__file__).resolve().parent.parent
    sources = ("inventory/sdk-27.3.json", "tools/frameworks.json", "tools/unbound_headers.json")
    report = classify(*(json.loads((root / name).read_text()) for name in sources))
    output, content = root / "inventory/status.json", json.dumps(report, indent=2, sort_keys=True) + "\n"
    if args.check:
        if output.read_text() != content:
            raise SystemExit("status.json is stale")
    else:
        output.write_text(content)
    print(json.dumps(report["summary"], indent=2))


if __name__ == "__main__":
    main()
