"""Comic book drawing kit: the palette and the shapes every comic book sprite is built from.

The comic book style draws the game like a printed comic: heavy black ink round everything,
flat bright colours, a hard shadow on the side away from the light filled with Ben-Day halftone
dots, solid black doorways and arches (spot blacks), and white gloss on gold and domes. Light
comes from the upper left, so left faces are lit and right faces sit in shadow.

Halftone dots blur into grey at troop size, so fighters use one flat shadow colour in the game;
buildings, which are drawn much bigger, keep their dots. The full panel detail (DETAIL = 'full')
is used by the story cards: halftone on fighters too, eye whites, muscle lines and speed lines.

The sides: devas wear the hero colours (blue, red and yellow) with a yellow halo; asuras take the
classic villain pairing of purple and acid green, with bone horns, red eyes and dark iron, and
their halls glow green from inside.

Same tile maths as the Pattachitra set (camp_art.P: 56 x 28 tiles, z lifts in pixels), so every
drawing sits on the same footprint and anchor as its Pattachitra twin. Function names, arguments
and colour names follow the Mysore kit (tools/art/mysore/base.py), so the comic modules line up
sprite for sprite with the Mysore ones; the names keep their Mysore meaning (IVORY is the main wall
colour, MAROON the main deva accent, GOLD the deva metal, AUB the asura body, COPPER the asura
metal) but hold comic colours.
"""
import math

from camp_art import P, f, pts  # noqa: F401  (re-exported for the other comic modules)

# ---------------------------------------------------------------- palette

OUT = '#141414'       # black ink
CREAM = '#fff8e7'
WHITE_ = '#ffffff'
GROUND = '#cfe28d'    # the map's bright grass ground (mapPalette.ts paints it)
STONE = '#e6d3ad'     # courtyards and plinths
IVORY = '#f3d091'     # sandstone walls, lit
IVORY_S = '#d9a45f'   # sandstone, the shadow face (dotted with IVORY_D)
IVORY_D = '#a86b33'
IVORY_T = '#fbe7bb'   # sandstone tops
MAROON = '#e1352b'    # hero red
MAROON_D = '#a11f19'
MAROON_L = '#ff6e57'
GREEN = '#36a548'
GREEN_D = '#1f7232'
GREEN_L = '#7dd25a'
SKY = '#5aa8f2'       # the champion's god-blue skin
SKY_D = '#2c6dc5'
HERO_BLUE = '#2b63d6'
HERO_BLUE_D = '#163a8c'
PEACH = '#f7bf8d'
PEACH_D = '#d6855a'
ROSE = '#ff7fa8'
GOLD = '#ffcd1c'      # gold yellow
GOLD_L = '#ffffff'    # gold's highlight is a white gloss
GOLD_D = '#e8920c'
GOLD_DOT = '#c2560a'  # halftone dots in gold's shadow
HAIR = '#1b1b2c'
WOOD = '#b9752f'
WOOD_D = '#7a461b'
AUB = '#7442b0'       # asura purple: walls and bodies
AUB_D = '#43226e'
AUB_L = '#9d6ad6'
WINE = '#6fc22a'      # the asuras' second colour: acid green
WINE_D = '#3f7f14'
SOOT = '#2a1347'      # near-black purple
COPPER = '#4b4c5e'    # asura metal: dark iron
COPPER_D = '#2c2d3a'
COPPER_L = '#7d7f96'
ACID = '#a6ea3c'      # the green glow in asura halls and their fires
ACID_L = '#e3ff9a'
EMBER = '#ff5a1f'     # fire
FLAME = '#ffb21c'
BONE = '#f5ecd2'
RED_EYE = '#ff2a2a'
SEA_C = '#2aa2df'
SEA_LINE_C = '#ffffff'

# The Gond kit's colour names, so modules ported from it keep working.
INK = OUT
YARD = STONE
YEL = GOLD
YEL_D = GOLD_D
VERM = MAROON
VERM_D = MAROON_D
TURQ = HERO_BLUE
TURQ_D = HERO_BLUE_D
LEAF = '#7dd25a'
LEAF_D = '#36a548'
MAG = ROSE
BLUE = HERO_BLUE
WALL = IVORY
WALL_S = IVORY_S
EARTH = WOOD
EARTH_D = WOOD_D
BARK = '#9a5a26'
BARK_D = '#5e3412'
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
POISON = '#c6dc2a'    # Halahala: a sickly yellow-green
POISON_D = '#6b7a10'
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

DETAIL = 'game'  # 'full' draws the inked-panel detail of the story cards; the game uses 'game'


def full():
    return DETAIL == 'full'


def W(game, full_=None):
    """Ink weight: heavy in the game version, a little lighter in the full panel."""
    if DETAIL == 'game':
        return game * 1.25
    return full_ if full_ is not None else round(game * 0.85, 2)


def ink(sw):
    """Every black line is drawn heavier than the Mysore line it replaces."""
    return sw * (1.3 if DETAIL == 'game' else 1.1)


# ---------------------------------------------------------------- fills

_N = [0]


def start():
    pass


def prune(used):
    pass


def defs():
    return ''


def pat(kind, base, mark=CREAM, s=1.0):
    return base


def lin(c1, c2, x2=0, y2=1, c3=None):
    """Comics have no soft gradients: one flat colour. Returns (defs, fill)."""
    return '', (c2 if c3 else c1)


def rad(c1, c2, c3=None, cx=0.35, cy=0.3):
    return '', c2


def darker(hex_, k=0.62):
    hex_ = hex_.lstrip('#')
    if len(hex_) != 6:
        return OUT
    r, g, b = (int(hex_[i:i + 2], 16) for i in (0, 2, 4))
    return '#%02x%02x%02x' % (int(r * k), int(g * k), int(b * k))


