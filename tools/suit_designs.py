#!/usr/bin/env python3
"""Original per-type suit designs for the Venom mod.

Called from generate_textures.skin_atlas(). The shared organic surface (domed plates, grooves,
sinew noise, specular highlights) is generated first; this module then paints each type's own
identity on top of it: surface pattern, face, chest emblem and back marking.

  venom    scale rows, angular teal visor, orb-and-three-tendrils chest
  carnage  fractured cracks, slashed eyes, burst of jagged rays
  anti     honeycomb lattice, round amber eyes, sunburst
  azure    ripples, teardrop eyes, nested diamond rings
  verdant  branching veins, leaf-slit eyes, sprout and midrib
  volt     circuit traces, chevron eyes, lightning bolt
  phantom  drifting wisps, tall slit eyes, broken ring
  royal    gold chevron filigree, crown brow, shield crest
  riot     riveted armour plates with ember seams, wide visor, plate badge
"""
import math
import random

FACE = (8, 8, 15, 15)
OUTER_REGIONS = [(32, 0, 63, 15), (0, 32, 15, 47), (16, 32, 39, 47), (40, 32, 55, 47),
                 (0, 48, 15, 63), (48, 48, 63, 63)]
CHEST = (20, 20, 27, 31)
BACK = (32, 20, 39, 31)
BASE_REGIONS = {
    "head": (0, 0, 31, 15), "right_leg": (0, 16, 15, 31), "body": (16, 16, 39, 31),
    "right_arm": (40, 16, 55, 31), "left_leg": (16, 48, 31, 63), "left_arm": (32, 48, 47, 63),
}


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def inside(x, y, rect):
    return rect[0] <= x <= rect[2] and rect[1] <= y <= rect[3]


class Canvas:
    def __init__(self, px, base, accent, glow):
        self.px, self.base, self.accent, self.glow = px, base, accent, glow

    def set(self, x, y, color):
        if 0 <= x < 64 and 0 <= y < 64:
            self.px[x, y] = tuple(color[:3]) + (255,)

    def tint(self, x, y, color, t):
        if 0 <= x < 64 and 0 <= y < 64:
            r, g, b, a = self.px[x, y]
            self.px[x, y] = mix((r, g, b), color, t) + (a,)

    def many(self, pts, color, t=1.0):
        for x, y in pts:
            if t >= 1.0:
                self.set(x, y, color)
            else:
                self.tint(x, y, color, t)

    def snapshot(self, rect):
        return {(x, y): self.px[x, y] for y in range(rect[1], rect[3] + 1) for x in range(rect[0], rect[2] + 1)}

    def restore(self, snap):
        for (x, y), v in snap.items():
            self.px[x, y] = v


