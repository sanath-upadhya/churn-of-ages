"""Thangka-inspired drawing kit: the palette and the shapes every Thangka sprite is built from.

It borrows the painting language of Himalayan scroll paintings: deep mineral colours (lapis
blue, malachite green, cinnabar red), gold edging on roof lines and rims, soft blended shading,
swirling clouds with curled tips, curling waves and rings of flame. It borrows nothing sacred: no
Buddhist deities, mandalas, dharma wheels, stupas, lotus thrones, prayer flags or victory
banners. Halos are plain discs, roofs end in a plain gold spike, pennants are plain cloth.

Buildings are whitewashed blocks with tapered black windows in cinnabar frames, a maroon band set
with gold discs under the roof line, and gilded roofs with upturned eaves. Fighters are flat and
simple in the game (a bigger head, a broader body, firm outlines) so they read at map size.

The sides: devas have fair skin, malachite, lapis and white clothes, gold, and a round green
nimbus rimmed in gold; asuras have crimson or dark indigo skin, tiger-striped kilts, bone horns
and a ring of flames behind the head, and their halls are dark plum stone glowing like a furnace.

Same tile maths as the Pattachitra set (camp_art.P: 56 x 28 tiles, z lifts in pixels), so every
drawing sits on the same footprint and anchor as its Pattachitra twin. Function names and
arguments follow the Mysore kit (tools/art/mysore/base.py), which follows the Gond and Warli
kits, so the sets line up sprite for sprite.
"""
import math

from camp_art import P, f, pts  # noqa: F401  (re-exported for the other Thangka modules)

# ---------------------------------------------------------------- palette
# The names follow the Mysore kit (which follows the Gond and Warli kits), so the modules ported
# from it keep working; the values are the Thangka-inspired palette of the approved mockups.

OUT = '#2b1d14'       # every outline: a fine dark brown
CREAM = '#fbf6ea'
GROUND = '#86b47c'    # the map's meadow green (mapPalette.ts paints it)
STONE = '#d8cdb8'     # courtyards and plinths
IVORY = '#f4ecda'     # whitewashed walls
IVORY_S = '#ddd0b3'   # their shaded face
IVORY_D = '#b5a682'
MAROON = '#7a2416'    # the dark band under every roof line
MAROON_D = '#4c140c'
MAROON_L = '#a83a25'
GREEN = '#2f8f6b'     # malachite
GREEN_D = '#1a5a43'
GREEN_L = '#74c49c'
SKY = '#4b78c9'       # light lapis
SKY_D = '#1f4597'     # lapis
LAPIS_D = '#11285d'
PEACH = '#f2c99a'     # deva skin
PEACH_D = '#d39a68'
ROSE = '#ec6b4b'      # light cinnabar
CIN = '#c8331f'       # cinnabar
CIN_D = '#7e1c12'
SAFFRON_C = '#ec8a25'
GOLD = '#d9a520'
GOLD_L = '#f6d873'
GOLD_D = '#9a6a12'
HAIR = '#1b1622'
WOOD = '#9c6431'
WOOD_D = '#5e3816'
AUB = '#3a2733'       # asura stone and bodies: dark plum
AUB_D = '#22151e'
AUB_L = '#5a3c4c'
WINE = '#7e1c12'      # the asuras' second colour: deep cinnabar
WINE_D = '#4f120c'
SOOT = '#1d1219'
COPPER = '#c8331f'    # asura trim: cinnabar, in place of gold
COPPER_D = '#7e1c12'
COPPER_L = '#ec6b4b'
IRON = '#4a4652'      # asura blades and roofs
IRON_D = '#2a2730'
IRON_L = '#8a8596'
EMBER = '#ec8a25'     # the furnace glow in asura windows
FLAME = '#f6d873'
BONE = '#f1e6c8'
DANAVA = '#a32a28'    # danava skin, crimson
DANAVA_D = '#6c1617'
DAITYA = '#33416e'    # daitya skin, dark indigo
DAITYA_D = '#1d2647'
TIGER = '#e88a1e'     # tiger-striped kilts
TIGER_D = '#a85a0e'
SEA_C = '#1f4a9a'
SEA_LINE_C = '#cfe0f5'
CLOUD = '#f8f4ea'
CLOUD_S = '#b9cde6'

# The Gond kit's colour names, so modules ported from it keep working, mapped to Thangka colours.
INK = OUT
YARD = STONE
YEL = GOLD
YEL_D = GOLD_D
VERM = MAROON
VERM_D = MAROON_D
TURQ = GREEN
TURQ_D = GREEN_D
LEAF = '#5fae7f'
LEAF_D = '#2f7a55'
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
ASURA_SKIN = DANAVA
SEA = SEA_C
SEA_LINE = SEA_LINE_C
POISON = '#7bbf3a'    # Halahala: venom green
POISON_D = '#3f6a1c'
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
# Fills: flat on fighters in the game; lin and rad give soft blends on walls, roofs and cards. The Gond kit's pattern calls are kept so ported modules work:
# they return the base colour, and no <defs> are needed.

def start():
    pass


def prune(used):
    pass


def defs():
    return ''


def pat(kind, base, mark=CREAM, s=1.0):
    return base


_N = [0]


def uid(p='g'):
    _N[0] += 1
    return f'tk{p}{_N[0]}'


def lin(c1, c2, x2=0, y2=1, c3=None):
    """Thangka shading: a soft blend from c1 into c2 (and c3). Returns (defs, fill). Fills on
    fighters stay flat in the game; walls, roofs and story cards use these blends."""
    i = uid('l')
    stops = f'<stop offset="0" stop-color="{c1}"/>'
    stops += (f'<stop offset="0.55" stop-color="{c2}"/><stop offset="1" stop-color="{c3}"/>' if c3
              else f'<stop offset="1" stop-color="{c2}"/>')
    return (f'<defs><linearGradient id="{i}" x1="0" y1="0" x2="{x2}" y2="{y2}">{stops}</linearGradient></defs>',
            f'url(#{i})')


