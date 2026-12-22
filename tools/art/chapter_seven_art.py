"""Chapter seven art for Churn of Ages, the amrita finale: the amrita pot, Dhanvantari who
carries it up from the ocean, the pot on the warded altar and in the holder's pavilion, Mohini,
and Svarbhanu in his deva disguise and unmasked under the Sudarshana chakra, plus the countdown and
spellbound marks and the story panels. Same Pattachitra style and tile maths (56 x 28 tiles) as
camp_art.py, from the approved finale concepts.

Characters face right with their feet at (0, 0); y grows downward.
"""
import math

from camp_art import (INK, CREAM, CONCH, RED, RED_D, OCHRE, OCHRE_D, INDIGO, INDIGO_D, GREEN, GREEN_D, LEAF,
                      EARTH, SAND, MILK, TEAL, GOLD, P, f, pts, poly, line, pline, circle, ellipse,
                      path, lerp, Box, svg, ground, vb_for)
import camp_art as A
import characters as C
from characters import limb, arm, polar, head, halo, crown, skirt, torso, legs, shadow, DEVA_SKIN, ASURA_SKIN
import asura_art as S
import chapter_three_art as Y

# Amrita: a gold pot with a pale, glowing nectar.
POT = '#e6b53c'
POT_D = '#b07a1c'
POT_L = '#f6d77a'
NECTAR = '#fff6d8'
GLOW = '#fde9a8'
# Vishnu's forms (Dhanvantari, Mohini's lord) in Pattachitra blue.
VISHNU = '#4f6fb0'
VISHNU_D = '#34508a'
SILK_Y = '#f2c14e'
MOHINI_SARI = '#c2354a'
MOHINI_SARI_D = '#8e2235'
SPELL = '#c77dba'
SPELL_L = '#ecc6e4'
NIGHT = '#1c2240'
NIGHT_L = '#2d3766'


# ---------------------------------------------------------------- the amrita pot

def amrita_pot(s=1.0, glow=True, frame=0):
    """The amrita kalasha, base at (0, 0): a round gold belly with a red band and lotus dots, a
    narrow neck, a lid with a bud knob, nectar shining at the rim. With glow, soft rays round it
    and a couple of drops lifting off; frame 1 turns the rays a little."""
    k = s
    out = []
    if glow:
        for i in range(12):
            a = math.radians(i * 30 + frame * 15)
            r1, r2 = 20 * k, (30 if i % 2 == 0 else 26) * k
            cx, cy = 0, -14 * k
            out.append(line((cx + math.cos(a) * r1, cy + math.sin(a) * r1), (cx + math.cos(a) * r2, cy + math.sin(a) * r2), GOLD, 2 * k))
        out.append(circle((0, -14 * k), 19 * k, GLOW, 'none', 0, extra='fill-opacity="0.55"'))
    out.append(ellipse((0, 0), 10 * k, 3 * k, INK, 'none', 0, extra='fill-opacity="0.2"'))
    # Foot ring.
    out.append(poly([(-5 * k, 0), (5 * k, 0), (4 * k, -3 * k), (-4 * k, -3 * k)], POT_D, sw=1.4 * k))
    # Belly.
    out.append(ellipse((0, -11 * k), 11 * k, 9 * k, POT, sw=1.8 * k))
    out.append(path(f'M{f(-10.4 * k)},{f(-9 * k)} Q0,{f(-4 * k)} {f(10.4 * k)},{f(-9 * k)} L{f(10.8 * k)},{f(-12 * k)} Q0,{f(-7 * k)} {f(-10.8 * k)},{f(-12 * k)} Z', RED, INK, 1.1 * k))
    for i in range(5):
        x = -7 * k + i * 3.5 * k
        out.append(circle((x, -8.6 * k + abs(x) * 0.12), 0.9 * k, CONCH, sw=0))
    out.append(path(f'M{f(-6 * k)},{f(-16 * k)} q2,-3 5,-2', 'none', POT_L, 1.6 * k))
    # Neck, rim and lid.
    out.append(poly([(-4 * k, -19 * k), (4 * k, -19 * k), (3 * k, -23 * k), (-3 * k, -23 * k)], POT, sw=1.4 * k))
    out.append(ellipse((0, -23.5 * k), 6.5 * k, 2 * k, POT_D, sw=1.3 * k))
    out.append(ellipse((0, -24 * k), 5 * k, 1.3 * k, NECTAR, 'none', 0))
    out.append(path(f'M{f(-5 * k)},{f(-25 * k)} Q0,{f(-32 * k)} {f(5 * k)},{f(-25 * k)} Z', POT, INK, 1.3 * k))
    out.append(path(f'M0,{f(-30 * k)} q-2,-3 0,-5 q2,2 0,5', RED, INK, 1 * k))
    if glow:
        for dx, dy, r in ((-9, -33, 1.6), (8, -36, 1.2), (12, -28, 1.0)):
            ddy = dy - frame * 2
            out.append(path(f'M{f(dx * k)},{f((ddy - 2.2 * r) * k)} q{f(r * k)},{f(1.6 * r * k)} 0,{f(2.4 * r * k)} q{f(-r * k)},{f(-0.8 * r * k)} 0,{f(-2.4 * r * k)} Z', NECTAR, POT_D, 0.8 * k))
    return ''.join(out)


def pot_icon(s=1.0):
    """The pot as a header or bar icon, about 24 x 24."""
    return f'<g transform="translate(0 11) scale({0.48 * s})">{amrita_pot(1.0, glow=False)}</g>'


