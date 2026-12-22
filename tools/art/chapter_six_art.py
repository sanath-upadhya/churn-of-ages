"""Chapter six art for Churn of Ages: the Kalpavriksha, the asura fire braziers round
its altar, ore and the ore pit, the forge with its weapon and armour marks, the watchtower and
its raid warning, and the story panel. Same Pattachitra style and tile maths (56 x 28 tiles) as
camp_art.py, from the approved chapter six concepts.

Characters face right with their feet at (0, 0); y grows downward.
"""
import math

from camp_art import (INK, CREAM, CONCH, RED, RED_D, OCHRE, OCHRE_D, INDIGO, INDIGO_D, GREEN, GREEN_D, LEAF,
                      EARTH, EARTH_D, SAND, MILK, TEAL, TEAL_D, GOLD, P, f, pts, poly, line, pline, circle, ellipse,
                      path, lerp, Box, svg, ground, vb_for)
import camp_art as A
import characters as C
import asura_art as S
import chapter_two_art as X
import chapter_three_art as Y
import chapter_four_art as Z
import chapter_five_art as F

# Ore: a blue-grey stone with copper and silver glints.
ORE = '#5d6b7d'
ORE_D = '#3e4856'
ORE_L = '#8e9db0'
GLINT = '#e7c26b'
SLATE_T, SLATE_L, SLATE_R = '#9a8f80', '#7d7365', '#625a4e'
# The forge: brick and soot, a glowing hearth.
BRICK = '#a65232'
BRICK_D = '#7a3a22'
BRICK_L = '#c8714a'
HEARTH = '#ffb347'
HEARTH_D = '#e2572a'
STEEL = '#c9ced3'
STEEL_D = '#8e969d'
# The wish-granting tree: gold-green leaves, gem fruit, pearl strings.
KLEAF_D = '#3d6b2e'
KLEAF_M = '#5a8c3a'
KLEAF_G = '#b7a84a'
KBARK = '#8a6038'
KBARK_D = '#5e3f22'
PEARL = '#fbf4e2'
TIMBER, TIMBER_D, TIMBER_L = Z.TIMBER, Z.TIMBER_D, Z.TIMBER_L
EMBER = S.EMBER
SOOT, SOOT_L = S.SOOT, S.SOOT_L
BASALT_T, BASALT_L, BASALT_R = S.BASALT_T, S.BASALT_L, S.BASALT_R


# ---------------------------------------------------------------- ore

def ore_chunk(c, r=6.0, seed=0):
    """One lump of ore: a faceted blue-grey stone with a light top facet and a gold glint."""
    x, y = c
    k = [1.0, 0.82, 1.05, 0.9, 1.0, 0.78, 0.95][seed % 7:] + [1.0, 0.82, 1.05, 0.9, 1.0, 0.78, 0.95][:seed % 7]
    rim = [(x + math.cos(math.radians(a)) * r * k[i % 7], y + math.sin(math.radians(a)) * r * 0.7 * k[i % 7])
           for i, a in enumerate(range(0, 360, 60))]
    out = [poly(rim, ORE, sw=1.3)]
    top = [(x - r * 0.55, y - r * 0.25), (x + r * 0.1, y - r * 0.62), (x + r * 0.6, y - r * 0.2), (x - r * 0.05, y + r * 0.1)]
    out.append(poly(top, ORE_L, sw=0.9))
    out.append(line((x - 0.05 * r, y + 0.1 * r), (x - 0.2 * r, y + 0.62 * r), ORE_D, 0.9))
    out.append(circle((x + r * 0.25, y + r * 0.25), max(0.8, r * 0.13), GLINT, sw=0.5))
    return ''.join(out)


def ore_icon(s=1.0):
    """The ore chip on the header: three lumps in a heap."""
    return (f'<g transform="scale({s})">' + ore_chunk((-6, 3), 6, 1) + ore_chunk((6, 3), 6, 3)
            + ore_chunk((0, -3), 6.5, 0) + '</g>')


