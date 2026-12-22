"""Mysore painting drawing kit: the palette and the shapes every Mysore sprite is built from.

Mysore paintings use soft, rich colour, fine brown outlines, ivory palace architecture with
scalloped arches and domes, and raised gold leaf on crowns, jewels and borders. Their fine
detail turns to speckle at map size, so the game uses a simplified version: flat colour, firm
outlines, a solid gold halo on every deva, and gold kept to a few bold shapes. Buildings keep
their full shapes (arches, domes, chhatris, gold trim), because they are drawn much bigger.

The sides: devas are light (ivory, peach, sky blue, bright gold); asuras are dark (plum and soot
with copper instead of gold, and bone horns), and their halls glow ember from inside.

Same tile maths as the Pattachitra set (camp_art.P: 56 x 28 tiles, z lifts in pixels), so every
drawing sits on the same footprint and anchor as its Pattachitra twin. Function names and
arguments follow the Gond kit (tools/art/gond/base.py), which follows the Warli kit, so the sets
line up sprite for sprite and the Gond chapter modules port with their colours swapped.
"""
import math

from camp_art import P, f, pts  # noqa: F401  (re-exported for the other Mysore modules)

# ---------------------------------------------------------------- palette

OUT = '#3a2418'       # every outline: a fine dark brown
CREAM = '#fbf4e4'
GROUND = '#aab38c'    # the map's sage ground (mapPalette.ts paints it)
STONE = '#d9cba9'     # courtyards and plinths
IVORY = '#f5ecd9'     # palace walls
IVORY_S = '#e6d6b6'   # their shaded face
IVORY_D = '#cbb48c'
MAROON = '#8e2f3a'
MAROON_D = '#5e1b26'
MAROON_L = '#b4535c'
GREEN = '#355e47'     # the deep green of Mysore backgrounds
GREEN_D = '#24432f'
GREEN_L = '#6f9676'
SKY = '#93b6cc'
SKY_D = '#6a90aa'
PEACH = '#f1c7a6'
PEACH_D = '#d3a07e'
ROSE = '#df9a95'
GOLD = '#d8a73a'
GOLD_L = '#f6df8c'
GOLD_D = '#94701f'
HAIR = '#2c1d18'
WOOD = '#a77a4a'
WOOD_D = '#7a5532'
AUB = '#4b3347'       # asura walls and bodies (aubergine)
AUB_D = '#311f2d'
AUB_L = '#6a4b61'
WINE = '#6e2a3e'      # the asuras' second colour
WINE_D = '#4a1a2a'
SOOT = '#261b20'
COPPER = '#b4693c'    # asura metal, in place of gold
COPPER_D = '#7c4224'
COPPER_L = '#dd9666'
EMBER = '#e2652c'     # fire glowing in asura halls
FLAME = '#f3a33a'
BONE = '#efe3c6'
SEA_C = '#3f6458'
SEA_LINE_C = '#c8a44e'

# The Gond kit's colour names, so modules ported from it keep working, mapped to Mysore colours:
# Gond yellow becomes gold, vermilion maroon, turquoise Mysore green, night blue aubergine.
INK = OUT
YARD = STONE
YEL = GOLD
YEL_D = GOLD_D
VERM = MAROON
VERM_D = MAROON_D
TURQ = GREEN
TURQ_D = GREEN_D
LEAF = '#7fa364'
LEAF_D = '#4e7a43'
MAG = ROSE
BLUE = SKY_D
WALL = IVORY
WALL_S = IVORY_S
EARTH = WOOD
EARTH_D = WOOD_D
BARK = '#8a5a36'
BARK_D = '#5e3a22'
DEVA_SKIN = PEACH
NIGHT = AUB
NIGHT_D = AUB_D
NIGHT_L = AUB_L
PLUM = WINE
PLUM_D = WINE_D
BLOOD = COPPER
ASURA_SKIN = AUB_L
SEA = SEA_C
SEA_LINE = SEA_LINE_C
POISON = '#a8b83a'    # Halahala: a sour yellow-green
POISON_D = '#6a751c'
WHITE = INK
SAFFRON = GOLD
CHAR = AUB
CHAR_L = AUB_L
GERU = STONE
GERU_D = WOOD
GERU_DD = BARK_D
GERU_L = IVORY
GERU_LL = IVORY_S
GREEN_P = POISON

DETAIL = 'game'  # 'full' draws the painting-level detail of the concept page; the game uses 'game'


def full():
    return DETAIL == 'full'


def W(game, full_=None):
    """Outline width: firm in the game version, fine in the full painting."""
    if DETAIL == 'game':
        return game
    return full_ if full_ is not None else round(game * 0.6, 2)


# ---------------------------------------------------------------- fills
# Mysore fills are flat in the game. The Gond kit's pattern calls are kept so ported modules work:
# they return the base colour, and no <defs> are needed.

def start():
    pass


def prune(used):
    pass


def defs():
    return ''


def pat(kind, base, mark=CREAM, s=1.0):
    return base


def lin(c1, c2, x2=0, y2=1, c3=None):
    """A soft gradient in the full painting; one flat colour in the game. Returns (defs, fill)."""
    return '', (c2 if c3 else c1)


def rad(c1, c2, c3=None, cx=0.35, cy=0.3):
    return '', c2


# ---------------------------------------------------------------- primitives

def _cap(extra):
    return '' if 'linecap' in extra else 'stroke-linecap="round" '


