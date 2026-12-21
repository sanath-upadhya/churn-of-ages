"""Chapter five art for Churn of Ages: the Kaustubha gem and its asura seal stones, the Parijata
tree and the thorn hedge round it, Vira wearing the gem, troops coming back under the tree, the
astra blast pips, and the story panel. Same Pattachitra style and tile maths (56 x 28 tiles) as
camp_art.py, from the approved chapter five concepts.

Characters face right with their feet at (0, 0); y grows downward.
"""
import math
import os
import sys

from camp_art import (INK, CREAM, CONCH, RED, RED_D, OCHRE, OCHRE_D, INDIGO, INDIGO_D, GREEN, GREEN_D, LEAF,
                      EARTH, EARTH_D, SAND, MILK, TEAL, TEAL_D, GOLD, P, f, pts, poly, line, pline, circle, ellipse,
                      path, lerp, Box, svg, ground, vb_for)
import camp_art as A
import characters as C
import asura_art as S
import chapter_two_art as X
import chapter_three_art as Y
import chapter_four_art as Z

# The gem: a deep ruby with a lotus-pink light, set in gold.
RUBY = '#c0213a'
RUBY_D = '#7d1224'
RUBY_L = '#f06a7c'
GLOW = '#ffd9a8'
# The tree: dark glossy leaves, white flowers with saffron tubes, a warm grey-brown trunk.
LEAF_D = '#2f5a2a'
LEAF_M = '#3f7a35'
LEAF_L = '#6fa04a'
BLOOM = '#fffaf0'
SAFFRON = '#e8811f'
BARK = '#7a5a3e'
BARK_D = '#58402b'
# The hedge: near-black thorn, maroon berries.
THORN = '#2c3a24'
THORN_L = '#46583a'
BERRY = S.MAROON_L
SOOT = S.SOOT
SOOT_L = S.SOOT_L
EMBER = S.EMBER
BONE = S.BONE
BASALT_T, BASALT_L, BASALT_R = S.BASALT_T, S.BASALT_L, S.BASALT_R


# ---------------------------------------------------------------- the Kaustubha gem

def kaustubha(frame=0, s=1.0):
    """The gem, centred at (0, 0): a faceted ruby in a gold lotus setting with eight rays.
    frame 0 or 1 swaps the ray lengths, for a two-frame glow."""
    out = []
    long_, short = (17, 12) if frame == 0 else (13, 16)
    for k in range(8):
        a = math.radians(k * 45 - 90)
        ln = (long_ if k % 2 == 0 else short) * s
        p1 = (math.cos(a) * 9 * s, math.sin(a) * 9 * s)
        p2 = (math.cos(a) * ln, math.sin(a) * ln)
        out.append(line(p1, p2, INK, 3.2 * s))
        out.append(line(p1, p2, GLOW, 1.6 * s))
    # Gold petals behind the stone.
    for k in range(8):
        a = k * 45 + 22.5
        out.append(f'<ellipse cx="0" cy="{f(-8 * s)}" rx="{f(3.2 * s)}" ry="{f(5 * s)}" fill="{GOLD}" stroke="{INK}" '
                   f'stroke-width="{f(1.1 * s)}" transform="rotate({a})"/>')
    # The stone: a hexagon with a table facet and four crown facets.
    r = 7.2 * s
    hexa = [(math.cos(math.radians(60 * k + 30)) * r, math.sin(math.radians(60 * k + 30)) * r * 0.92) for k in range(6)]
    out.append(poly(hexa, RUBY, sw=1.6 * s))
    table = [(x * 0.48, y * 0.48 - 0.6 * s) for x, y in hexa]
    out.append(poly(table, RUBY_L, sw=1.0 * s))
    for (ax, ay), (bx, by) in zip(hexa, table):
        out.append(line((ax, ay), (bx, by), RUBY_D, 0.9 * s))
    out.append(poly([hexa[3], hexa[4], table[4], table[3]], RUBY_D, sw=0.8 * s, extra='fill-opacity="0.7"'))
    out.append(circle((-1.8 * s, -2.6 * s), 1.2 * s, CONCH, sw=0))
    return ''.join(out)


