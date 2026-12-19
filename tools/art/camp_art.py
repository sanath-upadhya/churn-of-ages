"""Draws the Churn of Ages camp art (buildings, Vasuki, states) as SVG.

All camp sprites use the game's isometric grid: one tile is a 56 x 28 px diamond,
grid x runs down-right, grid y runs down-left, z lifts straight up in pixels.
"""
import math

TW, TH = 56, 28
INK = '#1a1410'
CREAM = '#f3e7cf'
CONCH = '#fbf4e2'
RED = '#b3261e'
RED_D = '#8a1d17'
OCHRE = '#d99a2b'
OCHRE_D = '#b07a1c'
INDIGO = '#2b3a67'
INDIGO_D = '#1f2a4b'
GREEN = '#5d8a3c'
GREEN_D = '#3f6b2a'
LEAF = '#86ad54'
EARTH = '#a8743a'
EARTH_D = '#7f5328'
SAND = '#e8d2a2'
MILK = '#e4ebf0'
TEAL = '#2f6461'
TEAL_D = '#22494a'
GOLD = '#e6b53c'


def P(gx, gy, z=0.0):
    return ((gx - gy) * TW / 2, (gx + gy) * TH / 2 - z)


def f(v):
    return f'{v:.1f}'.rstrip('0').rstrip('.')


def pts(points):
    return ' '.join(f'{f(x)},{f(y)}' for x, y in points)


def poly(points, fill, stroke=INK, sw=2, extra=''):
    return (f'<polygon points="{pts(points)}" fill="{fill}" stroke="{stroke}" '
            f'stroke-width="{sw}" stroke-linejoin="round" {extra}/>')


def line(a, b, stroke=INK, sw=2, extra=''):
    return (f'<line x1="{f(a[0])}" y1="{f(a[1])}" x2="{f(b[0])}" y2="{f(b[1])}" '
            f'stroke="{stroke}" stroke-width="{sw}" stroke-linecap="round" {extra}/>')


def pline(points, stroke=INK, sw=2, fill='none', extra=''):
    return (f'<polyline points="{pts(points)}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" '
            f'stroke-linecap="round" stroke-linejoin="round" {extra}/>')


def circle(c, r, fill, stroke=INK, sw=1.5, extra=''):
    return f'<circle cx="{f(c[0])}" cy="{f(c[1])}" r="{f(r)}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" {extra}/>'


def ellipse(c, rx, ry, fill, stroke=INK, sw=1.5, extra=''):
    return (f'<ellipse cx="{f(c[0])}" cy="{f(c[1])}" rx="{f(rx)}" ry="{f(ry)}" fill="{fill}" '
            f'stroke="{stroke}" stroke-width="{sw}" {extra}/>')


def path(d, fill='none', stroke=INK, sw=2, extra=''):
    return (f'<path d="{d}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" '
            f'stroke-linecap="round" stroke-linejoin="round" {extra}/>')


def text(c, s, size, fill=INDIGO, weight=700, extra=''):
    return (f'<text x="{f(c[0])}" y="{f(c[1])}" font-size="{size}" font-weight="{weight}" fill="{fill}" '
            f'text-anchor="middle" dominant-baseline="central" font-family="Mukta, system-ui, sans-serif" {extra}>{s}</text>')


def add(p, q, k=1.0):
    return (p[0] + q[0] * k, p[1] + q[1] * k)


def lerp(a, b, t):
    return (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)


class Box:
    """A box on footprint (x, y, w, h) from z0 to z1, with face-local helpers."""

    def __init__(self, x, y, w, h, z0, z1):
        self.x, self.y, self.w, self.h, self.z0, self.z1 = x, y, w, h, z0, z1

    def L(self, u, v):  # left face (gy = y + h), u along gx, v = height
        return P(self.x + u, self.y + self.h, v)

    def R(self, u, v):  # right face (gx = x + w), u from front corner back along -gy
        return P(self.x + self.w, self.y + self.h - u, v)

    def T(self, u, v, dz=0):
        return P(self.x + u, self.y + v, self.z1 + dz)

    def draw(self, top, left, right, sw=2, top_face=True):
        x, y, w, h, a, b = self.x, self.y, self.w, self.h, self.z0, self.z1
        out = [
            poly([P(x, y + h, a), P(x + w, y + h, a), P(x + w, y + h, b), P(x, y + h, b)], left, sw=sw),
            poly([P(x + w, y + h, a), P(x + w, y, a), P(x + w, y, b), P(x + w, y + h, b)], right, sw=sw),
        ]
        if top_face:
            out.append(poly([P(x, y, b), P(x + w, y, b), P(x + w, y + h, b), P(x, y + h, b)], top, sw=sw))
        return ''.join(out)

    def teeth(self, face, v0, v1, per_tile, c1, c2=None, sw=1):
        """A Pattachitra 'temple tooth' frieze of triangles along a face between heights v0..v1."""
        fn = self.L if face == 'L' else self.R
        length = self.w if face == 'L' else self.h
        n = max(2, round(length * per_tile))
        out = []
        for i in range(n):
            a, b = i / n * length, (i + 1) / n * length
            out.append(poly([fn(a, v0), fn(b, v0), fn((a + b) / 2, v1)], c1, sw=sw))
        return ''.join(out)

    def dots(self, face, v, per_tile, color, r=1.6, margin=0.12):
        fn = self.L if face == 'L' else self.R
        length = self.w if face == 'L' else self.h
        n = max(2, round(length * per_tile))
        return ''.join(circle(fn(margin + (length - 2 * margin) * (i + 0.5) / n, v), r, color, sw=0.8) for i in range(n))

    def band(self, face, v0, v1, color, sw=1.2):
        fn = self.L if face == 'L' else self.R
        length = self.w if face == 'L' else self.h
        return poly([fn(0, v0), fn(length, v0), fn(length, v1), fn(0, v1)], color, sw=sw)


