"""Gond drawings of the deva camp's chapter-one buildings and its builders."""
import math

from gond.base import (BARK, BARK_D, BLOOD, CREAM, EARTH, EARTH_D, INK, LEAF, LEAF_D, NIGHT, NIGHT_D, NIGHT_L, PLUM,
                       PLUM_D, TURQ, VERM, VERM_D, WALL, WALL_S, YARD, YEL, YEL_D, P, blob, box, circle, dot, ellipse,
                       figure, foot_mat, leaf, lerp, limbs, line, medallion, path, pat, pennant, pline, poly, roof,
                       shadow, shape, sun, tree, tri_band, up)


def sabha(flag=0):
    """The Sabha (4 x 4): a tall whitewashed hall on a yellow plinth under a fish-scale tiled roof,
    turquoise pillars on its front, a sun painted on its side and the Gond tree of life, with a
    bird, in its yard. flag 0 to 2: the pennant's flutter frames."""
    out = [foot_mat(4, 4)]
    out.append(box(0.35, 0.35, 3.65, 3.65, 8, top='#efe2b0', left=YEL, right=YEL_D, band=False))
    out.append(tri_band(up(P(0.35, 3.65), 8), up(P(3.65, 3.65), 8), 2.8, VERM))
    out.append(tri_band(up(P(3.65, 3.65), 8), up(P(3.65, 0.35), 8), 2.8, VERM))
    out.append(tree(up(P(0.85, 3.2), 8), 56, 27, bird=True))
    out.append(box(1.1, 0.7, 3.1, 2.7, 46, door=0.62))
    for t in (0.12, 0.34, 0.86):
        p = lerp(P(1.1, 2.7), P(3.1, 2.7), t)
        out.append(shape([(p[0] - 2.4, p[1] + 0.8), (p[0] + 2.4, p[1] - 0.4), (p[0] + 2.4, p[1] - 44.4), (p[0] - 2.4, p[1] - 43.2)],
                         TURQ, 'zig', CREAM, sw=1))
    r, apex = roof(1.1, 0.7, 3.1, 2.7, 46, 56)
    out.append(r)
    out.append(pennant(apex, 30, flag))
    out.append(sun(up(lerp(P(3.1, 0.7), P(3.1, 2.7), 0.5), 30)))
    return ''.join(out)


def sprout(p, stage, crop=YEL):
    """One crop plant: a seed, a sprout, a leafy stalk, then a stalk heavy with grain."""
    if stage == 0:
        return dot(p, 1.0, EARTH_D)
    h = 4 + stage * 3
    out = line(p, (p[0], p[1] - h), LEAF_D, 1.2)
    if stage >= 2:
        col = crop if stage >= 3 else LEAF
        for k in range(3):
            q = (p[0], p[1] - h + k * 2.2)
            out += ellipse((q[0] - 1.6, q[1]), 1.5, 0.9, col, INK, 0.4) + ellipse((q[0] + 1.6, q[1]), 1.5, 0.9, col, INK, 0.4)
    else:
        out += leaf(p, (p[0] - 3, p[1] - h * 0.8), 1.2, LEAF, veins=False) + leaf(p, (p[0] + 3, p[1] - h * 0.8), 1.2, LEAF, veins=False)
    return out


def fields(stage=3, crop=YEL):
    """Fields (2 x 2): ploughed earth drawn in fine lines, with crops at growth stage 0 to 3."""
    c = [P(0.08, 0.08), P(1.92, 0.08), P(1.92, 1.92), P(0.08, 1.92)]
    out = [shape(c, EARTH, 'lines', EARTH_D, sw=1.2)]
    for i in range(1, 5):
        out.append(line(P(0.08, i * 0.38), P(1.92, i * 0.38), EARTH_D, 1.2))
    plants = sorted((P(0.25 + i * 0.3, 0.2 + j * 0.38) for j in range(5) for i in range(6)), key=lambda q: q[1])
    for p in plants:
        out.append(sprout(p, stage, crop))
    return ''.join(out)


def log_end(c, r=3.6):
    return circle(c, r, '#e0a86a', INK, 1) + circle(c, r * 0.62, 'none', BARK, 0.7) + circle(c, r * 0.3, 'none', BARK, 0.7)


def log_pile(at=(0.8, 1.4), fill=BARK, end=None):
    """Three logs, their cut ends showing growth rings."""
    out = []
    for k, (dx, dy) in enumerate(((0, 0), (0.35, -0.15), (0.18, -0.35))):
        gx, gy = at[0] + dx, at[1] + dy
        a, b = up(P(gx, gy), 6 + k * 2), up(P(gx + 0.6, gy - 0.3), 6 + k * 2)
        out.append(line(a, b, INK, 8.4) + line(a, b, fill, 6.4) + line(a, b, BARK_D, 0.7))
        out.append(log_end(b) if end is None else circle(b, 3.6, end, INK, 1))
    return ''.join(out)


