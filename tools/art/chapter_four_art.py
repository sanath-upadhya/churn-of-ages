"""Chapter four art for Churn of Ages: Airavata, the white elephant; the asura stockade on the
shore; the two siege workshops; the deva ram (Gaja ram) and the asura stone-thrower (Ashma
yantra); blessed and broken walls; and the story panel. Same Pattachitra style and tile maths
(56 x 28 tiles) as camp_art.py, from the approved chapter four concepts.

Characters and machines face right with their feet (or wheels) at (0, 0); y grows downward.
"""
import math
import os
import sys

from camp_art import (INK, CREAM, CONCH, RED, RED_D, OCHRE, OCHRE_D, INDIGO, INDIGO_D, GREEN, GREEN_D, LEAF,
                      EARTH, EARTH_D, SAND, MILK, TEAL, TEAL_D, GOLD, P, f, poly, line, pline, circle, ellipse,
                      path, lerp, Box, svg, ground, vb_for)
import camp_art as A
import characters as C
import asura_art as S
import chapter_two_art as X
import chapter_three_art as Y
from characters import limb, shadow, eye_almond

# Airavata's palette: a warm white hide, pearl shade, and a rose-pink inner ear and trunk tip.
HIDE = '#fbf7ee'
HIDE_S = '#e3dccd'
HIDE_D = '#cfc6b3'
ROSE = '#e8a7a0'
IVORY = '#fff8e6'
TIMBER = '#b98447'
TIMBER_D = '#8c5e2c'
TIMBER_L = '#d9a66a'
BRONZE = '#c8893a'
BRONZE_D = '#8f5d22'
SOOT_WOOD = '#4a3b33'
SOOT_WOOD_D = '#2f2520'
BONE = S.BONE
MAROON = S.MAROON
MAROON_D = S.MAROON_D
EMBER = S.EMBER
BASALT_T, BASALT_L, BASALT_R = S.BASALT_T, S.BASALT_L, S.BASALT_R


# ---------------------------------------------------------------- Airavata

def _column_leg(x, top, foot_y, w, color, step=0.0):
    """A thick elephant leg: a slightly tapered column, a toe-nail row and a gold anklet with bells."""
    x2 = x + step
    out = [poly([(x - w / 2, top), (x + w / 2, top), (x2 + w / 2 + 0.6, foot_y - 1.5), (x2 - w / 2 - 0.6, foot_y - 1.5)],
                color, sw=1.8)]
    out.append(ellipse((x2, foot_y - 1.2), w / 2 + 1.2, 2.2, color, sw=1.6))
    for k in range(3):
        out.append(circle((x2 - w / 2 + 2.4 + k * (w - 4.8) / 2, foot_y - 1.4), 1.0, IVORY, sw=0.6))
    ay = foot_y - 8
    out.append(line((x2 - w / 2 - 0.4, ay), (x2 + w / 2 + 0.4, ay), INK, 3.6))
    out.append(line((x2 - w / 2 - 0.2, ay), (x2 + w / 2 + 0.2, ay), GOLD, 2.2))
    for k in range(3):
        out.append(circle((x2 - w / 2 + 1.5 + k * (w - 3) / 2, ay + 2.4), 1.2, GOLD, sw=0.6))
    return ''.join(out)


AIRAVATA_LEGS = {
    # (x, step) per leg: back-far, front-far, back-near, front-near.
    'idle': [(-22, 0), (14, 0), (-15, 0), (21, 0)],
    'trumpet': [(-22, 0), (14, 0), (-15, 0), (21, 0)],
    'walk1': [(-22, -4), (14, 4), (-15, 4), (21, -4)],
    'walk2': [(-22, 4), (14, -4), (-15, -4), (21, 4)],
}


def _tusk(base, tip, w=2.6):
    mid = ((base[0] + tip[0]) / 2 + 1, (base[1] + tip[1]) / 2 + 3)
    d = f'M{f(base[0])},{f(base[1] - w)} Q{f(mid[0])},{f(mid[1] - w)} {f(tip[0])},{f(tip[1])} Q{f(mid[0])},{f(mid[1] + w)} {f(base[0])},{f(base[1] + w)} Z'
    out = path(d, IVORY, INK, 1.4)
    out += line((base[0] + 1, base[1]), (base[0] + 1.6, base[1]), GOLD, 3.4)
    return out


