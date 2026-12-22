"""Gond drawings of every fighter, beast and raid effect: deva troops in yellow and vermilion with
a turquoise halo, asuras in night blue and plum with bone horns, the two champions, the siege
machines and Airavata.

Fighters are flat colour with a coloured rim and no fill patterns, so they read at map size. The
big pieces (Airavata, the siege machines) keep their Gond patterns.

Each is drawn with the feet (or wheels) at (0, 0), in the units of its Pattachitra twin, which
the exporter shrinks to map size the same way.
"""
import math

from gond.base import (BARK, BARK_D, BLOOD, BLUE, BONE, CREAM, FIGURE, INK, LEAF, MAG, NIGHT, NIGHT_D, NIGHT_L, PLUM,
                       PLUM_D, TURQ, TURQ_D, VERM, VERM_D, WALL, YEL, YEL_D, asura_horns, blob, circle, dot,
                       ellipse, figure, group, head_top, leaf, lerp, limbs, line, pat, path, pline, polar, poly, shadow,
                       shape, tri_band)

SH = -38  # a figure's shoulder line, before scaling


def arms(back, front):
    """Two arms as (elbow, hand) pairs from the shoulders, in unscaled units."""
    return [((-8, SH + 1), back[0], back[1]), ((8, SH + 1), front[0], front[1])]


DOWN_BACK = ((-12, SH + 9), (-11, SH + 17))


def horns(top, color=BONE, h=6):
    """Bone horns over a head whose top is at y = top (for the machines and odd heads)."""
    out = []
    for sgn in (-1, 1):
        out.append(path(f'M{4 * sgn},{top + 4:.1f} q{6 * sgn},-1 {7 * sgn},{-h - 2} q{1 * sgn},{h * 0.7:.1f} {-4 * sgn},{h + 2}Z',
                        color, INK, 1))
    return ''.join(out)


def gem(c, r=3.2):
    """The Kaustubha gem worn on the chest: a turquoise stone in a yellow setting with rays."""
    out = []
    for a in (-150, -90, -30, 30, 150):
        out.append(line(polar(c, a, r + 1.5), polar(c, a, r + 3.8), YEL, 1.4))
    out.append(poly([(c[0], c[1] - r), (c[0] + r * 0.8, c[1]), (c[0], c[1] + r), (c[0] - r * 0.8, c[1])], TURQ, YEL, 1.2))
    out.append(dot(c, r * 0.3, CREAM))
    return ''.join(out)


def spear_line(butt, tip, head=YEL):
    d = (tip[0] - butt[0], tip[1] - butt[1])
    n = math.hypot(*d)
    ux, uy = d[0] / n, d[1] / n
    return line(butt, tip, INK, 2) + poly(
        [(tip[0] + ux * 2, tip[1] + uy * 2), (tip[0] - ux * 7 - uy * 3, tip[1] - uy * 7 + ux * 3),
         (tip[0] - ux * 7 + uy * 3, tip[1] - uy * 7 - ux * 3)], head, INK, 0.8)


# ---------------------------------------------------------------- deva troops

def guardian(pose='idle'):
    """Deva guardian: yellow tunic, vermilion skirt, a spear and a round turquoise shield."""
    if pose == 'attack':
        a = arms(((-14, SH + 6), (-18, SH + 2)), ((13, SH + 7), (14, SH + 14)))
    else:
        a = arms(DOWN_BACK, ((13, SH + 7), (14, SH + 14)))
    body, (hb, hf) = figure(pose, CREAM, YEL, arms=a)
    tip = (hb[0] - 4, hb[1] - 38) if pose != 'attack' else (hb[0] - 30, hb[1] - 14)
    butt = (hb[0] + 2, hb[1] + 22) if pose != 'attack' else (hb[0] + 18, hb[1] + 8)
    sc = (hf[0] + 2, hf[1] - 2)
    shield = circle(sc, 9, VERM, INK, 1.4) + circle(sc, 7, TURQ, 'none', 0) + circle(sc, 3, YEL, INK, 0.9)
    return shadow(12) + spear_line(butt, tip) + body + shield