def seal_stone(state='bound', toward=(-34, -22)):
    """An asura seal stone that binds the gem: a short basalt obelisk with an ember spiral cut in
    its face and a chain running to the gem. state 'bound' or 'broken'. With toward None the chain
    is left out, for the game to draw from the stone to the gem wherever they stand."""
    out = []
    base = Box(0.25, 0.25, 0.5, 0.5, 0, 4)
    out.append(base.draw(BASALT_T, BASALT_L, BASALT_R, sw=1.4))
    if state == 'bound':
        ob = Box(0.33, 0.33, 0.34, 0.34, 4, 30)
        out.append(ob.draw(SOOT_L, SOOT, SOOT_L, sw=1.4))
        top = ob.T(0.17, 0.17)
        out.append(poly([P(0.33, 0.33, 30), P(0.67, 0.33, 30), P(0.67, 0.67, 30), P(0.33, 0.67, 30)], SOOT_L, sw=1.2))
        out.append(poly([P(0.33, 0.67, 30), P(0.67, 0.67, 30), (top[0], top[1] - 10), ], SOOT, sw=1.2))
        out.append(poly([P(0.67, 0.67, 30), P(0.67, 0.33, 30), (top[0], top[1] - 10)], SOOT_L, sw=1.2))
        # The spiral sigil on the left face, glowing.
        c = ob.L(0.17, 17)
        d = (f'M{f(c[0])},{f(c[1])} m0,-1 a1.5,1.5 0 1 1 -1.5,2 a3,3 0 1 1 4.5,-3.5 a4.5,4.5 0 1 1 -6.5,6')
        out.append(path(d, 'none', INK, 2.6))
        out.append(path(d, 'none', EMBER, 1.3))
        # Bone horns on the cap.
        out.append(S.horn((top[0] - 4, top[1] - 6), -1, 9, 3))
        out.append(S.horn((top[0] + 4, top[1] - 6), 1, 9, 3))
        if toward is not None:
            a = ob.R(0.17, 24)
            end = (a[0] + toward[0], a[1] + toward[1])
            n = 7
            for i in range(n):
                p = lerp(a, end, (i + 0.5) / n)
                p = (p[0], p[1] + 5 * math.sin((i + 0.5) / n * math.pi))
                rot = math.degrees(math.atan2(end[1] - a[1], end[0] - a[0])) + (90 if i % 2 else 0)
                out.append(f'<ellipse cx="{f(p[0])}" cy="{f(p[1])}" rx="3.2" ry="1.8" fill="none" stroke="{INK}" '
                           f'stroke-width="2.6" transform="rotate({f(rot)} {f(p[0])} {f(p[1])})"/>')
                out.append(f'<ellipse cx="{f(p[0])}" cy="{f(p[1])}" rx="3.2" ry="1.8" fill="none" stroke="{S.IRON_L}" '
                           f'stroke-width="1.1" transform="rotate({f(rot)} {f(p[0])} {f(p[1])})"/>')
    else:
        # Snapped: the stump and the fallen top half, sigil dark, chain slack on the ground.
        ob = Box(0.33, 0.33, 0.34, 0.34, 4, 15)
        out.append(ob.draw(SOOT_L, SOOT, SOOT_L, sw=1.4))
        t = ob.T(0.17, 0.17)
        out.append(poly([(t[0] - 9, t[1] + 2), (t[0] - 4, t[1] - 4), (t[0] - 1, t[1]), (t[0] + 3, t[1] - 5), (t[0] + 9, t[1] + 2)],
                        SOOT_L, sw=1.1))
        g = P(0.95, 0.75, 0)
        out.append(poly([(g[0] - 12, g[1] - 2), (g[0] + 8, g[1] - 9), (g[0] + 12, g[1] - 4), (g[0] - 8, g[1] + 3)], SOOT, sw=1.2))
        c = ob.L(0.17, 9)
        out.append(path(f'M{f(c[0])},{f(c[1])} m0,-1 a1.5,1.5 0 1 1 -1.5,2 a3,3 0 1 1 4.5,-3.5', 'none', '#6b5a52', 1.3))
        cx, cy = P(0.2, 0.95, 0)
        for i in range(4):
            out.append(f'<ellipse cx="{f(cx + i * 5)}" cy="{f(cy + (i % 2))}" rx="3" ry="1.6" fill="none" stroke="{S.IRON_L}" '
                       f'stroke-width="1.2"/>')
    return ''.join(out)