def tone(base, dot_=None, r=1.0, gap=3.4, always=True):
    """Ben-Day halftone: dots of dot_ (a darker base by default) on base, on a 45 degree grid.
    Buildings use it in the game too (it is big enough to read there); fighters only in the full
    panel (always=False). Returns (defs, fill). The pattern is defined right where it is used, so
    every SVG file stays self-contained."""
    if not always and not full():
        return '', base
    if not base.startswith('#'):
        return '', base
    if full():
        r, gap = r * 0.8, gap * 0.75
    dot_ = dot_ or darker(base)
    _N[0] += 1
    i = f'cmt{_N[0]}'
    return (f'<defs><pattern id="{i}" width="{gap:.2f}" height="{gap:.2f}" patternUnits="userSpaceOnUse" '
            f'patternTransform="rotate(45)"><rect width="{gap:.2f}" height="{gap:.2f}" fill="{base}"/>'
            f'<circle cx="{gap / 2:.2f}" cy="{gap / 2:.2f}" r="{r:.2f}" fill="{dot_}"/></pattern></defs>',
            f'url(#{i})')


def toned_poly(points, base, dot_=None, sw=None, r=1.0, gap=3.4, always=True):
    d, g = tone(base, dot_, r, gap, always)
    return d + poly(points, g, INK, sw)


# ---------------------------------------------------------------- primitives

def _cap(extra):
    return '' if 'linecap' in extra else 'stroke-linecap="round" '


def _sw(sw, stroke, default):
    return W(*default) if sw is None else (ink(sw) if stroke == INK else sw)


def poly(points, fill, stroke=INK, sw=None, extra=''):
    sw = _sw(sw, stroke, (1.8, 1.2))
    return (f'<polygon points="{pts(points)}" fill="{fill}" stroke="{stroke}" stroke-width="{f(sw)}" '
            f'stroke-linejoin="round" {extra}/>')


def line(a, b, stroke=INK, sw=None, extra=''):
    sw = _sw(sw, stroke, (1.8, 1.2))
    return (f'<line x1="{f(a[0])}" y1="{f(a[1])}" x2="{f(b[0])}" y2="{f(b[1])}" stroke="{stroke}" '
            f'stroke-width="{f(sw)}" {_cap(extra)}{extra}/>')


def pline(points, stroke=INK, sw=None, fill='none', extra=''):
    sw = _sw(sw, stroke, (1.8, 1.2))
    return (f'<polyline points="{pts(points)}" fill="{fill}" stroke="{stroke}" stroke-width="{f(sw)}" '
            f'{_cap(extra)}stroke-linejoin="round" {extra}/>')


def path(d, fill='none', stroke=INK, sw=None, extra=''):
    sw = _sw(sw, stroke, (1.8, 1.2))
    return (f'<path d="{d}" fill="{fill}" stroke="{stroke}" stroke-width="{f(sw)}" {_cap(extra)}'
            f'stroke-linejoin="round" {extra}/>')


def circle(c, r, fill, stroke=INK, sw=None, extra=''):
    sw = _sw(sw, stroke, (1.4, 1.0))
    return f'<circle cx="{f(c[0])}" cy="{f(c[1])}" r="{f(r)}" fill="{fill}" stroke="{stroke}" stroke-width="{f(sw)}" {extra}/>'


def ellipse(c, rx, ry, fill, stroke=INK, sw=None, extra=''):
    sw = _sw(sw, stroke, (1.4, 1.0))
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
    sw = ink(sw) if stroke == INK else sw
    return f'<path d="{smooth_d(points)}" fill="{fill}" stroke="{stroke}" stroke-width="{f(sw)}" stroke-linejoin="round" {extra}/>'


def shape(points, base, kind='dots', mark=CREAM, rim=None, sw=1.6, rim_w=2.4, s=1.0, smooth=False, plain=False):
    """A filled shape: flat colour with heavy ink, and an optional coloured rim just inside the
    edge."""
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
    """An arm or leg: a coloured stroke inside a black one."""
    return pline(points, INK, w + 2.2) + pline(points, color, w)


# ---------------------------------------------------------------- gold (deva) and iron (asura)

def metal(side):
    return (GOLD, GOLD_D, GOLD_L) if side == 'deva' else (COPPER, COPPER_D, COPPER_L)


def gold_poly(points, base=GOLD, edge=GOLD_D, hi=GOLD_L):
    """A gold (or iron) piece: flat colour in black ink, with a white gloss mark on bigger ones."""
    out = poly(points, base, INK, 1.1)
    if len(points) >= 3:
        xs, ys = [p[0] for p in points], [p[1] for p in points]
        if full() or (max(xs) - min(xs)) + (max(ys) - min(ys)) > 9:
            c = _centre(points)
            out += dot((c[0] - 0.9, c[1] - 0.9), 0.8, WHITE_)
    return out


def gold_dot(c, r=1.4, base=GOLD, edge=GOLD_D, hi=GOLD_L):
    if not full() and r < 1.0:
        return ''
    return circle(c, r, base, INK, 0.8)


def gold_line(a, b, w=1.8, base=GOLD, edge=GOLD_D, hi=GOLD_L):
    return line(a, b, INK, w + ink(1.2)) + line(a, b, base, w)


def gold_path(d, w=1.8, base=GOLD, edge=GOLD_D, hi=GOLD_L):
    return path(d, 'none', INK, w + ink(1.2)) + path(d, 'none', base, w)


def bead_row(a, b, n, r=1.0, base=GOLD, edge=GOLD_D, hi=GOLD_L):
    """Comics have no bead rows."""
    return ''


def gloss(a, b, w=1.2):
    """A white gloss stroke, the comic shine."""
    return line(a, b, WHITE_, w)


# ---------------------------------------------------------------- architecture