def sky_archer(pose='idle'):
    """Deva sky archer: turquoise tunic, a yellow bow and a red quiver."""
    draw = pose == 'attack'
    a = arms(((-14, SH - 2), (-19, SH - 4)), ((4, SH - 1), (-2, SH + 4)) if draw else ((10, SH - 1), (12, SH + 4)))
    body, (hb, hf) = figure(pose, CREAM, TURQ, arms=a)
    c = hb
    d = f'M{c[0] + 4:.1f},{c[1] - 21:.1f} Q{c[0] - 12:.1f},{c[1]:.1f} {c[0] + 4:.1f},{c[1] + 21:.1f}'
    bow = path(d, 'none', INK, 3.6) + path(d, 'none', YEL, 2)
    mid = hf if draw else (c[0] + 4, c[1])
    string = pline([(c[0] + 4, c[1] - 21), mid, (c[0] + 4, c[1] + 21)], INK, 0.8)
    arrow = (line((hf[0] + 4, hf[1]), (c[0] - 15, c[1] - 1), INK, 1.6)
             + poly([(c[0] - 16, c[1] - 1), (c[0] - 10, c[1] - 4), (c[0] - 10, c[1] + 2)], VERM, INK, 0.7)) if draw else ''
    q0, q1 = (-4, SH * FIGURE - 4), (-13, SH * FIGURE + 18)
    quiver = line(q0, q1, INK, 5.4) + line(q0, q1, VERM, 3.6)
    return shadow(10) + quiver + body + bow + string + arrow


def vira(pose='idle', with_gem=False):
    """Vira, the deva champion: larger than a troop, a vermilion tunic over a yellow skirt, a sun
    crown of rays and the fire javelin of the Agneyastra."""
    s = 1.45
    up_ = pose in ('attack', 'astra')
    a = arms(((-12, SH + 9), (-10, SH + 17)), ((14, SH - 4), (15, SH - 8)) if up_ else ((13, SH + 8), (15, SH + 15)))
    body, (hb, hf) = figure(pose, CREAM, VERM, s=s, arms=a, skirt=YEL)
    hc = (0.4 * s, (-40 - 5.2) * s)
    rays = ''.join(poly([polar(hc, deg - 9, 8), polar(hc, deg, 17), polar(hc, deg + 9, 8)], YEL, INK, 0.8)
                   for deg in range(-180, 1, 30))
    tip = (hf[0] + 9, hf[1] - 18) if up_ else (hf[0] + 2, hf[1] - 38)
    jav = line((hf[0] - 3, hf[1] + 14), tip, INK, 2.4)
    flame = ''
    if pose == 'astra':
        flame = (poly([tip, (tip[0] - 7, tip[1] + 9), (tip[0], tip[1] - 13), (tip[0] + 7, tip[1] + 9)], VERM, INK, 1.1)
                 + poly([(tip[0], tip[1] + 4), (tip[0] - 3, tip[1] + 8), (tip[0], tip[1] - 5), (tip[0] + 3, tip[1] + 8)], YEL, 'none', 0))
    elif up_:
        flame = poly([tip, (tip[0] - 3.5, tip[1] + 6), (tip[0], tip[1] - 7), (tip[0] + 3.5, tip[1] + 6)], VERM, INK, 0.9)
    out = shadow(13) + rays + body + jav + flame
    if with_gem:
        out += gem((0, -31 * s), 4.5)
    return out


# ---------------------------------------------------------------- asura troops