def rad(c1, c2, c3=None, cx=0.35, cy=0.3):
    i = uid('r')
    stops = f'<stop offset="0.3" stop-color="{c1}"/>'
    stops += (f'<stop offset="0.7" stop-color="{c2}"/><stop offset="1" stop-color="{c3}"/>' if c3
              else f'<stop offset="1" stop-color="{c2}"/>')
    return (f'<defs><radialGradient id="{i}" cx="{cx}" cy="{cy}" r="0.75">{stops}</radialGradient></defs>',
            f'url(#{i})')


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
    """A filled shape the Thangka way: flat colour with a fine outline, and an optional coloured rim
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
    """A Himalayan opening in face coordinates (u along the face, v up): wider at the foot than
    at the head, with a flat lintel. rise lifts the head a little, so callers that ask for an
    arch's rise still get a taller opening."""
    t = (u1 - u0) * 0.14
    top = v1 + (rise or 0) * 0.6
    return [(u0 - t, v0), (u0, top), (u1, top), (u1 + t, v0)]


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
    """n Himalayan windows along a face: black (or glowing like a furnace for asuras), wider at
    the foot, in a cinnabar (or iron) frame under a malachite (or soot) lintel."""
    out = []
    step = (face.length - 2 * margin) / n
    asura = side == 'asura'
    for k in range(n):
        u0 = margin + k * step + step * 0.22
        u1 = margin + (k + 1) * step - step * 0.22
        t = (u1 - u0) * 0.14
        frame = [face.at(u0 - t, v0), face.at(u1 + t, v0), face.at(u1, v1), face.at(u0, v1)]
        hole = [face.at(u0 + 0.02, v0 + 1.4), face.at(u1 - 0.02, v0 + 1.4), face.at(u1 - t * 0.5 - 0.02, v1 - 1.2),
                face.at(u0 + t * 0.5 + 0.02, v1 - 1.2)]
        out.append(poly(frame, IRON if asura else CIN, INK, 1.0))
        if asura:
            d, g = lin(FLAME, EMBER)
            out.append(d + poly(hole, g, 'none', 0))
        else:
            out.append(poly(hole, HAIR, 'none', 0))
        out.append(poly([face.at(u0 - t * 1.6, v1 + 0.4), face.at(u1 + t * 1.6, v1 + 0.4), face.at(u1 + t * 1.6, v1 + 2.6),
                         face.at(u0 - t * 1.6, v1 + 2.6)], SOOT if asura else GREEN, INK, 0.8))
    return ''.join(out)


def face_band(face, v0, v1, color, side='deva'):
    """The dark band under a roof line (maroon on deva walls, cinnabar or soot on asura ones), set
    with gold (or bone) discs, with a gold line along its top edge."""
    a, b, c, d = face.at(0, v0), face.at(face.length, v0), face.at(face.length, v1), face.at(0, v1)
    asura = side == 'asura'
    col = (CIN_D if color in (SOOT, AUB, AUB_D) else color) if asura else (MAROON if color in (GOLD, YEL) else color)
    out = [poly([a, b, c, d], col, INK, 1.0)]
    n = max(2, round(face.length * 2.2))
    r = min(1.8, (v1 - v0) * 0.24)
    if r >= 0.6:
        for k in range(n):
            out.append(dot(face.at((k + 0.5) / n * face.length, (v0 + v1) / 2), r, BONE if asura else GOLD))
    out.append(line(face.at(0, v1), face.at(face.length, v1), GOLD_L if not asura else COPPER_L, 1.1))
    return ''.join(out)


def onion_dome(base, rx, h, side='deva', fill=None, finial=True):
    """The Thangka kit's crown for a tower or drum, in the onion dome's place: a gilded roof with
    concave slopes and upturned eaves over a lapis fascia set with gold dots, ending in a plain
    gold spike (no Buddhist finials). Asura roofs are dark iron with a crown of flames. Returns
    (svg, tip)."""
    cx, by = base
    asura = side == 'asura'
    m, md, mh = (IRON, IRON_D, IRON_L) if asura else (GOLD, GOLD_D, GOLD_L)
    if fill and not asura and fill not in (GOLD, GREEN):
        m = fill
    out = [poly([(cx - rx, by), (cx + rx, by), (cx + rx, by + 3), (cx - rx, by + 3)], SOOT if asura else SKY_D, INK, 0.9)]
    if not asura and rx >= 5:
        for k in range(1, 5):
            out.append(dot((cx - rx + k * rx * 0.4, by + 1.5), 0.7, GOLD_L))
    top = (cx, by - h)
    left = (f'M{f(cx - rx * 1.25)},{f(by - 3)} Q{f(cx - rx * 0.45)},{f(by - h * 0.12)} {f(top[0])},{f(top[1])} '
            f'L{f(cx)},{f(by)} L{f(cx - rx)},{f(by)} Z')
    right = (f'M{f(cx + rx * 1.25)},{f(by - 3)} Q{f(cx + rx * 0.45)},{f(by - h * 0.12)} {f(top[0])},{f(top[1])} '
             f'L{f(cx)},{f(by)} L{f(cx + rx)},{f(by)} Z')
    dl, gl = lin(mh, m)
    dr, gr = lin(m, md)
    out.append(dl + path(left, gl, INK, 1.2) + dr + path(right, gr, INK, 1.2))
    out.append(line(top, (cx, by), mh if not asura else IRON_L, 0.9))
    if asura:
        out.append(flame_ring((cx, top[1] + 3), max(3, rx * 0.4), max(3, rx * 0.4), n=7, a0=190, a1=350, tongue=1.4))
        return ''.join(out), (cx, top[1] - max(3, rx * 0.4) * 2)
    if not finial:
        return ''.join(out) + dot(top, 1.3, GOLD_L), top
    out.append(line(top, (cx, top[1] - 7), INK, 2.2) + line(top, (cx, top[1] - 7), GOLD, 1.0))
    out.append(circle((cx, top[1] - 3), 1.8, GOLD, INK, 0.8))
    out.append(path(f'M{f(cx - 1.6)},{f(top[1] - 7)} Q{f(cx)},{f(top[1] - 12)} {f(cx + 1.6)},{f(top[1] - 7)} Z', GOLD_L, INK, 0.7))
    return ''.join(out), (cx, top[1] - 11)