def countdown_ring(frac, r=18, s=1.0):
    """A ring that empties as the countdown runs, with the pot in the middle."""
    a = 2 * math.pi * max(0.0, min(1.0, frac))
    out = [circle((0, 0), r, CREAM, INK, 2)]
    if frac >= 0.999:
        out.append(circle((0, 0), r - 3, 'none', GOLD, 5))
    elif frac > 0.001:
        x1, y1 = 0, -(r - 3)
        x2, y2 = math.sin(a) * (r - 3), -math.cos(a) * (r - 3)
        big = 1 if a > math.pi else 0
        out.append(path(f'M{f(x1)},{f(y1)} A{r - 3},{r - 3} 0 {big} 1 {f(x2)},{f(y2)}', 'none', GOLD, 5))
    k = r / 43
    out.append(f'<g transform="translate(0 {f(r * 0.5)}) scale({f(k)})">{amrita_pot(1.0, glow=False)}</g>')
    return f'<g transform="scale({s})">{"".join(out)}</g>'


# ---------------------------------------------------------------- the pot on the map

def altar_with_amrita(frame=0):
    """The shore altar with the amrita pot on its lotus, under the ward's dome, as the finale's
    raid map shows it. The altar's top is gold, like the Kalpavriksha's."""
    out = []
    t1 = Box(0.1, 0.1, 1.8, 1.8, 0, 8)
    out.append(t1.draw('#efe2c4', '#cdb98f', '#b09c72'))
    for face in 'LR':
        fn = t1.L if face == 'L' else t1.R
        for k in range(6):
            p = fn((k + 0.5) / 6 * 1.8, 1.5)
            out.append(path(f'M{f(p[0] - 4)},{f(p[1])} q4,-7 8,0', OCHRE, INK, 0.9))
    t2 = Box(0.4, 0.4, 1.2, 1.2, 8, 16)
    out.append(t2.draw('#f6ecd3', GOLD, OCHRE_D))
    for face in 'LR':
        out.append(t2.dots(face, 12, 5, RED, r=1))
    c = P(1, 1, 16)
    out.append(path(f'M{f(c[0] - 36)},{f(c[1])} A36,18 0 0 1 {f(c[0] + 36)},{f(c[1])}', 'none', INDIGO, 2.2, extra='stroke-dasharray="5 4"'))
    out.append(A.lotus((c[0], c[1] - 1), open_=1.1))
    out.append(f'<g transform="translate({f(c[0])} {f(c[1] - 3)}) scale(0.95)">{amrita_pot(1.0, True, frame)}</g>')
    dome = f'M{f(c[0] - 30)},{f(c[1])} A30,44 0 0 1 {f(c[0] + 30)},{f(c[1])} A30,15 0 0 1 {f(c[0] - 30)},{f(c[1])} Z'
    out.append(path(dome, MILK, INDIGO, 1.8, extra='fill-opacity="0.35"'))
    out.append(path(f'M{f(c[0] - 36)},{f(c[1])} A36,18 0 0 0 {f(c[0] + 36)},{f(c[1])}', 'none', INDIGO, 2.4, extra='stroke-dasharray="5 4"'))
    return ''.join(out)


def camp_amrita(asura=False):
    """The pot as it stands by the holder's Sabha (2 x 2): a small four-pillared pavilion with a
    lotus dome. The asura holder's pavilion is basalt and maroon."""
    out = []
    top, left, right = ('#efe2c4', GOLD, OCHRE_D) if not asura else (S.BASALT_T, S.BASALT_L, S.BASALT_R)
    b = Box(0.2, 0.2, 1.6, 1.6, 0, 6)
    out.append(b.draw(top, left, right, sw=1.4))
    for face in 'LR':
        out.append(b.dots(face, 3, 6, RED if not asura else S.EMBER, r=1))
    pillar = '#f6ecd3' if not asura else S.SOOT_L
    corners = [(0.45, 0.45), (1.55, 0.45), (0.45, 1.55), (1.55, 1.55)]
    back = [corners[0], corners[1], corners[2]]
    for gx, gy in back:
        p0, p1 = P(gx, gy, 6), P(gx, gy, 40)
        out.append(line(p0, p1, INK, 5) + line(p0, p1, pillar, 3))
    c = P(1, 1, 6)
    out.append(f'<g transform="translate({f(c[0])} {f(c[1])}) scale(0.7)">{amrita_pot(1.0)}</g>')
    p0, p1 = P(1.55, 1.55, 6), P(1.55, 1.55, 40)
    out.append(line(p0, p1, INK, 5) + line(p0, p1, pillar, 3))
    roof = Box(0.3, 0.3, 1.4, 1.4, 40, 44)
    out.append(roof.draw(RED if not asura else S.MAROON, RED_D if not asura else S.MAROON_D, RED_D if not asura else S.MAROON_D, sw=1.4))
    rc = P(1, 1, 44)
    out.append(path(f'M{f(rc[0] - 30)},{f(rc[1])} Q{f(rc[0] - 26)},{f(rc[1] - 22)} {f(rc[0])},{f(rc[1] - 30)} Q{f(rc[0] + 26)},{f(rc[1] - 22)} {f(rc[0] + 30)},{f(rc[1])} Z',
                    OCHRE if not asura else S.SOOT, INK, 1.8))
    for k in range(5):
        x = rc[0] - 20 + k * 10
        out.append(path(f'M{f(x)},{f(rc[1] - 2)} q0,-10 5,-16', 'none', OCHRE_D if not asura else S.SOOT_L, 1.2))
    out.append(circle((rc[0], rc[1] - 33), 3.4, GOLD, sw=1.2))
    return ''.join(out)


# ---------------------------------------------------------------- Dhanvantari