def danava(pose='idle'):
    """Danava warrior: night-blue body, plum skirt, bone horns and a curved red blade."""
    if pose == 'attack':
        a = arms(DOWN_BACK, ((13, SH - 6), (10, SH - 16)))
    else:
        a = arms(DOWN_BACK, ((13, SH + 8), (15, SH + 15)))
    body, (hb, hf) = figure(pose, NIGHT, None, arms=a)
    ang = -70 if pose == 'attack' else -40
    tip = polar(hf, ang, 24)
    d = f'M{hf[0]:.1f},{hf[1]:.1f} Q{tip[0] + 7:.1f},{(hf[1] + tip[1]) / 2:.1f} {tip[0]:.1f},{tip[1]:.1f}'
    blade = path(d, 'none', INK, 4.4) + path(d, 'none', BLOOD, 2.6)
    return shadow(12) + body + asura_horns() + blade


def daitya(pose='idle'):
    """Daitya slinger: plum tunic over a night-blue skirt, small horns, whirling a sling."""
    throw = pose == 'attack'
    a = arms(DOWN_BACK, ((12, SH - 6), (8, SH - 12)) if not throw else ((14, SH - 2), (20, SH - 6)))
    body, (hb, hf) = figure(pose, NIGHT, PLUM, arms=a, skirt=NIGHT)
    if throw:
        sling = line(hf, (hf[0] + 10, hf[1] - 3), INK, 1) + circle((hf[0] + 12, hf[1] - 3), 2.6, BONE, INK, 0.8)
    else:
        sling = (ellipse((hf[0], hf[1] - 4), 9, 3, 'none', INK, 0.9, extra='stroke-dasharray="2 2"')
                 + circle((hf[0] + 9, hf[1] - 4), 2.6, BONE, INK, 0.8))
    return shadow(10) + body + asura_horns(h=0.6) + sling


def durjaya(pose='idle', with_gem=False):
    """Durjaya, the asura champion: a big night-blue figure with a blood-red cape, great horns and
    a spiked mace, and the whirl of the wind astra over his head when he looses it."""
    s = 2.0
    up_ = pose in ('attack', 'astra')
    a = arms(DOWN_BACK, ((14, SH - 6), (14, SH - 16)) if up_ else ((13, SH + 6), (16, SH + 12)))
    cape = shape([(-11 * s, SH * s + 2), (11 * s, SH * s + 2), (16 * s, -4), (-16 * s, -4)], BLOOD, rim=INK, sw=1.2,
                 rim_w=2.4, plain=True)
    body, (hb, hf) = figure(pose, NIGHT, None, s=s, arms=a)
    ht = head_top(s)
    mace_head = polar(hf, -60 if up_ else -20, 20)
    mace = (line(hf, mace_head, INK, 3.4) + line(hf, mace_head, BARK, 2)
            + ''.join(poly([polar(mace_head, k * 60 - 12, 5.5), polar(mace_head, k * 60, 10), polar(mace_head, k * 60 + 12, 5.5)],
                           BONE, INK, 0.8) for k in range(6))
            + circle(mace_head, 6, PLUM, INK, 1.2))
    out = shadow(18) + cape + body + asura_horns(s, h=0.8) + mace
    if with_gem:
        out += gem((0, -31 * s), 4)
    if pose == 'astra':
        c = (0, ht - 14)
        d = f'M{c[0] - 14:.1f},{c[1]:.1f} a14,6 0 1 1 28,0 a10,4 0 1 1 -20,0 a6,2.5 0 1 1 12,0'
        out += path(d, 'none', INK, 3.4) + path(d, 'none', TURQ, 1.8)
    return out


# ---------------------------------------------------------------- riders and machines