def kiosk(base, s=1.0, side='deva', dome_fill=None):
    """A small corner tower: a whitewashed block (dark stone for asuras) with a dark band and a
    little gilded roof."""
    w, hgt = 4.5 * s, 9 * s
    asura = side == 'asura'
    wall, wall_s = (AUB_L, AUB_D) if asura else (IVORY, IVORY_S)
    bx = base[0]
    out = [poly([(bx - w, base[1]), (bx, base[1] + 2.2 * s), (bx, base[1] + 2.2 * s - hgt), (bx - w, base[1] - hgt)], wall, INK, 1.0),
           poly([(bx, base[1] + 2.2 * s), (bx + w, base[1]), (bx + w, base[1] - hgt), (bx, base[1] + 2.2 * s - hgt)], wall_s, INK, 1.0)]
    band = CIN_D if asura else MAROON
    out.append(poly([(bx - w, base[1] - hgt), (bx, base[1] + 2.2 * s - hgt), (bx + w, base[1] - hgt), (bx + w, base[1] - hgt + 2.6 * s),
                     (bx, base[1] + 4.8 * s - hgt), (bx - w, base[1] - hgt + 2.6 * s)], band, INK, 0.8))
    d, _ = onion_dome((bx, base[1] - hgt), w + 0.6, 9 * s, side, finial=not asura)
    return ''.join(out) + d


def flag(base, h=26, flip=1, side='deva', frame=0):
    """A plain pennant edged in gold with a silk streamer: cinnabar for devas, soot for asuras."""
    lean = (0, 3, 1, -2)[frame % 4]
    top = (base[0], base[1] - h)
    asura = side == 'asura'
    color = SOOT if asura else CIN
    sh = [top, (top[0] + 15 * flip, top[1] + 5 + lean), (top[0], top[1] + 11)]
    out = line(base, top, INK, 2.0) + line(base, top, WOOD, 0.8)
    out += poly(sh, color, INK, 1.0)
    out += pline([(top[0] + 1 * flip, top[1] + 2), (top[0] + 11 * flip, top[1] + 5 + lean * 0.8), (top[0] + 1 * flip, top[1] + 9)],
                 COPPER_L if asura else GOLD_L, 0.9)
    out += path(f'M{f(top[0])},{f(top[1] + 11)} q{f(5 * flip)},{f(4 + lean * 0.3)} {f(2 * flip)},9 q{f(-2 * flip)},3 {f(3 * flip)},6',
                'none', CIN if asura else GREEN, 1.4)
    return out + circle(top, 1.6, GOLD, INK, 0.7)


def merlons(a, b, n, color=IVORY, spikes=False):
    """Along a roof edge: Thangka halls have flat parapets, so devas get a row of small gold
    ornaments; asura walls get bone spikes."""
    out = []
    for k in range(n):
        p = lerp(a, b, (k + 0.5) / n)
        if spikes:
            out.append(poly([(p[0] - 2.2, p[1]), (p[0], p[1] - 8), (p[0] + 2.2, p[1])], BONE, INK, 0.9))
        else:
            out.append(poly([(p[0] - 1.1, p[1]), (p[0] + 1.1, p[1]), (p[0] + 0.8, p[1] - 3.2), (p[0] - 0.8, p[1] - 3.2)], GOLD, INK, 0.6))
            out.append(dot((p[0], p[1] - 3.8), 1.1, GOLD_L))
    return ''.join(out)


# ---------------------------------------------------------------- ground and walls

DARK_WALLS = (AUB, AUB_D, AUB_L, WINE, WINE_D, SOOT)


def foot_mat(w, h, fill=YARD, pad=0.12, x0=0.0, y0=0.0):
    """A stone courtyard under a building, with a gold line inside its edge (a cinnabar one on
    dark asura paving)."""
    c = [P(x0 + pad, y0 + pad), P(x0 + w - pad, y0 + pad), P(x0 + w - pad, y0 + h - pad), P(x0 + pad, y0 + h - pad)]
    out = [poly(c, fill, INK, 1.0)]
    i = 0.18
    inner = [P(x0 + pad + i, y0 + pad + i), P(x0 + w - pad - i, y0 + pad + i), P(x0 + w - pad - i, y0 + h - pad - i),
             P(x0 + pad + i, y0 + h - pad - i)]
    dark = fill in DARK_WALLS or fill in ('#6d5a5e', '#7a6a62', '#6e5f68')
    out.append(poly(inner, 'none', CIN_D if dark else GOLD, 1.1))
    return ''.join(out)


def tri_band(a, b, h=3.2, color=VERM, n=None, sw=0.6):
    """A Thangka border along a wall foot or frame: a gold line (cinnabar on asura pieces) with a
    row of small curled wave tips."""
    ln = math.hypot(b[0] - a[0], b[1] - a[1])
    n = n or max(2, int(ln / 7))
    metal_ = COPPER_L if color in (BLOOD, COPPER, EMBER, SOOT, AUB, AUB_D, WINE, WINE_D) else GOLD
    out = [line(a, b, INK, 2.6), line(a, b, metal_, 1.4)]
    for k in range(n):
        p0, p1 = lerp(a, b, k / n), lerp(a, b, (k + 1) / n)
        m = lerp(p0, p1, 0.55)
        out.append(path(f'M{f(p0[0])},{f(p0[1])} Q{f(m[0])},{f(m[1] - h * 1.4)} {f(p1[0] - (p1[0] - p0[0]) * 0.2)},{f(p1[1] - h * 0.5)}',
                        'none', metal_, 1.0))
    return ''.join(out)


def zigzag(a, b, amp=3.0, n=None, sw=1.3, color=VERM):
    ln = math.hypot(b[0] - a[0], b[1] - a[1])
    return tri_band(a, b, amp, color, n or max(2, int(ln / 7)), 0.6)


# A Gond or Warli colour that callers pass for a wall or plinth, and the Thangka wall it becomes.
WALL_SWAP = {GOLD: STONE, GOLD_D: IVORY_D, '#efe2b0': IVORY_S}


