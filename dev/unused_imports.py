import re, sys, pathlib
for path in sys.argv[1:]:
    src = pathlib.Path(path).read_text(encoding='utf-8')
    lines = src.splitlines()
    body = "\n".join(l for l in lines if not l.startswith("import "))
    for l in lines:
        m = re.match(r"import\s+([\w.]+)(?:\s+as\s+(\w+))?$", l.strip())
        if not m: continue
        name = m.group(2) or m.group(1).split(".")[-1]
        if name in ("*", "getValue", "setValue", "provideDelegate"): continue
        if not re.search(r"(?<![\w])" + re.escape(name) + r"(?![\w])", body):
            print(f"{path}: {l.strip()}")