def horse(gait='idle', coat=CREAM, mark=TURQ, rim=TURQ):
    """A Gond horse: a long rounded body, a curved neck, a red plume and striped legs. Flat colour
    with a coloured rim, like the fighters. Feet at (0, 0), about 46 long."""
    out = []
    y = -20
    sw = {'idle': 0, 'gallop1': 6, 'gallop2': -6, 'charge': 8}.get(gait, 0)
    leg_col = coat if coat != NIGHT else NIGHT_L
    for x0, d in ((-14, sw), (-8, -sw), (10, sw), (16, -sw)):
        out.append(limbs([(x0, y + 4), (x0 + d * 0.5, y + 12), (x0 + d, 0)], leg_col, 2.6))
    body = [(-19, y - 3), (-6, y - 6), (16, y - 5), (21, y + 2), (14, y + 7), (-15, y + 7)]
    out.append(shape(body, coat, rim=rim, sw=1.3, rim_w=2.2, plain=True, smooth=True))
    tail = f'M-19,{y - 1} q-9,3 -10,13'
    out.append(path(tail, 'none', INK, 3.4) + path(tail, 'none', YEL if coat != NIGHT else BLOOD, 2))
    out.append(shape([(14, y - 4), (21, y - 19), (28, y - 18), (22, y + 2)], coat, rim=None, sw=1.3, plain=True))
    out.append(poly([(21, y - 19), (33, y - 14), (30, y - 10), (24, y - 13)], coat, INK, 1.2))
    out.append(dot((28, y - 15), 0.9, INK if coat != NIGHT else BLOOD))
    out.append(poly([(21, y - 19), (17, y - 26), (24, y - 21)], VERM if coat != NIGHT else BLOOD, INK, 0.8))
    out.append(poly([(-6, y - 6), (8, y - 6), (6, y + 2), (-4, y + 2)], mark, INK, 1))
    return ''.join(out)


def rider(fill, accent, weapon):
    """A seated rider for a horse, legs astride: returns (svg, front hand)."""
    body, (hb, hf) = figure('idle', fill, accent, s=0.8,
                            legs=[((-4, -17), (2, -10), (0, -4)), ((4, -17), (9, -10), (6, -4))],
                            arms=[((-8, SH + 1), (-12, SH + 8), (-12, SH + 14)), ((8, SH + 1), (16, SH - 2), weapon)])
    return body, hf


GAITS = {'idle': 'idle', 'walk1': 'gallop1', 'walk2': 'gallop2', 'attack': 'charge'}


def gandharva_rider(pose='idle'):
    """A Gandharva rider on a cream horse with a turquoise rim, lance couched."""
    s = 1.3
    g = GAITS.get(pose, pose)
    body, hf = rider(CREAM, YEL, (24, SH - 8) if g == 'charge' else (22, SH - 14))
    tip = (hf[0] + (24 if g == 'charge' else 18), hf[1] - (6 if g == 'charge' else 18))
    lance = spear_line((hf[0] - 16, hf[1] + 10), tip)
    inner = horse(g, mark=VERM) + group(body + lance, -2, -18)
    return shadow(22) + group(inner, s=s)


def night_raider(pose='idle'):
    """An asura night raider: a night-blue rider on a night-blue horse rimmed in blood red,
    holding a burning torch."""
    s = 1.3
    g = GAITS.get(pose, pose)
    body, hf = rider(NIGHT, None, (20, SH - 16) if g != 'charge' else (24, SH - 6))
    fa = (hf[0] + 2, hf[1] - 8)
    torch = (line(hf, fa, INK, 2.2) + line(hf, fa, BARK, 1.2)
             + poly([(fa[0] - 4, fa[1]), (fa[0] - 1, fa[1] - 8), (fa[0], fa[1] - 12), (fa[0] + 4, fa[1])], VERM, INK, 0.9)
             + poly([(fa[0] - 1.6, fa[1]), (fa[0], fa[1] - 6), (fa[0] + 1.6, fa[1])], YEL, 'none', 0))
    inner = horse(g, NIGHT, PLUM, BLOOD) + group(body + torch, -2, -18)
    return shadow(22) + group(inner, s=s)


