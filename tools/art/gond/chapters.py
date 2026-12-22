"""Gond drawings of the deva camp's buildings from chapters two to seven, the treasures on their
altars, and the map's poison."""
import math

from gond import camp as W
from gond import fighters as F
from gond.base import (BARK, BARK_D, BLOOD, BLUE, CREAM, EARTH, EARTH_D, INK, LEAF, LEAF_D, MAG, NIGHT, NIGHT_D, NIGHT_L,
                       PLUM, PLUM_D, POISON, POISON_D, TURQ, TURQ_D, VERM, VERM_D, WALL, WALL_S, YARD, YEL, YEL_D, P,
                       blob, box, circle, dot, ellipse, foot_mat, group, leaf, lerp, line, medallion, pat, path, pennant,
                       pline, polar, poly, roof, shape, songbird, tree, tri_band, up)

STONE = '#8c806a'
STONE_L = '#b9ad92'


def stable():
    """Stable (3 x 3): a whitewashed hut with a ridged tiled roof, a fish medallion, a painted
    fence and a horse tethered in its yard."""
    out = [foot_mat(3, 3)]
    out.append(box(0.4, 0.4, 2.6, 1.8, 24, door=0.6, band_color=TURQ, band_kind='zig', band_mark=CREAM))
    out.append(medallion(up(lerp(P(2.6, 0.4), P(2.6, 1.8), 0.5), 15), 6.5))
    r, apex = roof(0.4, 0.4, 2.6, 1.8, 24, 22, ridge=0.6)
    out.append(r + pennant(apex, 22))
    for gx in (0.3, 1.0, 1.7, 2.4):
        out.append(line(P(gx, 2.75), up(P(gx, 2.75), 10), INK, 2.8) + line(P(gx, 2.75), up(P(gx, 2.75), 10), VERM, 1.4))
    out.append(line(up(P(0.3, 2.75), 8), up(P(2.4, 2.75), 8), INK, 2.4) + line(up(P(0.3, 2.75), 8), up(P(2.4, 2.75), 8), YEL, 1.2))
    p = P(2.0, 2.4)
    out.append(group(F.horse('idle', mark=VERM), p[0], p[1], 0.55))
    return ''.join(out)


def flame(c, h=14, w=4, outer=VERM, inner=YEL):
    """A Gond flame: a vermilion tongue with a yellow heart."""
    return (poly([(c[0] - w, c[1]), (c[0] - w * 0.4, c[1] - h * 0.6), (c[0], c[1] - h), (c[0] + w, c[1])], outer, INK, 1)
            + poly([(c[0] - w * 0.5, c[1]), (c[0], c[1] - h * 0.55), (c[0] + w * 0.5, c[1])], inner, 'none', 0))


def ritual_ground():
    """Ritual ground (2 x 2): a dotted square fire altar with flames, four lamps at its corners and
    a pennant: where tapas is gathered."""
    out = [foot_mat(2, 2)]
    out.append(box(0.55, 0.55, 1.45, 1.45, 8, top=BARK_D, left=YEL, right=YEL_D, band=False))
    out.append(tri_band(up(P(0.55, 1.45), 8), up(P(1.45, 1.45), 8), 2.4, VERM, 4))
    c = up(P(1, 1), 8)
    for dx, h in ((-6, 14), (6, 14), (0, 22)):
        out.append(flame((c[0] + dx, c[1]), h))
    for gx, gy in ((0.25, 0.25), (1.75, 0.25), (1.75, 1.75), (0.25, 1.75)):
        q = P(gx, gy)
        out.append(line(q, up(q, 10), INK, 3) + line(q, up(q, 10), TURQ, 1.6) + flame(up(q, 10), 7, 2.6))
    out.append(pennant(P(0.3, 1.0), 40))
    return ''.join(out)


def poison_tile(state='edge'):
    """Halahala on a tile: a sour yellow-green stain with plum spots, bubbles and a curl of fume.
    'edge' is a tile just reached, 'full' one fully covered."""
    full = state == 'full'
    pad = 0.05 if full else 0.25
    c4 = [P(pad, pad), P(1 - pad, pad), P(1 - pad, 1 - pad), P(pad, 1 - pad)]
    out = [poly(c4, pat('dots', POISON, PLUM, 1.3), INK, 1.2, extra='fill-opacity="0.9"')]
    c = P(0.5, 0.5)
    for dx, dy in ((-6, 0), (5, 2), (0, -3)) if full else ((0, 0),):
        out.append(circle((c[0] + dx, c[1] + dy), 2.4, POISON, INK, 0.8) + dot((c[0] + dx - 0.6, c[1] + dy - 0.7), 0.6, CREAM))
    d = f'M{c[0]:.1f},{c[1] - 4:.1f} q-4,-6 0,-12 q4,-6 0,-12'
    out.append(path(d, 'none', INK, 3.2) + path(d, 'none', POISON, 1.8))
    if full:
        d2 = f'M{c[0] + 8:.1f},{c[1] - 2:.1f} q-4,-6 0,-12 q4,-6 0,-14'
        out.append(path(d2, 'none', INK, 3) + path(d2, 'none', POISON, 1.6))
    return ''.join(out)


