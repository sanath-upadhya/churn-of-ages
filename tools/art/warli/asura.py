"""Warli drawings of the asura camp and the raid-only pieces: the asuras' buildings, stockades,
hedges, snares, seal stones and braziers, and the small pictures the game's panels show.

The asura camp is the deva camp's layout drawn in charcoal: mud walls blackened, an ember flag
for the saffron one, horns on the roofs. Footprints and anchors match the Pattachitra asura set.
"""
import math

from warli import camp as W
from warli import chapters as K
from warli import fighters as F
from warli.base import (CHAR, CHAR_L, GERU, GERU_D, GERU_DD, GERU_L, GERU_LL, SAFFRON, WHITE, P, box, circle, dot,
                        ellipse, figure, foot_mat, group, head_top, lerp, line, path, pline, polar, poly, roof, up,
                        zigzag)

EMBER = '#c8442a'   # the asuras' flag colour, where the devas fly saffron
WITHER = '#7a6a5e'  # their crops


def asurify(svg):
    """Recolours a deva drawing for the asuras: blackened walls, darker ground, ember flags."""
    for a, b in ((GERU_L, CHAR), (GERU_LL, CHAR_L), (f'fill="{GERU}"', f'fill="{GERU_D}"'), (SAFFRON, EMBER)):
        svg = svg.replace(a, b)
    return svg


def roof_horns(apex, s=1.0):
    return (path(f'M{apex[0] - 3:.1f},{apex[1] + 6 * s:.1f} q{-12 * s:.1f},{-2 * s:.1f} {-14 * s:.1f},{-16 * s:.1f}', 'none', WHITE, 2)
            + path(f'M{apex[0] + 3:.1f},{apex[1] + 6 * s:.1f} q{12 * s:.1f},{-2 * s:.1f} {14 * s:.1f},{-16 * s:.1f}', 'none', WHITE, 2))


def fire_bowl(at):
    return (poly([(at[0] - 7, at[1] - 8), (at[0] + 7, at[1] - 8), (at[0] + 4, at[1]), (at[0] - 4, at[1])], CHAR, WHITE, 1.2)
            + poly([(at[0] - 5, at[1] - 8), (at[0], at[1] - 22), (at[0] + 5, at[1] - 8)], SAFFRON, WHITE, 1))


def sabha(flag=0):
    """The asura Sabha: the same hall, walls blackened, horns on the roof, an ember flag and a
    fire bowl in the yard where the devas have their dance."""
    out = [foot_mat(4, 4, GERU_D)]
    out.append(box(0.35, 0.35, 3.65, 3.65, 8, top=GERU_DD, band=False))
    out.append(fire_bowl(P(3.0, 3.1)))
    out.append(box(0.9, 0.7, 2.9, 2.7, 46, top=CHAR, left=CHAR, right=CHAR_L, door=0.5))
    r, apex = roof(0.9, 0.7, 2.9, 2.7, 46, 54, fill=CHAR)
    out.append(r + roof_horns(apex))
    out.append(W.pennant(apex, 30, flag, EMBER))
    return ''.join(out)


def fields(stage=3):
    return asurify(W.fields(stage, crop=WITHER))


def thorn_tree(base, h=30, r=16):
    """A bare thorn tree: a trunk and branches with short barbs, no leaves."""
    out = [line(base, (base[0], base[1] - h), WHITE, 2.2)]
    crown = (base[0], base[1] - h)
    for k, a in enumerate(range(-160, 0, 28)):
        tip = (crown[0] + r * math.cos(math.radians(a)), crown[1] + r * 0.8 * math.sin(math.radians(a)) + 4)
        root = (base[0], base[1] - h * (0.5 + 0.08 * (k % 2)))
        out.append(line(root, tip, WHITE, 1.1))
        p = lerp(root, tip, 0.6)
        out.append(line(p, (p[0] + 3, p[1] + 2), WHITE, 0.9))
    return ''.join(out)