def altar_with_gem(frame=0):
    """The warded shore altar with the gem floating over the lotus, as Kaustubha's raid map shows it."""
    c = P(1, 1, 16)
    return A.altar('warded') + f'<g transform="translate({f(c[0])} {f(c[1] - 40)}) scale(0.9)">{kaustubha(frame)}</g>'


# ---------------------------------------------------------------- the Parijata tree

def _bloom(c, s=1.0):
    """One Parijata flower seen from above: five white petals round a saffron tube."""
    x, y = c
    out = []
    for k in range(5):
        a = k * 72 + 10
        out.append(f'<ellipse cx="{f(x)}" cy="{f(y - 2.2 * s)}" rx="{f(1.4 * s)}" ry="{f(2.4 * s)}" fill="{BLOOM}" '
                   f'stroke="{INK}" stroke-width="{f(0.5 * s)}" transform="rotate({a} {f(x)} {f(y)})"/>')
    out.append(circle((x, y), 1.1 * s, SAFFRON, sw=0.4 * s))
    return ''.join(out)


def parijata(s=1.0, petals=True, sway=0.0):
    """The Parijata tree, its base at (0, 0): a short twisting trunk, three tiers of dark round
    leaf clusters in the Pattachitra way, white flowers with saffron tubes, and petals falling."""
    out = [ellipse((0, 0), 26 * s, 9 * s, INK, 'none', 0, extra='fill-opacity="0.14"')]
    # Trunk and two limbs.
    tr = (f'M{f(-5 * s)},0 C{f(-6 * s)},{f(-14 * s)} {f(-1 * s)},{f(-20 * s)} {f(-4 * s)},{f(-34 * s)} '
          f'L{f(4 * s)},{f(-34 * s)} C{f(5 * s)},{f(-22 * s)} {f(8 * s)},{f(-12 * s)} {f(6 * s)},0 Z')
    out.append(path(tr, BARK, INK, 1.8 * s))
    out.append(path(f'M{f(-2 * s)},{f(-26 * s)} q-10,-6 -16,-16', 'none', INK, 4.4 * s))
    out.append(path(f'M{f(-2 * s)},{f(-26 * s)} q-10,-6 -16,-16', 'none', BARK, 2.6 * s))
    out.append(path(f'M{f(2 * s)},{f(-30 * s)} q10,-4 15,-14', 'none', INK, 4.4 * s))
    out.append(path(f'M{f(2 * s)},{f(-30 * s)} q10,-4 15,-14', 'none', BARK, 2.6 * s))
    for k in range(4):
        y0 = -6 - k * 7
        out.append(path(f'M{f(-3 * s)},{f(y0 * s)} q3,-2 6,0', 'none', BARK_D, 0.9 * s))
    # Leaf clusters: back tier dark, front tier lighter, each a scalloped round with leaf strokes.
    dx = sway * s
    clusters = [(-22, -46, 15, LEAF_D), (22, -48, 15, LEAF_D), (0, -62, 17, LEAF_D),
                (-12, -40, 14, LEAF_M), (14, -41, 14, LEAF_M), (-4, -52, 15, LEAF_M), (16, -58, 12, LEAF_M),
                (-18, -58, 12, LEAF_M)]
    for cx, cy, r, col in clusters:
        cx, cy, r = cx * s + dx, cy * s, r * s
        sc = []
        n = 9
        for i in range(n + 1):
            a = math.radians(i * 360 / n)
            sc.append((cx + math.cos(a) * r, cy + math.sin(a) * r * 0.86))
        d = f'M{f(sc[0][0])},{f(sc[0][1])} ' + ' '.join(
            f'Q{f(cx + math.cos(math.radians((i + 0.5) * 360 / n)) * r * 1.22)},{f(cy + math.sin(math.radians((i + 0.5) * 360 / n)) * r * 1.05)} {f(sc[i + 1][0])},{f(sc[i + 1][1])}'
            for i in range(n)) + ' Z'
        out.append(path(d, col, INK, 1.6 * s))
        for i in range(5):
            a = math.radians(i * 72 + 20)
            p1 = (cx + math.cos(a) * r * 0.25, cy + math.sin(a) * r * 0.22)
            p2 = (cx + math.cos(a) * r * 0.7, cy + math.sin(a) * r * 0.6)
            out.append(line(p1, p2, LEAF_L, 0.9 * s))
    # Flowers scattered over the canopy.
    spots = [(-24, -50), (-14, -44), (-6, -58), (4, -66), (12, -46), (22, -52), (18, -60), (-18, -62), (0, -48),
             (8, -56), (-10, -36), (14, -38), (26, -44), (-26, -42), (-2, -70)]
    for (bx, by) in spots:
        out.append(_bloom((bx * s + dx, by * s), 1.1 * s))
    if petals:
        for (px, py, rot) in ((-30, -18, 20), (24, -12, -40), (34, -28, 60), (-14, -8, 80)):
            out.append(f'<ellipse cx="{f(px * s)}" cy="{f(py * s)}" rx="{f(1.3 * s)}" ry="{f(2.3 * s)}" fill="{BLOOM}" '
                       f'stroke="{INK}" stroke-width="{f(0.5 * s)}" transform="rotate({rot} {f(px * s)} {f(py * s)})"/>')
        out.append(_bloom((30 * s, 2 * s), 1.0 * s) + _bloom((-22 * s, 4 * s), 1.0 * s))
    return ''.join(out)