def fume_over():
    """The poison's fumes over a 2 x 2 field or timber yard that stands in it."""
    out = []
    for gx, gy in ((0.6, 0.6), (1.2, 1.0), (0.9, 1.5)):
        c = P(gx, gy)
        d = f'M{c[0]:.1f},{c[1]:.1f} q-6,-10 0,-20 q6,-10 0,-22 q-5,-8 0,-14'
        out.append(path(d, 'none', INK, 3.6, extra='opacity="0.8"') + path(d, 'none', POISON, 2.2))
        out.append(dot(polar(c, -90, 24), 1.2, PLUM))
    return ''.join(out)


def wheel(c, r):
    return F.wheel(c, r, 0)


def siege_workshop():
    """Siege workshop (3 x 3): an open shed on painted posts under a tiled roof, over a half-built
    wagon, with timber stacked by it."""
    out = [foot_mat(3, 3)]
    out.append(box(0.3, 0.3, 2.7, 2.7, 4, top=YARD, left=YEL, right=YEL_D, band=False))
    for gx, gy in ((0.5, 0.5), (2.5, 0.5), (2.5, 2.5), (0.5, 2.5)):
        a, b = up(P(gx, gy), 4), up(P(gx, gy), 40)
        out.append(line(a, b, INK, 4.4) + line(a, b, TURQ, 2.8) + line(a, b, CREAM, 1, 'stroke-dasharray="0 4"'))
    out.append(W.log_pile((0.6, 2.6)))
    cart = up(P(1.6, 1.7), 4)
    out.append(shape([(cart[0] - 22, cart[1] - 16), (cart[0] + 18, cart[1] - 16), (cart[0] + 18, cart[1] - 8), (cart[0] - 22, cart[1] - 8)],
                     YEL, 'dots', VERM, sw=1.3))
    out.append(wheel((cart[0] - 14, cart[1] - 4), 6) + wheel((cart[0] + 10, cart[1] - 4), 6))
    r, _ = roof(0.4, 0.4, 2.6, 2.6, 40, 22, ridge=0.6)
    out.append(r)
    return ''.join(out)


def wall_rubble():
    """A wall broken in a raid: a few dotted mud blocks and stones where it stood."""
    out = []
    for gx, gy, w in ((0.2, 0.35, 0.3), (0.55, 0.45, 0.25), (0.4, 0.6, 0.2)):
        out.append(box(gx, gy, gx + w, gy + 0.18, 5, top=YEL, left=YEL, right=YEL_D, band=False))
    for gx, gy, r in ((0.75, 0.3, 2.2), (0.25, 0.75, 1.8)):
        out.append(circle(P(gx, gy), r, STONE_L, INK, 1))
    return ''.join(out)


def blessed_wall(run='x'):
    """A wall Airavata blessed: taller and whitewashed with a turquoise band, yellow triangles and
    a row of small lamps."""
    h = 22
    out = W.wall_segment(run, body=WALL, side=WALL_S, top='#fff4dc', h=h, cap=YEL, mark=TURQ)
    x0, y0, x1, y1 = W.wall_box(run)
    out += line(up(P(x0, y1), h * 0.5), up(P(x1, y1), h * 0.5), INK, 3.6) + line(up(P(x0, y1), h * 0.5), up(P(x1, y1), h * 0.5), TURQ, 2.2)
    if run != 'c':
        out += line(up(P(x1, y1), h * 0.5), up(P(x1, y0), h * 0.5), INK, 3.6) + line(up(P(x1, y1), h * 0.5), up(P(x1, y0), h * 0.5), TURQ, 2.2)
    for t in ((0.5,) if run == 'c' else (0.25, 0.75)):
        q = up(lerp(P(x0, y1), P(x1, y0), t) if run == 'c' else lerp(P(x0, (y0 + y1) / 2), P(x1, (y0 + y1) / 2), t), h + 3)
        out += W.circle((q[0], q[1] + 2), 2.2, VERM, INK, 0.7) + flame((q[0], q[1]), 6, 2)
    return out


