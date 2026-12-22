"""Gond drawing kit: the palette, the fill patterns and the shapes every Gond sprite is built from.

Gond paintings use bright flat colour, a dark outline, a coloured rim, and fill the inside of a
shape with dots, dashes, fish scales or fine lines. In the game the patterns go on buildings,
trees, treasures and wall paintings, where there is room for them. Fighters are flat colour with
a coloured rim, so a raid stays readable at fighter size.

The sides: devas are warm (yellow, vermilion, a turquoise halo); asuras are night colours
(indigo, plum, blood red) with bone horns. They also differ in lightness, so they part even in
grey.

Same tile maths as the Pattachitra set (camp_art.P: 56 x 28 tiles, z lifts in pixels), so every
drawing sits on the same footprint and anchor as its Pattachitra twin. Function names and
arguments follow the Warli kit (tools/art/warli/base.py), so the two sets line up sprite for
sprite.

Patterns are SVG <pattern>s. Call start() before drawing a sprite and put defs() in its file;
export_gond.py does this for every drawing.
"""
import math

from camp_art import P, f, pts  # noqa: F401  (re-exported for the other Gond modules)

INK = '#1d1a17'       # every outline
CREAM = '#fffaf0'     # light fills and pattern dots
GROUND = '#bfd57e'    # the map's spring-green earth (mapPalette.ts paints it)
YARD = '#f1e8c2'      # a swept courtyard
YEL = '#f5bd1f'
YEL_D = '#d4960f'
VERM = '#e2432a'
VERM_D = '#b02c1b'
TURQ = '#19a29b'
TURQ_D = '#0f736d'
LEAF = '#55a13c'
LEAF_D = '#357327'
MAG = '#c4306f'
BLUE = '#2f5fae'
WALL = '#f7ead0'      # whitewashed mud
WALL_S = '#e9d3a8'    # its shaded face
EARTH = '#9a6a35'     # ploughed soil, timber
EARTH_D = '#6f4a22'
BARK = '#8a4f2a'
BARK_D = '#5e331a'
DEVA_SKIN = '#f6c98a'
NIGHT = '#33245e'     # asura bodies and walls
NIGHT_D = '#20163d'
NIGHT_L = '#4a3880'
PLUM = '#64306f'
PLUM_D = '#4c2354'
BLOOD = '#d8263a'
BONE = '#f1e6c8'
ASURA_SKIN = '#5a4c9c'
SEA = '#86cbc4'
SEA_LINE = '#1d6f6a'
POISON = '#a8c43a'    # Halahala: a sour yellow-green with plum spots
POISON_D = '#6c7f1c'

# The Warli kit's colour names, so modules ported from it keep working. In Gond, the Warli
# "white line" is the ink outline and the saffron accent is Gond yellow.
WHITE = INK
SAFFRON = YEL
CHAR = NIGHT
CHAR_L = NIGHT_L
GERU = YARD
GERU_D = EARTH
GERU_DD = BARK_D
GERU_L = WALL
GERU_LL = WALL_S
GREEN = POISON


# ---------------------------------------------------------------- patterns

_DEFS = {}


def start():
    """Forget the patterns used so far: call before drawing a new file."""
    _DEFS.clear()


def prune(used):
    """Drop the patterns whose ids are not in used (one drawing may recolour another's)."""
    for k in [k for k in _DEFS if k not in used]:
        del _DEFS[k]


def defs():
    """The <defs> holding every pattern the current file used."""
    return '<defs>' + ''.join(_DEFS[k] for k in sorted(_DEFS)) + '</defs>' if _DEFS else ''


def pat(kind, base, mark=CREAM, s=1.0):
    """A fill that paints base with a Gond pattern in mark: dots, dash, scale (fish scales),
    lines, vlines or zig."""
    key = f'gd-{kind}-{base[1:]}-{mark[1:]}-{str(s).replace(".", "_")}'
    if key not in _DEFS:
        _DEFS[key] = _make(kind, key, base, mark, s)
    return f'url(#{key})'