def altar_with_tree():
    """The shore altar with the Parijata tree growing from it, as the tree's raid map shows it. The
    tree is too big for the ward's dome, so the ward shows as its dashed ring and gold sparks."""
    out = []
    t1 = Box(0.15, 0.15, 1.7, 1.7, 0, 8)
    out.append(t1.draw('#efe2c4', '#cdb98f', '#b09c72'))
    for face in 'LR':
        fn = t1.L if face == 'L' else t1.R
        for k in range(6):
            p = fn((k + 0.5) / 6 * 1.7, 1.5)
            out.append(path(f'M{f(p[0] - 4)},{f(p[1])} q4,-7 8,0', OCHRE, INK, 0.9))
    t2 = Box(0.45, 0.45, 1.1, 1.1, 8, 16)
    out.append(t2.draw('#f6ecd3', RED, RED_D))
    for face in 'LR':
        out.append(t2.dots(face, 12, 5, CONCH, r=1))
    c = P(1, 1, 16)
    out.append(path(f'M{f(c[0] - 38)},{f(c[1])} A38,19 0 0 1 {f(c[0] + 38)},{f(c[1])}', 'none', INDIGO, 2.2, extra='stroke-dasharray="5 4"'))
    out.append(f'<g transform="translate({f(c[0])} {f(c[1] - 1)}) scale(0.95)">{parijata(1.0, petals=False)}</g>')
    out.append(path(f'M{f(c[0] - 38)},{f(c[1])} A38,19 0 0 0 {f(c[0] + 38)},{f(c[1])}', 'none', INDIGO, 2.4, extra='stroke-dasharray="5 4"'))
    for dx, dy in ((-30, -14), (30, -18), (-36, -40), (34, -44), (0, -86)):
        p = (c[0] + dx, c[1] + dy)
        out.append(path(f'M{f(p[0])},{f(p[1] - 3)} L{f(p[0])},{f(p[1] + 3)} M{f(p[0] - 3)},{f(p[1])} L{f(p[0] + 3)},{f(p[1])}', 'none', INDIGO, 1.6))
    return ''.join(out)


