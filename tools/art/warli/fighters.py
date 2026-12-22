"""Warli drawings of every fighter, beast and raid effect: deva troops in white with a saffron
sash, asuras in charcoal outlined in white, the two champions, the siege machines and Airavata.

Each is drawn with the feet (or wheels) at (0, 0), in the units of its Pattachitra twin, which
the exporter shrinks to map size the same way.
"""
import math

from warli.base import (CHAR, CHAR_L, FIGURE, GERU_D, GERU_DD, GERU_L, GERU_LL, SAFFRON, WHITE, circle, dot,
                        ellipse, figure, group, head_top, lerp, line, path, pline, polar, poly, shadow)

SH = -38  # a figure's shoulder line, before scaling


def arms(back, front):
    """Two arms as (elbow, hand) pairs from the shoulders, in unscaled units."""
    return [((-8, SH + 1), back[0], back[1]), ((8, SH + 1), front[0], front[1])]


DOWN_BACK = ((-12, SH + 9), (-11, SH + 17))


def horns(top, color=WHITE, h=6):
    return (path(f'M-4,{top + 4:.1f} q-5,-2 -5,{-h}', 'none', color, 1.7)
            + path(f'M4,{top + 4:.1f} q5,-2 5,{-h}', 'none', color, 1.7))


def gem(c, r=3.2):
    """The Kaustubha gem worn on the chest: a white stone with a saffron heart and short rays."""
    out = [poly([(c[0], c[1] - r), (c[0] + r * 0.8, c[1]), (c[0], c[1] + r), (c[0] - r * 0.8, c[1])], WHITE, SAFFRON, 1)]
    out.append(dot(c, r * 0.35, SAFFRON))
    for a in (-150, -90, -30, 30, 150):
        out.append(line(polar(c, a, r + 1.5), polar(c, a, r + 3.5), SAFFRON, 0.9))
    return ''.join(out)


# ---------------------------------------------------------------- deva troops

def guardian(pose='idle'):
    if pose == 'attack':
        a = arms(((-14, SH + 6), (-18, SH + 2)), ((13, SH + 7), (14, SH + 14)))
    else:
        a = arms(DOWN_BACK, ((13, SH + 7), (14, SH + 14)))
    body, (hb, hf) = figure(pose, WHITE, SAFFRON, arms=a)
    tip = (hb[0] - 4, hb[1] - 38) if pose != 'attack' else (hb[0] - 30, hb[1] - 14)
    butt = (hb[0] + 2, hb[1] + 22) if pose != 'attack' else (hb[0] + 18, hb[1] + 8)
    d = (tip[0] - butt[0], tip[1] - butt[1])
    n = math.hypot(*d)
    ux, uy = d[0] / n, d[1] / n
    spear = line(butt, tip, WHITE, 1.6) + poly(
        [tip, (tip[0] - ux * 7 - uy * 2.6, tip[1] - uy * 7 + ux * 2.6), (tip[0] - ux * 7 + uy * 2.6, tip[1] - uy * 7 - ux * 2.6)],
        WHITE, WHITE, 0.8)
    sc = (hf[0] + 2, hf[1] - 2)
    shield = circle(sc, 9, GERU_L, WHITE, 1.8) + circle(sc, 3.2, SAFFRON, WHITE, 1)
    shield += ''.join(dot(polar(sc, k * 45, 6.2), 0.8) for k in range(8))
    return shadow(12) + spear + body + shield