def poly(points, fill, stroke=INK, sw=None, extra=''):
    sw = W(1.6, 0.85) if sw is None else sw
    return (f'<polygon points="{pts(points)}" fill="{fill}" stroke="{stroke}" stroke-width="{f(sw)}" '
            f'stroke-linejoin="round" {extra}/>')


def line(a, b, stroke=INK, sw=None, extra=''):
    sw = W(1.6, 0.85) if sw is None else sw
    return (f'<line x1="{f(a[0])}" y1="{f(a[1])}" x2="{f(b[0])}" y2="{f(b[1])}" stroke="{stroke}" '
            f'stroke-width="{f(sw)}" {_cap(extra)}{extra}/>')


def pline(points, stroke=INK, sw=None, fill='none', extra=''):
    sw = W(1.6, 0.85) if sw is None else sw
    return (f'<polyline points="{pts(points)}" fill="{fill}" stroke="{stroke}" stroke-width="{f(sw)}" '
            f'{_cap(extra)}stroke-linejoin="round" {extra}/>')


def path(d, fill='none', stroke=INK, sw=None, extra=''):
    sw = W(1.6, 0.85) if sw is None else sw
    return (f'<path d="{d}" fill="{fill}" stroke="{stroke}" stroke-width="{f(sw)}" {_cap(extra)}'
            f'stroke-linejoin="round" {extra}/>')


def circle(c, r, fill, stroke=INK, sw=None, extra=''):
    sw = W(1.3, 0.7) if sw is None else sw
    return f'<circle cx="{f(c[0])}" cy="{f(c[1])}" r="{f(r)}" fill="{fill}" stroke="{stroke}" stroke-width="{f(sw)}" {extra}/>'


def ellipse(c, rx, ry, fill, stroke=INK, sw=None, extra=''):
    sw = W(1.3, 0.7) if sw is None else sw
    return (f'<ellipse cx="{f(c[0])}" cy="{f(c[1])}" rx="{f(rx)}" ry="{f(ry)}" fill="{fill}" stroke="{stroke}" '
            f'stroke-width="{f(sw)}" {extra}/>')


def dot(c, r=1.0, fill=INK):
    return f'<circle cx="{f(c[0])}" cy="{f(c[1])}" r="{f(r)}" fill="{fill}"/>'


def lerp(a, b, t):
    return (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)


def up(p, z):
    return (p[0], p[1] - z)


def polar(c, deg, r, squash=1.0):
    a = math.radians(deg)
    return (c[0] + r * math.cos(a), c[1] + r * math.sin(a) * squash)


def group(body, dx=0.0, dy=0.0, s=1.0, flip=False):
    sx = -s if flip else s
    return f'<g transform="translate({f(dx)} {f(dy)}) scale({f(sx)} {f(s)})">{body}</g>'


BEADS = 'stroke-dasharray="0 2.6" stroke-linecap="round"'


def _centre(points):
    return (sum(p[0] for p in points) / len(points), sum(p[1] for p in points) / len(points))


def inset(points, d):
    """Pull a convex outline in by about d units, towards its centre."""
    c = _centre(points)
    r = sum(math.hypot(p[0] - c[0], p[1] - c[1]) for p in points) / len(points)
    k = max(0.2, 1 - d / max(r, 0.01))
    return [(c[0] + (p[0] - c[0]) * k, c[1] + (p[1] - c[1]) * k) for p in points]


def smooth_d(points):
    n = len(points)
    mids = [lerp(points[i], points[(i + 1) % n], 0.5) for i in range(n)]
    d = f'M{f(mids[-1][0])},{f(mids[-1][1])}'
    for i in range(n):
        d += f' Q{f(points[i][0])},{f(points[i][1])} {f(mids[i][0])},{f(mids[i][1])}'
    return d + ' Z'


def _outline(points, fill, stroke, sw, smooth, extra=''):
    if not smooth:
        return poly(points, fill, stroke, sw, extra)
    return f'<path d="{smooth_d(points)}" fill="{fill}" stroke="{stroke}" stroke-width="{f(sw)}" stroke-linejoin="round" {extra}/>'


def shape(points, base, kind='dots', mark=CREAM, rim=None, sw=1.6, rim_w=2.4, s=1.0, smooth=False, plain=False):
    """A filled shape the Mysore way: flat colour with a fine outline, and an optional coloured rim
    (gold on deva pieces, copper on asura ones) drawn as a band just inside the edge."""
    out = [_outline(points, rim or base, INK, sw, smooth)]
    if rim:
        out.append(_outline(inset(points, rim_w), base, 'none', 0, smooth))
    return ''.join(out)


def blob(c, rx, ry, base, kind='dots', mark=CREAM, rim=None, sw=1.3, rim_w=2.0, s=1.0, plain=False):
    out = [ellipse(c, rx, ry, rim or base, INK, sw)]
    if rim:
        out.append(ellipse(c, max(0.5, rx - rim_w), max(0.5, ry - rim_w), base, 'none', 0))
    return ''.join(out)


def limbs(points, color, w=3.4):
    """An arm or leg: a coloured stroke with an outline."""
    return pline(points, INK, w + 1.8) + pline(points, color, w)


# ---------------------------------------------------------------- raised gold

def metal(side):
    return (GOLD, GOLD_D, GOLD_L) if side == 'deva' else (COPPER, COPPER_D, COPPER_L)


def gold_poly(points, base=GOLD, edge=GOLD_D, hi=GOLD_L):
    """Gold leaf as one flat shape with a dark edge (the full painting adds relief)."""
    if not full():
        return poly(points, base, edge, 1.1)
    out = [poly([(x + 0.7, y + 0.9) for x, y in points], edge, 'none', 0)]
    out.append(poly(points, base, edge, 0.6))
    c = _centre(points)
    out.append(circle((c[0] - 1, c[1] - 1), 0.9, hi, 'none', 0))
    return ''.join(out)