def dhanvantari(pose='idle'):
    """The physician of the gods who brings the amrita up from the ocean, drawn 1.5x a troop: four
    arms, Vishnu's blue skin, a yellow silk dhoti, a tall crown and halo. One front hand holds up
    the amrita pot, the other a bunch of healing herbs; the back hands hold the conch and the
    chakra. 'rise' shows him from the waist up, lifted by the foam."""
    out = []
    g = []
    hip, sh = -20, -38
    hc = (3, sh - 10)
    g.append(halo((hc[0] - 1, hc[1] - 3), 15))
    # Back arms: conch high behind, chakra high in front.
    ab1, _, h1 = arm((-3, sh + 3), -165, -115, 10, 9, VISHNU, 4.4)
    ab2, _, h2 = arm((5, sh + 3), -15, -75, 10, 10, VISHNU, 4.4)
    g += [ab1, ab2]
    g.append(path(f'M{f(h1[0] - 5)},{f(h1[1] - 2)} q3,-7 9,-3 q2,4 -3,7 q-5,1 -6,-4 Z', CONCH, INK, 1.2))
    g.append(path(f'M{f(h1[0] - 1)},{f(h1[1] - 4)} q2,1 3,3', 'none', INK, 0.8))
    g.append(circle(h2, 5.2, GOLD, INK, 1.3) + circle(h2, 2.4, RED, INK, 0.8))
    for i in range(8):
        a = math.radians(i * 45)
        g.append(line((h2[0] + math.cos(a) * 5.4, h2[1] + math.sin(a) * 5.4), (h2[0] + math.cos(a) * 7.2, h2[1] + math.sin(a) * 7.2), OCHRE_D, 1.2))
    if pose != 'rise':
        bl, fl, feet = legs(hip, 0, VISHNU, 4.8)
        g += [bl, fl, feet]
        g.append(skirt(hip, 6.5, 7.5, -7, SILK_Y, RED, 'dots'))
    else:
        g.append(skirt(hip, 6.5, 7.5, -13, SILK_Y, RED, 'dots'))
    g.append(torso(hip, sh, 6.5, 7.5, VISHNU))
    # Sacred thread and a garland of tulsi leaves.
    g.append(path(f'M-5,{sh + 2} Q2,{sh + 20} 8,{sh + 2}', 'none', GREEN_D, 2.6))
    for t_ in range(7):
        x = -4 + t_ * 2
        g.append(ellipse((x, sh + 6 + 8 * math.sin(t_ / 6 * math.pi)), 1.3, 0.8, LEAF, sw=0.4))
    g.append(head(hc, VISHNU, 'deva'))
    g.append(crown((hc[0], hc[1] - 4), 14))
    g.append(path(f'M{f(hc[0] - 8)},{f(hc[1] - 2)} q-4,8 -2,16', 'none', INK, 3))
    # Front arms: herbs low, pot raised.
    fa1, _, fh1 = arm((-2, sh + 4), 110, 60, 8, 7, VISHNU, 4.6)
    fa2, _, fh2 = arm((6, sh + 4), 40, -20, 9, 9, VISHNU, 4.6)
    g += [fa1]
    for dx in (-3, 0, 3):
        g.append(line((fh1[0], fh1[1]), (fh1[0] + dx, fh1[1] + 8), GREEN_D, 1.4))
        g.append(ellipse((fh1[0] + dx * 1.3, fh1[1] + 9), 1.6, 2.6, LEAF, sw=0.6))
    g.append(fa2)
    g.append(f'<g transform="translate({f(fh2[0] + 3)} {f(fh2[1] + 4)}) scale(0.55)">{amrita_pot(1.0, glow=pose == "rise")}</g>')
    out.append(f'<g transform="scale(1.5)">{"".join(g)}</g>')
    if pose != 'rise':
        out.insert(0, shadow(18))
    return ''.join(out)


# ---------------------------------------------------------------- Mohini