def _make(kind, id_, base, mark, s):
    def wrap(w, h, body):
        return (f'<pattern id="{id_}" width="{f(w)}" height="{f(h)}" patternUnits="userSpaceOnUse">'
                f'<rect width="{f(w)}" height="{f(h)}" fill="{base}"/>{body}</pattern>')
    if kind == 'dots':
        w, r = 4.4 * s, 0.72 * s
        return wrap(w, w, f'<circle cx="{f(w * .25)}" cy="{f(w * .25)}" r="{f(r)}" fill="{mark}"/>'
                          f'<circle cx="{f(w * .75)}" cy="{f(w * .75)}" r="{f(r)}" fill="{mark}"/>')
    if kind == 'dash':
        w, h = 6 * s, 3.4 * s
        return wrap(w, h, f'<path d="M{f(w * .1)},{f(h * .3)} h{f(w * .3)} M{f(w * .6)},{f(h * .8)} h{f(w * .3)}" '
                          f'stroke="{mark}" stroke-width="{f(0.75 * s)}" stroke-linecap="round"/>')
    if kind == 'scale':
        w = 8 * s
        r = w / 2
        d = (f'M0,{f(r)} A{f(r)},{f(r)} 0 0 1 {f(w)},{f(r)} '
             f'M{f(-r)},{f(w)} A{f(r)},{f(r)} 0 0 1 {f(r)},{f(w)} M{f(r)},{f(w)} A{f(r)},{f(r)} 0 0 1 {f(w + r)},{f(w)}')
        return wrap(w, w, f'<path d="{d}" fill="none" stroke="{mark}" stroke-width="{f(0.8 * s)}"/>'
                          f'<circle cx="{f(r)}" cy="{f(r * 1.45)}" r="{f(0.7 * s)}" fill="{mark}"/>'
                          f'<circle cx="0" cy="{f(w * .86)}" r="{f(0.7 * s)}" fill="{mark}"/>'
                          f'<circle cx="{f(w)}" cy="{f(w * .86)}" r="{f(0.7 * s)}" fill="{mark}"/>')
    if kind == 'lines':
        h = 2.6 * s
        return wrap(8, h, f'<path d="M0,{f(h / 2)} h8" stroke="{mark}" stroke-width="{f(0.6 * s)}"/>')
    if kind == 'vlines':
        w = 2.6 * s
        return wrap(w, 8, f'<path d="M{f(w / 2)},0 v8" stroke="{mark}" stroke-width="{f(0.6 * s)}"/>')
    if kind == 'zig':
        w, h = 6 * s, 4 * s
        return wrap(w, h, f'<path d="M0,{f(h * .75)} L{f(w / 2)},{f(h * .25)} L{f(w)},{f(h * .75)}" fill="none" '
                          f'stroke="{mark}" stroke-width="{f(0.75 * s)}" stroke-linejoin="round"/>')
    raise ValueError(kind)


# ---------------------------------------------------------------- primitives

def _cap(extra):
    """stroke-linecap="round", unless extra already sets a line cap."""
    return '' if 'linecap' in extra else 'stroke-linecap="round" '


def poly(points, fill, stroke=INK, sw=1.4, extra=''):
    return (f'<polygon points="{pts(points)}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" '
            f'stroke-linejoin="round" {extra}/>')


def line(a, b, stroke=INK, sw=1.4, extra=''):
    return (f'<line x1="{f(a[0])}" y1="{f(a[1])}" x2="{f(b[0])}" y2="{f(b[1])}" stroke="{stroke}" '
            f'stroke-width="{sw}" {_cap(extra)}{extra}/>')


def pline(points, stroke=INK, sw=1.4, fill='none', extra=''):
    return (f'<polyline points="{pts(points)}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" '
            f'{_cap(extra)}stroke-linejoin="round" {extra}/>')


def path(d, fill='none', stroke=INK, sw=1.4, extra=''):
    return (f'<path d="{d}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" {_cap(extra)}'
            f'stroke-linejoin="round" {extra}/>')


def circle(c, r, fill, stroke=INK, sw=1.2, extra=''):
    return f'<circle cx="{f(c[0])}" cy="{f(c[1])}" r="{f(r)}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" {extra}/>'


def ellipse(c, rx, ry, fill, stroke=INK, sw=1.2, extra=''):
    return (f'<ellipse cx="{f(c[0])}" cy="{f(c[1])}" rx="{f(rx)}" ry="{f(ry)}" fill="{fill}" stroke="{stroke}" '
            f'stroke-width="{sw}" {extra}/>')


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


BEADS = 'stroke-dasharray="0 2.4" stroke-linecap="round"'


