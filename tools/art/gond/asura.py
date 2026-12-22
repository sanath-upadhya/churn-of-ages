"""Gond drawings of the asura camp and the raid-only pieces: the asuras' buildings, stockades,
hedges, snares, seal stones and braziers, and the small pictures the game's panels show.

The asura camp is the deva camp's layout in night colours: indigo and plum walls, blood-red tiled
roofs with bone horns, black flags with a red heart. Footprints and anchors match the Pattachitra
asura set.
"""
import math
import re

from gond import base as G
from gond import camp as W
from gond import chapters as K
from gond import fighters as F
from gond.base import (BARK, BARK_D, BLOOD, BONE, CREAM, INK, LEAF, LEAF_D, MAG, NIGHT, NIGHT_D, NIGHT_L, PLUM, PLUM_D,
                       TURQ, TURQ_D, VERM, VERM_D, WALL, WALL_S, YARD, YEL, YEL_D, P, blob, box, circle, dot, ellipse,
                       figure, foot_mat, group, head_top, leaf, lerp, line, path, pat, pennant, pline, polar, poly,
                       roof, shadow, shape, tri_band, up)

WITHER = '#8a7a5c'    # their crops
DUSK_YARD = '#cfc7a0'  # their courtyards
BLOOD_D = '#8e1a2a'

# Deva colour -> asura colour, applied to a whole deva drawing.
ASURA_COLOURS = {
    WALL: NIGHT, WALL_S: NIGHT_D, '#d8bf8e': NIGHT_L, YEL: PLUM, YEL_D: PLUM_D, VERM: BLOOD, VERM_D: BLOOD_D,
    YARD: DUSK_YARD, '#efe2b0': NIGHT_L, TURQ: NIGHT_L, '#0f8a83': NIGHT_D, LEAF: WITHER, LEAF_D: '#5f5440',
}
_HEX = re.compile('|'.join(re.escape(k) for k in ASURA_COLOURS), re.I)
_PAT = re.compile(r'url\(#gd-(\w+)-([0-9a-f]{6})-([0-9a-f]{6})-([0-9_]+)\)')


def asurify(svg):
    """Recolours a deva drawing for the asuras: night walls, plum plinths, blood-red roofs and
    bands, dull courtyards, withered greens. Patterns are recoloured too."""
    def swap(hex6):
        return ASURA_COLOURS.get('#' + hex6.lower(), '#' + hex6.lower())

    def repat(m):
        kind, b, mk, s = m.groups()
        if kind == 'scale':  # tiled roofs and domes turn plum and magenta, as on the asura halls
            tiles = {'e2432a': PLUM, 'b02c1b': MAG}
            return G.pat(kind, tiles.get(b, swap(b)), tiles.get(mk, swap(mk)), float(s.replace('_', '.')))
        return G.pat(kind, swap(b), swap(mk), float(s.replace('_', '.')))
    svg = _PAT.sub(repat, svg)
    return _HEX.sub(lambda m: ASURA_COLOURS[m.group(0).lower()], svg)


def roof_horns(apex, s=1.0):
    """A pair of bone horns on a roof's ridge."""
    out = []
    for sgn in (-1, 1):
        out.append(path(f'M{apex[0] + 3 * sgn:.1f},{apex[1] + 6 * s:.1f} q{13 * sgn * s:.1f},{-2 * s:.1f} {15 * sgn * s:.1f},{-17 * s:.1f} '
                        f'q{-2 * sgn * s:.1f},{10 * s:.1f} {-11 * sgn * s:.1f},{20 * s:.1f} Z', BONE, INK, 1.1))
    return ''.join(out)


def fire_bowl(at):
    return (poly([(at[0] - 7, at[1] - 8), (at[0] + 7, at[1] - 8), (at[0] + 4, at[1]), (at[0] - 4, at[1])], NIGHT, INK, 1.1)
            + K.flame((at[0], at[1] - 8), 16, 5, BLOOD, YEL))


def sabha(flag=0):
    """The asura Sabha: the same hall in night colours, a plum tiled roof with bone horns, a black
    pennant and a fire bowl in the yard."""
    out = [foot_mat(4, 4, DUSK_YARD)]
    out.append(box(0.35, 0.35, 3.65, 3.65, 8, top='#8a7d8e', left=PLUM, right=PLUM_D, band=False))
    out.append(tri_band(up(P(0.35, 3.65), 8), up(P(3.65, 3.65), 8), 2.8, BLOOD))
    out.append(tri_band(up(P(3.65, 3.65), 8), up(P(3.65, 0.35), 8), 2.8, BLOOD))
    out.append(fire_bowl(P(3.0, 3.1)))
    out.append(box(0.9, 0.7, 2.9, 2.7, 46, left=NIGHT, right=NIGHT_D, door=0.5))
    r, apex = roof(0.9, 0.7, 2.9, 2.7, 46, 54, fill=NIGHT)
    out.append(r + roof_horns(apex))
    out.append(pennant(apex, 30, flag, INK))
    return ''.join(out)


