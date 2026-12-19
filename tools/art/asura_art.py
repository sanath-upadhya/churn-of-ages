"""Asura camp art for Churn of Ages: the rival's buildings, in the same Pattachitra style and tile
maths as camp_art.py. Same footprints and anchors as the deva buildings, darker palette, asura
motifs (hanging fangs, horns, fire bowls). The asura rope post shows Vasuki's head, which the
asuras held in the churn.
"""
import math

from camp_art import (INK, CONCH, RED, GOLD, TEAL, TEAL_D, P, f, poly, line, pline, circle, ellipse, path,
                      text, add, lerp, Box, tube)
from characters import flame

# ---------------------------------------------------------------- asura palette
SOOT = '#2b2422'
SOOT_L = '#4a3f3b'
BASALT_T, BASALT_L, BASALT_R = '#6a5d57', '#51463f', '#3b322e'
MAROON = '#7a1f2b'
MAROON_D = '#561520'
MAROON_L = '#9c3038'
IRON = '#6c757d'
IRON_D = '#4a5259'
IRON_L = '#9aa3aa'
COPPER = '#b8692f'
COPPER_D = '#8c4a1d'
BONE = '#ecdfc2'
EMBER = '#e85a24'
VENOM = '#8fb04f'
VENOM_D = '#5c7a35'
THORN = '#4b5a32'
THORN_D = '#34401f'
ASURA_GROUND = '#dcc396'


def fangs(box, face, v_top, v_tip, per_tile, color=BONE, sw=0.9):
    """A row of hanging fangs: Box.teeth with the points turned down."""
    return box.teeth(face, v_top, v_tip, per_tile, color, sw=sw)


def horn(base, s=1, h=22, w=7, color=BONE):
    """A curved horn rising from base, bending outward (s = +1 right, -1 left)."""
    x, y = base
    d = (f'M{f(x - w / 2)},{f(y)} Q{f(x - w / 2 + s * 2)},{f(y - h * 0.7)} {f(x + s * h * 0.45)},{f(y - h)} '
         f'Q{f(x + s * 2)},{f(y - h * 0.55)} {f(x + w / 2)},{f(y)} Z')
    out = path(d, color, INK, 1.6)
    for t in (0.3, 0.55):
        a = (x - w / 2 + s * 1.2 * t * 2 + w * 0.1, y - h * t * 0.8)
        out += line(a, (a[0] + w * (1 - t) * 0.8, a[1] + 0.5), INK, 0.9)
    return out


def fire_bowl(c, s=1.0):
    x, y = c
    out = path(f'M{f(x - 9 * s)},{f(y - 6 * s)} Q{f(x)},{f(y + 6 * s)} {f(x + 9 * s)},{f(y - 6 * s)} Z', COPPER, INK, 1.5)
    out += ellipse((x, y - 6 * s), 9 * s, 2.6 * s, COPPER_D, sw=1.2)
    out += line((x, y + 0.5 * s), (x, y + 5 * s), INK, 2.6) + ellipse((x, y + 5.5 * s), 5 * s, 1.6 * s, COPPER, sw=1.2)
    out += flame((x, y - 8 * s), 1.05 * s)
    return out




def flag(px, py, frame, fill=SOOT, trim=EMBER):
    shapes = [
        f'M{px},{py} C{px + 10},{py - 3} {px + 18},{py + 3} {px + 28},{py + 1} L{px + 22},{py + 7} L{px + 28},{py + 13} C{px + 18},{py + 15} {px + 10},{py + 9} {px},{py + 12} Z',
        f'M{px},{py} C{px + 10},{py + 3} {px + 18},{py - 3} {px + 28},{py + 2} L{px + 21},{py + 7} L{px + 28},{py + 12} C{px + 18},{py + 9} {px + 10},{py + 15} {px},{py + 12} Z',
        f'M{px},{py} C{px + 12},{py} {px + 20},{py + 1} {px + 27},{py + 4} L{px + 21},{py + 8} L{px + 26},{py + 14} C{px + 18},{py + 12} {px + 10},{py + 12} {px},{py + 12} Z',
    ]
    out = path(shapes[frame], fill, INK, 1.6)
    # A bone tusk crescent on the banner, with an ember stripe at the edge.
    cx, cy = px + 10, py + 6.5 + (0.6 if frame == 1 else 0)
    out += path(f'M{f(cx - 4)},{f(cy - 3)} Q{f(cx + 1)},{f(cy + 5)} {f(cx + 5)},{f(cy - 3)} Q{f(cx + 1)},{f(cy + 2)} {f(cx - 4)},{f(cy - 3)} Z', BONE, INK, 0.8)
    out += line((px + 1.5, py + 1.5), (px + 1.5, py + 10.5), trim, 2)
    return out