def camp_tree():
    """The tree as it stands beside the holder's Sabha (1 x 1): a lotus-bordered planter."""
    out = []
    b = Box(0.12, 0.12, 0.76, 0.76, 0, 5)
    out.append(b.draw('#efe2c4', RED, RED_D, sw=1.4))
    for face in 'LR':
        out.append(b.dots(face, 2.5, 4, CONCH, r=0.9))
    c = P(0.5, 0.5, 5)
    out.append(f'<g transform="translate({f(c[0])} {f(c[1])}) scale(0.62)">{parijata(1.0)}</g>')
    return ''.join(out)


# ---------------------------------------------------------------- the thorn hedge

def _bramble(cx, cy, w, h, seed=0):
    """A bramble mound: overlapping dark scallops, thorn ticks and maroon berries."""
    out = []
    for k in range(4):
        x = cx - w / 2 + (k + 0.5) * w / 4
        y = cy - h * (0.55 + 0.2 * ((k + seed) % 2))
        out.append(ellipse((x, y), w / 4 + 2.4, h * 0.55, THORN if (k + seed) % 2 else THORN_L, sw=1.3))
    for k in range(9):
        a = (k * 47 + seed * 31) % 360
        x = cx - w / 2 + ((k * 7 + seed * 3) % 10) / 10 * w
        y = cy - h * 0.3 - ((k * 5) % 7) / 7 * h * 0.8
        tip = (x + math.cos(math.radians(a)) * 4, y + math.sin(math.radians(a)) * 4 - 1)
        out.append(line((x, y), tip, BONE, 1.1))
    for k in range(3):
        x = cx - w / 3 + k * w / 3 + (seed % 2) * 2
        y = cy - h * (0.4 + 0.25 * (k % 2))
        out.append(circle((x, y), 1.6, BERRY, sw=0.6))
    return ''.join(out)


def hedge_segment(x, y, run='x'):
    """One tile of the asuras' thorn hedge round the Parijata tree: a bramble mound on a low earth
    bank, lower than the stockade. run x, y, c (a horned post) or gate."""
    out = []
    if run in ('x', 'y'):
        bank = Box(x, y + 0.28, 1, 0.44, 0, 4) if run == 'x' else Box(x + 0.28, y, 0.44, 1, 0, 4)
        out.append(bank.draw('#8f6b3e', EARTH, EARTH_D, sw=1.3))
        for k in range(2):
            u = 0.25 + k * 0.5
            c = P(x + u, y + 0.5, 4) if run == 'x' else P(x + 0.5, y + u, 4)
            out.append(_bramble(c[0], c[1], 26, 18, seed=k + x + y))
    elif run == 'gate':
        out.append(Box(x, y + 0.3, 1, 0.4, 0, 3).draw('#8f6b3e', EARTH, EARTH_D, sw=1.3))
        for u in (0.08, 0.92):
            post = Box(x + u - 0.07, y + 0.43, 0.14, 0.14, 3, 26)
            out.append(post.draw(SOOT_L, SOOT, SOOT_L, sw=1.2))
            t = post.T(0.07, 0.07)
            out.append(S.horn((t[0], t[1]), -1 if u < 0.5 else 1, 10, 3.2))
        # The woven thorn gate between the posts.
        a, b = P(x + 0.15, y + 0.5, 3), P(x + 0.85, y + 0.5, 3)
        h = 18
        out.append(poly([a, b, (b[0], b[1] - h), (a[0], a[1] - h)], '#5a4630', sw=1.4))
        for k in range(5):
            p = lerp(a, b, (k + 0.5) / 5)
            out.append(line((p[0], p[1]), (p[0], p[1] - h), THORN_L, 1.2))
        for k in range(3):
            q1 = lerp(a, b, 0), lerp(a, b, 1)
            yy = -4 - k * 5
            out.append(line((a[0], a[1] + yy), (b[0], b[1] + yy), '#3a2d1e', 1.1))
        m = lerp(a, b, 0.5)
        out.append(circle((m[0], m[1] - 10), 3.4, S.MAROON, sw=1.1) + circle((m[0], m[1] - 10), 1.3, EMBER, sw=0.5))
    else:
        out.append(Box(x + 0.1, y + 0.1, 0.8, 0.8, 0, 4).draw('#8f6b3e', EARTH, EARTH_D, sw=1.3))
        c = P(x + 0.5, y + 0.5, 4)
        out.append(_bramble(c[0], c[1], 30, 22, seed=3))
        post = Box(x + 0.42, y + 0.42, 0.16, 0.16, 4, 30)
        out.append(post.draw(SOOT_L, SOOT, SOOT_L, sw=1.2))
        t = post.T(0.08, 0.08)
        out.append(S.horn((t[0] - 3, t[1]), -1, 10, 3.2) + S.horn((t[0] + 3, t[1]), 1, 10, 3.2))
    return ''.join(out)