def box(x0, y0, x1, y1, z, top=YARD, left=WALL, right=WALL_S, band=True, door=None, z0=0.0,
        band_color=VERM, band_kind='dots', band_mark=VERM):
    """A Himalayan block from z0 up to z0 + z: the two faces we see, softly shaded, then the top,
    with a gold line along the front top edges. Walls 22 and taller get tapered black windows in
    cinnabar frames; walls 12 and taller a maroon band set with gold discs under the roof line.
    door: where along the left face (0 to 1) a tall doorway stands. Dark walls draw an asura
    block: plum stone, windows glowing like a furnace, a cinnabar band set with bone."""
    left, right, top = WALL_SWAP.get(left, left), WALL_SWAP.get(right, right), WALL_SWAP.get(top, top) if top else top
    dark = left in DARK_WALLS
    side = 'asura' if dark else 'deva'
    a, b, c, d = (up(P(x0, y0), z0), up(P(x1, y0), z0), up(P(x1, y1), z0), up(P(x0, y1), z0))
    dl, gl = lin(left, SHADE_OF.get(left, left))
    dr, gr = lin(right, SHADE_OF.get(right, right))
    out = [dl + poly([d, c, up(c, z), up(d, z)], gl, INK, 1.4), dr + poly([c, b, up(b, z), up(c, z)], gr, INK, 1.4)]
    fl, fr = Face(x0, y0, x1, y1, 'L'), Face(x0, y0, x1, y1, 'R')
    h = z
    if h >= 22:
        for face in (fl, fr):
            n = max(1, round(face.length / 0.8))
            if face.length >= 0.6:
                out.append(arcade(face, n, z0 + 3, z0 + h * 0.52, side=side))
    if band and h >= 12:
        color = CIN_D if dark else (band_color if band_color not in (GOLD, YEL) else MAROON)
        bz0, bz1 = z0 + z - min(7, h * 0.26), z0 + z - 0.5
        for face in (fl, fr):
            out.append(face_band(face, bz0, bz1, color, side))
    if door is not None:
        u = door * fl.length
        q = [fl.at(uu, v) for uu, v in arch_uv(u - 0.22, u + 0.22, z0, z0 + min(h * 0.62, 20))]
        out.append(poly([fl.at(u - 0.3, z0), fl.at(u + 0.3, z0), fl.at(u + 0.25, z0 + min(h * 0.62, 20) + 2),
                         fl.at(u - 0.25, z0 + min(h * 0.62, 20) + 2)], IRON if dark else CIN, INK, 1.1))
        out.append(poly(q, EMBER if dark else HAIR, INK, 0.9))
    if top:
        out.append(poly([up(a, z), up(b, z), up(c, z), up(d, z)], top, INK, 1.4))
    out.append(line(up(d, z), up(c, z), COPPER_L if dark else GOLD_L, 1.1) + line(up(c, z), up(b, z), COPPER_L if dark else GOLD_L, 1.1))
    return ''.join(out)


SHADE_OF = {IVORY: IVORY_S, IVORY_S: IVORY_D, STONE: IVORY_D, AUB: AUB_D, AUB_L: AUB, AUB_D: SOOT}


def _shade(color, k):
    """A colour darkened by k (0 to 1)."""
    if not color.startswith('#') or len(color) != 7:
        return color
    r, g, b = (int(color[i:i + 2], 16) for i in (1, 3, 5))
    return '#%02x%02x%02x' % (int(r * k), int(g * k), int(b * k))


ASURA_ROOFS = (NIGHT, NIGHT_D, PLUM, PLUM_D, AUB, AUB_D, WINE, WINE_D, SOOT)


def roof(x0, y0, x1, y1, z, h, fill=None, ridge=0.0, hatch=True):
    """A gilded roof over the block: concave slopes rising to a point (or a short ridge along x),
    upturned eave tips, a lapis fascia with gold dots and a plain gold spike. A dark fill
    (asura) gives a dark iron roof with a crown of flames. Returns (svg, apex)."""
    asura = fill in ASURA_ROOFS
    o = 0.16
    a, b, c, d = (up(P(x0 - o, y0 - o), z), up(P(x1 + o, y0 - o), z), up(P(x1 + o, y1 + o), z), up(P(x0 - o, y1 + o), z))
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    r1 = up(P(cx - ridge, cy), z + h)
    r2 = up(P(cx + ridge, cy), z + h)
    m, md, mh = (IRON, IRON_D, IRON_L) if asura else (GOLD, GOLD_D, GOLD_L)
    fa = SOOT if asura else SKY_D
    out = [poly([d, c, b, up(b, -3.2), up(c, -3.2), up(d, -3.2)], fa, INK, 1.0)]
    if not asura:
        for k in range(1, 6):
            out.append(dot(up(lerp(d, c, k / 6), -1.6), 0.8, GOLD_L) + dot(up(lerp(c, b, k / 6), -1.6), 0.8, GOLD_L))

    def sag(p, q, t=0.5):
        mm = lerp(p, q, t)
        return (mm[0], mm[1] + h * 0.14)
    dl, gl = lin(mh, m)
    dr, gr = lin(m, md)
    s1 = (f'M{f(d[0])},{f(d[1])} Q{f(sag(d, r1)[0])},{f(sag(d, r1)[1])} {f(r1[0])},{f(r1[1])} L{f(r2[0])},{f(r2[1])} '
          f'Q{f(sag(c, r2)[0])},{f(sag(c, r2)[1])} {f(c[0])},{f(c[1])} Z')
    s2 = (f'M{f(c[0])},{f(c[1])} Q{f(sag(c, r2)[0])},{f(sag(c, r2)[1])} {f(r2[0])},{f(r2[1])} '
          f'Q{f(sag(b, r2)[0])},{f(sag(b, r2)[1])} {f(b[0])},{f(b[1])} Z')
    out.append(dl + path(s1, gl, INK, 1.3) + dr + path(s2, gr, INK, 1.3))
    out.append(path(f'M{f(c[0])},{f(c[1])} Q{f(sag(c, r2)[0])},{f(sag(c, r2)[1])} {f(r2[0])},{f(r2[1])}', 'none', mh, 1.2))
    if ridge:
        out.append(line(r1, r2, INK, 3.0) + line(r1, r2, mh, 1.5))
    for p, sx in ((d, -1), (c, 0), (b, 1)):
        tip = (p[0] + sx * 4.5, p[1] - 5)
        dd = f'M{f(p[0] - sx * 3)},{f(p[1] + 0.5)} Q{f(p[0] + sx * 2)},{f(p[1] + 0.5)} {f(tip[0])},{f(tip[1])}'
        out.append(path(dd, 'none', INK, 3.0) + path(dd, 'none', mh if asura else m, 1.5))
    apex = r1 if not ridge else lerp(r1, r2, 0.5)
    if asura:
        out.append(flame_ring((apex[0], apex[1] + 2), 5.5, 5.5, n=7, a0=190, a1=350, tongue=1.4))
    else:
        out.append(line(apex, up(apex, 8), INK, 2.4) + line(apex, up(apex, 8), GOLD, 1.0))
        out.append(circle(up(apex, 3.5), 2.0, GOLD, INK, 0.8))
        out.append(path(f'M{f(apex[0] - 1.8)},{f(apex[1] - 8)} Q{f(apex[0])},{f(apex[1] - 13)} {f(apex[0] + 1.8)},{f(apex[1] - 8)} Z',
                        GOLD_L, INK, 0.7))
    return ''.join(out), apex