def arch_uv(u0, u1, v0, v1, lobes=5, rise=None):
    """A plain round arch in face coordinates (u along the face, v up)."""
    rise = rise if rise is not None else (u1 - u0) * 16
    out = [(u0, v0), (u0, v1)]
    n = 18
    for k in range(1, n):
        t = k / n
        out.append((u0 + (u1 - u0) * t, v1 + rise * math.sin(math.pi * t) ** 0.6))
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


ASURA_INNERS = (EMBER, ACID, AUB, AUB_D, SOOT, WINE, WINE_D)


def arcade(face, n, v0, v1, inner=MAROON_D, side='deva', margin=0.12, rise=None):
    """n round arches along a face. Deva arches are solid black (the comic spot black) with a red
    trim; asura arches glow acid green from the fires inside."""
    asura = side == 'asura' or inner in ASURA_INNERS
    trim = WINE_D if asura else MAROON
    out = []
    step = (face.length - 2 * margin) / n
    for k in range(n):
        u0 = margin + k * step + step * 0.18
        u1 = margin + (k + 1) * step - step * 0.18
        q = [face.at(u, v) for u, v in arch_uv(u0, u1, v0, v1, rise=rise)]
        out.append(pline(q[1:-1], trim, 4.4))
        out.append(poly(q, ACID if asura else INK, INK, 1.3, '' if asura else 'class="arch"'))
        if asura:
            r = rise if rise is not None else (u1 - u0) * 16
            c = [face.at(u, v) for u, v in arch_uv(u0 + step * 0.12, u1 - step * 0.12, v0, max(v0 + 1, v1 - 1), rise=r * 0.6)]
            out.append(poly(c, ACID_L, 'none', 0))
    return ''.join(out)


def face_band(face, v0, v1, color, side='deva'):
    """A flat painted band along a face; the lit face gets a white gloss line in the full panel."""
    a, b, c, d = face.at(0, v0), face.at(face.length, v0), face.at(face.length, v1), face.at(0, v1)
    out = poly([a, b, c, d], color, INK, 1.1)
    if face.face == 'L' and full():
        out += line(face.at(0.06, v1 - 0.8), face.at(face.length - 0.06, v1 - 0.8), WHITE_, 0.8)
    return out


def onion_dome(base, rx, h, side='deva', fill=None, finial=True):
    """A round comic dome: a hard cel shadow with halftone dots on its right, a white gloss arc
    on its lit side and a ball finial. Returns (svg, finial tip)."""
    cx, by = base
    m, md, _ = metal(side)
    fill = fill or m
    if not str(fill).startswith('#'):
        fill = m
    shade = GOLD_D if fill == GOLD else darker(fill, 0.8)
    dotc = GOLD_DOT if fill == GOLD else darker(fill, 0.5)
    shape_ = (f'M{f(cx - rx)},{f(by)} C{f(cx - rx * 1.15)},{f(by - h * 0.62)} {f(cx - rx * 0.55)},{f(by - h)} '
              f'{f(cx)},{f(by - h)} C{f(cx + rx * 0.55)},{f(by - h)} {f(cx + rx * 1.15)},{f(by - h * 0.62)} '
              f'{f(cx + rx)},{f(by)} Z')
    shadow_ = (f'M{f(cx + rx * 0.1)},{f(by - h)} C{f(cx + rx * 0.55)},{f(by - h * 0.7)} {f(cx + rx * 0.55)},{f(by - h * 0.25)} '
               f'{f(cx + rx * 0.35)},{f(by)} L{f(cx + rx)},{f(by)} C{f(cx + rx * 1.15)},{f(by - h * 0.62)} '
               f'{f(cx + rx * 0.55)},{f(by - h)} {f(cx)},{f(by - h)} Z')
    d, g = tone(shade, dotc, 0.9 if rx > 8 else 0.7, 3.0 if rx > 8 else 2.4)
    out = [d, path(shape_, fill, 'none', 0), path(shadow_, g, 'none', 0), path(shape_, 'none', INK, 1.5)]
    out.append(path(f'M{f(cx - rx * 0.62)},{f(by - h * 0.35)} Q{f(cx - rx * 0.58)},{f(by - h * 0.78)} {f(cx - rx * 0.2)},{f(by - h * 0.88)}',
                    'none', WHITE_, max(1.0, rx * 0.12)))
    out.append(ellipse((cx, by), rx, rx * 0.26, MAROON if side == 'deva' else WINE_D, INK, 1.0))
    tip = (cx, by - h)
    if not finial:
        return ''.join(out) + circle(tip, 1.5, m, INK, 0.8), tip
    out.append(line(tip, (cx, tip[1] - 6), INK, 1.5))
    out.append(circle((cx, tip[1] - 6.5), 1.8, m, INK, 0.9))
    return ''.join(out), (cx, tip[1] - 7)


def kiosk(base, s=1.0, side='deva', dome_fill=None):
    """A small corner turret: two posts, a slab and a little dome."""
    out = []
    w, hgt = 4.5 * s, 9 * s
    post = IVORY if side == 'deva' else AUB_L
    for dx in (-w, w):
        out.append(line((base[0] + dx, base[1]), (base[0] + dx, base[1] - hgt), INK, 2.8))
        out.append(line((base[0] + dx, base[1]), (base[0] + dx, base[1] - hgt), post, 1.4))
    out.append(poly([(base[0] - w - 1.5, base[1] - hgt), (base[0] + w + 1.5, base[1] - hgt),
                     (base[0] + w + 1.5, base[1] - hgt - 2.2), (base[0] - w - 1.5, base[1] - hgt - 2.2)],
                    MAROON if side == 'deva' else COPPER, INK, 1.0))
    fill = dome_fill if dome_fill not in (None, GREEN) else (HERO_BLUE if side == 'deva' else COPPER_L)
    d, _ = onion_dome((base[0], base[1] - hgt - 2.2), w + 0.5, 8 * s, side, fill)
    return ''.join(out) + d