def hedge_rubble(x, y):
    """A hedge tile once broken through: trampled, scattered bramble on the bank."""
    out = [Box(x, y + 0.28, 1, 0.44, 0, 3).draw('#8f6b3e', EARTH, EARTH_D, sw=1.3)]
    for u, rot in ((0.2, -20), (0.55, 30), (0.85, -50)):
        c = P(x + u, y + 0.5, 3)
        out.append(f'<g transform="rotate({rot} {f(c[0])} {f(c[1])})">{ellipse(c, 7, 3, THORN_L, sw=1)}</g>')
        out.append(line((c[0] - 4, c[1] - 1), (c[0] + 4, c[1] + 1), BONE, 0.9))
    return ''.join(out)


# ---------------------------------------------------------------- characters with the treasures

def vira_with_gem(pose='idle'):
    """Vira wearing the Kaustubha gem on his chest, as he looks in raids while you hold it."""
    return C.vira(pose) + f'<g transform="translate(4 -36) scale(0.42)">{kaustubha(0)}</g>'


def durjaya_with_gem(pose='idle'):
    """Durjaya wearing the gem, if the asuras keep it."""
    return Y.durjaya(pose) + f'<g transform="translate(5.4 -40) scale(0.32)">{kaustubha(1)}</g>'


def recovered(body, s=1.0):
    """A troop coming back under the Parijata tree: a soft leaf-green ring, falling petals and a
    small flower over its head."""
    out = [ellipse((0, 0), 16 * s, 7 * s, 'none', LEAF_L, 2.2 * s, extra='stroke-dasharray="4 3"')]
    out.append(f'<g opacity="0.88">{body}</g>')
    for (px, py, rot) in ((-12, -30, 20), (11, -40, -30), (14, -18, 60), (-9, -48, 70)):
        out.append(f'<ellipse cx="{px}" cy="{py}" rx="1.4" ry="2.4" fill="{BLOOM}" stroke="{INK}" stroke-width="0.5" '
                   f'transform="rotate({rot} {px} {py})"/>')
    out.append(_bloom((3, -60), 1.6))
    return ''.join(out)


