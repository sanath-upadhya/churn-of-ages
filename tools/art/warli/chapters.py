"""Warli drawings of the deva camp's buildings from chapters two to seven, the treasures on
their altars, and the map's poison."""
import math

from warli import camp as W
from warli import fighters as F
from warli.base import (GERU, GERU_D, GERU_DD, GERU_L, GERU_LL, GREEN, SAFFRON, WHITE, P, box, circle, dot, ellipse,
                        foot_mat, group, lerp, line, path, pennant, pline, polar, poly, roof, tree, up, zigzag)


def stable():
    """Stable (3 x 3): a hut with a ridged roof, a fenced yard and a horse tethered in it."""
    out = [foot_mat(3, 3)]
    out.append(box(0.4, 0.4, 2.6, 1.8, 24, door=0.6))
    r, apex = roof(0.4, 0.4, 2.6, 1.8, 24, 22, ridge=0.6)
    out.append(r + pennant(apex, 22))
    for gx in (0.3, 1.0, 1.7, 2.4):
        out.append(line(P(gx, 2.75), up(P(gx, 2.75), 10), WHITE, 1.4))
    out.append(line(up(P(0.3, 2.75), 8), up(P(2.4, 2.75), 8), WHITE, 1.2))
    p = P(2.0, 2.4)
    out.append(group(F.horse('idle'), p[0], p[1], 0.55))
    return ''.join(out)


def ritual_ground():
    """Ritual ground (2 x 2): a square fire altar with flames, four lamps at its corners and a
    saffron pennant: where tapas is gathered."""
    out = [foot_mat(2, 2)]
    out.append(box(0.55, 0.55, 1.45, 1.45, 8, top=GERU_D, band=False))
    c = up(P(1, 1), 8)
    for k, (dx, h) in enumerate(((-6, 14), (0, 22), (6, 14))):
        out.append(poly([(c[0] + dx - 4, c[1]), (c[0] + dx, c[1] - h), (c[0] + dx + 4, c[1])], SAFFRON, WHITE, 1.1))
    for gx, gy in ((0.25, 0.25), (1.75, 0.25), (1.75, 1.75), (0.25, 1.75)):
        q = P(gx, gy)
        out.append(line(q, up(q, 10), WHITE, 1.4) + poly([(q[0] - 2.5, q[1] - 10), (q[0], q[1] - 16), (q[0] + 2.5, q[1] - 10)], SAFFRON, WHITE, 0.8))
    out.append(pennant(P(0.3, 1.0), 40))
    return ''.join(out)


def poison_tile(state='edge'):
    """Halahala on a tile: a stain of dark poison with sickly bubbles and a curl of fume. 'edge'
    is a tile just reached, 'full' one fully covered."""
    full = state == 'full'
    pad = 0.05 if full else 0.25
    out = [poly([P(pad, pad), P(1 - pad, pad), P(1 - pad, 1 - pad), P(pad, 1 - pad)], '#3a2333', GREEN if full else WHITE, 1.2,
                extra='fill-opacity="0.85"')]
    c = P(0.5, 0.5)
    for dx, dy in ((-6, 0), (5, 2), (0, -3)) if full else ((0, 0),):
        out.append(circle((c[0] + dx, c[1] + dy), 2.2, GREEN, WHITE, 0.8))
    out.append(path(f'M{c[0]:.1f},{c[1] - 4:.1f} q-4,-6 0,-12 q4,-6 0,-12', 'none', GREEN, 1.6))
    if full:
        out.append(path(f'M{c[0] + 8:.1f},{c[1] - 2:.1f} q-4,-6 0,-12 q4,-6 0,-14', 'none', GREEN, 1.4))
    return ''.join(out)


def fume_over():
    """The poison's fumes over a 2 x 2 field or timber yard that stands in it."""
    out = []
    for gx, gy in ((0.6, 0.6), (1.2, 1.0), (0.9, 1.5)):
        c = P(gx, gy)
        out.append(path(f'M{c[0]:.1f},{c[1]:.1f} q-6,-10 0,-20 q6,-10 0,-22 q-5,-8 0,-14', 'none', GREEN, 2,
                        extra='opacity="0.9"'))
    return ''.join(out)


def wheel(c, r):
    return F.wheel(c, r, 0)