def gold_dot(c, r=1.4, base=GOLD, edge=GOLD_D, hi=GOLD_L):
    if not full():
        return '' if r < 1.0 else circle(c, r, base, edge, 0.8)
    return (circle((c[0] + 0.5, c[1] + 0.6), r, edge, 'none', 0) + circle(c, r, base, edge, 0.4)
            + circle((c[0] - r * 0.35, c[1] - r * 0.35), r * 0.38, hi, 'none', 0))


def gold_line(a, b, w=1.8, base=GOLD, edge=GOLD_D, hi=GOLD_L):
    return line(a, b, edge, w + 1.0) + line(a, b, base, w)


def gold_path(d, w=1.8, base=GOLD, edge=GOLD_D, hi=GOLD_L):
    return path(d, 'none', edge, w + 1.0) + path(d, 'none', base, w)


def bead_row(a, b, n, r=1.0, base=GOLD, edge=GOLD_D, hi=GOLD_L):
    """A row of gesso beads: only in the full painting."""
    if not full():
        return ''
    return ''.join(gold_dot(lerp(a, b, (k + 0.5) / n), r, base, edge, hi) for k in range(n))


# ---------------------------------------------------------------- architecture

def arch_uv(u0, u1, v0, v1, lobes=5, rise=None):
    """A Mysore scalloped (multi-foiled) arch in face coordinates (u along the face, v up)."""
    rise = rise if rise is not None else (u1 - u0) * 16
    out = [(u0, v0), (u0, v1)]
    n = 28
    for k in range(1, n):
        t = k / n
        v = v1 + rise * math.sin(math.pi * t) ** 0.75
        v -= rise * 0.14 * abs(math.sin(lobes * math.pi * t))
        v += rise * 0.18 * max(0, 1 - abs(2 * t - 1) * 6)
        out.append((u0 + (u1 - u0) * t, v))
    return out + [(u1, v1), (u1, v0)]


class Face:
    """One visible wall face of a block from z0 to z1: 'L' is the face along gx at gy = y1 (it
    faces the viewer's left), 'R' the face along gy at gx = x1. at(u, v): u tiles along the face
    from its front-left end, v pixels up from the ground."""

    def __init__(self, x0, y0, x1, y1, face):
        self.x0, self.y0, self.x1, self.y1, self.face = x0, y0, x1, y1, face
        self.length = (x1 - x0) if face == 'L' else (y1 - y0)

    def at(self, u, v):
        if self.face == 'L':
            return P(self.x0 + u, self.y1, v)
        return P(self.x1, self.y1 - u, v)


def arcade(face, n, v0, v1, inner=MAROON_D, side='deva', margin=0.12, rise=None):
    """n scalloped arches along a face, each dark inside with a gold (or copper) edge."""
    m, ml, _ = metal(side)
    out = []
    step = (face.length - 2 * margin) / n
    for k in range(n):
        u0 = margin + k * step + step * 0.16
        u1 = margin + (k + 1) * step - step * 0.16
        q = [face.at(u, v) for u, v in arch_uv(u0, u1, v0, v1, rise=rise)]
        out.append(poly(q, inner, INK, 1.1))
        out.append(pline(q[1:-1], ml, 2.6) + pline(q[1:-1], m, 1.5))
    return ''.join(out)


def face_band(face, v0, v1, color, side='deva'):
    """A painted band along a face, with a gold (or copper) line through it."""
    a, b, c, d = face.at(0, v0), face.at(face.length, v0), face.at(face.length, v1), face.at(0, v1)
    m, _, _ = metal(side)
    return poly([a, b, c, d], color, INK, 1.0) + line(face.at(0.04, (v0 + v1) / 2), face.at(face.length - 0.04, (v0 + v1) / 2), m, 1.4)


def onion_dome(base, rx, h, side='deva', fill=None, finial=True):
    """A Mysore palace dome: a bulb narrowing to a point, ribbed, with a kalasha finial. Returns
    (svg, finial tip)."""
    cx, by = base
    m, ml, mh = metal(side)
    fill = fill or m
    shape_ = (f'M{f(cx - rx)},{f(by)} C{f(cx - rx * 1.55)},{f(by - h * 0.45)} {f(cx - rx * 0.35)},{f(by - h * 0.78)} '
              f'{f(cx)},{f(by - h)} C{f(cx + rx * 0.35)},{f(by - h * 0.78)} {f(cx + rx * 1.55)},{f(by - h * 0.45)} '
              f'{f(cx + rx)},{f(by)} Z')
    out = [path(shape_, fill, INK, 1.5)]
    for s in (-1 / 3, 1 / 3):
        out.append(path(f'M{f(cx + rx * s)},{f(by)} Q{f(cx + rx * s * 1.35)},{f(by - h * 0.5)} {f(cx)},{f(by - h)}',
                        'none', ml, 1.0))
    out.append(ellipse((cx, by), rx, rx * 0.3, ml, INK, 1.0))
    tip = (cx, by - h)
    if not finial:
        return ''.join(out) + gold_dot(tip, 1.4, m, ml, mh), tip
    out.append(line(tip, (cx, tip[1] - 7), INK, 1.6))
    out.append(gold_dot((cx, tip[1] - 3), 1.6, m, ml, mh) + gold_dot((cx, tip[1] - 7), 1.2, m, ml, mh))
    return ''.join(out), (cx, tip[1] - 7)