def airavata(pose='idle'):
    """Airavata, Indra's white elephant, in profile facing right, feet at y = 0: four tusks, a
    domed head with a gold forehead plate, a red and gold caparison over an indigo blanket, and
    belled anklets. pose: idle, trumpet (trunk raised), walk1, walk2."""
    legs = AIRAVATA_LEGS[pose]
    out = [shadow(40)]
    # Far legs, in shade.
    for (x, step) in legs[:2]:
        out.append(_column_leg(x, -34, 0, 11, HIDE_D, step))
    # Tail with a tuft.
    out.append(path('M-36,-52 C-42,-46 -41,-36 -40,-26', 'none', INK, 2.6))
    out.append(path('M-40,-27 l-3,7 l3,-2 l2,3 l1,-7 Z', INDIGO, INK, 1))
    # Body: a big rounded barrel with a high back.
    body = ('M-37,-46 C-39,-68 -16,-76 4,-75 C22,-74 32,-66 33,-52 C34,-38 28,-30 18,-30 '
            'L-22,-30 C-33,-30 -37,-36 -37,-46 Z')
    out.append(path(body, HIDE, INK, 2.2))
    # Belly shade and wrinkle lines.
    out.append(path('M-28,-33 C-12,-29 6,-29 22,-33 L20,-30 L-22,-30 Z', HIDE_S, 'none', 0))
    for k in range(4):
        out.append(path(f'M{-30 + k * 3},{-40 - k} q-2,4 0,8', 'none', HIDE_D, 1))
    # Blanket (indigo) and caparison (red with a gold border of temple teeth).
    out.append(path('M-22,-72 C-8,-76 8,-76 20,-72 L22,-40 L-24,-40 Z', INDIGO, INK, 1.8))
    out.append(path('M-18,-73 C-6,-76 6,-76 16,-73 L17,-45 L-19,-45 Z', RED, INK, 1.6))
    for k in range(6):
        x0 = -19 + k * 6
        out.append(poly([(x0, -45), (x0 + 6, -45), (x0 + 3, -49.5)], GOLD, sw=0.7))
    out.append(line((-17.5, -69), (15.5, -69), GOLD, 1.6))
    for k in range(5):
        out.append(circle((-12 + k * 6, -58), 1.6, GOLD, sw=0.7))
    # Tassels and bells under the blanket.
    for k in range(5):
        x0 = -20 + k * 10
        out.append(line((x0, -40), (x0, -35), INK, 1))
        out.append(circle((x0, -34), 1.8, GOLD, sw=0.8))
    # Ear behind the head: a big fan with a rose lining.
    out.append(path('M24,-70 C10,-74 6,-58 10,-46 C13,-38 22,-38 28,-44 Z', HIDE_S, INK, 1.8))
    out.append(path('M22,-66 C13,-68 11,-57 13,-48 C16,-43 21,-43 25,-47 Z', ROSE, 'none', 0, extra='opacity="0.75"'))
    for k in range(4):
        out.append(circle((14 + k * 0.6, -62 + k * 5), 0.9, HIDE_D, sw=0))
    # Near legs.
    for (x, step) in legs[2:]:
        out.append(_column_leg(x, -34, 0, 12, HIDE, step))
    # Head: a twin-domed forehead and a long face.
    head = ('M24,-66 C25,-80 36,-84 42,-79 C46,-84 55,-80 55,-70 C56,-60 54,-50 50,-44 '
            'C46,-40 34,-40 28,-44 C25,-50 23,-58 24,-66 Z')
    out.append(path(head, HIDE, INK, 2))
    # Gold forehead plate with a red jewel and a plume.
    out.append(path('M35,-80 C40,-84 48,-83 52,-77 L49,-63 C45,-60 40,-60 37,-63 Z', GOLD, INK, 1.4))
    out.append(circle((44, -71), 2.6, RED, sw=0.8))
    for k in range(3):
        out.append(circle((39 + k * 5, -77 + (1 if k == 1 else 0)), 0.9, RED, sw=0))
    out.append(path('M41,-82 C40,-92 44,-97 48,-96 C46,-92 45,-87 44,-81 Z', RED, INK, 1.2))
    out.append(path('M45,-83 C46,-91 51,-94 54,-92 C51,-89 49,-86 47,-81 Z', OCHRE, INK, 1.1))
    # Eye.
    out.append(eye_almond((47, -56), 5.0))
    out.append(path('M43,-60 q4,-2 8,0', 'none', INK, 0.9))
    # Trunk: a smooth taper sampled from a cubic curve, curling at the tip.
    if pose == 'trumpet':
        ctrl = [(51, -50), (62, -58), (70, -80), (60, -100)]
    else:
        ctrl = [(51, -48), (60, -38), (60, -14), (51, -4)]
    n = 16
    cl = []
    for i in range(n):
        t_ = i / (n - 1)
        a, b, c, d = ctrl
        cl.append(tuple((1 - t_) ** 3 * a[k] + 3 * (1 - t_) ** 2 * t_ * b[k] + 3 * (1 - t_) * t_ ** 2 * c[k] + t_ ** 3 * d[k] for k in (0, 1)))
    widths = [6.4 - 4.2 * i / (n - 1) for i in range(n)]
    out.append(A.tube(cl, widths, HIDE, outline=INK))
    for i in range(2, n - 2, 2):
        a_, b_ = cl[i], cl[i + 1]
        dx, dy = b_[0] - a_[0], b_[1] - a_[1]
        d_ = math.hypot(dx, dy) or 1
        nx, ny = -dy / d_, dx / d_
        w = widths[i] * 0.75
        out.append(line((a_[0] + nx * w, a_[1] + ny * w), (a_[0] + nx * w * 0.1, a_[1] + ny * w * 0.1), HIDE_D, 0.9))
    tip = cl[-1]
    curl = (tip[0] + (4 if pose == 'trumpet' else 5), tip[1] + (-2 if pose == 'trumpet' else 1))
    out.append(path(f'M{f(tip[0])},{f(tip[1])} q{f(curl[0] - tip[0])},{f(curl[1] - tip[1] - 4)} {f(curl[0] - tip[0])},{f(curl[1] - tip[1])}', 'none', INK, 3.2))
    out.append(circle(tip, 1.9, ROSE, sw=0.8))
    if pose == 'trumpet':
        for k in range(3):
            a = math.radians(-120 + k * 30)
            r0, r1 = 7, 14
            out.append(line((tip[0] + math.cos(a) * r0, tip[1] + math.sin(a) * r0),
                            (tip[0] + math.cos(a) * r1, tip[1] + math.sin(a) * r1), INK, 1.6))
    # Four tusks: the far pair first, then the near pair, sweeping forward past the trunk.
    out.append(_tusk((44, -46), (66, -47), 2.2))
    out.append(_tusk((46, -44), (68, -38), 2.2))
    out.append(_tusk((41, -45), (63, -44) if pose != 'trumpet' else (64, -46), 2.8))
    out.append(_tusk((43, -42), (66, -34), 2.8))
    # Pattachitra dot row along the cheek.
    for k in range(4):
        out.append(circle((32 + k * 3, -48 - k * 0.6), 0.9, HIDE_D, sw=0))
    return ''.join(out)