def timber_yard():
    return foot_mat(2, 2, GERU_D) + thorn_tree(P(0.5, 0.5), 34, 18) + thorn_tree(P(1.5, 0.45), 28, 14) + W.log_pile(fill=CHAR, end=CHAR_L)


def barracks():
    """The asura barracks: a taller blackened long hut with a horned ridge and a skull post."""
    out = [foot_mat(3, 3, GERU_D)]
    out.append(box(0.4, 0.5, 2.6, 2.4, 36, top=CHAR, left=CHAR, right=CHAR_L, door=0.4))
    r, apex = roof(0.4, 0.5, 2.6, 2.4, 36, 28, fill=CHAR, ridge=0.5)
    out.append(r + roof_horns(apex) + W.pennant(apex, 22, 0, EMBER))
    post = P(0.9, 2.6)
    out.append(line(post, (post[0], post[1] - 28), WHITE, 1.6) + circle((post[0], post[1] - 31), 4, WHITE, WHITE, 1)
               + dot((post[0] - 1.5, post[1] - 31.5), 0.9, CHAR) + dot((post[0] + 1.5, post[1] - 31.5), 0.9, CHAR))
    return ''.join(out)


def spikes_on(run, h, color=WHITE):
    x0, y0, x1, y1 = W.wall_box(run)
    pts = [lerp(P(x0, (y0 + y1) / 2), P(x1, (y0 + y1) / 2), t) for t in (0.2, 0.5, 0.8)] if run == 'x' else \
          [lerp(P((x0 + x1) / 2, y0), P((x0 + x1) / 2, y1), t) for t in (0.2, 0.5, 0.8)] if run == 'y' else \
          [P(0.5, 0.5)]
    return ''.join(poly([up((q[0] - 2.5, q[1]), h), up(q, h + 8), up((q[0] + 2.5, q[1]), h)], color, CHAR, 0.8) for q in pts)


def wall_segment(run='x'):
    return W.wall_segment(run, body=CHAR, side=GERU_DD, top=CHAR_L) + spikes_on(run, W.WALL_H)


def wall_rubble():
    return asurify(K.wall_rubble())


def stable():
    out = asurify(K.stable())
    r, apex = roof(0.4, 0.4, 2.6, 1.8, 24, 22, ridge=0.6)
    return out + roof_horns(apex, 0.8)


def ritual_ground():
    return asurify(K.ritual_ground()).replace(f'fill="{EMBER}" stroke="{WHITE}" stroke-width="1.1"', f'fill="{SAFFRON}" stroke="{WHITE}" stroke-width="1.1"')


def siege_workshop():
    return asurify(K.siege_workshop())


def ore_pit():
    return asurify(K.ore_pit())


def forge():
    return asurify(K.forge())


def stockade(run='x', gate=False):
    """The asuras' stockade, one tile: a row of sharpened stakes lashed together, or its gate
    with a horned lintel."""
    x0, y0, x1, y1 = W.wall_box(run)
    out = []
    if run == 'c':
        stakes = [P(0.5, 0.5)]
    elif run == 'x':
        stakes = [lerp(P(0, 0.5), P(1, 0.5), t) for t in (0.1, 0.3, 0.5, 0.7, 0.9)]
    else:
        stakes = [lerp(P(0.5, 0), P(0.5, 1), t) for t in (0.1, 0.3, 0.5, 0.7, 0.9)]
    h = 40
    if gate:
        a, b = stakes[0], stakes[-1]
        out.append(line(a, up(a, h + 6), WHITE, 5) + line(a, up(a, h + 6), CHAR, 3))
        out.append(line(b, up(b, h + 6), WHITE, 5) + line(b, up(b, h + 6), CHAR, 3))
        out.append(line(up(a, h), up(b, h), WHITE, 4) + line(up(a, h), up(b, h), CHAR, 2))
        mid = up(lerp(a, b, 0.5), h)
        out.append(roof_horns(mid, 0.7))
        for t in (0.3, 0.5, 0.7):
            q = lerp(a, b, t)
            out.append(line(up(q, 2), up(q, h - 6), WHITE, 0.8))
        return ''.join(out)
    for q in stakes:
        out.append(poly([(q[0] - 4, q[1]), (q[0] - 4, q[1] - h), (q[0], q[1] - h - 8), (q[0] + 4, q[1] - h), (q[0] + 4, q[1])], CHAR, WHITE, 1.2))
    if len(stakes) > 1:
        for z in (12, 28):
            out.append(line(up(stakes[0], z), up(stakes[-1], z), EMBER, 1.6))
    return ''.join(out)