def kiosk(base, s=1.0, side='deva', dome_fill=None):
    """A chhatri: two slim pillars under a small dome, on a roof corner."""
    out = []
    w, hgt = 4.5 * s, 9 * s
    pillar = IVORY if side == 'deva' else AUB_L
    for dx in (-w, w):
        out.append(line((base[0] + dx, base[1]), (base[0] + dx, base[1] - hgt), INK, 2.6))
        out.append(line((base[0] + dx, base[1]), (base[0] + dx, base[1] - hgt), pillar, 1.2))
    out.append(poly([(base[0] - w - 1.5, base[1] - hgt), (base[0] + w + 1.5, base[1] - hgt),
                     (base[0] + w + 1.5, base[1] - hgt - 2), (base[0] - w - 1.5, base[1] - hgt - 2)],
                    MAROON if side == 'deva' else SOOT, INK, 1.0))
    d, _ = onion_dome((base[0], base[1] - hgt - 2), w + 0.5, 10 * s, side,
                      dome_fill or (GREEN if side == 'deva' else AUB_L))
    return ''.join(out) + d


def flag(base, h=26, flip=1, side='deva', frame=0):
    lean = (0, 3, 1, -2)[frame % 4]
    top = (base[0], base[1] - h)
    color = MAROON if side == 'deva' else SOOT
    m, ml, mh = metal(side)
    sh = [top, (top[0] + 16 * flip, top[1] + 3 + lean), (top[0] + 11 * flip, top[1] + 6.5 + lean * 0.6),
          (top[0] + 16 * flip, top[1] + 10 + lean * 0.5), (top[0], top[1] + 11)]
    return (line(base, top, INK, 1.6) + poly(sh, color, INK, 1.1) + pline(sh[1:], m, 1.2)
            + gold_dot(top, 1.4, m, ml, mh))


def merlons(a, b, n, color=IVORY, spikes=False):
    """A parapet along a roof edge: Mysore's little pointed merlons, or bone spikes on asura
    walls."""
    out = []
    for k in range(n):
        p = lerp(a, b, (k + 0.5) / n)
        if spikes:
            out.append(poly([(p[0] - 2.2, p[1]), (p[0], p[1] - 8), (p[0] + 2.2, p[1])], BONE, INK, 0.9))
        else:
            out.append(poly([(p[0] - 2, p[1]), (p[0] + 2, p[1]), (p[0] + 2, p[1] - 4), (p[0], p[1] - 5.5), (p[0] - 2, p[1] - 4)],
                            color, INK, 0.9))
    return ''.join(out)


# ---------------------------------------------------------------- ground and walls

DARK_WALLS = (AUB, AUB_D, AUB_L, WINE, WINE_D, SOOT)


def foot_mat(w, h, fill=YARD, pad=0.12, x0=0.0, y0=0.0):
    """A stone courtyard under a building, with a maroon border line inside its edge."""
    c = [P(x0 + pad, y0 + pad), P(x0 + w - pad, y0 + pad), P(x0 + w - pad, y0 + h - pad), P(x0 + pad, y0 + h - pad)]
    out = [poly(c, fill, INK, 1.0)]
    i = 0.22
    inner = [P(x0 + pad + i, y0 + pad + i), P(x0 + w - pad - i, y0 + pad + i), P(x0 + w - pad - i, y0 + h - pad - i),
             P(x0 + pad + i, y0 + h - pad - i)]
    dark = fill in DARK_WALLS or fill in ('#6d5a5e', '#7a6a62')
    out.append(poly(inner, 'none', SOOT if dark else MAROON, 1.2))
    return ''.join(out)


def tri_band(a, b, h=3.2, color=VERM, n=None, sw=0.6):
    """Mysore's border along a wall foot or frame: a gold line with a row of small scallops."""
    ln = math.hypot(b[0] - a[0], b[1] - a[1])
    n = n or max(2, int(ln / 6))
    metal_ = COPPER if color in (BLOOD, COPPER, EMBER, SOOT, AUB, AUB_D, WINE, WINE_D) else GOLD
    out = [line(a, b, INK, 2.6), line(a, b, metal_, 1.4)]
    for k in range(n):
        p0, p1 = lerp(a, b, k / n), lerp(a, b, (k + 1) / n)
        m = lerp(p0, p1, 0.5)
        out.append(path(f'M{f(p0[0])},{f(p0[1])} Q{f(m[0])},{f(m[1] - h * 1.3)} {f(p1[0])},{f(p1[1])}', 'none', metal_, 1.1))
    return ''.join(out)


def zigzag(a, b, amp=3.0, n=None, sw=1.3, color=VERM):
    ln = math.hypot(b[0] - a[0], b[1] - a[1])
    return tri_band(a, b, amp, color, n or max(2, int(ln / 7)), 0.6)


# A Gond or Warli colour that callers pass for a wall or plinth, and the Mysore wall it becomes.
WALL_SWAP = {GOLD: STONE, GOLD_D: IVORY_D, '#efe2b0': IVORY_S}