def flag(base, h=26, flip=1, side='deva', frame=0):
    lean = (0, 3, 1, -2)[frame % 4]
    top = (base[0], base[1] - h)
    color = MAROON if side == 'deva' else AUB
    stripe = GOLD if side == 'deva' else ACID
    sh = [top, (top[0] + 17 * flip, top[1] + 2.5 + lean), (top[0] + 11 * flip, top[1] + 6.5 + lean * 0.6),
          (top[0] + 17 * flip, top[1] + 11 + lean * 0.5), (top[0], top[1] + 11)]
    return (line(base, top, INK, 1.6) + poly(sh, color, INK, 1.1)
            + line((top[0] + flip, top[1] + 5.5 + lean * 0.3), (top[0] + 9 * flip, top[1] + 5.5 + lean * 0.5), stripe, 1.8)
            + circle(top, 1.7, GOLD, INK, 0.8))


def merlons(a, b, n, color=IVORY, spikes=False):
    """A parapet along a roof edge: square battlements, or bone spikes on asura walls."""
    out = []
    top = IVORY_T if color == IVORY else color
    for k in range(n):
        p = lerp(a, b, (k + 0.5) / n)
        if spikes:
            out.append(poly([(p[0] - 2.4, p[1]), (p[0], p[1] - 9), (p[0] + 2.4, p[1])], BONE, INK, 0.9))
        else:
            out.append(poly([(p[0] - 2.2, p[1]), (p[0] + 2.2, p[1]), (p[0] + 2.2, p[1] - 5), (p[0] - 2.2, p[1] - 5)], top, INK, 0.9))
    return ''.join(out)


# ---------------------------------------------------------------- ground and walls

DARK_WALLS = (AUB, AUB_D, AUB_L, WINE, WINE_D, SOOT)


def foot_mat(w, h, fill=YARD, pad=0.12, x0=0.0, y0=0.0):
    """Paving under a building, in heavy ink."""
    c = [P(x0 + pad, y0 + pad), P(x0 + w - pad, y0 + pad), P(x0 + w - pad, y0 + h - pad), P(x0 + pad, y0 + h - pad)]
    dark = fill in DARK_WALLS or fill in ('#6d5a5e', '#7a6a62')
    if dark:
        fill = '#8a7d92'
    out = [poly(c, fill, INK, 1.2)]
    i = 0.22
    inner = [P(x0 + pad + i, y0 + pad + i), P(x0 + w - pad - i, y0 + pad + i), P(x0 + w - pad - i, y0 + h - pad - i),
             P(x0 + pad + i, y0 + h - pad - i)]
    out.append(poly(inner, 'none', AUB_D if dark else darker(fill, 0.8), 1.0))
    return ''.join(out)


def tri_band(a, b, h=3.2, color=VERM, n=None, sw=0.6):
    """A trim line along a wall foot or frame: a bold colour stripe in black ink."""
    asura = color in (BLOOD, COPPER, EMBER, SOOT, AUB, AUB_D, WINE, WINE_D)
    return line(a, b, INK, 3.0) + line(a, b, WINE if asura else MAROON, 2.0)


def zigzag(a, b, amp=3.0, n=None, sw=1.3, color=VERM):
    return tri_band(a, b, amp, color)


WALL_SWAP = {GOLD: STONE, GOLD_D: IVORY_D}
ASURA_ROOFS = (NIGHT, NIGHT_D, PLUM, PLUM_D, AUB, AUB_D, WINE, WINE_D, SOOT)


def box(x0, y0, x1, y1, z, top=YARD, left=WALL, right=WALL_S, band=True, door=None, z0=0.0,
        band_color=VERM, band_kind='dots', band_mark=VERM):
    """A block from z0 up to z0 + z: the two faces we see, then the top. The right face is in
    shadow, filled with halftone dots. Walls 22 and taller get an arcade of round black arches;
    walls 12 and taller a coloured band under the roof. door: where along the left face (0 to 1)
    a big black arched doorway stands. Dark walls draw an asura block: purple with green-glowing
    arches."""
    left, right, top = WALL_SWAP.get(left, left), WALL_SWAP.get(right, right), WALL_SWAP.get(top, top) if top else top
    dark = left in DARK_WALLS
    side = 'asura' if dark else 'deva'
    a, b, c, d = (up(P(x0, y0), z0), up(P(x1, y0), z0), up(P(x1, y1), z0), up(P(x0, y1), z0))
    if right == left:
        right = darker(left, 0.8)
    rd, rg = tone(right, darker(right, 0.62))
    out = [poly([d, c, up(c, z), up(d, z)], left, INK, 1.5), rd, poly([c, b, up(b, z), up(c, z)], rg, INK, 1.5)]
    fl, fr = Face(x0, y0, x1, y1, 'L'), Face(x0, y0, x1, y1, 'R')
    h = z
    if h >= 22:
        for face in (fl, fr):
            n = max(1, round(face.length / 0.75))
            if face.length >= 0.6:
                out.append(arcade(face, n, z0 + 2, z0 + h * 0.5, ACID if dark else INK, side, rise=min(9, h * 0.22)))
    if band and h >= 12:
        color = COPPER if dark else (band_color if band_color not in (GOLD, YEL) else MAROON)
        bz0, bz1 = z0 + z - min(6, h * 0.25), z0 + z - 1.5
        for face in (fl, fr):
            out.append(face_band(face, bz0, bz1, color, side))
    if door is not None:
        u = door * fl.length
        q = [fl.at(uu, v) for uu, v in arch_uv(u - 0.22, u + 0.22, z0, z0 + min(h * 0.62, 20), rise=8)]
        out.append(pline(q[1:-1], WINE_D if dark else GOLD, 4.6))
        out.append(poly(q, ACID if dark else INK, INK, 1.3, '' if dark else 'class="arch"'))
    if top:
        tc = IVORY_T if top in (IVORY, STONE, YARD) else top
        out.append(poly([up(a, z), up(b, z), up(c, z), up(d, z)], tc, INK, 1.5))
    return ''.join(out)


