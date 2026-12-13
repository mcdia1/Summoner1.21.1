"""Static inventory for the pinned main snapshot. Never runs Gradle or upstream code."""
from collections import Counter, defaultdict
from pathlib import Path
import re
import subprocess
import sys

import tree_sitter_java
from tree_sitter import Language, Parser

from resources import inventory_resources

BASE = "5972042a900176ce118993269e047df818faf03a"
PACKAGE = "net.minecraft.AgeOfMinecraft"
DEST = Path(__file__).resolve().parents[1] / "docs/audit"
PARSER = Parser(Language(tree_sitter_java.language()))
TYPES = {"class_declaration", "interface_declaration", "enum_declaration", "annotation_type_declaration"}
NBT = re.compile(r"(?:(?:get|set)(?:Byte|ByteArray|Short|Integer|IntArray|Long|LongArray|Float|Double|"
                 r"Boolean|String|Tag|TagList|UniqueId|CompoundTag)|hasKey|hasUniqueId|removeTag)")
EXTERNAL = ("net.endermanofdoom.", "com.", "org.", "javax.", "baubles.")


def write(name, header, rows):
    with (DEST / (name + ".tsv")).open("w", encoding="utf-8", newline="") as out:
        print(*header.split(), sep="\t", file=out)
        for row in sorted(rows):
            assert len(row) == len(header.split()), (header, row)
            print(*(str(x).strip() or "—" for x in row), sep="\t", file=out)


def value(node):
    return " ".join(node.text.decode().split()) if node else ""


def field(node, key):
    return value(node.child_by_field_name(key))


def visit(node, owner="", method=""):
    if node.type in TYPES:
        owner = (owner + "." if owner else "") + field(node, "name")
    if node.type in ("method_declaration", "constructor_declaration"):
        method = field(node, "name")
    yield node, owner, method
    for child in node.named_children:
        yield from visit(child, owner, method)


def components(edges):
    """Tarjan SCCs over file-level potential reference edges."""
    index, low, stack, pending, groups = {}, {}, [], set(), []

    def scan(v):
        low[v] = index[v] = len(index)
        stack.append(v)
        pending.add(v)
        for w in sorted(edges[v]):
            if w not in index:
                scan(w)
                low[v] = min(low[v], low[w])
            elif w in pending:
                low[v] = min(low[v], index[w])
        if low[v] == index[v]:
            group = []
            while True:
                w = stack.pop()
                pending.remove(w)
                group.append(w)
                if w == v:
                    break
            if len(group) > 1:
                groups.append(sorted(group))

    for key in sorted(edges):
        if key not in index:
            scan(key)
    return {k: f"SCC{i}({len(g)})" for i, g in enumerate(sorted(groups), 1) for k in g}