def box(x0, y0, x1, y1, z, top=YARD, left=WALL, right=WALL_S, band=True, door=None, z0=0.0,
        band_color=VERM, band_kind='dots', band_mark=VERM):
    """A palace block from z0 up to z0 + z: the two faces we see, then the top. Walls 22 and taller get an arcade of
    scalloped arches; walls 12 and taller a maroon band with a gold line under the roof. door:
    where along the left face (0 to 1) a big arched doorway stands. Dark walls draw an asura
    block: aubergine with copper, and arches glowing ember."""
    left, right, top = WALL_SWAP.get(left, left), WALL_SWAP.get(right, right), WALL_SWAP.get(top, top) if top else top
    dark = left in DARK_WALLS
    side = 'asura' if dark else 'deva'
    a, b, c, d = (up(P(x0, y0), z0), up(P(x1, y0), z0), up(P(x1, y1), z0), up(P(x0, y1), z0))
    out = [poly([d, c, up(c, z), up(d, z)], left, INK, 1.5), poly([c, b, up(b, z), up(c, z)], right, INK, 1.5)]
    fl, fr = Face(x0, y0, x1, y1, 'L'), Face(x0, y0, x1, y1, 'R')
    h = z  # the walls rise z above z0
    if h >= 22:
        inner = EMBER if dark else MAROON_D
        for face in (fl, fr):
            n = max(1, round(face.length / 0.75))
            if face.length >= 0.6:
                out.append(arcade(face, n, z0 + 2, z0 + h * 0.5, inner, side, rise=min(9, h * 0.22)))
    if band and h >= 12:
        color = SOOT if dark else (band_color if band_color not in (GOLD, YEL) else MAROON)
        bz0, bz1 = z0 + z - min(6, h * 0.25), z0 + z - 1.5
        for face in (fl, fr):
            out.append(face_band(face, bz0, bz1, color, side))
    if door is not None:
        u = door * fl.length
        q = [fl.at(uu, v) for uu, v in arch_uv(u - 0.22, u + 0.22, z0, z0 + min(h * 0.62, 20), rise=8)]
        out.append(poly(q, EMBER if dark else MAROON_D, INK, 1.3))
        m, ml, _ = metal(side)
        out.append(pline(q[1:-1], ml, 2.8) + pline(q[1:-1], m, 1.6))
    if top:
        out.append(poly([up(a, z), up(b, z), up(c, z), up(d, z)], top, INK, 1.5))
    return ''.join(out)


ASURA_ROOFS = (NIGHT, NIGHT_D, PLUM, PLUM_D, AUB, AUB_D, WINE, WINE_D, SOOT)


def roof(x0, y0, x1, y1, z, h, fill=None, ridge=0.0, hatch=True):
    """A Mysore pavilion roof over the block: maroon slopes to a point (or a short ridge along x)
    with gold eaves and ridge, and a small gold finial. A dark fill (asura) gives aubergine slopes
    with copper trim. Returns (svg, apex)."""
    a, b, c, d = (up(P(x0, y0), z), up(P(x1, y0), z), up(P(x1, y1), z), up(P(x0, y1), z))
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    r1 = up(P(cx - ridge, cy), z + h)
    r2 = up(P(cx + ridge, cy), z + h)
    eave = 3
    b = (b[0] + eave, b[1])
    c = (c[0], c[1] + eave)
    d = (d[0] - eave, d[1])
    asura = fill in ASURA_ROOFS
    s1, s2 = (WINE, WINE_D) if asura else (MAROON_L, MAROON)
    m = COPPER if asura else GOLD
    out = [poly([d, c, r2, r1], s1, INK, 1.5), poly([c, b, r2], s2, INK, 1.5)]
    out.append(line(d, c, INK, 4.0) + line(c, b, INK, 4.0) + line(d, c, m, 2.4) + line(c, b, m, 2.4))
    out.append(line(c, r2, m, 1.6))
    if ridge:
        out.append(line(r1, r2, INK, 3.2) + line(r1, r2, m, 1.8))
    apex = r1 if not ridge else lerp(r1, r2, 0.5)
    out.append(gold_dot(apex, 1.8, m, COPPER_D if asura else GOLD_D))
    return ''.join(out), apex


def pennant(base, h=34, frame=0, color=VERM):
    """A pole with a swallow-tailed flag edged in gold: maroon for devas, soot with copper for a
    dark colour (asuras)."""
    side = 'asura' if color in (INK, NIGHT, NIGHT_D, SOOT, AUB, AUB_D) else 'deva'
    return flag(base, h, 1, side, frame)


def leaf(base, tip, wdt, fill, mark=CREAM, veins=True):
    """A soft rounded leaf, flat green."""
    dx, dy = tip[0] - base[0], tip[1] - base[1]
    ln = math.hypot(dx, dy) or 1
    nx, ny = -dy / ln * wdt, dx / ln * wdt
    m1 = (base[0] + dx * 0.55 + nx, base[1] + dy * 0.55 + ny)
    m2 = (base[0] + dx * 0.55 - nx, base[1] + dy * 0.55 - ny)
    d = (f'M{f(base[0])},{f(base[1])} Q{f(m1[0])},{f(m1[1])} {f(tip[0])},{f(tip[1])} '
         f'Q{f(m2[0])},{f(m2[1])} {f(base[0])},{f(base[1])} Z')
    fill = {GOLD: GREEN_L, GREEN: GREEN_L}.get(fill, fill)
    return path(d, fill, INK, 1.1)


TREE_LEAVES = (GREEN_L, LEAF, GREEN_L)