def plinth(w=2, h=2, z=8, top=YARD):
    out = box(0.15, 0.15, w - 0.15, h - 0.15, z, top=top, left=YEL, right=YEL_D, band=False)
    out += tri_band(up(P(0.15, h - 0.15), z), up(P(w - 0.15, h - 0.15), z), 2.6, VERM)
    out += tri_band(up(P(w - 0.15, h - 0.15), z), up(P(w - 0.15, 0.15), z), 2.6, VERM)
    return out


RING = 'stroke-dasharray="0 4" stroke-linecap="round"'


def ward(c, rx=34, ry=17, broken=False):
    """The beaded turquoise ward ring round a treasure: back and front halves, for drawing around
    it."""
    back = path(f'M{c[0] - rx:.1f},{c[1]:.1f} A{rx},{ry} 0 0 1 {c[0] + rx:.1f},{c[1]:.1f}', 'none', TURQ, 3, RING)
    front = path(f'M{c[0] - rx:.1f},{c[1]:.1f} A{rx},{ry} 0 0 0 {c[0] + rx:.1f},{c[1]:.1f}', 'none', TURQ, 3.2, RING)
    return back, front


def seven_headed_horse(c):
    """Uchchaihshravas the Gond way: a white horse with turquoise fish scales and a fan of seven
    heads ringed with yellow rays."""
    out = []
    neck = (c[0] + 24 * 1.4, c[1] - 30 * 1.4)
    for a in range(-170, 0, 15):
        out.append(poly([polar(neck, a - 4, 22), polar(neck, a, 31), polar(neck, a + 4, 22)], YEL, INK, 0.6))
    out.append(group(horse_patterned(), c[0], c[1], 1.4))
    for a in range(-150, -20, 20):
        tip = polar(neck, a, 18)
        out.append(line(neck, tip, INK, 4) + line(neck, tip, CREAM, 2.4))
        out.append(ellipse(tip, 5, 3.4, CREAM, INK, 0.9) + dot((tip[0] + 1.5, tip[1] - 0.5), 0.8))
    return ''.join(out)


def horse_patterned():
    """The horse treasure's body: the Gond horse with fish-scale patterns, since it is a treasure
    and not a fighter."""
    y = -20
    out = []
    for x0 in (-14, -8, 10, 16):
        out.append(shape([(x0 - 1.8, y + 4), (x0 + 1.8, y + 4), (x0 + 1.8, 0), (x0 - 1.8, 0)], CREAM, 'lines', TURQ, sw=1, s=0.6))
    body = [(-19, y - 3), (-6, y - 6), (16, y - 5), (21, y + 2), (14, y + 7), (-15, y + 7)]
    out.append(shape(body, CREAM, 'scale', TURQ, TURQ, 1.3, 2.2, 0.7, smooth=True))
    out.append(path(f'M-19,{y - 1} q-9,3 -10,13', 'none', INK, 3.4) + path(f'M-19,{y - 1} q-9,3 -10,13', 'none', YEL, 2))
    out.append(shape([(14, y - 4), (21, y - 19), (28, y - 18), (22, y + 2)], CREAM, 'scale', TURQ, sw=1.3, s=0.7))
    out.append(poly([(-6, y - 6), (8, y - 6), (6, y + 2), (-4, y + 2)], VERM, INK, 1))
    return ''.join(out)


def dais_horse():
    """The shore dais (3 x 3) with Uchchaihshravas staked on it, the horse treasure's raid target."""
    out = [plinth(3, 3, 8)]
    for gx, gy in ((0.6, 1.0), (2.2, 0.8), (1.0, 2.2)):
        q = up(P(gx, gy), 8)
        out.append(leaf((q[0] - 4, q[1]), (q[0] - 7, q[1] - 7), 1.6, LEAF, veins=False)
                   + leaf((q[0] - 4, q[1]), (q[0] - 1, q[1] - 7), 1.6, LEAF, veins=False))
    out.append(seven_headed_horse(up(P(1.5, 1.6), 8)))
    return ''.join(out)