def timber_yard():
    """Timber yard (2 x 2): two Gond trees and a pile of logs."""
    return foot_mat(2, 2) + tree(P(0.5, 0.5), 34, 17) + tree(P(1.5, 0.45), 28, 14) + log_pile()


def crossed_spears(at, head=YEL):
    out = []
    for a, b in (((at[0] - 6, at[1]), (at[0] + 8, at[1] - 26)), ((at[0] + 8, at[1]), (at[0] - 6, at[1] - 26))):
        out.append(line(a, b, INK, 1.8))
        out.append(poly([b, (b[0] - 2.4, b[1] + 6), (b[0] + 2.4, b[1] + 6)], head, INK, 0.7))
    return ''.join(out)


def barracks(pennant_frame=0):
    """Barracks (3 x 3): a long hall with a ridged tiled roof, a fish medallion on its side,
    spears by the door and a pennant."""
    out = [foot_mat(3, 3)]
    out.append(box(0.4, 0.5, 2.6, 2.4, 28, door=0.4, band_color=TURQ, band_kind='zig', band_mark=CREAM))
    out.append(medallion(up(lerp(P(2.6, 0.5), P(2.6, 2.4), 0.5), 19)))
    r, apex = roof(0.4, 0.5, 2.6, 2.4, 28, 26, ridge=0.5)
    out.append(r + pennant(apex, 26, pennant_frame))
    out.append(crossed_spears(P(0.9, 2.55)))
    return ''.join(out)


WALL_H = 14


def wall_box(run):
    return {'x': (0, 0.3, 1, 0.7), 'y': (0.3, 0, 0.7, 1)}.get(run, (0.25, 0.25, 0.75, 0.75))


def wall_segment(run='x', body=YEL, side=YEL_D, top=None, h=WALL_H, cap=VERM, mark=VERM):
    """A mud wall, one tile: a low dotted block along its run (or a post at a corner) with a row
    of triangles along its top edge."""
    x0, y0, x1, y1 = wall_box(run)
    a, b, c, d = P(x0, y0), P(x1, y0), P(x1, y1), P(x0, y1)
    out = [shape([d, c, up(c, h), up(d, h)], body, 'dots', mark, sw=1.2),
           shape([c, b, up(b, h), up(c, h)], side, 'dots', mark, sw=1.2),
           poly([up(a, h), up(b, h), up(c, h), up(d, h)], top or side, INK, 1.2)]
    out.append(tri_band(up(d, h), up(c, h), 3, cap, 3 if run != 'c' else 2))
    out.append(tri_band(up(c, h), up(b, h), 3, cap, 2))
    return ''.join(out)


def polar_e(c, deg, rx, ry):
    a = math.radians(deg)
    return (c[0] + rx * math.cos(a), c[1] + ry * math.sin(a))


def serpent_coils(base, phase=None, body=LEAF, mark=YEL, turns=3, z0=10, step=11):
    """Vasuki wound round the churning post: thick green coils with an ink edge and a row of
    yellow beads. phase (None at rest) makes the coils swell as the rope is pulled."""
    wob = 0 if phase is None else math.sin(phase) * 3
    out = []
    for k in range(turns):
        c = up(base, z0 + k * step)
        rx = 12 + (wob if k % 2 else -wob * 0.5)
        out.append(ellipse(c, rx, 4.8, 'none', INK, 5.2) + ellipse(c, rx, 4.8, 'none', body, 3.4))
        out.append(ellipse(c, rx, 4.8, 'none', mark, 1.3, 'stroke-dasharray="0 3.2" stroke-linecap="round"'))
    return out, wob


# Where the game writes the live worker count on the rope post, relative to the sprite's anchor
# (camp_art.rope_plaque_centre); the slot dots go 21 px below it.
PLAQUE = (0.0, -59.92)