# ---------------------------------------------------------------- the asura stockade (1 x 1)

def _stake(base, h, w=3.4, color=SOOT_WOOD, band=True):
    x, y = base
    out = poly([(x - w, y), (x - w, y - h), (x, y - h - 6), (x + w, y - h), (x + w, y)], color, sw=1.2)
    out += line((x + w * 0.4, y - 2), (x + w * 0.4, y - h + 2), SOOT_WOOD_D, 0.8)
    if band:
        out += line((x - w - 0.4, y - h * 0.38), (x + w + 0.4, y - h * 0.38), S.IRON_L if hasattr(S, 'IRON_L') else '#8a8a8a', 2.0)
    return out


def stockade_segment(x, y, run='x'):
    """One stockade tile round Airavata on the shore: sharpened soot-black stakes on a basalt sill,
    with iron bands, taller than a camp wall. run x, y, or c (a post with horns)."""
    out = []
    if run in ('x', 'y'):
        sill = Box(x, y + 0.3, 1, 0.4, 0, 6) if run == 'x' else Box(x + 0.3, y, 0.4, 1, 0, 6)
        out.append(sill.draw(BASALT_T, BASALT_L, BASALT_R, sw=1.4))
        for k in range(4):
            u = 0.12 + k * 0.25
            base = P(x + u, y + 0.5, 6) if run == 'x' else P(x + 0.5, y + u, 6)
            out.append(_stake(base, 24 + (k % 2) * 3))
    elif run == 'gate':
        b = Box(x + 0.05, y + 0.25, 0.9, 0.5, 0, 30)
        out.append(b.draw(SOOT_WOOD, SOOT_WOOD, SOOT_WOOD_D, sw=1.6))
        for face in 'L':
            out.append(b.band('L', 10, 12, '#8a8a8a', sw=0.8))
            out.append(b.band('L', 21, 23, '#8a8a8a', sw=0.8))
        for k in range(5):
            out.append(line(b.L(0.15 + k * 0.15, 0), b.L(0.15 + k * 0.15, 30), SOOT_WOOD_D, 0.9))
        mid = b.L(0.45, 17)
        out.append(circle(mid, 4.2, MAROON, sw=1.2) + circle(mid, 1.6, EMBER, sw=0.6))
        top = b.T(0.45, 0.25)
        out.append(S.horn((top[0] - 6, top[1]), -1, 15, 4.6))
        out.append(S.horn((top[0] + 6, top[1]), 1, 15, 4.6))
    else:
        b = Box(x + 0.15, y + 0.15, 0.7, 0.7, 0, 32)
        out.append(b.draw(SOOT_WOOD_D, SOOT_WOOD, SOOT_WOOD_D, sw=1.6))
        out.append(b.band('L', 18, 21, MAROON, sw=0.8))
        out.append(b.band('R', 18, 21, MAROON, sw=0.8))
        t = b.T(0.35, 0.35)
        out.append(S.horn((t[0] - 5, t[1]), -1, 14, 4.2))
        out.append(S.horn((t[0] + 5, t[1]), 1, 14, 4.2))
    return ''.join(out)


def stockade_rubble(x, y):
    """A stockade tile once broken: splintered stakes on the sill."""
    out = [Box(x, y + 0.3, 1, 0.4, 0, 5).draw(BASALT_T, BASALT_L, BASALT_R, sw=1.4)]
    for k, (u, h, lean) in enumerate(((0.15, 9, -3), (0.45, 6, 2), (0.75, 11, 4))):
        bx, by = P(x + u, y + 0.5, 5)
        out.append(poly([(bx - 3, by), (bx - 3 + lean, by - h), (bx + lean, by - h - 3), (bx + 3 + lean, by - h + 2), (bx + 3, by)],
                        SOOT_WOOD, sw=1.1))
    bx, by = P(x + 0.4, y + 0.85, 0)
    out.append(poly([(bx - 9, by), (bx + 6, by - 6), (bx + 9, by - 3), (bx - 6, by + 3)], SOOT_WOOD_D, sw=1))
    return ''.join(out)


# ---------------------------------------------------------------- walls: blessed and broken

