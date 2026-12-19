#!/usr/bin/env python3
"""Generate the Venom mod's suit skins, symbiote entity skins, logo and projectile atlases.

Requires Pillow:   python -m pip install Pillow
Run from the repo: python tools/generate_textures.py

Suit PNGs use the standard 64x64 player-skin UV atlas (base + outer layer). The outer layer is
mostly transparent, so only raised ridges show. Entity skins reuse the head/body/right-arm/
right-leg regions of the same atlas (ModelSymbiote is a 64x64 ModelBiped).
"""
import math
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/venom/textures"

# name: (suit file, entity file, base, mid, accent, glow, base alpha, seed)
TYPES = {
    "venom":      ("symbiote_suit", "symbiote",  (6, 8, 11),    (22, 28, 36),   (70, 118, 160), (170, 225, 255), 255, 11),
    "carnage":    ("carnage_suit",  "carnage",   (40, 4, 10),   (92, 10, 22),   (222, 42, 54),  (255, 170, 120), 255, 23),
    "anti_venom": ("antivenom_suit", "antivenom", (206, 198, 182), (232, 225, 210), (196, 150, 60), (120, 78, 18), 255, 37),
    "azure":      ("azure_suit",    "azure",     (6, 14, 32),   (14, 40, 76),   (60, 200, 235), (190, 248, 255), 255, 41),
    "verdant":    ("verdant_suit",  "verdant",   (6, 20, 12),   (16, 52, 28),   (120, 230, 70), (225, 255, 150), 255, 53),
    "volt":       ("volt_suit",     "volt",      (14, 14, 18),  (36, 36, 44),   (250, 214, 40), (255, 246, 170), 255, 67),
    "phantom":    ("phantom_suit",  "phantom",   (24, 8, 40),   (54, 20, 86),   (220, 90, 255), (252, 205, 255), 185, 79),
    "royal":      ("royal_suit",    "royal",     (16, 6, 22),   (58, 14, 52),   (236, 188, 56),  (255, 238, 160), 255, 91),
    "ember":      ("ember_suit",    "ember",     (30, 6, 6),    (82, 16, 14),   (255, 170, 40),  (255, 236, 150), 255, 113),
    "quarry":     ("quarry_suit",   "quarry",    (18, 20, 14),  (58, 62, 44),   (150, 160, 90),  (216, 226, 160), 255, 127),
    "eclipse":    ("eclipse_suit",  "eclipse",   (8, 6, 14),    (22, 18, 36),   (170, 120, 255), (236, 232, 255), 255, 139),
    "toxin":      ("toxin_suit",    "toxin",     (8, 14, 6),    (30, 52, 18),   (140, 230, 30),  (222, 255, 150), 255, 151),
    "agent":      ("agent_suit",    "agent",     (14, 18, 24),  (48, 58, 72),   (143, 168, 200), (225, 238, 255), 255, 163),
    "king":       ("king_suit",     "king",      (6, 5, 10),    (22, 18, 44),   (90, 75, 200),   (200, 190, 255), 255, 177),
    "riot":       ("riot_suit",     "riot",      (20, 22, 28),  (50, 55, 68),   (255, 122, 32),  (255, 208, 130), 255, 103),
}

REGIONS = {
    "head": (0, 0, 31, 15), "headwear": (32, 0, 63, 15),
    "right_leg": (0, 16, 15, 31), "body": (16, 16, 39, 31), "right_arm": (40, 16, 55, 31),
    "right_legwear": (0, 32, 15, 47), "bodywear": (16, 32, 39, 47), "right_armwear": (40, 32, 55, 47),
    "left_leg": (16, 48, 31, 63), "left_legwear": (0, 48, 15, 63),
    "left_arm": (32, 48, 47, 63), "left_armwear": (48, 48, 63, 63),
}
LIMBS = ("right_arm", "right_armwear", "left_arm", "left_armwear",
         "right_leg", "right_legwear", "left_leg", "left_legwear")


def save(relative_path, image):
    destination = ROOT / relative_path
    destination.parent.mkdir(parents=True, exist_ok=True)
    image.save(destination, "PNG", optimize=True)