def tube(center, widths, fill, band=None, band_every=3, dots=None, outline=INK):
    """Filled tube along a centerline of screen points, with per-point half widths."""
    n = len(center)
    left, right = [], []
    for i in range(n):
        a = center[max(0, i - 1)]
        b = center[min(n - 1, i + 1)]
        dx, dy = b[0] - a[0], b[1] - a[1]
        d = math.hypot(dx, dy) or 1
        nx, ny = -dy / d, dx / d
        w = widths[i]
        left.append((center[i][0] + nx * w, center[i][1] + ny * w))
        right.append((center[i][0] - nx * w, center[i][1] - ny * w))
    out = [poly(left + right[::-1], fill, stroke=outline, sw=2)]
    if band:
        for i in range(band_every, n - 2, band_every):
            j = min(n - 1, i + 1)
            # A chevron pointing toward the tail end.
            mid = lerp(center[i], center[j], 0.9)
            out.append(pline([lerp(center[i], left[i], 0.85), mid, lerp(center[i], right[i], 0.85)],
                             stroke=band, sw=max(1.0, widths[i] * 0.3)))
            if dots:
                k = i + band_every // 2 + 1
                if k < n - 1 and widths[k] > 3:
                    out.append(circle(center[k], max(0.8, widths[k] * 0.22), dots, sw=0))
    return ''.join(out)


def svg(body, vb, scale=2.0, cls='sprite', label=''):
    x, y, w, h = vb
    return (f'<svg class="{cls}" viewBox="{f(x)} {f(y)} {f(w)} {f(h)}" width="{f(w * scale)}" height="{f(h * scale)}" '
            f'role="img" aria-label="{label}" xmlns="http://www.w3.org/2000/svg">{body}</svg>')


def ground(w, h, pad=0.0, fill=SAND):
    """A faint tile grid under a sprite, so its footprint is visible."""
    out = [poly([P(-pad, -pad), P(w + pad, -pad), P(w + pad, h + pad), P(-pad, h + pad)], fill, stroke='#d8bc84', sw=1)]
    for i in range(1, w):
        out.append(line(P(i, -pad), P(i, h + pad), '#d8bc84', 1))
    for j in range(1, h):
        out.append(line(P(-pad, j), P(w + pad, j), '#d8bc84', 1))
    return ''.join(out)


def vb_for(w, h, top, pad=10):
    return (-h * TW / 2 - pad, -top, (w + h) * TW / 2 + 2 * pad, top + (w + h) * TH / 2 + pad)


# ---------------------------------------------------------------- Sabha (4 x 4)

def sabha(flag=0):
    out = []
    plinth = Box(0.15, 0.15, 3.7, 3.7, 0, 12)
    out.append(plinth.draw('#ead6a6', '#c9a46a', '#a9854f'))
    for face in 'LR':
        out.append(plinth.teeth(face, 2.5, 9.5, 3, RED))
        out.append(plinth.dots(face, 11, 3, CONCH, r=1.1))
    # Steps up to the door on the front-left face.
    for i, z in enumerate((0, 4, 8)):
        s = Box(1.7, 3.85, 0.6, 0.36 - i * 0.12, z, z + 4)
        out.append(s.draw('#ead6a6', '#c9a46a', '#a9854f', sw=1.5))
    hall = Box(0.7, 0.7, 2.6, 2.6, 12, 44)
    out.append(hall.draw(OCHRE, RED, RED_D))
    for face in 'LR':
        fn = hall.L if face == 'L' else hall.R
        for u in (0.18, 0.62, 1.86, 2.3):
            out.append(poly([fn(u, 13), fn(u + 0.13, 13), fn(u + 0.13, 37), fn(u, 37)], CONCH, sw=1.2))
            out.append(poly([fn(u - 0.04, 35), fn(u + 0.17, 35), fn(u + 0.17, 38), fn(u - 0.04, 38)], OCHRE, sw=1))
        out.append(hall.band(face, 38, 44, CONCH))
        out.append(hall.dots(face, 41, 4, RED, r=1.3))
    # Doorway: a pointed arch on the front-left face, framed in ochre.
    L = hall.L
    out.append(poly([L(1.0, 12), L(1.6, 12), L(1.6, 29), L(1.3, 35), L(1.0, 29)], OCHRE, sw=1.5))
    out.append(poly([L(1.08, 12), L(1.52, 12), L(1.52, 28), L(1.3, 32.5), L(1.08, 28)], INDIGO_D, sw=1.2))
    # Window on the right face: a lotus rosette.
    rc = hall.R(1.3, 26)
    for k in range(8):
        a = k * math.pi / 4
        out.append(ellipse(add(rc, (math.cos(a) * 4.5, math.sin(a) * 4.5)), 2.6, 2.6, CONCH, sw=0.8))
    out.append(circle(rc, 2.6, OCHRE, sw=1))
    # Spire: an Odisha-style curved tower, drawn as two lit faces meeting at a front ridge.
    c = P(2, 2, 44)
    H = 72
    def hw(t):
        return 40 * math.sqrt(max(0.0, 1 - 0.72 * t ** 2.3))
    ts = [i / 16 for i in range(17)]
    leftE = [(c[0] - hw(t), c[1] - H * t) for t in ts]
    rightE = [(c[0] + hw(t), c[1] - H * t) for t in ts]
    ridge = [(c[0], c[1] + hw(t) / 2 - H * t) for t in ts]
    out.append(poly(leftE + ridge[::-1], CONCH, sw=2))
    out.append(poly(rightE + ridge[::-1], '#dcc69c', sw=2))
    for i, t in enumerate([k / 8 for k in range(1, 8)]):
        col = RED if i % 2 == 0 else OCHRE
        a, r_, b = (c[0] - hw(t), c[1] - H * t), (c[0], c[1] + hw(t) / 2 - H * t), (c[0] + hw(t), c[1] - H * t)
        out.append(pline([a, r_, b], INK, 3.2))
        out.append(pline([a, r_, b], col, 1.6))
    # Vertical pagas (ribs) on each face.
    for frac in (0.5,):
        lp = [lerp(leftE[i], ridge[i], frac) for i in range(17)]
        rp = [lerp(rightE[i], ridge[i], frac) for i in range(17)]
        out.append(pline(lp, INK, 1.2))
        out.append(pline(rp, INK, 1.2))
    top = ridge[-1]
    tw = hw(1)
    # Amalaka: the ribbed crowning disc.
    ac = (c[0], c[1] - H - 1)
    ar = tw + 1
    out.append(f'<path d="M{f(ac[0] - ar)},{f(ac[1])} L{f(ac[0] - ar)},{f(ac[1] - 5)} '
               f'A{f(ar)},{f(ar / 2)} 0 0 1 {f(ac[0] + ar)},{f(ac[1] - 5)} L{f(ac[0] + ar)},{f(ac[1])} '
               f'A{f(ar)},{f(ar / 2)} 0 0 1 {f(ac[0] - ar)},{f(ac[1])} Z" fill="{OCHRE}" stroke="{INK}" stroke-width="2"/>')
    for k in range(-4, 5):
        x = ac[0] + k * ar / 4.6
        dy = ar / 2 * math.sqrt(max(0, 1 - (k / 4.6) ** 2))
        out.append(line((x, ac[1] - 5 + dy * 0.55), (x, ac[1] + dy - 1), INK, 1))
    out.append(ellipse((ac[0], ac[1] - 5), ar, ar / 2 * 0.55, '#eab54a', sw=1.6))
    # Kalasha (pot finial).
    kc = (ac[0], ac[1] - 12)
    out.append(path(f'M{f(kc[0] - 6)},{f(kc[1] + 6)} Q{f(kc[0] - 9)},{f(kc[1] - 3)} {f(kc[0] - 2)},{f(kc[1] - 5)} '
                    f'L{f(kc[0] + 2)},{f(kc[1] - 5)} Q{f(kc[0] + 9)},{f(kc[1] - 3)} {f(kc[0] + 6)},{f(kc[1] + 6)} Z', GOLD, sw=1.6))
    out.append(circle((kc[0], kc[1] - 7), 2.4, GOLD, sw=1.2))
    # Flag on a pole. Three frames for a gentle wave.
    pole_top = (kc[0], kc[1] - 34)
    out.append(line((kc[0], kc[1] - 8), pole_top, INK, 2.4))
    px, py = pole_top
    flags = [
        f'M{px},{py} C{px + 10},{py - 3} {px + 18},{py + 3} {px + 28},{py + 1} L{px + 22},{py + 7} L{px + 28},{py + 13} C{px + 18},{py + 15} {px + 10},{py + 9} {px},{py + 12} Z',
        f'M{px},{py} C{px + 10},{py + 3} {px + 18},{py - 3} {px + 28},{py + 2} L{px + 21},{py + 7} L{px + 28},{py + 12} C{px + 18},{py + 9} {px + 10},{py + 15} {px},{py + 12} Z',
        f'M{px},{py} C{px + 12},{py} {px + 20},{py + 1} {px + 27},{py + 4} L{px + 21},{py + 8} L{px + 26},{py + 14} C{px + 18},{py + 12} {px + 10},{py + 12} {px},{py + 12} Z',
    ]
    out.append(path(flags[flag], RED, sw=1.6))
    out.append(path(f'M{px + 2},{py + 6} L{px + 18},{py + 6.5}', 'none', OCHRE, 2))
    return ''.join(out)