def blessed_wall(x, y, run='x'):
    """A deva wall under Airavata's blessing: the same wall with a white-and-gold coping and a pair
    of ivory tusks curving up from each corner post."""
    out = [A.wall_segment(x, y, run)]
    if run == 'x':
        cap = Box(x, y + 0.26, 1, 0.48, 16, 18)
        out.append(cap.draw(CONCH, GOLD, OCHRE_D, sw=1.1))
    elif run == 'y':
        cap = Box(x + 0.26, y, 0.48, 1, 16, 18)
        out.append(cap.draw(CONCH, GOLD, OCHRE_D, sw=1.1))
    else:
        t = P(x + 0.5, y + 0.5, 28)
        out.append(_tusk((t[0] - 3, t[1] - 1), (t[0] - 11, t[1] - 13), 1.8))
        out.append(_tusk((t[0] + 3, t[1] - 1), (t[0] + 11, t[1] - 13), 1.8))
        out.append(circle((t[0], t[1] - 2), 2.4, CONCH, sw=0.8))
    return ''.join(out)


def wall_rubble(x, y, asura=False):
    """A wall tile a ram or a stone has broken: a low heap of blocks. Raiders walk over it."""
    top, left, right = ((BASALT_T, BASALT_L, BASALT_R) if asura else ('#c8935a', '#9c6b2f', '#7c5323'))
    out = []
    blocks = [(0.15, 0.35, 0.3, 0.25, 4), (0.5, 0.3, 0.32, 0.26, 6), (0.3, 0.6, 0.34, 0.24, 3), (0.62, 0.62, 0.22, 0.2, 5)]
    for (u, v, w, h, z) in sorted(blocks, key=lambda b: b[0] + b[1]):
        out.append(Box(x + u, y + v, w, h, 0, z).draw(top, left, right, sw=1.2))
    for k in range(5):
        px, py = P(x + 0.15 + k * 0.17, y + 0.9 - (k % 2) * 0.1)
        out.append(circle((px, py), 1.4, left, sw=0.6))
    return ''.join(out)


# ---------------------------------------------------------------- siege workshops (3 x 3)

def _wheel(c, r, spoke_rot=0, rim=TIMBER_D, hub=GOLD, spokes=8):
    """A spoked cart wheel seen almost side-on (a slight ellipse)."""
    x, y = c
    out = [ellipse((x, y), r * 0.92, r, rim, sw=1.6), ellipse((x, y), r * 0.92 - 2.4, r - 2.4, TIMBER_L, sw=1)]
    for k in range(spokes):
        a = math.radians(spoke_rot + k * 360 / spokes)
        out.append(line((x, y), (x + math.cos(a) * (r * 0.92 - 2.4), y + math.sin(a) * (r - 2.4)), INK, 1))
    out.append(circle((x, y), 2.2, hub, sw=0.8))
    return ''.join(out)


def _crane(base, h=46, lean=10, rope=True):
    x, y = base
    top = (x + lean, y - h)
    out = line(base, top, INK, 4.6) + line(base, top, TIMBER, 2.8)
    arm_end = (top[0] + 18, top[1] + 4)
    out += line(top, arm_end, INK, 3.6) + line(top, arm_end, TIMBER, 2.0)
    if rope:
        out += line(arm_end, (arm_end[0], arm_end[1] + 22), INK, 1)
        out += poly([(arm_end[0] - 3, arm_end[1] + 22), (arm_end[0] + 3, arm_end[1] + 22), (arm_end[0], arm_end[1] + 27)], '#8a8a8a', sw=0.8)
    return out


def siege_workshop():
    """Deva siege workshop (yantra shala): a timber hall with an ochre tiled roof, open at the
    front, a ram being built inside, spare wheels against the wall, a log pile and a crane."""
    out = []
    # Floor slab.
    out.append(Box(0.08, 0.08, 2.84, 2.84, 0, 4).draw('#ead7ad', '#cdb17d', '#b39864', sw=1.6))
    # Back wall and posts.
    back = Box(0.3, 0.3, 2.4, 0.3, 4, 34)
    out.append(back.draw(TIMBER_L, TIMBER, TIMBER_D, sw=1.6))
    side = Box(2.4, 0.3, 0.3, 1.8, 4, 34)
    out.append(side.draw(TIMBER_L, TIMBER, TIMBER_D, sw=1.6))
    for k in range(4):
        out.append(line(side.R(0.2 + k * 0.45, 6), side.R(0.2 + k * 0.45, 32), TIMBER_D, 0.9))
    # The ram inside, half built.
    rx, ry = P(1.2, 1.5, 4)
    out.append(f'<g transform="translate({f(rx)} {f(ry)}) scale(0.55)">{gaja_ram("frame")}</g>')
    # A crane at the back corner, then the front posts.
    out.append(_crane(P(0.2, 0.2, 4), 52, 4))
    for (gx, gy) in ((0.3, 2.6), (1.5, 2.6), (2.7, 2.6), (2.7, 1.45)):
        a, b = P(gx, gy, 4), P(gx, gy, 34)
        out.append(line(a, b, INK, 5) + line(a, b, TIMBER, 3.2))
    # Roof: a low-pitched ochre roof with a red ridge and teeth along the eaves.
    roof = Box(0.15, 0.15, 2.7, 2.7, 34, 40)
    out.append(roof.draw(OCHRE, RED, RED_D, sw=1.8))
    for face in 'LR':
        out.append(roof.teeth(face, 34, 38, 3, CREAM, sw=0.8))
    ridge = [roof.T(0.2, 1.35, 6), roof.T(2.5, 1.35, 6)]
    out.append(poly([roof.T(0.2, 0.3), roof.T(2.5, 0.3), ridge[1], ridge[0]], '#e8b04a', sw=1.4))
    out.append(poly([ridge[0], ridge[1], roof.T(2.5, 2.4), roof.T(0.2, 2.4)], OCHRE, sw=1.4))
    out.append(line(ridge[0], ridge[1], RED, 3))
    for k in range(6):
        out.append(line(roof.T(0.2 + k * 0.45, 0.3), lerp(roof.T(0.2 + k * 0.45, 0.3), roof.T(0.2 + k * 0.45, 1.35, 6), 1), OCHRE_D, 0.8))
    # Finial: a small elephant-head boss on the ridge's front end.
    fx, fy = ridge[1]
    out.append(circle((fx, fy - 4), 4.2, CONCH, sw=1.1) + circle((fx + 1.5, fy - 5), 0.9, INK, sw=0))
    out.append(path(f'M{f(fx + 3)},{f(fy - 2)} q4,3 2,8', 'none', INK, 1.4))
    # Wheels leaning on the side wall, a log pile, a crane.
    for k, (gx, gy) in enumerate(((2.85, 1.0), (2.85, 1.5))):
        wx, wy = P(gx, gy, 12)
        out.append(_wheel((wx, wy), 8, k * 20))
    for k in range(3):
        a, b = P(0.25 + k * 0.05, 2.75 - k * 0.08, 6 + k * 4), P(1.1 + k * 0.05, 2.75 - k * 0.08, 6 + k * 4)
        out.append(A.log(a, b, 3.4))
    return ''.join(out)