def rope_post(phase=None, asura=False):
    """The rope post (3 x 2): a deck with the churning post, Vasuki wound round it and his
    banded body lying along the deck. A cream disc on the post holds the live worker count and
    a board below it the slot dots, at the same spot as on the Pattachitra post. phase: None at
    rest, else a pull frame. The asura post shows the serpent's head, which the asuras held."""
    deck, deck_l, plank = (PLUM, PLUM_D, NIGHT_D) if asura else (YEL, YEL_D, YEL_D)
    out = [box(0.06, 0.06, 2.88, 1.88, 6, top=NIGHT_L if asura else '#efe2b0', left=deck, right=deck_l, band=False)]
    for k in range(1, 7):
        out.append(line(up(P(0.06 + k * 0.4, 0.06), 6), up(P(0.06 + k * 0.4, 1.88), 6), plank, 1))
    base = up(P(0.5, 0.5), 6)
    wob = 0 if phase is None else math.sin(phase) * 3
    body = [up(P(0.5, 0.5), 9), up(P(1.3, 0.9), 8 + wob * 0.4), up(P(2.0, 0.7), 8 - wob * 0.4),
            up(P(2.6, 1.3), 8 + wob * 0.6), up(P(2.4, 1.75), 7)]
    out.append(pline(body, INK, 10) + pline(body, LEAF, 7.4))
    out.append(pline(body, LEAF_D, 7.4, extra='stroke-dasharray="1.4 4"'))
    out.append(pline(body, YEL, 1.4, extra='stroke-dasharray="0 3.2"'))
    top = (0.0, PLAQUE[1] - 22)
    post = BARK if not asura else NIGHT
    out.append(line(base, top, INK, 7.4) + line(base, top, post, 5.4) + line(base, top, BARK_D if not asura else NIGHT_L, 0.8))
    out.append(poly([top, (top[0] - 7, top[1] + 8), (top[0] + 7, top[1] + 8)], BLOOD if asura else YEL, INK, 1.1))
    coils, _ = serpent_coils(base, phase)
    out += coils
    # The count disc, kept plain so the game's number reads on it; the slot dots go below it.
    out.append(circle(PLAQUE, 14.5, TURQ if not asura else BLOOD, INK, 1.2) + circle(PLAQUE, 12, CREAM, INK, 1.2))
    if asura:
        hd = up(P(2.4, 1.75), 10)
        hood = (hd[0] + 8, hd[1] - 6 - wob)
        out.append(shape([(hood[0] - 6, hood[1] + 6), (hood[0] - 6, hood[1] - 3), (hood[0], hood[1] - 9), (hood[0] + 6, hood[1] - 3),
                          (hood[0] + 6, hood[1] + 6)], LEAF, 'scale', LEAF_D, YEL, 1, 1.8, 0.6, smooth=True))
        out.append(dot((hood[0] - 1.8, hood[1] - 2), 1, BLOOD) + dot((hood[0] + 1.8, hood[1] - 2), 1, BLOOD))
    else:
        tail = body[-1]
        d = f'M{tail[0]:.1f},{tail[1]:.1f} q-8,{4 + wob:.1f} -14,{-2 - wob:.1f}'
        out.append(path(d, 'none', INK, 4.6) + path(d, 'none', LEAF, 3))
    return ''.join(out)


def lotus(c, open_=1.0):
    """A Gond lotus: five pointed petals in magenta and pink, dotted."""
    out = []
    for k, a in enumerate((-60, -30, 0, 30, 60)):
        tip = (c[0] + math.sin(math.radians(a)) * 8 * open_, c[1] - math.cos(math.radians(a)) * 9)
        col = '#c4306f' if k % 2 else '#f08cb4'
        out.append(path(f'M{c[0]:.1f},{c[1]:.1f} Q{(c[0] + tip[0]) / 2 - 3:.1f},{(c[1] + tip[1]) / 2:.1f} {tip[0]:.1f},{tip[1]:.1f} '
                        f'Q{(c[0] + tip[0]) / 2 + 3:.1f},{(c[1] + tip[1]) / 2:.1f} {c[0]:.1f},{c[1]:.1f} Z', col, INK, 1))
        out.append(dot(lerp(c, tip, 0.55), 0.7, CREAM))
    return ''.join(out)