# ---------------------------------------------------------------- Fields (2 x 2)

def plant(p, stage, flip=1):
    x, y = p
    if stage == 0:
        return circle((x - 2, y), 1.1, GOLD, sw=0.6) + circle((x + 2, y + 0.5), 1.1, GOLD, sw=0.6)
    if stage == 1:
        d = f'M{f(x)},{f(y)} L{f(x)},{f(y - 4)} M{f(x)},{f(y - 3)} Q{f(x - 4)},{f(y - 6)} {f(x - 5)},{f(y - 3)} M{f(x)},{f(y - 3)} Q{f(x + 4)},{f(y - 6)} {f(x + 5)},{f(y - 3)}'
        return path(d, 'none', INK, 2.8) + path(d, 'none', LEAF, 1.4)
    if stage == 2:
        d = (f'M{f(x)},{f(y)} Q{f(x - 1)},{f(y - 6)} {f(x - 5)},{f(y - 11)} M{f(x)},{f(y)} L{f(x + 0.5)},{f(y - 12)} '
             f'M{f(x)},{f(y)} Q{f(x + 1)},{f(y - 6)} {f(x + 5)},{f(y - 10)}')
        return path(d, 'none', INK, 3.4) + path(d, 'none', GREEN, 1.8)
    # Ripe paddy: a golden clump with one drooping grain head.
    s = flip
    d = (f'M{f(x)},{f(y)} Q{f(x - 1 * s)},{f(y - 7)} {f(x - 5 * s)},{f(y - 11)} M{f(x)},{f(y)} Q{f(x + 0.5 * s)},{f(y - 8)} {f(x + 1.5 * s)},{f(y - 13)} '
         f'M{f(x)},{f(y)} Q{f(x + 2 * s)},{f(y - 5)} {f(x + 5 * s)},{f(y - 8)}')
    out = path(d, 'none', INK, 3.2) + path(d, 'none', '#a8a944', 1.6)
    head = f'M{f(x + 1.5 * s)},{f(y - 13)} Q{f(x + 5 * s)},{f(y - 13.5)} {f(x + 5.5 * s)},{f(y - 9.5)}'
    out += path(head, 'none', INK, 3.6) + path(head, 'none', GOLD, 2.1)
    return out


def fields(stage=3):
    out = []
    bund = Box(0.06, 0.06, 1.88, 1.88, 0, 5)
    out.append(bund.draw(EARTH, '#8a5a2b', '#6b4220'))
    for face in 'LR':
        out.append(bund.dots(face, 2.5, 5, CREAM, r=1))
    inner = [bund.T(0.18, 0.18), bund.T(1.7, 0.18), bund.T(1.7, 1.7), bund.T(0.18, 1.7)]
    soil = '#6f4523' if stage < 3 else '#86642c'
    out.append(poly(inner, soil, sw=1.5))
    rim = []
    for (a, b) in ((0, 1), (1, 2), (2, 3), (3, 0)):
        for i in range(6):
            rim.append(lerp(lerp(inner[a], inner[b], (i + 0.5) / 6), bund.T(0.94, 0.94), -0.075))
    out.extend(circle(p, 1.1, CREAM, sw=0.6) for p in rim)
    rows = [0.4 + i * 0.27 for i in range(5)]
    for v in rows:
        out.append(line(bund.T(0.28, v + 0.04), bund.T(1.6, v + 0.04), '#4e2f15', 2))
    plants = []
    for r, v in enumerate(rows):
        for c, u in enumerate([0.4 + i * 0.27 for i in range(5)]):
            plants.append((bund.T(u, v), 1 if (r + c) % 2 else -1))
    plants.sort(key=lambda p: p[0][1])
    out.extend(plant(p, stage, fl) for p, fl in plants)
    return ''.join(out)