def asura_siege_workshop():
    """Asura siege workshop: a soot-timber yard on a basalt floor, a horned gantry, a stone-thrower
    arm in the frame, boulders piled ready and an ember brazier."""
    out = []
    out.append(Box(0.08, 0.08, 2.84, 2.84, 0, 4).draw(BASALT_T, BASALT_L, BASALT_R, sw=1.6))
    back = Box(0.3, 0.3, 2.4, 0.3, 4, 30)
    out.append(back.draw(SOOT_WOOD, SOOT_WOOD, SOOT_WOOD_D, sw=1.6))
    out.append(S.fangs(back, 'L', 26, 22, 4, BONE, sw=0.7))
    side = Box(0.3, 0.6, 0.3, 1.6, 4, 30)
    out.append(side.draw(SOOT_WOOD, SOOT_WOOD, SOOT_WOOD_D, sw=1.6))
    out.append(S.fangs(side, 'R', 26, 22, 4, BONE, sw=0.7))
    # The stone-thrower in the yard.
    tx, ty = P(1.2, 1.6, 4)
    out.append(f'<g transform="translate({f(tx)} {f(ty)}) scale(0.6)">{ashma_yantra("idle")}</g>')
    # Gantry posts with a beam and horns.
    a1, b1 = P(0.35, 2.6, 4), P(0.35, 2.6, 44)
    a2, b2 = P(2.65, 2.6, 4), P(2.65, 2.6, 44)
    for a, b in ((a1, b1), (a2, b2)):
        out.append(line(a, b, INK, 5.4) + line(a, b, SOOT_WOOD, 3.4))
    out.append(line(b1, b2, INK, 6) + line(b1, b2, MAROON, 3.8))
    for k in range(5):
        out.append(circle(lerp(b1, b2, 0.1 + k * 0.2), 1.1, EMBER, sw=0))
    for b, s in ((b1, -1), (b2, 1)):
        out.append(S.horn((b[0] + s * 2, b[1] - 1), s, 14, 4.4))
    # Boulders and a brazier.
    for k, (gx, gy, r) in enumerate(((2.3, 2.4, 5.5), (2.55, 2.2, 4.5), (2.15, 2.65, 4.2), (2.5, 2.6, 5))):
        bx, by = P(gx, gy, 4)
        out.append(boulder((bx, by - r * 0.6), r))
    out.append(S.fire_bowl(P(0.6, 2.2, 4), 0.9))
    return ''.join(out)


# ---------------------------------------------------------------- siege units

def boulder(c, r=5.0):
    x, y = c
    pts_ = [(x + math.cos(math.radians(a)) * r * (0.85 + 0.15 * ((k * 7) % 3) / 2),
             y + math.sin(math.radians(a)) * r * 0.9) for k, a in enumerate(range(0, 360, 45))]
    out = poly(pts_, '#8f8a80', sw=1.2)
    out += path(f'M{f(x - r * 0.4)},{f(y - r * 0.2)} q{f(r * 0.3)},{f(-r * 0.3)} {f(r * 0.6)},0', 'none', '#b5afa3', 1)
    return out