def _hash(ix, iy, seed):
    n = (ix * 374761393 + iy * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def _vnoise(x, y, seed):
    ix, iy = math.floor(x), math.floor(y)
    fx, fy = x - ix, y - iy
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a, b = _hash(ix, iy, seed), _hash(ix + 1, iy, seed)
    c, d = _hash(ix, iy + 1, seed), _hash(ix + 1, iy + 1, seed)
    return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy


def fbm(x, y, seed, octaves=3):
    total, amp, norm = 0.0, 1.0, 0.0
    for i in range(octaves):
        total += _vnoise(x * (2 ** i), y * (2 ** i), seed + i * 31) * amp
        norm += amp
        amp *= 0.5
    return total / norm


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def light(c, amount):
    return tuple(min(255, int(v + (255 - v) * amount)) for v in c)


def _smooth(a, b, x):
    t = max(0.0, min(1.0, (x - a) / (b - a)))
    return t * t * (3 - 2 * t)


def _voronoi(x, y, seed):
    ix, iy = math.floor(x), math.floor(y)
    d1 = d2 = 9.0
    cid = 0.0
    for j in (-1, 0, 1):
        for i in (-1, 0, 1):
            cx, cy = ix + i, iy + j
            fx = cx + _hash(cx, cy, seed)
            fy = cy + _hash(cx, cy, seed + 57)
            d = math.hypot(x - fx, y - fy)
            if d < d1:
                d2, d1, cid = d1, d, _hash(cx, cy, seed + 99)
            elif d < d2:
                d2 = d
    return d1, d2, cid


def surface(x, y, seed):
    """Height field: domed organic plates separated by grooves, with fine sinew noise.
    Returns (height, groove edge distance, plate dome, cell id)."""
    d1, d2, cid = _voronoi(x / 6.0 + seed * 0.13, y / 6.0 + seed * 0.07, seed)
    edge = d2 - d1
    plate = _smooth(0.0, 0.32, edge)
    dome = max(0.0, 1.0 - d1 * 1.25) * plate
    fine = fbm(x * 0.3, y * 0.3, seed + 5, 2)
    h = 0.62 * dome + 0.20 * fine + 0.08 * cid + 0.06 * plate
    return h, edge, dome, cid


def skin_atlas(base, mid, accent, glow, base_alpha, seed, entity=False, kind=None):
    image = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    px = image.load()

    for name, (x1, y1, x2, y2) in REGIONS.items():
        outer = name.endswith("wear")
        for y in range(y1, y2 + 1):
            for x in range(x1, x2 + 1):
                v = (y - y1) / float(y2 - y1 + 1)
                h, edge, dome, cid = surface(x, y, seed)
                hl = surface(x - 1, y, seed)[0]
                hr = surface(x + 1, y, seed)[0]
                hu = surface(x, y - 1, seed)[0]
                hd = surface(x, y + 1, seed)[0]
                # Light from the upper left: surfaces rising toward the lower right are lit.
                bright = max(0.5, min(1.4, 0.88 - ((hr - hl) + (hd - hu)) * 1.6))
                warp = fbm(x * 0.12 + 7, y * 0.12 + 3, seed + 1)
                ridge = 1.0 - abs(2.0 * fbm(x * 0.11 + warp * 2.0, y * 0.11 + warp * 2.0, seed + 2) - 1.0)
                if outer:
                    # Raised plates: only the high, sparse domes of the outer layer exist.
                    if dome > 0.50 and cid > 0.42:
                        color = mix(mid, accent, 0.10 + 0.15 * cid)
                        color = tuple(min(255, int(c * (0.55 + bright * 0.7))) for c in color)
                        if bright > 1.15:
                            color = light(color, (bright - 1.15) * 0.8)
                        px[x, y] = color + (255,)
                    elif ridge > 0.955:
                        px[x, y] = accent + (255,)
                    continue
                color = mix(base, mid, min(1.0, h * 1.35))
                grain = 0.88 + 0.24 * fbm(x * 1.1, y * 1.1, seed + 12, 2)
                color = tuple(min(255, int(c * bright * grain)) for c in color)
                color = mix(color, base, v * 0.3)                 # darker toward the bottom of each part
                if bright > 1.08:
                    color = light(color, (bright - 1.08) * 0.8)      # wet specular highlight
                if edge < 0.11:
                    color = mix(color, (0, 0, 0), 0.55)              # deep groove between plates
                    if _hash(int(x), int(y), seed + 3) > 0.55:
                        color = mix(color, accent, 0.45)             # faint glow seeping from grooves
                if fbm(x * 1.7, y * 1.7, seed + 8, 1) < 0.16 and dome > 0.2:
                    color = mix(color, (0, 0, 0), 0.5)               # pores
                if ridge > 0.965:
                    color = accent
                elif ridge > 0.93:
                    color = mix(color, accent, 0.40)
                px[x, y] = color + (base_alpha,)

    if kind is not None:
        # Per-type original markings (surface pattern, face, chest emblem, back) from suit_designs.py.
        from suit_designs import apply_design
        return apply_design(kind, image, base, mid, accent, glow, seed, entity)

    # Limb bands: segmented armour-like rings on arms and legs (side faces only).
    for lname in LIMBS:
        x1, y1, x2, y2 = REGIONS[lname]
        for row in (y1 + 8, y1 + 12):
            for x in range(x1, x2 + 1):
                if (x - x1) % 4 != 3 and px[x, row][3] > 0:
                    px[x, row] = mix(px[x, row][:3], accent, 0.7) + (px[x, row][3],)

    # Head front face (8..15, 8..15): brow ridge and angular glowing slits.
    for x in range(8, 16):
        px[x, 10] = mix(base, (0, 0, 0), 0.5) + (255,)
    left = [(9, 11), (10, 11), (10, 12), (11, 12)]
    if entity:
        left += [(9, 12), (11, 11)]
    for (x, y) in left:
        for (ex, ey) in ((x, y), (23 - x, y)):
            px[ex, ey] = glow + (255,)
            for (hx, hy) in ((ex, ey - 1), (ex, ey + 1)):
                if (hx, hy) not in [(a, b) for a, b in left] and (23 - hx, hy) not in left and hy != 10:
                    px[hx, hy] = mix(px[hx, hy][:3], accent, 0.5) + (255,)
    for x in (9, 11, 12, 14):                                # jaw notches
        px[x, 14] = mix(base, (0, 0, 0), 0.6) + (255,)
    # Clear the outer-layer face so the slits stay visible.
    for y in range(8, 16):
        for x in range(40, 48):
            px[x, y] = (0, 0, 0, 0)

    # Chest node (body front 20..27, 20..31): glowing core with four branching veins.
    for (x, y) in ((23, 25), (24, 25), (23, 26), (24, 26)):
        px[x, y] = glow + (255,)
    for d in range(1, 4):
        for (sx, sy) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            x = 23 + (d if sx > 0 else -d + 0) + (1 if sx > 0 else 0)
            y = 25 + (d * sy if sy > 0 else d * sy) + (1 if sy > 0 else 0)
            if 20 <= x <= 27 and 20 <= y <= 31:
                px[x, y] = accent + (255,)
    for (x, y) in ((23, 22), (24, 22), (23, 29), (24, 29), (21, 25), (21, 26), (26, 25), (26, 26)):
        px[x, y] = mix(px[x, y][:3], accent, 0.6) + (255,)
    # Back spine (body back 32..39, 20..31).
    for y in range(20, 32):
        px[35 + (y % 2), y] = accent + (255,)
        if y % 3 == 0:
            for dx in (-2, -1, 2, 3):
                px[35 + dx, y] = mix(px[35 + dx, y][:3], accent, 0.55) + (255,)
    return image


def make_logo():
    """Original emblem: a dark orb wrapped by three tendrils around a glowing core."""
    size = 32
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = image.load()
    cx = cy = 15.5
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - cx, y - cy)
            if d <= 13.5:
                n = fbm(x * 0.3, y * 0.3, 5)
                c = mix((4, 6, 9), (26, 34, 46), n)
                ang = math.atan2(y - cy, x - cx)
                for k in range(3):
                    a = ang - (d * 0.22 + k * 2.0944)
                    if abs(math.sin(a)) < 0.10 and 5 < d < 13:
                        c = mix(c, (70, 118, 160), 0.9)
                if d > 12.2:
                    c = mix(c, (70, 80, 92), 0.7)
                px[x, y] = c + (255,)
            if d < 3.2:
                px[x, y] = mix((255, 255, 255), (170, 225, 255), d / 3.2) + (255,)
    return image