def siege_workshop():
    """Siege workshop (3 x 3): an open thatched shed on posts over a half-built wagon, with timber
    stacked by it."""
    out = [foot_mat(3, 3)]
    out.append(box(0.3, 0.3, 2.7, 2.7, 4, top=GERU, band=False))
    for gx, gy in ((0.5, 0.5), (2.5, 0.5), (2.5, 2.5), (0.5, 2.5)):
        out.append(line(up(P(gx, gy), 4), up(P(gx, gy), 40), WHITE, 2))
    out.append(W.log_pile((0.6, 2.6)))
    cart = up(P(1.6, 1.7), 4)
    out.append(poly([(cart[0] - 22, cart[1] - 16), (cart[0] + 18, cart[1] - 16), (cart[0] + 18, cart[1] - 8), (cart[0] - 22, cart[1] - 8)], GERU_L, WHITE, 1.4))
    out.append(wheel((cart[0] - 14, cart[1] - 4), 6) + wheel((cart[0] + 10, cart[1] - 4), 6))
    r, apex = roof(0.4, 0.4, 2.6, 2.6, 40, 22, ridge=0.6)
    out.append(r)
    return ''.join(out)


def wall_rubble():
    """A wall broken in a raid: a few mud blocks and stones where it stood."""
    out = []
    for gx, gy, w in ((0.2, 0.35, 0.3), (0.55, 0.45, 0.25), (0.4, 0.6, 0.2)):
        out.append(W.box(gx, gy, gx + w, gy + 0.18, 5, top=GERU_LL, left=GERU_L, right=GERU_D, band=False))
    for gx, gy, r in ((0.75, 0.3, 2.2), (0.25, 0.75, 1.8)):
        out.append(circle(P(gx, gy), r, GERU_L, WHITE, 1))
    return ''.join(out)


def blessed_wall(run='x'):
    """A wall Airavata blessed: taller, whitewashed, a saffron band and a row of small lamps."""
    h = 22
    out = W.wall_segment(run, body=WHITE, side='#d9ccb3', top='#ece2cc', h=h).replace(f'stroke="{WHITE}" stroke-width="1.1"', f'stroke="{SAFFRON}" stroke-width="1.6"')
    x0, y0, x1, y1 = W.wall_box(run)
    out += line(up(P(x0, y1), h * 0.5), up(P(x1, y1), h * 0.5), SAFFRON, 2.2)
    for t in ((0.5,) if run == 'c' else (0.25, 0.75)):
        q = up(lerp(P(x0, y1), P(x1, y0), t) if run == 'c' else lerp(P(x0, (y0 + y1) / 2), P(x1, (y0 + y1) / 2), t), h)
        out += poly([(q[0] - 2.5, q[1]), (q[0], q[1] - 7), (q[0] + 2.5, q[1])], SAFFRON, GERU_DD, 0.8)
    return out


def plinth(w=2, h=2, z=8, top=GERU):
    return box(0.15, 0.15, w - 0.15, h - 0.15, z, top=top, band=False)


def ward(c, rx=34, ry=17, broken=False):
    """The dotted ward ring round a treasure: back and front halves, for drawing around it."""
    back = path(f'M{c[0] - rx:.1f},{c[1]:.1f} A{rx},{ry} 0 0 1 {c[0] + rx:.1f},{c[1]:.1f}', 'none', WHITE, 2, extra='stroke-dasharray="2 4"')
    front = path(f'M{c[0] - rx:.1f},{c[1]:.1f} A{rx},{ry} 0 0 0 {c[0] + rx:.1f},{c[1]:.1f}', 'none', WHITE, 2.2, extra='stroke-dasharray="2 4"')
    return back, front


def seven_headed_horse(c):
    """Uchchaihshravas in Warli lines: a white horse with a fan of seven heads."""
    out = [group(F.horse('idle', WHITE, SAFFRON), c[0], c[1], 1.4)]
    neck = (c[0] + 24 * 1.4, c[1] - 30 * 1.4)
    for k, a in enumerate(range(-150, -20, 20)):
        tip = polar(neck, a, 18)
        out.append(line(neck, tip, WHITE, 2.2))
        out.append(ellipse(tip, 5, 3.4, WHITE, WHITE, 0.8) + dot((tip[0] + 1.5, tip[1] - 0.5), 0.8, GERU_DD))
    for a in range(-170, 0, 15):
        out.append(line(polar(neck, a, 24), polar(neck, a, 30), SAFFRON, 1.2))
    return ''.join(out)