# ---------------------------------------------------------------- Asura Sabha (4 x 4)

def sabha(flag_frame=0):
    out = []
    plinth = Box(0.15, 0.15, 3.7, 3.7, 0, 12)
    out.append(plinth.draw(BASALT_T, BASALT_L, BASALT_R))
    for face in 'LR':
        out.append(plinth.band(face, 8, 12, SOOT))
        out.append(fangs(plinth, face, 8, 3, 3))
        out.append(plinth.dots(face, 10, 3, EMBER, r=1.1))
    for i, z in enumerate((0, 4, 8)):
        s = Box(1.7, 3.85, 0.6, 0.36 - i * 0.12, z, z + 4)
        out.append(s.draw(BASALT_T, BASALT_L, BASALT_R, sw=1.5))
    hall = Box(0.7, 0.7, 2.6, 2.6, 12, 44)
    out.append(hall.draw(SOOT_L, MAROON, MAROON_D))
    for face in 'LR':
        fn = hall.L if face == 'L' else hall.R
        # Iron pilasters with copper caps.
        for u in (0.18, 0.62, 1.86, 2.3):
            out.append(poly([fn(u, 13), fn(u + 0.13, 13), fn(u + 0.13, 36), fn(u, 36)], IRON, sw=1.2))
            out.append(poly([fn(u - 0.04, 35), fn(u + 0.17, 35), fn(u + 0.17, 38), fn(u - 0.04, 38)], COPPER, sw=1))
            for v in (18, 24, 30):
                out.append(circle(fn(u + 0.065, v), 0.9, IRON_L, sw=0.5))
        out.append(hall.band(face, 38, 44, SOOT))
        out.append(fangs(hall, face, 38.5, 34, 4))
        out.append(hall.dots(face, 41.2, 4, EMBER, r=1.2))
    L = hall.L
    # Doorway in the mouth of a kirtimukha, the face of glory: brows, eyes, horns, fangs.
    out.append(poly([L(0.9, 12), L(1.7, 12), L(1.7, 27), L(1.3, 33), L(0.9, 27)], COPPER, sw=1.5))
    out.append(poly([L(1.0, 12), L(1.6, 12), L(1.6, 25), L(1.3, 29.5), L(1.0, 25)], INK, sw=1.2))
    for k in range(4):
        a, b = 1.02 + k * 0.145, 1.02 + (k + 1) * 0.145
        top = 25.5 + 2.6 * (1 - abs((a + b) / 2 - 1.3) / 0.3)
        out.append(poly([L(a, top), L(b, top), L((a + b) / 2, top - 3.5)], BONE, sw=0.6))
    for u in (1.12, 1.48):
        out.append(circle(L(u, 31.2), 2.7, BONE, sw=1.1))
        out.append(circle(add(L(u, 31.2), (0.8, 0)), 1.2, INK, sw=0))
    out.append(pline([L(1.0, 33), L(1.12, 34.6), L(1.24, 33.4)], INK, 1.6))
    out.append(pline([L(1.36, 33.4), L(1.48, 34.6), L(1.6, 33)], INK, 1.6))
    out.append(horn(L(0.92, 33.6), -1, 9, 3.2))
    out.append(horn(L(1.68, 33.6), 1, 9, 3.2))
    # Window on the right face: a flame-shaped opening.
    rc = hall.R(1.3, 25)
    out.append(path(f'M{f(rc[0])},{f(rc[1] - 9)} C{f(rc[0] + 5)},{f(rc[1] - 3)} {f(rc[0] + 5)},{f(rc[1] + 5)} {f(rc[0])},{f(rc[1] + 6)} '
                    f'C{f(rc[0] - 5)},{f(rc[1] + 5)} {f(rc[0] - 5)},{f(rc[1] - 3)} {f(rc[0])},{f(rc[1] - 9)} Z', COPPER, INK, 1.4))
    out.append(path(f'M{f(rc[0])},{f(rc[1] - 5)} C{f(rc[0] + 3)},{f(rc[1] - 1)} {f(rc[0] + 3)},{f(rc[1] + 3.5)} {f(rc[0])},{f(rc[1] + 4)} '
                    f'C{f(rc[0] - 3)},{f(rc[1] + 3.5)} {f(rc[0] - 3)},{f(rc[1] - 1)} {f(rc[0])},{f(rc[1] - 5)} Z', EMBER, INK, 0.9))
    # Tower: three stepped tiers of basalt and maroon, each hung with fangs.
    tiers = [Box(1.2, 1.2, 1.6, 1.6, 44, 62), Box(1.42, 1.42, 1.16, 1.16, 62, 76), Box(1.6, 1.6, 0.8, 0.8, 76, 87)]
    cols = [(BASALT_T, MAROON, MAROON_D), (BASALT_T, BASALT_L, BASALT_R), (SOOT_L, MAROON, MAROON_D)]
    for t, (a, b, c) in zip(tiers, cols):
        out.append(t.draw(a, b, c))
        h = t.z1 - t.z0
        for face in 'LR':
            out.append(t.band(face, t.z1 - 4, t.z1, SOOT, sw=1))
            out.append(fangs(t, face, t.z1 - 4, t.z1 - 4 - min(5, h * 0.3), 4 if t.w > 1 else 3, sw=0.8))
            out.append(t.dots(face, t.z0 + h * 0.4, 4 if t.w > 1 else 3, EMBER, r=1))
    # Great horns on the crown, with a fire bowl between them and the banner behind.
    top = tiers[-1]
    lbase, rbase = top.T(0.05, 0.75), top.T(0.75, 0.05)
    pole_base = top.T(0.15, 0.15)
    pole_top = (pole_base[0], pole_base[1] - 58)
    out.append(line(pole_base, pole_top, INK, 2.4))
    out.append(flag(round(pole_top[0], 2), round(pole_top[1], 2), flag_frame))
    out.append(horn(lbase, -1, 30, 8))
    out.append(horn(rbase, 1, 30, 8))
    out.append(fire_bowl(top.T(0.4, 0.4, 6), 1.0))
    return ''.join(out)