def wheel(c, r, turn=0.0, fill=BARK):
    out = [circle(c, r, fill, INK, 1.4), circle(c, r - 1.8, 'none', YEL if fill != NIGHT else BLOOD, 1)]
    for k in range(4):
        a = turn + k * 45
        out.append(line(polar(c, a, r - 1), polar(c, a + 180, r - 1), INK, 1))
    out.append(circle(c, 1.8, YEL, INK, 0.6))
    return ''.join(out)


def gaja_ram(pose='idle'):
    """The Gaja ram: a dotted wagon under a tiled canopy on four wheels, pushing an
    elephant-headed ram."""
    turn = {'idle': 0, 'walk1': 22, 'walk2': -22, 'attack': 0}[pose]
    push = 6 if pose == 'attack' else 0
    out = [shadow(30)]
    out.append(shape([(-44, -30), (36, -30), (36, -14), (-44, -14)], YEL, 'dots', VERM, sw=1.4))
    out.append(tri_band((-44, -30), (36, -30), 5, VERM, 8))
    for x in (-40, 32):
        out.append(line((x, -30), (x, -52), INK, 3) + line((x, -30), (x, -52), TURQ, 1.6))
    out.append(poly([(-46, -52), (38, -52), (28, -64), (-36, -64)], pat('scale', VERM, VERM_D, 1.4), INK, 1.4))
    out.append(line((-46, -52), (38, -52), YEL, 2.4))
    out.append(poly([(-4, -64), (0, -72), (4, -64)], YEL, INK, 1))
    hx = 44 + push
    out.append(line((30, -22), (hx, -22), INK, 5) + line((30, -22), (hx, -22), BARK, 3.2))
    out.append(blob((hx + 6, -26), 8, 7, '#d6e6e2', 'scale', TURQ, sw=1.2, s=0.7))
    trunk = f'M{hx + 12:.1f},-24 q6,4 2,12'
    out.append(path(trunk, 'none', INK, 4) + path(trunk, 'none', '#d6e6e2', 2.4))
    out.append(dot((hx + 6, -28), 1, INK) + line((hx + 10, -21), (hx + 15, -19), BONE, 2))
    for x in (-32, -10, 12, 28):
        out.append(wheel((x, -7), 7, turn))
    return ''.join(out)


def ashma_yantra(pose='idle'):
    """The asura stone-thrower: a plum-and-night catapult on wheels, its arm cocked or flung, with
    bone horns on its frame."""
    turn = {'idle': 0, 'walk1': 22, 'walk2': -22, 'attack': 0}[pose]
    out = [shadow(26)]
    out.append(shape([(-30, -22), (28, -22), (28, -14), (-30, -14)], PLUM, 'zig', BLOOD, sw=1.4))
    frame = [(-18, -22), (-4, -48), (10, -22)]
    out.append(pline(frame, INK, 4) + pline(frame, NIGHT_L, 2.4))
    pivot = (-4, -44)
    tip = polar(pivot, -70, 44) if pose == 'attack' else polar(pivot, -165, 40)
    out.append(line(pivot, tip, INK, 4) + line(pivot, tip, BARK, 2.4))
    out.append(path(f'M{tip[0] - 5:.1f},{tip[1]:.1f} q5,6 10,0', 'none', INK, 1.8))
    if pose != 'attack':
        out.append(circle((tip[0], tip[1] + 1), 3.6, '#8c806a', INK, 1.1))
    out.append(horns(-20, BONE, 5).replace('M-4', 'M16').replace('M4', 'M24'))
    for x in (-22, 20):
        out.append(wheel((x, -7), 7, turn, NIGHT))
    return ''.join(out)


