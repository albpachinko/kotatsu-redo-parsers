"""Validate a candidate package before publishing the catalog and versioned JAR."""
import base64, hashlib, json, pathlib, re, shutil, sys, zipfile

directory = pathlib.Path(sys.argv[1])
index = pathlib.Path("index.min.json")
entry, = json.loads(index.read_text())
jar = directory / "Kotatsu-Redo-Grouple.jar"
with zipfile.ZipFile(jar) as archive:
    if archive.testzip() or not archive.read("classes.dex").startswith(b"dex\n"):
        raise ValueError("Invalid DEX archive")
digest = hashlib.sha256(jar.read_bytes()).hexdigest()
sites = {}
def decode(value):
    return base64.b64decode(value, validate=True).decode()
for row in (directory / "catalog.tsv").read_text().splitlines():
    key, title, lang, kind = row.split("\t")
    if key in sites or not re.fullmatch("[A-Z0-9_]+", key) or not decode(title).strip():
        raise ValueError("Malformed source or duplicate ID")
    sites[key] = dict(runtimeKey=key, name=decode(title), lang=decode(lang), contentType=kind)
required = {"SEIMANGA", "MINTMANGA", "READMANGA_RU", "USAGI", "ALLHENTAI", "SELFMANGA"}
if required - sites.keys() or len(sites) < len(entry["sources"])*0.95:
    raise ValueError("Missing Grouple sites or excessive catalog loss")
print("Verified", len(sites), "sources", digest)
if sys.argv[2:] == ["--check"]:
    sys.exit(0)
tree, rev = sys.argv[2:]
if not all(re.fullmatch("[a-f0-9]{40}", s) for s in (tree, rev)):
    raise ValueError("Invalid revision")
if tree == pathlib.Path("kototoro/sources.tree").read_text().strip():
    raise ValueError("No source changes")
code = entry["code"] + 1
version = f"1.0.{code}"
name = f"Kotatsu-Redo-Grouple-{version}.jar"
entry.update(apk=name,version=version,code=code,sha256=digest,sources=list(sites.values()))
shutil.copyfile(jar, pathlib.Path("apk") / name)
shutil.copyfile(jar, "dist/Kotatsu-Redo-Grouple.jar")
index.write_text(json.dumps([entry], ensure_ascii=False, separators=(",", ":"))+"\n")
pathlib.Path("kototoro/sources.tree").write_text(tree+"\n")
pathlib.Path("kototoro/upstream.txt").write_text(rev+"\n")