# ---------------------------------------------------------------- Fields (2 x 2): red millet

def plant(p, stage, flip=1):
    x, y = p
    if stage == 0:
        return circle((x - 2, y), 1.1, BONE, sw=0.6) + circle((x + 2, y + 0.5), 1.1, BONE, sw=0.6)
    if stage == 1:
        d = f'M{f(x)},{f(y)} L{f(x)},{f(y - 5)} M{f(x)},{f(y - 3)} L{f(x - 4)},{f(y - 6)} M{f(x)},{f(y - 3)} L{f(x + 4)},{f(y - 6)}'
        return path(d, 'none', INK, 2.8) + path(d, 'none', VENOM, 1.4)
    if stage == 2:
        d = (f'M{f(x)},{f(y)} L{f(x - 4)},{f(y - 10)} M{f(x)},{f(y)} L{f(x + 0.5)},{f(y - 13)} '
             f'M{f(x)},{f(y)} L{f(x + 4.5)},{f(y - 9)}')
        return path(d, 'none', INK, 3.4) + path(d, 'none', THORN, 1.8)
    # Ripe red millet: a tall stalk with a heavy crimson head.
    s = flip
    d = (f'M{f(x)},{f(y)} L{f(x - 4 * s)},{f(y - 8)} M{f(x)},{f(y)} L{f(x + 0.6 * s)},{f(y - 12)} '
         f'M{f(x)},{f(y)} L{f(x + 4 * s)},{f(y - 7)}')
    out = path(d, 'none', INK, 3.2) + path(d, 'none', THORN, 1.6)
    hc = (x + 0.8 * s, y - 15)
    out += ellipse(hc, 2.6, 4.2, MAROON_L, sw=1.2)
    out += circle((hc[0] - 0.8, hc[1] - 1.2), 0.7, EMBER, sw=0) + circle((hc[0] + 0.8, hc[1] + 1), 0.7, EMBER, sw=0)
    return out


