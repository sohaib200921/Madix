import sys, re
# ترتيب الاستيرادات على نمط Android Studio: الكل أبجدياً ثم java ثم javax ثم kotlin
def key_group(line):
    name = line[len("import "):].strip()
    if name.startswith("java."): g = 1
    elif name.startswith("javax."): g = 2
    elif name.startswith("kotlin."): g = 3
    else: g = 0
    return (g, name.replace('`', ''))
for p in sys.argv[1:]:
    lines = open(p, encoding='utf-8').read().split('\n')
    idx = [i for i, l in enumerate(lines) if l.startswith('import ')]
    if not idx: continue
    a, b = idx[0], idx[-1]
    block = lines[a:b+1]
    if any(l and not l.startswith('import ') for l in block):
        print("skip (non-import inside block)", p); continue
    imps = sorted(set(l for l in block if l), key=key_group)
    if imps != [l for l in block if l]:
        lines[a:b+1] = imps
        open(p, 'w', encoding='utf-8').write('\n'.join(lines))
        print("sorted", p)