def dais_horse():
    """The shore dais (3 x 3) with Uchchaihshravas staked on it, the horse treasure's raid target."""
    out = [plinth(3, 3, 8)]
    for gx, gy in ((0.6, 1.0), (2.2, 0.8), (1.0, 2.2)):
        out.append(path(f'M{P(gx, gy)[0] - 6:.1f},{up(P(gx, gy), 8)[1]:.1f} q3,-3 6,0 t6,0', 'none', WHITE, 1))
    out.append(seven_headed_horse(up(P(1.5, 1.6), 8)))
    return ''.join(out)


def gem_on_altar():
    """The Kaustubha gem altar (2 x 2): the stepped plinth, a lotus holding the gem, a ward ring."""
    out = [box(0.15, 0.15, 1.85, 1.85, 8, top=GERU, band=False)]
    out.append(box(0.45, 0.45, 1.55, 1.55, 8, z0=8, top=GERU_L, left=GERU_L, right=GERU_LL, band=False))
    c = up(P(1, 1), 16)
    back, front = ward(c)
    out.append(back + W.lotus((c[0], c[1] - 1)) + F.gem((c[0], c[1] - 20), 7) + front)
    return ''.join(out)


def wish_tree(base, h=70, r=36, fruit=SAFFRON, bloom=False):
    """A big Warli tree for Parijata and Kalpavriksha: a thick trunk, many branches, round leaves
    drawn as white rings, and saffron flowers or fruit among them."""
    out = [poly([(base[0] - 5, base[1]), (base[0] - 3, base[1] - h * 0.55), (base[0] + 3, base[1] - h * 0.55), (base[0] + 5, base[1])], GERU_D, WHITE, 1.4)]
    crown = (base[0], base[1] - h * 0.62)
    for k, a in enumerate(range(-170, 10, 20)):
        tip = (crown[0] + r * math.cos(math.radians(a)), crown[1] + r * 0.8 * math.sin(math.radians(a)))
        out.append(line((base[0], base[1] - h * (0.4 + 0.04 * (k % 4))), tip, WHITE, 1.3))
        for j in (0.5, 0.75, 1.0):
            p = lerp(crown, tip, j)
            out.append(circle(p, 3 if j < 1 else 3.6, GERU_L, WHITE, 1))
        if k % 2 == 0:
            p = lerp(crown, tip, 0.88)
            if bloom:
                out.append(''.join(dot(polar((p[0], p[1] - 5), d, 2.2), 1.3, WHITE) for d in range(0, 360, 72)) + dot((p[0], p[1] - 5), 1.2, SAFFRON))
            else:
                out.append(circle((p[0], p[1] + 4), 2.6, fruit, WHITE, 0.8))
    return ''.join(out)


def tree_on_altar(kind='parijata'):
    """A treasure tree on its warded altar: Parijata (flowers) or Kalpavriksha (fruit, taller)."""
    kalpa = kind == 'kalpa'
    out = [box(0.15, 0.15, 1.85, 1.85, 10, top=GERU, band=False)]
    c = up(P(1, 1), 10)
    back, front = ward(c, 40, 20)
    h, r = (110, 46) if kalpa else (80, 36)
    out.append(back + wish_tree(c, h, r, bloom=not kalpa) + front)
    if kalpa:
        for a in (-150, -110, -70, -30):
            q = polar((c[0], c[1] - h * 0.62), a, r + 10, 0.8)
            out.append(line((q[0], q[1] - 3), (q[0], q[1] + 3), SAFFRON, 1.2) + line((q[0] - 3, q[1]), (q[0] + 3, q[1]), SAFFRON, 1.2))
    return ''.join(out)


def camp_tree():
    """Parijata planted in the deva camp (1 x 1), on a small whitewashed bed."""
    out = [box(0.1, 0.1, 0.9, 0.9, 6, top=WHITE, left='#d9ccb3', right='#ece2cc', band=False)]
    out.append(wish_tree(up(P(0.5, 0.5), 6), 66, 26, bloom=True))
    return ''.join(out)