def stockade_rubble():
    out = []
    for dx, dy, a in ((-12, 2, 20), (2, -2, -15), (10, 4, 40)):
        c = (dx, 14 + dy)
        out.append(f'<g transform="rotate({a} {c[0]} {c[1]})">' + poly([(c[0] - 12, c[1] - 2.5), (c[0] + 10, c[1] - 2.5), (c[0] + 14, c[1]), (c[0] + 10, c[1] + 2.5), (c[0] - 12, c[1] + 2.5)], CHAR, WHITE, 1) + '</g>')
    return ''.join(out)


def hedge(run='x', gate=False):
    """A thorn hedge, one tile: a low tangle of thorny scrub, or its gap with two posts."""
    if run == 'c':
        spots = [P(0.5, 0.5)]
    elif run == 'x':
        spots = [lerp(P(0, 0.5), P(1, 0.5), t) for t in (0.2, 0.5, 0.8)]
    else:
        spots = [lerp(P(0.5, 0), P(0.5, 1), t) for t in (0.2, 0.5, 0.8)]
    out = []
    if gate:
        for q in (spots[0], spots[-1]):
            out.append(line(q, up(q, 30), WHITE, 4) + line(q, up(q, 30), CHAR, 2))
            out.append(roof_horns(up(q, 30), 0.5))
        return ''.join(out)
    for q in spots:
        c = up(q, 10)
        out.append(ellipse(c, 11, 9, GERU_DD, WHITE, 1.2))
        for a in range(-160, 20, 30):
            out.append(line(polar(c, a, 8, 0.8), polar(c, a, 14, 0.8), WHITE, 1.1))
    return ''.join(out)


def hedge_rubble():
    out = []
    for dx, dy in ((-10, 12), (6, 16), (0, 8)):
        out.append(pline([(dx - 8, dy), (dx - 2, dy - 4), (dx + 4, dy), (dx + 9, dy - 3)], WHITE, 1.1))
        out.append(dot((dx, dy - 1), 1.2, GERU_DD))
    return ''.join(out)


def snare(state='taut'):
    """A snare stake holding Uchchaihshravas: a charcoal stake with a rope pulled toward the horse
    (taut), or the rope cut and hanging loose."""
    out = [ellipse((0, 14), 12, 5, GERU_DD, 'none', 0, extra='opacity="0.6"')]
    base, top = (0, 14), (0, -22)
    out.append(poly([(-4, 14), (-4, -20), (0, -28), (4, -20), (4, 14)], CHAR, WHITE, 1.4))
    out.append(zigzag((-4, -6), (4, -10), 2, 2, 1, EMBER))
    if state == 'taut':
        out.append(line((0, -14), (-34, -40), WHITE, 1.6))
        out.append(dot((0, -14), 2.2, EMBER))
    else:
        out.append(path('M0,-14 q-8,6 -10,18', 'none', WHITE, 1.6) + path('M-30,-36 q-4,4 -2,9', 'none', WHITE, 1.4))
        out.append(line((-14, 6), (-6, -2), SAFFRON, 1.4) + line((-14, -2), (-6, 6), SAFFRON, 1.4))
    return ''.join(out)