def ore_pit(level=1, asura=False):
    """The ore pit (2 x 2): a stepped quarry cut into the ground with ore showing in its walls, a
    timber windlass with a basket over it and heaps of ore at the rim. The asuras' pit has a
    basalt kerb with bone fangs, a soot-black windlass and a horn on each post."""
    out = []
    # The rim: a low slate kerb on all four sides (basalt for the asuras).
    rim = Box(0.06, 0.06, 1.88, 1.88, 0, 3)
    if asura:
        out.append(rim.draw(BASALT_T, BASALT_L, BASALT_R, sw=1.6))
    else:
        out.append(rim.draw(SLATE_T, SLATE_L, SLATE_R, sw=1.6))
    # The pit itself, cut down: the two back walls show, lit, with ore in them.
    a, b, c_, d = P(0.35, 0.35, 3), P(1.65, 0.35, 3), P(1.65, 1.65, 3), P(0.35, 1.65, 3)
    drop = 16
    out.append(poly([a, b, c_, d], '#3b3228', sw=1.4))
    out.append(poly([a, b, (b[0], b[1] + drop), (a[0], a[1] + drop)], '#8b6a45', sw=1.2))
    out.append(poly([a, d, (d[0], d[1] + drop * 0.35), (a[0], a[1] + drop)], '#6f5434', sw=1.2))
    for k in range(3):
        p = lerp(a, b, 0.25 + k * 0.25)
        out.append(ore_chunk((p[0], p[1] + 8 + (k % 2) * 3), 3.6, k))
    out.append(ore_chunk(lerp(a, d, 0.35), 3.2, 4))
    # Steps down the near corner.
    for k in range(3):
        p = lerp(d, c_, 0.15 + k * 0.08)
        out.append(line((p[0], p[1] - k * 2.5), (p[0] + 9, p[1] - k * 2.5 - 4.5), '#c8a46e', 2.4))
    # Windlass over the pit: two posts, a cross beam, a rope and a basket.
    p1, p2 = P(0.5, 0.95, 3), P(1.5, 0.95, 3)
    post, beam = (Z.SOOT_WOOD, SOOT_L) if asura else (TIMBER, TIMBER_L)
    for p in (p1, p2):
        out.append(line(p, (p[0], p[1] - 34), INK, 5) + line(p, (p[0], p[1] - 34), post, 3.2))
        if asura:
            out.append(S.horn((p[0], p[1] - 34), 1 if p is p2 else -1, 9, 3))
    out.append(line((p1[0], p1[1] - 32), (p2[0], p2[1] - 32), INK, 6) + line((p1[0], p1[1] - 32), (p2[0], p2[1] - 32), beam, 4))
    m = lerp((p1[0], p1[1] - 32), (p2[0], p2[1] - 32), 0.5)
    out.append(line(m, (m[0], m[1] + 26), INK, 1.4))
    bx, by = m[0], m[1] + 26
    out.append(path(f'M{f(bx - 7)},{f(by)} L{f(bx - 5)},{f(by + 8)} L{f(bx + 5)},{f(by + 8)} L{f(bx + 7)},{f(by)} Z', OCHRE, INK, 1.2))
    for k in range(3):
        out.append(line((bx - 6 + k * 0.6, by + 2 + k * 2), (bx + 6 - k * 0.6, by + 2 + k * 2), OCHRE_D, 0.7))
    out.append(ore_chunk((bx - 2, by - 1), 2.6, 2) + ore_chunk((bx + 3, by - 1.5), 2.4, 5))
    # Ore heaps on the near rim and a pick leaning on them.
    for (gx, gy, r, sd) in ((1.62, 1.78, 5, 0), (1.78, 1.6, 4.5, 3), (1.7, 1.7, 5.5, 1), (0.28, 1.78, 4, 2)):
        out.append(ore_chunk(P(gx, gy, 6), r, sd))
    pk = P(1.85, 1.35, 4)
    out.append(line(pk, (pk[0] - 6, pk[1] - 20), INK, 3.6) + line(pk, (pk[0] - 6, pk[1] - 20), TIMBER, 2))
    out.append(path(f'M{f(pk[0] - 14)},{f(pk[1] - 18)} Q{f(pk[0] - 6)},{f(pk[1] - 24)} {f(pk[0] + 3)},{f(pk[1] - 17)}', 'none', INK, 3.6))
    out.append(path(f'M{f(pk[0] - 14)},{f(pk[1] - 18)} Q{f(pk[0] - 6)},{f(pk[1] - 24)} {f(pk[0] + 3)},{f(pk[1] - 17)}', 'none', STEEL, 1.8))
    # Kerb dots (fangs for the asuras) and, from level 2, a second heap.
    for face in 'LR':
        out.append(S.fangs(rim, face, 3, 0.5, 4) if asura else rim.dots(face, 1.5, 5, CREAM, r=0.8))
    if level >= 2:
        out.append(ore_chunk(P(0.2, 0.3, 6), 4, 6))
    return ''.join(out)


# ---------------------------------------------------------------- the forge

def anvil(c, s=1.0):
    x, y = c
    out = [poly([(x - 4 * s, y), (x + 4 * s, y), (x + 3 * s, y - 5 * s), (x - 3 * s, y - 5 * s)], SOOT_L, sw=1.1)]
    out.append(poly([(x - 10 * s, y - 5 * s), (x + 7 * s, y - 5 * s), (x + 9 * s, y - 9 * s), (x - 6 * s, y - 9 * s),
                     (x - 12 * s, y - 7 * s)], STEEL_D, sw=1.2))
    out.append(line((x - 9 * s, y - 8.6 * s), (x + 8 * s, y - 8.6 * s), STEEL, 1.1 * s))
    return ''.join(out)


