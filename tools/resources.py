"""Registration and resource cross-checks specific to the pinned Engender tree."""
from collections import Counter, defaultdict
from hashlib import sha256
import json
import re

MOD = "ageofminecraft"
ASSETS = "assets/" + MOD + "/"
DATA = {"advancements": "advancement", "loot_tables": "loot_table", "recipes": "recipe"}


def matches(code, path, pattern):
    for line, text in enumerate(code[path], 1):
        for m in re.finditer(pattern, text):
            yield line, *m.groups()


def entities(code, write):
    renders = defaultdict(list)
    for line, entity, renderer in matches(code, "ClientProxy.java",
            r"registerEntityRenderingHandler\((\w+)\.class,\s*manager -> new (\w+)"):
        renders[entity].append((line, renderer))
    rows = []
    for line, egg, entity, legacy, distance in matches(code, "registry/EEntity.java",
            r'createEntity(WithEgg)?\((\w+)\.class,\s*"([^"]+)",.*?\s(\d+)\);'):
        sources = [p for p in code if p.endswith("/" + entity + ".java")]
        assert len(sources) == 1, entity
        for binding, renderer in renders.pop(entity, [(0, "MISSING")]):
            path = "renders/" + renderer + ".java"
            visual = set()
            if path in code:
                visual.update(name for _, name in matches(code, path, r"new ((?:Layer|Model)\w+)"))
            rows.append((line, sources[0], legacy, MOD + ":" + legacy.lower(), bool(egg), distance,
                         binding, renderer, ",".join(sorted(visual)), "NOT_STARTED"))
    write("entities", "EEntityLine source oldName proposedId egg trackingBlocks ClientProxyLine renderer "
                      "directModelOrLayer targetStatus", rows)
    print("entities, eggs, renderers without registration:", len(rows), sum(r[4] for r in rows), dict(renders))
    print("missing renderer:", [r[1] for r in rows if not r[6]])


def items(code, write, refs):
    path = "registry/EItem.java"
    names = {}
    for line, field, cls, arg in matches(code, path, r'^\s*(\w+)\s*=\s*new (\w+)\((.*)'):
        literal = re.search(r'"([a-z0-9_]+)"', arg)
        source = "items/" + cls + ".java"
        fixed = list(matches(code, source, r'setRegistryName\("([^"]+)"')) if source in code else []
        if fixed:
            lineno, key = fixed[0]
            loc = f"{source}:{lineno}"
        elif literal and cls in {"ItemManaCollector", "ItemCleaver", "ItemFusion", "ItemFusionMCSM", "ItemLearningBook", "ItemSimpleFoiled"}:
            key, loc = literal[1], f"{path}:{line}"
        else:
            key, loc = "dynamic", f"{path}:{line}"
        names[field] = (cls, key, loc)
    rows = []
    for line, field in matches(code, path, r"GameData\.register_impl\((\w+)\)"):
        cls, key, loc = names[field]
        rows.append((line, field, cls, key, loc))
        refs[ASSETS + f"models/item/{key}.json"].add(f"{path}:{line} (ID candidate)")
    write("items", "EItemLine field type name nameSource", rows)
    print("item registrations, distinct IDs, dynamic:", len(rows), len({r[3] for r in rows}),
          [r for r in rows if r[3] == "dynamic"])


def sound_events(root, code, write, refs):
    raw = (root / ASSETS / "sounds.json").read_text(encoding="utf-8-sig")
    duplicates = set()

    def object_pairs(pairs):
        obj = {}
        for key, val in pairs:
            if key in obj:
                duplicates.add(key)
            obj[key] = val
        return obj

    events = json.loads(raw, object_pairs_hook=object_pairs)
    rows, expected = [], set()
    normalized = {k.lower(): k for k in events}
    assert len(normalized) == len(events), "Case-insensitive sound event collision"
    for line, key in matches(code, "registry/ESound.java", r'registerSound\("([^"]+)"'):
        expected.add(key.lower())
        rows.append((line, key, MOD + ":" + key.lower(), normalized.get(key.lower(), "")))
        refs[ASSETS + "sounds.json"].add(f"ESound:{line}")
    write("sounds", "ESoundLine oldName proposedId soundsJsonKey", rows)
    for key, event in events.items():
        for spec in event.get("sounds", []):
            if isinstance(spec, dict) and spec.get("type") == "event":
                continue
            name = spec if isinstance(spec, str) else spec["name"]
            if name.startswith(MOD + ":"):
                refs[ASSETS + "sounds/" + name.split(":")[1] + ".ogg"].add(f"sounds.json#{key}")
    print("sound registrations, unique, JSON, duplicate keys:", len(rows), len(expected), len(events), duplicates)
    print("sounds absent from JSON:", sorted(expected - normalized.keys()))
    print("sounds absent from ESound:", sorted(normalized.keys() - expected))