def fields(stage=3):
    out = []
    bund = Box(0.06, 0.06, 1.88, 1.88, 0, 5)
    out.append(bund.draw(BASALT_T, BASALT_L, BASALT_R))
    for face in 'LR':
        out.append(bund.dots(face, 2.5, 5, EMBER, r=1))
    inner = [bund.T(0.18, 0.18), bund.T(1.7, 0.18), bund.T(1.7, 1.7), bund.T(0.18, 1.7)]
    soil = '#4a2c1a' if stage < 3 else '#5c3a1f'
    out.append(poly(inner, soil, sw=1.5))
    rows = [0.4 + i * 0.27 for i in range(5)]
    for v in rows:
        out.append(line(bund.T(0.28, v + 0.04), bund.T(1.6, v + 0.04), '#2e1a0e', 2))
    # Small bone stakes at the four corners of the plot.
    for u, v in ((0.2, 0.2), (1.68, 0.2), (1.68, 1.68), (0.2, 1.68)):
        b = bund.T(u, v)
        out.append(line(b, (b[0], b[1] - 7), INK, 3) + line(b, (b[0], b[1] - 7), BONE, 1.6))
    plants = []
    for r, v in enumerate(rows):
        for c, u in enumerate([0.4 + i * 0.27 for i in range(5)]):
            plants.append((bund.T(u, v), 1 if (r + c) % 2 else -1))
    plants.sort(key=lambda p: p[0][1])
    out.extend(plant(p, stage, fl) for p, fl in plants)
    return ''.join(out)


# ---------------------------------------------------------------- Timber yard (2 x 2): thorn tree

def thorn_tree(base, h=30, r=20):
    x, y = base
    out = [poly([(x - 3.5, y), (x + 3.5, y), (x + 2, y - h), (x - 2, y - h)], '#4a2e1a', sw=1.6)]
    out.append(line((x, y - h * 0.5), (x + 10, y - h - 4), INK, 3.6) + line((x, y - h * 0.5), (x + 10, y - h - 4), '#4a2e1a', 1.8))
    cx, cy = x, y - h - r * 0.5
    n = 14
    ptsl = []
    for k in range(n):
        a = -math.pi / 2 + k * 2 * math.pi / n
        rr = r * (1.0 if k % 2 == 0 else 0.72)
        ptsl.append((cx + math.cos(a) * rr, cy + math.sin(a) * rr * 0.85))
    out.append(poly(ptsl, THORN, sw=2))
    for dx, dy, rot in ((-8, -5, -30), (2, -10, 15), (9, -2, 50), (-4, 5, -70), (7, 6, 80), (-12, 1, -10)):
        out.append(f'<path d="M{f(cx + dx - 4)},{f(cy + dy)} L{f(cx + dx)},{f(cy + dy - 2.2)} L{f(cx + dx + 4)},{f(cy + dy)} L{f(cx + dx)},{f(cy + dy + 2.2)} Z" '
                   f'fill="{THORN_D}" stroke="{INK}" stroke-width="0.8" transform="rotate({rot} {f(cx + dx)} {f(cy + dy)})"/>')
    for dx, dy in ((-3, -3), (6, 2), (-10, -9), (11, -11)):
        out.append(circle((cx + dx, cy + dy), 1.5, EMBER, sw=0.6))
    return ''.join(out)


def dark_log(a, b, r):
    ax, ay = a
    bx, by = b
    dx, dy = bx - ax, by - ay
    d = math.hypot(dx, dy)
    nx, ny = -dy / d * r, dx / d * r
    out = [poly([(ax + nx, ay + ny), (bx + nx, by + ny), (bx - nx, by - ny), (ax - nx, ay - ny)], '#5a3620', sw=1.6)]
    out.append(line(lerp(a, b, 0.2), lerp(a, b, 0.65), '#3a2112', 1))
    out.append(circle(b, r, '#c99a62', sw=1.6))
    out.append(circle(b, r * 0.55, 'none', stroke=COPPER_D, sw=0.9))
    out.append(circle(b, r * 0.2, MAROON, sw=0))
    return ''.join(out)