def forge(lit=True, frame=0, asura=False):
    """The forge (karmara shala, 2 x 2): a brick smithy with a tiled half-roof, a glowing hearth
    under a tall chimney, leather bellows, an anvil out front and a rack of spears and shields.
    The asuras' forge is built of basalt under a maroon roof with bone fangs, with horns on its
    front posts and a rack of iron maces."""
    out = []
    if asura:
        out.append(Box(0.06, 0.06, 1.88, 1.88, 0, 3).draw(S.ASURA_GROUND, '#c2a878', '#a68d5e', sw=1.5))
        wl, wm, wd = BASALT_T, BASALT_L, BASALT_R
    else:
        out.append(Box(0.06, 0.06, 1.88, 1.88, 0, 3).draw('#d9c39a', '#b9a072', '#9d865a', sw=1.5))
        wl, wm, wd = BRICK_L, BRICK, BRICK_D
    # The back and right walls in brick (basalt for the asuras).
    back = Box(0.2, 0.2, 1.6, 0.35, 3, 30)
    out.append(back.draw(wl, wm, wd, sw=1.6))
    side = Box(1.45, 0.2, 0.35, 1.25, 3, 30)
    out.append(side.draw(wl, wm, wd, sw=1.6))
    for v in (9, 16, 23):
        out.append(line(side.R(0.05, v), side.R(1.2, v), wd, 0.8))
        out.append(line(side.L(0.02, v), side.L(0.33, v), wd, 0.8))
    # The hearth against the back wall, glowing.
    h = Box(0.3, 0.6, 0.7, 0.45, 3, 14)
    out.append(h.draw('#3b2a22', wm, wd, sw=1.4))
    mouth = [h.L(0.15, 3), h.L(0.55, 3), h.L(0.55, 10), h.L(0.15, 10)]
    out.append(poly(mouth, HEARTH if lit else '#4a3a30', sw=1.1))
    if lit:
        out.append(poly([h.L(0.2, 3.5), h.L(0.5, 3.5), h.L(0.42, 7.5), h.L(0.28, 7.5)], HEARTH_D, 'none', 0))
        top = h.T(0.35, 0.22)
        out.append(C.flame((top[0], top[1] + 2), 0.55 if frame == 0 else 0.62))
    # The chimney rises from the back corner.
    ch = Box(0.32, 0.25, 0.42, 0.38, 30, 62)
    out.append(ch.draw(wl, wm, wd, sw=1.5))
    cap = ch.T(0.21, 0.19, 2)
    for k in range(3):
        cx = cap[0] + (k * 4 if frame == 0 else k * 3) - 2
        cy = cap[1] - 6 - k * 9
        out.append(circle((cx, cy), 3.2 + k * 1.4, '#cfc7bc' if lit else '#e4ded4', '#8e8577', 1.1, extra='fill-opacity="0.85"'))
    # The half roof over the front: ochre tiles with teeth.
    roof = Box(0.12, 0.12, 1.76, 1.0, 30, 35)
    if asura:
        out.append(roof.draw(S.MAROON_L, S.MAROON, S.MAROON_D, sw=1.6))
        for face in 'LR':
            out.append(S.fangs(roof, face, 30, 26, 3))
    else:
        out.append(roof.draw(OCHRE, RED, RED_D, sw=1.6))
        for face in 'LR':
            out.append(roof.teeth(face, 30, 33.5, 3, CREAM, sw=0.7))
    # Front posts (soot-black with horns for the asuras).
    for gx, gy in ((0.2, 1.1), (1.8, 1.1)):
        a_, b_ = P(gx, gy, 3), P(gx, gy, 30)
        out.append(line(a_, b_, INK, 4.4) + line(a_, b_, Z.SOOT_WOOD if asura else TIMBER, 2.8))
    if asura:
        out.append(S.horn(P(0.12, 0.12, 35), -1, 11, 3.5) + S.horn(P(1.88, 0.12, 35), 1, 11, 3.5))
    # Bellows beside the hearth.
    bw = P(1.1, 0.95, 4)
    out.append(path(f'M{f(bw[0] - 10)},{f(bw[1])} Q{f(bw[0])},{f(bw[1] - 12)} {f(bw[0] + 10)},{f(bw[1])} Q{f(bw[0])},{f(bw[1] + 5)} {f(bw[0] - 10)},{f(bw[1])} Z',
                    '#8b5a2b', INK, 1.3))
    out.append(line((bw[0] + 9, bw[1]), (bw[0] + 16, bw[1] - 4), INK, 1.6))
    # Anvil out front with a glowing bar, and the rack of arms on the right.
    out.append(anvil(P(0.95, 1.6, 3), 1.0))
    av = P(0.95, 1.6, 3)
    out.append(line((av[0] - 4, av[1] - 10), (av[0] + 6, av[1] - 11), INK, 2.8) + line((av[0] - 4, av[1] - 10), (av[0] + 6, av[1] - 11), HEARTH, 1.6))
    rk = P(1.75, 1.55, 3)
    for k in range(3):
        sx = rk[0] - 10 + k * 7
        if asura:
            out.append(line((sx, rk[1]), (sx + 2, rk[1] - 28), INK, 2.6) + line((sx, rk[1]), (sx + 2, rk[1] - 28), SOOT_L, 1.3))
            out.append(circle((sx + 2, rk[1] - 31), 3.4, S.IRON, INK, 1.0))
        else:
            out.append(line((sx, rk[1]), (sx + 2, rk[1] - 30), INK, 2.6) + line((sx, rk[1]), (sx + 2, rk[1] - 30), TIMBER_L, 1.3))
            out.append(poly([(sx + 2, rk[1] - 30), (sx + 0, rk[1] - 36), (sx + 4, rk[1] - 36)], STEEL, sw=0.9))
    out.append(shield((rk[0] + 6, rk[1] - 10), 0.7, rim=S.BONE, face=S.MAROON) if asura else shield((rk[0] + 6, rk[1] - 10), 0.7))
    return ''.join(out)