def pennant(base, h=34, frame=0, color=VERM):
    """A pole with a swallow-tailed flag edged in gold: maroon for devas, soot with copper for a
    dark colour (asuras)."""
    side = 'asura' if color in (INK, NIGHT, NIGHT_D, SOOT, AUB, AUB_D) else 'deva'
    return flag(base, h, 1, side, frame)


def leaf(base, tip, wdt, fill, mark=CREAM, veins=True):
    """A soft rounded leaf in malachite greens."""
    dx, dy = tip[0] - base[0], tip[1] - base[1]
    ln = math.hypot(dx, dy) or 1
    nx, ny = -dy / ln * wdt, dx / ln * wdt
    m1 = (base[0] + dx * 0.55 + nx, base[1] + dy * 0.55 + ny)
    m2 = (base[0] + dx * 0.55 - nx, base[1] + dy * 0.55 - ny)
    d = (f'M{f(base[0])},{f(base[1])} Q{f(m1[0])},{f(m1[1])} {f(tip[0])},{f(tip[1])} '
         f'Q{f(m2[0])},{f(m2[1])} {f(base[0])},{f(base[1])} Z')
    fill = {GOLD: GREEN_L, GREEN: GREEN_L}.get(fill, fill)
    return path(d, fill, INK, 1.0)


TREE_LEAVES = (GREEN_L, LEAF, GREEN_L)


def tree(base, h=30, r=18, colors=TREE_LEAVES, bird=False):
    """A thangka tree: a slim trunk and round clumps of leaves shaded from pale malachite into
    deep green, each with a pale leaf mark."""
    out = [poly([(base[0] - 2.2, base[1]), (base[0] + 2.2, base[1]), (base[0] + 1.3, base[1] - h), (base[0] - 1.3, base[1] - h)],
                WOOD, INK, 1.2)]
    crown = (base[0], base[1] - h - r * 0.35)
    clumps = [(-0.52, 0.15, 0.6), (0.52, 0.18, 0.6), (0, -0.28, 0.7)]
    dg, gg = lin(GREEN_L, GREEN_D)
    out.append(dg)
    for dx, dy, s in clumps:
        out.append(circle((crown[0] + dx * r, crown[1] + dy * r), r * s * 0.85, gg, INK, 1.2))
    for dx, dy, s in clumps:
        cc = (crown[0] + dx * r, crown[1] + dy * r)
        out.append(path(f'M{f(cc[0] - 2.4)},{f(cc[1] + 1)} q2.4,-3.4 4.8,0', 'none', GREEN_L, 1.0))
    if bird:
        out.append(songbird((crown[0] + 2, crown[1] - r * 0.6)))
    return ''.join(out)


def songbird(at, body=GREEN_L, tail=GREEN):
    """A small bird sitting on a branch, facing right."""
    bx, by = at
    return (poly([(bx - 6, by), (bx + 3, by - 4), (bx + 6, by), (bx, by + 2)], SKY, INK, 0.9)
            + poly([(bx - 6, by), (bx - 13, by - 3), (bx - 12, by + 3)], SKY_D, INK, 0.8)
            + circle((bx + 5, by - 4), 2.4, SKY, INK, 0.8) + dot((bx + 5.6, by - 4.4), 0.6, INK)
            + poly([(bx + 7, by - 4.6), (bx + 9.6, by - 3), (bx + 7, by - 2.2)], GOLD, INK, 0.5))


def sun(c, r=5, color=VERM):
    """A gold sun disc ringed with flame-shaped rays."""
    out = [flame_ring(c, r + 1.2, r + 1.2, n=13, a0=0, a1=360, layers=2, tongue=0.6, sw=0.8)]
    out.append(circle(c, r + 1, GOLD, GOLD_D, 1.0) + circle(c, r * 0.55, GOLD_L, 'none', 0))
    return ''.join(out)


def fish(c, s=1.0, body=SKY, tail=GOLD):
    x, y = c
    return (path(f'M{f(x - 4.4 * s)},{f(y)} q{f(4 * s)},{f(-4 * s)} {f(8 * s)},0 q{f(-4 * s)},{f(4 * s)} {f(-8 * s)},0 Z', body, INK, 0.7)
            + path(f'M{f(x - 4.4 * s)},{f(y)} l{f(-2.4 * s)},{f(-2 * s)} l0,{f(4 * s)} Z', tail, INK, 0.6))