def gem_on_altar():
    """The Kaustubha gem altar (2 x 2): the stepped plinth, a lotus holding the gem, a ward ring."""
    out = [plinth(2, 2, 8)]
    out.append(box(0.45, 0.45, 1.55, 1.55, 8, z0=8, top=WALL, left=TURQ, right=TURQ_D, band=False))
    c = up(P(1, 1), 16)
    back, front = ward(c)
    out.append(back + W.lotus((c[0], c[1] - 1)) + F.gem((c[0], c[1] - 20), 7) + front)
    return ''.join(out)


def wish_tree(base, h=70, r=36, fruit=VERM, bloom=False):
    """A big Gond tree for Parijata and Kalpavriksha: a thick patterned trunk, many branches ending
    in big patterned leaves, and flowers (Parijata) or fruit (Kalpavriksha) among them, a bird at
    the top."""
    trunk = [(base[0] - 6, base[1]), (base[0] - 3, base[1] - h * 0.55), (base[0] + 3, base[1] - h * 0.55), (base[0] + 6, base[1])]
    out = [poly(trunk, pat('vlines', BARK, BARK_D, 1.0), INK, 1.4)]
    crown = (base[0], base[1] - h * 0.62)
    cols = (LEAF, TURQ, LEAF_D, YEL, LEAF, TURQ_D, LEAF)
    tips = []
    for k, a in enumerate(range(-170, 10, 20)):
        tip = (crown[0] + r * math.cos(math.radians(a)), crown[1] + r * 0.8 * math.sin(math.radians(a)))
        root = (base[0], base[1] - h * (0.4 + 0.04 * (k % 4)))
        tips.append((k, root, tip))
        out.append(line(root, lerp(root, tip, 0.6), BARK_D, 1.8))
    for k, root, tip in sorted(tips, key=lambda q: -q[2][1]):
        out.append(leaf(lerp(root, tip, 0.5), tip, r * 0.16, cols[k % len(cols)]))
    for k, root, tip in tips:
        if k % 2 == 0:
            p = lerp(crown, tip, 0.8)
            if bloom:
                out.append(''.join(ellipse(polar((p[0], p[1] - 5), d, 2.2), 1.8, 1.3, CREAM, INK, 0.5) for d in range(0, 360, 72))
                           + circle((p[0], p[1] - 5), 1.5, VERM, INK, 0.5))
            else:
                out.append(circle((p[0], p[1] + 4), 3, fruit, INK, 0.8) + dot((p[0] - 0.8, p[1] + 3), 0.7, CREAM))
    out.append(songbird((crown[0] + 2, crown[1] - r * 0.8 - 2)))
    return ''.join(out)


def tree_on_altar(kind='parijata'):
    """A treasure tree on its warded altar: Parijata (flowers) or Kalpavriksha (fruit, taller)."""
    kalpa = kind == 'kalpa'
    out = [plinth(2, 2, 10)]
    c = up(P(1, 1), 10)
    back, front = ward(c, 40, 20)
    h, r = (110, 46) if kalpa else (80, 36)
    out.append(back + wish_tree(c, h, r, YEL if kalpa else VERM, bloom=not kalpa) + front)
    if kalpa:
        for a in (-150, -110, -70, -30):
            q = polar((c[0], c[1] - h * 0.62), a, r + 10, 0.8)
            out.append(poly([(q[0], q[1] - 4), (q[0] + 1.2, q[1] - 1.2), (q[0] + 4, q[1]), (q[0] + 1.2, q[1] + 1.2), (q[0], q[1] + 4),
                             (q[0] - 1.2, q[1] + 1.2), (q[0] - 4, q[1]), (q[0] - 1.2, q[1] - 1.2)], YEL, INK, 0.6))
    return ''.join(out)


def camp_tree():
    """Parijata planted in the deva camp (1 x 1), on a small whitewashed bed."""
    out = [box(0.1, 0.1, 0.9, 0.9, 6, top=WALL, left=WALL, right=WALL_S, band=False)]
    out.append(wish_tree(up(P(0.5, 0.5), 6), 66, 26, bloom=True))
    return ''.join(out)


def camp_kalpa():
    """Kalpavriksha planted in the camp (2 x 2), on a whitewashed bed with a vermilion edge."""
    out = [box(0.15, 0.15, 1.85, 1.85, 8, top=WALL, left=WALL, right=WALL_S, band=False)]
    out.append(tri_band(up(P(0.15, 1.85), 8), up(P(1.85, 1.85), 8), 2.6, VERM))
    out.append(tri_band(up(P(1.85, 1.85), 8), up(P(1.85, 0.15), 8), 2.6, VERM))
    out.append(wish_tree(up(P(1, 1), 8), 104, 44, YEL))
    return ''.join(out)