def sky_archer(pose='idle'):
    draw = pose == 'attack'
    a = arms(((-14, SH - 2), (-19, SH - 4)), ((4, SH - 1), (-2, SH + 4)) if draw else ((10, SH - 1), (12, SH + 4)))
    body, (hb, hf) = figure(pose, WHITE, SAFFRON, arms=a)
    c = hb
    bow = path(f'M{c[0] + 4:.1f},{c[1] - 21:.1f} Q{c[0] - 12:.1f},{c[1]:.1f} {c[0] + 4:.1f},{c[1] + 21:.1f}', 'none', WHITE, 2)
    mid = hf if draw else (c[0] + 4, c[1])
    string = pline([(c[0] + 4, c[1] - 21), mid, (c[0] + 4, c[1] + 21)], WHITE, 0.9)
    arrow = (line((hf[0] + 4, hf[1]), (c[0] - 15, c[1] - 1), SAFFRON, 1.6)
             + poly([(c[0] - 15, c[1] - 1), (c[0] - 10, c[1] - 4), (c[0] - 10, c[1] + 2)], SAFFRON, WHITE, 0.7)) if draw else ''
    quiver = line((-4, SH * FIGURE - 4), (-13, SH * FIGURE + 18), SAFFRON, 3.6)
    return shadow(10) + quiver + body + bow + string + arrow


def vira(pose='idle', with_gem=False):
    """Vira, the deva champion: larger than a troop, a saffron chest, a crown of rays and the
    fire javelin of the Agneyastra."""
    s = 1.45
    up_ = pose in ('attack', 'astra')
    a = arms(((-12, SH + 9), (-10, SH + 17)), ((14, SH - 4), (15, SH - 8)) if up_ else ((13, SH + 8), (15, SH + 15)))
    body, (hb, hf) = figure(pose, WHITE, SAFFRON, s=s, arms=a)
    ht = head_top(s)
    crown = ''.join(line(polar((0, ht + 4), deg, 4), polar((0, ht + 4), deg, 10), SAFFRON, 1.8) for deg in range(-160, -10, 25))
    tip = (hf[0] + 9, hf[1] - 18) if up_ else (hf[0] + 2, hf[1] - 38)
    jav = line((hf[0] - 3, hf[1] + 14), tip, WHITE, 2)
    flame = ''
    if pose == 'astra':
        flame = poly([tip, (tip[0] - 6, tip[1] + 8), (tip[0], tip[1] - 12), (tip[0] + 6, tip[1] + 8)], SAFFRON, WHITE, 1.2)
    elif up_:
        flame = poly([tip, (tip[0] - 3, tip[1] + 6), (tip[0], tip[1] - 6), (tip[0] + 3, tip[1] + 6)], SAFFRON, WHITE, 1)
    out = shadow(13) + crown + body + jav + flame
    if with_gem:
        out += gem((0, -31 * s), 4.5)
    return out


# ---------------------------------------------------------------- asura troops

def danava(pose='idle'):
    """Danava warrior: charcoal triangles outlined in white, horns, a curved blade."""
    if pose == 'attack':
        a = arms(DOWN_BACK, ((13, SH - 6), (10, SH - 16)))
    else:
        a = arms(DOWN_BACK, ((13, SH + 8), (15, SH + 15)))
    body, (hb, hf) = figure(pose, CHAR, None, arms=a)
    ang = -70 if pose == 'attack' else -40
    tip = polar(hf, ang, 24)
    blade = path(f'M{hf[0]:.1f},{hf[1]:.1f} Q{tip[0] + 7:.1f},{(hf[1] + tip[1]) / 2:.1f} {tip[0]:.1f},{tip[1]:.1f}', 'none', WHITE, 2.6)
    return shadow(12) + body + horns(head_top()) + blade


def daitya(pose='idle'):
    """Daitya slinger: charcoal figure with spiky hair, whirling a sling."""
    throw = pose == 'attack'
    a = arms(DOWN_BACK, ((12, SH - 6), (8, SH - 12)) if not throw else ((14, SH - 2), (20, SH - 6)))
    body, (hb, hf) = figure(pose, CHAR, None, arms=a)
    ht = head_top()
    spikes = ''.join(line((x, ht + 2), (x * 1.6, ht - 4), WHITE, 1.3) for x in (-3, 0.01, 3))
    if throw:
        sling = line(hf, (hf[0] + 10, hf[1] - 3), WHITE, 1) + dot((hf[0] + 12, hf[1] - 3), 2.4)
    else:
        sling = (ellipse((hf[0], hf[1] - 4), 9, 3, 'none', WHITE, 0.9, extra='stroke-dasharray="2 2"')
                 + dot((hf[0] + 9, hf[1] - 4), 2.4))
    return shadow(10) + body + spikes + sling