def medallion(c, r=7.5, ring=GREEN):
    """A wall ornament: a plain gold disc with a malachite ring and a cinnabar centre."""
    return (circle(c, r, ring if ring not in (GOLD,) else GREEN, INK, 1.1) + circle(c, r * 0.72, GOLD, GOLD_D, 0.9)
            + circle(c, r * 0.3, CIN, INK, 0.7))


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
    """A head facing right: deva hair drawn up into a topknot, wild dark hair for asuras."""
    hx, hy = HEAD
    fierce = kind == 'fierce'
    out = []
    if fierce:
        wild = (f'M{f(hx - 4.8)},{f(hy + 3)} L{f(hx - 7.6)},{f(hy - 1)} L{f(hx - 5)},{f(hy - 3)} L{f(hx - 6.6)},{f(hy - 7)} '
                f'L{f(hx - 2.6)},{f(hy - 6.6)} L{f(hx)},{f(hy - 9)} L{f(hx + 2)},{f(hy - 6.4)} L{f(hx + 4.6)},{f(hy - 3)} '
                f'L{f(hx)},{f(hy - 2)} Z')
        out.append(path(wild, HAIR, INK, W(0.9, 0.6)))
    else:
        out.append(circle((hx - 1.8, hy - 6.6), 2.6, HAIR, INK, W(0.9, 0.6)))
        out.append(ellipse((hx - 2.6, hy - 0.5), 3.4, 3.8, HAIR, INK, W(1.0, 0.6)))
    out.append(path(f'M{f(hx - 4.6)},{f(hy - 1)} C{f(hx - 4.8)},{f(hy - 6.5)} {f(hx + 3.5)},{f(hy - 7)} {f(hx + 4.6)},{f(hy - 2.4)} '
                    f'L{f(hx + 5.6)},{f(hy + 0.6)} L{f(hx + 4.6)},{f(hy + 1.2)} C{f(hx + 4.6)},{f(hy + 4.2)} {f(hx + 2)},{f(hy + 5.8)} '
                    f'{f(hx - 1)},{f(hy + 5.2)} C{f(hx - 4)},{f(hy + 4)} {f(hx - 4.8)},{f(hy + 2)} {f(hx - 4.6)},{f(hy - 1)} Z',
                    skin, INK, W(1.2, 0.7)))
    out.append(path(f'M{f(hx - 4.6)},{f(hy - 1)} C{f(hx - 4.2)},{f(hy - 5.8)} {f(hx + 3)},{f(hy - 6.8)} {f(hx + 4.4)},{f(hy - 3)} '
                    f'C{f(hx + 1)},{f(hy - 4.2)} {f(hx - 1.5)},{f(hy - 3.2)} {f(hx - 2.4)},{f(hy - 0.4)} Z', HAIR, 'none', 0))
    if full():
        if fierce:
            out.append(path(f'M{f(hx + 1)},{f(hy - 1.4)} q1.8,-1.4 3.6,0 q-1.8,1.6 -3.6,0 Z', CREAM, INK, 0.5))
            out.append(dot((hx + 2.8, hy - 1.4), 0.7, CIN))
            out.append(path(f'M{f(hx + 0.4)},{f(hy - 3.6)} q2.2,-1.2 4.6,0.8', 'none', INK, 0.9))
        else:
            out.append(path(f'M{f(hx + 1)},{f(hy - 1)} q1.8,-1.2 3.4,0.2', 'none', INK, 0.7))
            out.append(path(f'M{f(hx + 3)},{f(hy + 3)} q0.9,0.6 1.8,0', 'none', CIN_D, 0.6))
    else:
        out.append(dot((hx + 2.8, hy - 0.6), 1.1, GOLD_L if fierce else INK))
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
        # a gold tiara with a malachite stone
        out.append(gold_poly([(hx - 4.8, hy - 3), (hx + 4.8, hy - 3.2), (hx + 4.4, hy - 6), (hx + 1.6, hy - 5.2), (hx, hy - 7.6),
                              (hx - 1.6, hy - 5.2), (hx - 4.4, hy - 6)], m, ml, mh))
        out.append(circle((hx, hy - 5.2), 1.0, GREEN, INK, 0.5))
    elif kind == 'turban':
        out.append(path(f'M{f(hx - 5)},{f(hy - 2)} C{f(hx - 6)},{f(hy - 9)} {f(hx + 5)},{f(hy - 10)} {f(hx + 5.2)},{f(hy - 3)} Z', IVORY, INK, 1.1))
        out.append(path(f'M{f(hx - 4.4)},{f(hy - 4.4)} Q{f(hx)},{f(hy - 8)} {f(hx + 4.8)},{f(hy - 5.2)}', 'none', MAROON, 1.4))
        out.append(gold_dot((hx + 1.5, hy - 6.6), 1.0))
    elif kind == 'turban2':
        out.append(path(f'M{f(hx - 5)},{f(hy - 2)} C{f(hx - 6)},{f(hy - 9)} {f(hx + 5)},{f(hy - 10)} {f(hx + 5.2)},{f(hy - 3)} Z', MAROON, INK, 1.1))
        out.append(path(f'M{f(hx - 4.4)},{f(hy - 4.4)} Q{f(hx)},{f(hy - 8)} {f(hx + 4.8)},{f(hy - 5.2)}', 'none', GOLD, 1.4))
    elif kind == 'horns':
        for sx in (-1, 1):
            b = (hx + sx * 3.4, hy - 4.4)
            out.append(path(f'M{f(b[0] - 1.4)},{f(b[1])} Q{f(b[0] + sx * 5)},{f(b[1] - 2)} {f(b[0] + sx * 5.5)},{f(b[1] - 9)} '
                            f'Q{f(b[0] + sx * 2.5)},{f(b[1] - 3.5)} {f(b[0] + 1.4)},{f(b[1])} Z', BONE, INK, 1.1))
    elif kind == 'spikes':
        for k, x in enumerate((-3.2, 0, 3.2)):
            out.append(poly([(hx + x - 1.4, hy - 4.2), (hx + x * 1.4, hy - 10 - (k == 1) * 2), (hx + x + 1.4, hy - 4.2)], BONE, INK, 1.0))
    return ''.join(out)


def nimbus(head_t):
    """The deva nimbus: a round malachite disc with a gold rim behind the head (a plain disc, no
    Buddhist emblem)."""
    hx, hy = HEAD
    r = 8.6
    return (f'<g{head_t}>' + circle((hx - 0.4, hy - 1.6), r, GREEN_L if not full() else GREEN, INK, W(1.0, 0.6))
            + circle((hx - 0.4, hy - 1.6), r - 1.0, 'none', GOLD_L, W(1.6, 1.0)) + '</g>')


def asura_flames(head_t):
    """The asura aureole: a ring of flames behind the head and shoulders."""
    hx, hy = HEAD
    return f'<g{head_t}>' + flame_ring((hx - 0.8, hy + 4), 9.5, 10.5, n=9, a0=195, a1=345, layers=3 if full() else 2, tongue=0.75) + '</g>'