def ore_pit():
    """Ore pit (2 x 2): a dark pit with a painted wooden hoist over it and a heap of grey ore."""
    out = [foot_mat(2, 2)]
    out.append(poly([P(0.4, 0.4), P(1.5, 0.4), P(1.5, 1.5), P(0.4, 1.5)], pat('dots', BARK_D, BARK, 1.2), INK, 1.4))
    for gx in (0.5, 1.4):
        a, b = P(gx, 0.95), up(P(gx, 0.95), 36)
        out.append(line(a, b, INK, 4) + line(a, b, BARK, 2.4))
    a, b = up(P(0.5, 0.95), 36), up(P(1.4, 0.95), 36)
    out.append(line(a, b, INK, 4) + line(a, b, VERM, 2.4))
    out.append(line(up(P(0.95, 0.95), 36), up(P(0.95, 0.95), 14), INK, 1) + poly(
        [up(P(0.88, 0.95), 14), up(P(1.02, 0.95), 14), up(P(1.0, 0.95), 8), up(P(0.9, 0.95), 8)], YEL, INK, 1))
    for gx, gy, r in ((1.6, 1.7, 3.4), (1.75, 1.55, 3), (1.45, 1.8, 2.6), (1.65, 1.85, 2.4)):
        out.append(blob(up(P(gx, gy), 2), r, r, STONE, 'dots', STONE_L, sw=1, s=0.6))
    return ''.join(out)


def forge():
    """Forge (2 x 2): a hut with a dotted chimney breathing smoke rings, an anvil and a glowing
    hearth."""
    out = [foot_mat(2, 2)]
    out.append(box(0.3, 0.3, 1.2, 1.7, 30, door=None))
    out.append(box(0.45, 0.4, 0.85, 0.8, 70, top=BARK_D, left=STONE_L, right=STONE, band=False))
    top = up(P(0.65, 0.6), 70)
    for k in range(3):
        out.append(circle((top[0] + k * 4, top[1] - 8 - k * 9), 4 + k * 1.5, 'none', INK, 1.1)
                   + circle((top[0] + k * 4, top[1] - 8 - k * 9), 4 + k * 1.5, 'none', CREAM, 0.6, 'stroke-dasharray="0 2"'))
    r, _ = roof(0.3, 0.3, 1.7, 1.7, 30, 16, ridge=0.3)
    out.append(r)
    hearth = up(P(1.4, 1.4), 0)
    out.append(poly([(hearth[0] - 8, hearth[1]), (hearth[0] + 8, hearth[1]), (hearth[0] + 6, hearth[1] - 6), (hearth[0] - 6, hearth[1] - 6)], STONE, INK, 1.2))
    out.append(flame((hearth[0], hearth[1] - 6), 9, 4))
    anvil = up(P(1.7, 0.9), 0)
    out.append(poly([(anvil[0] - 8, anvil[1] - 10), (anvil[0] + 8, anvil[1] - 10), (anvil[0] + 4, anvil[1] - 6), (anvil[0] + 3, anvil[1]),
                     (anvil[0] - 3, anvil[1]), (anvil[0] - 4, anvil[1] - 6)], '#5c5a66', INK, 1.2))
    return ''.join(out)


def watchtower():
    """Watchtower (2 x 2): a tall frame of painted poles and cross-ties, a lookout under a tiled
    roof with a conch hung in it, and a flag on top."""
    out = [foot_mat(2, 2)]
    legs = ((0.35, 0.35), (1.65, 0.35), (1.65, 1.65), (0.35, 1.65))
    top_z = 120
    for gx, gy in legs:
        tg = (0.6 + (gx - 0.35) * 0.62, 0.6 + (gy - 0.35) * 0.62)
        a, b = P(gx, gy), up(P(*tg), top_z)
        out.append(line(a, b, INK, 4) + line(a, b, BARK, 2.4))
    for z, sh in ((30, 0.1), (60, 0.2), (90, 0.3)):
        a = up(P(0.35 + sh * 0.8, 1.65 - sh * 0.8), z)
        b = up(P(1.65 - sh * 0.8, 1.65 - sh * 0.8), z)
        c = up(P(1.65 - sh * 0.8, 0.35 + sh * 0.8), z)
        out.append(pline([a, b, c], INK, 3) + pline([a, b, c], YEL, 1.6))
        out.append(line(a, up(b, 30) if z < 90 else b, INK, 1))
    out.append(box(0.55, 0.55, 1.45, 1.45, 18, z0=top_z, band=False))
    r, apex = roof(0.5, 0.5, 1.5, 1.5, top_z + 30, 22)
    for gx, gy in ((0.6, 1.4), (1.4, 1.4), (1.4, 0.6)):
        a, b = up(P(gx, gy), top_z + 18), up(P(gx, gy), top_z + 30)
        out.append(line(a, b, INK, 2.8) + line(a, b, TURQ, 1.4))
    out.append(r + pennant(apex, 26))
    conch = up(P(1.2, 1.2), top_z + 26)
    out.append(path(f'M{conch[0] - 5:.1f},{conch[1]:.1f} q5,-7 10,0 q-5,5 -10,0 Z', CREAM, INK, 1))
    return ''.join(out)


