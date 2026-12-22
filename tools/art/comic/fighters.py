"""Comic book drawings of every fighter, beast and raid effect: deva troops in the hero colours
(blue, red and yellow) with gold caps and a yellow halo, asuras in purple and acid green with dark
iron, bone horns and red eyes, the two champions, the siege machines and Airavata.

Fighters are the game version of the comic style: flat colour, heavy black ink, one flat shadow
colour on the far arm, leg and half of the kilt (halftone dots would blur at troop size), and a
bigger head and broader body than a panel's figures, so they read at map size.

Each is drawn with the feet (or wheels) at (0, 0), in the units of its Pattachitra twin, which
the exporter shrinks to map size the same way.
"""
import math
import re

import chapter_four_art as Z
import camp_art as A

from comic.base import (AUB, AUB_D, AUB_L, BONE, COPPER, COPPER_D, CREAM, EMBER, FLAME, GOLD, GOLD_D, GOLD_L, GREEN,
                         GREEN_D, GREEN_L, HAIR, INK, IVORY, IVORY_D, IVORY_S, LEAF, MAROON, MAROON_D, MAROON_L, PEACH,
                         PEACH_D, ROSE, SKY, SKY_D, SOOT, STONE, WINE, WINE_D, WOOD, WOOD_D, circle, dot, ellipse,
                         gold_dot, gold_line, gold_path, gold_poly, group, lerp, limb, line, onion_dome, path, person,
                         pline, polar, poly, shadow)

SH = -37  # a figure's shoulder line, before scaling
DOWN_BACK = ((-3, SH + 1), (-5.5, SH + 8), (-5, SH + 15))


def gem(c, r=3.2):
    """The Kaustubha gem: a ruby in a gold setting with short gold rays."""
    out = []
    for a in (-150, -90, -30, 30, 90, 150):
        out.append(line(polar(c, a, r + 1.4), polar(c, a, r + 3.6), GOLD, 1.4))
    out.append(circle(c, r + 1.2, GOLD, GOLD_D, 1.0))
    out.append(poly([(c[0], c[1] - r), (c[0] + r * 0.85, c[1]), (c[0], c[1] + r), (c[0] - r * 0.85, c[1])], '#c0263a', INK, 0.9))
    out.append(dot((c[0] - r * 0.25, c[1] - r * 0.3), r * 0.25, CREAM))
    return ''.join(out)


def spear(butt, tip, shaft=WOOD, head=GOLD):
    d = (tip[0] - butt[0], tip[1] - butt[1])
    n = math.hypot(*d) or 1
    ux, uy = d[0] / n, d[1] / n
    return (line(butt, tip, INK, 2.8) + line(butt, tip, shaft, 1.3)
            + gold_poly([(tip[0] + ux * 6, tip[1] + uy * 6), (tip[0] - uy * 2.6, tip[1] + ux * 2.6), (tip[0] + uy * 2.6, tip[1] - ux * 2.6)],
                        head, GOLD_D if head == GOLD else COPPER_D))


# ---------------------------------------------------------------- deva troops

def guardian(pose='idle'):
    """Deva guardian: peach skin, red kilt, a gold cap and halo, a gold-tipped spear and a
    round red shield with a gold boss."""
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 2}.get(pose, 0)
    if pose == 'attack':
        arms = [((-3, SH + 1), (-6, SH + 6), (-8, SH + 3)), ((5, SH + 1), (9, SH + 6), (13, SH + 5))]
    else:
        arms = [((-3, SH + 1), (-5.5, SH + 8), (-5, SH + 15)), ((5, SH + 1), (8, SH + 6), (9, SH + 12))]
    hb, hf = arms[0][2], arms[1][2]
    if pose == 'attack':
        front = spear((hf[0] - 14, hf[1] + 4), (hf[0] + 13, hf[1] - 3))
    else:
        front = spear((hf[0] + 1, hf[1] + 13), (hf[0] - 1, hf[1] - 28))
    body, _ = person(step, PEACH, PEACH_D, MAROON, GREEN, arms, 'cap', front=front)
    sc = (hb[0] - 1, hb[1] - 4)
    shield = circle(sc, 8.6, MAROON, INK, 1.5) + circle(sc, 7.2, 'none', GOLD, 1.4) + circle(sc, 2.4, GOLD, GOLD_D, 0.8)
    return shadow(11) + body + shield