def location(args):
    parts = []
    for token in args:
        values = []
        for item in token.split(" + "):
            if item == "EngenderMod.MODID":
                values.append(MOD)
            elif re.fullmatch(r'"[^"]*"', item):
                values.append(item[1:-1])
            else:
                values.append("{" + item.split("(")[0] + "}")
        parts.append("".join(values))
    result = ":".join(parts)
    return result if ":" in result or "{" in result else "minecraft:" + result


def target(path):
    if path == "mcmod.info":
        return "META-INF/neoforge.mods.toml", "replace metadata"
    if not path.startswith(ASSETS):
        return path, "check metadata usage"
    category, _, sub = path[len(ASSETS):].partition("/")
    if category in DATA:
        return f"data/{MOD}/{DATA[category]}/{sub.lower()}", "update schema and IDs"
    if category == "lang":
        return path.lower().removesuffix(".lang") + ".json", "convert keys / UTF-8 JSON"
    if category in ("models", "blockstates"):
        return path.lower(), "verify geometry, predicates and variants"
    if category == "textures":
        return path.lower(), "verify UV, atlas and animation"
    return path.lower(), "verify sound event and OGG"


def inventory_resources(root, code, locations, write):
    refs = defaultdict(set)
    entities(code, write)
    items(code, write, refs)
    sound_events(root, code, write, refs)
    java = []
    for path, line, kind, args in locations:
        key = location(args[:1] if kind.endswith("ModelResourceLocation") else args)
        dynamic = "{" in key
        check = "dynamic" if dynamic else "verify ID"
        if key.startswith("minecraft:textures/"):
            check = "verify vanilla"
        if key.startswith(MOD + ":") and not dynamic:
            sub = key.split(":", 1)[1]
            if sub.startswith("particles/"):
                sub = "textures/" + sub + ".png"
            if sub.endswith(".png"):
                refs[ASSETS + sub].add(f"{path}:{line}")
                check = "in tree" if (root / ASSETS / sub).is_file() else "missing"
        java.append((path, line, kind, key, check))
    write("locations", "source line type originalOrPattern evidence", java)
    print("locations:", Counter(row[-1] for row in java))
    for line, key in matches(code, "registry/ETextures.java", r'textureErasure = "(.*?)"'):
        refs[ASSETS + "textures/" + key + ".png"].add(f"ETextures:{line}")
    for line, key in matches(code, "registry/ELoot.java", r'register\("([^"]+)"'):
        refs[ASSETS + "loot_tables/" + key + ".json"].add(f"ELoot:{line}")
    for line, key in matches(code, "registry/EBlock.java", r'setRegistryName\("([^"]+)"'):
        for category in ("blockstates", "models/item"):
            refs[ASSETS + category + "/" + key + ".json"].add(f"EBlock:{line}")
    for key in ("de_DE", "en_US"):
        refs[ASSETS + "lang/" + key + ".lang"].add("TranslateUtil / external.tsv")
    refs["mcmod.info"].add("Forge metadata")
    refs["engendermodlogo.png"].add("mcmod.info#logoFile")
    files = {p.relative_to(root).as_posix(): p for p in root.rglob("*") if p.is_file()}
    for path, file in files.items():
        if path.endswith((".json", ".mcmeta")):
            data = json.loads(file.read_text(encoding="utf-8-sig"))
            if path.startswith(ASSETS + "models/"):
                for name in data.get("textures", {}).values():
                    if isinstance(name, str) and name.startswith(MOD + ":"):
                        refs[ASSETS + "textures/" + name.split(":")[1] + ".png"].add(path)
    manifest = []
    for path, file in files.items():
        dest, change = target(path)
        state = "REPLACE" if path == "mcmod.info" else "WAITING_RESOURCE"
        manifest.append((path, ", ".join(sorted(refs[path])), file.suffix[1:], dest, change,
                         "metadata" if state == "REPLACE" else "verify startup", state,
                         sha256(file.read_bytes()).hexdigest()))
    write("resources", "source references kind proposedTarget conversion blocker status upstreamSHA256", manifest)
    missing = [(p, ", ".join(sorted(v))) for p, v in refs.items() if p not in files]
    write("unmatched", "candidate references", missing)
    print("resources, distinct proposed paths, unmatched:", len(files), len({r[3] for r in manifest}), len(missing))
    for path, expr in [("blocks/MobSpawnerRecipes.java", r"addSmelting\(EItem\."),
                       ("registry/EBlock.java", r"GameData\.register_impl\("),
                       ("registry/ELoot.java", r'register\("')]:
        print(path, len(list(matches(code, path, expr))))