def tree(base, h=30, r=18, colors=TREE_LEAVES, bird=False):
    """A Mysore painting tree: a slim trunk and a crown of soft rounded leaf clumps, with a few
    gold fruits."""
    out = [poly([(base[0] - 2.2, base[1]), (base[0] + 2.2, base[1]), (base[0] + 1.3, base[1] - h), (base[0] - 1.3, base[1] - h)],
                WOOD, INK, 1.2)]
    crown = (base[0], base[1] - h - r * 0.4)
    clumps = [(-0.55, 0.15, 0.6, LEAF), (0.55, 0.15, 0.6, LEAF), (0, -0.35, 0.68, GREEN_L), (-0.35, -0.05, 0.62, GREEN_L),
              (0.38, -0.08, 0.6, GREEN_L), (0, 0.25, 0.55, LEAF)]
    for dx, dy, s, col in clumps:
        out.append(circle((crown[0] + dx * r, crown[1] + dy * r), r * s * 0.62, col, INK, 1.2))
    for dx, dy in ((-0.3, 0.05), (0.25, -0.1), (0.05, 0.3)):
        out.append(gold_dot((crown[0] + dx * r, crown[1] + dy * r), max(1.2, r * 0.08)))
    if bird:
        out.append(songbird((crown[0] + 2, crown[1] - r * 0.6)))
    return ''.join(out)


def songbird(at, body=GREEN_L, tail=GREEN):
    """A parrot, the bird of Mysore paintings, sitting on a branch, facing right."""
    bx, by = at
    return (poly([(bx - 6, by), (bx + 3, by - 4), (bx + 6, by), (bx, by + 2)], LEAF, INK, 0.9)
            + poly([(bx - 6, by), (bx - 13, by - 3), (bx - 12, by + 3)], GREEN, INK, 0.8)
            + circle((bx + 5, by - 4), 2.4, LEAF, INK, 0.8) + dot((bx + 5.6, by - 4.4), 0.6, INK)
            + poly([(bx + 7, by - 4.6), (bx + 9.6, by - 3), (bx + 7, by - 2.2)], MAROON, INK, 0.5))


def sun(c, r=5, color=VERM):
    """A gold sun disc with pointed rays."""
    out = []
    for a in range(0, 360, 30):
        out.append(poly([polar(c, a - 10, r + 0.6), polar(c, a, r + 5), polar(c, a + 10, r + 0.6)], GOLD, GOLD_D, 0.8))
    out.append(circle(c, r + 1, GOLD, GOLD_D, 1.0) + circle(c, r * 0.45, MAROON, INK, 0.7))
    return ''.join(out)


def fish(c, s=1.0, body=SKY, tail=GOLD):
    x, y = c
    return (path(f'M{f(x - 4.4 * s)},{f(y)} q{f(4 * s)},{f(-4 * s)} {f(8 * s)},0 q{f(-4 * s)},{f(4 * s)} {f(-8 * s)},0 Z', body, INK, 0.7)
            + path(f'M{f(x - 4.4 * s)},{f(y)} l{f(-2.4 * s)},{f(-2 * s)} l0,{f(4 * s)} Z', tail, INK, 0.6))


def medallion(c, r=7.5, ring=GREEN):
    """A wall ornament: a gold disc with a ring and a maroon jewel at its centre."""
    return (circle(c, r, ring if ring not in (GOLD,) else GREEN, INK, 1.1) + circle(c, r * 0.72, GOLD, GOLD_D, 0.9)
            + circle(c, r * 0.3, MAROON, INK, 0.7))


# ---------------------------------------------------------------- people

FIGURE = 1.3      # the Gond figure's scale, so callers that pass it keep their size
_GOND_TALL = 46   # the Gond figure's height before scaling
_MY_TALL = 52     # this kit's figure height at scale 1

HEAD = (2.2, -46.2)
HEAD_PIVOT = (1.8, -40.5)


def head_scale():
    """The game version gets a bigger head so a troop still reads at map size."""
    return 1.0 if full() else 1.32


def limb(pts_, color, w):
    return pline(pts_, INK, w + W(2.2, 1.4)) + pline(pts_, color, w)


def face(skin, kind='calm'):
    """A profile head facing right."""
    hx, hy = HEAD
    out = [ellipse((hx - 2.6, hy - 0.5), 3.4, 3.8, HAIR, INK, W(1.0, 0.6))]
    out.append(path(f'M{f(hx - 4.6)},{f(hy - 1)} C{f(hx - 4.8)},{f(hy - 6.5)} {f(hx + 3.5)},{f(hy - 7)} {f(hx + 4.6)},{f(hy - 2.4)} '
                    f'L{f(hx + 5.8)},{f(hy + 0.4)} L{f(hx + 4.6)},{f(hy + 1.2)} C{f(hx + 4.6)},{f(hy + 4.2)} {f(hx + 2)},{f(hy + 5.8)} '
                    f'{f(hx - 1)},{f(hy + 5.2)} C{f(hx - 4)},{f(hy + 4)} {f(hx - 4.8)},{f(hy + 2)} {f(hx - 4.6)},{f(hy - 1)} Z',
                    skin, INK, W(1.2, 0.7)))
    out.append(path(f'M{f(hx - 4.6)},{f(hy - 1)} C{f(hx - 4.2)},{f(hy - 5.8)} {f(hx + 3)},{f(hy - 6.8)} {f(hx + 4.4)},{f(hy - 3)} '
                    f'C{f(hx + 1)},{f(hy - 4.2)} {f(hx - 1.5)},{f(hy - 3.2)} {f(hx - 2.4)},{f(hy - 0.4)} Z', HAIR, 'none', 0))
    fierce = kind == 'fierce'
    out.append(dot((hx + 2.8, hy - 0.6), 1.05, EMBER if fierce else INK))
    return ''.join(out)