def timber_yard():
    out = []
    pad = Box(0.08, 0.08, 1.84, 1.84, 0, 3)
    out.append(pad.draw('#8f7656', '#6e5a40', '#56462f'))
    for face in 'LR':
        out.append(pad.dots(face, 1.5, 5, EMBER, r=0.9))
    for u, v in ((0.4, 1.2), (0.6, 1.5), (1.3, 0.4), (1.6, 0.7), (0.9, 0.9)):
        out.append(circle(pad.T(u, v), 0.9, '#c9ad80', sw=0))
    out.append(thorn_tree(pad.T(0.45, 0.42)))
    # Chopping block with a great iron cleaver.
    s = pad.T(1.45, 0.45)
    out.append(path(f'M{f(s[0] - 7)},{f(s[1] - 8)} L{f(s[0] - 7)},{f(s[1])} A7,3.5 0 0 0 {f(s[0] + 7)},{f(s[1])} L{f(s[0] + 7)},{f(s[1] - 8)}', '#5a3620', sw=1.6))
    out.append(ellipse((s[0], s[1] - 8), 7, 3.5, '#c99a62', sw=1.6))
    out.append(line((s[0] + 2, s[1] - 9), (s[0] + 8, s[1] - 23), INK, 3.6) + line((s[0] + 2, s[1] - 9), (s[0] + 8, s[1] - 23), SOOT_L, 1.8))
    out.append(path(f'M{f(s[0] + 6)},{f(s[1] - 22)} Q{f(s[0] - 6)},{f(s[1] - 26)} {f(s[0] - 4)},{f(s[1] - 15)} L{f(s[0] + 3)},{f(s[1] - 16)} Z', IRON_L, INK, 1.2))
    base, r = 3, 5.5
    for gy in (1.0, 1.25, 1.5):
        out.append(dark_log(P(0.55, gy, base + r), P(1.6, gy, base + r), r))
    for gy in (1.12, 1.38):
        out.append(dark_log(P(0.6, gy, base + r * 2.7), P(1.62, gy, base + r * 2.7), r))
    out.append(dark_log(P(0.65, 1.25, base + r * 4.4), P(1.64, 1.25, base + r * 4.4), r))
    return ''.join(out)


# ---------------------------------------------------------------- Barracks (3 x 3)

def barracks():
    out = []
    wall = Box(0.14, 0.14, 2.72, 2.72, 0, 30)
    out.append(wall.draw(MAROON, MAROON, MAROON_D, top_face=False))
    for face in 'LR':
        out.append(wall.band(face, 0, 6, SOOT))
        out.append(wall.dots(face, 3, 7, IRON_L, r=1.1))
        out.append(wall.band(face, 24, 30, SOOT))
        out.append(fangs(wall, face, 24, 19, 5))
    L, R = wall.L, wall.R
    out.append(poly([L(1.06, 6), L(1.66, 6), L(1.66, 18), L(1.36, 22), L(1.06, 18)], COPPER, sw=1.5))
    out.append(poly([L(1.13, 6), L(1.59, 6), L(1.59, 17), L(1.36, 20), L(1.13, 17)], INK, sw=1))
    for u in (1.2, 1.36, 1.52):
        out.append(line(L(u, 6), L(u, 18.5 if u != 1.36 else 20), IRON_D, 1.2))
    # Crossed curved swords behind an iron shield with a fanged face.
    sc = R(1.36, 14.5)
    for dx in (-1, 1):
        a, b = (sc[0] - 11 * dx, sc[1] + 9), (sc[0] + 10 * dx, sc[1] - 12)
        mid = lerp(a, b, 0.55)
        bend = (dx * 4, 1.5)
        out.append(path(f'M{f(a[0])},{f(a[1])} Q{f(mid[0] + bend[0])},{f(mid[1] + bend[1])} {f(b[0])},{f(b[1])}', 'none', INK, 3.6))
        out.append(path(f'M{f(a[0])},{f(a[1])} Q{f(mid[0] + bend[0])},{f(mid[1] + bend[1])} {f(b[0])},{f(b[1])}', 'none', '#dfe3e7', 1.8))
        out.append(line(a, lerp(a, b, 0.15), MAROON_D, 3))
    out.append(circle(sc, 7.5, IRON, sw=1.8))
    out.append(circle(sc, 5.4, 'none', stroke=IRON_L, sw=0.9))
    out.append(circle((sc[0] - 2.2, sc[1] - 1.2), 1.1, EMBER, sw=0.5) + circle((sc[0] + 2.2, sc[1] - 1.2), 1.1, EMBER, sw=0.5))
    out.append(poly([(sc[0] - 2.4, sc[1] + 1.4), (sc[0] - 1.4, sc[1] + 4.2), (sc[0] - 0.6, sc[1] + 1.4)], BONE, sw=0.6))
    out.append(poly([(sc[0] + 0.6, sc[1] + 1.4), (sc[0] + 1.4, sc[1] + 4.2), (sc[0] + 2.4, sc[1] + 1.4)], BONE, sw=0.6))
    # Hip roof of soot-black tiles with a copper ridge and horned finials.
    z, zr = 30, 54
    Et, Er, Eb, El = P(0, 0, z), P(3, 0, z), P(3, 3, z), P(0, 3, z)
    R1, R2 = P(0.85, 1.5, zr), P(2.15, 1.5, zr)
    out.append(poly([Et, Er, R2, R1], '#2a1f1f', sw=2))
    out.append(poly([Et, El, R1], '#4a3634', sw=2))
    out.append(poly([Eb, Er, R2], '#241a1a', sw=2))
    out.append(poly([El, Eb, R2, R1], '#3a2a29', sw=2))
    for t in (0.25, 0.5, 0.75):
        out.append(line(lerp(El, R1, t), lerp(Eb, R2, t), '#6e5a55', 1.1))
        out.append(line(lerp(Eb, R2, t), lerp(Er, R2, t), '#6e5a55', 1.1))
    for t in (0.125, 0.375, 0.625, 0.875):
        a, b = lerp(El, R1, t), lerp(Eb, R2, t)
        for k in range(1, 9):
            out.append(circle(lerp(a, b, k / 9), 0.9, EMBER, sw=0))
    out.append(line(R1, R2, INK, 4.5))
    out.append(line(R1, R2, COPPER, 2.2))
    out.append(pline([El, Eb, Er], INK, 2.6))
    # Pennant on the back finial, then the two horns at the ridge ends.
    out.append(line(R1, (R1[0], R1[1] - 26), INK, 2.4))
    px, py = R1[0], R1[1] - 26
    out.append(poly([(px, py), (px + 20, py + 5), (px, py + 11)], SOOT, sw=1.5))
    out.append(circle((px + 6, py + 5.5), 1.8, EMBER, sw=0.6))
    out.append(horn(R1, -1, 13, 4.4))
    out.append(horn(R2, 1, 13, 4.4))
    return ''.join(out)


