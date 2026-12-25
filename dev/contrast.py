"""تباين كل نص مرسوم في صور الجولة، من بكسلات الصورة نفسها (فوق الزجاج لا تكفي قيمة اللون في الشيفرة).

    TOUR_TEXTS=1 TOUR_PARTS=1 ./gradlew :app:recordRoborazziDebug --tests '*TourPart*' -Pforks=3 ...
    python3 dev/contrast.py android/app/build/shots/tour/light [أسماء شاشات]

يحتاج numpy وPillow. تنبيهات كاذبة معروفة: ما خلف القائمة الجانبية (menu*)، وما يتلاشى عند حافة الشاشة
أو تحت شريط الأزرار، ومعاينة صفحة الدخول (login-page*)، والمعطّل.
"""
import collections, glob, os, sys
from multiprocessing import Pool

import numpy as np
from PIL import Image


def luminance(rgb):
    x = rgb.astype(np.float32) / 255
    x = np.where(x <= .04045, x / 12.92, ((x + .055) / 1.055) ** 2.4)
    return x @ np.array([.2126, .7152, .0722], np.float32)


def ratio(a, b):
    return (max(a, b) + .05) / (min(a, b) + .05)


def overlap(a, b):
    return min(a[2], b[2]) - max(a[0], b[0]) > 4 and min(a[3], b[3]) - max(a[1], b[1]) > 4


def hexa(pixels):
    return '#%02X%02X%02X' % tuple(np.median(pixels, 0).astype(int))


def screen(path):
    name = os.path.basename(path)[:-4]
    image = np.asarray(Image.open(path[:-4] + '.png').convert('RGB'))
    height, width, _ = image.shape
    rows = [line.rstrip('\n').split('\t') for line in open(path, encoding='utf-8')]
    rows = [r for r in rows if len(r) >= 7 and r[6].strip()]
    boxes = [[float(v) for v in r[:4]] for r in rows]
    weak = []
    for i, (row, box) in enumerate(zip(rows, boxes)):
        # نص رُسم فوقه نص بعده: مرّ تحت شريط الأزرار
        if any(overlap(box, later) for later in boxes[i + 1:]):
            continue
        x0, y0, x1, y1 = max(0, int(box[0])), max(0, int(box[1])), min(width, int(box[2] + 1)), min(height, int(box[3] + 1))
        if x1 - x0 < 6 or y1 - y0 < 6:
            continue
        cut = image[y0:y1, x0:x1]
        light = luminance(cut)
        ground = np.median(light)
        count = max(6, int(light.size * .004))
        far = np.argpartition(np.abs(light - ground).ravel(), -count)[-count:]
        ink = np.median(light.ravel()[far])
        if abs(ink - ground) < .004:
            continue
        # الأرضية حول الحروف: أقرب عُشرها إلى لون الحبر
        around = light[np.abs(light - ground) < abs(ink - ground) * .25]
        if around.size < 20:
            continue
        value = ratio(ink, np.percentile(around, 90 if ink > ground else 10))
        size, weight = float(row[4]), int(row[5])
        need = 3.0 if size >= 24 or size >= 18.6 and weight >= 700 else 4.5
        if 1.25 < value < need:
            flat = cut.reshape(-1, 3)
            weak.append((round(float(value), 2), name, row[6][:60], hexa(flat[far]), hexa(flat), size))
    return weak


if __name__ == '__main__':
    folder, only = sys.argv[1], set(sys.argv[2:])
    paths = [p for p in sorted(glob.glob(folder + '/*.tsv')) if not only or os.path.basename(p)[:-4] in only]
    with Pool(4) as pool:
        weak = [w for found in pool.map(screen, paths) for w in found]
    print(len(paths), 'screens,', len(weak), 'texts under the limit')
    inks = collections.defaultdict(list)
    for w in weak:
        inks[w[3]].append(w)
    for ink, found in sorted(inks.items(), key=lambda e: -len(e[1]))[:60]:
        value, name, text, _, ground, size = min(found)
        print(f'{ink} ×{len(found)}  worst {value} on {ground}, size {size:g}: {name} | {text} | {" ".join(sorted({w[1] for w in found}))[:150]}')