def shield(c, s=1.0, rim=GOLD, face=RED):
    """A round deva shield (dhal) with four bosses."""
    x, y = c
    out = [ellipse((x, y), 8 * s, 8.6 * s, face, INK, 1.4)]
    out.append(ellipse((x, y), 6.2 * s, 6.8 * s, 'none', rim, 1.3 * s))
    for dx, dy in ((-2.6, -2.6), (2.6, -2.6), (-2.6, 2.6), (2.6, 2.6)):
        out.append(circle((x + dx * s, y + dy * s), 1.0 * s, GOLD, sw=0.5))
    return ''.join(out)


def sword(c, s=1.0, ang=-45):
    """A khanda, the broad straight sword, for the weapons line."""
    x, y = c
    g = [poly([(0, -3), (22, -3.5), (26, 0), (22, 3.5), (0, 3)], STEEL, sw=1.3),
         line((2, 0), (21, 0), STEEL_D, 0.9),
         poly([(-1, -7), (1, -7), (1, 7), (-1, 7)], GOLD, sw=1.1),
         line((-1, 0), (-9, 0), INK, 4.6), line((-1, 0), (-9, 0), RED, 2.6),
         circle((-10.5, 0), 2.2, GOLD, sw=0.9)]
    return f'<g transform="translate({f(x)} {f(y)}) rotate({ang}) scale({s})">{"".join(g)}</g>'


def upgrade_badge(kind='weapons', level=1, of=3, s=1.0):
    """The forge line's mark: a sword or a shield in a gold ring, with a pip for each level."""
    out = [circle((0, 0), 15 * s, CREAM, INK, 1.8 * s), circle((0, 0), 12.5 * s, 'none', OCHRE, 1.3 * s)]
    if kind == 'weapons':
        out.append(sword((-6 * s, 6 * s), 0.6 * s, -45))
    else:
        out.append(shield((0, 0), 1.05 * s))
    for k in range(of):
        px = (k - (of - 1) / 2) * 8 * s
        out.append(circle((px, 21 * s), 2.8 * s, GOLD if k < level else '#d8cdb5', INK if k < level else '#8a7d68', 1.0 * s))
    return ''.join(out)


def forged(body, s=1.0):
    """A troop with forged arms: a gold glint on the weapon hand and a steel rim on the shoulder,
    as raid screens and replays show units with forge upgrades."""
    sh = f'<path d="M-6,-38 q6,-6 12,0" fill="none" stroke="{STEEL}" stroke-width="{f(2.4 * s)}"/>'
    gl = ''.join(path(f'M{f(x)},{f(y - 3)} L{f(x)},{f(y + 3)} M{f(x - 3)},{f(y)} L{f(x + 3)},{f(y)}', 'none', GOLD, 1.6)
                 for x, y in ((14, -46), (-12, -52)))
    return body + sh + gl


# ---------------------------------------------------------------- the watchtower