def sky_archer(pose='idle'):
    """Deva sky archer: a green kilt, a red bow tipped in gold, a green quiver."""
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 1}.get(pose, 0)
    draw = pose == 'attack'
    if draw:
        arms = [((-3, SH + 1), (2, SH - 1), (10, SH - 2)), ((5, SH + 1), (3, SH + 2), (-1, SH + 1))]
    else:
        arms = [((-3, SH + 1), (-5, SH + 8), (-4.5, SH + 15)), ((5, SH + 1), (8, SH + 7), (9.5, SH + 13))]
    bc = arms[0][2] if draw else arms[1][2]
    top, bot = (bc[0] + (0 if draw else 1), bc[1] - 15), (bc[0] + (0 if draw else 1), bc[1] + 15)
    d = f'M{top[0]:.1f},{top[1]:.1f} Q{bc[0] + 10:.1f},{bc[1]:.1f} {bot[0]:.1f},{bot[1]:.1f}'
    bow = path(d, 'none', INK, 3.2) + path(d, 'none', MAROON, 1.8)
    bow += gold_dot(top, 1.2) + gold_dot(bot, 1.2) + gold_dot((bc[0] + 5, bc[1]), 1.3)
    hf = arms[1][2]
    string = pline([top, hf if draw else (top[0], bc[1]), bot], INK, 0.7)
    arrow = (line(hf, (bc[0] + 12, bc[1]), INK, 1.5)
             + gold_poly([(bc[0] + 12, bc[1] - 2), (bc[0] + 17, bc[1]), (bc[0] + 12, bc[1] + 2)])) if draw else ''
    quiver = poly([(-6, -39), (-3.4, -40), (-0.5, -26), (-3, -25)], GREEN, INK, 1.2) + gold_line((-5.6, -38.6), (-3.2, -39.4), 1.4)
    body, _ = person(step, PEACH, PEACH_D, GREEN, MAROON, arms, 'cap', back=quiver, front=bow + string + arrow)
    return shadow(10) + body


CHAMPION_S = 1.2


def vira(pose='idle', with_gem=False):
    """Vira, the deva champion: larger than a troop, sky-blue skin as comic books give the
    gods, a tall gold kirita crown, gold armour and kilt, a red hero's cape and the fire javelin,
    which flames when he looses the Agneyastra. with_gem: wearing the Kaustubha gem."""
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 2.5, 'astra': 1}.get(pose, 0)
    raise_ = pose in ('attack', 'astra')
    arms = [DOWN_BACK, ((5, SH + 1), (11.5, SH - 4), (15, SH - 10)) if raise_ else ((5, SH + 1), (8, SH + 7), (9.5, SH + 13))]
    hf = arms[1][2]
    tip = (hf[0] + 5, hf[1] - 16) if raise_ else (hf[0] + 1, hf[1] - 26)
    butt = (hf[0] - 3, hf[1] + 12) if raise_ else (hf[0], hf[1] + 14)
    jav = line(butt, tip, INK, 3.0) + line(butt, tip, GOLD, 1.5)
    jav += gold_poly([(tip[0] - 2, tip[1] + 3), (tip[0] + 0.5, tip[1] - 5), (tip[0] + 2.5, tip[1] + 3.6)])
    if raise_:
        x, y = tip
        h = 13 if pose == 'astra' else 9
        jav += path(f'M{x - 3.5:.1f},{y - 3:.1f} C{x - 7:.1f},{y - 3 - h * 0.5:.1f} {x - 2:.1f},{y - 3 - h * 0.7:.1f} {x + 0.5:.1f},{y - 3 - h:.1f} '
                    f'C{x + 2:.1f},{y - 3 - h * 0.7:.1f} {x + 7:.1f},{y - 3 - h * 0.5:.1f} {x + 3.5:.1f},{y - 3:.1f} Z', FLAME, INK, 1.1)
        jav += path(f'M{x - 1.5:.1f},{y - 4:.1f} C{x - 3:.1f},{y - 4 - h * 0.35:.1f} {x:.1f},{y - 4 - h * 0.5:.1f} {x + 0.5:.1f},{y - 4 - h * 0.65:.1f} '
                    f'C{x + 1:.1f},{y - 4 - h * 0.5:.1f} {x + 3:.1f},{y - 4 - h * 0.35:.1f} {x + 1.5:.1f},{y - 4:.1f} Z', GOLD_L, 'none', 0)
    flare = 4 if pose in ('attack', 'walk1', 'walk2') else 0
    cape_d = f'M-3.8,-37.4 C-11,-33 -{14 + flare},-22 -{13 + flare},-10 L-6,-12 L-3,-16 L0,-30 Z'
    cape = (path(cape_d, MAROON, 'none', 0)
            + path(f'M-6,-31 C-9,-25 -{11 + flare},-17 -{12 + flare},-10.6 L-6,-12 L-3,-16 Z', MAROON_D, 'none', 0)
            + path(cape_d, 'none', INK, 1.2))
    front = jav + (gem((1.2, -32), 2.6) if with_gem else '')
    body, _ = person(step, SKY, SKY_D, GOLD, MAROON, arms, 'kirita', back=cape, front=front, armour=True, s=CHAMPION_S)
    return shadow(13) + body