def durjaya(pose='idle', with_gem=False):
    """Durjaya, the asura champion: a big charcoal figure with a cape, horns and a mace, and the
    whirl of the wind astra over his head when he looses it."""
    s = 2.0
    up_ = pose in ('attack', 'astra')
    a = arms(DOWN_BACK, ((14, SH - 6), (14, SH - 16)) if up_ else ((13, SH + 6), (16, SH + 12)))
    cape = poly([(-11 * s, SH * s + 2), (11 * s, SH * s + 2), (16 * s, -4), (-16 * s, -4)], GERU_DD, WHITE, 1.2)
    body, (hb, hf) = figure(pose, CHAR, None, s=s, arms=a)
    ht = head_top(s)
    mace_head = polar(hf, -60 if up_ else -20, 20)
    mace = line(hf, mace_head, WHITE, 2.4) + circle(mace_head, 6, CHAR, WHITE, 1.6) + ''.join(
        dot(polar(mace_head, k * 60, 6.5), 1.2) for k in range(6))
    out = shadow(18) + cape + body + horns(ht, h=10) + mace
    if with_gem:
        out += gem((0, -31 * s), 4)
    if pose == 'astra':
        c = (0, ht - 14)
        out += path(f'M{c[0] - 14:.1f},{c[1]:.1f} a14,6 0 1 1 28,0 a10,4 0 1 1 -20,0 a6,2.5 0 1 1 12,0', 'none', WHITE, 1.6)
    return out


# ---------------------------------------------------------------- riders and machines

def horse(gait='idle', coat=WHITE, mark=SAFFRON):
    """A Warli horse: a long body, a curved neck, stick legs. Feet at (0, 0), about 46 long."""
    out = []
    y = -20
    sw = {'idle': 0, 'gallop1': 6, 'gallop2': -6, 'charge': 8}.get(gait, 0)
    for x0, d in ((-14, sw), (-8, -sw), (10, sw), (16, -sw)):
        out.append(pline([(x0, y + 4), (x0 + d * 0.5, y + 12), (x0 + d, 0)], WHITE, 1.9))
    out.append(poly([(-18, y - 2), (18, y - 4), (20, y + 4), (-16, y + 6)], coat, WHITE, 1.4))
    out.append(path(f'M-18,{y} q-8,4 -10,12', 'none', WHITE, 1.7))
    out.append(poly([(16, y - 3), (24, y - 18), (31, y - 16), (22, y + 1)], coat, WHITE, 1.4))
    out.append(poly([(24, y - 18), (34, y - 13), (31, y - 10)], coat, WHITE, 1.2))
    out.append(line((23, y - 17), (21, y - 22), WHITE, 1.2))
    for k in range(4):
        out.append(dot((-10 + k * 7, y + 1), 1.0, mark))
    return ''.join(out)


def rider(fill, accent, weapon):
    """A seated rider for a horse, legs astride: returns (svg, front hand)."""
    body, (hb, hf) = figure('idle', fill, accent, s=0.8,
                            legs=[((-4, -17), (2, -10), (0, -4)), ((4, -17), (9, -10), (6, -4))],
                            arms=[((-8, SH + 1), (-12, SH + 8), (-12, SH + 14)), ((8, SH + 1), (16, SH - 2), weapon)])
    return body, hf


GAITS = {'idle': 'idle', 'walk1': 'gallop1', 'walk2': 'gallop2', 'attack': 'charge'}