def camp_kalpa():
    """Kalpavriksha planted in the camp (2 x 2), on a whitewashed bed with a saffron edge."""
    out = [box(0.15, 0.15, 1.85, 1.85, 8, top=WHITE, left='#d9ccb3', right='#ece2cc', band=False)]
    out.append(line(up(P(0.15, 1.85), 4), up(P(1.85, 1.85), 4), SAFFRON, 2) + line(up(P(1.85, 1.85), 4), up(P(1.85, 0.15), 4), SAFFRON, 2))
    out.append(wish_tree(up(P(1, 1), 8), 104, 44))
    return ''.join(out)


def ore_pit():
    """Ore pit (2 x 2): a dark pit with a wooden hoist over it and a heap of grey ore."""
    out = [foot_mat(2, 2)]
    out.append(poly([P(0.4, 0.4), P(1.5, 0.4), P(1.5, 1.5), P(0.4, 1.5)], GERU_DD, WHITE, 1.4))
    for gx in (0.5, 1.4):
        out.append(line(P(gx, 0.95), up(P(gx, 0.95), 36), WHITE, 2))
    out.append(line(up(P(0.5, 0.95), 36), up(P(1.4, 0.95), 36), WHITE, 2))
    out.append(line(up(P(0.95, 0.95), 36), up(P(0.95, 0.95), 14), WHITE, 1) + poly(
        [up(P(0.88, 0.95), 14), up(P(1.02, 0.95), 14), up(P(1.0, 0.95), 8), up(P(0.9, 0.95), 8)], GERU_L, WHITE, 1))
    for gx, gy, r in ((1.6, 1.7, 3.4), (1.75, 1.55, 3), (1.45, 1.8, 2.6), (1.65, 1.85, 2.4)):
        out.append(circle(up(P(gx, gy), 2), r, '#8a8079', WHITE, 1))
    return ''.join(out)


def forge():
    """Forge (2 x 2): an open hut with a chimney breathing smoke, an anvil and a glowing hearth."""
    out = [foot_mat(2, 2)]
    out.append(box(0.3, 0.3, 1.2, 1.7, 30, door=None))
    out.append(box(0.45, 0.4, 0.85, 0.8, 70, top=GERU_D, left=GERU_L, right=GERU_LL, band=False))
    top = up(P(0.65, 0.6), 70)
    for k in range(3):
        out.append(circle((top[0] + k * 4, top[1] - 8 - k * 9), 4 + k * 1.5, 'none', WHITE, 1.2))
    r, _ = roof(0.3, 0.3, 1.7, 1.7, 30, 16, ridge=0.3)
    out.append(r)
    hearth = up(P(1.4, 1.4), 0)
    out.append(poly([(hearth[0] - 8, hearth[1]), (hearth[0] + 8, hearth[1]), (hearth[0] + 6, hearth[1] - 6), (hearth[0] - 6, hearth[1] - 6)], GERU_DD, WHITE, 1.2))
    out.append(poly([(hearth[0] - 4, hearth[1] - 6), (hearth[0], hearth[1] - 14), (hearth[0] + 4, hearth[1] - 6)], SAFFRON, WHITE, 0.9))
    anvil = up(P(1.7, 0.9), 0)
    out.append(poly([(anvil[0] - 8, anvil[1] - 10), (anvil[0] + 8, anvil[1] - 10), (anvil[0] + 4, anvil[1] - 6), (anvil[0] + 3, anvil[1]), (anvil[0] - 3, anvil[1]), (anvil[0] - 4, anvil[1] - 6)], '#8a8079', WHITE, 1.2))
    return ''.join(out)


def watchtower():
    """Watchtower (2 x 2): a tall frame of poles and cross-ties, a thatched lookout with a conch
    hung in it, and a saffron flag on top."""
    out = [foot_mat(2, 2)]
    legs = ((0.35, 0.35), (1.65, 0.35), (1.65, 1.65), (0.35, 1.65))
    top_z = 120
    for gx, gy in legs:
        tg = (0.6 + (gx - 0.35) * 0.62, 0.6 + (gy - 0.35) * 0.62)
        out.append(line(P(gx, gy), up(P(*tg), top_z), WHITE, 2.2))
    for z, sh in ((30, 0.1), (60, 0.2), (90, 0.3)):
        a = up(P(0.35 + sh * 0.8, 1.65 - sh * 0.8), z)
        b = up(P(1.65 - sh * 0.8, 1.65 - sh * 0.8), z)
        c = up(P(1.65 - sh * 0.8, 0.35 + sh * 0.8), z)
        out.append(pline([a, b, c], WHITE, 1.2))
        out.append(line(a, up(b, 30) if z < 90 else b, WHITE, 0.8))
    out.append(box(0.55, 0.55, 1.45, 1.45, 18, z0=top_z, top=GERU, band=False))
    r, apex = roof(0.5, 0.5, 1.5, 1.5, top_z + 30, 22)
    for gx, gy in ((0.6, 1.4), (1.4, 1.4), (1.4, 0.6)):
        out.append(line(up(P(gx, gy), top_z + 18), up(P(gx, gy), top_z + 30), WHITE, 1.4))
    out.append(r + pennant(apex, 26))
    conch = up(P(1.2, 1.2), top_z + 26)
    out.append(path(f'M{conch[0] - 5:.1f},{conch[1]:.1f} q5,-7 10,0 q-5,5 -10,0 Z', WHITE, GERU_DD, 1))
    return ''.join(out)