def _centre(points):
    return (sum(p[0] for p in points) / len(points), sum(p[1] for p in points) / len(points))


def inset(points, d):
    """Pull a convex outline in by about d units, towards its centre."""
    c = _centre(points)
    r = sum(math.hypot(p[0] - c[0], p[1] - c[1]) for p in points) / len(points)
    k = max(0.2, 1 - d / max(r, 0.01))
    return [(c[0] + (p[0] - c[0]) * k, c[1] + (p[1] - c[1]) * k) for p in points]


def smooth_d(points):
    """A closed curve through the midpoints of a polygon's sides, bending at each corner."""
    n = len(points)
    mids = [lerp(points[i], points[(i + 1) % n], 0.5) for i in range(n)]
    d = f'M{f(mids[-1][0])},{f(mids[-1][1])}'
    for i in range(n):
        d += f' Q{f(points[i][0])},{f(points[i][1])} {f(mids[i][0])},{f(mids[i][1])}'
    return d + ' Z'


def _outline(points, fill, stroke, sw, smooth, extra=''):
    if not smooth:
        return poly(points, fill, stroke, sw, extra)
    return f'<path d="{smooth_d(points)}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" stroke-linejoin="round" {extra}/>'


def shape(points, base, kind='dots', mark=CREAM, rim=None, sw=1.4, rim_w=2.4, s=1.0, smooth=False, plain=False):
    """The Gond way of filling a shape: an ink outline, a coloured rim with a row of beads, and a
    patterned inside. plain: flat inside and no beads, for fighters."""
    out = [_outline(points, rim or base, INK, sw, smooth)]
    if rim:
        out.append(_outline(inset(points, rim_w), base if plain else pat(kind, base, mark, s), 'none', 0, smooth))
        if not plain:
            out.append(_outline(inset(points, rim_w * 0.5), 'none', CREAM, 0.9 * s, smooth, BEADS))
    elif not plain:
        out.append(_outline(inset(points, sw * 0.6), pat(kind, base, mark, s), 'none', 0, smooth))
    return ''.join(out)


def blob(c, rx, ry, base, kind='dots', mark=CREAM, rim=None, sw=1.2, rim_w=2.0, s=1.0, plain=False):
    """An ellipse filled the Gond way (see shape)."""
    out = [ellipse(c, rx, ry, rim or base, INK, sw)]
    if rim:
        out.append(ellipse(c, max(0.5, rx - rim_w), max(0.5, ry - rim_w), base if plain else pat(kind, base, mark, s), 'none', 0))
        if not plain:
            out.append(ellipse(c, rx - rim_w / 2, ry - rim_w / 2, 'none', CREAM, 0.9 * s, BEADS))
    elif not plain:
        out.append(ellipse(c, max(0.5, rx - sw * 0.6), max(0.5, ry - sw * 0.6), pat(kind, base, mark, s), 'none', 0))
    return ''.join(out)


def limbs(points, color, w=3.4):
    """An arm or leg: a coloured stroke with an ink edge."""
    return pline(points, INK, w + 1.6) + pline(points, color, w)


# ---------------------------------------------------------------- ground and walls

def foot_mat(w, h, fill=YARD, pad=0.12, x0=0.0, y0=0.0):
    """A swept courtyard under a building, ringed with turquoise dots."""
    c = [P(x0 + pad, y0 + pad), P(x0 + w - pad, y0 + pad), P(x0 + w - pad, y0 + h - pad), P(x0 + pad, y0 + h - pad)]
    out = [poly(c, fill, INK, 0.8)]
    for i in range(4):
        a, b = c[i], c[(i + 1) % 4]
        n = max(2, int(math.hypot(b[0] - a[0], b[1] - a[1]) / 7))
        for k in range(n):
            out.append(dot(lerp(a, b, (k + 0.5) / n), 0.9, TURQ))
    return ''.join(out)


def tri_band(a, b, h=3.2, color=VERM, n=None, sw=0.6):
    """A row of filled triangles, the border Gond painters run along a wall or a frame."""
    ln = math.hypot(b[0] - a[0], b[1] - a[1])
    n = n or max(2, int(ln / 6))
    out = []
    for k in range(n):
        p0, p1 = lerp(a, b, k / n), lerp(a, b, (k + 1) / n)
        m = lerp(p0, p1, 0.5)
        out.append(poly([p0, p1, (m[0], m[1] - h)], color, INK, sw))
    return ''.join(out)