# ---------------------------------------------------------------- Walls (1 x 1): basalt with iron spikes

def wall_piece(b):
    out = [b.draw(BASALT_T, BASALT_L, BASALT_R)]
    for face in 'LR':
        fn = b.L if face == 'L' else b.R
        length = b.w if face == 'L' else b.h
        out.append(line(fn(0, 8), fn(length, 8), INK, 0.9))
        n = max(1, round(length * 3))
        for k in range(n):
            u = (k + 0.5) / n * length
            v0, v1 = (0, 8) if k % 2 == 0 else (8, 16)
            out.append(line(fn(u, v0), fn(u, v1), INK, 0.9))
        out.append(fangs(b, face, 15.5, 11, 4, MAROON_L, sw=0.8))
    return ''.join(out)


def spike(base, h=9):
    x, y = base
    return poly([(x - 2.2, y), (x, y - h), (x + 2.2, y)], IRON_L, sw=1.1)


def wall_segment(x, y, run='x'):
    out = []
    if run == 'x':
        b = Box(x, y + 0.22, 1, 0.56, 0, 16)
        out.append(wall_piece(b))
        for k in range(4):
            out.append(spike(P(x + 0.12 + k * 0.25, y + 0.5, 16)))
    elif run == 'y':
        b = Box(x + 0.22, y, 0.56, 1, 0, 16)
        out.append(wall_piece(b))
        for k in range(4):
            out.append(spike(P(x + 0.5, y + 0.12 + k * 0.25, 16)))
    else:
        b = Box(x + 0.12, y + 0.12, 0.76, 0.76, 0, 24)
        out.append(wall_piece(b))
        cap = Box(x + 0.06, y + 0.06, 0.88, 0.88, 24, 28)
        out.append(cap.draw(SOOT_L, MAROON, MAROON_D, sw=1.6))
        out.append(cap.dots('L', 26, 4, EMBER, r=1))
        out.append(cap.dots('R', 26, 4, EMBER, r=1))
        t = cap.T(0.44, 0.44)
        out.append(horn((t[0] - 5, t[1]), -1, 13, 4.2))
        out.append(horn((t[0] + 5, t[1]), 1, 13, 4.2))
    return ''.join(out)