def mohini(pose='idle'):
    """Mohini, the enchantress Vishnu became to win the pot back, drawn 1.3x a troop: golden skin,
    a red sari with a gold border and its end flying, a long braid with jasmine, gold jewellery,
    the amrita pot on her hip. 'dance' lifts one heel and raises the free hand."""
    dance = pose == 'dance'
    out = [shadow(13)]
    g = []
    hip, sh = -21, -37
    hc = (3, sh - 9.5)
    # Braid down the back with jasmine.
    g.append(path(f'M{f(hc[0] - 7)},{f(hc[1] - 2)} Q{f(hc[0] - 13)},{f(sh + 10)} {f(hc[0] - 9)},{f(hip + 2)}', 'none', INK, 4.2))
    for t_ in range(5):
        p = (hc[0] - 9 - 2 * math.sin(t_ / 4 * math.pi), hc[1] + 4 + t_ * 6)
        g.append(circle(p, 1.3, CONCH, INK, 0.5))
    # Flying end of the sari behind.
    g.append(path(f'M-4,{sh + 2} C-16,{sh} -24,{sh + 8} -26,{sh + 16} C-20,{sh + 12} -14,{sh + 12} -6,{sh + 10} Z', MOHINI_SARI, INK, 1.4))
    g.append(path(f'M-26,{sh + 16} C-20,{sh + 12} -14,{sh + 12} -6,{sh + 10}', 'none', GOLD, 1.4))
    step = 3 if dance else 0
    back = limb((-1.5, hip), (-4 - step, -1.5 - (5 if dance else 0)), DEVA_SKIN, 4.2)
    front = limb((2.5, hip), (4 + step, -1.5), DEVA_SKIN, 4.2)
    g += [back, front]
    g.append(ellipse((5.6 + step, -1.2), 3.2, 1.5, DEVA_SKIN, sw=1.1))
    g.append(line((2.6 + step, -3.4), (7.6 + step, -3.4), GOLD, 1.4))
    # Pleated sari skirt, longer and fuller than a troop's.
    g.append(poly([(-7, hip - 2), (8, hip - 2), (11, -4), (-9, -4)], MOHINI_SARI, sw=1.8))
    for x in (-4, 0, 4, 8):
        g.append(line((x * 0.6, hip), (x, -5), MOHINI_SARI_D, 1.1))
    g.append(poly([(-9, -7), (11, -7), (11, -4), (-9, -4)], GOLD, sw=1.1))
    g.append(torso(hip, sh, 5.5, 6.5, DEVA_SKIN, armor=MOHINI_SARI, armor_trim=GOLD, thread=False))
    # Sari end over the shoulder.
    g.append(poly([(-5.5, sh + 1), (-2, sh), (7, hip - 4), (3, hip - 2)], MOHINI_SARI, sw=1.1))
    g.append(line((-2, sh), (7, hip - 4), GOLD, 1.1))
    g.append(head(hc, DEVA_SKIN, 'deva'))
    g.append(path(f'M{f(hc[0] - 8.6)},{f(hc[1])} A8.6,8.6 0 0 1 {f(hc[0] + 5)},{f(hc[1] - 7.5)} L{f(hc[0] - 2)},{f(hc[1] - 3)} Z', INK, INK, 1))
    g.append(circle((hc[0] - 6, hc[1] - 7), 3.2, INK, sw=0))
    for i in range(4):
        g.append(circle((hc[0] - 9 + i * 2, hc[1] - 9.5 + abs(i - 1.5)), 1.1, CONCH, INK, 0.4))
    g.append(circle((hc[0] + 5.4, hc[1] - 3.2), 0.9, RED, sw=0))
    # Arms: the pot on her hip, the other hand raised in a mudra when dancing.
    fa, _, fh = arm((6, sh + 3), 80, 170, 7, 6, DEVA_SKIN, 4)
    g.append(fa)
    g.append(f'<g transform="translate({f(fh[0] + 3)} {f(fh[1] + 7)}) scale(0.5)">{amrita_pot(1.0, glow=False)}</g>')
    if dance:
        ba, _, bh = arm((-3, sh + 3), -150, -80, 7, 6, DEVA_SKIN, 4)
    else:
        ba, _, bh = arm((-3, sh + 3), 110, 70, 7, 6, DEVA_SKIN, 4)
    g.insert(3, ba)
    for p in (fh, bh):
        g.append(line((p[0] - 2.5, p[1] - 3), (p[0] + 2.5, p[1] - 3), GOLD, 1.6))
    out.append(f'<g transform="scale(1.3)">{"".join(g)}</g>')
    return ''.join(out)


def spell_swirl(c=(0, 0), s=1.0):
    """Mohini's spell over a guard's head: a violet spiral with petals and sparkles."""
    x, y = c
    k = s
    out = [path(f'M{f(x)},{f(y)} m-1,0 a1,1 0 1 1 2,0 a3,3 0 1 1 -5,-1 a5,5 0 1 1 9,2', 'none', SPELL, 1.6 * k)]
    for dx, dy in ((-8, -2), (8, -6), (2, -10)):
        p = (x + dx * k, y + dy * k)
        out.append(ellipse(p, 2.2 * k, 1.2 * k, SPELL_L, SPELL, 0.8 * k))
    for dx, dy in ((-6, -9), (9, 1)):
        p = (x + dx * k, y + dy * k)
        out.append(path(f'M{f(p[0])},{f(p[1] - 2.4 * k)} L{f(p[0])},{f(p[1] + 2.4 * k)} M{f(p[0] - 2.4 * k)},{f(p[1])} L{f(p[0] + 2.4 * k)},{f(p[1])}', 'none', GOLD, 1.2 * k))
    return ''.join(out)


def spellbound(body, s=1.0):
    """A guard under Mohini's spell: the swirl over the head, and the figure a little faded."""
    return f'<g opacity="0.72">{body}</g>' + spell_swirl((2, -58 * s), s)


# ---------------------------------------------------------------- Svarbhanu