def gaja_ram(pose='idle'):
    """The deva siege unit: a covered ram on four wheels. A red and ochre canopy on a timber frame
    shelters the crew; a long log hangs from it on ropes, capped with a bronze elephant head.
    pose: idle, roll1, roll2 (wheels turn), strike (the ram swings forward), frame (unbuilt, for
    the workshop)."""
    out = [] if pose == 'frame' else [shadow(34)]
    spoke = {'roll1': 0, 'roll2': 22, 'strike': 11}.get(pose, 11)
    swing = 9 if pose == 'strike' else 0
    # Far wheels.
    for wx in (-20, 16):
        out.append(_wheel((wx + 3, -10), 9, spoke, rim=TIMBER_D, hub=OCHRE_D))
    # Chassis.
    out.append(poly([(-30, -16), (28, -16), (28, -11), (-30, -11)], TIMBER_D, sw=1.6))
    # Frame posts.
    for x0 in (-26, -4, 18):
        out.append(line((x0, -16), (x0 + 2, -44), INK, 4.2) + line((x0, -16), (x0 + 2, -44), TIMBER, 2.4))
    # Ram log on ropes.
    log_y = -28
    for x0 in (-14, 8):
        out.append(line((x0 + 1, -44), (x0 + swing, log_y), INK, 1.1))
    out.append(A.log((-32 + swing, log_y), (34 + swing, log_y), 4.6))
    # Bronze elephant head on the ram's tip.
    hx, hy = 38 + swing, log_y
    out.append(path(f'M{hx - 6},{hy - 7} C{hx - 2},{hy - 12} {hx + 7},{hy - 11} {hx + 9},{hy - 4} '
                    f'C{hx + 10},{hy + 2} {hx + 8},{hy + 6} {hx + 4},{hy + 7} L{hx - 6},{hy + 7} Z', BRONZE, INK, 1.6))
    out.append(path(f'M{hx + 7},{hy + 1} q5,4 3,11 q-1,2 -3,1', 'none', INK, 3.4))
    out.append(path(f'M{hx + 7},{hy + 1} q5,4 3,11 q-1,2 -3,1', 'none', BRONZE, 2))
    out.append(_tusk((hx + 5, hy + 3), (hx + 13, hy + 5), 1.4))
    out.append(circle((hx + 3, hy - 4), 1.0, INK, sw=0))
    out.append(path(f'M{hx - 4},{hy - 7} C{hx - 8},{hy - 3} {hx - 8},{hy + 3} {hx - 4},{hy + 6}', 'none', BRONZE_D, 1.4))
    if pose != 'frame':
        # Canopy: a ridged roof of red cloth with an ochre border and temple teeth.
        out.append(path('M-32,-42 L-4,-56 L24,-42 Z', RED, INK, 1.8))
        out.append(poly([(-32, -42), (24, -42), (26, -37), (-34, -37)], OCHRE, sw=1.4))
        for k in range(10):
            x0 = -34 + k * 6
            out.append(poly([(x0, -37), (x0 + 6, -37), (x0 + 3, -33.5)], RED, sw=0.6))
        for k in range(4):
            out.append(circle((-18 + k * 9, -46 + (abs(k - 1.5) * 1.5)), 1.3, GOLD, sw=0.5))
        out.append(line((-4, -56), (-4, -62), INK, 1.6))
        out.append(poly([(-4, -62), (6, -60), (-4, -57)], OCHRE, sw=0.8))
    # Near wheels.
    for wx in (-20, 16):
        out.append(_wheel((wx, -9), 9.5, spoke + 11))
    if pose == 'strike':
        sx = hx + 16
        for k in range(4):
            a = math.radians(-50 + k * 30)
            out.append(line((sx + math.cos(a) * 3, hy + math.sin(a) * 3), (sx + math.cos(a) * 9, hy + math.sin(a) * 9), INK, 1.4))
    return ''.join(out)


def ashma_yantra(pose='idle'):
    """The asura siege unit: a stone-thrower on a wheeled soot-timber frame. A long throwing arm
    on a pivot, a rope sling with a boulder, a counterweight box of rocks, horn finials and maroon
    cloth. pose: idle (arm cocked down), wind, throw (arm up, stone gone)."""
    out = [shadow(32)]
    # Far wheels.
    for wx in (-18, 14):
        out.append(_wheel((wx + 3, -9), 8, 15, rim=SOOT_WOOD_D, hub=EMBER, spokes=6))
    # Base frame.
    out.append(poly([(-28, -15), (26, -15), (26, -10), (-28, -10)], SOOT_WOOD_D, sw=1.6))
    # A-frame uprights.
    piv = (2, -40)
    for a in ((-12, -15), (16, -15)):
        out.append(line(a, piv, INK, 5) + line(a, piv, SOOT_WOOD, 3))
    out.append(S.horn((piv[0] - 3, piv[1] - 2), -1, 12, 3.8))
    out.append(S.horn((piv[0] + 3, piv[1] - 2), 1, 12, 3.8))
    # Throwing arm.
    ang = {'idle': 200, 'wind': 214, 'throw': 300}[pose]
    a = math.radians(ang)
    long_end = (piv[0] + math.cos(a) * 34, piv[1] - math.sin(a) * 34 * -1)
    long_end = (piv[0] + math.cos(a) * 34, piv[1] + math.sin(a) * 34)
    short_end = (piv[0] - math.cos(a) * 12, piv[1] - math.sin(a) * 12)
    out.append(line(short_end, long_end, INK, 5.6) + line(short_end, long_end, SOOT_WOOD, 3.6))
    out.append(line(lerp(short_end, long_end, 0.25), lerp(short_end, long_end, 0.32), MAROON, 4.2))
    # Counterweight box hanging from the short end.
    cx, cy = short_end
    out.append(line((cx, cy), (cx, cy + 7), INK, 1.4))
    out.append(Box(0, 0, 0, 0, 0, 0).draw('none', 'none', 'none', sw=0) if False else '')
    out.append(poly([(cx - 7, cy + 6), (cx + 7, cy + 6), (cx + 6, cy + 17), (cx - 6, cy + 17)], SOOT_WOOD_D, sw=1.4))
    for k in range(3):
        out.append(circle((cx - 4 + k * 4, cy + 6), 2.4, '#8f8a80', sw=0.8))
    # Sling and boulder at the long end.
    lx, ly = long_end
    if pose == 'throw':
        out.append(path(f'M{f(lx)},{f(ly)} q8,-6 14,-2', 'none', INK, 1.2))
    else:
        out.append(line((lx, ly), (lx - 4, ly + 6), INK, 1.2) + line((lx, ly), (lx + 3, ly + 6), INK, 1.2))
        out.append(boulder((lx - 0.5, ly + 9), 5))
    # Maroon cloth hung on the frame.
    out.append(poly([(-10, -22), (14, -22), (12, -15), (-8, -15)], MAROON, sw=1.2))
    for k in range(4):
        out.append(poly([(-8 + k * 5, -15), (-3 + k * 5, -15), (-5.5 + k * 5, -12)], BONE, sw=0.5))
    # Near wheels.
    for wx in (-18, 14):
        out.append(_wheel((wx, -8), 8.5, 45, rim=SOOT_WOOD, hub=EMBER, spokes=6))
    return ''.join(out)