# ---------------------------------------------------------------- asura troops

def danava(pose='idle'):
    """Asura warrior: purple skin, bone horns, dark iron ornaments, an acid green kilt and a curved
    bone blade."""
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 2}.get(pose, 0)
    if pose == 'attack':
        arms = [DOWN_BACK, ((5, SH + 1), (12, SH - 4), (15, SH - 12))]
    else:
        arms = [DOWN_BACK, ((5, SH + 1), (8, SH + 7), (10, SH + 13))]
    hf = arms[1][2]
    ang = -75 if pose == 'attack' else -35
    tb = (hf[0] + 20 * math.cos(math.radians(ang)), hf[1] + 20 * math.sin(math.radians(ang)))
    d = (f'M{hf[0]:.1f},{hf[1]:.1f} Q{tb[0] + 7:.1f},{(hf[1] + tb[1]) / 2 + 1:.1f} {tb[0]:.1f},{tb[1]:.1f} '
         f'Q{tb[0] + 2:.1f},{(hf[1] + tb[1]) / 2 + 3:.1f} {hf[0] + 1.5:.1f},{hf[1] + 1:.1f} Z')
    blade = path(d, BONE, INK, 1.3) + circle(hf, 1.6, COPPER, COPPER_D, 0.8)
    body, _ = person(step, AUB_L, AUB, WINE_D, SOOT, arms, 'horns', 'asura', front=blade, kind='fierce', s=1.05)
    return shadow(12) + body


def daitya(pose='idle'):
    """Asura slinger: sickly green skin, bone spikes, dark iron bands, whirling a sling over its head."""
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 1}.get(pose, 0)
    arms = [DOWN_BACK, ((5, SH + 1), (11, SH - 6), (12.5, SH - 15))]
    hf = arms[1][2]
    swing = 9 if pose != 'attack' else 11
    sling = (ellipse((hf[0], hf[1] - 5), swing, 3, 'none', INK, 0.9, 'stroke-dasharray="2 2"')
             + circle((hf[0] + swing, hf[1] - 5), 2.4, STONE, INK, 1.0))
    body, _ = person(step, '#6ea85a', '#3f7036', SOOT, WINE_D, arms, 'spikes', 'asura', front=sling, kind='fierce')
    return shadow(10) + body


DURJAYA_S = 1.68