# ---------------------------------------------------------------- Timber yard (2 x 2)

def tree(base, h=30, r=21, bloom=True):
    x, y = base
    out = [poly([(x - 3.5, y), (x + 3.5, y), (x + 2.5, y - h), (x - 2.5, y - h)], EARTH_D, sw=1.6)]
    out.append(line((x, y - h * 0.55), (x - 9, y - h - 3), INK, 3.6))
    out.append(line((x, y - h * 0.55), (x - 9, y - h - 3), EARTH_D, 1.8))
    cx, cy = x, y - h - r * 0.55
    n = 10
    d = ''
    for k in range(n + 1):
        a = -math.pi / 2 + k * 2 * math.pi / n
        px, py = cx + math.cos(a) * r, cy + math.sin(a) * r * 0.9
        if k == 0:
            d += f'M{f(px)},{f(py)} '
        else:
            d += f'A{f(r * 0.34)},{f(r * 0.34)} 0 0 1 {f(px)},{f(py)} '
    out.append(path(d + 'Z', GREEN, INK, 2))
    for i, (dx, dy, rot) in enumerate([(-9, -6, -30), (0, -11, 10), (9, -4, 40), (-5, 5, -60), (6, 6, 70), (0, -1, 0), (-13, 3, -80), (13, -10, 20)]):
        out.append(f'<ellipse cx="{f(cx + dx)}" cy="{f(cy + dy)}" rx="4.2" ry="1.9" fill="{GREEN_D}" stroke="{INK}" stroke-width="0.8" transform="rotate({rot} {f(cx + dx)} {f(cy + dy)})"/>')
    if bloom:
        for dx, dy in ((-4, -4), (5, 1), (-10, -12), (10, -13), (1, 9)):
            out.append(circle((cx + dx, cy + dy), 1.7, RED, sw=0.6))
    return ''.join(out)


def log(a, b, r):
    ax, ay = a
    bx, by = b
    dx, dy = bx - ax, by - ay
    d = math.hypot(dx, dy)
    nx, ny = -dy / d * r, dx / d * r
    out = [poly([(ax + nx, ay + ny), (bx + nx, by + ny), (bx - nx, by - ny), (ax - nx, ay - ny)], '#8b5a2b', sw=1.6)]
    out.append(line(lerp((ax + nx * 0.3, ay + ny * 0.3), (bx + nx * 0.3, by + ny * 0.3), 0.15),
                    lerp((ax + nx * 0.3, ay + ny * 0.3), (bx + nx * 0.3, by + ny * 0.3), 0.7), '#5e3a1a', 1))
    out.append(circle(b, r, '#e9c98c', sw=1.6))
    out.append(circle(b, r * 0.58, 'none', stroke=OCHRE_D, sw=0.9))
    out.append(circle(b, r * 0.22, OCHRE_D, sw=0))
    return ''.join(out)


def timber_yard():
    out = []
    pad = Box(0.08, 0.08, 1.84, 1.84, 0, 3)
    out.append(pad.draw('#cfa86a', '#a37a42', '#86622f'))
    for face in 'LR':
        out.append(pad.dots(face, 1.5, 5, CREAM, r=0.9))
    # Sawdust flecks.
    for u, v in ((0.4, 1.2), (0.6, 1.5), (1.3, 0.4), (1.6, 0.7), (0.9, 0.9)):
        out.append(circle(pad.T(u, v), 0.9, '#f0dcaa', sw=0))
    out.append(tree(pad.T(0.45, 0.42)))
    # Chopping stump with an axe.
    s = pad.T(1.45, 0.45)
    out.append(path(f'M{f(s[0] - 7)},{f(s[1] - 8)} L{f(s[0] - 7)},{f(s[1])} A7,3.5 0 0 0 {f(s[0] + 7)},{f(s[1])} L{f(s[0] + 7)},{f(s[1] - 8)}', '#8b5a2b', sw=1.6))
    out.append(ellipse((s[0], s[1] - 8), 7, 3.5, '#e9c98c', sw=1.6))
    out.append(line((s[0] + 1, s[1] - 9), (s[0] + 9, s[1] - 22), INK, 3.6))
    out.append(line((s[0] + 1, s[1] - 9), (s[0] + 9, s[1] - 22), OCHRE, 1.8))
    out.append(poly([(s[0] - 1, s[1] - 12), (s[0] + 4, s[1] - 7), (s[0] + 0, s[1] - 4), (s[0] - 6, s[1] - 9)], '#c9ced3', sw=1.2))
    # Log stack, back row first.
    base = 3
    r = 5.5
    for gy in (1.0, 1.25, 1.5):
        out.append(log(P(0.55, gy, base + r), P(1.6, gy, base + r), r))
    for gy in (1.12, 1.38):
        out.append(log(P(0.6, gy, base + r * 2.7), P(1.62, gy, base + r * 2.7), r))
    out.append(log(P(0.65, 1.25, base + r * 4.4), P(1.64, 1.25, base + r * 4.4), r))
    return ''.join(out)


# ---------------------------------------------------------------- Barracks (3 x 3)