def watchtower(alert=False, frame=0):
    """The watchtower (2 x 2, tall): four timber legs with cross-bracing on a stone footing, a
    lookout deck with a red-and-ochre parasol roof, a conch hanging from the rail and a long
    pennant. In alert it shows a lookout blowing the conch and the pennant streams red."""
    out = []
    base = Box(0.3, 0.3, 1.4, 1.4, 0, 6)
    out.append(base.draw(SLATE_T, SLATE_L, SLATE_R, sw=1.5))
    for face in 'LR':
        out.append(base.dots(face, 3, 4, CREAM, r=0.8))
    legs = [(0.45, 0.45), (1.55, 0.45), (1.55, 1.55), (0.45, 1.55)]
    deck_z = 84
    # Back legs first, then the bracing, then the front legs.
    for i in (0, 1, 3):
        gx, gy = legs[i]
        a_, b_ = P(gx, gy, 6), P(gx + (1 - gx) * 0.18, gy + (1 - gy) * 0.18, deck_z)
        out.append(line(a_, b_, INK, 5.6) + line(a_, b_, TIMBER, 3.6))
    for (i, j) in ((3, 2), (1, 2)):
        gi, gj = legs[i], legs[j]
        for z0, z1 in ((10, 44), (44, 10), (48, 80), (80, 48)):
            ti, tj = z0 / deck_z, z1 / deck_z
            pi_ = P(gi[0] + (1 - gi[0]) * 0.18 * ti, gi[1] + (1 - gi[1]) * 0.18 * ti, z0)
            pj_ = P(gj[0] + (1 - gj[0]) * 0.18 * tj, gj[1] + (1 - gj[1]) * 0.18 * tj, z1)
            out.append(line(pi_, pj_, INK, 2.8) + line(pi_, pj_, TIMBER_D, 1.4))
    gx, gy = legs[2]
    a_, b_ = P(gx, gy, 6), P(gx + (1 - gx) * 0.18, gy + (1 - gy) * 0.18, deck_z)
    out.append(line(a_, b_, INK, 6) + line(a_, b_, TIMBER_L, 3.8))
    # A ladder up the left face.
    l0, l1 = P(0.75, 1.62, 6), P(0.8, 1.42, deck_z)
    l2, l3 = P(1.05, 1.62, 6), P(1.08, 1.42, deck_z)
    out.append(line(l0, l1, INK, 2.2) + line(l2, l3, INK, 2.2))
    for k in range(1, 9):
        t_ = k / 9
        out.append(line(lerp(l0, l1, t_), lerp(l2, l3, t_), TIMBER_L, 1.4))
    # The deck and its rail.
    deck = Box(0.25, 0.25, 1.5, 1.5, deck_z, deck_z + 5)
    out.append(deck.draw('#e2c48c', TIMBER, TIMBER_D, sw=1.5))
    for face in 'LR':
        out.append(deck.teeth(face, deck_z, deck_z + 4, 4, CREAM, sw=0.6))
    # Lookout figure on the deck (a deva sentry), blowing the conch in alert.
    lp = deck.T(0.95, 0.95, 0)
    if alert:
        out.append(f'<g transform="translate({f(lp[0])} {f(lp[1])}) scale(0.5)">{C.guardian("idle")}</g>')
        out.append(path(f'M{f(lp[0] + 4)},{f(lp[1] - 30)} q10,-4 13,3 q-7,6 -13,1 Z', CONCH, INK, 1.2))
        for k in range(3):
            r = 5 + k * 4 + frame * 2
            out.append(path(f'M{f(lp[0] + 21 + k * 3)},{f(lp[1] - 29 - r * 0.7)} a{r},{r} 0 0 1 0,{f(r * 1.4)}', 'none', RED, 1.8))
    else:
        out.append(f'<g transform="translate({f(lp[0])} {f(lp[1])}) scale(0.5)">{C.guardian("idle")}</g>')
    rail = Box(0.25, 0.25, 1.5, 1.5, deck_z + 5, deck_z + 15)
    for face in 'LR':
        fn = rail.L if face == 'L' else rail.R
        out.append(line(fn(0, 10), fn(1.5, 10), INK, 2.6) + line(fn(0, 10), fn(1.5, 10), TIMBER_L, 1.4))
        for k in range(5):
            u = k / 4 * 1.5
            out.append(line(fn(u, 0), fn(u, 10), TIMBER_D, 1.4))
    # The conch hangs from the front corner.
    hc = P(1.75, 1.75, deck_z + 10)
    out.append(line(hc, (hc[0], hc[1] + 8), INK, 1) + path(f'M{f(hc[0] - 3)},{f(hc[1] + 8)} q3,9 6,0 q-3,-3 -6,0 Z', CONCH, INK, 1))
    # Corner posts and the parasol roof.
    top_z = deck_z + 58
    for gx_, gy_ in ((0.3, 0.3), (1.7, 0.3), (1.7, 1.7), (0.3, 1.7)):
        a_, b_ = P(gx_, gy_, deck_z + 5), P(gx_, gy_, top_z - 4)
        out.append(line(a_, b_, INK, 3) + line(a_, b_, TIMBER, 1.6))
    apex = P(1.0, 1.0, top_z + 22)
    eaves = [P(0.05, 0.05, top_z - 4), P(1.95, 0.05, top_z - 4), P(1.95, 1.95, top_z - 4), P(0.05, 1.95, top_z - 4)]
    out.append(poly([eaves[0], eaves[1], apex], RED_D, sw=1.5))
    out.append(poly([eaves[3], eaves[0], apex], '#c74a2a', sw=1.5))
    out.append(poly([eaves[1], eaves[2], apex], OCHRE_D, sw=1.5))
    out.append(poly([eaves[2], eaves[3], apex], OCHRE, sw=1.5))
    for k in range(7):
        p = lerp(eaves[3], eaves[2], (k + 0.5) / 7)
        out.append(poly([(p[0] - 3, p[1] - 1), (p[0] + 3, p[1] - 1), (p[0], p[1] + 5)], CREAM, sw=0.6))
    for k in range(7):
        p = lerp(eaves[2], eaves[1], (k + 0.5) / 7)
        out.append(poly([(p[0] - 3, p[1] - 1), (p[0] + 3, p[1] - 1), (p[0], p[1] + 5)], CREAM, sw=0.6))
    out.append(line(apex, (apex[0], apex[1] - 26), INK, 1.8))
    out.append(circle((apex[0], apex[1] - 2), 2.6, GOLD, sw=1))
    # The pennant.
    fx, fy = apex[0], apex[1] - 26
    wave = 4 if frame == 0 else -3
    col = RED if alert else OCHRE
    out.append(path(f'M{f(fx)},{f(fy)} Q{f(fx + 14)},{f(fy - 3 + wave)} {f(fx + 30)},{f(fy + 2)} L{f(fx + 26)},{f(fy + 6)} '
                    f'L{f(fx + 30)},{f(fy + 10)} Q{f(fx + 14)},{f(fy + 8 + wave)} {f(fx)},{f(fy + 9)} Z', col, INK, 1.3))
    return ''.join(out)


def warning_bell(s=1.0):
    """The raid warning's mark on the header: the conch with three red sound arcs."""
    out = [path('M-8,4 q-2,-12 8,-14 q10,2 8,14 q-8,4 -16,0 Z', CONCH, INK, 1.6 * s),
           path('M-2,-6 q4,4 0,9', 'none', INK, 1.0)]
    for k in range(3):
        r = 6 + k * 4
        out.append(path(f'M{f(12 + k * 2)},{f(-r * 0.7)} a{r},{r} 0 0 1 0,{f(r * 1.4)}', 'none', RED, 1.6))
    return f'<g transform="scale({s})">{"".join(out)}</g>'


# ---------------------------------------------------------------- the Kalpavriksha