def roof(x0, y0, x1, y1, z, h, fill=None, ridge=0.0, hatch=True):
    """A pavilion roof over the block: red slopes to a point (or a short ridge along x), the shadow
    slope in halftone, a black-and-yellow eave and a gold ball finial. A dark fill (asura) gives
    acid green slopes with iron trim. Returns (svg, apex)."""
    a, b, c, d = (up(P(x0, y0), z), up(P(x1, y0), z), up(P(x1, y1), z), up(P(x0, y1), z))
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    r1 = up(P(cx - ridge, cy), z + h)
    r2 = up(P(cx + ridge, cy), z + h)
    eave = 3
    b = (b[0] + eave, b[1])
    c = (c[0], c[1] + eave)
    d = (d[0] - eave, d[1])
    asura = fill in ASURA_ROOFS
    s1, s2 = (WINE, WINE_D) if asura else (MAROON, MAROON_D)
    m = COPPER if asura else GOLD
    sd, sg = tone(s2, darker(s2, 0.6))
    out = [poly([d, c, r2, r1], s1, INK, 1.5), sd, poly([c, b, r2], sg, INK, 1.5)]
    out.append(line(d, c, INK, 3.6) + line(c, b, INK, 3.6) + line(d, c, m, 1.8) + line(c, b, m, 1.8))
    out.append(line(lerp(d, r1, 0.25), lerp(lerp(d, c, 0.45), lerp(r1, r2, 0.5), 0.25), WHITE_, 1.2))
    if ridge:
        out.append(line(r1, r2, INK, 3.2) + line(r1, r2, m, 1.6))
    apex = r1 if not ridge else lerp(r1, r2, 0.5)
    out.append(circle(apex, 2.0, m, INK, 0.9))
    return ''.join(out), apex


def pennant(base, h=34, frame=0, color=VERM):
    """A pole with a swallow-tailed flag: red for devas, purple with green for a dark colour."""
    side = 'asura' if color in (INK, NIGHT, NIGHT_D, SOOT, AUB, AUB_D) else 'deva'
    return flag(base, h, 1, side, frame)


def leaf(base, tip, wdt, fill, mark=CREAM, veins=True):
    """A leaf, flat green in black ink."""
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


def cloud_d(c, r, bumps=7, sq=0.85):
    """A lumpy round outline: the comic way to draw a leaf crown or a smoke puff."""
    out = []
    for k in range(bumps):
        a0, a1 = 2 * math.pi * k / bumps, 2 * math.pi * (k + 1) / bumps
        am = (a0 + a1) / 2
        p0 = (c[0] + math.cos(a0) * r, c[1] + math.sin(a0) * r * sq)
        pm = (c[0] + math.cos(am) * r * 1.32, c[1] + math.sin(am) * r * 1.32 * sq)
        p1 = (c[0] + math.cos(a1) * r, c[1] + math.sin(a1) * r * sq)
        if not out:
            out.append(f'M{f(p0[0])},{f(p0[1])}')
        out.append(f'Q{f(pm[0])},{f(pm[1])} {f(p1[0])},{f(p1[1])}')
    return ' '.join(out) + ' Z'


def tree(base, h=30, r=18, colors=TREE_LEAVES, bird=False):
    """A comic tree: a tapering trunk and one lumpy crown, its lower right in halftone shadow, with
    a white gloss stroke."""
    out = [poly([(base[0] - 2.4, base[1]), (base[0] + 2.4, base[1]), (base[0] + 1.4, base[1] - h), (base[0] - 1.4, base[1] - h)],
                WOOD, INK, 1.2)]
    crown = (base[0], base[1] - h - r * 0.35)
    main = GREEN_L if not colors or colors[0] in (GREEN_L, LEAF, GREEN) else colors[0]
    out.append(path(cloud_d(crown, r * 0.82), main, 'none', 0))
    d, g = tone(GREEN if main == GREEN_L else darker(main, 0.8), GREEN_D if main == GREEN_L else darker(main, 0.5), 1.0, 3.2)
    out.append(d + path(cloud_d((crown[0] + r * 0.32, crown[1] + r * 0.28), r * 0.5, 5), g, 'none', 0))
    out.append(path(cloud_d(crown, r * 0.82), 'none', INK, 1.5))
    out.append(path(f'M{f(crown[0] - r * 0.55)},{f(crown[1] - r * 0.1)} q{f(r * 0.1)},{f(-r * 0.45)} {f(r * 0.5)},{f(-r * 0.55)}',
                    'none', WHITE_, max(1.2, r * 0.09)))
    if bird:
        out.append(songbird((crown[0] + 2, crown[1] - r * 0.6)))
    return ''.join(out)


def songbird(at, body=GREEN_L, tail=GREEN):
    """A little bluebird on a branch, facing right."""
    bx, by = at
    return (poly([(bx - 6, by), (bx + 3, by - 4), (bx + 6, by), (bx, by + 2)], SKY, INK, 0.9)
            + poly([(bx - 6, by), (bx - 13, by - 3), (bx - 12, by + 3)], HERO_BLUE, INK, 0.8)
            + circle((bx + 5, by - 4), 2.4, SKY, INK, 0.8) + dot((bx + 5.6, by - 4.4), 0.6, INK)
            + poly([(bx + 7, by - 4.6), (bx + 9.6, by - 3), (bx + 7, by - 2.2)], GOLD, INK, 0.5))


def sun(c, r=5, color=VERM):
    """A yellow sun with pointed rays."""
    out = []
    for a in range(0, 360, 30):
        out.append(poly([polar(c, a - 10, r + 0.6), polar(c, a, r + 5), polar(c, a + 10, r + 0.6)], GOLD, INK, 0.8))
    out.append(circle(c, r + 1, GOLD, INK, 1.0) + dot((c[0] - r * 0.35, c[1] - r * 0.35), r * 0.25, WHITE_))
    return ''.join(out)