def zigzag(a, b, amp=3.0, n=None, sw=1.3, color=VERM):
    """The Warli kit's triangle band, drawn the Gond way: filled triangles with ink edges."""
    if color == INK:
        color = VERM
    ln = math.hypot(b[0] - a[0], b[1] - a[1])
    return tri_band(a, b, amp, color, n or max(2, int(ln / 7)), 0.6)


def box(x0, y0, x1, y1, z, top=YARD, left=WALL, right=WALL_S, band=True, door=None, z0=0.0,
        band_color=YEL, band_kind='dots', band_mark=VERM):
    """A mud-walled block: the two faces we see, then the top. Walls taller than 12 get a
    painted band along their foot. door: where along the left face (0 to 1) a doorway stands."""
    a, b, c, d = (up(P(x0, y0), z0), up(P(x1, y0), z0), up(P(x1, y1), z0), up(P(x0, y1), z0))
    dark = left in (NIGHT, NIGHT_D, PLUM, PLUM_D)
    out = [shape([d, c, up(c, z), up(d, z)], left, 'dots', NIGHT_L if dark else WALL_S, sw=1.4, s=1.2),
           shape([c, b, up(b, z), up(c, z)], right, 'dots', NIGHT_L if dark else '#d8bf8e', sw=1.4, s=1.2)]
    if band and z >= 12:
        if dark and band_color == YEL:
            band_color, band_kind, band_mark = BLOOD, 'zig', INK
        bz = min(z * 0.34, 12)
        out.append(shape([d, c, up(c, bz), up(d, bz)], band_color, band_kind, band_mark, sw=1.1))
        out.append(shape([c, b, up(b, bz), up(c, bz)], band_color, band_kind, band_mark, sw=1.1))
        if z > 18:
            out.append(tri_band(up(d, bz), up(c, bz), 2.6, BLOOD if dark else VERM))
            out.append(tri_band(up(c, bz), up(b, bz), 2.6, BLOOD if dark else VERM))
    if door is not None:
        p0, p1 = lerp(d, c, door - 0.09), lerp(d, c, door + 0.09)
        hz = min(z * 0.72, 22)
        out.append(poly([p0, p1, up(p1, hz), up(p0, hz)], BARK_D))
        out.append(pline([up(p0, hz), up(lerp(p0, p1, 0.5), hz + 5), up(p1, hz)], BLOOD if dark else VERM, 1.6))
    if top:
        out.append(poly([up(a, z), up(b, z), up(c, z), up(d, z)], top))
    return ''.join(out)


ASURA_ROOFS = (NIGHT, NIGHT_D, PLUM, PLUM_D)


def roof(x0, y0, x1, y1, z, h, fill=None, ridge=0.0, hatch=True):
    """A clay-tiled roof over the block: fish-scale tiles up to a point (or a short ridge along
    x), with a yellow eave trim. A dark fill (asura) gives plum and magenta tiles. Returns (svg,
    apex)."""
    a, b, c, d = (up(P(x0, y0), z), up(P(x1, y0), z), up(P(x1, y1), z), up(P(x0, y1), z))
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    r1 = up(P(cx - ridge, cy), z + h)
    r2 = up(P(cx + ridge, cy), z + h)
    eave = 3
    b = (b[0] + eave, b[1])
    c = (c[0], c[1] + eave)
    d = (d[0] - eave, d[1])
    base, mark = (PLUM, MAG) if fill in ASURA_ROOFS else (VERM, VERM_D)
    out = [poly([d, c, r2, r1], pat('scale', base, mark, 1.7), INK, 1.4),
           poly([c, b, r2], pat('scale', mark, base, 1.7), INK, 1.4),
           line(c, r2, INK, 1.4)]
    out.append(line(d, c, INK, 4.2) + line(c, b, INK, 4.2))
    out.append(line(d, c, YEL, 2.6) + line(c, b, YEL, 2.6))
    out.append(line(d, c, VERM_D, 1.2, 'stroke-dasharray="0 3.4"') + line(c, b, VERM_D, 1.2, 'stroke-dasharray="0 3.4"'))
    return ''.join(out), r1 if not ridge else lerp(r1, r2, 0.5)