def _cluster(cx, cy, r, fill, n=10, sc=1.0):
    pts_ = []
    for i in range(n + 1):
        a = math.radians(i * 360 / n)
        pts_.append((cx + math.cos(a) * r, cy + math.sin(a) * r * 0.84))
    d = f'M{f(pts_[0][0])},{f(pts_[0][1])} ' + ' '.join(
        f'Q{f(cx + math.cos(math.radians((i + 0.5) * 360 / n)) * r * 1.2)},{f(cy + math.sin(math.radians((i + 0.5) * 360 / n)) * r * 1.03)} {f(pts_[i + 1][0])},{f(pts_[i + 1][1])}'
        for i in range(n)) + ' Z'
    out = [path(d, fill, INK, 1.6 * sc)]
    for i in range(6):
        a = math.radians(i * 60 + 15)
        out.append(path(f'M{f(cx + math.cos(a) * r * 0.2)},{f(cy + math.sin(a) * r * 0.18)} '
                        f'Q{f(cx + math.cos(a + 0.4) * r * 0.5)},{f(cy + math.sin(a + 0.4) * r * 0.42)} '
                        f'{f(cx + math.cos(a) * r * 0.72)},{f(cy + math.sin(a) * r * 0.6)}', 'none', '#d9cf7a', 0.9 * sc))
    return ''.join(out)


def _gem_fruit(c, s=1.0, col=RED):
    x, y = c
    return (line((x, y - 5 * s), (x, y - 1 * s), INK, 0.8 * s)
            + path(f'M{f(x)},{f(y - 1 * s)} L{f(x + 3 * s)},{f(y + 2 * s)} L{f(x)},{f(y + 6 * s)} L{f(x - 3 * s)},{f(y + 2 * s)} Z', col, INK, 0.9 * s)
            + circle((x - 0.8 * s, y + 1.4 * s), 0.7 * s, CONCH, sw=0))


def _pearl_string(a, b, sag, s=1.0, n=9):
    out = []
    for i in range(n + 1):
        t_ = i / n
        x = a[0] + (b[0] - a[0]) * t_
        y = a[1] + (b[1] - a[1]) * t_ + math.sin(t_ * math.pi) * sag
        out.append(circle((x, y), 1.3 * s, PEARL, INK, 0.5 * s))
    return ''.join(out)


def kalpavriksha(s=1.0, sway=0.0, wish=True):
    """The wish-granting tree, its base at (0, 0): a broad banyan-like trunk with hanging roots,
    a wide crown of round leaf clusters touched with gold, gem fruits, strings of pearls and
    silk streamers hung from its boughs, as the tree that gives whatever is wished for is drawn
    in temple paintings."""
    out = [ellipse((0, 0), 46 * s, 14 * s, INK, 'none', 0, extra='fill-opacity="0.14"')]
    # Hanging roots behind the trunk.
    for dx in (-26, -18, 20, 28):
        out.append(line((dx * s, -46 * s), (dx * s + 1, -2 * s), INK, 2.6 * s) + line((dx * s, -46 * s), (dx * s + 1, -2 * s), KBARK, 1.3 * s))
    # Trunk: wide, buttressed, with a twist.
    tr = (f'M{f(-12 * s)},0 C{f(-9 * s)},{f(-14 * s)} {f(-14 * s)},{f(-26 * s)} {f(-8 * s)},{f(-48 * s)} '
          f'L{f(8 * s)},{f(-48 * s)} C{f(12 * s)},{f(-28 * s)} {f(8 * s)},{f(-14 * s)} {f(13 * s)},0 Z')
    out.append(path(tr, KBARK, INK, 2 * s))
    for k in range(5):
        y0 = -6 - k * 8
        out.append(path(f'M{f(-6 * s)},{f(y0 * s)} q6,-3 12,0', 'none', KBARK_D, 1.0 * s))
    for (bx, by, ex, ey) in ((-4, -42, -34, -60), (4, -44, 34, -62), (0, -46, -6, -76)):
        out.append(line((bx * s, by * s), (ex * s, ey * s), INK, 6 * s) + line((bx * s, by * s), (ex * s, ey * s), KBARK, 3.8 * s))
    # Crown: back tier dark, middle green, front tier gold-touched.
    dx = sway * s
    back = [(-40, -62, 18), (40, -64, 18), (-20, -82, 20), (22, -84, 20), (0, -98, 20)]
    mid = [(-30, -56, 16), (30, -58, 16), (-10, -72, 18), (14, -74, 17), (-2, -88, 16)]
    front = [(-44, -50, 13), (44, -52, 13), (-18, -54, 14), (20, -54, 14)]
    for group, col in ((back, KLEAF_D), (mid, KLEAF_M), (front, KLEAF_G)):
        for cx, cy, r in group:
            out.append(_cluster(cx * s + dx, cy * s, r * s, col, sc=s))
    # Pearl strings and silk streamers hung between boughs.
    out.append(_pearl_string((-40 * s + dx, -48 * s), (-16 * s + dx, -46 * s), 8 * s, s))
    out.append(_pearl_string((16 * s + dx, -46 * s), (42 * s + dx, -48 * s), 8 * s, s))
    for (sx_, col) in ((-30, RED), (32, INDIGO), (-6, OCHRE)):
        x0, y0 = sx_ * s + dx, -46 * s
        out.append(path(f'M{f(x0)},{f(y0)} q{f(-3 * s)},{f(8 * s)} {f(1 * s)},{f(16 * s)} q{f(3 * s)},{f(6 * s)} {f(-1 * s)},{f(12 * s)} '
                        f'l{f(4 * s)},0 q{f(4 * s)},{f(-6 * s)} {f(1 * s)},{f(-12 * s)} q{f(-4 * s)},{f(-8 * s)} {f(-1 * s)},{f(-16 * s)} Z',
                        col, INK, 0.9 * s))
    # Gem fruits through the crown.
    fruits = [(-36, -66, RED), (-14, -60, TEAL), (10, -64, RED), (34, -70, GOLD), (-24, -84, INDIGO), (4, -82, RED),
              (24, -88, TEAL), (-4, -100, GOLD), (-44, -56, GOLD), (44, -58, RED), (16, -96, INDIGO)]
    for fx, fy, col in fruits:
        out.append(_gem_fruit((fx * s + dx, fy * s), 1.1 * s, col))
    if wish:
        # A few gold sparks round the crown: the tree's wishing light.
        for (px, py) in ((-54, -76), (52, -82), (-8, -116), (30, -108), (-34, -104)):
            p = (px * s + dx, py * s)
            out.append(path(f'M{f(p[0])},{f(p[1] - 4 * s)} L{f(p[0])},{f(p[1] + 4 * s)} M{f(p[0] - 4 * s)},{f(p[1])} L{f(p[0] + 4 * s)},{f(p[1])}',
                            'none', GOLD, 1.8 * s))
    return ''.join(out)