def fish(c, s=1.0, body=SKY, tail=GOLD):
    x, y = c
    return (path(f'M{f(x - 4.4 * s)},{f(y)} q{f(4 * s)},{f(-4 * s)} {f(8 * s)},0 q{f(-4 * s)},{f(4 * s)} {f(-8 * s)},0 Z', body, INK, 0.7)
            + path(f'M{f(x - 4.4 * s)},{f(y)} l{f(-2.4 * s)},{f(-2 * s)} l0,{f(4 * s)} Z', tail, INK, 0.6))


def medallion(c, r=7.5, ring=GREEN):
    """A wall ornament: a gold disc with a coloured ring and a red jewel at its centre."""
    return (circle(c, r, HERO_BLUE if ring in (GREEN, GOLD) else ring, INK, 1.1) + circle(c, r * 0.72, GOLD, INK, 0.9)
            + circle(c, r * 0.3, MAROON, INK, 0.7))


# ---------------------------------------------------------------- people

FIGURE = 1.3      # the Gond figure's scale, so callers that pass it keep their size
_GOND_TALL = 46   # the Gond figure's height before scaling
_MY_TALL = 52     # this kit's figure height at scale 1

HEAD = (2.2, -46.2)
HEAD_PIVOT = (1.8, -40.5)


def head_scale():
    """The game version gets a bigger head so a troop still reads at map size."""
    return 1.0 if full() else 1.3


def limb(pts_, color, w):
    return pline(pts_, INK, w + W(2.2, 1.6)) + pline(pts_, color, w)


def face(skin, kind='calm'):
    """A profile head facing right: a strong comic jaw and a block of black hair. Asuras have red
    eyes."""
    hx, hy = HEAD
    out = [path(f'M{f(hx - 4.8)},{f(hy - 1)} C{f(hx - 5)},{f(hy - 6.8)} {f(hx + 3.6)},{f(hy - 7.2)} {f(hx + 4.8)},{f(hy - 2.4)} '
                f'L{f(hx + 6)},{f(hy + 0.6)} L{f(hx + 4.8)},{f(hy + 1.4)} L{f(hx + 5)},{f(hy + 4.2)} C{f(hx + 4)},{f(hy + 6)} {f(hx + 1)},{f(hy + 6.2)} '
                f'{f(hx - 1.2)},{f(hy + 5.4)} C{f(hx - 4)},{f(hy + 4.4)} {f(hx - 5)},{f(hy + 2)} {f(hx - 4.8)},{f(hy - 1)} Z',
                skin, INK, 1.1)]
    out.append(path(f'M{f(hx - 4.8)},{f(hy + 1.5)} C{f(hx - 5.6)},{f(hy - 6.4)} {f(hx + 3)},{f(hy - 7.6)} {f(hx + 4.6)},{f(hy - 3)} '
                    f'C{f(hx + 1)},{f(hy - 3.6)} {f(hx - 1.2)},{f(hy - 2.6)} {f(hx - 1.6)},{f(hy + 0.6)} Z', HAIR, INK, 0.7))
    fierce = kind == 'fierce'
    if full():
        out.append(path(f'M{f(hx - 3.4)},{f(hy - 3.8)} q2,-2 4.6,-2', 'none', '#5d7bd6', 0.8))
        if fierce:
            out.append(path(f'M{f(hx + 1.4)},{f(hy - 1.2)} l3,0.4 l-0.6,1.4 Z', RED_EYE, INK, 0.45))
            out.append(line((hx + 0.6, hy - 3.2), (hx + 4.6, hy - 1.6), INK, 1.0))
            out.append(path(f'M{f(hx + 3.2)},{f(hy + 3.4)} l0.6,1.6 l0.6,-1.4 Z', WHITE_, INK, 0.35))
        else:
            out.append(path(f'M{f(hx + 1.2)},{f(hy - 0.8)} l3.2,0 l-0.4,1.4 l-2.6,0 Z', WHITE_, INK, 0.45))
            out.append(dot((hx + 3.4, hy - 0.2), 0.6, INK))
            out.append(line((hx + 0.6, hy - 2.4), (hx + 4.6, hy - 2.6), INK, 0.9))
            out.append(line((hx + 3.4, hy + 3.4), (hx + 4.8, hy + 3.2), INK, 0.5))
    else:
        out.append(circle((hx + 3.0, hy - 0.4), 1.15, RED_EYE, INK, 0.4) if fierce else dot((hx + 3.0, hy - 0.4), 1.15, INK))
    return ''.join(out)