def person(step=0, skin=PEACH, skin_d=PEACH_D, cloth=GREEN, sash=CIN, arms=None, crown_kind='cap',
           side='deva', halo=None, back='', front='', s=1.0, kind='calm', armour=False, legs=None, kilt=None):
    """A figure facing right, feet at (0, 0), about 52 units tall before s. The game version is
    flat and simple, with a bigger head and broader body, so it reads at map size. Devas carry a
    green nimbus rimmed in gold; asuras a ring of flames behind the head. arms: [(shoulder, elbow,
    hand)] for the back then the front arm. legs, if given: [(hip, knee, foot)] x 2 (for riders).
    kilt 'tiger' draws stripes (asuras get them by default). Returns (svg, [back hand, front
    hand]) scaled by s."""
    sh = -37
    m, ml, mh = metal(side)
    if side == 'asura':
        m, ml, mh = IRON, IRON_D, IRON_L
    arms = arms or [((-3, sh + 1), (-5, sh + 8), (-4.5, sh + 15)), ((5, sh + 1), (7.5, sh + 8), (8, sh + 15))]
    halo = True if halo is None else halo
    kilt = kilt or ('tiger' if side == 'asura' else 'plain')
    hs = head_scale()
    head_t = '' if hs == 1.0 else (f' transform="translate({HEAD_PIVOT[0]} {HEAD_PIVOT[1]}) scale({hs}) '
                                   f'translate({-HEAD_PIVOT[0]} {-HEAD_PIVOT[1]})"')
    body_t = '' if full() else ' transform="translate(0.6 0) scale(1.22 1) translate(-0.6 0)"'
    lw = W(4.6, 3.0)
    out = []
    if halo:
        out.append(nimbus(head_t) if side == 'deva' else asura_flames(head_t))
    out.append(back)
    a0 = arms[0]
    out.append(limb(list(a0), skin_d, lw))
    hip = -21
    bl, fl = legs or ([(-1.2, hip), (-1.6 - step * 0.5, -10.5), (-2.4 - step, -1)],
                      [(2.2, hip), (2.8 + step * 0.5, -10.5), (3.8 + step, -1)])
    out.append(limb(bl, skin_d, lw))
    if bl[-1][1] > -4:
        out.append(ellipse((bl[-1][0] + 1.4, bl[-1][1] + 0.4), 2.4, 1.1, INK, INK, 0.9))
    out.append(f'<g{body_t}>')
    hem = [(-5 - step * 0.45, -11.5), (7.5 + step * 0.45, -11.5)]
    kp = [(-5, -26), (6.2, -26), hem[1], (1.5, -9.5), hem[0]]
    out.append(poly(kp, cloth, INK, 1.2))
    out.append(poly([(1.6, -26), (6.2, -26), hem[1], (1.5, -9.5)], _shade(cloth, 0.78), 'none', 0))
    if kilt == 'tiger':
        for x0, x1 in ((-3.6, -2), (0.4, 1.8), (3.8, 5.2)):
            out.append(path(f'M{f(x0)},-24 q1,4 {f(x1 - x0 - 0.6)},9', 'none', INK, W(1.3, 0.8)))
    else:
        out.append(line((hem[0][0] + 0.6, hem[0][1] - 0.6), (hem[1][0] - 0.6, hem[1][1] - 0.6), GOLD_L, W(1.4, 0.8)))
    out.append(poly(kp, 'none', INK, 1.2))
    out.append('</g>')
    out.append(limb(fl, skin, lw))
    if fl[-1][1] > -4:
        out.append(ellipse((fl[-1][0] + 1.4, fl[-1][1] + 0.4), 2.5, 1.1, INK, INK, 0.9))
    out.append(f'<g{body_t}>')
    out.append(path('M-4.6,-25.5 C-5.8,-30.5 -5.6,-35.5 -3.6,-37.6 L5.8,-37.6 C7.2,-35 7,-30 5.6,-25.5 Z', skin, INK, 1.2))
    out.append(path('M-4.6,-25.5 C-5.8,-30.5 -5.6,-35.5 -3.6,-37.6 L-1.2,-37.6 C-2.4,-34 -2.2,-29 -1,-25.5 Z', skin_d, 'none', 0))
    if armour:
        out.append(gold_poly([(-4.2, -36.5), (5.6, -36.5), (5.4, -30), (0.6, -28.2), (-4.4, -30)], m, ml, mh))
    out.append(poly([(-4, -37.2), (-1, -37.6), (6, -28), (3.6, -26.2)], sash, INK, 1.0))
    out.append(poly([(-5, -27.2), (6, -27.2), (6, -24.6), (-5, -24.6)], m, INK, 0.9))
    out.append(limb([(1.4, -37), (1.8, -40.5)], skin, W(3.0, 2.6)))
    if side == 'deva':
        out.append(path('M-1.5,-37.4 q3,1 6.6,0', 'none', GOLD, W(1.2, 0.8)))
    out.append('</g>')
    out.append(f'<g{head_t}>' + face(skin, kind) + crown(crown_kind, side) + '</g>')
    a1 = arms[1]
    out.append(limb(list(a1), skin, lw))
    out.append(circle(lerp(a1[1], a1[2], 0.55), W(2.2, 1.6), m, INK, W(0.9, 0.6)))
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


DEVA = {'skin': PEACH, 'skin_d': PEACH_D, 'cloth': GREEN, 'sash': CIN}
ASURA = {'skin': DANAVA, 'skin_d': DANAVA_D, 'cloth': TIGER, 'sash': SOOT}
DARK_FILLS = (NIGHT, NIGHT_D, NIGHT_L, PLUM, PLUM_D, INK, AUB, AUB_D, AUB_L, WINE, WINE_D, SOOT)


def _gond_arm(p):
    """A Gond-kit arm point (shoulders at x = +-8, y = -37) in this kit's frame."""
    return (p[0] * 0.62 + 1, p[1] + 0.5)