def crown(kind, side='deva'):
    hx, hy = HEAD
    m, ml, mh = metal(side)
    out = []
    if kind == 'kirita':
        out.append(gold_poly([(hx - 4.6, hy - 4), (hx + 4.6, hy - 4), (hx + 3.6, hy - 9), (hx + 0.2, hy - 17), (hx - 3.4, hy - 9)], m, ml, mh))
        out.append(gold_line((hx - 4.4, hy - 5), (hx + 4.4, hy - 5), 1.6, m, ml, mh))
        out.append(circle((hx, hy - 9.6), 1.3, MAROON, INK, 0.6))
    elif kind == 'cap':
        out.append(gold_poly([(hx - 4.8, hy - 2.6), (hx - 4, hy - 6.2), (hx, hy - 8.2), (hx + 4, hy - 6.4), (hx + 4.8, hy - 2.8)], m, ml, mh))
        out.append(gold_dot((hx, hy - 9), 1.2, m, ml, mh))
    elif kind == 'turban':
        out.append(path(f'M{f(hx - 5)},{f(hy - 2)} C{f(hx - 6)},{f(hy - 9)} {f(hx + 5)},{f(hy - 10)} {f(hx + 5.2)},{f(hy - 3)} Z', IVORY, INK, 1.1))
        out.append(path(f'M{f(hx - 4.4)},{f(hy - 4.4)} Q{f(hx)},{f(hy - 8)} {f(hx + 4.8)},{f(hy - 5.2)}', 'none', MAROON, 1.4))
        out.append(gold_dot((hx + 1.5, hy - 6.6), 1.0))
    elif kind == 'turban2':
        out.append(path(f'M{f(hx - 5)},{f(hy - 2)} C{f(hx - 6)},{f(hy - 9)} {f(hx + 5)},{f(hy - 10)} {f(hx + 5.2)},{f(hy - 3)} Z', MAROON, INK, 1.1))
        out.append(path(f'M{f(hx - 4.4)},{f(hy - 4.4)} Q{f(hx)},{f(hy - 8)} {f(hx + 4.8)},{f(hy - 5.2)}', 'none', GOLD, 1.4))
    elif kind == 'horns':
        out.append(gold_line((hx - 4.6, hy - 3.6), (hx + 4.6, hy - 3.6), 1.8, m, ml, mh))
        for sx in (-1, 1):
            b = (hx + sx * 3.4, hy - 4.4)
            out.append(path(f'M{f(b[0] - 1.4)},{f(b[1])} Q{f(b[0] + sx * 5)},{f(b[1] - 2)} {f(b[0] + sx * 5.5)},{f(b[1] - 9)} '
                            f'Q{f(b[0] + sx * 2.5)},{f(b[1] - 3.5)} {f(b[0] + 1.4)},{f(b[1])} Z', BONE, INK, 1.1))
    elif kind == 'spikes':
        out.append(gold_line((hx - 4.6, hy - 3.6), (hx + 4.6, hy - 3.6), 1.6, m, ml, mh))
        for k, x in enumerate((-3.2, 0, 3.2)):
            out.append(poly([(hx + x - 1.4, hy - 4.2), (hx + x * 1.4, hy - 10 - (k == 1) * 2), (hx + x + 1.4, hy - 4.2)], BONE, INK, 1.0))
    return ''.join(out)


def person(step=0, skin=PEACH, skin_d=PEACH_D, cloth=MAROON, sash=GREEN, arms=None, crown_kind='cap',
           side='deva', halo=None, back='', front='', s=1.0, kind='calm', armour=False, legs=None):
    """A figure facing right, feet at (0, 0), about 52 units tall before s. The game version has
    a bigger head and a broader body than a Mysore painting's slim figures, so it reads at map
    size. arms: [(shoulder, elbow, hand)] for the back then the front arm. legs, if given:
    [(hip, knee, foot)] x 2 (for riders). Returns (svg, [back hand, front hand]) scaled by s."""
    sh = -37
    m, ml, mh = metal(side)
    arms = arms or [((-3, sh + 1), (-5, sh + 8), (-4.5, sh + 15)), ((5, sh + 1), (7.5, sh + 8), (8, sh + 15))]
    halo = (side == 'deva') if halo is None else halo
    hs = head_scale()
    head_t = '' if hs == 1.0 else (f' transform="translate({HEAD_PIVOT[0]} {HEAD_PIVOT[1]}) scale({hs}) '
                                   f'translate({-HEAD_PIVOT[0]} {-HEAD_PIVOT[1]})"')
    body_t = '' if full() else ' transform="translate(0.6 0) scale(1.22 1) translate(-0.6 0)"'
    lw = W(4.6, 3.0)
    out = []
    if halo:
        hx, hy = HEAD
        out.append(f'<g{head_t}>' + circle((hx, hy - 1), 9.2, 'none', GOLD, 2.0) + '</g>')
    out.append(back)
    a0 = arms[0]
    out.append(limb(list(a0), skin_d, lw))
    hip = -21
    bl, fl = legs or ([(-1.2, hip), (-1.6 - step * 0.5, -10.5), (-2.4 - step, -1)],
                      [(2.2, hip), (2.8 + step * 0.5, -10.5), (3.8 + step, -1)])
    out.append(limb(bl, skin_d, lw))
    if bl[-1][1] > -4:
        out.append(ellipse((bl[-1][0] + 1.4, bl[-1][1] + 0.4), 2.4, 1.1, skin_d, INK, 0.9))
    out.append(f'<g{body_t}>')
    hem = [(-5 - step * 0.45, -11.5), (7.5 + step * 0.45, -11.5)]
    out.append(poly([(-5, -26), (6.2, -26), hem[1], (1.5, -9.5), hem[0]], cloth, INK, 1.2))
    out.append(gold_line((hem[0][0] + 0.6, hem[0][1] - 0.5), (hem[1][0] - 0.6, hem[1][1] - 0.5), 1.8, m, ml, mh))
    out.append('</g>')
    out.append(limb(fl, skin, lw))
    if fl[-1][1] > -4:
        out.append(ellipse((fl[-1][0] + 1.4, fl[-1][1] + 0.4), 2.5, 1.1, skin, INK, 0.9))
    out.append(f'<g{body_t}>')
    out.append(path('M-4.6,-25.5 C-5.8,-30.5 -5.6,-35.5 -3.6,-37.6 L5.8,-37.6 C7.2,-35 7,-30 5.6,-25.5 Z', skin, INK, 1.2))
    if armour:
        out.append(gold_poly([(-4.2, -36.5), (5.6, -36.5), (5.4, -30), (0.6, -28.2), (-4.4, -30)], m, ml, mh))
    out.append(poly([(-4, -37.2), (-1, -37.6), (6, -28), (3.6, -26.2)], sash, INK, 1.0))
    out.append(gold_line((-5, -25.8), (5.8, -25.8), 1.8, m, ml, mh))
    out.append(limb([(1.4, -37), (1.8, -40.5)], skin, W(3.0, 2.6)))
    out.append(gold_path('M-2.4,-36.8 Q1.2,-32.6 4.8,-36.8', 1.5, m, ml, mh))
    out.append('</g>')
    out.append(f'<g{head_t}>' + face(skin, kind) + crown(crown_kind, side) + '</g>')
    a1 = arms[1]
    out.append(limb(list(a1), skin, lw))
    out.append(gold_dot(lerp(a1[0], a1[1], 0.45), 1.2, m, ml, mh))
    out.append(front)
    body = ''.join(out)
    hands = [a0[2], a1[2]]
    if s != 1.0:
        body = f'<g transform="scale({f(s)})">{body}</g>'
        hands = [(x * s, y * s) for x, y in hands]
    return body, hands