def svarbhanu(pose='disguised'):
    """Svarbhanu, the asura who slipped in among the devas, drawn 1.2x a troop. 'disguised': he
    wears deva dress (indigo, ochre helmet) and deva skin, but his shadow on the ground has horns,
    and the cup in his hand is held out for nectar. 'unmasked': the disguise falls away, green
    skin and horns showing, as the Sudarshana chakra spins over him."""
    out = []
    g = []
    hip, sh = -20, -36
    hc = (3, sh - 9.5)
    unmasked = pose == 'unmasked'
    skin = ASURA_SKIN if unmasked else DEVA_SKIN
    # The tell: a long shadow with horns.
    sh_body = ('M0,-1 L-34,-3 Q-42,-6 -47,-4 L-52,-12 L-51,-3 L-55,-4 L-58,-12 L-57,-2 Q-60,2 -56,4 '
               'Q-50,7 -42,5 L-34,3 L0,3 Z')
    out.append(path(sh_body, INK, 'none', 0, extra='fill-opacity="0.38"'))
    bl, fl, feet = legs(hip, 2 if unmasked else 0, skin, 4.6)
    g += [bl, fl, feet]
    if unmasked:
        g.append(skirt(hip, 6, 7, -9, S.MAROON, S.BONE))
        g.append(torso(hip, sh, 6, 7, skin, armor=S.SOOT, armor_trim=S.BONE))
        # The deva cloak slipping off.
        g.append(path(f'M-6,{sh + 6} C-14,{sh + 16} -12,{hip + 6} -18,{hip + 14} L-8,{hip + 12} C-6,{hip} -4,{sh + 14} 0,{sh + 8} Z', INDIGO, INK, 1.4))
        g.append(path(f'M-18,{hip + 14} L-8,{hip + 12}', 'none', OCHRE, 1.6))
        g.append(head(hc, skin, 'danava'))
        g.append(C.horns((hc[0], hc[1])))
        g.append(C.hair_spiky((hc[0] - 2, hc[1] - 1)))
        # The fallen helmet by his feet.
        g.append(path('M10,-2 Q16,-12 22,-2 Z', OCHRE, INK, 1.3))
        ba, _, bh = arm((-3, sh + 3), -150, -110, 7, 7, skin)
        fa, _, fh = arm((6, sh + 3), -30, -80, 7, 7, skin)
        g.insert(0, ba)
        g.append(fa)
    else:
        g.append(skirt(hip, 6, 7, -9, INDIGO, OCHRE))
        g.append(torso(hip, sh, 6, 7, skin, armor=INDIGO, armor_trim=OCHRE))
        g.append(head(hc, skin, 'deva'))
        g.append(path(f'M{f(-6.5)},{f(sh - 14)} Q{f(1)},{f(sh - 30)} {f(10)},{f(sh - 15)} Z', OCHRE, INK, 1.6))
        g.append(poly([(-7.5, sh - 15.5), (11, sh - 15.5), (11, sh - 12.5), (-7.5, sh - 12.5)], RED, sw=1.2))
        # A sideways glance: the eye's brow tilts like an asura's.
        g.append(path(f'M{f(hc[0] + 0.5)},{f(hc[1] - 5.2)} L{f(hc[0] + 7)},{f(hc[1] - 3.6)}', 'none', INK, 1.6))
        fa, _, fh = arm((6, sh + 3), 20, -10, 7, 6, skin)
        g.append(fa)
        g.append(path(f'M{f(fh[0] + 1)},{f(fh[1] - 5)} l7,0 l-1.5,6 l-4,0 Z', POT, INK, 1.1))
        ba, _, bh = arm((-3, sh + 3), 100, 80, 7, 7, skin)
        g.insert(0, ba)
    out.append(f'<g transform="scale(1.2)">{"".join(g)}</g>')
    if unmasked:
        out.append(f'<g transform="translate(8 -86)">{sudarshana(11, 0)}</g>')
    return ''.join(out)


def sudarshana(r=11, spin=0):
    """Vishnu's discus, spinning: a gold ring with flame teeth round a red hub."""
    out = []
    for i in range(12):
        a = math.radians(i * 30 + spin)
        tip = (math.cos(a) * (r + 6), math.sin(a) * (r + 6))
        l_ = (math.cos(a - 0.2) * r, math.sin(a - 0.2) * r)
        rr = (math.cos(a + 0.2) * r, math.sin(a + 0.2) * r)
        out.append(poly([l_, tip, rr], S.EMBER if i % 2 else OCHRE, sw=0.9))
    out.append(circle((0, 0), r, GOLD, INK, 1.8))
    out.append(circle((0, 0), r * 0.62, CONCH, INK, 1.2))
    for i in range(8):
        a = math.radians(i * 45 + spin)
        out.append(line((0, 0), (math.cos(a) * r * 0.62, math.sin(a) * r * 0.62), OCHRE_D, 1.2))
    out.append(circle((0, 0), r * 0.25, RED, INK, 1))
    for d in (-1, 1):
        out.append(path(f'M{f(d * (r + 9))},{f(-4)} q{f(d * 4)},4 0,8', 'none', OCHRE, 1.6))
    return ''.join(out)


def disguise_mark(s=1.0):
    """The watchtower's mark for a stranger in deva dress: a mask with a horn showing behind."""
    k = s
    out = [path(f'M{f(-2 * k)},{f(-9 * k)} Q{f(2 * k)},{f(-16 * k)} {f(6 * k)},{f(-15 * k)} Q{f(3 * k)},{f(-12 * k)} {f(2 * k)},{f(-8 * k)} Z', CONCH, INK, 1 * k)]
    out.append(path(f'M{f(-9 * k)},{f(-6 * k)} Q0,{f(-12 * k)} {f(9 * k)},{f(-6 * k)} Q{f(8 * k)},{f(4 * k)} 0,{f(7 * k)} Q{f(-8 * k)},{f(4 * k)} {f(-9 * k)},{f(-6 * k)} Z', DEVA_SKIN, INK, 1.4 * k))
    out.append(ellipse((-3.5 * k, -2 * k), 2.2 * k, 1.3 * k, INK, 'none', 0))
    out.append(ellipse((3.5 * k, -2 * k), 2.2 * k, 1.3 * k, INK, 'none', 0))
    out.append(path(f'M{f(-3 * k)},{f(3 * k)} q3,1.6 6,0', 'none', RED, 1.1 * k))
    return ''.join(out)


# ---------------------------------------------------------------- the moon and Lakshmi (story only)

def chandra(s=1.0):
    """Chandra, the moon, as Pattachitra shows him: a pale crescent with a calm face."""
    k = s
    out = [circle((0, 0), 22 * k, '#f7f1dc', INK, 2 * k)]
    out.append(circle((9 * k, -5 * k), 19 * k, NIGHT_L, 'none', 0))
    out.append(eye_closed((-10 * k, -3 * k), k))
    out.append(path(f'M{f(-14 * k)},{f(6 * k)} q3,2 6,0', 'none', RED, 1.2 * k))
    return ''.join(out)


def eye_closed(c, k=1.0):
    x, y = c
    return path(f'M{f(x - 3 * k)},{f(y)} q{f(3 * k)},{f(2.4 * k)} {f(6 * k)},0', 'none', INK, 1.3 * k)