def gandharva_rider(pose='idle'):
    """A Gandharva rider on a white horse, lance couched, saffron pennant."""
    s = 1.3
    g = GAITS.get(pose, pose)
    body, hf = rider(WHITE, SAFFRON, (24, SH - 8) if g == 'charge' else (22, SH - 14))
    tip = (hf[0] + (24 if g == 'charge' else 18), hf[1] - (6 if g == 'charge' else 18))
    lance = line((hf[0] - 16, hf[1] + 10), tip, WHITE, 1.4) + poly([tip, (tip[0] - 7, tip[1] + 1), (tip[0] - 3, tip[1] + 5)], SAFFRON, WHITE, 0.8)
    inner = horse(g) + group(body + lance, -2, -18)
    return shadow(22) + group(inner, s=s)


def night_raider(pose='idle'):
    """An asura night raider: charcoal rider on a charcoal horse, holding a burning torch."""
    s = 1.3
    g = GAITS.get(pose, pose)
    body, hf = rider(CHAR, None, (20, SH - 16) if g != 'charge' else (24, SH - 6))
    flame_at = (hf[0] + 2, hf[1] - 8)
    torch = line(hf, flame_at, WHITE, 1.6) + poly(
        [(flame_at[0] - 3.5, flame_at[1]), (flame_at[0], flame_at[1] - 11), (flame_at[0] + 3.5, flame_at[1])], SAFFRON, WHITE, 0.9)
    inner = horse(g, CHAR, SAFFRON) + group(body + torch, -2, -18)
    return shadow(22) + group(inner, s=s)


def wheel(c, r, turn=0.0, fill=GERU_L):
    out = [circle(c, r, fill, WHITE, 1.6)]
    for k in range(4):
        a = turn + k * 45
        out.append(line(polar(c, a, r), polar(c, a + 180, r), WHITE, 1))
    out.append(dot(c, 1.4))
    return ''.join(out)


def gaja_ram(pose='idle'):
    """The Gaja ram: a canopied wagon on four wheels pushing an elephant-headed ram."""
    turn = {'idle': 0, 'walk1': 22, 'walk2': -22, 'attack': 0}[pose]
    push = 6 if pose == 'attack' else 0
    out = [shadow(30)]
    out.append(poly([(-44, -30), (36, -30), (36, -14), (-44, -14)], GERU_L, WHITE, 1.6))
    out.append(''.join(poly([(x, -30), (x + 5, -24), (x + 10, -30)], WHITE, WHITE, 0.6) for x in range(-42, 34, 10)))
    for x in (-40, 32):
        out.append(line((x, -30), (x, -52), WHITE, 1.6))
    out.append(poly([(-46, -52), (38, -52), (28, -64), (-36, -64)], GERU_D, WHITE, 1.6))
    out.append(''.join(line((x, -52), (x + 6, -64), WHITE, 0.8) for x in range(-40, 32, 8)))
    out.append(poly([(-4, -64), (0, -72), (4, -64)], SAFFRON, WHITE, 1))
    # The ram beam and its elephant head.
    hx = 44 + push
    out.append(line((30, -22), (hx, -22), WHITE, 4) + line((30, -22), (hx, -22), GERU_DD, 2))
    out.append(ellipse((hx + 6, -26), 8, 7, WHITE, WHITE, 1.2) + path(f'M{hx + 12:.1f},-24 q6,4 2,12', 'none', WHITE, 2.4))
    out.append(dot((hx + 6, -28), 1, GERU_DD) + line((hx + 10, -21), (hx + 14, -19), SAFFRON, 1.6))
    for x in (-32, -10, 12, 28):
        out.append(wheel((x, -7), 7, turn))
    return ''.join(out)


