"""Warli drawing kit: the palette and the shapes every Warli sprite is built from.

Warli is painted in white rice paste on a red-brown earth wall: figures made of two triangles
meeting at the waist, round heads, stick limbs, thatched huts, trees of short strokes and bands
of small triangles. Plain Warli is all white, so the two sides carry one colour each: devas a
saffron accent, asuras charcoal bodies outlined in white.

Same tile maths as the Pattachitra set (camp_art.P: 56 x 28 tiles, z lifts in pixels), so every
drawing sits on the same footprint and anchor as its Pattachitra twin.
"""
import math

from camp_art import P, f, pts  # noqa: F401  (re-exported for the other Warli modules)

GERU = '#8e3b1f'      # the earth of a Warli wall: the camp ground
GERU_D = '#6b2a14'    # shade, roofs, island cliffs
GERU_DD = '#4f1e0e'   # doorways, deep shade
GERU_L = '#a4502b'    # mud walls
GERU_LL = '#b8653a'   # sunlit faces
WHITE = '#f6eedc'     # rice paste
SAFFRON = '#ef9a2a'   # the deva accent
CHAR = '#2b1b14'      # asura bodies
CHAR_L = '#3d2a20'    # asura walls in light
SEA = '#c08a5c'
SEA_LINE = '#f2e2c8'
GREEN = '#9bbf5a'     # Warli has no green; used only for poison, so it reads as wrong


def poly(points, fill, stroke=WHITE, sw=1.6, extra=''):
    return (f'<polygon points="{pts(points)}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" '
            f'stroke-linejoin="round" {extra}/>')


def line(a, b, stroke=WHITE, sw=1.6, extra=''):
    return (f'<line x1="{f(a[0])}" y1="{f(a[1])}" x2="{f(b[0])}" y2="{f(b[1])}" stroke="{stroke}" '
            f'stroke-width="{sw}" stroke-linecap="round" {extra}/>')


def pline(points, stroke=WHITE, sw=1.6, fill='none'):
    return (f'<polyline points="{pts(points)}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" '
            f'stroke-linecap="round" stroke-linejoin="round"/>')


def path(d, fill='none', stroke=WHITE, sw=1.6, extra=''):
    return (f'<path d="{d}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" stroke-linecap="round" '
            f'stroke-linejoin="round" {extra}/>')


def circle(c, r, fill, stroke=WHITE, sw=1.4, extra=''):
    return f'<circle cx="{f(c[0])}" cy="{f(c[1])}" r="{f(r)}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" {extra}/>'


def ellipse(c, rx, ry, fill, stroke=WHITE, sw=1.4, extra=''):
    return (f'<ellipse cx="{f(c[0])}" cy="{f(c[1])}" rx="{f(rx)}" ry="{f(ry)}" fill="{fill}" stroke="{stroke}" '
            f'stroke-width="{sw}" {extra}/>')


def dot(c, r=1.1, fill=WHITE):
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


# ---------------------------------------------------------------- ground and walls

def foot_mat(w, h, fill=GERU, pad=0.12, x0=0.0, y0=0.0):
    """A swept earth floor under a building, edged with a dotted white line, the way Warli
    painters frame a courtyard."""
    c = [P(x0 + pad, y0 + pad), P(x0 + w - pad, y0 + pad), P(x0 + w - pad, y0 + h - pad), P(x0 + pad, y0 + h - pad)]
    out = [poly(c, fill, stroke='none', sw=0)]
    for i in range(4):
        a, b = c[i], c[(i + 1) % 4]
        n = max(2, int(math.hypot(b[0] - a[0], b[1] - a[1]) / 6))
        for k in range(n):
            out.append(dot(lerp(a, b, (k + 0.5) / n), 0.9))
    return ''.join(out)


def zigzag(a, b, amp=3.0, n=None, sw=1.3, color=WHITE):
    """The band of triangles Warli painters run along the foot of a wall."""
    ln = math.hypot(b[0] - a[0], b[1] - a[1])
    n = n or max(2, int(ln / 7))
    out = []
    for k in range(n * 2 + 1):
        p = lerp(a, b, k / (n * 2))
        out.append((p[0], p[1] - (amp if k % 2 else 0)))
    return pline(out, color, sw)


def box(x0, y0, x1, y1, z, top=GERU_L, left=GERU_L, right=GERU_LL, band=True, door=None, z0=0.0):
    """A mud-walled block: the two faces we see, then the top. door: where along the left face
    (0 to 1) a dark doorway stands."""
    a, b, c, d = (up(P(x0, y0), z0), up(P(x1, y0), z0), up(P(x1, y1), z0), up(P(x0, y1), z0))
    out = [poly([d, c, up(c, z), up(d, z)], left), poly([c, b, up(b, z), up(c, z)], right)]
    if band and z >= 12:
        out.append(zigzag(lerp(d, up(d, z), 0.25), lerp(c, up(c, z), 0.25), 2.6))
        out.append(zigzag(lerp(c, up(c, z), 0.25), lerp(b, up(b, z), 0.25), 2.6))
    if door is not None:
        p0, p1 = lerp(d, c, door - 0.09), lerp(d, c, door + 0.09)
        hz = min(z * 0.72, 22)
        out.append(poly([p0, p1, up(p1, hz), up(p0, hz)], GERU_DD))
    if top:
        out.append(poly([up(a, z), up(b, z), up(c, z), up(d, z)], top))
    return ''.join(out)