def durjaya(pose='idle', with_gem=False):
    """Durjaya, the asura champion: a big purple figure with a acid green cape, great bone horns
    and a spiked dark iron mace, and the whirl of the wind astra over his head when he looses it."""
    s = DURJAYA_S
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 2, 'astra': 1}.get(pose, 0)
    up_ = pose in ('attack', 'astra')
    arms = [DOWN_BACK, ((5, SH + 1), (11, SH - 5), (12, SH - 13)) if up_ else ((5, SH + 1), (9, SH + 6), (11, SH + 12))]
    hf = arms[1][2]
    head = polar(hf, -70 if up_ else -25, 13)
    mace = (line(hf, head, INK, 3.4) + line(hf, head, WOOD_D, 1.8)
            + ''.join(poly([polar(head, k * 60 - 14, 3.2), polar(head, k * 60, 6.4), polar(head, k * 60 + 14, 3.2)], BONE, INK, 0.7)
                      for k in range(6))
            + circle(head, 3.8, COPPER, INK, 1.1))
    cape = path('M-4,-37 C-11,-29 -12,-16 -9,-4 L2,-6 L1,-30 Z', WINE, INK, 1.2) + gold_path('M-9,-4.6 L2,-6.4', 1.3, COPPER, COPPER_D)
    front = mace + (gem((1.2, -32), 2.6) if with_gem else '')
    body, _ = person(step, AUB_L, AUB, SOOT, WINE_D, arms, 'horns', 'asura', back=cape, front=front, kind='fierce', s=s)
    out = shadow(18) + body
    if pose == 'astra':
        c = (4, -118)
        d = f'M{c[0] - 20:.1f},{c[1]:.1f} a20,6.5 0 1 1 40,0 a14,4.6 0 1 1 -28,0 a8,2.6 0 1 1 16,0'
        out += path(d, 'none', INK, 3.4) + path(d, 'none', SKY, 1.8)
    return out


# ---------------------------------------------------------------- riders and machines

def horse(gait='idle', coat='#ffffff', mark=MAROON, rim=None):
    """A horse in gold harness: a rounded body, a dark mane, a saddle cloth (mark) with a
    gold border and gold bridle. A dark coat draws an asura mount with dark iron. Feet at (0, 0)."""
    dark = coat in (AUB, AUB_D, AUB_L, SOOT)
    metal, metal_d = (COPPER, COPPER_D) if dark else (GOLD, GOLD_D)
    shade = AUB_D if dark else '#c9d0dc'
    out = []
    y = -20
    sw = {'idle': 0, 'gallop1': 6, 'gallop2': -6, 'charge': 8}.get(gait, 0)
    for x0, d in ((-13, sw), (11, -sw)):
        out.append(limb([(x0, y + 3), (x0 + d * 0.4, y + 12), (x0 + d, -1)], shade, 3.0))
    out.append(path(f'M-19,{y - 1} C-19,{y - 9} 14,{y - 10} 18,{y - 4} C21,{y + 2} 16,{y + 7} 8,{y + 6} L-14,{y + 6} '
                    f'C-19,{y + 6} -20,{y + 3} -19,{y - 1} Z', coat, INK, 1.5))
    tail = f'M-19,{y - 2} q-8,3 -9,13'
    out.append(path(tail, 'none', INK, 3.0) + path(tail, 'none', HAIR if not dark else SOOT, 1.6))
    out.append(path(f'M13,{y - 6} C16,{y - 14} 21,{y - 20} 25,{y - 21} L33,{y - 15} L31,{y - 12} L24,{y - 13} '
                    f'C22,{y - 8} 20,{y - 3} 18,{y - 2} Z', coat, INK, 1.5))
    out.append(path(f'M14,{y - 8} C16,{y - 16} 20,{y - 21} 24,{y - 22}', 'none', HAIR if not dark else SOOT, 2.4))
    out.append(dot((26.5, y - 17.5), 0.9, EMBER if dark else INK))
    for x0, d in ((-9, -sw), (15, sw)):
        out.append(limb([(x0, y + 3), (x0 + d * 0.4, y + 12), (x0 + d, -1)], coat, 3.0))
    out.append(poly([(-10, y - 7.5), (6, y - 8.5), (7, y + 3), (-11, y + 3)], mark, INK, 1.2))
    out.append(gold_line((-11, y + 2.4), (7, y + 2.4), 1.6, metal, metal_d))
    out.append(gold_path(f'M17,{y - 4} Q24,{y - 12} 27,{y - 18}', 1.4, metal, metal_d) + gold_path(f'M24,{y - 13} L31,{y - 13}', 1.2, metal, metal_d))
    out.append(gold_dot((-2, y - 2.5), 1.5, metal, metal_d))
    return ''.join(out)


SEATED = ([(-1.2, -21), (5, -15), (3, -7)], [(2.2, -21), (9, -15), (7, -7)])  # a rider's legs, astride
GAITS = {'idle': 'idle', 'walk1': 'gallop1', 'walk2': 'gallop2', 'attack': 'charge'}
RIDER_S = 1.3