def walls():
    order = [(0, 0, 'x'), (1, 0, 'x'), (2, 0, 'c'), (2, 1, 'y')]
    order.sort(key=lambda p: p[0] + p[1])
    return ''.join(wall_segment(x, y, r) for x, y, r in order)


# ---------------------------------------------------------------- Rope post: Vasuki's head end

HEAD_POSES = [None, 0.0, 2.1, 4.2]


def cobra_head(c, rear=0.0, sway=0.0, venom=False):
    """Vasuki's hooded head, facing the viewer, centred on c (the top of the neck)."""
    x, y = c
    x += sway
    out = []
    # Hood: a broad rounded shield.
    hw, hh = 13, 17
    d = (f'M{f(x)},{f(y + 4)} C{f(x - hw * 1.1)},{f(y + 2)} {f(x - hw)},{f(y - hh * 0.9)} {f(x)},{f(y - hh)} '
         f'C{f(x + hw)},{f(y - hh * 0.9)} {f(x + hw * 1.1)},{f(y + 2)} {f(x)},{f(y + 4)} Z')
    out.append(path(d, TEAL, INK, 2))
    out.append(path(f'M{f(x)},{f(y + 1)} C{f(x - hw * 0.7)},{f(y)} {f(x - hw * 0.65)},{f(y - hh * 0.75)} {f(x)},{f(y - hh * 0.82)} '
                    f'C{f(x + hw * 0.65)},{f(y - hh * 0.75)} {f(x + hw * 0.7)},{f(y)} {f(x)},{f(y + 1)} Z', TEAL_D, INK, 0.8))
    # Spectacle mark in gold, and a rim of conch dots.
    for s in (-1, 1):
        out.append(circle((x + s * 4, y - 8), 2.6, GOLD, sw=1))
        out.append(circle((x + s * 4, y - 8), 1, INK, sw=0))
    out.append(path(f'M{f(x - 1.6)},{f(y - 8)} Q{f(x)},{f(y - 6.2)} {f(x + 1.6)},{f(y - 8)}', 'none', INK, 1.2))
    for k in range(9):
        t = -0.85 + k * 0.2125
        a = math.pi / 2 + t * math.pi * 0.62
        out.append(circle((x - math.cos(a) * hw * 0.78, y - hh * 0.42 - math.sin(a) * hh * 0.42), 0.9, CONCH, sw=0))
    # Snout and face, below the hood centre.
    fy = y - 1
    out.append(path(f'M{f(x - 6)},{f(fy - 2)} Q{f(x)},{f(fy - 6)} {f(x + 6)},{f(fy - 2)} Q{f(x + 5)},{f(fy + 5)} {f(x)},{f(fy + 6)} '
                    f'Q{f(x - 5)},{f(fy + 5)} {f(x - 6)},{f(fy - 2)} Z', '#3f8076', INK, 1.5))
    for s in (-1, 1):
        out.append(ellipse((x + s * 3, fy), 1.9, 1.3, GOLD, sw=0.8))
        out.append(ellipse((x + s * 3, fy), 0.6, 1.1, INK, sw=0))
    # Fangs and a forked tongue.
    out.append(poly([(x - 2.4, fy + 4.6), (x - 1.7, fy + 7.6), (x - 1, fy + 4.8)], BONE, sw=0.6))
    out.append(poly([(x + 1, fy + 4.8), (x + 1.7, fy + 7.6), (x + 2.4, fy + 4.6)], BONE, sw=0.6))
    tongue = f'M{f(x)},{f(fy + 5.5)} L{f(x)},{f(fy + 10 + rear * 0.08)} M{f(x)},{f(fy + 10 + rear * 0.08)} l-2,2.5 M{f(x)},{f(fy + 10 + rear * 0.08)} l2,2.5'
    out.append(path(tongue, 'none', INK, 2.4) + path(tongue, 'none', RED, 1.1))
    if venom:
        # Green venom fumes curl up from the jaws: the asuras' burden in the churn.
        for k, (dx, dy, s) in enumerate(((-11, -4, 1.0), (10, -10, 0.85), (-6, -22, 0.7))):
            px, py = x + dx, y + dy
            d = f'M{f(px)},{f(py)} q{f(-4 * s)},{f(-4 * s)} 0,{f(-8 * s)} q{f(4 * s)},{f(-4 * s)} 0,{f(-8 * s)}'
            out.append(path(d, 'none', INK, 4.2 * s) + path(d, 'none', VENOM, 2.4 * s))
    return ''.join(out)