def astra_pip(state='ready', s=1.0, cost=None):
    """One astra blast on the raid card: a flame in a gold ring. state 'ready', 'spent' or
    'charging' (a red arc shows the recharge, here 60% round)."""
    out = []
    if state == 'spent':
        out.append(circle((0, 0), 12 * s, '#d8cdb5', '#8a7d68', 1.6 * s))
        out.append(f'<g opacity="0.35">{C.flame((0, 4 * s), 0.8 * s)}</g>')
    else:
        out.append(circle((0, 0), 12 * s, CREAM, INK, 1.8 * s))
        out.append(circle((0, 0), 9.5 * s, 'none', OCHRE, 1.4 * s))
        out.append(C.flame((0, 4 * s), 0.8 * s) if state == 'ready' else f'<g opacity="0.5">{C.flame((0, 4 * s), 0.8 * s)}</g>')
        if state == 'charging':
            r = 12 * s
            a = math.radians(-90 + 0.6 * 360)
            out.append(path(f'M0,{f(-r)} A{f(r)},{f(r)} 0 1 1 {f(math.cos(a) * r)},{f(math.sin(a) * r)}', 'none', RED, 3 * s))
    return ''.join(out)


def gust_pair():
    """Durjaya's two gusts in one raid (choice 5A): the wind orbs, drawn small."""
    return Y.wind_orb((-10, 0), 7) + Y.wind_orb((10, 0), 7, 40)


# ---------------------------------------------------------------- story panel

def rising_panel(w=720, h=440, cid='p5a'):
    """The gem and the tree rise: a red-gold gem rises in a shaft of light from the milk ocean beside
    Mount Mandara, and the flowering Parijata tree comes up behind it on a foam island, while the
    devas and asuras watch from both banks."""
    out, (x0, y0, iw, ih) = Y._frame(w, h, '#e9c98f')
    out.append(f'<clipPath id="{cid}"><rect x="{x0}" y="{y0}" width="{iw}" height="{ih}"/></clipPath>')
    g = []
    # Dawn sky bands.
    for k, col in enumerate(('#f2d6a2', '#f0c98a', '#ecbd78')):
        g.append(f'<rect x="{x0}" y="{y0 + k * 60}" width="{iw}" height="60" fill="{col}"/>')
    for (cx, cy) in ((x0 + 220, y0 + 54), (x0 + 520, y0 + 40)):
        for k in range(3):
            g.append(circle((cx + k * 22, cy - (8 if k == 1 else 0)), 14, CONCH, sw=1.6))
    # Mount Mandara with Vasuki, to the left.
    mx, base_y = x0 + 110, y0 + 290
    g.append(poly([(mx - 50, base_y), (mx, y0 + 80), (mx + 50, base_y)], '#6f5634', sw=2.5))
    for k in range(5):
        yy = y0 + 110 + k * 36
        half = 50 * (yy - (y0 + 80)) / (base_y - (y0 + 80))
        g.append(line((mx - half, yy), (mx + half, yy), INK, 1.5))
    for yy in (y0 + 175, y0 + 228):
        half = 50 * (yy - (y0 + 80)) / (base_y - (y0 + 80))
        cl = [(mx - half - 6 + t * (2 * half + 12) / 20, yy + 8 * math.sin(t / 20 * math.pi)) for t in range(21)]
        g.append(A.tube(cl, [6] * 21, TEAL, band=GOLD, band_every=2, dots=CONCH))
    sea_top = y0 + 282
    # The tree on its foam island, behind and to the right.
    tx = x0 + 500
    g.append(f'<g transform="translate({tx} {sea_top + 6}) scale(2.3)">{parijata(1.0)}</g>')
    g += Y._sea(x0, iw, sea_top, 4)
    g.append(ellipse((tx, sea_top + 8), 70, 12, CONCH, '#7f97ad', 1.6))
    # The gem in a shaft of light.
    gx = x0 + 330
    g.append(poly([(gx - 14, sea_top + 20), (gx - 46, y0), (gx + 46, y0), (gx + 14, sea_top + 20)], '#fff3d6', 'none', 0,
                  extra='fill-opacity="0.75"'))
    g.append(ellipse((gx, sea_top + 26), 60, 11, CONCH, '#7f97ad', 1.6))
    for k in range(7):
        a = math.radians(k * 51)
        g.append(circle((gx + math.cos(a) * 54, sea_top + 26 + math.sin(a) * 9), 4, CONCH, '#7f97ad', 1.1))
    g.append(f'<g transform="translate({gx} {y0 + 160}) scale(3.2)">{kaustubha(0)}</g>')
    # Banks with both sides watching.
    bank_y = y0 + 334
    g.append(poly([(x0 - 5, bank_y - 18), (x0 + 140, bank_y - 18), (x0 + 165, ih + y0 + 5), (x0 - 5, ih + y0 + 5)], SAND, sw=2.5))
    g.append(poly([(x0 + iw + 5, bank_y - 18), (x0 + iw - 150, bank_y - 18), (x0 + iw - 175, ih + y0 + 5), (x0 + iw + 5, ih + y0 + 5)], SAND, sw=2.5))
    for i in range(3):
        g.append(f'<g transform="translate({x0 + 40 + i * 36} {bank_y + 4}) scale(0.95)">{C.guardian("idle")}</g>')
    for i in range(3):
        g.append(f'<g transform="translate({x0 + iw - 40 - i * 36} {bank_y + 4}) scale(-0.95 0.95)">{C.danava("idle")}</g>')
    out.append(f'<g clip-path="url(#{cid})">{"".join(g)}</g>')
    return f'<svg viewBox="0 0 {w} {h}" width="{w}" height="{h}" xmlns="http://www.w3.org/2000/svg">{"".join(out)}</svg>'