def gandharva_rider(pose='idle'):
    """A Gandharva rider on a white horse in gold harness, lance raised or couched."""
    g = GAITS.get(pose, pose)
    charge = g == 'charge'
    weapon = (19, -42) if charge else (17, -47)
    r, _ = person(0, PEACH, PEACH_D, GREEN, MAROON, [((-3, -36), (-4, -29), (-1, -24)), ((5, -36), (12, -40), weapon)], 'cap', s=0.82,
                  legs=SEATED)
    hf = (weapon[0] * 0.82, weapon[1] * 0.82)
    a = (hf[0] - 14, hf[1] + 14) if not charge else (hf[0] - 16, hf[1] + 4)
    b = (hf[0] + 10, hf[1] - 16) if not charge else (hf[0] + 18, hf[1] - 6)
    lance = spear(a, b)
    inner = horse(g) + group(r + lance, -3, -13)
    return shadow(20) + group(inner, s=RIDER_S)


def night_raider(pose='idle'):
    """An asura night raider: an purple rider on a dark horse in dark iron harness, holding a
    burning torch."""
    g = GAITS.get(pose, pose)
    weapon = (16, -48) if g != 'charge' else (19, -42)
    r, _ = person(0, AUB_L, AUB, WINE_D, SOOT, [((-3, -36), (-4, -29), (-1, -24)), ((5, -36), (11, -42), weapon)], 'horns', 'asura',
                  s=0.82, kind='fierce', legs=SEATED)
    hf = (weapon[0] * 0.82, weapon[1] * 0.82)
    fa = (hf[0] + 2, hf[1] - 8)
    torch = (line(hf, fa, INK, 2.4) + line(hf, fa, WOOD_D, 1.2)
             + path(f'M{fa[0] - 3.5:.1f},{fa[1]:.1f} C{fa[0] - 5:.1f},{fa[1] - 5:.1f} {fa[0] - 1:.1f},{fa[1] - 7:.1f} {fa[0]:.1f},{fa[1] - 12:.1f} '
                    f'C{fa[0] + 1:.1f},{fa[1] - 7:.1f} {fa[0] + 5:.1f},{fa[1] - 5:.1f} {fa[0] + 3.5:.1f},{fa[1]:.1f} Z', EMBER, INK, 1.0)
             + path(f'M{fa[0] - 1.5:.1f},{fa[1] - 0.5:.1f} Q{fa[0]:.1f},{fa[1] - 7:.1f} {fa[0] + 1.5:.1f},{fa[1] - 0.5:.1f} Z', FLAME, 'none', 0))
    inner = horse(g, AUB, WINE) + group(r + torch, -3, -13)
    return shadow(20) + group(inner, s=RIDER_S)


def wheel(c, r, turn=0.0, fill=WOOD):
    dark = fill in (AUB, AUB_D, SOOT)
    m = COPPER if dark else GOLD
    out = [circle(c, r, fill, INK, 1.5), circle(c, r - 1.8, 'none', m, 1.0)]
    for k in range(4):
        a = turn + k * 45
        out.append(line(polar(c, a, r - 1), polar(c, a + 180, r - 1), INK, 1.0))
    out.append(circle(c, 1.9, m, INK, 0.7))
    return ''.join(out)


def gaja_ram(pose='idle'):
    """The Gaja ram: a wooden wagon under a red canopy with gold trim on four wheels, pushing a
    ram with an sandstone elephant head in a gold headdress."""
    turn = {'idle': 0, 'walk1': 22, 'walk2': -22, 'attack': 0}[pose]
    push = 6 if pose == 'attack' else 0
    out = [shadow(30)]
    out.append(poly([(-44, -30), (36, -30), (36, -14), (-44, -14)], WOOD, INK, 1.5))
    out.append(gold_line((-44, -26), (36, -26), 1.6))
    for x in (-40, 32):
        out.append(line((x, -30), (x, -52), INK, 3.2) + line((x, -30), (x, -52), IVORY, 1.6))
    out.append(poly([(-46, -52), (38, -52), (28, -64), (-36, -64)], MAROON, INK, 1.5))
    out.append(gold_line((-46, -52), (38, -52), 2.2))
    for k in range(7):
        x = -38 + k * 11
        out.append(path(f'M{x:.1f},-52 q5.5,5 11,0', 'none', GOLD, 1.0))
    d, _ = onion_dome((-4, -64), 5, 8, finial=False)
    out.append(d)
    hx = 44 + push
    out.append(line((30, -22), (hx, -22), INK, 5.4) + line((30, -22), (hx, -22), WOOD_D, 3.4))
    out.append(ellipse((hx + 6, -26), 8, 7, IVORY, INK, 1.4))
    trunk = f'M{hx + 12:.1f},-24 q6,4 2,12'
    out.append(path(trunk, 'none', INK, 4.4) + path(trunk, 'none', IVORY, 2.6))
    out.append(gold_poly([(hx + 1, -32), (hx + 6, -35), (hx + 11, -32), (hx + 8, -26), (hx + 4, -26)]))
    out.append(dot((hx + 8, -27), 1, INK) + line((hx + 10, -21), (hx + 15, -19), BONE, 2.2))
    for x in (-32, -10, 12, 28):
        out.append(wheel((x, -7), 7, turn))
    return ''.join(out)