def barracks(pennant_frame=0):
    """The barracks, with its pennant at frame `pennant_frame` of PENNANT_FRAMES."""
    out = []
    wall = Box(0.14, 0.14, 2.72, 2.72, 0, 30)
    out.append(wall.draw(INDIGO, INDIGO, INDIGO_D, top_face=False))
    for face in 'LR':
        out.append(wall.band(face, 0, 6, RED))
        out.append(wall.dots(face, 3, 7, CONCH, r=1.1))
        out.append(wall.band(face, 23, 30, RED))
        out.append(wall.teeth(face, 23, 29, 5, OCHRE))
    L, R = wall.L, wall.R
    # Door with an ochre frame.
    out.append(poly([L(1.06, 6), L(1.66, 6), L(1.66, 18), L(1.36, 22), L(1.06, 18)], OCHRE, sw=1.5))
    out.append(poly([L(1.13, 6), L(1.59, 6), L(1.59, 17), L(1.36, 20), L(1.13, 17)], INK, sw=1))
    # Crossed spears and a round shield on the right face.
    sc = R(1.36, 14.5)
    for dx in (-1, 1):
        a, b = (sc[0] - 11 * dx, sc[1] + 9), (sc[0] + 11 * dx, sc[1] - 12)
        out.append(line(a, b, INK, 3))
        out.append(line(a, b, OCHRE, 1.4))
        tip = (b[0] + 3 * dx, b[1] - 3)
        out.append(poly([b, (b[0] + 1 * dx, b[1] - 6), tip], '#c9ced3', sw=1))
    out.append(circle(sc, 7.5, RED, sw=1.8))
    out.append(circle(sc, 5.2, 'none', stroke=OCHRE, sw=0.9))
    out.append(circle(sc, 2, GOLD, sw=1))
    # Hip roof of red tiles.
    z, zr = 30, 54
    Et, Er, Eb, El = P(0, 0, z), P(3, 0, z), P(3, 3, z), P(0, 3, z)
    R1, R2 = P(0.85, 1.5, zr), P(2.15, 1.5, zr)
    out.append(poly([Et, Er, R2, R1], '#9e221b', sw=2))
    out.append(poly([Et, El, R1], '#c43a2a', sw=2))
    out.append(poly([Eb, Er, R2], RED_D, sw=2))
    out.append(poly([El, Eb, R2, R1], RED, sw=2))
    # Tile rows on the front slope and right hip.
    for t in (0.25, 0.5, 0.75):
        out.append(line(lerp(El, R1, t), lerp(Eb, R2, t), INK, 1.1))
        out.append(line(lerp(Eb, R2, t), lerp(Er, R2, t), INK, 1.1))
    for t in (0.125, 0.375, 0.625, 0.875):
        a, b = lerp(El, R1, t), lerp(Eb, R2, t)
        for k in range(1, 9):
            out.append(circle(lerp(a, b, k / 9), 0.9, OCHRE, sw=0))
    out.append(line(R1, R2, INK, 4.5))
    out.append(line(R1, R2, OCHRE, 2.2))
    out.append(pline([El, Eb, Er], INK, 2.6))
    # Pennant on the ridge.
    out.append(line(R2, (R2[0], R2[1] - 24), INK, 2.4))
    out.append(pennant(R2[0], R2[1] - 24, pennant_frame))
    return ''.join(out)


PENNANT_FRAMES = 4


def pennant(px, py, frame=0):
    """The barracks' indigo pennant hoisted at (px, py), fluttering: frame 0..3 of a wave that runs
    from the pole to the tip. Hoist, length and colours match the approved still pennant."""
    phase = frame * 2 * math.pi / PENNANT_FRAMES
    length = 20.0 * (1 - 0.06 * (1 + math.cos(phase)) / 2)   # pulls in a little as it ripples
    hoist = 11.0
    n = 16
    wave = 15.0

    def centre(x):
        amp = 0.3 + 3.4 * (x / length)
        return py + hoist / 2 + amp * math.sin(2 * math.pi * x / wave - phase)

    def half(x):
        return (hoist / 2) * (1 - x / length) + 0.25

    xs = [length * k / n for k in range(n + 1)]
    cloth = [(px + x, centre(x) - half(x)) for x in xs] + [(px + x, centre(x) + half(x)) for x in reversed(xs)]
    out = [poly(cloth, INDIGO, sw=1.5)]
    # A darker fold where the cloth turns away, so the ripple reads at map size.
    for a, b in zip(xs, xs[1:]):
        m = (a + b) / 2
        if math.cos(2 * math.pi * m / wave - phase) < -0.55 and m < length - 3:
            out.append(line((px + m, centre(m) - half(m) + 1.2), (px + m, centre(m) + half(m) - 1.2), INDIGO_D, 2.2))
    out.append(circle((px + 6, centre(6)), 1.8, GOLD, sw=0.6))
    return ''.join(out)


# ---------------------------------------------------------------- Wall (1 x 1 segments)

def wall_segment(x, y, run='x'):
    """One wall tile. run='x' joins neighbours along grid x, 'y' along grid y, 'c' is a corner post."""
    out = []
    if run == 'x':
        b = Box(x, y + 0.22, 1, 0.56, 0, 16)
        out.append(wall_piece(b, run))
        for k in range(3):
            m = Box(x + 0.06 + k * 0.33, y + 0.56, 0.2, 0.2, 16, 21)
            out.append(m.draw('#d9a66a', '#a8763a', '#86592a', sw=1.4))
    elif run == 'y':
        b = Box(x + 0.22, y, 0.56, 1, 0, 16)
        out.append(wall_piece(b, run))
        for k in range(3):
            m = Box(x + 0.56, y + 0.06 + k * 0.33, 0.2, 0.2, 16, 21)
            out.append(m.draw('#d9a66a', '#a8763a', '#86592a', sw=1.4))
    else:
        b = Box(x + 0.12, y + 0.12, 0.76, 0.76, 0, 24)
        out.append(wall_piece(b, run))
        cap = Box(x + 0.06, y + 0.06, 0.88, 0.88, 24, 28)
        out.append(cap.draw(OCHRE, OCHRE, OCHRE_D, sw=1.6))
        out.append(cap.dots('L', 26, 4, RED, r=1))
        out.append(cap.dots('R', 26, 4, RED, r=1))
    return ''.join(out)


def wall_piece(b, run):
    out = [b.draw('#c8935a', '#9c6b2f', '#7c5323')]
    for face in 'LR':
        fn = b.L if face == 'L' else b.R
        length = b.w if face == 'L' else b.h
        out.append(line(fn(0, 8), fn(length, 8), INK, 0.9))
        n = max(1, round(length * 3))
        for k in range(n):
            u = (k + 0.5) / n * length
            v0, v1 = (0, 8) if k % 2 == 0 else (8, 16)
            out.append(line(fn(u, v0), fn(u, v1), INK, 0.9))
        out.append(b.teeth(face, 9.5, 14.5, 4, CREAM, sw=0.8))
    return ''.join(out)