def altar_with_kalpavriksha():
    """The shore altar with the Kalpavriksha growing from it, as its raid map shows it. Like the
    Parijata, it is too big for the ward's dome, so the ward shows as its dashed ring."""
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
    out.append(path(f'M{f(c[0] - 44)},{f(c[1])} A44,22 0 0 1 {f(c[0] + 44)},{f(c[1])}', 'none', INDIGO, 2.2, extra='stroke-dasharray="5 4"'))
    out.append(f'<g transform="translate({f(c[0])} {f(c[1] - 1)}) scale(0.8)">{kalpavriksha(1.0, wish=False)}</g>')
    out.append(path(f'M{f(c[0] - 44)},{f(c[1])} A44,22 0 0 0 {f(c[0] + 44)},{f(c[1])}', 'none', INDIGO, 2.4, extra='stroke-dasharray="5 4"'))
    return ''.join(out)


def camp_kalpavriksha():
    """The tree as it stands by the holder's Sabha (2 x 2): a gold-rimmed round platform."""
    out = []
    b = Box(0.2, 0.2, 1.6, 1.6, 0, 6)
    out.append(b.draw('#efe2c4', GOLD, OCHRE_D, sw=1.4))
    for face in 'LR':
        out.append(b.dots(face, 3, 6, RED, r=1))
    c = P(1, 1, 6)
    out.append(f'<g transform="translate({f(c[0])} {f(c[1])}) scale(0.72)">{kalpavriksha(1.0)}</g>')
    return ''.join(out)


# ---------------------------------------------------------------- the asura fire braziers

def brazier(state='lit', frame=0):
    """An asura fire brazier (1 x 1) on Kalpavriksha's raid map: a basalt plinth with bone horns,
    an iron tripod and a copper fire bowl. While it burns it feeds the asura guards: ember sparks
    rise from it. Broken, the bowl lies tipped in the ash and smokes."""
    out = []
    b = Box(0.18, 0.18, 0.64, 0.64, 0, 8)
    out.append(b.draw(BASALT_T, BASALT_L, BASALT_R, sw=1.4))
    out.append(S.fangs(b, 'L', 8, 4, 4) + S.fangs(b, 'R', 8, 4, 4))
    top = b.T(0.32, 0.32)
    if state == 'broken':
        out.append(ellipse((top[0], top[1] + 1), 12, 4, '#7d7570', '#5b5450', 1))
        out.append(f'<g transform="translate({f(top[0] + 4)} {f(top[1] - 2)}) rotate(70)">'
                   + path('M-9,-6 Q0,6 9,-6 Z', S.COPPER, INK, 1.4) + '</g>')
        for k in range(3):
            out.append(circle((top[0] - 2 + k * 3, top[1] - 8 - k * 7), 2.6 + k, '#cfc7bc', '#8e8577', 1, extra='fill-opacity="0.85"'))
        out.append(S.horn(b.L(0.1, 8), -1, 10, 4) + S.horn(b.R(0.54, 8), 1, 10, 4))
        return ''.join(out)
    for dx in (-7, 0, 7):
        out.append(line((top[0] + dx, top[1] + 1), (top[0] + dx * 0.4, top[1] - 12), INK, 2.6) + line((top[0] + dx, top[1] + 1), (top[0] + dx * 0.4, top[1] - 12), S.IRON, 1.3))
    out.append(S.fire_bowl((top[0], top[1] - 10), 1.05 if frame == 0 else 1.12))
    out.append(S.horn(b.L(0.1, 8), -1, 12, 4) + S.horn(b.R(0.54, 8), 1, 12, 4))
    for k, (dx, dy) in enumerate(((-6, -34), (5, -42), (-2, -50))):
        yy = top[1] + dy - (4 if frame else 0)
        out.append(circle((top[0] + dx, yy), 1.8 - k * 0.3, EMBER, sw=0.4))
    return ''.join(out)