def pennant(base, h=34, frame=0, color=VERM):
    """A pole with a swallow-tailed flag and a yellow finial. frame 0 to 3 lets the flag swing.
    A dark colour (asura) gets a blood-red inner flag."""
    if color == YEL:
        color = VERM
    top = (base[0], base[1] - h)
    lean = (0, 3, 1, -2)[frame % 4]
    flag = [top, (top[0] + 16, top[1] + 4 + lean), (top[0] + 11, top[1] + 7 + lean * 0.6),
            (top[0] + 15, top[1] + 11 + lean * 0.5), (top[0], top[1] + 12)]
    inner = BLOOD if color in (INK, NIGHT, NIGHT_D) else YEL
    return (line(base, top, INK, 1.8) + poly(flag, color, INK, 1.1)
            + poly(inset(flag, 2.2), inner, 'none', 0) + circle(top, 1.8, YEL, INK, 0.8))


def leaf(base, tip, wdt, fill, mark=CREAM, veins=True):
    """A Gond leaf: a pointed oval with a centre vein and side strokes."""
    dx, dy = tip[0] - base[0], tip[1] - base[1]
    ln = math.hypot(dx, dy) or 1
    nx, ny = -dy / ln * wdt, dx / ln * wdt
    m1 = (base[0] + dx * 0.55 + nx, base[1] + dy * 0.55 + ny)
    m2 = (base[0] + dx * 0.55 - nx, base[1] + dy * 0.55 - ny)
    d = (f'M{f(base[0])},{f(base[1])} Q{f(m1[0])},{f(m1[1])} {f(tip[0])},{f(tip[1])} '
         f'Q{f(m2[0])},{f(m2[1])} {f(base[0])},{f(base[1])} Z')
    out = [f'<path d="{d}" fill="{fill}" stroke="{INK}" stroke-width="1.1" stroke-linejoin="round"/>',
           line(base, lerp(base, tip, 0.9), INK, 0.8)]
    if veins:
        for k in range(1, 5):
            p = lerp(base, tip, k / 5.4)
            for sgn in (1, -1):
                out.append(line(p, (p[0] + nx * 0.5 * sgn + dx * 0.06, p[1] + ny * 0.5 * sgn + dy * 0.06), mark, 0.7))
    return ''.join(out)


TREE_LEAVES = (LEAF, TURQ, LEAF_D, YEL, LEAF, TURQ_D)


def tree(base, h=30, r=18, colors=TREE_LEAVES, bird=False):
    """The Gond tree: a thick trunk drawn with long lines, branches that end in big patterned
    leaves in two rings, sometimes a bird at the top."""
    crown = (base[0], base[1] - h)
    trunk = [(base[0] - 3.4, base[1]), (base[0] + 3.4, base[1]), (crown[0] + 2, crown[1] + 4), (crown[0] - 2, crown[1] + 4)]
    out = [poly(trunk, pat('vlines', BARK, BARK_D, 0.9), INK, 1.2)]
    tips = []
    for ring, (rr, step, off) in enumerate(((r, 30, -170), (r * 0.6, 50, -150))):
        for k, ang in enumerate(range(off, 10, step)):
            tip = (crown[0] + rr * math.cos(math.radians(ang)), crown[1] + rr * 0.85 * math.sin(math.radians(ang)) + 4)
            root = (base[0], base[1] - h * (0.6 + 0.07 * (k % 3)))
            tips.append((root, tip, colors[(k + ring * 3) % len(colors)], r * (0.36 if ring == 0 else 0.31),
                         0.42 if ring == 0 else 0.1))
    for root, tip, _, _, _ in tips:
        out.append(line(root, lerp(root, tip, 0.45), BARK_D, 1.6))
    for root, tip, col, wd, st in tips:
        out.append(leaf(lerp(root, tip, st), tip, wd, col))
    out.append(leaf((crown[0], crown[1] + 2), (crown[0], crown[1] - r * 0.85), r * 0.26, colors[0]))
    if bird:
        out.append(songbird((crown[0] + 2, crown[1] - r * 0.85 - 1)))
    return ''.join(out)