def walls():
    order = [(0, 0, 'x'), (1, 0, 'x'), (2, 0, 'c'), (2, 1, 'y')]
    order.sort(key=lambda p: p[0] + p[1])
    return ''.join(wall_segment(x, y, r) for x, y, r in order)


# ---------------------------------------------------------------- Vasuki pieces

def tail_centerline(phase, start, end, n=26, lift=0.0):
    """Tail lying along gx from start to end gx at gy=gy0, z rises in a travelling wave."""
    (gx0, gy0, z0), (gx1, gy1, z1) = start, end
    out = []
    for i in range(n):
        t = i / (n - 1)
        env = t ** 1.4
        z = z0 + (z1 - z0) * t + lift * env * math.sin(phase + t * 5.2)
        gy = gy0 + (gy1 - gy0) * t + 0.12 * env * math.sin(phase * 0.7 + t * 3.0)
        out.append(P(gx0 + (gx1 - gx0) * t, gy, z))
    return out


PHASES = [None, 0.0, 2.1, 4.2]


def rope_post(workers=0, capacity=6, phase=None):
    out = []
    deck = Box(0.06, 0.06, 2.88, 1.88, 0, 6)
    out.append(deck.draw('#c98f3d', '#9a6a2a', '#7a5220'))
    for k in range(1, 9):
        u = k * 2.88 / 9
        out.append(line(deck.T(u, 0.0), deck.T(u, 1.88), '#8a5e22', 1))
    for face in 'LR':
        out.append(deck.teeth(face, 0.8, 5.2, 4, RED, sw=0.8))
    # Worker count: a lotus plaque on a tall pole at the back-left corner, above everything else.
    pole_base = deck.T(0.3, 0.3)
    top_y = pole_base[1] - 52
    out.append(line(pole_base, (pole_base[0], top_y), INK, 4.2))
    out.append(line(pole_base, (pole_base[0], top_y), OCHRE, 2.2))
    for k in range(3):
        y = pole_base[1] - 8 - k * 9
        out.append(line((pole_base[0], y), (pole_base[0], y - 3), RED, 2.2))
    bc = (pole_base[0], top_y - 12)
    for k in range(10):
        a = k * 2 * math.pi / 10
        pc = add(bc, (math.cos(a) * 14, math.sin(a) * 14))
        out.append(f'<ellipse cx="{f(pc[0])}" cy="{f(pc[1])}" rx="5" ry="2.8" fill="{RED}" stroke="{INK}" stroke-width="1" transform="rotate({f(math.degrees(a))} {f(pc[0])} {f(pc[1])})"/>')
    if workers is None:
        # Blank plaque: the game writes the live worker count and slot dots over it.
        out.append(circle(bc, 12.5, CONCH, sw=2))
        out.append(circle(bc, 10, 'none', sw=0.9))
        capacity = 0
    else:
        active = workers > 0
        out.append(circle(bc, 12.5, CONCH if active else '#e6dcc6', sw=2))
        out.append(circle(bc, 10, 'none', sw=0.9))
        out.append(text((bc[0], bc[1] + 0.5), str(workers), 15, INDIGO if active else '#8c8270', 800))
    for i in range(capacity):
        p = (bc[0] - (capacity - 1) * 3.4 + i * 6.8, bc[1] + 21)
        out.append(circle(p, 2.4, INDIGO if i < workers else CONCH, sw=1))
    # Roller stand: two red posts with a beam across the rope's path.
    back_post = Box(2.25, 0.42, 0.14, 0.14, 6, 33)
    front_post = Box(2.25, 1.44, 0.14, 0.14, 6, 33)
    beam = Box(2.22, 0.36, 0.2, 1.28, 30, 35)
    out.append(back_post.draw(RED, RED, RED_D, sw=1.5))
    out.append(beam.draw(OCHRE, OCHRE, OCHRE_D, sw=1.5))
    out.append(beam.dots('R', 32.5, 6, RED, r=1))
    # Vasuki's body arrives over the roller from beyond the camp edge, then runs along the deck.
    body = []
    for i in range(10):
        t = i / 9
        body.append(P(3.3 - 1.0 * t, 1.0, 22 + 19 * math.sin(t * math.pi / 2)))
    for i in range(1, 10):
        t = i / 9
        body.append(P(2.3 - 0.9 * t, 1.0 + 0.05 * t, 41 - 29 * math.sin(t * math.pi / 2)))
    tail_start = (1.35, 1.05, 12)
    if phase is None:
        tail = tail_centerline(0, tail_start, (0.15, 1.45, 11), n=18, lift=0)
    else:
        tail = tail_centerline(phase, tail_start, (0.15, 1.45, 15), n=18, lift=13)
    full = body + tail[1:]
    nb = len(body)
    widths = [6.5] * nb + [6.5 * (1 - (i / (len(tail) - 1)) ** 1.6) + 0.6 for i in range(1, len(tail))]
    out.append(tube(full, widths, TEAL, band=GOLD, band_every=3, dots=CONCH))
    tip = tail[-1]
    curl = f'M{f(tip[0])},{f(tip[1])} q-6,-1 -5,-6 q2,-3 5,-1'
    out.append(path(curl, 'none', INK, 2.6) + path(curl, 'none', TEAL, 1.2))
    out.append(front_post.draw(RED, RED, RED_D, sw=1.5))
    return ''.join(out)