def roof(x0, y0, x1, y1, z, h, fill=GERU_D, ridge=0.0, hatch=True):
    """A thatched roof over the block: slopes up to a point (or a short ridge along x), the straw
    drawn as white strokes running down from the top. Returns (svg, apex)."""
    a, b, c, d = (up(P(x0, y0), z), up(P(x1, y0), z), up(P(x1, y1), z), up(P(x0, y1), z))
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    r1 = up(P(cx - ridge, cy), z + h)
    r2 = up(P(cx + ridge, cy), z + h)
    eave = 3
    b = (b[0] + eave, b[1])
    c = (c[0], c[1] + eave)
    d = (d[0] - eave, d[1])
    shade = GERU_DD if fill == GERU_D else fill
    out = [poly([d, c, r2, r1], fill), poly([c, b, r2], shade)]
    if hatch:
        for k in range(1, 9):
            t = k / 9
            out.append(line(lerp(d, c, t), lerp(r1, r2, t), WHITE, 0.9))
            out.append(line(lerp(c, b, t), r2, WHITE, 0.9))
    out.append(line(d, c, WHITE, 1.8) + line(c, b, WHITE, 1.8))
    return ''.join(out), r1 if not ridge else lerp(r1, r2, 0.5)


def pennant(base, h=34, frame=0, color=SAFFRON):
    """A pole with a small triangular flag. frame 0 to 3 lets the flag swing as it flutters."""
    top = (base[0], base[1] - h)
    lean = (0, 3, 1, -2)[frame % 4]
    tip = (top[0] + 14, top[1] + 4 + lean)
    return line(base, top, WHITE, 1.6) + poly([top, tip, (top[0], top[1] + 9)], color, WHITE, 1.2)


def tree(base, h=30, r=18):
    """A Warli tree: one trunk, branches fanning out, leaves as short white strokes."""
    out = [line(base, (base[0], base[1] - h), WHITE, 2.2)]
    crown = (base[0], base[1] - h)
    for k, ang in enumerate(range(-160, 0, 20)):
        tip = (crown[0] + r * math.cos(math.radians(ang)), crown[1] + r * 0.8 * math.sin(math.radians(ang)) + 4)
        root = (base[0], base[1] - h * (0.45 + 0.07 * (k % 3)))
        out.append(line(root, tip, WHITE, 1.0))
        for j in (0.55, 0.8):
            p = lerp(root, tip, j)
            out.append(line(p, (p[0] + 3, p[1] - 3), WHITE, 1.0) + line(p, (p[0] - 3, p[1] - 3), WHITE, 1.0))
    return ''.join(out)


def sun(c, r=5, color=WHITE):
    """The sun Warli painters put on a wall: a ring and short rays."""
    out = [circle(c, r, 'none', color, 1.2)]
    for a in range(0, 360, 45):
        out.append(line(polar(c, a, r + 2), polar(c, a, r + 5), color, 1))
    return ''.join(out)


# ---------------------------------------------------------------- people

# Map figures are drawn at this size, so a Warli fighter stands as tall as its Pattachitra twin.
FIGURE = 1.3


def figure(pose='idle', fill=WHITE, accent=None, s=FIGURE, arms=None, legs=None, head_r=5.2):
    """A Warli person: two triangles meeting at the waist, a round head, stick limbs. Drawn with
    the feet at (0, 0), about 46 units tall before s. arms: [(shoulder, elbow, hand)] x 2, in
    unscaled units. Returns (svg, [back hand, front hand]) with the hands scaled by s."""
    hip, waist, sh, neck = -17, -27, -38, -40
    step = {'idle': 0, 'walk1': 6, 'walk2': -6, 'attack': 3}.get(pose, 0)
    out = []
    lf = legs or [((-4, hip), (-5 - step * 0.6, -8), (-7 - step, 0)), ((4, hip), (5 + step * 0.6, -8), (7 + step, 0))]
    for a, k, b in lf:
        out.append(pline([a, k, b], WHITE, 2.0))
    out.append(poly([(-7, hip), (7, hip), (0, waist)], fill, WHITE, 1.4))
    out.append(poly([(-9, sh), (9, sh), (0, waist)], accent or fill, WHITE, 1.4))
    am = arms or [((-8, sh + 1), (-12, sh + 9), (-11, sh + 17)), ((8, sh + 1), (12, sh + 9), (11, sh + 17))]
    hands = []
    for a, e, h in am:
        out.append(pline([a, e, h], WHITE, 1.8))
        hands.append((h[0] * s, h[1] * s))
    out.append(line((0, sh), (0, neck), WHITE, 2))
    out.append(circle((0, neck - head_r), head_r, fill, WHITE, 1.4))
    return group(''.join(out), s=s), hands


def head_top(s=FIGURE, head_r=5.2):
    """The y of the top of a figure's head."""
    return (-40 - 2 * head_r) * s


def shadow(r=11):
    return f'<ellipse cx="0" cy="0" rx="{f(r)}" ry="{f(r * 0.38)}" fill="{GERU_DD}" opacity="0.55"/>'


def dancers(cx, cy, rx, ry, n=10, fill=WHITE, s=0.32):
    """The tarpa dance: figures in a ring, the most loved Warli motif."""
    pts_ = [(cx + rx * math.cos(math.radians(360 * k / n + 8)), cy + ry * math.sin(math.radians(360 * k / n + 8)))
            for k in range(n)]
    out = [ellipse((cx, cy - 9), rx, ry, 'none', WHITE, 0.8)]
    for k in sorted(range(n), key=lambda k: pts_[k][1]):
        body, _ = figure('walk1' if k % 2 else 'walk2', fill, None, s=s)
        out.append(group(body, *pts_[k]))
    return ''.join(out)