def flying_stone(frame=0):
    """A thrown boulder with a motion trail (frame 0) and its impact puff (frame 1)."""
    if frame == 0:
        out = ''
        for k in range(3):
            out += path(f'M{-26 + k * 3},{-4 + k * 3} q10,-6 20,-5', 'none', '#a39a8a', 1.2, extra='opacity="0.8"')
        return out + boulder((0, 0), 6)
    out = ''
    for k in range(7):
        a = math.radians(k * 360 / 7)
        out += ellipse((math.cos(a) * 9, math.sin(a) * 5 - 4), 6, 4, '#d9cdb4', '#8f8a80', 1)
    for k in range(5):
        a = math.radians(-160 + k * 35)
        out += boulder((math.cos(a) * 15, math.sin(a) * 9 - 6), 2.2)
    return out


# ---------------------------------------------------------------- story panel

def airavata_panel(w=720, h=440, cid='p4a'):
    """Airavata rises: the white elephant steps up out of the milk ocean beside the churning
    mountain, trunk raised, while devas and asuras watch from both banks."""
    out, (x0, y0, iw, ih) = Y._frame(w, h, '#9fc3d6')
    out.append(f'<clipPath id="{cid}"><rect x="{x0}" y="{y0}" width="{iw}" height="{ih}"/></clipPath>')
    g = []
    # Sun and clouds in folk style.
    g.append(circle((x0 + iw - 90, y0 + 60), 28, GOLD, sw=2))
    for k in range(12):
        a = math.radians(k * 30)
        g.append(line((x0 + iw - 90 + math.cos(a) * 32, y0 + 60 + math.sin(a) * 32),
                      (x0 + iw - 90 + math.cos(a) * 42, y0 + 60 + math.sin(a) * 42), OCHRE_D, 2))
    for (cx, cy) in ((x0 + 260, y0 + 50), (x0 + 470, y0 + 90)):
        for k in range(3):
            g.append(circle((cx + k * 22, cy - (8 if k == 1 else 0)), 14, CONCH, sw=1.6))
    # Mount Mandara with Vasuki, to the left.
    mx, base_y = x0 + 140, y0 + 290
    g.append(poly([(mx - 55, base_y), (mx, y0 + 70), (mx + 55, base_y)], '#6f5634', sw=2.5))
    for k in range(5):
        yy = y0 + 100 + k * 38
        half = 55 * (yy - (y0 + 70)) / (base_y - (y0 + 70))
        g.append(line((mx - half, yy), (mx + half, yy), INK, 1.5))
    for yy in (y0 + 170, y0 + 225):
        half = 55 * (yy - (y0 + 70)) / (base_y - (y0 + 70))
        cl = [(mx - half - 6 + t * (2 * half + 12) / 20, yy + 8 * math.sin(t / 20 * math.pi)) for t in range(21)]
        g.append(A.tube(cl, [6] * 21, TEAL, band=GOLD, band_every=2, dots=CONCH))
    sea_top = y0 + 280
    g += Y._sea(x0, iw, sea_top, 4)
    # Foam ring and lotuses where the elephant rises.
    ex = x0 + 400
    g.append(ellipse((ex, sea_top + 30), 120, 18, CONCH, '#7f97ad', 1.6))
    for k in range(9):
        a = math.radians(k * 40)
        g.append(circle((ex + math.cos(a) * 110, sea_top + 30 + math.sin(a) * 15), 5, CONCH, '#7f97ad', 1.2))
    g.append(f'<g transform="translate({ex} {sea_top + 36}) scale(2.3)">{airavata("trumpet")}</g>')
    # Milk splashing around the legs.
    for k in range(7):
        xx = ex - 90 + k * 30
        g.append(path(f'M{xx},{sea_top + 40} q6,-14 12,0', CONCH, INK, 1.4))
    # Banks with both sides watching, arms down, calm.
    bank_y = y0 + 330
    g.append(poly([(x0 - 5, bank_y - 18), (x0 + 140, bank_y - 18), (x0 + 165, ih + y0 + 5), (x0 - 5, ih + y0 + 5)], SAND, sw=2.5))
    g.append(poly([(x0 + iw + 5, bank_y - 18), (x0 + iw - 150, bank_y - 18), (x0 + iw - 175, ih + y0 + 5), (x0 + iw + 5, ih + y0 + 5)], SAND, sw=2.5))
    for i in range(3):
        g.append(f'<g transform="translate({x0 + 40 + i * 36} {bank_y + 4}) scale(0.95)">{C.guardian("idle")}</g>')
    for i in range(3):
        g.append(f'<g transform="translate({x0 + iw - 40 - i * 36} {bank_y + 4}) scale(-0.95 0.95)">{C.danava("idle")}</g>')
    out.append(f'<g clip-path="url(#{cid})">{"".join(g)}</g>')
    return f'<svg viewBox="0 0 {w} {h}" width="{w}" height="{h}" xmlns="http://www.w3.org/2000/svg">{"".join(out)}</svg>'