def amrita_pot(c, s=1.0, glow=True):
    """The pot of amrita: a round white pot with a saffron band and lid, glowing when held."""
    out = []
    if glow:
        for a in range(0, 360, 30):
            out.append(line(polar((c[0], c[1] - 10 * s), a, 14 * s), polar((c[0], c[1] - 10 * s), a, 19 * s), SAFFRON, 1.2))
    out.append(ellipse((c[0], c[1] - 9 * s), 10 * s, 9 * s, WHITE, GERU_DD, 1.4))
    out.append(line((c[0] - 9 * s, c[1] - 11 * s), (c[0] + 9 * s, c[1] - 11 * s), SAFFRON, 2.2 * s))
    out.append(poly([(c[0] - 5 * s, c[1] - 17 * s), (c[0] + 5 * s, c[1] - 17 * s), (c[0] + 3 * s, c[1] - 21 * s), (c[0] - 3 * s, c[1] - 21 * s)], SAFFRON, GERU_DD, 1))
    out.append(dot((c[0], c[1] - 23 * s), 1.8 * s, SAFFRON))
    return ''.join(out)


def amrita_altar():
    """The finale's warded altar (2 x 2) with the pot of amrita on it."""
    out = [box(0.15, 0.15, 1.85, 1.85, 8, top=GERU, band=False)]
    out.append(box(0.45, 0.45, 1.55, 1.55, 8, z0=8, top=GERU_L, left=GERU_L, right=GERU_LL, band=False))
    c = up(P(1, 1), 16)
    back, front = ward(c, 36, 18)
    out.append(back + W.lotus((c[0], c[1] - 1)) + amrita_pot((c[0], c[1] - 6), 1.4) + front)
    return ''.join(out)


def camp_amrita(asura=False):
    """The pavilion (2 x 2) where the side holding the amrita keeps it: four posts, a domed roof
    and the pot inside."""
    from warli.base import CHAR, CHAR_L
    out = [box(0.15, 0.15, 1.85, 1.85, 8, top=GERU_D if asura else WHITE, left=CHAR if asura else '#d9ccb3',
               right=CHAR_L if asura else '#ece2cc', band=False)]
    for gx, gy in ((0.35, 0.35), (1.65, 0.35), (1.65, 1.65), (0.35, 1.65)):
        if (gx, gy) == (0.35, 0.35):
            continue
        out.append(line(up(P(gx, gy), 8), up(P(gx, gy), 58), WHITE, 2.2))
    c = up(P(1, 1), 8)
    out.append(amrita_pot(c, 1.3))
    top = up(P(1, 1), 58)
    dome = f'M{top[0] - 40:.1f},{top[1]:.1f} Q{top[0]:.1f},{top[1] - 50:.1f} {top[0] + 40:.1f},{top[1]:.1f} Z'
    out.append(poly([up(P(0.25, 1.75), 58), up(P(1.75, 1.75), 58), up(P(1.75, 0.25), 58), (top[0], top[1] - 4)], CHAR if asura else SAFFRON, WHITE, 1.4))
    out.append(path(dome, CHAR if asura else GERU_D, WHITE, 1.6))
    for k in range(1, 7):
        x = top[0] - 40 + k * 80 / 7
        out.append(line((x, top[1]), (top[0], top[1] - 36), WHITE, 0.8))
    out.append(dot((top[0], top[1] - 40), 3, CHAR if asura else SAFFRON))
    return ''.join(out)