def projectile_atlas(kind):
    """Create a 64x32 UV atlas with glossy dark organic ridges."""
    if kind == "spike":
        base, shade, vein, glint = (45, 7, 15, 255), (18, 5, 10, 255), (210, 35, 48, 255), (255, 105, 112, 255)
    else:
        base, shade, vein, glint = (8, 13, 18, 255), (25, 34, 42, 255), (45, 119, 122, 255), (120, 195, 190, 255)
    image = Image.new("RGBA", (64, 32), base)
    draw = ImageDraw.Draw(image)
    for x in range(0, 64, 8):
        draw.rectangle((x, 0, x + 2, 31), fill=shade)
        draw.line((x + 3, 0, x + 3, 31), fill=vein, width=1)
    for y in range(3, 32, 7):
        draw.line((0, y, 63, y - 4), fill=shade, width=1)
    draw.line((2, 5, 61, 2), fill=glint, width=1)
    draw.line((4, 25, 60, 21), fill=vein, width=1)
    if kind == "spike":
        draw.polygon([(24, 0), (40, 0), (35, 15), (29, 15)], fill=(90, 11, 22, 255))
        draw.line((31, 0, 31, 31), fill=glint, width=1)
    else:
        draw.arc((18, 4, 48, 29), 190, 345, fill=glint, width=2)
        draw.arc((3, 1, 34, 27), 10, 160, fill=vein, width=1)
    return image