def stockade_panel(w=720, h=440, cid='p4s'):
    """Airavata waits: the white elephant on the warded shore altar, fenced in by the asuras'
    stockade of black stakes with one gate, the milk ocean behind."""
    out, (x0, y0, iw, ih) = Y._frame(w, h, '#9fc3d6')
    out.append(f'<clipPath id="{cid}"><rect x="{x0}" y="{y0}" width="{iw}" height="{ih}"/></clipPath>')
    g = Y._sea(x0, iw, y0 + 40, 3)
    # The shore: an iso patch of sand 8 tiles square, the stockade one tile in from its edge.
    scene = [A.ground(8, 8, pad=0.6)]
    ring = []
    for tx in range(1, 7):
        for ty in range(1, 7):
            if tx not in (1, 6) and ty not in (1, 6):
                continue
            if (tx, ty) == (4, 6):
                run = 'gate'
            elif tx in (1, 6) and ty in (1, 6):
                run = 'c'
            elif ty in (1, 6):
                run = 'x'
            else:
                run = 'y'
            ring.append((tx, ty, run))
    back = [c for c in ring if c[0] == 1 or c[1] == 1]
    front = [c for c in ring if c not in back]
    scene.append(segs(stockade_segment, back))
    ax, ay = A.P(3, 3, 0)
    scene.append(f'<g transform="translate({f(ax)} {f(ay)})">{A.altar("warded")}</g>')
    ex, ey = A.P(4, 4, 0)
    scene.append(f'<g transform="translate({f(ex)} {f(ey - 18)}) scale(0.9)">{airavata("trumpet")}</g>')
    scene.append(segs(stockade_segment, front))
    # Two asura guards inside, by the altar.
    for gx, gy in ((2.3, 4.6), (5.0, 2.4)):
        px, py = A.P(gx, gy, 0)
        scene.append(f'<g transform="translate({f(px)} {f(py)}) scale(0.8)">{C.danava("idle")}</g>')
    cx = x0 + iw / 2
    g.append(f'<g transform="translate({f(cx)} {f(y0 + 120)}) scale(1.25)">{"".join(scene)}</g>')
    out.append(f'<g clip-path="url(#{cid})">{"".join(g)}</g>')
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}">'
            + ''.join(out) + '</svg>')


def char_svg(body, top, width=110, scale=2.0, ground_=True, left=55):
    pre = poly([(-40, 0), (0, -20), (40, 0), (0, 20)], SAND, stroke='#d8bc84', sw=1) if ground_ else ''
    return svg(pre + body, (-left, -top, width, top + 22), scale=scale)


def segs(fn, cells):
    return ''.join(fn(x, y, r) for x, y, r in sorted(cells, key=lambda c: c[0] + c[1]))


if __name__ == '__main__':
    import cairosvg
    out = sys.argv[1] if len(sys.argv) > 1 else '/tmp/ch4'
    os.makedirs(out, exist_ok=True)
    tests = {
        'airavata': char_svg(airavata('idle'), 110, 140, 3, left=60),
        'airavata-trumpet': char_svg(airavata('trumpet'), 120, 140, 3, left=60),
        'ram': char_svg(gaja_ram('idle'), 70, 110, 3),
        'ram-strike': char_svg(gaja_ram('strike'), 70, 140, 3),
        'yantra': char_svg(ashma_yantra('idle'), 80, 110, 3),
        'yantra-throw': char_svg(ashma_yantra('throw'), 90, 110, 3),
        'workshop': svg(ground(3, 3) + siege_workshop(), vb_for(3, 3, 80), 2.5),
        'workshop-asura': svg(ground(3, 3) + asura_siege_workshop(), vb_for(3, 3, 80), 2.5),
        'stockade': svg(ground(4, 2) + segs(stockade_segment, [(0, 0, 'x'), (1, 0, 'gate'), (2, 0, 'x'), (3, 0, 'c'), (3, 1, 'y')]), vb_for(4, 2, 60), 2.5),
        'walls': svg(ground(6, 2) + segs(blessed_wall, [(0, 0, 'x'), (1, 0, 'x'), (2, 0, 'c'), (2, 1, 'y')])
                     + wall_rubble(4, 0) + wall_rubble(5, 0, True) + stockade_rubble(4, 1), vb_for(6, 2, 50), 2.5),
        'panel': airavata_panel(),
    }
    for k, s in tests.items():
        cairosvg.svg2png(bytestring=s.encode(), write_to=os.path.join(out, k + '.png'), background_color='#f8efdc')
    print('ok', out)