# ---------------------------------------------------------------- surface patterns (strength 0..1)
def pat_scales(x, y, r):
    off = 2 if (y // 4) % 2 else 0
    return 0.13 if (y % 4 == 0 or ((x + off) % 4 == 0)) else 0.0


def pat_lattice(x, y, r):
    return 0.28 if ((x + y) % 8 == 0 or (x - y) % 8 == 0) else 0.0


def pat_ripples(x, y, r):
    d = math.hypot(x - (r[0] + r[2]) / 2.0, y - (r[1] + r[3]) / 2.0)
    return 0.34 if math.sin(d * 1.15) > 0.93 else 0.0


def pat_wisps(x, y, r):
    yy = y + 2.2 * math.sin(x * 0.55 + r[1])
    return 0.28 if int(round(yy)) % 7 == 0 else 0.0


def pat_plates(x, y, r):
    """Riot: riveted armour plates, staggered like brickwork with an ember seam between them."""
    row = y // 5
    off = 4 if row % 2 else 0
    if y % 5 == 0 or (x + off) % 8 == 0:
        return 0.2
    if (x + off) % 8 in (2, 6) and y % 5 == 2:
        return 0.14                                             # rivets
    return 0.0


def pat_chevrons(x, y, r):
    return 0.30 if (y + abs((x % 8) - 3.5)) % 8 < 0.9 else 0.0


# ---------------------------------------------------------------- random line work
def trace(c, rect, rng, color, count, style, t=0.75):
    x1, y1, x2, y2 = rect
    for _ in range(count):
        x, y = rng.randint(x1, x2), rng.randint(y1, y2)
        if style == "jag":
            steps = [(1, 1), (1, 0), (0, 1), (-1, 1), (1, 1), (0, 1)]
            dx, dy = rng.choice(steps)
            for _ in range(rng.randint(6, 14)):
                c.tint(x, y, color, t)
                if rng.random() < 0.55:
                    dx, dy = rng.choice(steps)
                x, y = x + dx, y + dy
                if not inside(x, y, rect):
                    break
        elif style == "circuit":
            dx, dy = rng.choice([(1, 0), (0, 1), (-1, 0), (0, -1)])
            for i in range(rng.randint(5, 11)):
                c.tint(x, y, color, t)
                if i % 4 == 3 and rng.random() < 0.8:
                    dx, dy = dy, dx if rng.random() < 0.5 else -dx
                x, y = x + dx, y + dy
                if not inside(x, y, rect):
                    break
            c.tint(x, y, color, 1.0)                    # node at the end of the trace
        elif style == "vine":
            for i in range(rng.randint(8, 14)):
                c.tint(x, y, color, t)
                if i % 3 == 2:
                    side = rng.choice((-1, 1))
                    c.tint(x + side, y, color, t * 0.8)
                    c.tint(x + side * 2, y - 1, color, t * 0.6)
                y += 1
                x += rng.choice((-1, 0, 0, 1))
                if not inside(x, y, rect):
                    break


# ---------------------------------------------------------------- faces
FACES = {
    "venom": dict(eye=[(9, 10), (9, 11), (10, 11), (10, 12), (11, 12)],
                  mark=[(11, 9), (12, 9)], jaw=[(x, 14) for x in range(9, 15)]),
    "carnage": dict(eye=[(9, 10), (10, 10), (10, 11), (11, 11), (11, 12)],
                    mark=[(12, 8), (11, 9), (12, 13), (11, 14), (12, 15)], jaw=[]),
    "anti": dict(eye=[(9, 11), (10, 11), (9, 12), (10, 12)],
                 mark=[(11, 8), (12, 8), (11, 9), (12, 9), (10, 9), (13, 9)], jaw=[(11, 14), (12, 14)]),
    "azure": dict(eye=[(9, 11), (10, 11), (11, 11), (10, 12)],
                  mark=[(11, 9), (12, 9), (10, 8), (13, 8)], jaw=[(10, 14), (11, 15), (12, 15), (13, 14)]),
    "verdant": dict(eye=[(9, 12), (10, 11), (11, 10)],
                    mark=[(10, 8), (11, 9), (12, 9), (13, 8)], jaw=[(10, 14), (13, 14)]),
    "volt": dict(eye=[(9, 11), (10, 12), (11, 11)],
                 mark=[(12, 8), (11, 9), (12, 10)], jaw=[(11, 14), (12, 15), (12, 13)]),
    "phantom": dict(eye=[(10, 10), (10, 11), (10, 12), (10, 13)],
                    mark=[(11, 8), (12, 8)], jaw=[]),
    "ancient": dict(eye=[(9, 10), (10, 11), (10, 12), (9, 13)],
                    mark=[(10, 8), (11, 8), (12, 8), (11, 9), (12, 9)],
                    jaw=[(9, 14), (10, 15), (13, 15), (14, 14), (11, 13), (12, 13)]),
    "riot": dict(eye=[(9, 11), (10, 11), (11, 11), (10, 12), (11, 12)],
                 mark=[(11, 8), (12, 8), (11, 9), (12, 9)],
                 jaw=[(9, 13), (9, 14), (14, 13), (14, 14), (10, 15), (13, 15)]),
    "royal": dict(eye=[(9, 11), (10, 11), (11, 11), (11, 10)],
                  mark=[(9, 8), (11, 8), (12, 8), (14, 8)] + [(x, 9) for x in range(8, 16)],
                  jaw=[(11, 14), (12, 14)]),
}


def paint_face(c, kind, entity):
    spec = FACES[kind]
    for x in range(8, 16):
        c.tint(x, 10, (0, 0, 0), 0.5)
    for (x, y) in spec["jaw"]:
        c.tint(x, y, c.accent, 0.7)
    eyes = set()
    for (x, y) in spec["eye"]:
        eyes.add((x, y))
        eyes.add((23 - x, y))
    for (x, y) in eyes:
        c.set(x, y, c.glow)
    for (x, y) in (() if kind == "venom" else eyes):          # soft halo above and below each eye
        for (hx, hy) in ((x, y - 1), (x, y + 1)):
            if (hx, hy) not in eyes and 8 <= hy <= 15 and hy != 10:
                c.tint(hx, hy, c.accent, 0.5)
    if entity:                                                # entity eyes burn a little larger
        for (x, y) in list(eyes):
            if (x, y + 1) not in eyes and y + 1 <= 15:
                c.tint(x, y + 1, c.glow, 0.7)
    if kind == "venom":                                       # wide toothy grin: dark line, glowing fangs
        for x in range(8, 16):
            c.set(x, 14, mix(c.base, (0, 0, 0), 0.6))
        for x in range(8, 16):
            c.set(x, 13, mix(c.base, (0, 0, 0), 0.4))
        for x in (9, 11, 12, 14):
            c.set(x, 15, c.glow)
        for x in (8, 15):
            c.set(x, 14, c.accent)
    mark_color = c.glow if kind in ("royal",) else c.accent
    for (x, y) in ([] if kind == "venom" else spec["mark"]):
        c.set(x, y, mark_color)
        if kind != "royal":
            c.set(23 - x, y, mark_color) if (23 - x) != x else None
    if kind in ("anti", "phantom"):                           # forehead orb glows
        for (x, y) in spec["mark"][:2]:
            c.set(x, y, c.glow)
    if kind == "royal":
        for x in range(8, 16):
            c.set(x, 9, mix(c.accent, (0, 0, 0), 0.15))
        for (x, y) in ((9, 8), (11, 8), (12, 8), (14, 8)):
            c.set(x, y, c.glow)


# ---------------------------------------------------------------- chest emblems (20..27 x 20..31)
def ring_points(cx, cy, r0, r1, rect, gap=None):
    pts = []
    for y in range(rect[1], rect[3] + 1):
        for x in range(rect[0], rect[2] + 1):
            d = math.hypot(x - cx, y - cy)
            if r0 <= d <= r1:
                if gap and math.atan2(y - cy, x - cx) in gap:
                    continue
                pts.append((x, y))
    return pts


def chest_venom(c, rng):
    bright = mix(c.glow, (255, 255, 255), 0.55)
    c.many(ring_points(23.5, 25.5, 2.3, 3.3, CHEST), bright)
    c.many([(23, 25), (24, 25), (23, 26), (24, 26)], bright)
    c.many([(23, 21), (24, 21), (23, 22), (24, 22), (21, 28), (20, 29), (20, 30), (26, 28), (27, 29), (27, 30)],
           c.accent, 0.9)


def chest_carnage(c, rng):
    cx, cy = 23.5, 25.5
    for ang in (0, 60, 125, 180, 235, 300):
        a = math.radians(ang)
        x, y = cx, cy
        for step in range(rng.randint(4, 6)):
            x += math.cos(a) * 1.0 + rng.choice((-0.6, 0, 0.6))
            y += math.sin(a) * 1.0 + rng.choice((-0.6, 0, 0.6))
            if inside(int(x), int(y), CHEST):
                c.set(int(x), int(y), c.accent)
    c.many([(23, 25), (24, 25), (23, 26), (24, 26)], c.glow)


def chest_anti(c, rng):
    cx, cy = 23.5, 25.5
    dirs = [(1, 0, 4), (-1, 0, 4), (0, 1, 5), (0, -1, 5), (1, 1, 3), (-1, 1, 3), (1, -1, 3), (-1, -1, 3)]
    for dx, dy, ln in dirs:
        for i in range(2, ln + 1):
            x, y = int(math.floor(cx + dx * i + (0.5 if dx > 0 else 0))), int(math.floor(cy + dy * i + (0.5 if dy > 0 else 0)))
            if inside(x, y, CHEST):
                c.set(x, y, c.accent if i % 2 == 0 else mix(c.accent, c.glow, 0.5))
    c.many([(23, 25), (24, 25), (23, 26), (24, 26)], c.glow)


def chest_azure(c, rng):
    for y in range(CHEST[1], CHEST[3] + 1):
        for x in range(CHEST[0], CHEST[2] + 1):
            m = abs(x - 23.5) + abs(y - 25.5)
            if 2.0 <= m <= 3.0:
                c.set(x, y, c.accent)
            elif 4.5 <= m <= 5.5:
                c.tint(x, y, c.accent, 0.55)
    c.many([(23, 25), (24, 25), (23, 26), (24, 26)], c.glow)


def chest_verdant(c, rng):
    c.many([(23, y) for y in range(21, 31)] + [(24, y) for y in range(21, 31)], c.accent, 0.9)
    for k in range(4):
        y = 29 - k * 2
        c.many([(22, y), (21, y - 1), (25, y), (26, y - 1)], c.accent, 0.8)
    c.many([(23, 25), (24, 25), (23, 26), (24, 26)], c.glow)


def chest_volt(c, rng):
    bolt = [(25, 20), (24, 21), (24, 22), (23, 23), (23, 24), (24, 24), (25, 24), (24, 25), (24, 26), (23, 27),
            (23, 28), (22, 29)]
    c.many(bolt, c.accent)
    c.many([(24, 24), (24, 25)], c.glow)


def chest_phantom(c, rng):
    pts = [(x, y) for (x, y) in ring_points(23.5, 24.5, 2.5, 3.4, CHEST) if not (y <= 22 and 22 <= x <= 25)]
    c.many(pts, c.accent, 0.95)
    c.many([(23, 24), (24, 24), (23, 25), (24, 25)], c.glow)
    c.many([(23, 29), (24, 30), (23, 31), (24, 28)], c.accent, 0.6)


def chest_ancient(c, rng):
    """An exposed ribcage: a spine with curved ribs and a dim glow where the heart would be."""
    c.many([(23, y) for y in range(21, 31)] + [(24, y) for y in range(21, 31)], c.accent, 0.9)
    for i, y in enumerate((22, 24, 26, 28)):
        reach = 3 - (1 if i == 3 else 0)
        c.many([(23 - k, y + (1 if k == reach else 0)) for k in range(1, reach + 1)], c.accent)
        c.many([(24 + k, y + (1 if k == reach else 0)) for k in range(1, reach + 1)], c.accent)
    c.many([(23, 25), (24, 25), (23, 26), (24, 26)], c.glow)


def chest_riot(c, rng):
    """A riot-shield badge: clipped-corner plate outline with a glowing bar across it."""
    edge = [(x, 21) for x in range(22, 26)] + [(x, 29) for x in range(22, 26)]
    edge += [(21, y) for y in range(22, 29)] + [(26, y) for y in range(22, 29)]
    c.many(edge, c.accent)
    c.many([(22, 22), (25, 22), (22, 28), (25, 28)], mix(c.accent, (0, 0, 0), 0.35))
    c.many([(x, 25) for x in range(22, 26)] + [(x, 26) for x in range(22, 26)], c.glow)
    c.many([(23, 23), (24, 23), (23, 27), (24, 27)], c.accent, 0.8)


def chest_royal(c, rng):
    gold = c.accent
    edge = [(x, 21) for x in range(21, 27)] + [(21, y) for y in range(21, 28)] + [(26, y) for y in range(21, 28)]
    edge += [(22, 28), (23, 29), (24, 29), (25, 28)]
    c.many(edge, gold)
    c.many([(22, 26), (23, 27), (24, 27), (25, 26)], mix(gold, (0, 0, 0), 0.25))   # chevron
    c.many([(23, 23), (24, 23), (23, 24), (24, 24)], c.glow)                      # gem


# ---------------------------------------------------------------- back markings (32..39 x 20..31)
def back_lattice(c, rng):
    for y in range(BACK[1], BACK[3] + 1):
        for x in range(BACK[0], BACK[2] + 1):
            if (x + y) % 6 == 0 or (x - y) % 6 == 0:
                c.tint(x, y, c.accent, 0.55)


def back_zigzag(c, rng):
    for y in range(BACK[1], BACK[3] + 1):
        c.set(35 + (y % 2), y, c.accent)
        if y % 3 == 0:
            for dx in (-3, -2, 3, 4):
                c.tint(35 + dx, y + rng.choice((0, 1)), c.accent, 0.85)


def back_waves(c, rng):
    for x in range(BACK[0], BACK[2] + 1):
        for k in range(3):
            y = int(round(22 + k * 4 + 1.4 * math.sin(x * 0.9 + k)))
            if inside(x, y, BACK):
                c.tint(x, y, c.accent, 0.85)


def back_stem(c, rng):
    for y in range(BACK[1], BACK[3] + 1):
        c.set(35, y, c.accent)
        c.set(36, y, c.accent)
    for y in range(21, 31, 3):
        c.many([(34, y), (33, y - 1), (37, y + 1), (38, y)], c.accent, 0.8)


def back_rails(c, rng):
    for y in range(BACK[1], BACK[3] + 1):
        c.set(33, y, c.accent)
        c.set(38, y, c.accent)
    for y in range(21, 31, 4):
        for x in range(34, 38):
            c.tint(x, y, c.accent, 0.8)
        c.set(35, y, c.glow)
        c.set(36, y, c.glow)


def back_dots(c, rng):
    for y in range(BACK[1], BACK[3] + 1, 2):
        c.tint(35, y, c.accent, 0.9)
        c.tint(36, y + 1 if y + 1 <= 31 else y, c.accent, 0.6)
    for (x, y) in ((33, 23), (38, 26), (34, 29), (37, 21)):
        c.tint(x, y, c.glow, 0.7)


def back_plates(c, rng):
    for y in range(21, 32, 3):
        for x in range(33, 39):
            c.tint(x, y, c.accent, 0.85)
    for y in range(21, 32):
        c.tint(35, y, c.accent, 0.5)
        c.tint(36, y, c.accent, 0.5)
    for (x, y) in ((34, 23), (37, 23), (34, 29), (37, 29)):
        c.set(x, y, c.glow)


def back_filigree(c, rng):
    for y in range(BACK[1], BACK[3] + 1):
        c.tint(35, y, c.accent, 0.8)
        c.tint(36, y, c.accent, 0.8)
    for cy in (22, 26, 30):
        c.many([(35, cy), (36, cy), (34, cy), (37, cy), (35, cy - 1), (36, cy - 1), (35, cy + 1), (36, cy + 1)],
               c.glow if cy == 26 else c.accent)


DESIGNS = {
    "venom":   dict(pattern=None, lines="jag",       chest=chest_venom,   back=back_lattice),
    "carnage": dict(pattern=None,       lines="jag",      chest=chest_carnage, back=back_zigzag),
    "anti":    dict(pattern=pat_lattice, lines=None,      chest=chest_anti,    back=back_lattice),
    "azure":   dict(pattern=pat_ripples, lines=None,      chest=chest_azure,   back=back_waves),
    "verdant": dict(pattern=None,       lines="vine",     chest=chest_verdant, back=back_stem),
    "volt":    dict(pattern=None,       lines="circuit",  chest=chest_volt,    back=back_rails),
    "phantom": dict(pattern=pat_wisps,  lines=None,       chest=chest_phantom, back=back_dots),
    "royal":   dict(pattern=pat_chevrons, lines=None,     chest=chest_royal,   back=back_filigree),
    "riot":    dict(pattern=pat_plates, lines=None,       chest=chest_riot,    back=back_plates),
    "ancient": dict(pattern=pat_scales, lines="vine",     chest=chest_ancient, back=back_stem),
}


def apply_design(kind, image, base, mid, accent, glow, seed, entity=False):
    px = image.load()
    c = Canvas(px, base, accent, glow)
    rng = random.Random(seed * 7919 + (1 if entity else 0))
    design = DESIGNS[kind]

    # Calmer look: flatten the base noise toward the suit's average tone, thin out the raised
    # outer-layer plates, and scatter a few small glowing specks so the markings stand out.
    average = mix(base, mid, 0.4)
    for rect in BASE_REGIONS.values():
        for y in range(rect[1], rect[3] + 1):
            for x in range(rect[0], rect[2] + 1):
                c.tint(x, y, average, 0.45)
    for rect in OUTER_REGIONS:
        for y in range(rect[1], rect[3] + 1):
            for x in range(rect[0], rect[2] + 1):
                if px[x, y][3] > 0 and rng.random() < 0.6:
                    px[x, y] = (0, 0, 0, 0)
    for rect in BASE_REGIONS.values():
        for y in range(rect[1], rect[3] + 1):
            for x in range(rect[0], rect[2] + 1):
                if rng.random() < 0.025:
                    c.tint(x, y, glow if rng.random() < 0.3 else accent, 0.9)

    if kind == "venom":                                        # deeper, glossier black body
        for rect in BASE_REGIONS.values():
            for y in range(rect[1], rect[3] + 1):
                for x in range(rect[0], rect[2] + 1):
                    c.tint(x, y, mix(base, (0, 0, 0), 0.7), 0.7)

    keep = [c.snapshot(FACE), c.snapshot(CHEST), c.snapshot(BACK)]

    for name, rect in BASE_REGIONS.items():
        if design["pattern"]:
            for y in range(rect[1], rect[3] + 1):
                for x in range(rect[0], rect[2] + 1):
                    s = design["pattern"](x, y, rect)
                    if s:
                        c.tint(x, y, accent, s)
        if design["lines"]:
            count = {"jag": 3, "circuit": 2, "vine": 3}[design["lines"]]
            trace(c, rect, rng, accent, count, design["lines"], 0.5)
    for snap in keep:                                          # keep face, chest and back clean
        c.restore(snap)

    paint_face(c, kind, entity)
    design["chest"](c, rng)
    design["back"](c, rng)

    # Clear the outer-layer face so the visor stays visible; the crown sits on the outer layer too.
    for y in range(8, 16):
        for x in range(40, 48):
            px[x, y] = (0, 0, 0, 0)
    if kind == "royal":
        for x in range(40, 48):
            px[x, 9] = mix(accent, (0, 0, 0), 0.1) + (255,)
        for x in (41, 43, 44, 46):
            px[x, 8] = glow + (255,)
    return image