def make_nest_items():
    """16x16 icons: Biomass Clump (a glossy dark lump with teal veins) and Heart of the Ancient."""
    import random
    rng = random.Random(5)
    clump = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    cp = clump.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot((x - 7.5) / 6.2, (y - 8.5) / 5.2) + rng.uniform(-0.12, 0.12)
            if d < 1.0:
                shade = 1.0 - d * 0.55 - (0.0 if (x + y) % 5 else 0.08)
                cp[x, y] = (int(22 + 44 * shade), int(16 + 28 * shade), int(30 + 56 * shade), 255)
    for (x, y) in [(5, 7), (6, 8), (7, 8), (8, 9), (9, 9), (10, 10), (7, 5), (8, 6), (9, 6), (6, 11), (7, 11), (8, 12)]:
        if cp[x, y][3]:
            cp[x, y] = (70, 230, 200, 255)
    for (x, y) in [(5, 6), (6, 5)]:
        if cp[x, y][3]:
            cp[x, y] = (160, 150, 190, 255)                     # specular highlight
    save(Path("items/biomass_clump.png"), clump)

    rows = ["................",
            "................",
            "..xxxx....xxxx..",
            ".xxxxxx..xxxxxx.",
            ".xxxxxxxxxxxxxx.",
            ".xxxxxxxxxxxxxx.",
            ".xxxxxxxxxxxxxx.",
            "..xxxxxxxxxxxx..",
            "...xxxxxxxxxx...",
            "....xxxxxxxx....",
            ".....xxxxxx.....",
            "......xxxx......",
            ".......xx.......",
            "................",
            "................",
            "................"]
    heart = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    hp = heart.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == "x":
                shade = 1.0 - (x + y) / 40.0
                hp[x, y] = (int(70 + 80 * shade), int(10 + 14 * shade), int(36 + 34 * shade), 255)
    for (x, y) in [(3, 3), (4, 3), (3, 4), (10, 3), (11, 4)]:
        hp[x, y] = (255, 190, 200, 255)                         # highlight
    for (x, y) in [(7, 4), (7, 5), (8, 6), (8, 7), (7, 8), (7, 9), (8, 10), (4, 6), (5, 7), (11, 6), (10, 7)]:
        hp[x, y] = (214, 200, 160, 255)                         # bone-white veins
    save(Path("items/ancient_heart.png"), heart)