def crown(kind, side='deva'):
    hx, hy = HEAD
    m, ml, mh = metal(side)
    out = []
    if kind == 'kirita':
        out.append(gold_poly([(hx - 4.8, hy - 4), (hx + 4.8, hy - 4), (hx + 3.8, hy - 9), (hx + 0.2, hy - 17), (hx - 3.6, hy - 9)], m))
        out.append(line((hx - 4.6, hy - 5.2), (hx + 4.6, hy - 5.2), INK, 0.9))
        out.append(circle((hx, hy - 9.6), 1.4, MAROON, INK, 0.6))
        out.append(gloss((hx - 2.6, hy - 6.6), (hx - 0.8, hy - 12.4), 1.0))
    elif kind == 'cap':
        out.append(gold_poly([(hx - 5, hy - 2.6), (hx - 4.2, hy - 6.4), (hx, hy - 8.4), (hx + 4.2, hy - 6.6), (hx + 5, hy - 2.8)], m))
        out.append(circle((hx, hy - 9.2), 1.4, MAROON, INK, 0.6))
    elif kind in ('turban', 'turban2'):
        # a headband with flying ends, the comic hero's bandana
        col = MAROON if kind == 'turban' else HERO_BLUE
        out.append(line((hx - 4.8, hy - 3.2), (hx + 4.8, hy - 3.6), INK, 2.6) + line((hx - 4.8, hy - 3.2), (hx + 4.8, hy - 3.6), col, 1.8))
        out.append(path(f'M{f(hx - 4.8)},{f(hy - 3.2)} l-4,2.5 M{f(hx - 4.8)},{f(hy - 3.2)} l-3.4,4', 'none', col, 1.6))
    elif kind == 'helm':
        out.append(gold_poly([(hx - 5.2, hy - 1.6), (hx - 4.6, hy - 6.6), (hx, hy - 8.6), (hx + 4.6, hy - 6.8), (hx + 5.4, hy - 2.2), (hx + 2, hy - 3)], m))
        out.append(path(f'M{f(hx - 2)},{f(hy - 8.4)} Q{f(hx - 7)},{f(hy - 13)} {f(hx - 10)},{f(hy - 9)}', 'none', MAROON, 2.0))
    elif kind == 'horns':
        out.append(line((hx - 4.8, hy - 3.6), (hx + 4.8, hy - 3.6), INK, 2.6) + line((hx - 4.8, hy - 3.6), (hx + 4.8, hy - 3.6), COPPER_L, 1.4))
        for sx in (-1, 1):
            b = (hx + sx * 3.4, hy - 4.4)
            out.append(path(f'M{f(b[0] - 1.6)},{f(b[1])} Q{f(b[0] + sx * 5.5)},{f(b[1] - 2)} {f(b[0] + sx * 6)},{f(b[1] - 10)} '
                            f'Q{f(b[0] + sx * 2.5)},{f(b[1] - 3.5)} {f(b[0] + 1.6)},{f(b[1])} Z', BONE, INK, 0.8))
    elif kind == 'spikes':
        out.append(line((hx - 4.8, hy - 3.6), (hx + 4.8, hy - 3.6), INK, 2.6) + line((hx - 4.8, hy - 3.6), (hx + 4.8, hy - 3.6), COPPER_L, 1.4))
        for k, x in enumerate((-3.2, 0, 3.2)):
            out.append(poly([(hx + x - 1.5, hy - 4.2), (hx + x * 1.4, hy - 10.5 - (k == 1) * 2), (hx + x + 1.5, hy - 4.2)], BONE, INK, 0.9))
    return ''.join(out)


def speed_lines(x0, x1, ys):
    """Comic speed lines trailing a fast move. Full panel only."""
    if not full():
        return ''
    return ''.join(line((x0, y), (x1 - abs(k - len(ys) / 2) * 3, y), INK, 0.6) for k, y in enumerate(ys))


def person(step=0, skin=PEACH, skin_d=PEACH_D, cloth=MAROON, sash=GREEN, arms=None, crown_kind='cap',
           side='deva', halo=None, back='', front='', s=1.0, kind='calm', armour=False, legs=None):
    """A comic figure facing right, feet at (0, 0), about 52 units tall before s: a kilt with a
    hard shadow on its back half, black boots, a belt, a bracer, thick ink round everything and a
    yellow halo ring behind every deva head. The game version has a bigger head and a broader
    body so it reads at map size. arms: [(shoulder, elbow, hand)] for the back then the front arm.
    legs, if given: [(hip, knee, foot)] x 2 (for riders). Returns (svg, [back hand, front hand])
    scaled by s."""
    sh = -37
    m, ml, mh = metal(side)
    if side == 'deva' and cloth == MAROON:
        cloth = HERO_BLUE          # the Mysore troops' maroon becomes the comic hero blue
    if side == 'deva' and sash in (GREEN, HERO_BLUE):
        sash = MAROON
    cloth_d = darker(cloth, 0.72)
    arms = arms or [((-3, sh + 1), (-5, sh + 8), (-4.5, sh + 15)), ((5, sh + 1), (7.5, sh + 8), (8, sh + 15))]
    halo = (side == 'deva') if halo is None else halo
    hs = head_scale()
    head_t = '' if hs == 1.0 else (f' transform="translate({HEAD_PIVOT[0]} {HEAD_PIVOT[1]}) scale({hs}) '
                                   f'translate({-HEAD_PIVOT[0]} {-HEAD_PIVOT[1]})"')
    body_t = '' if full() else ' transform="translate(0.6 0) scale(1.2 1) translate(-0.6 0)"'
    lw = W(3.8, 3.4)
    out = []
    if halo:
        hx, hy = HEAD
        ring = circle((hx, hy - 1), 9.3, 'none', INK, 3.2) + circle((hx, hy - 1), 9.3, 'none', GOLD, 1.9)
        if full():
            for k in range(8):
                a = math.radians(k * 45 + 22)
                ring += line((hx + math.cos(a) * 11.5, hy - 1 + math.sin(a) * 11.5),
                             (hx + math.cos(a) * 14, hy - 1 + math.sin(a) * 14), GOLD_D, 0.9)
        out.append(f'<g{head_t}>{ring}</g>')
    out.append(back)
    a0 = arms[0]
    out.append(limb(list(a0), skin_d, lw))
    hip = -21
    bl, fl = legs or ([(-1.2, hip), (-1.6 - step * 0.5, -10.5), (-2.4 - step, -1)],
                      [(2.2, hip), (2.8 + step * 0.5, -10.5), (3.8 + step, -1)])
    out.append(limb(bl, skin_d, lw))
    if bl[-1][1] > -4:
        out.append(ellipse((bl[-1][0] + 1.4, bl[-1][1] + 0.4), 2.6, 1.3, INK, INK, 0.8))
    out.append(f'<g{body_t}>')
    hem = [(-5 - step * 0.45, -12), (7.4 + step * 0.45, -12)]
    kilt = [(-5, -26), (6.2, -26), hem[1], (1.5, -10), hem[0]]
    out.append(poly(kilt, cloth, 'none', 0))
    dk, gk = tone(cloth, cloth_d, 0.75, 1.9, always=False)
    out.append(dk + poly([(1.6, -26), (6.2, -26), hem[1], (1.5, -10)], gk if full() else cloth_d, 'none', 0))
    out.append(poly(kilt, 'none', INK, 1.1))
    out.append('</g>')
    out.append(limb(fl, skin, lw))
    if fl[-1][1] > -4:
        out.append(ellipse((fl[-1][0] + 1.4, fl[-1][1] + 0.4), 2.7, 1.3, INK, INK, 0.8))
    out.append(f'<g{body_t}>')
    torso = 'M-4.8,-25.5 C-6.2,-30.5 -6.2,-35.5 -4,-37.8 L6.2,-37.8 C7.6,-35 7.4,-30 5.8,-25.5 Z'
    out.append(path(torso, skin, INK, 1.1))
    dt, gt = tone(skin, skin_d, 0.7, 1.8, always=False)
    out.append(dt + path('M-4.8,-25.5 C-6.2,-30.5 -6.2,-35.5 -4,-37.8 L-1.4,-37.8 C-2.6,-34 -2.4,-29 -1.2,-25.5 Z',
                         gt if full() else skin_d, 'none', 0))
    if armour:
        out.append(gold_poly([(-4.4, -36.8), (5.8, -36.8), (5.6, -30), (0.6, -28), (-4.6, -30)], m))
    elif full():
        out.append(path('M0.2,-33 q2.6,1.8 5.2,0', 'none', INK, 0.6))
    out.append(poly([(-4.2, -37.4), (-1, -37.8), (6.2, -28), (3.6, -26)], sash, INK, 0.9))
    out.append(poly([(-5, -27.4), (6, -27.4), (6, -24.6), (-5, -24.6)], m, INK, 0.9))
    out.append(limb([(1.4, -37), (1.8, -40.5)], skin, W(2.6, 2.4)))
    out.append('</g>')
    out.append(f'<g{head_t}>' + face(skin, kind) + crown(crown_kind, side) + '</g>')
    a1 = arms[1]
    out.append(limb(list(a1), skin, lw))
    out.append(circle(lerp(a1[1], a1[2], 0.55), W(1.9, 1.7), m, INK, 0.8))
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