def ashma_yantra(pose='idle'):
    """The asura stone-thrower: an purple catapult with dark iron bands on dark wheels, its arm
    cocked or flung, bone horns on its frame."""
    turn = {'idle': 0, 'walk1': 22, 'walk2': -22, 'attack': 0}[pose]
    out = [shadow(26)]
    out.append(poly([(-30, -22), (28, -22), (28, -14), (-30, -14)], AUB, INK, 1.5))
    out.append(gold_line((-30, -18), (28, -18), 1.4, COPPER, COPPER_D))
    frame = [(-18, -22), (-4, -48), (10, -22)]
    out.append(pline(frame, INK, 4.2) + pline(frame, AUB_L, 2.4))
    pivot = (-4, -44)
    tip = polar(pivot, -70, 44) if pose == 'attack' else polar(pivot, -165, 40)
    out.append(line(pivot, tip, INK, 4.2) + line(pivot, tip, WOOD_D, 2.4))
    out.append(path(f'M{tip[0] - 5:.1f},{tip[1]:.1f} q5,6 10,0', 'none', INK, 1.8))
    if pose != 'attack':
        out.append(circle((tip[0], tip[1] + 1), 3.6, '#8c806a', INK, 1.1))
    for sgn in (-1, 1):
        bx = 20 + sgn * 4
        out.append(path(f'M{bx:.1f},-16 q{6 * sgn},-1 {7 * sgn},-9 q{1 * sgn},4.2 {-4 * sgn},9 Z', BONE, INK, 1.0))
    for x in (-22, 20):
        out.append(wheel((x, -7), 7, turn, AUB_D))
    return ''.join(out)


def flying_stone(frame=0):
    """A thrown stone in flight (frame 0), and the scatter of pebbles where it lands (frame 1)."""
    stone = '#8c806a'
    if frame == 1:
        out = [ellipse((0, 2), 14, 5, INK, 'none', 0, extra='opacity="0.22"')]
        for dx, dy, r in ((-9, 0, 3.2), (-2, -3, 3.8), (6, 0, 3), (11, 3, 2.4), (-5, 4, 2.6), (2, 4, 2.8)):
            out.append(circle((dx, dy), r, stone, INK, 1.1))
        for a in (-150, -110, -70, -30):
            out.append(line(polar((0, -2), a, 9), polar((0, -2), a, 15), EMBER, 1.4))
        return ''.join(out)
    out = []
    for k, dy in enumerate((-4, 0, 4)):
        out.append(line((-30 + k * 3, dy - 2), (-8, dy - 1), INK, 1, extra='opacity="0.6"'))
    out.append(circle((0, 0), 5.5, stone, INK, 1.4) + circle((-1.5, -1.5), 1.6, '#b9ad92', 'none', 0))
    return ''.join(out)


# Airavata keeps the exact outline of the Pattachitra drawing, repainted in comic colours with
# gold added, as the approved mockups show.
_AIRAVATA_COLOURS = {
    A.INK: INK, A.INDIGO: GREEN, A.INDIGO_D: GREEN_D, A.RED: MAROON, A.RED_D: MAROON_D, A.GOLD: GOLD,
    A.OCHRE: GOLD_D, A.OCHRE_D: GOLD_D, Z.ROSE: ROSE, Z.HIDE: '#f7f1e4', Z.HIDE_S: '#e4dccb', Z.HIDE_D: '#c9bea8',
}