def altar(state='warded'):
    """The shore altar (2 x 2) where a treasure rests: a stepped dotted plinth with a lotus, inside
    a beaded ward ring while it holds, the ring broken once a raid gets through."""
    out = [box(0.15, 0.15, 1.85, 1.85, 8, top='#efe2b0', left=YEL, right=YEL_D, band=False)]
    out.append(box(0.45, 0.45, 1.55, 1.55, 8, z0=8, top=WALL, left=TURQ, right='#0f8a83', band=False))
    c = up(P(1, 1), 16)
    ring = 'stroke-dasharray="0 4" stroke-linecap="round"'
    if state == 'warded':
        out.append(path(f'M{c[0] - 34:.1f},{c[1]:.1f} A34,17 0 0 1 {c[0] + 34:.1f},{c[1]:.1f}', 'none', TURQ, 3, ring))
        out.append(lotus((c[0], c[1] - 1)))
        out.append(path(f'M{c[0] - 34:.1f},{c[1]:.1f} A34,17 0 0 0 {c[0] + 34:.1f},{c[1]:.1f}', 'none', TURQ, 3.2, ring))
        for dx, dy in ((-14, -22), (12, -27), (1, -34)):
            out.append(circle((c[0] + dx, c[1] + dy), 1.6, YEL, INK, 0.6))
    else:
        out.append(lotus((c[0], c[1] - 1), 1.25))
        for a0, a1 in ((190, 230), (250, 285), (305, 340)):
            p1 = (c[0] + math.cos(math.radians(a0)) * 34, c[1] + math.sin(math.radians(a0)) * 17)
            p2 = (c[0] + math.cos(math.radians(a1)) * 34, c[1] + math.sin(math.radians(a1)) * 17)
            out.append(path(f'M{p1[0]:.1f},{p1[1]:.1f} A34,17 0 0 1 {p2[0]:.1f},{p2[1]:.1f}', 'none', TURQ, 3))
        out.append(path(f'M{c[0] - 12:.1f},{c[1] - 24:.1f} l4,4 l-3,3 l5,5', 'none', BLOOD, 1.8))
    return ''.join(out)


def scaffold(w=2, h=2):
    """Building work on any footprint: bamboo poles tied at three heights with red knots."""
    out = [foot_mat(w, h, '#e3d8a8')]
    pole = '#c79a4b'
    for gx, gy in ((0.3, 0.3), (w - 0.3, 0.3), (w - 0.3, h - 0.3), (0.3, h - 0.3)):
        out.append(line(P(gx, gy), up(P(gx, gy), 34), INK, 3) + line(P(gx, gy), up(P(gx, gy), 34), pole, 1.8))
    for z in (12, 24, 34):
        pl = [up(P(0.3, h - 0.3), z), up(P(w - 0.3, h - 0.3), z), up(P(w - 0.3, 0.3), z)]
        out.append(pline(pl, INK, 2.4) + pline(pl, pole, 1.2))
    out.append(line(P(0.3, h - 0.3), up(P(w - 0.3, h - 0.3), 34), INK, 2.2) + line(P(0.3, h - 0.3), up(P(w - 0.3, h - 0.3), 34), pole, 1))
    for z in (12, 24, 34):
        out.append(circle(up(P(w - 0.3, h - 0.3), z), 1.6, VERM, INK, 0.6))
    return ''.join(out)


# Builders stand a little smaller than fighters, as in the Pattachitra set.
BUILDER_S = 1.12


def builder(pose='raise', second=False):
    """A deva builder in a green tunic with a mallet over a stone block. The second builder, who
    joins in chapter two, wears a turquoise tunic and a red headcloth so the two read apart.
    Poses: raise, swing, strike, follow."""
    sh = -38
    arm = {
        'raise': ((8, sh + 1), (14, sh - 4), (12, sh - 14)),
        'swing': ((8, sh + 1), (16, sh - 2), (20, sh - 6)),
        'strike': ((8, sh + 1), (15, sh + 6), (20, sh + 12)),
        'follow': ((8, sh + 1), (13, sh + 9), (16, sh + 15)),
    }[pose]
    body, (_, hf) = figure('idle', CREAM, TURQ if second else LEAF, s=BUILDER_S,
                           arms=[((-8, sh + 1), (-12, sh + 9), (-11, sh + 17)), arm])
    ang = {'raise': -100, 'swing': -40, 'strike': 40, 'follow': 75}[pose]
    head = (hf[0] + 10 * math.cos(math.radians(ang)), hf[1] + 10 * math.sin(math.radians(ang)))
    mallet = line(hf, head, INK, 1.8) + circle(head, 3.8, BARK, INK, 1.1)
    stone = shape([(16, -2), (30, -6), (34, 0), (20, 4)], '#b9ad92', 'dots', '#8c806a', sw=1)
    out = [shadow(10), stone, body, mallet]
    if second:
        ht = (0.4 * BUILDER_S, (-40 - 10.4) * BUILDER_S)
        out.append(path(f'M{ht[0] - 6:.1f},{ht[1] + 5:.1f} q6,-4 12,0', 'none', INK, 3.4)
                   + path(f'M{ht[0] - 6:.1f},{ht[1] + 5:.1f} q6,-4 12,0', 'none', VERM, 2))
    if pose == 'strike':
        out.append(''.join(line((24 + dx, -2 + dy), (26 + dx * 1.6, -4 + dy * 1.6), VERM, 1.2)
                           for dx, dy in ((2, -4), (5, -1), (4, 3))))
    return ''.join(out)