def figure(pose='idle', fill=CREAM, accent=None, s=FIGURE, arms=None, legs=None, head_r=5.2, halo=True,
           skirt=None):
    """The Gond kit's figure call, drawn as a Thangka person, for modules ported from it. A dark
    fill draws an asura, anything else a deva. accent: the garment colour. arms and legs are in
    the Gond frame and are mapped onto this kit's figure. Returns (svg, [back hand, front hand])."""
    side = 'asura' if fill in DARK_FILLS else 'deva'
    c = ASURA if side == 'asura' else DEVA
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 2}.get(pose, 0)
    k = s * _GOND_TALL / _MY_TALL
    am = [tuple(_gond_arm(p) for p in a) for a in arms] if arms else None
    lg = [tuple((p[0] * 0.6, p[1] * 1.1) for p in leg) for leg in legs] if legs else None
    cloth = accent if accent and accent not in (CREAM,) else c['cloth']
    if side == 'deva' and cloth in (GOLD, YEL, MAROON):
        cloth = GREEN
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
        body, _ = figure('walk1' if k % 2 else 'walk2', fill, (CIN, GREEN, SKY_D)[k % 3], s=s, halo=False)
        out.append(group(body, *q[k]))
    return ''.join(out)


# ---------------------------------------------------------------- clouds, waves, flames

def spiral(c, r, turns=1.15, cw=True, n=28):
    """A curl: the tip of a thangka cloud or wave. Returns points."""
    s = 1 if cw else -1
    out = []
    for k in range(n + 1):
        t = k / n
        a = s * t * turns * 2 * math.pi
        rr = r * (1 - t * 0.85)
        out.append((c[0] + math.cos(a + math.pi) * rr, c[1] + math.sin(a + math.pi) * rr))
    return out


def swirl_cloud(c, r, lobes=4, fill=CLOUD, shade=CLOUD_S, edge=SKY, sw=1.2, curls=True):
    """A thangka cloud: a mound of round lobes shaded from white into pale blue, each lobe ending
    in a curled tip."""
    centres = []
    for k in range(lobes):
        t = k / max(1, lobes - 1) - 0.5
        lr = r * (0.62 - abs(t) * 0.28)
        centres.append((c[0] + t * r * 1.9, c[1] - math.cos(t * math.pi) * r * 0.35, lr))
    dg, g = rad(fill, shade, cx=0.4, cy=0.35)
    out = [dg]
    for x, y, lr in centres:
        out.append(circle((x, y), lr, g, edge, sw))
    base = (f'M{f(c[0] - r * 1.25)},{f(c[1] + r * 0.12)} Q{f(c[0])},{f(c[1] + r * 0.55)} {f(c[0] + r * 1.25)},{f(c[1] + r * 0.12)} '
            f'L{f(c[0] + r * 1.1)},{f(c[1] - r * 0.1)} L{f(c[0] - r * 1.1)},{f(c[1] - r * 0.1)} Z')
    out.append(path(base, g, edge, sw))
    for x, y, lr in centres:
        out.append(circle((x, y), lr - sw * 0.6, g, 'none', 0))
    out.append(path(base, g, 'none', 0))
    if curls:
        for k, (x, y, lr) in enumerate(centres):
            out.append(pline(spiral((x + lr * 0.05, y + lr * 0.05), lr * 0.62, cw=k % 2 == 0), edge, sw * 0.9))
    return ''.join(out)


def flame_ring(c, rx, ry, n=11, a0=200, a1=340, layers=3, tongue=1.0, sw=None):
    """Tongues of fire curling outward round part of an ellipse: cinnabar outside, saffron, then
    gold at the heart. a0..a1 in degrees (0 = right, 270 = straight up)."""
    out = []
    cols = [CIN, SAFFRON_C, GOLD_L][:layers]
    for li, col in enumerate(cols):
        s = 1 - li * 0.24
        d = []
        for k in range(n):
            ta = math.radians(a0 + (a1 - a0) * k / (n - 1))
            tb = math.radians(a0 + (a1 - a0) * (k + 1) / (n - 1)) if k < n - 1 else ta
            tm = (ta + tb) / 2
            ba = (c[0] + math.cos(ta) * rx * s, c[1] + math.sin(ta) * ry * s)
            reach = (0.55 + 0.25 * ((k * 5) % 3) / 2) * tongue
            tip = (c[0] + math.cos(tm + 0.18) * rx * s * (1 + reach), c[1] + math.sin(tm + 0.18) * ry * s * (1 + reach))
            d.append(f'{"M" if k == 0 else "L"}{f(ba[0])},{f(ba[1])}')
            if k < n - 1:
                ctrl = (c[0] + math.cos(tm - 0.1) * rx * s * (1 + reach * 0.75), c[1] + math.sin(tm - 0.1) * ry * s * (1 + reach * 0.75))
                d.append(f'Q{f(ctrl[0])},{f(ctrl[1])} {f(tip[0])},{f(tip[1])}')
        full_ring = (a1 - a0) >= 359
        if full_ring:
            dd = ' '.join(d) + ' Z'
        else:
            last = (c[0] + math.cos(math.radians(a1)) * rx * s * 0.6, c[1] + math.sin(math.radians(a1)) * ry * s * 0.6)
            first = (c[0] + math.cos(math.radians(a0)) * rx * s * 0.6, c[1] + math.sin(math.radians(a0)) * ry * s * 0.6)
            dd = ' '.join(d) + f' L{f(last[0])},{f(last[1])} L{f(c[0])},{f(c[1])} L{f(first[0])},{f(first[1])} Z'
        out.append(path(dd, col, INK if li == 0 else 'none', (W(1.0, 0.6) if sw is None else sw) if li == 0 else 0))
    return ''.join(out)


def wave_crests(x0, x1, y, step=26, h=7, color=CREAM, sw=1.2):
    """A row of curling wave crests, each ending in a small spiral."""
    out = []
    x = x0
    while x < x1:
        out.append(path(f'M{f(x)},{f(y)} Q{f(x + step * 0.35)},{f(y - h)} {f(x + step * 0.7)},{f(y - h * 0.5)}', 'none', color, sw))
        out.append(pline(spiral((x + step * 0.7 - h * 0.2, y - h * 0.15), h * 0.42, cw=False, n=16), color, sw * 0.9))
        x += step
    return ''.join(out)