def make_boss_phases():
    """Five 128x128 boss skins made of four 64x64 swatches: goo, armour, tendril, bone/glow."""
    import random
    # per phase: goo, vein, armour, armour trim, bone
    palettes = [
        ((8, 6, 12),  (60, 40, 90),   (30, 26, 40),  (80, 70, 100),  (225, 220, 205)),
        ((8, 6, 14),  (96, 60, 150),  (32, 26, 46),  (90, 76, 120),  (232, 226, 205)),
        ((10, 7, 16), (120, 70, 180), (52, 44, 66),  (130, 112, 150), (238, 230, 205)),
        ((10, 6, 18), (140, 80, 200), (44, 34, 62),  (176, 150, 110), (244, 232, 196)),
        ((12, 6, 18), (190, 70, 110), (48, 22, 52),  (214, 172, 70),  (255, 236, 170)),
    ]

    def shade(c, k):
        return tuple(max(0, min(255, int(v * k))) for v in c)

    def blend(a, b, t):
        return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))

    for ph, (goo, vein, armor, trim, bone) in enumerate(palettes, 1):
        rnd = random.Random(900 + ph)
        # soft 2x2 noise so the surface reads as material rather than static
        blocks = [[0.88 + rnd.random() * 0.24 for _ in range(64)] for _ in range(64)]
        img = Image.new("RGBA", (128, 128), (0, 0, 0, 255))
        px = img.load()
        # branching veins for the goo and tendril swatches
        veins = set()
        for _ in range(14):
            x, y = rnd.randrange(64), rnd.randrange(64)
            for _ in range(rnd.randrange(10, 28)):
                veins.add((x % 64, y % 64))
                x += rnd.choice((-1, 0, 1, 1))
                y += rnd.choice((-1, 0, 1, 1))
        for y in range(128):
            for x in range(128):
                qx, qy = x // 64, y // 64
                lx, ly = x % 64, y % 64
                k = blocks[ly // 2 + (0)][lx // 2] if ly // 2 < 64 and lx // 2 < 64 else 1.0
                k = blocks[(ly // 2) % 64][(lx // 2) % 64] * (0.94 + rnd.random() * 0.12)
                if (qx, qy) == (0, 0):      # goo: glossy, with glowing veins and wet highlights
                    c = shade(goo, k)
                    if (lx, ly) in veins:
                        c = blend(c, vein, 0.75)
                    elif rnd.random() < 0.012:
                        c = blend(c, (200, 190, 230), 0.6)       # wet highlight
                elif (qx, qy) == (1, 0):    # armour: bevelled 8x8 plates, rivets, scratches
                    c = shade(armor, k)
                    ex, ey = lx % 8, ly % 8
                    if ex == 0 or ey == 0:
                        c = shade(trim, 0.45)                    # seam
                    elif ex == 1 or ey == 1:
                        c = shade(trim, 0.85 + rnd.random() * 0.1)   # lit top-left bevel
                    elif ex == 7 or ey == 7:
                        c = shade(armor, 0.6)                    # shadowed bottom-right
                    if ex == 4 and ey == 4:
                        c = trim                                  # rivet
                    if rnd.random() < 0.015:
                        c = shade(trim, 0.7)                      # scratch
                elif (qx, qy) == (0, 1):    # tendrils: dark flesh with pulsing bands and veins
                    c = shade(goo, k * 0.85)
                    wave = int(3 * math.sin(lx * 0.35 + ly * 0.15))
                    if (ly + wave) % 9 == 0:
                        c = shade(vein, 0.75 + rnd.random() * 0.3)
                    if (lx, ly) in veins:
                        c = blend(c, vein, 0.5)
                    if ly % 16 < 2:
                        c = shade(c, 0.6)                         # segment rings
                else:                       # bone / glow: banded, cracked, with a warm core
                    c = shade(bone, 0.9 + (k - 1) * 0.6)
                    if ly % 12 < 1:
                        c = shade(bone, 0.65)                     # growth rings
                    if rnd.random() < 0.04:
                        c = shade(bone, 0.55)                     # cracks
                    if (lx - 32) ** 2 + (ly - 32) ** 2 < 20:
                        c = blend(c, (255, 255, 255), 0.5)        # bright centre
                px[x, y] = (c[0], c[1], c[2], 255)
        save(Path("entity/ancient_p%d.png" % ph), img)


def main():
    save(Path("items/venom_logo.png"), make_logo())
    for key, (suit, entity, base, mid, accent, glow, alpha, seed) in TYPES.items():
        design = "venom"   # every type wears the Venom suit design in its own colours
        save(Path("models/%s.png" % suit), skin_atlas(base, mid, accent, glow, alpha, seed, kind=design))
        entity_image = skin_atlas(base, mid, accent, glow, 255, seed, entity=True, kind=design)
        save(Path("entity/%s.png" % entity), entity_image)
    # Classic set: every type keeps its own surface pattern (selected with the "classicSkins" config option).
    import suit_designs
    for key, (suit, entity, base, mid, accent, glow, alpha, seed) in TYPES.items():
        design = "anti" if key == "anti_venom" else key
        if design not in suit_designs.DESIGNS:
            design = "venom"
        save(Path("models/classic/%s.png" % suit), skin_atlas(base, mid, accent, glow, alpha, seed, kind=design))
        save(Path("entity/classic/%s.png" % entity), skin_atlas(base, mid, accent, glow, 255, seed, entity=True, kind=design))
    make_boss_phases()
    # The Ancient Symbiote boss: black-violet with bone-white veins and a pale glow (entity skin only).
    save(Path("entity/ancient.png"), skin_atlas((8, 6, 12), (34, 22, 46), (118, 100, 150), (255, 244, 200),
                                                255, 211, entity=True, kind="ancient"))
    make_nest_items()
    save(Path("entity/tendril.png"), projectile_atlas("tendril"))
    save(Path("entity/spike.png"), projectile_atlas("spike"))
    print("Generated %d suit skins, %d entity skins, the logo and both projectile atlases." % (len(TYPES), len(TYPES)))


if __name__ == "__main__":
    main()