def flying_stone(frame=0):
    """A thrown stone in flight (frame 0), and the scatter of pebbles where it lands (frame 1)."""
    stone = '#8c806a'
    if frame == 1:
        out = [ellipse((0, 2), 14, 5, '#2f3d14', 'none', 0, extra='opacity="0.3"')]
        for dx, dy, r in ((-9, 0, 3.2), (-2, -3, 3.8), (6, 0, 3), (11, 3, 2.4), (-5, 4, 2.6), (2, 4, 2.8)):
            out.append(circle((dx, dy), r, stone, INK, 1))
        for a in (-150, -110, -70, -30):
            out.append(line(polar((0, -2), a, 9), polar((0, -2), a, 15), VERM, 1.4))
        return ''.join(out)
    out = []
    for k, dy in enumerate((-4, 0, 4)):
        out.append(line((-30 + k * 3, dy - 2), (-8, dy - 1), INK, 1, extra='opacity="0.6"'))
    out.append(blob((0, 0), 5.5, 5.5, stone, 'dots', '#b9ad92', sw=1.4, s=0.6))
    a = frame * 60
    out.append(line(polar((0, 0), a, 2), polar((0, 0), a + 180, 2), INK, 1))
    return ''.join(out)


def airavata(pose='idle'):
    """Airavata, Indra's white elephant, the Gond way: a white hide filled with turquoise fish
    scales, a vermilion rug with a blue border, a big magenta ear, tusks and a banded trunk,
    raised when he trumpets."""
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'trumpet': 0}[pose]
    out = [shadow(34)]
    y = -30
    hide = '#fbfaf2'
    for k, (x0, d) in enumerate(((-28, step), (-16, -step), (14, step), (26, -step))):
        far = k % 2 == 0
        leg = [(x0 - 4.5, y), (x0 + 4.5, y), (x0 + 4.5 + d * 0.4, 0), (x0 - 4.5 + d * 0.4, 0)]
        out.append(shape(leg, '#d6e6e2' if far else hide, 'lines', TURQ_D if far else TURQ, sw=1.2))
        out.append(poly([(x0 - 4.5 + d * 0.4, -6), (x0 + 4.5 + d * 0.4, -6), (x0 + 4.5 + d * 0.4, -3), (x0 - 4.5 + d * 0.4, -3)],
                        YEL, INK, 0.8))
    body = [(-40, y + 2), (-40, y - 30), (-14, y - 46), (20, y - 44), (36, y - 24), (38, y + 2), (0, y + 8)]
    out.append(shape(body, hide, 'scale', TURQ, sw=1.5, s=1.0, smooth=True))
    tail = f'M-39,{y - 16} q-8,6 -6,18'
    out.append(path(tail, 'none', INK, 2.2) + poly([(-45, y + 1), (-48, y + 7), (-44, y + 5), (-41, y + 8), (-42, y + 1)], VERM, INK, 0.8))
    rug = [(-24, y - 40), (14, y - 42), (16, y - 6), (-22, y - 4)]
    out.append(shape(rug, VERM, 'dots', YEL, YEL, 1.3, 3.0))
    out.append(tri_band((-22, y - 4), (16, y - 6), 4, BLUE, 7))
    hc = (40, y - 26)
    trunk = (f'M{hc[0] + 8},{hc[1] + 4} q14,-10 10,-32 q-2,-8 4,-12' if pose == 'trumpet'
             else f'M{hc[0] + 8},{hc[1] + 4} q10,10 6,26 q-2,4 3,6')
    out.append(path(trunk, 'none', INK, 8) + path(trunk, 'none', hide, 5.6)
               + path(trunk, 'none', TURQ, 5.6, extra='stroke-dasharray="1.2 3.2"'))
    out.append(shape([(hc[0] - 12, hc[1] - 6), (hc[0] - 6, hc[1] - 17), (hc[0] + 6, hc[1] - 17), (hc[0] + 14, hc[1] - 4),
                      (hc[0] + 10, hc[1] + 12), (hc[0] - 4, hc[1] + 14)], hide, 'scale', TURQ, sw=1.4, smooth=True))
    for (bx, by), (tx, ty) in (((hc[0] + 4, hc[1] + 10), (hc[0] + 20, hc[1] + 6)), ((hc[0] + 2, hc[1] + 12), (hc[0] + 16, hc[1] + 14))):
        out.append(path(f'M{bx},{by - 1.8} Q{(bx + tx) / 2 + 1},{(by + ty) / 2 - 3} {tx},{ty} Q{(bx + tx) / 2},{(by + ty) / 2 + 1} {bx},{by + 1.8} Z',
                        BONE, INK, 0.9))
    ear = [(hc[0] - 10, hc[1] - 10), (hc[0] - 2, hc[1] - 8), (hc[0] - 1, hc[1] + 8), (hc[0] - 8, hc[1] + 14), (hc[0] - 16, hc[1] + 4)]
    out.append(shape(ear, MAG, 'dash', CREAM, YEL, 1.3, 2.6, 0.9, smooth=True))
    out.append(shape([(hc[0] - 4, hc[1] - 22), (hc[0], hc[1] - 30), (hc[0] + 6, hc[1] - 22), (hc[0] + 2, hc[1] - 16)], YEL, 'dots', VERM,
                     sw=1, s=0.8))
    out.append(ellipse((hc[0] + 5, hc[1] - 4), 2.4, 1.5, CREAM, INK, 0.8) + dot((hc[0] + 5.6, hc[1] - 4), 0.9))
    if pose == 'trumpet':
        for a in (-70, -40, -100):
            out.append(line(polar((hc[0] + 22, hc[1] - 44), a, 4), polar((hc[0] + 22, hc[1] - 44), a, 9), VERM, 1.6))
    return ''.join(out)