def lakshmi(s=1.0):
    """Lakshmi seated on a pink lotus, holding two lotuses, a red sari and gold crown; drawn from
    the waist up on her flower, facing out."""
    k = s
    out = []
    # Lotus seat.
    for i in range(7):
        a = math.radians(200 + i * 23)
        cx, cy = math.cos(a) * 20 * k, 6 * k + math.sin(a) * 6 * k
        out.append(path(f'M{f(cx - 6 * k)},{f(cy + 6 * k)} Q{f(cx)},{f(cy - 12 * k)} {f(cx + 6 * k)},{f(cy + 6 * k)} Z', '#f2a7b8', INK, 1.1 * k))
    out.append(ellipse((0, 10 * k), 24 * k, 5 * k, '#e57e98', INK, 1.3 * k))
    # Body.
    out.append(path(f'M{f(-14 * k)},{f(6 * k)} Q{f(-12 * k)},{f(-22 * k)} 0,{f(-24 * k)} Q{f(12 * k)},{f(-22 * k)} {f(14 * k)},{f(6 * k)} Z', MOHINI_SARI, INK, 1.6 * k))
    out.append(path(f'M{f(-14 * k)},{f(6 * k)} L{f(14 * k)},{f(6 * k)}', 'none', GOLD, 2 * k))
    out.append(circle((0, -33 * k), 9 * k, DEVA_SKIN, INK, 1.6 * k))
    out.append(eye_closed((-3.5 * k, -33 * k), k * 0.8) + eye_closed((3.5 * k, -33 * k), k * 0.8))
    out.append(circle((0, -37.5 * k), 1 * k, RED, sw=0))
    out.append(f'<g transform="translate(0 {f(-38 * k)}) scale({k})">{crown((0, 0), 10)}</g>')
    for d in (-1, 1):
        hx, hy = d * 15 * k, -12 * k
        out.append(line((d * 8 * k, -20 * k), (hx, hy), DEVA_SKIN, 3.4 * k))
        out.append(line((hx, hy), (hx + d * 2 * k, hy - 12 * k), GREEN_D, 1.3 * k))
        out.append(path(f'M{f(hx + d * 2 * k - 4 * k)},{f(hy - 12 * k)} Q{f(hx + d * 2 * k)},{f(hy - 22 * k)} {f(hx + d * 2 * k + 4 * k)},{f(hy - 12 * k)} Z', '#f2a7b8', INK, 1 * k))
    # Gold coins falling from the lower hand.
    for i in range(3):
        out.append(circle((18 * k, -2 * k + i * 6 * k), 1.8 * k, GOLD, INK, 0.6 * k))
    return ''.join(out)


# ---------------------------------------------------------------- story panels

def _sky(x0, y0, iw, cols, band=66):
    return [f'<rect x="{x0}" y="{y0 + k * band}" width="{iw}" height="{band}" fill="{c}"/>' for k, c in enumerate(cols)]


def _mandara(mx, top, base_y, w=46):
    g = [poly([(mx - w, base_y), (mx, top), (mx + w, base_y)], '#6f5634', sw=2.5)]
    for yy in (top + (base_y - top) * 0.5, top + (base_y - top) * 0.78):
        half = w * (yy - top) / (base_y - top)
        cl = [(mx - half - 6 + t_ * (2 * half + 12) / 20, yy + 8 * math.sin(t_ / 20 * math.pi)) for t_ in range(21)]
        g.append(A.tube(cl, [6] * 21, TEAL, band=GOLD, band_every=2, dots=CONCH))
    return g


def _banks(x0, y0, iw, ih, bank_y, devas=3, asuras=3, fill=SAND, dpose='idle', apose='idle', sc=0.95):
    g = [poly([(x0 - 5, bank_y - 18), (x0 + 140, bank_y - 18), (x0 + 165, ih + y0 + 5), (x0 - 5, ih + y0 + 5)], fill, sw=2.5),
         poly([(x0 + iw + 5, bank_y - 18), (x0 + iw - 150, bank_y - 18), (x0 + iw - 175, ih + y0 + 5), (x0 + iw + 5, ih + y0 + 5)], fill, sw=2.5)]
    for i in range(devas):
        g.append(f'<g transform="translate({x0 + 40 + i * 36} {bank_y + 4}) scale({sc})">{C.guardian(dpose)}</g>')
    for i in range(asuras):
        g.append(f'<g transform="translate({x0 + iw - 40 - i * 36} {bank_y + 4}) scale(-{sc} {sc})">{C.danava(apose)}</g>')
    return g


def _wrap(out, g, cid, w, h, x0, y0, iw, ih):
    out.insert(1, f'<clipPath id="{cid}"><rect x="{x0}" y="{y0}" width="{iw}" height="{ih}"/></clipPath>')
    out.append(f'<g clip-path="url(#{cid})">{"".join(g)}</g>')
    return f'<svg viewBox="0 0 {w} {h}" width="{w}" height="{h}" xmlns="http://www.w3.org/2000/svg">{"".join(out)}</svg>'


def dhanvantari_panel(w=720, h=440, cid='p7a'):
    """The amrita rises: Dhanvantari comes up out of the milk ocean in a ring of foam, holding the
    pot high, its light spreading over a dawn sky, Mount Mandara and Vasuki behind him, while
    the devas and asuras on both banks reach for it."""
    out, (x0, y0, iw, ih) = Y._frame(w, h, '#f4dca0')
    g = _sky(x0, y0, iw, ('#fbe8b8', '#f7d898', '#f2c97c'))
    sx, sea_top = x0 + 336, y0 + 290
    for i in range(24):
        a = math.radians(-180 + i * 7.8)
        g.append(line((sx + math.cos(a) * 90, sea_top - 120 + math.sin(a) * 90), (sx + math.cos(a) * 260, sea_top - 120 + math.sin(a) * 260),
                      '#f3c25a' if i % 2 else '#f9dc8e', 6))
    g += _mandara(x0 + iw - 110, y0 + 100, sea_top)
    g.append(f'<g transform="translate({sx} {sea_top + 30}) scale(2.3)">{dhanvantari("rise")}</g>')
    g += Y._sea(x0, iw, sea_top, 4)
    g.append(ellipse((sx, sea_top + 10), 96, 14, CONCH, '#7f97ad', 1.6))
    for k in range(9):
        a = math.radians(k * 40)
        g.append(circle((sx + math.cos(a) * 90, sea_top + 10 + math.sin(a) * 11), 4, CONCH, '#7f97ad', 1.1))
    g += _banks(x0, y0, iw, ih, y0 + 338, dpose='attack', apose='attack')
    return _wrap(out, g, cid, w, h, x0, y0, iw, ih)


