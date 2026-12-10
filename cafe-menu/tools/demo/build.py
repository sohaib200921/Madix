"""Builds app/templates/demo from tools/demo/menu.json and the cut-out photos.

usage: python build.py <cutouts-dir>
Each photo folder holds orig.jpg, mask.png and crop.json (from the cut-out step).
"""
import json, os, shutil, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
sys.path.insert(0, HERE)
import render  # noqa: E402  (same image model as the dashboard editor)

CUT = sys.argv[1]
render.CUT = CUT
OUT = os.path.join(ROOT, 'app', 'templates', 'demo')
ADJUST = {'brightness': 0, 'contrast': 6, 'saturation': 8, 'warmth': 0, 'sharpness': 15, 'exposure': 0}

menu = json.load(open(os.path.join(HERE, 'menu.json')))
if os.path.isdir(OUT):
    shutil.rmtree(OUT)
os.makedirs(os.path.join(OUT, 'media'))

def opt_group(g, n):
    return {'id': 'g%d' % n, 'name_ar': g['name_ar'], 'name_en': g['name_en'], 'multi': g['multi'],
            'choices': [{'id': 'c%d_%d' % (n, k), 'name_ar': c['name_ar'], 'name_en': c['name_en'], 'price': c['price']}
                        for k, c in enumerate(g['choices'])]}

cats = []
cat_ids = {}
for n, c in enumerate(menu['categories'], 1):
    cat_ids[c['key']] = n
    cats.append({'id': n, 'name_ar': c['name_ar'], 'name_en': c['name_en'], 'desc_ar': '', 'desc_en': '',
                 'icon': c['icon'], 'sort': n, 'visible': 1})

media, items = [], []
keys = {it['key']: i + 1 for i, it in enumerate(menu['items'])}
sort = {}
for i, it in enumerate(menu['items'], 1):
    photo = it['photo']
    crop = json.load(open(os.path.join(CUT, photo, 'crop.json')))['crop']
    edit = {'cutout': True, 'shape': 'square', 'crop': crop, 'adjust': ADJUST, 'flip': False, 'shadow': True}
    d = os.path.join(OUT, 'media', str(i))
    os.makedirs(d)
    render.render(photo, edit, 1200).save(os.path.join(d, '1200.webp'), 'WEBP', quality=86, method=6)
    o = Image.open(os.path.join(CUT, photo, 'orig.jpg')).convert('RGB')
    m = Image.open(os.path.join(CUT, photo, 'mask.png')).convert('L')
    if max(o.size) > 1400:
        o.thumbnail((1400, 1400), Image.LANCZOS)
        m = m.resize(o.size, Image.LANCZOS)
    o.save(os.path.join(d, 'orig.jpg'), quality=82, optimize=True, progressive=True)
    m.save(os.path.join(d, 'mask.png'), optimize=True)
    media.append({'id': i, 'kind': 'item', 'cutout': 1, 'shape': 'square', 'edit': edit})

    groups = []
    for g in it.get('options', []):
        groups.append(opt_group(menu[g], len(groups) + 1))
    for g in it.get('options_custom', []):
        groups.append(opt_group({'name_ar': g['name_ar'], 'name_en': g['name_en'], 'multi': g['multi'],
                                 'choices': [{'name_ar': a, 'name_en': b, 'price': p} for a, b, p in g['choices']]}, len(groups) + 1))
    data = {
        'sizes': [{'id': 's%d' % k, 'name_ar': a, 'name_en': b, 'price': p} for k, (a, b, p) in enumerate(it.get('sizes', []))],
        'options': groups, 'notes': it.get('notes', {}), 'allergens': it.get('allergens', []), 'tags': it.get('tags', []),
        'calories': it.get('calories'), 'caffeine': it.get('caffeine'), 'prep': it.get('prep'),
        'pairing_id': keys.get(it.get('pair')) if it.get('pair') else None,
    }
    cid = cat_ids[it['cat']]
    sort[cid] = sort.get(cid, 0) + 1
    items.append({'id': i, 'category_id': cid, 'name_ar': it['name_ar'], 'name_en': it['name_en'],
                  'desc_ar': it['desc_ar'], 'desc_en': it['desc_en'],
                  'price': it.get('price') if not it.get('sizes') else it['sizes'][0][2],
                  'old_price': it.get('old_price'), 'data': data, 'media_id': i, 'sort': sort[cid],
                  'visible': 1, 'available': 1, 'featured': 1})
    print('item', i, it['key'], flush=True)

out = {
    'format': 'cafe-menu-export', 'version': 1, 'title_ar': menu['title_ar'], 'title_en': menu['title_en'],
    'cafe': {'name_ar': menu['cafe']['name_ar'], 'name_en': menu['cafe']['name_en'],
             'settings': menu['cafe']['settings'], 'theme': menu['cafe']['theme']},
    'categories': cats, 'items': items, 'media': media,
    'offers': [dict(o, visible=1, sort=n) for n, o in enumerate(menu['offers'])],
}
json.dump(out, open(os.path.join(OUT, 'template.json'), 'w'), ensure_ascii=False, indent=1)
total = sum(os.path.getsize(os.path.join(dp, f)) for dp, _, fs in os.walk(OUT) for f in fs)
print('done', len(items), 'items', round(total / 1048576, 1), 'MB')