def heal_mark(s=1.0):
    """Over an asura guard being fed by a burning brazier: two ember plus signs."""
    out = []
    for (x, y, r) in ((-6, -62, 3.4), (5, -70, 2.6)):
        out.append(path(f'M{f(x * s)},{f((y - r) * s)} L{f(x * s)},{f((y + r) * s)} M{f((x - r) * s)},{f(y * s)} L{f((x + r) * s)},{f(y * s)}',
                        'none', INK, 3.2 * s))
        out.append(path(f'M{f(x * s)},{f((y - r) * s)} L{f(x * s)},{f((y + r) * s)} M{f((x - r) * s)},{f(y * s)} L{f((x + r) * s)},{f(y * s)}',
                        'none', EMBER, 1.8 * s))
    return ''.join(out)


def ember_link(a, b):
    """The thread of embers from a burning brazier to the altar's guards."""
    mx, my = (a[0] + b[0]) / 2, (a[1] + b[1]) / 2 - 18
    d = f'M{f(a[0])},{f(a[1])} Q{f(mx)},{f(my)} {f(b[0])},{f(b[1])}'
    return path(d, 'none', EMBER, 2.2, extra='stroke-dasharray="2 5" opacity="0.85"')


# ---------------------------------------------------------------- story panel

def kalpa_panel(w=720, h=440, cid='p6a'):
    """The wish-granting tree rises: on a wide foam island in the milk ocean, under a gold sky,
    the Kalpavriksha comes up hung with pearls and gem fruit, Mount Mandara and Vasuki behind
    it, while the devas and asuras look on from both banks."""
    out, (x0, y0, iw, ih) = Y._frame(w, h, '#e9c98f')
    out.append(f'<clipPath id="{cid}"><rect x="{x0}" y="{y0}" width="{iw}" height="{ih}"/></clipPath>')
    g = []
    for k, col in enumerate(('#f6dfa6', '#f2cf86', '#eec06e')):
        g.append(f'<rect x="{x0}" y="{y0 + k * 66}" width="{iw}" height="66" fill="{col}"/>')
    # Sun disc behind the tree, with rays.
    sx, sy = x0 + 360, y0 + 120
    ux, uy = x0 + 150, y0 + 92
    for k in range(16):
        a = math.radians(k * 22.5)
        g.append(line((ux + math.cos(a) * 46, uy + math.sin(a) * 46), (ux + math.cos(a) * 66, uy + math.sin(a) * 66), '#e7a83a', 3))
    g.append(circle((ux, uy), 40, '#f9e3a6', '#e7a83a', 2.4))
    # Mount Mandara and Vasuki, small, to the right.
    mx, base_y = x0 + iw - 120, y0 + 290
    g.append(poly([(mx - 46, base_y), (mx, y0 + 96), (mx + 46, base_y)], '#6f5634', sw=2.5))
    for yy in (y0 + 190, y0 + 236):
        half = 46 * (yy - (y0 + 96)) / (base_y - (y0 + 96))
        cl = [(mx - half - 6 + t_ * (2 * half + 12) / 20, yy + 8 * math.sin(t_ / 20 * math.pi)) for t_ in range(21)]
        g.append(A.tube(cl, [6] * 21, TEAL, band=GOLD, band_every=2, dots=CONCH))
    sea_top = y0 + 290
    g.append(f'<g transform="translate({sx} {sea_top + 8}) scale(2.1)">{kalpavriksha(1.0)}</g>')
    g += Y._sea(x0, iw, sea_top, 4)
    g.append(ellipse((sx, sea_top + 10), 118, 15, CONCH, '#7f97ad', 1.6))
    for k in range(9):
        a = math.radians(k * 40)
        g.append(circle((sx + math.cos(a) * 110, sea_top + 10 + math.sin(a) * 12), 4, CONCH, '#7f97ad', 1.1))
    bank_y = y0 + 338
    g.append(poly([(x0 - 5, bank_y - 18), (x0 + 140, bank_y - 18), (x0 + 165, ih + y0 + 5), (x0 - 5, ih + y0 + 5)], SAND, sw=2.5))
    g.append(poly([(x0 + iw + 5, bank_y - 18), (x0 + iw - 150, bank_y - 18), (x0 + iw - 175, ih + y0 + 5), (x0 + iw + 5, ih + y0 + 5)], SAND, sw=2.5))
    for i in range(3):
        g.append(f'<g transform="translate({x0 + 40 + i * 36} {bank_y + 4}) scale(0.95)">{C.guardian("idle")}</g>')
    for i in range(3):
        g.append(f'<g transform="translate({x0 + iw - 40 - i * 36} {bank_y + 4}) scale(-0.95 0.95)">{C.danava("idle")}</g>')
    out.append(f'<g clip-path="url(#{cid})">{"".join(g)}</g>')
    return f'<svg viewBox="0 0 {w} {h}" width="{w}" height="{h}" xmlns="http://www.w3.org/2000/svg">{"".join(out)}</svg>'


def char_svg(body, top, width=110, scale=2.0, ground_=True, left=55):
    pre = poly([(-40, 0), (0, -20), (40, 0), (0, 20)], SAND, stroke='#d8bc84', sw=1) if ground_ else ''
    return svg(pre + body, (-left, -top, width, top + 22), scale=scale)