def amrita_pot(c, s=1.0, glow=True):
    """The pot of amrita: a round pot painted in yellow and vermilion bands with dots, a lid, and
    a ring of rays when it glows."""
    out = []
    if glow:
        for a in range(0, 360, 30):
            out.append(poly([polar((c[0], c[1] - 10 * s), a - 6, 13 * s), polar((c[0], c[1] - 10 * s), a, 20 * s),
                             polar((c[0], c[1] - 10 * s), a + 6, 13 * s)], YEL, INK, 0.6))
    out.append(blob((c[0], c[1] - 9 * s), 10 * s, 9 * s, YEL, 'dots', VERM, sw=1.3, s=0.8 * s))
    out.append(line((c[0] - 9 * s, c[1] - 11 * s), (c[0] + 9 * s, c[1] - 11 * s), INK, 3.6 * s)
               + line((c[0] - 9 * s, c[1] - 11 * s), (c[0] + 9 * s, c[1] - 11 * s), VERM, 2.4 * s))
    out.append(poly([(c[0] - 5 * s, c[1] - 17 * s), (c[0] + 5 * s, c[1] - 17 * s), (c[0] + 3 * s, c[1] - 21 * s), (c[0] - 3 * s, c[1] - 21 * s)],
                    TURQ, INK, 1))
    out.append(circle((c[0], c[1] - 23 * s), 1.9 * s, YEL, INK, 0.7))
    return ''.join(out)


def amrita_altar():
    """The finale's warded altar (2 x 2) with the pot of amrita on it."""
    out = [plinth(2, 2, 8)]
    out.append(box(0.45, 0.45, 1.55, 1.55, 8, z0=8, top=WALL, left=TURQ, right=TURQ_D, band=False))
    c = up(P(1, 1), 16)
    back, front = ward(c, 36, 18)
    out.append(back + W.lotus((c[0], c[1] - 1)) + amrita_pot((c[0], c[1] - 6), 1.4) + front)
    return ''.join(out)


def camp_amrita(asura=False):
    """The pavilion (2 x 2) where the side holding the amrita keeps it: four posts, a domed roof
    and the pot inside. The asura pavilion is in night colours under a plum dome."""
    out = [box(0.15, 0.15, 1.85, 1.85, 8, top=NIGHT_L if asura else WALL, left=PLUM if asura else WALL,
               right=PLUM_D if asura else WALL_S, band=False)]
    post = BLOOD if asura else TURQ
    for gx, gy in ((1.65, 0.35), (1.65, 1.65), (0.35, 1.65)):
        a, b = up(P(gx, gy), 8), up(P(gx, gy), 58)
        out.append(line(a, b, INK, 4.4) + line(a, b, post, 2.8))
    c = up(P(1, 1), 8)
    out.append(amrita_pot(c, 1.3))
    top = up(P(1, 1), 58)
    out.append(poly([up(P(0.25, 1.75), 58), up(P(1.75, 1.75), 58), up(P(1.75, 0.25), 58), (top[0], top[1] - 4)],
                    NIGHT if asura else YEL, INK, 1.4))
    dome = f'M{top[0] - 40:.1f},{top[1]:.1f} Q{top[0]:.1f},{top[1] - 50:.1f} {top[0] + 40:.1f},{top[1]:.1f} Z'
    base_c, mark = (PLUM, MAG) if asura else (VERM, VERM_D)
    out.append(path(dome, pat('scale', base_c, mark, 1.5), INK, 1.6))
    out.append(line((top[0] - 40, top[1]), (top[0] + 40, top[1]), INK, 4) + line((top[0] - 40, top[1]), (top[0] + 40, top[1]), YEL, 2.4))
    out.append(circle((top[0], top[1] - 26), 3.2, BLOOD if asura else YEL, INK, 0.9))
    return ''.join(out)