def songbird(at, body=BLUE, tail=TURQ):
    """A small Gond bird sitting on a branch, facing right."""
    bx, by = at
    return (poly([(bx - 6, by), (bx + 3, by - 4), (bx + 6, by), (bx, by + 2)], body, INK, 0.9)
            + poly([(bx - 6, by), (bx - 13, by - 5), (bx - 12, by + 3)], tail, INK, 0.8)
            + circle((bx + 5, by - 4), 2.2, body, INK, 0.8) + dot((bx + 5.6, by - 4.4), 0.6, CREAM)
            + poly([(bx + 7, by - 4), (bx + 10, by - 3.4), (bx + 7, by - 2.6)], YEL, INK, 0.5))


def sun(c, r=5, color=VERM):
    """A Gond sun painted on a wall: a dotted yellow face ringed with pointed rays."""
    out = []
    for a in range(0, 360, 36):
        out.append(poly([polar(c, a - 14, r + 1), polar(c, a, r + 6), polar(c, a + 14, r + 1)], color, INK, 0.7))
    out.append(blob(c, r + 1.2, r + 1.2, YEL, 'dots', VERM, sw=1))
    out.append(dot((c[0] + 2, c[1] - 1), 0.9) + dot((c[0] - 2, c[1] - 1), 0.9))
    return ''.join(out)


def fish(c, s=1.0, body=BLUE, tail=VERM):
    """A small Gond fish facing right."""
    x, y = c
    return (path(f'M{f(x - 4.4 * s)},{f(y)} q{f(4 * s)},{f(-4 * s)} {f(8 * s)},0 q{f(-4 * s)},{f(4 * s)} {f(-8 * s)},0 Z', body, INK, 0.7)
            + path(f'M{f(x - 4.4 * s)},{f(y)} l{f(-2.4 * s)},{f(-2 * s)} l0,{f(4 * s)} Z', tail, INK, 0.6)
            + dot((x + 2.2 * s, y - 0.6 * s), 0.6 * s, CREAM))


def medallion(c, r=7.5, ring=TURQ):
    """A wall painting the Gond way: a ringed, dotted circle holding a fish."""
    return blob(c, r, r * 0.92, YEL, 'dots', VERM, ring, 1, 1.8, 0.8) + fish(c)


# ---------------------------------------------------------------- people

# Map figures are drawn at this size, so a Gond fighter stands as tall as its Pattachitra twin.
FIGURE = 1.3

DEVA = {'skin': DEVA_SKIN, 'tunic': YEL, 'tunic_rim': VERM, 'skirt': VERM, 'skirt_rim': YEL}
ASURA = {'skin': ASURA_SKIN, 'tunic': NIGHT, 'tunic_rim': BLOOD, 'skirt': PLUM, 'skirt_rim': BLOOD}
DARK_FILLS = (NIGHT, NIGHT_D, NIGHT_L, PLUM, PLUM_D, INK)