def segs(fn, cells):
    return ''.join(fn(x, y, r) for x, y, r in sorted(cells, key=lambda c: c[0] + c[1]))


def char_svg(body, top, width=110, scale=2.0, ground_=True, left=55):
    pre = poly([(-40, 0), (0, -20), (40, 0), (0, 20)], SAND, stroke='#d8bc84', sw=1) if ground_ else ''
    return svg(pre + body, (-left, -top, width, top + 22), scale=scale)


if __name__ == '__main__':
    import cairosvg
    out = sys.argv[1] if len(sys.argv) > 1 else '/tmp/ch5'
    os.makedirs(out, exist_ok=True)
    tests = {
        'gem': svg(kaustubha(0), (-24, -24, 48, 48), 4),
        'gem-altar': svg(ground(2, 2) + altar_with_gem(), vb_for(2, 2, 110), 3),
        'seals': svg(ground(3, 1) + seal_stone('bound') + f'<g transform="translate(56 0)">{seal_stone("broken")}</g>',
                     vb_for(3, 1, 60), 3),
        'tree': char_svg(parijata(), 90, 110, 3),
        'tree-altar': svg(ground(2, 2) + altar_with_tree(), vb_for(2, 2, 120), 3),
        'camp-tree': svg(ground(1, 1) + camp_tree(), vb_for(1, 1, 70), 3),
        'hedge': svg(ground(4, 2) + segs(hedge_segment, [(0, 0, 'x'), (1, 0, 'gate'), (2, 0, 'x'), (3, 0, 'c'), (3, 1, 'y')]),
                     vb_for(4, 2, 50), 3),
        'hedge-rubble': svg(ground(1, 1) + hedge_rubble(0, 0), vb_for(1, 1, 30), 3),
        'vira-gem': char_svg(vira_with_gem('idle'), 80, 110, 3),
        'recovered': char_svg(recovered(C.guardian('idle')), 75, 110, 3),
        'pips': svg(''.join(f'<g transform="translate({i * 32} 0)">{astra_pip(s_)}</g>' for i, s_ in enumerate(('ready', 'charging', 'spent'))),
                    (-16, -16, 96, 32), 3),
        'panel': rising_panel(),
    }
    for k, s in tests.items():
        cairosvg.svg2png(bytestring=s.encode(), write_to=os.path.join(out, k + '.png'))
    print('ok', out)