def mohini_panel(w=720, h=440, cid='p7b'):
    """Mohini's ruse: on a dusk shore, Mohini dances between the two sides with the pot on her
    hip; the asuras sit spellbound in a row, swirls over their heads, while the devas wait in a
    row on the other side with their cups."""
    out, (x0, y0, iw, ih) = Y._frame(w, h, '#e7b98a')
    g = _sky(x0, y0, iw, ('#f0c79a', '#e8ad84', '#dd9877'), 70)
    g.append(circle((x0 + 120, y0 + 96), 34, '#f8dca0', '#e7a83a', 2))
    ground_y = y0 + 300
    g.append(f'<rect x="{x0}" y="{ground_y}" width="{iw}" height="200" fill="{SAND}"/>')
    g.append(line((x0, ground_y), (x0 + iw, ground_y), INK, 2.5))
    for i in range(14):
        xx = x0 + 10 + i * 50
        g.append(path(f'M{xx},{ground_y + 20} q10,-8 20,0', 'none', '#cdb17a', 1.6))
    for i in range(4):
        x = x0 + iw - 70 - i * 52
        g.append(f'<g transform="translate({x} {ground_y + 70}) scale(-1.25 1.25)">{C.danava("idle")}</g>')
        g.append(f'<g transform="translate({x - 4} {ground_y - 10}) scale(1.6)">{spell_swirl()}</g>')
    for i in range(3):
        x = x0 + 60 + i * 52
        g.append(f'<g transform="translate({x} {ground_y + 70}) scale(1.25)">{C.guardian("idle")}</g>')
    g.append(f'<g transform="translate({x0 + 318} {ground_y + 100}) scale(2.4)">{mohini("dance")}</g>')
    for dx, dy in ((-80, -170), (60, -200), (100, -120), (-120, -100)):
        g.append(f'<g transform="translate({x0 + 318 + dx} {ground_y + dy}) scale(1.4)">{spell_swirl()}</g>')
    return _wrap(out, g, cid, w, h, x0, y0, iw, ih)


def eclipse_panel(w=720, h=440, cid='p7c'):
    """Svarbhanu caught: under a night sky, the Sun and the Moon point him out among the devas;
    the disguise falls from him as the Sudarshana chakra comes down, and the Sun's disc darkens
    at its edge, the first eclipse."""
    out, (x0, y0, iw, ih) = Y._frame(w, h, NIGHT)
    g = [f'<rect x="{x0}" y="{y0}" width="{iw}" height="{ih}" fill="{NIGHT}"/>']
    for i in range(40):
        xx = x0 + (i * 97) % iw
        yy = y0 + (i * 53) % 220
        g.append(circle((xx, yy), 1.4, CONCH, 'none', 0))
    # Sun, darkening at one edge.
    ux, uy = x0 + 130, y0 + 100
    for k in range(16):
        a = math.radians(k * 22.5)
        g.append(line((ux + math.cos(a) * 44, uy + math.sin(a) * 44), (ux + math.cos(a) * 62, uy + math.sin(a) * 62), '#e7a83a', 3))
    g.append(circle((ux, uy), 40, '#f9d36a', '#e7a83a', 2.4))
    g.append(circle((ux + 26, uy - 8), 36, NIGHT_L, 'none', 0, extra='fill-opacity="0.85"'))
    g.append(eye_closed((ux - 18, uy - 4), 1.6))
    g.append(path(f'M{ux - 22},{uy + 12} q6,3 12,0', 'none', RED, 2))
    g.append(f'<g transform="translate({x0 + iw - 130} {y0 + 96}) scale(1.7)">{chandra()}</g>')
    ground_y = y0 + 330
    g.append(f'<rect x="{x0}" y="{ground_y}" width="{iw}" height="200" fill="#3b3a52"/>')
    g.append(line((x0, ground_y), (x0 + iw, ground_y), INK, 2.5))
    for i in range(3):
        g.append(f'<g transform="translate({x0 + 70 + i * 54} {ground_y + 50}) scale(1.35)">{C.guardian("idle")}</g>')
    g.append(f'<g transform="translate({x0 + 370} {ground_y + 56}) scale(2.2)">{svarbhanu("unmasked")}</g>')
    g.append(f'<g transform="translate({x0 + 520} {ground_y + 50}) scale(1.35)">{mohini("idle")}</g>')
    # Pointing lines from sun and moon.
    g.append(path(f'M{ux + 50},{uy + 30} Q{x0 + 300},{y0 + 170} {x0 + 360},{y0 + 210}', 'none', '#f9d36a', 2.2, extra='stroke-dasharray="6 5"'))
    g.append(path(f'M{x0 + iw - 160},{y0 + 130} Q{x0 + 470},{y0 + 170} {x0 + 400},{y0 + 210}', 'none', CONCH, 2.2, extra='stroke-dasharray="6 5"'))
    return _wrap(out, g, cid, w, h, x0, y0, iw, ih)