def rope_post(workers=None, capacity=6, pose=None):
    out = []
    deck = Box(0.06, 0.06, 2.88, 1.88, 0, 6)
    out.append(deck.draw('#7a5634', '#5c3f24', '#473019'))
    for k in range(1, 9):
        u = k * 2.88 / 9
        out.append(line(deck.T(u, 0.0), deck.T(u, 1.88), '#4a321c', 1))
    for face in 'LR':
        out.append(fangs(deck, face, 5.2, 1.0, 4, MAROON_L, sw=0.8))
    # Worker count plaque on its pole at the back-left corner: a bone disc in a ring of flame tongues.
    pole_base = deck.T(0.3, 0.3)
    top_y = pole_base[1] - 52
    out.append(line(pole_base, (pole_base[0], top_y), INK, 4.2))
    out.append(line(pole_base, (pole_base[0], top_y), IRON, 2.2))
    for k in range(3):
        y = pole_base[1] - 8 - k * 9
        out.append(line((pole_base[0], y), (pole_base[0], y - 3), EMBER, 2.2))
    bc = (pole_base[0], top_y - 12)
    for k in range(10):
        a = k * 2 * math.pi / 10
        tip = add(bc, (math.cos(a) * 20, math.sin(a) * 20))
        l = add(bc, (math.cos(a - 0.22) * 12, math.sin(a - 0.22) * 12))
        r = add(bc, (math.cos(a + 0.22) * 12, math.sin(a + 0.22) * 12))
        out.append(poly([l, tip, r], EMBER if k % 2 == 0 else MAROON_L, sw=1))
    if workers is None:
        # Blank plaque, like the deva rope post's: the game can write a live count over it.
        out.append(circle(bc, 12.5, BONE, sw=2))
        out.append(circle(bc, 10, 'none', sw=0.9))
    else:
        active = workers > 0
        out.append(circle(bc, 12.5, BONE if active else '#cfc4ad', sw=2))
        out.append(circle(bc, 10, 'none', sw=0.9))
        out.append(text((bc[0], bc[1] + 0.5), str(workers), 15, MAROON if active else '#857a68', 800))
        for i in range(capacity):
            p = (bc[0] - (capacity - 1) * 3.4 + i * 6.8, bc[1] + 21)
            out.append(circle(p, 2.4, MAROON if i < workers else BONE, sw=1))
    back_post = Box(2.25, 0.42, 0.14, 0.14, 6, 33)
    front_post = Box(2.25, 1.44, 0.14, 0.14, 6, 33)
    beam = Box(2.22, 0.36, 0.2, 1.28, 30, 35)
    out.append(back_post.draw(IRON, IRON, IRON_D, sw=1.5))
    out.append(beam.draw(SOOT_L, SOOT_L, SOOT, sw=1.5))
    out.append(beam.dots('R', 32.5, 6, EMBER, r=1))
    # Vasuki's body comes over the roller and runs along the deck to the head, which rests or rears.
    body = []
    for i in range(10):
        t = i / 9
        body.append(P(3.3 - 1.0 * t, 1.0, 22 + 19 * math.sin(t * math.pi / 2)))
    for i in range(1, 10):
        t = i / 9
        body.append(P(2.3 - 0.9 * t, 1.0 + 0.05 * t, 41 - 29 * math.sin(t * math.pi / 2)))
    if pose is None:
        rear, sway, venom = 0.0, 0.0, False
    else:
        rear = 14 + 8 * math.sin(pose)
        sway = 3.5 * math.sin(pose + 1.2)
        venom = True
    neck = []
    for i in range(1, 9):
        t = i / 8
        gx = 1.4 - 0.9 * t
        gy = 1.05 + 0.55 * t + (0.08 * math.sin(pose + t * 4) if pose is not None else 0)
        z = 12 + (6 + rear) * t ** 1.5
        neck.append(P(gx, gy, z))
    full = body + neck
    widths = [6.5] * len(body) + [6.5 - 1.2 * (i / len(neck)) for i in range(1, len(neck) + 1)]
    out.append(tube(full, widths, TEAL, band=GOLD, band_every=3, dots=CONCH))
    out.append(cobra_head(add(neck[-1], (sway * 0.3, 0)), rear, sway, venom))
    out.append(front_post.draw(IRON, IRON, IRON_D, sw=1.5))
    return ''.join(out)