def vasuki_full():
    """Vasuki raised for the churn: banners, the churn meter and the raid screen."""
    out = []
    pts_ = []
    for i in range(56):
        t = i / 55
        x = 20 + t * 300
        y = 120 + math.sin(t * math.pi * 2.2 + 0.4) * 22 * (0.4 + 0.6 * t)
        pts_.append((x, y))
    hx, hy = pts_[-1]
    # Neck rises from the body into the hood.
    for i in range(1, 14):
        t = i / 13
        pts_.append((hx + 34 * math.sin(t * math.pi / 2), hy - 58 * (1 - math.cos(t * math.pi / 2)) - 4 * t))
    n = len(pts_)
    widths = [1.2 + 12 * min(1, (i / 55) * 2.2) ** 0.9 if i < 56 else 13 for i in range(n)]
    out.append(tube(pts_, widths, TEAL, band=GOLD, band_every=3, dots=CONCH))
    out.append(pline([(p[0], p[1] + w * 0.55) for p, w in zip(pts_[20:56], widths[20:56])], CREAM, 1.4, extra='opacity="0.8"'))
    cx, cy = hx + 34, hy - 70
    out.append(f'<g transform="translate({f(cx)} {f(cy + 24)}) scale(1.75) translate({f(-cx)} {f(-cy - 24)})">')
    # Hood, seen from the front: a fan with an ochre scalloped rim and a cream spectacle mark.
    hood = (f'M{f(cx - 10)},{f(cy + 26)} C{f(cx - 34)},{f(cy + 12)} {f(cx - 34)},{f(cy - 30)} {f(cx)},{f(cy - 34)} '
            f'C{f(cx + 34)},{f(cy - 30)} {f(cx + 34)},{f(cy + 12)} {f(cx + 10)},{f(cy + 26)} Z')
    out.append(path(hood, OCHRE, INK, 2.2))
    hood_in = (f'M{f(cx - 8)},{f(cy + 22)} C{f(cx - 28)},{f(cy + 10)} {f(cx - 28)},{f(cy - 25)} {f(cx)},{f(cy - 28)} '
               f'C{f(cx + 28)},{f(cy - 25)} {f(cx + 28)},{f(cy + 10)} {f(cx + 8)},{f(cy + 22)} Z')
    out.append(path(hood_in, TEAL, INK, 1.4))
    for dx in (-1, 1):
        out.append(path(f'M{f(cx + dx * 2)},{f(cy + 4)} q{f(dx * 12)},-9 {f(dx * 11)},4 q{f(-dx * 5)},6 {f(-dx * 11)},-1', CREAM, INK, 1.2))
    for k in range(11):
        a = math.pi * (1.05 + k * 0.09)
        out.append(circle((cx + math.cos(a) * 21, cy - 2 + math.sin(a) * 22), 1.4, CONCH, sw=0.6))
    for k in range(5):
        out.append(path(f'M{f(cx - 4)},{f(cy + 14 + k * 0.0)} l4,3 l4,-3', 'none', GOLD, 1.4, extra=f'transform="translate(0 {k * -5})" opacity="{0.9 - k * 0.15:.2f}"') if k < 2 else '')
    # Head on top of the hood, facing us, with Pattachitra almond eyes.
    head = (f'M{f(cx - 13)},{f(cy - 30)} C{f(cx - 14)},{f(cy - 46)} {f(cx + 14)},{f(cy - 46)} {f(cx + 13)},{f(cy - 30)} '
            f'C{f(cx + 10)},{f(cy - 20)} {f(cx - 10)},{f(cy - 20)} {f(cx - 13)},{f(cy - 30)} Z')
    out.append(path(head, TEAL, INK, 2.2))
    for dx in (-1, 1):
        ex = cx + dx * 6.5
        eye = f'M{f(ex - 5)},{f(cy - 34)} Q{f(ex)},{f(cy - 40)} {f(ex + 5)},{f(cy - 34)} Q{f(ex)},{f(cy - 30)} {f(ex - 5)},{f(cy - 34)} Z'
        out.append(path(eye, CONCH, INK, 1.2))
        out.append(circle((ex + dx * 0.8, cy - 34.5), 1.9, INK, sw=0))
        out.append(path(f'M{f(ex + dx * 5)},{f(cy - 34)} l{f(dx * 3)},-1', 'none', INK, 1.2))
    out.append(path(f'M{f(cx - 5)},{f(cy - 25)} Q{f(cx)},{f(cy - 23)} {f(cx + 5)},{f(cy - 25)}', 'none', CREAM, 1.3))
    out.append(path(f'M{f(cx)},{f(cy - 23)} l0,7 l-3,4 M{f(cx)},{f(cy - 16)} l3,4', 'none', RED, 1.8))
    # Gem (the naga's mani) above the head.
    out.append(path(f'M{f(cx)},{f(cy - 58)} l5,6 l-5,6 l-5,-6 Z', RED, INK, 1.4))
    for k in range(5):
        a = math.pi * (1.15 + k * 0.175)
        out.append(line((cx + math.cos(a) * 9, cy - 52 + math.sin(a) * 9), (cx + math.cos(a) * 13, cy - 52 + math.sin(a) * 13), OCHRE, 1.6))
    out.append('</g>')
    return ''.join(out)


def tail_frame(phase):
    """Just the deva end of Vasuki: the tail that the rope post animates."""
    out = [ground(2, 1)]
    if phase is None:
        tail = tail_centerline(0, (2.2, 0.5, 6), (0.15, 0.6, 5), n=26, lift=0)
    else:
        tail = tail_centerline(phase, (2.2, 0.5, 6), (0.15, 0.6, 9), n=26, lift=15)
    widths = [8.5 * (1 - (i / 25) ** 1.6) + 0.6 for i in range(26)]
    out.append(tube(tail, widths, TEAL, band=GOLD, band_every=3, dots=CONCH))
    tip = tail[-1]
    curl = f'M{f(tip[0])},{f(tip[1])} q-6,-1 -5,-6 q2,-3 5,-1'
    out.append(path(curl, 'none', INK, 2.6) + path(curl, 'none', TEAL, 1.2))
    return ''.join(out)


# ---------------------------------------------------------------- Shore altar (2 x 2)

def lotus(c, s=1.0, open_=1.0):
    x, y = c
    out = []
    # Back petals, then front petals.
    for k, a in enumerate((-70, -35, 0, 35, 70)):
        rot = a * open_
        out.append(f'<path d="M{f(x)},{f(y)} q{f(-5 * s)},{f(-9 * s)} 0,{f(-17 * s)} q{f(5 * s)},{f(8 * s)} 0,{f(17 * s)} Z" '
                   f'fill="{"#e46a5e" if k % 2 else RED}" stroke="{INK}" stroke-width="1.1" transform="rotate({f(rot)} {f(x)} {f(y)})"/>')
    out.append(ellipse((x, y + 1), 9 * s, 3.4 * s, GREEN, sw=1.1))
    out.append(circle((x, y - 3 * s), 2.6 * s, GOLD, sw=1))
    return ''.join(out)