def figure(pose='idle', fill=CREAM, accent=None, s=FIGURE, arms=None, legs=None, head_r=5.2, halo=True,
           skirt=None):
    """A Gond person facing right: a rounded tunic over a flared skirt, a round head with the big
    Gond eye, limbs drawn as coloured strokes. A dark fill draws an asura (night skin, plum and
    blood red, horns are added by the caller); anything else a deva in yellow and vermilion with a
    turquoise halo. accent: the tunic's colour. Flat colour with a coloured rim and no patterns,
    so fighters read at map size.

    Same frame as the Warli figure: feet at (0, 0), about 46 units tall before s. arms: [(shoulder,
    elbow, hand)] x 2 in unscaled units. Returns (svg, [back hand, front hand]) scaled by s."""
    side = ASURA if fill in DARK_FILLS else DEVA
    hip, waist, sh, neck = -17, -27, -38, -40
    step = {'idle': 0, 'walk1': 6, 'walk2': -6, 'attack': 3}.get(pose, 0)
    skin = side['skin']
    out = []
    hc = (0.4, neck - head_r)
    if side is DEVA and halo:
        out.append(circle(hc, head_r + 3.2, 'none', TURQ, 2.2))
    lf = legs or [((-4, hip), (-5 - step * 0.6, -8), (-6 - step, 0)), ((4, hip), (5 + step * 0.6, -8), (6 + step, 0))]
    for leg in lf:
        out.append(limbs(leg, skin, 3.2))
    for leg in lf:
        ft = leg[-1]
        if ft[1] > -3:
            out.append(poly([(ft[0] - 1.6, ft[1] - 1.8), (ft[0] + 3.8, ft[1] - 1.4), (ft[0] + 3.8, ft[1]), (ft[0] - 1.6, ft[1])], skin, INK, 0.8))
    tunic = accent if accent and accent not in DARK_FILLS else side['tunic']
    if side is ASURA and accent in (PLUM, PLUM_D):
        tunic = accent
    sk = skirt or (side['skirt'] if tunic != side['skirt'] else side['tunic'])
    out.append(shape([(-6, waist), (6, waist), (9, hip + 1), (-9, hip + 1)], sk, rim=side['skirt_rim'] if sk != side['skirt_rim'] else side['tunic_rim'],
                     sw=1.2, rim_w=1.8, plain=True))
    body = [(-6, waist), (6, waist), (8, sh + 4), (5, sh), (-5, sh), (-8, sh + 4)]
    out.append(shape(body, tunic, rim=side['tunic_rim'] if tunic != side['tunic_rim'] else YEL, sw=1.2, rim_w=1.8, plain=True))
    am = arms or [((-8, sh + 1), (-12, sh + 9), (-11, sh + 17)), ((8, sh + 1), (12, sh + 9), (11, sh + 17))]
    hands = []
    for a in am:
        out.append(limbs(list(a), skin, 2.8))
        hands.append((a[-1][0] * s, a[-1][1] * s))
    out.append(line((0, sh), (0, neck), INK, 3.6) + line((0, sh), (0, neck), skin, 2))
    out.append(circle(hc, head_r, skin, INK, 1.2))
    out.append(ellipse((hc[0] + 2.2, hc[1] - 0.5), 1.7, 1.1, CREAM, INK, 0.6) + dot((hc[0] + 2.6, hc[1] - 0.5), 0.7))
    if side is DEVA and halo:
        crown = [(hc[0] - 4.6, hc[1] - 2.6), (hc[0] - 3.2, hc[1] - 6.8), (hc[0] - 1, hc[1] - 4.6), (hc[0] + 1.2, hc[1] - 7.4),
                 (hc[0] + 3, hc[1] - 4.6), (hc[0] + 4.8, hc[1] - 6.6), (hc[0] + 4.8, hc[1] - 2.6)]
        out.append(poly(crown, YEL, INK, 0.9))
    elif side is ASURA:
        out.append(poly([(hc[0] - 4, hc[1] - 3.2), (hc[0] - 2, hc[1] - 7.6), (hc[0], hc[1] - 4.6), (hc[0] + 2, hc[1] - 8),
                         (hc[0] + 4, hc[1] - 3.2)], INK, INK, 0.6))
    return group(''.join(out), s=s), hands


def head_top(s=FIGURE, head_r=5.2):
    """The y of the top of a figure's head."""
    return (-40 - 2 * head_r) * s


def asura_horns(s=FIGURE, head_r=5.2, h=1.0):
    """A pair of curved bone horns on an asura figure's head (in scaled units)."""
    hc = (0.4 * s, (-40 - head_r) * s)
    out = []
    for sgn in (-1, 1):
        x = hc[0] + 1.6 * sgn * s
        y = hc[1] - 4.4 * s
        out.append(path(f'M{f(x)},{f(y)} q{f(7 * sgn * s * h)},{f(-1 * s)} {f(8 * sgn * s * h)},{f(-11 * s * h)} '
                        f'q{f(1.5 * sgn * s * h)},{f(8 * s * h)} {f(-4.5 * sgn * s * h)},{f(13 * s * h)} Z', BONE, INK, 1))
    return ''.join(out)


def shadow(r=11):
    return f'<ellipse cx="0" cy="0" rx="{f(r)}" ry="{f(r * 0.38)}" fill="#2f3d14" opacity="0.3"/>'


def dancers(cx, cy, rx, ry, n=10, fill=CREAM, s=0.32):
    """A ring of dancers holding hands, as in Gond festival paintings."""
    pts_ = [(cx + rx * math.cos(math.radians(360 * k / n + 8)), cy + ry * math.sin(math.radians(360 * k / n + 8)))
            for k in range(n)]
    out = [ellipse((cx, cy - 9), rx, ry, 'none', VERM, 1.2, BEADS)]
    for k in sorted(range(n), key=lambda k: pts_[k][1]):
        body, _ = figure('walk1' if k % 2 else 'walk2', fill, (YEL, TURQ, VERM)[k % 3], s=s, halo=False)
        out.append(group(body, *pts_[k]))
    return ''.join(out)