def fields(stage=3):
    return asurify(W.fields(stage, crop='#a8956a'))


def thorn_tree(base, h=30, r=16):
    """A bare thorn tree: a dark trunk and branches with red barbs, no leaves."""
    crown = (base[0], base[1] - h)
    out = [poly([(base[0] - 3, base[1]), (base[0] + 3, base[1]), (crown[0] + 1.5, crown[1] + 4), (crown[0] - 1.5, crown[1] + 4)],
                pat('vlines', NIGHT_D, NIGHT_L, 0.9), INK, 1.1)]
    for k, a in enumerate(range(-160, 0, 28)):
        tip = (crown[0] + r * math.cos(math.radians(a)), crown[1] + r * 0.8 * math.sin(math.radians(a)) + 4)
        root = (base[0], base[1] - h * (0.5 + 0.08 * (k % 2)))
        out.append(line(root, tip, INK, 2.4) + line(root, tip, NIGHT_L, 1.2))
        for t in (0.55, 0.85):
            p = lerp(root, tip, t)
            out.append(poly([(p[0] - 1, p[1]), (p[0] + 3.5, p[1] + 2.4), (p[0] + 1, p[1] - 1)], BLOOD, INK, 0.5))
    return ''.join(out)


def timber_yard():
    return (foot_mat(2, 2, DUSK_YARD) + thorn_tree(P(0.5, 0.5), 34, 18) + thorn_tree(P(1.5, 0.45), 28, 14)
            + W.log_pile(fill=NIGHT_L, end=PLUM))


def barracks():
    """The asura barracks: a taller night-blue hall with a horned ridge and a skull post."""
    out = [foot_mat(3, 3, DUSK_YARD)]
    out.append(box(0.4, 0.5, 2.6, 2.4, 36, left=NIGHT, right=NIGHT_D, door=0.4))
    r, apex = roof(0.4, 0.5, 2.6, 2.4, 36, 28, fill=NIGHT, ridge=0.5)
    out.append(r + roof_horns(apex) + pennant(apex, 22, 0, INK))
    post = P(0.9, 2.6)
    out.append(line(post, (post[0], post[1] - 28), INK, 3) + line(post, (post[0], post[1] - 28), BARK, 1.6))
    out.append(circle((post[0], post[1] - 31), 4.2, BONE, INK, 1) + dot((post[0] - 1.5, post[1] - 31.5), 1, INK)
               + dot((post[0] + 1.5, post[1] - 31.5), 1, INK))
    return ''.join(out)


def spikes_on(run, h, color=BONE):
    x0, y0, x1, y1 = W.wall_box(run)
    pts = [lerp(P(x0, (y0 + y1) / 2), P(x1, (y0 + y1) / 2), t) for t in (0.2, 0.5, 0.8)] if run == 'x' else \
          [lerp(P((x0 + x1) / 2, y0), P((x0 + x1) / 2, y1), t) for t in (0.2, 0.5, 0.8)] if run == 'y' else \
          [P(0.5, 0.5)]
    return ''.join(poly([up((q[0] - 2.5, q[1]), h), up(q, h + 8), up((q[0] + 2.5, q[1]), h)], color, INK, 0.8) for q in pts)


def wall_segment(run='x'):
    return W.wall_segment(run, body=PLUM, side=PLUM_D, top=NIGHT, cap=BLOOD, mark=BLOOD) + spikes_on(run, W.WALL_H)


def wall_rubble():
    return asurify(K.wall_rubble())


def stable():
    out = asurify(K.stable())
    r, apex = roof(0.4, 0.4, 2.6, 1.8, 24, 22, ridge=0.6)
    return out + roof_horns(apex, 0.8)


def ritual_ground():
    """The asura ritual ground: the deva one in night colours, its fires still burning yellow at
    the heart."""
    return asurify(K.ritual_ground())


def siege_workshop():
    return asurify(K.siege_workshop())


def ore_pit():
    return asurify(K.ore_pit())


def forge():
    return asurify(K.forge())