def ashma_yantra(pose='idle'):
    """The asura stone-thrower: a charcoal catapult on wheels, its arm cocked or flung."""
    turn = {'idle': 0, 'walk1': 22, 'walk2': -22, 'attack': 0}[pose]
    out = [shadow(26)]
    out.append(poly([(-30, -22), (28, -22), (28, -14), (-30, -14)], CHAR, WHITE, 1.6))
    out.append(pline([(-18, -22), (-4, -48), (10, -22)], WHITE, 1.8))
    pivot = (-4, -44)
    if pose == 'attack':
        tip = polar(pivot, -70, 44)
    else:
        tip = polar(pivot, -165, 40)
    out.append(line(pivot, tip, WHITE, 3) + line(pivot, tip, CHAR_L, 1.4))
    out.append(path(f'M{tip[0] - 5:.1f},{tip[1]:.1f} q5,6 10,0', 'none', WHITE, 1.6))
    if pose != 'attack':
        out.append(circle((tip[0], tip[1] + 1), 3.4, GERU_DD, WHITE, 1.2))
    out.append(horns(-20, WHITE, 5).replace('M-4', 'M16').replace('M4', 'M24'))
    for x in (-22, 20):
        out.append(wheel((x, -7), 7, turn, CHAR))
    return ''.join(out)


def flying_stone(frame=0):
    """A thrown stone in flight (frame 0), and the scatter of pebbles where it lands (frame 1)."""
    if frame == 1:
        out = [ellipse((0, 2), 14, 5, GERU_DD, 'none', 0, extra='opacity="0.5"')]
        for dx, dy, r in ((-9, 0, 3.2), (-2, -3, 3.8), (6, 0, 3), (11, 3, 2.4), (-5, 4, 2.6), (2, 4, 2.8)):
            out.append(circle((dx, dy), r, GERU_DD, WHITE, 1.2))
        for a in (-150, -110, -70, -30):
            out.append(line(polar((0, -2), a, 9), polar((0, -2), a, 15), WHITE, 1.2))
        return ''.join(out)
    out = []
    for k, dy in enumerate((-4, 0, 4)):
        out.append(line((-30 + k * 3, dy - 2), (-8, dy - 1), WHITE, 1, extra='opacity="0.8"'))
    c = (0, 0)
    out.append(circle(c, 5.5, GERU_DD, WHITE, 1.6))
    a = frame * 60
    out.append(line(polar(c, a, 2), polar(c, a + 180, 2), WHITE, 1))
    return ''.join(out)


def airavata(pose='idle'):
    """Airavata, the white elephant, in Warli lines: a deep body on pillar legs, a saffron-edged
    saddle cloth, tusks and a long trunk, raised when he trumpets."""
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'trumpet': 0}[pose]
    out = [shadow(34)]
    y = -30
    for x0, d in ((-28, step), (-16, -step), (14, step), (26, -step)):
        out.append(poly([(x0 - 4, y), (x0 + 4, y), (x0 + 4 + d * 0.4, 0), (x0 - 4 + d * 0.4, 0)], WHITE, WHITE, 1.2))
        out.append(line((x0 - 4 + d * 0.4, -3), (x0 + 4 + d * 0.4, -3), GERU_DD, 1))
    body = (f'M-38,{y + 4} Q-40,{y - 40} -4,{y - 44} Q30,{y - 46} 36,{y - 20} L38,{y + 2} Q0,{y + 10} -38,{y + 4} Z')
    out.append(path(body, WHITE, WHITE, 1.4))
    out.append(path(f'M-38,{y - 16} q-8,6 -6,18', 'none', WHITE, 1.6))
    cloth = poly([(-24, y - 40), (14, y - 42), (16, y - 6), (-22, y - 4)], SAFFRON, GERU_DD, 1.6)
    out.append(cloth)
    out.append(''.join(poly([(x, y - 6), (x + 3, y - 1), (x + 6, y - 6)], GERU_DD, GERU_DD, 0.5) for x in range(-22, 14, 6)))
    out.append(poly([(-14, y - 32), (6, y - 33), (7, y - 16), (-12, y - 15)], GERU_D, WHITE, 1.2))
    # Head, ear, eye, tusk, trunk.
    hc = (40, y - 26)
    out.append(ellipse(hc, 14, 16, WHITE, WHITE, 1.2))
    out.append(path(f'M{hc[0] - 10},{hc[1] - 10} q-14,6 -6,24 q8,-2 8,-14', GERU_L, WHITE, 1.2))
    out.append(dot((hc[0] + 5, hc[1] - 4), 1.3, GERU_DD))
    out.append(poly([(hc[0] - 6, hc[1] - 22), (hc[0], hc[1] - 30), (hc[0] + 6, hc[1] - 22)], SAFFRON, GERU_DD, 1))
    if pose == 'trumpet':
        out.append(path(f'M{hc[0] + 8},{hc[1] + 4} q14,-10 10,-32 q-2,-8 4,-12', 'none', WHITE, 6))
        out.append(path(f'M{hc[0] + 8},{hc[1] + 4} q14,-10 10,-32 q-2,-8 4,-12', 'none', GERU_DD, 1, extra='stroke-dasharray="1 4"'))
        for a in (-70, -40, -100):
            out.append(line(polar((hc[0] + 22, hc[1] - 44), a, 4), polar((hc[0] + 22, hc[1] - 44), a, 9), WHITE, 1.2))
    else:
        out.append(path(f'M{hc[0] + 8},{hc[1] + 4} q10,10 6,26 q-2,4 3,6', 'none', WHITE, 6))
        out.append(path(f'M{hc[0] + 8},{hc[1] + 4} q10,10 6,26 q-2,4 3,6', 'none', GERU_DD, 1, extra='stroke-dasharray="1 4"'))
    out.append(path(f'M{hc[0] + 2},{hc[1] + 10} q14,4 18,-4', 'none', WHITE, 2.6))
    return ''.join(out)