def victory_panel(w=720, h=440, cid='p7d'):
    """The amrita is the devas': under a full gold sun, Mohini pours the nectar for a row of
    seated devas, Lakshmi on her lotus above the calm ocean, Mount Mandara resting."""
    out, (x0, y0, iw, ih) = Y._frame(w, h, '#f6dfa6')
    g = _sky(x0, y0, iw, ('#fbeec4', '#f8e0a4', '#f3d084'))
    ux, uy = x0 + 120, y0 + 92
    for k in range(16):
        a = math.radians(k * 22.5)
        g.append(line((ux + math.cos(a) * 46, uy + math.sin(a) * 46), (ux + math.cos(a) * 70, uy + math.sin(a) * 70), '#e7a83a', 3))
    g.append(circle((ux, uy), 40, '#f9e3a6', '#e7a83a', 2.4))
    g += _mandara(x0 + iw - 100, y0 + 110, y0 + 250, 40)
    g += Y._sea(x0, iw, y0 + 250, 2)
    g.append(f'<g transform="translate({x0 + 330} {y0 + 226}) scale(1.5)">{lakshmi()}</g>')
    ground_y = y0 + 300
    g.append(f'<rect x="{x0}" y="{ground_y}" width="{iw}" height="200" fill="{SAND}"/>')
    g.append(line((x0, ground_y), (x0 + iw, ground_y), INK, 2.5))
    for i in range(5):
        x = x0 + 250 + i * 70
        g.append(f'<g transform="translate({x} {ground_y + 74}) scale(-1.2 1.2)">{C.guardian("idle")}</g>')
        g.append(path(f'M{x + 14},{ground_y + 24} l8,0 l-1.5,6 l-5,0 Z', POT, INK, 1.2))
    g.append(f'<g transform="translate({x0 + 140} {ground_y + 100}) scale(2.0)">{mohini("idle")}</g>')
    g.append(path(f'M{x0 + 196},{ground_y - 6} Q{x0 + 230},{ground_y - 20} {x0 + 248},{ground_y + 16}', 'none', NECTAR, 4))
    g.append(path(f'M{x0 + 196},{ground_y - 6} Q{x0 + 230},{ground_y - 20} {x0 + 248},{ground_y + 16}', 'none', GOLD, 1.4))
    return _wrap(out, g, cid, w, h, x0, y0, iw, ih)


def defeat_panel(w=720, h=440, cid='p7e'):
    """The amrita is the asuras': at dusk, Danavas carry the glowing pot away along the shore on
    a pole, Durjaya leading; on the far bank the devas sit with their weapons down, and the
    ocean still churns round Mount Mandara."""
    out, (x0, y0, iw, ih) = Y._frame(w, h, '#b07a6a')
    g = _sky(x0, y0, iw, ('#9b6b74', '#b77d6e', '#cf9470'), 70)
    g += _mandara(x0 + 120, y0 + 110, y0 + 260, 40)
    g += Y._sea(x0, iw, y0 + 260, 2, fill='#d9dde2')
    ground_y = y0 + 300
    g.append(f'<rect x="{x0}" y="{ground_y}" width="{iw}" height="200" fill="{S.ASURA_GROUND}"/>')
    g.append(line((x0, ground_y), (x0 + iw, ground_y), INK, 2.5))
    # Two Danavas with the pot slung between them on a pole.
    ax, bx = x0 + 380, x0 + 470
    g.append(f'<g transform="translate({ax} {ground_y + 80}) scale(1.3)">{C.danava("walk1")}</g>')
    g.append(f'<g transform="translate({bx} {ground_y + 80}) scale(1.3)">{C.danava("walk2")}</g>')
    g.append(line((ax - 10, ground_y + 12), (bx + 16, ground_y + 12), OCHRE_D, 3))
    g.append(f'<g transform="translate({(ax + bx) / 2 + 3} {ground_y + 46}) scale(1.1)">{amrita_pot(1.0)}</g>')
    g.append(f'<g transform="translate({x0 + 580} {ground_y + 84}) scale(1.3)">{Y.durjaya("walk1")}</g>')
    for i in range(3):
        g.append(f'<g transform="translate({x0 + 60 + i * 50} {ground_y + 80}) scale(1.2)">{C.guardian("idle")}</g>')
    return _wrap(out, g, cid, w, h, x0, y0, iw, ih)


def beat_panel(kind='chandra', w=340, h=210, cid='p7f'):
    """A small story card for a meter beat: Chandra rising at 93% or Lakshmi at 96%."""
    out, (x0, y0, iw, ih) = Y._frame(w, h, NIGHT if kind == 'chandra' else '#f6dfa6')
    g = []
    if kind == 'chandra':
        g.append(f'<rect x="{x0}" y="{y0}" width="{iw}" height="{ih}" fill="{NIGHT}"/>')
        for i in range(18):
            g.append(circle((x0 + (i * 71) % iw, y0 + (i * 37) % 110), 1.2, CONCH, 'none', 0))
        g.append(f'<g transform="translate({x0 + iw / 2} {y0 + 84}) scale(1.6)">{chandra()}</g>')
        g += Y._sea(x0, iw, y0 + 120, 3, fill='#c9d3e0', wave='#7f97ad')
    else:
        g += _sky(x0, y0, iw, ('#fbeec4', '#f6d898'), 60)
        g += Y._sea(x0, iw, y0 + 120, 3)
        g.append(f'<g transform="translate({x0 + iw / 2} {y0 + 128}) scale(1.6)">{lakshmi()}</g>')
    return _wrap(out, g, cid, w, h, x0, y0, iw, ih)


def char_svg(body, top, width=110, scale=2.0, ground_=True, left=55):
    pre = poly([(-40, 0), (0, -20), (40, 0), (0, 20)], SAND, stroke='#d8bc84', sw=1) if ground_ else ''
    return svg(pre + body, (-left, -top, width, top + 22), scale=scale)