def stockade(run='x', gate=False):
    """The asuras' stockade, one tile: a row of sharpened night-blue stakes lashed with red
    bands, or its gate with a horned lintel."""
    if run == 'c':
        stakes = [P(0.5, 0.5)]
    elif run == 'x':
        stakes = [lerp(P(0, 0.5), P(1, 0.5), t) for t in (0.1, 0.3, 0.5, 0.7, 0.9)]
    else:
        stakes = [lerp(P(0.5, 0), P(0.5, 1), t) for t in (0.1, 0.3, 0.5, 0.7, 0.9)]
    h = 40
    out = []
    if gate:
        a, b = stakes[0], stakes[-1]
        for q in (a, b):
            out.append(line(q, up(q, h + 6), INK, 6) + line(q, up(q, h + 6), NIGHT_L, 4))
        out.append(line(up(a, h), up(b, h), INK, 5) + line(up(a, h), up(b, h), BLOOD, 3))
        out.append(roof_horns(up(lerp(a, b, 0.5), h), 0.7))
        for t in (0.3, 0.5, 0.7):
            q = lerp(a, b, t)
            out.append(line(up(q, 2), up(q, h - 6), INK, 0.8))
        return ''.join(out)
    for q in stakes:
        out.append(shape([(q[0] - 4, q[1]), (q[0] - 4, q[1] - h), (q[0], q[1] - h - 8), (q[0] + 4, q[1] - h), (q[0] + 4, q[1])],
                         NIGHT, 'vlines', NIGHT_L, sw=1.2, s=0.8))
        out.append(poly([(q[0] - 4, q[1] - h), (q[0], q[1] - h - 8), (q[0] + 4, q[1] - h)], BONE, INK, 0.8))
    if len(stakes) > 1:
        for z in (12, 28):
            out.append(line(up(stakes[0], z), up(stakes[-1], z), INK, 3.2) + line(up(stakes[0], z), up(stakes[-1], z), BLOOD, 1.8))
    return ''.join(out)


def stockade_rubble():
    out = []
    for dx, dy, a in ((-12, 2, 20), (2, -2, -15), (10, 4, 40)):
        c = (dx, 14 + dy)
        out.append(f'<g transform="rotate({a} {c[0]} {c[1]})">'
                   + poly([(c[0] - 12, c[1] - 2.5), (c[0] + 10, c[1] - 2.5), (c[0] + 14, c[1]), (c[0] + 10, c[1] + 2.5), (c[0] - 12, c[1] + 2.5)],
                          NIGHT, INK, 1) + '</g>')
    return ''.join(out)


def hedge(run='x', gate=False):
    """A thorn hedge, one tile: a low tangle of plum scrub with bone thorns, or its gap with two
    posts."""
    if run == 'c':
        spots = [P(0.5, 0.5)]
    elif run == 'x':
        spots = [lerp(P(0, 0.5), P(1, 0.5), t) for t in (0.2, 0.5, 0.8)]
    else:
        spots = [lerp(P(0.5, 0), P(0.5, 1), t) for t in (0.2, 0.5, 0.8)]
    out = []
    if gate:
        for q in (spots[0], spots[-1]):
            out.append(line(q, up(q, 30), INK, 5) + line(q, up(q, 30), NIGHT_L, 3))
            out.append(roof_horns(up(q, 30), 0.5))
        return ''.join(out)
    for q in spots:
        c = up(q, 10)
        for a in range(-160, 20, 30):
            out.append(poly([polar(c, a - 6, 8, 0.8), polar(c, a, 15, 0.8), polar(c, a + 6, 8, 0.8)], BONE, INK, 0.6))
        out.append(blob(c, 11, 9, PLUM, 'dots', PLUM_D, sw=1.2))
    return ''.join(out)


def hedge_rubble():
    out = []
    for dx, dy in ((-10, 12), (6, 16), (0, 8)):
        pl = [(dx - 8, dy), (dx - 2, dy - 4), (dx + 4, dy), (dx + 9, dy - 3)]
        out.append(pline(pl, INK, 2.6) + pline(pl, PLUM, 1.4))
        out.append(dot((dx, dy - 1), 1.3, BLOOD))
    return ''.join(out)


def snare(state='taut'):
    """A snare stake holding Uchchaihshravas: a night-blue stake with a rope pulled toward the
    horse (taut), or the rope cut and hanging loose."""
    out = [ellipse((0, 14), 12, 5, '#2f3d14', 'none', 0, extra='opacity="0.3"')]
    out.append(shape([(-4, 14), (-4, -20), (0, -28), (4, -20), (4, 14)], NIGHT, 'vlines', NIGHT_L, sw=1.3, s=0.8))
    out.append(tri_band((-4, -6), (4, -10), 2.4, BLOOD, 2))
    if state == 'taut':
        out.append(line((0, -14), (-34, -40), INK, 2.6) + line((0, -14), (-34, -40), BARK, 1.4))
        out.append(circle((0, -14), 2.4, BLOOD, INK, 0.7))
    else:
        out.append(path('M0,-14 q-8,6 -10,18', 'none', INK, 2.6) + path('M0,-14 q-8,6 -10,18', 'none', BARK, 1.4)
                   + path('M-30,-36 q-4,4 -2,9', 'none', INK, 2.4) + path('M-30,-36 q-4,4 -2,9', 'none', BARK, 1.2))
        out.append(line((-14, 6), (-6, -2), YEL, 1.6) + line((-14, -2), (-6, 6), YEL, 1.6))
    return ''.join(out)