def altar(state='warded'):
    out = []
    t1 = Box(0.15, 0.15, 1.7, 1.7, 0, 8)
    out.append(t1.draw('#efe2c4', '#cdb98f', '#b09c72'))
    for face in 'LR':
        fn = t1.L if face == 'L' else t1.R
        for k in range(6):
            u = (k + 0.5) / 6 * 1.7
            p = fn(u, 1.5)
            out.append(path(f'M{f(p[0] - 4)},{f(p[1])} q4,-7 8,0', OCHRE, INK, 0.9))
    t2 = Box(0.45, 0.45, 1.1, 1.1, 8, 16)
    out.append(t2.draw('#f6ecd3', RED, RED_D))
    for face in 'LR':
        out.append(t2.dots(face, 12, 5, CONCH, r=1))
    c = P(1, 1, 16)
    if state == 'warded':
        # Back half of the ward ring, the lotus, then the dome and the front half of the ring.
        out.append(path(f'M{f(c[0] - 34)},{f(c[1])} A34,17 0 0 1 {f(c[0] + 34)},{f(c[1])}', 'none', INDIGO, 2.2, extra='stroke-dasharray="5 4"'))
        out.append(lotus((c[0], c[1] - 1)))
        dome = f'M{f(c[0] - 28)},{f(c[1])} A28,36 0 0 1 {f(c[0] + 28)},{f(c[1])} A28,14 0 0 1 {f(c[0] - 28)},{f(c[1])} Z'
        out.append(path(dome, MILK, INDIGO, 1.8, extra='fill-opacity="0.45"'))
        out.append(path(f'M{f(c[0] - 34)},{f(c[1])} A34,17 0 0 0 {f(c[0] + 34)},{f(c[1])}', 'none', INDIGO, 2.4, extra='stroke-dasharray="5 4"'))
        for dx, dy in ((-14, -22), (12, -27), (1, -34), (-20, -8), (20, -10)):
            p = (c[0] + dx, c[1] + dy)
            out.append(path(f'M{f(p[0])},{f(p[1] - 3)} L{f(p[0])},{f(p[1] + 3)} M{f(p[0] - 3)},{f(p[1])} L{f(p[0] + 3)},{f(p[1])}', 'none', OCHRE, 1.4))
    else:
        out.append(lotus((c[0], c[1] - 1), open_=1.25))
        for a0, a1 in ((190, 230), (250, 285), (305, 340)):
            r1, r2 = math.radians(a0), math.radians(a1)
            p1 = (c[0] + math.cos(r1) * 34, c[1] + math.sin(r1) * 17)
            p2 = (c[0] + math.cos(r2) * 34, c[1] + math.sin(r2) * 17)
            out.append(path(f'M{f(p1[0])},{f(p1[1])} A34,17 0 0 1 {f(p2[0])},{f(p2[1])}', 'none', INDIGO, 2.2))
        for dx, dy, rot in ((-30, 8, 20), (26, 10, -30), (-6, 15, 60)):
            p = (c[0] + dx, c[1] + dy)
            out.append(f'<polygon points="{pts([(p[0] - 5, p[1]), (p[0] + 4, p[1] - 3), (p[0] + 2, p[1] + 3)])}" fill="{MILK}" stroke="{INDIGO}" stroke-width="1.2" transform="rotate({rot} {f(p[0])} {f(p[1])})"/>')
        out.append(path(f'M{f(c[0] - 12)},{f(c[1] - 24)} l4,4 l-3,3 l5,5', 'none', OCHRE, 1.6))
        out.append(path(f'M{f(c[0] + 12)},{f(c[1] - 26)} l-3,5 l4,3 l-3,4', 'none', OCHRE, 1.6))
    return ''.join(out)


# ---------------------------------------------------------------- Under construction (any size)

def scaffold(w=2, h=2):
    out = []
    pad = Box(0.1, 0.1, w - 0.2, h - 0.2, 0, 3)
    out.append(pad.draw('#d8bc84', EARTH, EARTH_D))
    stub = Box(0.35, 0.35, w - 0.7, h - 0.7, 3, 11)
    out.append(stub.draw('#e3cfa4', '#c9a46a', '#a9854f'))
    corners = [(0.25, 0.25), (w - 0.25, 0.25), (w - 0.25, h - 0.25), (0.25, h - 0.25)]
    poles = [(P(x, y, 3), P(x, y, 34)) for x, y in corners]
    back = [0, 1, 3, 2]
    for i in back:
        a, b = poles[i]
        out.append(line(a, b, INK, 4))
        out.append(line(a, b, GOLD, 2.2))
        for k in (0.3, 0.6, 0.9):
            n = lerp(a, b, k)
            out.append(line((n[0] - 2, n[1]), (n[0] + 2, n[1]), INK, 1.2))
    for (i, j) in ((3, 2), (2, 1)):
        for zz in (16, 29):
            a = P(*corners[i], zz)
            b = P(*corners[j], zz)
            out.append(line(a, b, INK, 3.4))
            out.append(line(a, b, GOLD, 1.6))
    # A cloth banner tied between the front poles.
    a, b = P(*corners[3], 26), P(*corners[2], 26)
    m = lerp(a, b, 0.5)
    out.append(path(f'M{f(a[0])},{f(a[1])} Q{f(m[0])},{f(m[1] + 10)} {f(b[0])},{f(b[1])} L{f(b[0])},{f(b[1] + 7)} Q{f(m[0])},{f(m[1] + 17)} {f(a[0])},{f(a[1] + 7)} Z', RED, INK, 1.5))
    out.append(path(f'M{f(lerp(a, b, 0.2)[0])},{f(lerp(a, b, 0.2)[1] + 7)} Q{f(m[0])},{f(m[1] + 14)} {f(lerp(a, b, 0.8)[0])},{f(lerp(a, b, 0.8)[1] + 7)}', 'none', GOLD, 1.4, extra='stroke-dasharray="2 3"'))
    return ''.join(out)


def rope_plaque_centre():
    """Where the rope post's worker plaque sits, in sprite coordinates (the game writes the count there)."""
    x, y = Box(0.06, 0.06, 2.88, 1.88, 0, 6).T(0.3, 0.3)
    return (x, y - 52 - 12)