DEVA = {'skin': PEACH, 'skin_d': PEACH_D, 'cloth': HERO_BLUE, 'sash': MAROON}
ASURA = {'skin': AUB_L, 'skin_d': AUB, 'cloth': WINE, 'sash': SOOT}
DARK_FILLS = (NIGHT, NIGHT_D, NIGHT_L, PLUM, PLUM_D, INK, AUB, AUB_D, AUB_L, WINE, WINE_D, SOOT)


def _gond_arm(p):
    """A Gond-kit arm point (shoulders at x = +-8, y = -37) in this kit's frame."""
    return (p[0] * 0.62 + 1, p[1] + 0.5)


def figure(pose='idle', fill=CREAM, accent=None, s=FIGURE, arms=None, legs=None, head_r=5.2, halo=True,
           skirt=None):
    """The Gond kit's figure call, drawn as a comic person, for modules ported from it. A dark
    fill draws an asura, anything else a deva. accent: the garment colour. Returns (svg, [back
    hand, front hand])."""
    side = 'asura' if fill in DARK_FILLS else 'deva'
    c = ASURA if side == 'asura' else DEVA
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 2}.get(pose, 0)
    k = s * _GOND_TALL / _MY_TALL
    am = [tuple(_gond_arm(p) for p in a) for a in arms] if arms else None
    lg = [tuple((p[0] * 0.6, p[1] * 1.1) for p in leg) for leg in legs] if legs else None
    cloth = accent if accent and accent not in (CREAM,) else c['cloth']
    if side == 'deva' and cloth in (GOLD, YEL):
        cloth = HERO_BLUE
    body, hands = person(step, c['skin'], c['skin_d'], cloth, c['sash'], am, 'cap' if side == 'deva' else 'horns',
                         side, halo and side == 'deva', s=k, legs=lg, kind='fierce' if side == 'asura' else 'calm')
    return body, hands


def head_top(s=FIGURE, head_r=5.2):
    return head_top_of(s * _GOND_TALL / _MY_TALL)


def asura_horns(s=FIGURE, head_r=5.2, h=1.0):
    """Asura figures already wear their horns; kept for modules ported from the Gond kit."""
    return ''


def shadow(r=11):
    return f'<ellipse cx="1" cy="0" rx="{f(r)}" ry="{f(r * 0.38)}" fill="{OUT}" opacity="0.3"/>'


def dancers(cx, cy, rx, ry, n=10, fill=CREAM, s=0.32):
    """A ring of small dancing figures holding hands."""
    q = [(cx + rx * math.cos(math.radians(360 * k / n + 8)), cy + ry * math.sin(math.radians(360 * k / n + 8)))
         for k in range(n)]
    out = [ellipse((cx, cy - 9), rx, ry, 'none', GOLD, 1.2)]
    for k in sorted(range(n), key=lambda k: q[k][1]):
        body, _ = figure('walk1' if k % 2 else 'walk2', fill, (MAROON, HERO_BLUE, GREEN)[k % 3], s=s, halo=False)
        out.append(group(body, *q[k]))
    return ''.join(out)


# ---------------------------------------------------------------- lettering (story cards)

COMIC_FONT = "Bangers, 'Luckiest Guy', Impact, 'Arial Black', sans-serif"


def burst(c, r_out, r_in, n=12, fill=GOLD, rot=0.0, sw=1.6):
    """A jagged comic starburst."""
    q = []
    for k in range(n * 2):
        a = math.pi * k / n + rot
        r = r_out * (1 - 0.09 * ((k * 7) % 3)) if k % 2 == 0 else r_in
        q.append((c[0] + math.cos(a) * r, c[1] + math.sin(a) * r))
    return poly(q, fill, INK, sw)