def seal_stone(broken=False):
    """An asura seal stone binding a treasure's ward: a dotted night-blue standing stone with a
    bone spiral, or toppled and cracked once the raid breaks it."""
    if broken:
        out = [ellipse((0, 16), 16, 6, '#2f3d14', 'none', 0, extra='opacity="0.3"')]
        out.append(shape([(-12, 14), (10, 10), (14, 16), (-8, 20)], NIGHT, 'dots', NIGHT_L, sw=1.3))
        out.append(shape([(-6, 8), (6, 0), (10, 6), (-2, 12)], NIGHT_L, 'dots', NIGHT, sw=1.2))
        out.append(pline([(-2, 9), (1, 12), (-1, 15)], BONE, 1.2))
        return ''.join(out)
    out = [ellipse((0, 16), 12, 5, '#2f3d14', 'none', 0, extra='opacity="0.3"')]
    out.append(shape([(-10, 16), (-8, -30), (0, -46), (8, -30), (10, 16)], NIGHT, 'dots', NIGHT_L, sw=1.5))
    spiral = 'M0,-14 m-6,0 a6,6 0 1 1 12,0 a4,4 0 1 1 -8,0 a2,2 0 1 1 4,0'
    out.append(path(spiral, 'none', INK, 3) + path(spiral, 'none', BONE, 1.6))
    for y in (2, 8):
        out.append(line((-8, y), (8, y - 2), INK, 2.6) + line((-8, y), (8, y - 2), BLOOD, 1.4))
    return ''.join(out)


def brazier(lit=True):
    """A fire brazier guarding the tree raid: a night-blue bowl on three legs, burning or put
    out."""
    out = [ellipse((0, 16), 14, 5, '#2f3d14', 'none', 0, extra='opacity="0.3"')]
    for x in (-8, 0, 8):
        out.append(line((x * 0.6, -16), (x, 14), INK, 3) + line((x * 0.6, -16), (x, 14), BARK, 1.6))
    out.append(shape([(-14, -22), (14, -22), (9, -12), (-9, -12)], NIGHT, 'zig', BLOOD, sw=1.3))
    if lit:
        for dx, h in ((-6, 20), (6, 20), (0, 32)):
            out.append(K.flame((dx, -22), h, 4.4, VERM, YEL))
        for p in ((-4, -60), (6, -56)):
            out.append(circle(p, 1.5, YEL, INK, 0.5))
    else:
        for k in range(3):
            out.append(circle((k * 3, -30 - k * 9), 3 + k, 'none', INK, 1.1)
                       + circle((k * 3, -30 - k * 9), 3 + k, 'none', CREAM, 0.6, 'stroke-dasharray="0 2"'))
    return ''.join(out)


def camp_amrita():
    return K.camp_amrita(asura=True)


# ---------------------------------------------------------------- pictures in the panels

def raid_warning():
    """The watchtower's warning conch, for the raid warning bar."""
    shell = 'M-6,4 q8,-16 26,-10 q6,4 2,10 q-14,8 -28,0 Z'
    return (path(shell, pat('dash', CREAM, VERM, 0.8), INK, 1.4)
            + path('M-2,2 q8,-8 18,-6', 'none', INK, 1) + path('M20,-6 q6,-2 8,2', 'none', VERM, 1.8)
            + line((24, -10), (28, -14), VERM, 1.4) + line((26, -4), (30, -4), VERM, 1.4))


def amrita_pot():
    return K.amrita_pot((0, 0), 1.3, glow=False)


def svarbhanu_disguised():
    """Svarbhanu slipping in among the devas: a deva figure in yellow and vermilion with a halo,
    but his shadow on the ground has horns."""
    shade = '#2f3d14'
    shadow_fig = figure('idle', NIGHT, None, s=1.4)[0]
    shadow_fig = re.sub(r'(fill|stroke)="#[0-9a-fA-F]{6}"', lambda m: f'{m.group(1)}="{shade}"', shadow_fig)
    horns = re.sub(r'(fill|stroke)="#[0-9a-fA-F]{6}"', lambda m: f'{m.group(1)}="{shade}"', G.asura_horns(1.4))
    out = [f'<g transform="translate(18 2) skewX(-40) scale(1 0.35)" opacity="0.6">{shadow_fig}{horns}</g>']
    body, _ = figure('walk1', CREAM, YEL, s=1.4)
    out.append(body)
    return ''.join(out)