def head_top_of(s=1.0, crown_h=8.2):
    """The y of the top of a person's head (crown_h: how far the crown rises above HEAD)."""
    hs = head_scale()
    return (HEAD_PIVOT[1] + (HEAD[1] - crown_h - HEAD_PIVOT[1]) * hs) * s


DEVA = {'skin': PEACH, 'skin_d': PEACH_D, 'cloth': MAROON, 'sash': GREEN}
ASURA = {'skin': AUB_L, 'skin_d': AUB, 'cloth': WINE_D, 'sash': SOOT}
DARK_FILLS = (NIGHT, NIGHT_D, NIGHT_L, PLUM, PLUM_D, INK, AUB, AUB_D, AUB_L, WINE, WINE_D, SOOT)


def _gond_arm(p):
    """A Gond-kit arm point (shoulders at x = +-8, y = -37) in this kit's frame."""
    return (p[0] * 0.62 + 1, p[1] + 0.5)


def figure(pose='idle', fill=CREAM, accent=None, s=FIGURE, arms=None, legs=None, head_r=5.2, halo=True,
           skirt=None):
    """The Gond kit's figure call, drawn as a Mysore person, for modules ported from it. A dark
    fill draws an asura, anything else a deva. accent: the garment colour. arms and legs are in
    the Gond frame and are mapped onto this kit's figure. Returns (svg, [back hand, front hand])."""
    side = 'asura' if fill in DARK_FILLS else 'deva'
    c = ASURA if side == 'asura' else DEVA
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 2}.get(pose, 0)
    k = s * _GOND_TALL / _MY_TALL
    am = [tuple(_gond_arm(p) for p in a) for a in arms] if arms else None
    lg = [tuple((p[0] * 0.6, p[1] * 1.1) for p in leg) for leg in legs] if legs else None
    cloth = accent if accent and accent not in (CREAM,) else c['cloth']
    if side == 'deva' and cloth in (GOLD, YEL):
        cloth = MAROON
    body, hands = person(step, c['skin'], c['skin_d'], cloth, c['sash'], am, 'cap' if side == 'deva' else 'horns',
                         side, halo and side == 'deva', s=k, legs=lg, kind='fierce' if side == 'asura' else 'calm')
    return body, hands


def head_top(s=FIGURE, head_r=5.2):
    return head_top_of(s * _GOND_TALL / _MY_TALL)


def asura_horns(s=FIGURE, head_r=5.2, h=1.0):
    """Asura figures already wear their horns; kept for modules ported from the Gond kit."""
    return ''


def shadow(r=11):
    return f'<ellipse cx="1" cy="0" rx="{f(r)}" ry="{f(r * 0.38)}" fill="{OUT}" opacity="0.22"/>'


def dancers(cx, cy, rx, ry, n=10, fill=CREAM, s=0.32):
    """A ring of small dancing figures holding hands."""
    q = [(cx + rx * math.cos(math.radians(360 * k / n + 8)), cy + ry * math.sin(math.radians(360 * k / n + 8)))
         for k in range(n)]
    out = [ellipse((cx, cy - 9), rx, ry, 'none', GOLD, 1.2)]
    for k in sorted(range(n), key=lambda k: q[k][1]):
        body, _ = figure('walk1' if k % 2 else 'walk2', fill, (MAROON, GREEN, SKY_D)[k % 3], s=s, halo=False)
        out.append(group(body, *q[k]))
    return ''.join(out)
