"""Fuji Remote's icon: a lens's aperture, six blades round their opening, in sage on the wine of the page, lines like the
silk's folds behind.

    python3 assets/make_icon.py [<file.png>]    writes the app's icons, or one 512 px picture of it (needs numpy, Pillow, shapely)

Placed on the adaptive icon's 108 dp grid, of which launchers show about the middle 72."""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageChops, ImageDraw
from shapely.geometry import LineString, Point, Polygon
from shapely.ops import unary_union

DARK, LINE = '#1A0D12', '#3A1C27'
LIGHT = [(0, '#F0EFE0'), (0.45, '#A3A98C'), (1, '#8F5F66')]  # across the mark, from the upper right to the lower left
RADIUS, HOLE, GAP, TURN = 27, 10.7, 2.42, 0.2                # dp, and how far the blades are turned


def mark():
    """The disc, cut by a line along each side of a six-sided opening that runs on to the rim."""
    corner = lambda i: (54 + HOLE * math.cos(math.pi / 3 * i + TURN), 54 + HOLE * math.sin(math.pi / 3 * i + TURN))
    cuts = []
    for i in range(6):
        (ax, ay), (bx, by) = corner(i), corner(i + 1)
        far = 2 * RADIUS / math.hypot(ax - bx, ay - by)
        cuts.append(LineString([(bx, by), (ax + (ax - bx) * far, ay + (ay - by) * far)]).buffer(GAP / 2, cap_style=2))
    opening = Polygon([corner(i) for i in range(6)]).buffer(GAP / 2, quad_segs=48)
    return Point(54, 54).buffer(RADIUS, quad_segs=96).difference(unary_union([opening, *cuts]))


MARK = mark()
PARTS = list(MARK.geoms)


def ground(n, view):
    """The dark of the page, and the lines of the app's picture on it, thicker toward the bottom."""
    a, b = view
    y, x = np.mgrid[0:n, 0:n]
    x, y = a + (x + 0.5) / n * (b - a), a + (y + 0.5) / n * (b - a)
    u, v = (x - 18) / 72, (y - 18) / 72
    at = y + x * 0.95 + 7 * np.sin(x / 72 * 2 * np.pi * 0.55 + 0.6)
    step, wide = 7.6, np.clip(u * 0.4 + v * 0.8 - 0.05, 0, 1) * 2.6 + 0.15
    gy, gx = np.gradient(at)
    g = np.hypot(gx, gy)
    on = np.clip(wide / 2 / g - np.abs(at / step - np.round(at / step)) * step / g + 0.5, 0, 1)[..., None]
    rgb = lambda c: (np.array([int(c[i:i + 2], 16) for i in (1, 3, 5)]) / 255) ** 2.2
    img = (rgb(DARK) + (rgb(LINE) - rgb(DARK)) * on) ** (1 / 2.2)
    return Image.fromarray((img * 255 + 0.5).astype(np.uint8)).convert('RGBA')


def draw(px, mark=True, back=True, view=(0, 108), shape=None):
    n, (a, b) = px * 4, view
    k = n / (b - a)
    img = ground(n, view) if back else Image.new('RGBA', (n, n), (0, 0, 0, 0))
    if mark:
        on = Image.new('L', (n, n), 0)
        d = ImageDraw.Draw(on)
        for p in PARTS:
            d.polygon([((x - a) * k, (y - a) * k) for x, y in p.exterior.coords], fill=255)
            for h in p.interiors:
                d.polygon([((x - a) * k, (y - a) * k) for x, y in h.coords], fill=0)
        l, t, r, e = MARK.bounds
        y, x = np.mgrid[0:n, 0:n]
        x, y = a + (x + 0.5) / k, a + (y + 0.5) / k
        s = np.clip((r - x) / (r - l) * 0.38 + (y - t) / (e - t) * 0.62, 0, 1)
        lit = np.dstack([np.interp(s, [q for q, _ in LIGHT], [int(c[i:i + 2], 16) for _, c in LIGHT]) for i in (1, 3, 5)])
        img.paste(Image.fromarray((lit + 0.5).astype(np.uint8)), (0, 0), on)
        if not back:                                    # its colour runs on under the clear, so its edge stays clean
            img = Image.merge('RGBA', (*Image.fromarray((lit + 0.5).astype(np.uint8)).split(), on))
    if shape is not None:
        cut = Image.new('L', (n, n), 0)
        ImageDraw.Draw(cut).rounded_rectangle([0, 0, n - 1, n - 1], radius=shape * n, fill=255)
        img.putalpha(ImageChops.multiply(img.getchannel('A'), cut))
    return img.resize((px, px), Image.LANCZOS)


SHOWN = (18, 90)


def main():
    if len(sys.argv) > 1:
        return draw(512, view=SHOWN, shape=0.22).save(sys.argv[1])
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
    res = os.path.join(root, 'app/src/main/res')
    for dpi, k in (('mdpi', 1), ('hdpi', 1.5), ('xhdpi', 2), ('xxhdpi', 3), ('xxxhdpi', 4)):
        to = lambda name: os.path.join(res, f'mipmap-{dpi}', name + '.webp')
        draw(round(108 * k), back=False).save(to('ic_launcher_foreground'), lossless=True)
        draw(round(108 * k), mark=False).convert('RGB').save(to('ic_launcher_background'), lossless=True)
    draw(512, view=SHOWN, shape=0.22).save(os.path.join(root, 'assets/icon.png'))
    rings = [q.simplify(0.01) for p in PARTS for q in [p.exterior, *p.interiors]]
    path = ''.join('M' + 'L'.join(f'{x:.2f},{y:.2f}' for x, y in list(q.coords)[:-1]) + 'Z' for q in rings)
    with open(os.path.join(res, 'drawable/ic_launcher_monochrome.xml'), 'w') as f:
        f.write(f'''<?xml version="1.0" encoding="utf-8"?>
<!-- The themed icon's silhouette: the aperture's blades, drawn by assets/make_icon.py -->
<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#FFFFFFFF" android:fillType="evenOdd" android:pathData="{path}" />
</vector>
''')


if __name__ == '__main__':
    main()