# ---------------------------------------------------------------- astra effects

BLAST_RX = (10, 36, 44)   # artManifest BLAST_RING_RX: the game reads these radii
GUST_RX = (12, 40, 46)    # artManifest GUST_RING_RX


def blast(frame):
    """The Agneyastra's blast, centred on (0, 0): a dotted ring of fire with flame petals."""
    rx = BLAST_RX[frame]
    ry = rx * 0.5
    out = [ellipse((0, 0), rx, ry, SAFFRON, WHITE, 1.4, extra='fill-opacity="0.3" stroke-dasharray="3 3"')]
    n = 6 + frame * 3
    for k in range(n):
        a = math.radians(k * 360 / n + frame * 9)
        bx, by = rx * math.cos(a), ry * math.sin(a)
        h = 8 + frame * 5
        out.append(poly([(bx - 3, by), (bx, by - h), (bx + 3, by)], SAFFRON, WHITE, 1))
    return ''.join(out)


def gust(frame):
    """Durjaya's wind astra, centred on (0, 0): a white whirl drawn in Warli spiral lines."""
    rx = GUST_RX[frame]
    ry = rx * 0.5
    out = [ellipse((0, 0), rx, ry, 'none', WHITE, 1.4, extra='stroke-dasharray="4 3"')]
    for k in range(3):
        r = rx * (0.8 - k * 0.22)
        a0 = frame * 40 + k * 120
        p1 = (r * math.cos(math.radians(a0)), r * 0.5 * math.sin(math.radians(a0)))
        p2 = (-r * math.cos(math.radians(a0)), -r * 0.5 * math.sin(math.radians(a0)))
        out.append(path(f'M{p1[0]:.1f},{p1[1]:.1f} A{r:.1f},{r * 0.5:.1f} 0 0 1 {p2[0]:.1f},{p2[1]:.1f}', 'none', WHITE, 1.8))
    for k in range(5):
        p = (rx * 0.9 * math.cos(math.radians(k * 72 + frame * 25)), rx * 0.45 * math.sin(math.radians(k * 72 + frame * 25)) - 6)
        out.append(path(f'M{p[0] - 3:.1f},{p[1]:.1f} q3,-4 6,0', 'none', WHITE, 1.2))
    return ''.join(out)