def _repaint(svg, thin=0.8):
    for a, b in _AIRAVATA_COLOURS.items():
        svg = svg.replace(f'"{a}"', f'"{b}"')
    return re.sub(r'stroke-width="([0-9.]+)"', lambda m: f'stroke-width="{float(m.group(1)) * thin:.2f}"', svg)


def airavata(pose='idle'):
    """Airavata, Indra's white elephant, as a comic draws a royal elephant: the Pattachitra
    drawing's shape repainted, a green and red blanket, a gold head plate with a red jewel,
    a gold blanket border, gold anklets and gold-capped tusks."""
    out = [_repaint(Z.airavata(pose))]
    out.append(gold_poly([(35, -80), (40, -84), (48, -83), (52, -77), (49, -63), (44, -60), (37, -63)]))
    out.append(circle((44, -71), 2.8, MAROON, INK, 0.7))
    out.append(gold_path('M-22,-72 C-8,-76 8,-76 20,-72', 2.0))
    out.append(gold_line((-24, -40.5), (22, -40.5), 2.2))
    for x in (-26, -14, 10, 20):
        out.append(gold_line((x - 5, -6), (x + 5, -6), 2.2))
    tusks = ((66, -47), (68, -38)) if pose == 'trumpet' else ((63, -44), (66, -34))
    for tip in tusks:
        out.append(gold_dot(tip, 1.5))
    return ''.join(out)


# ---------------------------------------------------------------- astra effects

BLAST_RX = (10, 36, 44)   # artManifest BLAST_RING_RX: the game reads these radii
GUST_RX = (12, 40, 46)    # artManifest GUST_RING_RX


def blast(frame):
    """The Agneyastra's blast, centred on (0, 0): a jagged comic explosion lying on the ground, red
    outside, yellow inside, with a white-hot core."""
    rx = BLAST_RX[frame]
    out = []
    for r_out, r_in, n, fill, rot in ((1.25, 0.78, 11, MAROON, 0.2 * frame), (0.9, 0.52, 9, GOLD, 0.4 + 0.2 * frame),
                                      (0.45, 0.3, 7, '#ffffff', 0.1)):
        q = []
        for k in range(n * 2):
            a = math.pi * k / n + rot
            r = rx * (r_out * (1 - 0.09 * ((k * 7) % 3)) if k % 2 == 0 else r_in)
            q.append((math.cos(a) * r, math.sin(a) * r * 0.55 - rx * 0.18))
        out.append(poly(q, fill, INK, 1.4 if fill != '#ffffff' else 0) if fill != '#ffffff' else poly(q, fill, 'none', 0))
    return ''.join(out)


def gust(frame):
    """Durjaya's wind astra, centred on (0, 0): a pale blue whirl of curling wind lines with a few
    torn leaves."""
    rx = GUST_RX[frame]
    ry = rx * 0.5
    out = [ellipse((0, 0), rx, ry, 'none', SKY_D, 1.6, extra='stroke-dasharray="4 3"')]
    for k in range(3):
        r = rx * (0.8 - k * 0.22)
        a0 = frame * 40 + k * 120
        p1 = (r * math.cos(math.radians(a0)), r * 0.5 * math.sin(math.radians(a0)))
        p2 = (-r * math.cos(math.radians(a0)), -r * 0.5 * math.sin(math.radians(a0)))
        d = f'M{p1[0]:.1f},{p1[1]:.1f} A{r:.1f},{r * 0.5:.1f} 0 0 1 {p2[0]:.1f},{p2[1]:.1f}'
        out.append(path(d, 'none', INK, 3.8) + path(d, 'none', SKY, 2.2))
    for k in range(5):
        p = (rx * 0.9 * math.cos(math.radians(k * 72 + frame * 25)), rx * 0.45 * math.sin(math.radians(k * 72 + frame * 25)) - 6)
        out.append(path(f'M{p[0] - 3:.1f},{p[1]:.1f} Q{p[0]:.1f},{p[1] - 4:.1f} {p[0] + 4:.1f},{p[1] - 3:.1f} Q{p[0] + 1:.1f},{p[1] + 1:.1f} {p[0] - 3:.1f},{p[1]:.1f} Z',
                        LEAF, INK, 0.9))
    return ''.join(out)
