"""Check A1 without launching the Java toolchain, Minecraft or any downloaded code."""
from collections import Counter
import csv
from pathlib import Path
import re
from string import Template
import tomllib

import tree_sitter_java
from tree_sitter import Language, Parser

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "src/main"
AUDIT = ROOT / "docs/audit"


def require(condition, reason):
    if not condition:
        raise ValueError(reason)


def rows(name):
    with (AUDIT / (name + ".tsv")).open(encoding="utf-8") as stream:
        return list(csv.DictReader(stream, delimiter="\t", quoting=csv.QUOTE_NONE))


def compare_ids(label, expected, actual):
    base, current = Counter(expected), Counter(actual)
    require(base == current, f"{label}: missing {base - current}, unexpected {current - base}")
    require(all(n == 1 for n in current.values()), f"Duplicate {label} ID")
    print(f"{label}: {len(current)} unique entries")


def check_metadata():
    params = dict(line.split("=", 1) for line in (ROOT / "gradle.properties").read_text().splitlines()
                  if "=" in line and not line.startswith("#"))
    template = (SRC / "resources/META-INF/neoforge.mods.toml").read_text(encoding="utf-8")
    meta = tomllib.loads(Template(template).substitute(params))
    mod = meta["mods"][0]
    require(mod["modId"] == "ageofminecraft" and mod["version"] == params["mod_version"], "Mod identity mismatch")
    deps = {d["modId"]: d["versionRange"] for d in meta["dependencies"][mod["modId"]]
            if d["type"] == "required" and d["side"] == "BOTH"}
    require(deps.get("minecraft") == "[1.21.1]", "Unexpected Minecraft range")
    require(deps.get("neoforge") == f'[{params["neo_version"]},21.2)', "Unexpected NeoForge range")
    return params


def check_sources(params):
    parser = Parser(Language(tree_sitter_java.language()))
    root = SRC / "java"
    for file in root.rglob("*.java"):
        raw = file.read_bytes()
        require(not parser.parse(raw).root_node.has_error, f"Java syntax: {file}")
        package = ".".join(file.relative_to(root).parts[:-1])
        require(f"package {package};" in raw.decode(), f"Package mismatch: {file}")
        if "client" not in package.split("."):
            require(not re.search(rb"net\.(?:minecraft|neoforged\.neoforge)\.client\.", raw),
                    f"Review client reference in common source: {file}")

    main = root / params["mod_group_id"].replace(".", "/")
    entry = (main / "EngenderMod.java").read_text()
    require(f'MOD_ID = "{params["mod_id"]}"' in entry and "@Mod(EngenderMod.MOD_ID)" in entry,
            "Java and TOML mod IDs differ")
    registry = main / "registry"
    sounds = (registry / "EngenderSounds.java").read_text()
    expected = [r["proposedId"] for r in rows("sounds")]
    actual = [params["mod_id"] + ":" + x for x in re.findall(r'= sound\("([^"]+)"\)', sounds)]
    compare_ids("Sounds", expected, actual)
    require(all(re.fullmatch(r"[a-z0-9_.-]+:[a-z0-9_./-]+", x) for x in actual), "Invalid sound ID")
    rules = (registry / "EngenderGameRules.java").read_text()
    compare_ids("Rules", [r["key"].strip('"') for r in rows("rules") if r["operation"] == "addGameRule"],
                re.findall(r'\("([^"]+)", Category\.', rules))
    attrs = (registry / "EngenderAttributes.java").read_text()
    compare_ids("Custom attributes", ["vigor", "strength", "stamina", "intelligence", "dexterity", "agility", "fittness"],
                re.findall(r'= (?:stat|ranged)\("([^"]+)"', attrs))
    regs = (registry / "EngenderRegistries.java").read_text()
    declared = re.findall(r'\b([A-Z_]+)\s*=\s*DeferredRegister\.', regs)
    compare_ids("Bus bindings", [*declared, "EngenderAttributes.REGISTRY", "EngenderSounds.REGISTRY"],
                re.findall(r'([\w.]+)\.register\(modBus\)', regs))


def check_baseline():
    classes = rows("classes")
    require(len(classes) == 528 and len({r["source"] for r in classes}) == 425, "Unexpected class inventory")
    for name, key, count in [("entities", "proposedId", 69), ("items", "name", 198),
                             ("resources", "proposedTarget", 850), ("sounds", "proposedId", 78)]:
        data = rows(name)
        require(len(data) == len({r[key] for r in data}) == count, f"Missing or duplicate {name} entries")
    require(all(int(r["ClientProxyLine"]) > 0 for r in rows("entities")), "Missing legacy renderer binding")
    require(all(re.fullmatch("[a-f0-9]{64}", r["upstreamSHA256"]) for r in rows("resources")),
            "Invalid resource digest")


if __name__ == "__main__":
    check_baseline()
    check_sources(check_metadata())
    print("Static checks passed. This command does not compile or run the game.")
