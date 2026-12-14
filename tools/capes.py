import math, random, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = sys.argv[1]
OUT = ROOT + "/src/main/resources/assets/utya/textures/cape/"
FONT = ROOT + "/src/main/resources/assets/utya/fonts/inter-semibold.ttf"
MASCOT = Image.open(ROOT + "/src/main/resources/assets/utya/textures/gui/utya_cool.png").convert("RGBA").crop((0, 0, 128, 128))
S = 16
FW, FH = 10 * S, 16 * S


def hexc(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def grad(w, h, top, bottom, power=1.0):
    t = (np.linspace(0, 1, h) ** power)[:, None, None]
    a, b = np.array(hexc(top), float), np.array(hexc(bottom), float)
    return Image.fromarray(np.repeat((a + (b - a) * t), w, axis=1).astype(np.uint8), "RGB")


def glow(base, layer, radius, strength=1.0):
    blur = layer.filter(ImageFilter.GaussianBlur(radius))
    arr = np.array(base, float) + np.array(blur.convert("RGB"), float) * strength + np.array(layer.convert("RGB"), float)
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGB")


def stars(w, h, n, seed, color=(255, 255, 255)):
    rnd = random.Random(seed)
    layer = Image.new("RGB", (w, h))
    d = ImageDraw.Draw(layer)
    for _ in range(n):
        x, y, r = rnd.uniform(0, w), rnd.uniform(0, h), rnd.choice([0.8, 1, 1.2, 1.6, 2.2])
        k = rnd.uniform(0.5, 1)
        d.ellipse((x - r, y - r, x + r, y + r), fill=tuple(int(c * k) for c in color))
    return layer


def sparkle(d, x, y, r, color):
    d.polygon([(x, y - r), (x + r * 0.22, y - r * 0.22), (x + r, y), (x + r * 0.22, y + r * 0.22), (x, y + r), (x - r * 0.22, y + r * 0.22), (x - r, y), (x - r * 0.22, y - r * 0.22)], fill=color)


def mascot(img, cx, cy, size):
    m = MASCOT.resize((size, size), Image.LANCZOS)
    img.paste(m, (int(cx - size / 2), int(cy - size / 2)), m)


def text(img, s, cx, cy, size, color, spacing=0):
    d = ImageDraw.Draw(img)
    f = ImageFont.truetype(FONT, size)
    widths = [d.textlength(c, font=f) for c in s]
    x = cx - (sum(widths) + spacing * (len(s) - 1)) / 2
    for c, w in zip(s, widths):
        d.text((x, cy), c, font=f, fill=color, anchor="lm")
        x += w + spacing


def utya(w, h, hero):
    img = grad(w, h, "#1D2027", "#0C0D10")
    d = ImageDraw.Draw(img)
    for i in range(-h, w, 14):
        d.line((i, 0, i + h, h), fill=(34, 37, 44), width=3)
    lines = Image.new("RGB", (w, h))
    ImageDraw.Draw(lines).rounded_rectangle((8, 8, w - 9, h - 9), 16, outline=hexc("#FFC83D"), width=3)
    img = glow(img, lines, 6, 0.8)
    if hero:
        halo = Image.new("RGB", (w, h))
        ImageDraw.Draw(halo).ellipse((w / 2 - 46, 52, w / 2 + 46, 144), fill=(110, 80, 10))
        img = glow(img, halo, 22, 1.0)
        mascot(img, w / 2, 98, 112)
        text(img, "UTYA", w / 2, 196, 30, hexc("#FFC83D"), 3)
        text(img, "CLIENT", w / 2, 222, 12, (150, 156, 166), 4)
    return img


def night(w, h, hero):
    img = grad(w, h, "#070A22", "#2B1652", 0.9)
    band = Image.new("RGB", (w, h))
    ImageDraw.Draw(band).polygon([(0, h * 0.75), (w, h * 0.15), (w, h * 0.45), (0, h * 1.05)], fill=(60, 40, 110))
    img = Image.fromarray(np.clip(np.array(img, float) + np.array(band.filter(ImageFilter.GaussianBlur(28)), float) * 0.6, 0, 255).astype(np.uint8))
    img = glow(img, stars(w, h, w * h // 260, 7), 2.5, 1.2)
    sp = Image.new("RGB", (w, h))
    d = ImageDraw.Draw(sp)
    rnd = random.Random(3)
    for _ in range(max(3, w * h // 9000)):
        sparkle(d, rnd.uniform(10, w - 10), rnd.uniform(10, h - 10), rnd.uniform(5, 9), (255, 240, 200))
    img = glow(img, sp, 5, 1.3)
    if hero:
        moon = Image.new("RGB", (w, h))
        md = ImageDraw.Draw(moon)
        md.ellipse((w / 2 - 34, 40, w / 2 + 34, 108), fill=(255, 238, 190))
        md.ellipse((w / 2 - 18, 30, w / 2 + 46, 94), fill=(0, 0, 0))
        img = glow(img, moon, 14, 0.7)
        hills = Image.new("L", (w, h))
        hd = ImageDraw.Draw(hills)
        hd.polygon([(0, h)] + [(x, h - 46 - 14 * math.sin(x / 23) - 8 * math.sin(x / 9 + 1)) for x in range(0, w + 1, 4)] + [(w, h)], fill=255)
        img.paste((10, 8, 26), (0, 0), hills)
    return img


def flower(d, x, y, r, petal, core):
    for i in range(5):
        a = i * 2 * math.pi / 5 - math.pi / 2
        px, py = x + math.cos(a) * r * 0.55, y + math.sin(a) * r * 0.55
        d.ellipse((px - r * 0.5, py - r * 0.5, px + r * 0.5, py + r * 0.5), fill=petal)
    d.ellipse((x - r * 0.22, y - r * 0.22, x + r * 0.22, y + r * 0.22), fill=core)


def sakura(w, h, hero):
    img = grad(w, h, "#FFE3EF", "#FF9BC9")
    d = ImageDraw.Draw(img, "RGBA")
    rnd = random.Random(11)
    for _ in range(w * h // 700):
        x, y, r = rnd.uniform(0, w), rnd.uniform(0, h), rnd.uniform(3, 6)
        a = rnd.uniform(0, math.pi)
        pts = [(x + math.cos(a + t) * r * (1.6 if t in (0, math.pi) else 0.8), y + math.sin(a + t) * r * (1.6 if t in (0, math.pi) else 0.8)) for t in (0, math.pi / 2, math.pi, 3 * math.pi / 2)]
        d.polygon(pts, fill=rnd.choice([(255, 255, 255, 200), (255, 120, 175, 190), (255, 170, 205, 220)]))
    if hero:
        branch = [(-10, 30), (40, 46), (78, 40), (118, 64), (170, 58)]
        d.line(branch, fill=(92, 46, 62), width=7, joint="curve")
        d.line([(78, 40), (96, 14)], fill=(92, 46, 62), width=4)
        d.line([(40, 46), (52, 80)], fill=(92, 46, 62), width=4)
        for x, y, r in [(30, 36, 16), (62, 52, 13), (96, 14, 14), (110, 60, 18), (146, 50, 13), (52, 82, 12), (14, 52, 11)]:
            flower(d, x, y, r, (255, 255, 255, 255), (255, 92, 150, 255))
            flower(d, x, y, r * 0.62, (255, 190, 220, 255), (255, 80, 140, 255))
        mascot(img, w / 2, 166, 100)
        text(img, "UTYA", w / 2, 232, 22, (130, 40, 80), 3)
    return img


def flame(w, h, hero):
    yy, xx = np.mgrid[0:h, 0:w].astype(float)
    top = h * (0.42 if hero else 0.3) + 18 * np.sin(xx / 11) + 11 * np.sin(xx / 5.3 + 2) + 7 * np.sin(xx / 3.1 + 5)
    t = np.clip((yy - top) / (h - top), 0, 1)
    ramp = np.array([[12, 4, 6], [120, 14, 8], [235, 70, 20], [255, 160, 40], [255, 236, 150]], float)
    idx = t * (len(ramp) - 1)
    lo = np.floor(idx).astype(int)
    hi = np.minimum(lo + 1, len(ramp) - 1)
    f = (idx - lo)[..., None]
    fire = ramp[lo] * (1 - f) + ramp[hi] * f
    sky = np.array(grad(w, h, "#08080C", "#2A0A08"), float)
    arr = np.where((yy >= top)[..., None], fire, sky)
    img = Image.fromarray(arr.astype(np.uint8))
    img = glow(img, Image.fromarray((np.clip(1 - np.abs(yy - top) / 10, 0, 1)[..., None] * [255, 90, 20]).astype(np.uint8)), 8, 0.9)
    img = glow(img, stars(w, int(h * 0.6), w * h // 500, 5, (255, 150, 60)).crop((0, 0, w, h)), 2, 1.5)
    if hero:
        mascot(img, w / 2, 70, 96)
        text(img, "UTYA", w / 2, 138, 26, (255, 200, 90), 3)
    return img


def neon(w, h, hero):
    img = grad(w, h, "#0B0620", "#2A0B3A")
    img = glow(img, stars(w, h, w * h // 600, 9, (200, 200, 255)), 2, 0.8)
    horizon = h * 0.58
    if hero:
        sun = Image.new("RGB", (w, h))
        sd = ImageDraw.Draw(sun)
        cx, cy, r = w / 2, horizon - 6, 54
        for y in range(int(cy - r), int(cy)):
            t = (y - (cy - r)) / r
            if int(y - cy) % 11 > 11 - 11 * t * 0.6 - 2 and t > 0.35:
                continue
            half = math.sqrt(max(0, r * r - (y - cy) ** 2))
            col = tuple(int(a + (b - a) * t) for a, b in zip((255, 226, 90), (255, 60, 170)))
            sd.line((cx - half, y, cx + half, y), fill=col)
        img = glow(img, sun, 16, 0.8)
    grid = Image.new("RGB", (w, h))
    gd = ImageDraw.Draw(grid)
    gd.rectangle((0, horizon, w, h), fill=(16, 4, 30))
    for i in range(-8, 9):
        gd.line((w / 2 + i * 10, horizon, w / 2 + i * 70, h), fill=(255, 60, 200), width=2)
    for k in range(1, 12):
        y = horizon + (h - horizon) * (k / 11) ** 1.8
        gd.line((0, y, w, y), fill=(255, 60, 200), width=2)
    gd.line((0, horizon, w, horizon), fill=(120, 230, 255), width=3)
    base = np.array(img)
    base[int(horizon):] = 0
    img = glow(Image.fromarray(base), grid, 6, 1.0)
    if hero:
        text(img, "UTYA", w / 2, 44, 30, (120, 230, 255), 4)
    return img


def cape(name, style):
    img = Image.new("RGB", (64 * S, 32 * S))
    inner = style(FW, FH, False).point(lambda v: int(v * 0.55))
    img.paste(inner.resize((S, FH)), (0, S))
    img.paste(inner.resize((S, FH)), (11 * S, S))
    img.paste(inner.resize((FW, S)), (S, 0))
    img.paste(inner.resize((FW, S)), (11 * S, 0))
    img.paste(style(FW, FH, True), (S, S))
    img.paste(inner, (12 * S, S))
    img.paste(style(24 * S, 22 * S, False), (22 * S, 0))
    img.save(OUT + name + ".png", optimize=True)


for n, s in [("utya", utya), ("night", night), ("sakura", sakura), ("flame", flame), ("neon", neon)]:
    cape(n, s)