def seal_stone(broken=False):
    """An asura seal stone binding a treasure's ward: a charcoal standing stone with a white
    spiral, or toppled and cracked once the raid breaks it."""
    if broken:
        out = [ellipse((0, 16), 16, 6, GERU_DD, 'none', 0, extra='opacity="0.6"')]
        out.append(poly([(-12, 14), (10, 10), (14, 16), (-8, 20)], CHAR, WHITE, 1.4))
        out.append(poly([(-6, 8), (6, 0), (10, 6), (-2, 12)], CHAR_L, WHITE, 1.2))
        out.append(pline([(-2, 9), (1, 12), (-1, 15)], WHITE, 1))
        return ''.join(out)
    out = [ellipse((0, 16), 12, 5, GERU_DD, 'none', 0, extra='opacity="0.6"')]
    out.append(poly([(-10, 16), (-8, -30), (0, -46), (8, -30), (10, 16)], CHAR, WHITE, 1.6))
    out.append(path('M0,-14 m-6,0 a6,6 0 1 1 12,0 a4,4 0 1 1 -8,0 a2,2 0 1 1 4,0', 'none', WHITE, 1.4))
    for y in (2, 8):
        out.append(line((-8, y), (8, y - 2), EMBER, 1.2))
    return ''.join(out)


def brazier(lit=True):
    """A fire brazier guarding the tree raid: a charcoal bowl on three legs, burning or put out."""
    out = [ellipse((0, 16), 14, 5, GERU_DD, 'none', 0, extra='opacity="0.6"')]
    for x in (-8, 0, 8):
        out.append(line((x * 0.6, -16), (x, 14), WHITE, 1.6))
    out.append(poly([(-14, -22), (14, -22), (9, -12), (-9, -12)], CHAR, WHITE, 1.4))
    out.append(zigzag((-12, -16), (12, -16), 2, 4, 1, EMBER))
    if lit:
        for dx, h in ((-6, 20), (0, 32), (6, 20)):
            out.append(poly([(dx - 4, -22), (dx, -22 - h), (dx + 4, -22)], SAFFRON, WHITE, 1))
        for p in ((-4, -60), (6, -56)):
            out.append(dot(p, 1.4, SAFFRON))
    else:
        for k in range(3):
            out.append(circle((k * 3, -30 - k * 9), 3 + k, 'none', WHITE, 1.1))
    return ''.join(out)


def camp_amrita():
    return K.camp_amrita(asura=True)


# ---------------------------------------------------------------- pictures in the panels

def raid_warning():
    """The watchtower's warning conch, for the raid warning bar."""
    return (path('M-6,4 q8,-16 26,-10 q6,4 2,10 q-14,8 -28,0 Z', WHITE, GERU_DD, 1.4)
            + path('M-2,2 q8,-8 18,-6', 'none', GERU_DD, 1) + path('M20,-6 q6,-2 8,2', 'none', SAFFRON, 1.6)
            + line((24, -10), (28, -14), SAFFRON, 1.2) + line((26, -4), (30, -4), SAFFRON, 1.2))


def amrita_pot():
    return K.amrita_pot((0, 0), 1.3, glow=False)


def svarbhanu_disguised():
    """Svarbhanu slipping in among the devas: a white figure with a saffron sash, but his shadow
    on the ground has horns."""
    out = [f'<g transform="translate(18 2) skewX(-40) scale(1 0.35)">'
           f'{figure("idle", GERU_DD, GERU_DD, s=1.4)[0].replace(WHITE, GERU_DD)}'
           f'{F.horns(head_top(1.4), GERU_DD, 10)}</g>']
    body, (hb, hf) = figure('walk1', WHITE, SAFFRON, s=1.4)
    out.append(body)
    out.append(''.join(line(polar((0, head_top(1.4) + 3), a, 4), polar((0, head_top(1.4) + 3), a, 9), SAFFRON, 1.6) for a in range(-150, -20, 30)))
    return ''.join(out)