# ---------------------------------------------------------------- astra effects

BLAST_RX = (10, 36, 44)   # artManifest BLAST_RING_RX: the game reads these radii
GUST_RX = (12, 40, 46)    # artManifest GUST_RING_RX


def blast(frame):
    """The Agneyastra's blast, centred on (0, 0): a dotted ring of fire with yellow and vermilion
    flame petals."""
    rx = BLAST_RX[frame]
    ry = rx * 0.5
    out = [ellipse((0, 0), rx, ry, YEL, INK, 1.2, extra='fill-opacity="0.35" stroke-dasharray="3 3"')]
    n = 6 + frame * 3
    for k in range(n):
        a = math.radians(k * 360 / n + frame * 9)
        bx, by = rx * math.cos(a), ry * math.sin(a)
        h = 8 + frame * 5
        out.append(poly([(bx - 3.4, by), (bx, by - h), (bx + 3.4, by)], VERM if k % 2 else YEL, INK, 0.9))
    out.append(ellipse((0, 0), rx * 0.3, ry * 0.3, YEL, INK, 0.9))
    return ''.join(out)


def gust(frame):
    """Durjaya's wind astra, centred on (0, 0): a turquoise whirl of Gond spiral lines."""
    rx = GUST_RX[frame]
    ry = rx * 0.5
    out = [ellipse((0, 0), rx, ry, 'none', TURQ_D, 1.6, extra='stroke-dasharray="4 3"')]
    for k in range(3):
        r = rx * (0.8 - k * 0.22)
        a0 = frame * 40 + k * 120
        p1 = (r * math.cos(math.radians(a0)), r * 0.5 * math.sin(math.radians(a0)))
        p2 = (-r * math.cos(math.radians(a0)), -r * 0.5 * math.sin(math.radians(a0)))
        d = f'M{p1[0]:.1f},{p1[1]:.1f} A{r:.1f},{r * 0.5:.1f} 0 0 1 {p2[0]:.1f},{p2[1]:.1f}'
        out.append(path(d, 'none', INK, 3.6) + path(d, 'none', TURQ, 2))
    for k in range(5):
        p = (rx * 0.9 * math.cos(math.radians(k * 72 + frame * 25)), rx * 0.45 * math.sin(math.radians(k * 72 + frame * 25)) - 6)
        out.append(leaf((p[0] - 3, p[1]), (p[0] + 4, p[1] - 3), 1.8, LEAF))
    return ''.join(out)