def scan_java(root, files):
    declarations, imports, calls, events, storage, refs, locations = [], [], [], [], [], [], []
    graph, stats, code = {}, {}, {}
    rules = []
    local = {PACKAGE + "." + f[:-5].replace("/", "."): f for f in files}
    for path in files:
        raw = (root / path).read_bytes()
        tree = PARSER.parse(raw)
        unit = tree.root_node
        if unit.has_error:
            raise ValueError(f"Parse error: {path} " + str([
                n.start_point for n, _, _ in visit(unit) if n.is_error or n.is_missing]))
        head = [x for x in unit.named_children if x.type == "package_declaration"]
        package = value(head[0])[8:-1]
        assert package + "." + Path(path).stem in local, path
        imported = {value(n).removeprefix("import ").removesuffix(";"): n.start_point.row + 1
                    for n in unit.named_children if n.type == "import_declaration"}
        imports.extend((path, line, name) for name, line in imported.items())
        known = {s.rsplit(".", 1)[1]: s for s in local if s.rsplit(".", 1)[0] == package
                 or s.rsplit(".", 1)[0] + ".*" in imported}
        known.update({s.rsplit(".", 1)[-1]: s for s in imported if not s.endswith(".*")})
        names = {s.rsplit(".", 1)[-1]: s for s in imported if s.startswith(EXTERNAL)}
        edges, uses = defaultdict(list), defaultdict(set)
        comments = bytearray(raw)
        for n, owner, method in visit(unit):
            kind, line = n.type, n.start_point.row + 1
            if kind.endswith("_comment"):
                for i in range(n.start_byte, n.end_byte):
                    if comments[i] not in (10, 13):
                        comments[i] = 32
            if not owner:
                continue
            if kind in TYPES:
                ext = field(n, "superclass").removeprefix("extends ")
                impl = field(n, "interfaces").removeprefix("implements ")
                for c in n.named_children:
                    if c.type == "extends_interfaces":
                        ext = value(c).removeprefix("extends ")
                declarations.append((path, line, owner, kind.split("_")[0], ext, impl))
            if kind in ("identifier", "type_identifier"):
                sym = value(n)
                qualified = known.get(sym)
                if qualified in local and local[qualified] != path:
                    edges[local[qualified]].append(line)
                if sym in names:
                    step = n.parent
                    member = ""
                    if step.type in ("method_invocation", "field_access"):
                        member = field(step, "name") or field(step, "field")
                    uses[(line, owner, method, names[sym])].add(member or "type/name")
            if kind in ("scoped_type_identifier", "field_access"):
                name = value(n)
                if name in local and local[name] != path:
                    edges[local[name]].append(line)
                if name in {"net.endermanofdoom.mac.internal.music.MusicManager",
                            "baubles.api.IBauble", "baubles.api.BaubleType"}:
                    member = field(n.parent, "name") or field(n.parent, "field")
                    uses[(line, owner, method, name)].add(member or "type/name")
            if kind in ("annotation", "marker_annotation"):
                ann = field(n, "name")
                if ann in {"SubscribeEvent", "Mod.EventHandler", "Mod.EventBusSubscriber", "SideOnly", "Interface"}:
                    target = n.parent.parent
                    events.append((path, line, owner, ann, field(target, "name"), field(target, "parameters")))
            if kind == "method_invocation":
                name = field(n, "name")
                args = n.child_by_field_name("arguments").named_children
                if name == "createKey" and field(n, "object") == "EntityDataManager":
                    storage.append((path, line, owner, "sync", name, field(n.parent, "name"), value(args[-1])))
                if args and field(n, "object").endswith("getGameRules()"):
                    rules.append((path, line, n.start_point.column + 1, method, name, value(args[0])))
                elif args and NBT.fullmatch(name):
                    key = value(args[0]) if args[0].type == "string_literal" else "dynamic"
                    storage.append((path, line, owner, method, name, key, field(n, "object")[:64]))
                if name in {"sendToClients", "findField"}:
                    uses[(line, owner, method, field(n, "object"))].add(name)
            if kind == "object_creation_expression" and field(n, "type").endswith("ResourceLocation"):
                args = n.child_by_field_name("arguments").named_children
                locations.append((path, line, field(n, "type"), [value(a) for a in args]))
        for spec, members in uses.items():
            calls.append((path, *spec, ",".join(sorted(members))))
        graph[path] = set(edges)
        for target, lines in edges.items():
            refs.append((path, target, ",".join(map(str, sorted(set(lines))))))
        text = comments.decode()
        code[path] = text.splitlines()
        client = []
        if re.search(r"net\.(?:minecraft|minecraftforge)\.client\.|org\.lwjgl\.", text):
            client.append("client API")
        if re.search(r"@SideOnly\(Side\.CLIENT\)", text):
            client.append("SideOnly")
        if path.startswith(("models/", "renders/", "gui/", "particles/")) or Path(path).stem in {
                "NexudiumClient", "ClientProxy", "TileEntityRenderBeaconSPC", "ETextures", "EParticle"}:
            client.append("client role")
        reflection = [str(i) for i, s in enumerate(code[path], 1)
                      if re.search(r"Reflection(?:Helper|Util)\.|\.getDeclared\w+\(|\.setAccessible\(|Class\.forName", s)]
        stats[path] = (len(raw.splitlines()), ",".join(client), ",".join(reflection), len(edges))
    cycles = components(graph)
    write("classes", "source line type kind extends implements fileLines clientEvidence reflectionLines references cycle",
          [(*d, *stats[d[0]], cycles.get(d[0], "")) for d in declarations])
    write("imports", "source line import", imports)
    write("external", "source line type method librarySymbol member", calls)
    write("events", "source line type annotation target parameters", events)
    write("rules", "source line column method operation key", rules)
    write("storage", "source line type method operation keyOrField receiverOrSerializer", storage)
    write("references", "source target lines", refs)
    print("files, lines, declarations, edges:", len(files), sum(s[0] for s in stats.values()),
          len(declarations), len(refs))
    print("cycle groups, largest:", len(set(cycles.values())), max(Counter(cycles.values()).values()))
    print("client signals, reflection files:", sum(bool(s[1]) for s in stats.values()),
          sum(bool(s[2]) for s in stats.values()))
    print("events:", Counter(e[3] for e in events))
    print("storage:", Counter("sync" if x[3] == "sync" else "NBT candidate" for x in storage))
    return code, locations


def main():
    repo = Path(sys.argv[1]).resolve()
    def git(*args):
        return subprocess.check_output(["git", "-C", str(repo), *args], text=True).strip()
    if git("rev-parse", "HEAD") != BASE or git("status", "--porcelain", "--", "src"):
        sys.exit("Expected the clean upstream main snapshot " + BASE)
    src = repo / "src/main"
    root = src / "java" / PACKAGE.replace(".", "/")
    files = sorted(p.relative_to(root).as_posix() for p in (src / "java").rglob("*.java"))
    DEST.mkdir(parents=True, exist_ok=True)
    code, locations = scan_java(root, files)
    inventory_resources(src / "resources", code, locations, write)


if __name__ == "__main__":
    main()
