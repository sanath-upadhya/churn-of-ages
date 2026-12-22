"""Comic book drawings of the deva camp's chapter-one buildings and its builders: sandstone halls
with black round arches, red bands, square battlements and glossy gold domes, shaded with
halftone dots on the side away from the light."""
import math

from comic.base import (BARK, BARK_D, BLOOD, BONE, COPPER, CREAM, EMBER, GOLD, GOLD_D, GREEN, GREEN_D, GREEN_L, INK, IVORY,
                         IVORY_D, IVORY_S, LEAF, LEAF_D, MAROON, MAROON_D, MAROON_L, NIGHT, NIGHT_D, NIGHT_L, PLUM, PLUM_D,
                         SOOT, STONE, WOOD, WOOD_D, AUB, AUB_D, AUB_L, Face, P, box, circle, dot, ellipse, face_band, flag,
                         foot_mat, gold_dot, gold_line, gold_poly, group, kiosk, lerp, limb, line, merlons, onion_dome, path,
                         person, pline, poly, roof, shadow, tree, up)


def sabha(flag_frame=0):
    """The Sabha (4 x 4): an sandstone palace hall on a stone plinth, with a round arcade, a big
    arched door, corner turrets and a gold round dome flying a red flag. flag_frame 0 to 2:
    the flag's flutter frames."""
    out = [foot_mat(4, 4)]
    out.append(box(0.3, 0.3, 3.7, 3.7, 8, top=IVORY_S, left=STONE, right=IVORY_D, band=False))
    for face in (Face(0.3, 0.3, 3.7, 3.7, 'L'), Face(0.3, 0.3, 3.7, 3.7, 'R')):
        out.append(face_band(face, 2, 6, MAROON))
    out.append(box(0.75, 0.75, 3.25, 3.25, 36, z0=8, door=0.5))
    out.append(merlons(P(0.75, 3.25, 44), P(3.25, 3.25, 44), 7) + merlons(P(3.25, 3.25, 44), P(3.25, 0.75, 44), 7))
    out.append(box(1.55, 1.55, 2.45, 2.45, 10, z0=44, top=IVORY_S, band=False))
    c = P(2.0, 2.0, 54)
    d, tip = onion_dome((c[0], c[1] + 2), 17, 34)
    out.append(d)
    out.append(flag(tip, 18, 1, 'deva', flag_frame))
    for corner in (P(0.85, 3.15, 44), P(3.15, 3.15, 44), P(3.15, 0.85, 44)):
        out.append(kiosk(corner, 0.9))
    return ''.join(out)


def sprout(p, stage, crop=GOLD):
    """One clump of paddy: three green blades, gold grain heads once ripe (stage 3)."""
    h = 3 + stage * 2.6
    out = [path(f'M{p[0] - 2:.1f},{p[1]:.1f} Q{p[0] - 1:.1f},{p[1] - h * 0.6:.1f} {p[0] - 2.4:.1f},{p[1] - h:.1f} '
                f'M{p[0]:.1f},{p[1]:.1f} L{p[0]:.1f},{p[1] - h * 1.05:.1f} M{p[0] + 2:.1f},{p[1]:.1f} '
                f'Q{p[0] + 1:.1f},{p[1] - h * 0.6:.1f} {p[0] + 2.4:.1f},{p[1] - h:.1f}', 'none', GREEN_D, 1.2)]
    if stage >= 3:
        out.append(circle((p[0], p[1] - h * 1.05 - 0.6), 1.3, crop, GOLD_D, 0.7))
    return ''.join(out)


def fields(stage=3, crop=GOLD):
    """A paddy field (2 x 2): green rows on soft earth, growing through stages 0 to 3."""
    out = [poly([P(0.08, 0.08), P(1.92, 0.08), P(1.92, 1.92), P(0.08, 1.92)], '#36a548', INK, 1.2)]
    for i in range(1, 5):
        out.append(line(P(0.08, i * 0.38), P(1.92, i * 0.38), '#1f7232', 1.0))
    rows = [P(0.25 + i * 0.3, 0.2 + j * 0.38) for j in range(5) for i in range(6)]
    for p in sorted(rows, key=lambda q: q[1]):
        out.append(sprout(p, stage, crop))
    return ''.join(out)


def log_end(c, r=3.6, end='#f0c58a'):
    return circle(c, r, end, INK, 1.1) + circle(c, r * 0.5, 'none', WOOD, 0.7)


def log_pile(at=(0.8, 1.4), fill=WOOD, end=None):
    """Three stacked logs."""
    out = []
    gx, gy = at
    for k, (dx, dy) in enumerate(((0, 0), (0.35, -0.15), (0.18, -0.35))):
        a, b = up(P(gx + dx, gy + dy), 6 + k * 2), up(P(gx + dx + 0.6, gy + dy - 0.3), 6 + k * 2)
        out.append(line(a, b, INK, 8.4) + line(a, b, fill, 6.2))
        out.append(log_end(b, end=end or '#f0c58a'))
    return ''.join(out)


def timber_yard():
    """The timber yard (2 x 2): two round-crowned trees and a pile of logs with a gold axe."""
    out = [foot_mat(2, 2, '#e1c896')]
    out.append(tree(P(0.5, 0.5), 26, 16))
    out.append(tree(P(1.5, 0.45), 20, 13))
    out.append(log_pile())
    axe = up(P(0.7, 1.55), 4)
    out.append(line(axe, (axe[0] + 3, axe[1] - 10), INK, 2.6) + line(axe, (axe[0] + 3, axe[1] - 10), WOOD, 1.3))
    out.append(gold_poly([(axe[0] + 2, axe[1] - 12), (axe[0] + 8, axe[1] - 10), (axe[0] + 4, axe[1] - 6)]))
    return ''.join(out)


def crossed_spears(at, head=GOLD):
    out = []
    for a, b in (((at[0] - 6, at[1]), (at[0] + 8, at[1] - 26)), ((at[0] + 8, at[1]), (at[0] - 6, at[1] - 26))):
        out.append(line(a, b, INK, 2.6) + line(a, b, WOOD, 1.2) + circle(b, 1.6, head, GOLD_D, 0.7))
    return ''.join(out)


def barracks(pennant_frame=0):
    """The barracks (3 x 3): an sandstone hall with an arcade, a parapet, a green-domed turret on the
    roof, a red flag and crossed spears by the door."""
    out = [foot_mat(3, 3)]
    out.append(box(0.4, 0.5, 2.6, 2.4, 28))
    out.append(merlons(P(0.4, 2.4, 28), P(2.6, 2.4, 28), 6) + merlons(P(2.6, 2.4, 28), P(2.6, 0.5, 28), 6))
    out.append(kiosk(P(1.5, 1.45, 28), 1.25))
    out.append(flag(P(2.5, 0.6, 28), 24, 1, 'deva', pennant_frame))
    out.append(crossed_spears(P(0.9, 2.65)))
    return ''.join(out)


WALL_H = 14


def wall_box(run):
    return {'x': (0, 0.3, 1, 0.7), 'y': (0.3, 0, 0.7, 1)}.get(run, (0.25, 0.25, 0.75, 0.75))


def wall_segment(run='x', body=STONE, side=IVORY_D, top=None, h=WALL_H, cap=MAROON, mark=MAROON):
    """A palace wall, one tile: a low stone block along its run (or a post at a corner) with a
    red band and pointed merlons along its top. A dark body draws the asura wall, with bone
    spikes in place of merlons."""
    x0, y0, x1, y1 = wall_box(run)
    dark = body in (NIGHT, NIGHT_D, PLUM, PLUM_D, AUB, AUB_D)
    out = [box(x0, y0, x1, y1, h, top=top or side, left=body, right=side, band=False)]
    for face in (Face(x0, y0, x1, y1, 'L'), Face(x0, y0, x1, y1, 'R')):
        out.append(face_band(face, h - 5, h - 2, SOOT if dark else cap, 'asura' if dark else 'deva'))
    if not dark:
        front = (P(x0, y1, h), P(x1, y1, h)) if run != 'y' else (P(x1, y1, h), P(x1, y0, h))
        out.append(merlons(front[0], front[1], 1 if run == 'c' else 2))
    return ''.join(out)


def polar_e(c, deg, rx, ry):
    a = math.radians(deg)
    return (c[0] + rx * math.cos(a), c[1] + ry * math.sin(a))


def serpent_coils(base, phase=None, body=GREEN_L, mark=GOLD, turns=3, z0=10, step=11):
    """Vasuki wound round the churning post: thick green coils with a gold line. phase (None at
    rest) makes the coils swell as the rope is pulled."""
    wob = 0 if phase is None else math.sin(phase) * 3
    out = []
    for k in range(turns):
        c = up(base, z0 + k * step)
        rx = 12 + (wob if k % 2 else -wob * 0.5)
        out.append(ellipse(c, rx, 4.8, 'none', INK, 5.4) + ellipse(c, rx, 4.8, 'none', body, 3.6))
        out.append(path(f'M{c[0] - rx:.1f},{c[1]:.1f} A{rx:.1f},4.8 0 0 0 {c[0] + rx:.1f},{c[1]:.1f}', 'none', mark, 1.0))
    return out, wob


# Where the game writes the live worker count on the rope post, relative to the sprite's anchor
# (camp_art.rope_plaque_centre); the slot dots go 21 px below it.
PLAQUE = (0.0, -59.92)


def rope_post(phase=None, asura=False):
    """The rope post (3 x 2): a stone deck with the gold-banded churning post, Vasuki wound round
    it and his green body lying along the deck. An sandstone disc ringed in gold on the post holds the
    live worker count, at the same spot as on the Pattachitra post. phase: None at rest, else a
    pull frame. The asura post is purple and dark iron and shows the serpent's head."""
    deck, deck_l, plank = (AUB, AUB_D, AUB_D) if asura else (STONE, IVORY_D, IVORY_D)
    out = [box(0.06, 0.06, 2.88, 1.88, 6, top=AUB_L if asura else IVORY_S, left=deck, right=deck_l, band=False)]
    for k in range(1, 7):
        out.append(line(up(P(0.06 + k * 0.4, 0.06), 6), up(P(0.06 + k * 0.4, 1.88), 6), plank, 1))
    base = up(P(0.5, 0.5), 6)
    wob = 0 if phase is None else math.sin(phase) * 3
    body = [up(P(0.5, 0.5), 9), up(P(1.3, 0.9), 8 + wob * 0.4), up(P(2.0, 0.7), 8 - wob * 0.4),
            up(P(2.6, 1.3), 8 + wob * 0.6), up(P(2.4, 1.75), 7)]
    out.append(pline(body, INK, 10) + pline(body, GREEN_L, 7.6) + pline(body, GOLD, 1.2))
    top = (0.0, PLAQUE[1] - 17)
    post, band = (AUB, COPPER) if asura else (IVORY, GOLD)
    out.append(line(base, top, INK, 7.6) + line(base, top, post, 5.4))
    for z in (0.25, 0.55, 0.85):
        p = lerp(base, top, z)
        out.append(line((p[0] - 3, p[1]), (p[0] + 3, p[1]), INK, 3.6) + line((p[0] - 3, p[1]), (p[0] + 3, p[1]), band, 2.2))
    d, _ = onion_dome(top, 5, 7, 'asura' if asura else 'deva', finial=False)
    out.append(d)
    coils, _ = serpent_coils(base, phase)
    out += coils
    # The count disc, kept plain so the game's number reads on it; the slot dots go below it.
    out.append(circle(PLAQUE, 14.5, COPPER if asura else GOLD, INK, 1.3) + circle(PLAQUE, 12, CREAM, INK, 1.2))
    if asura:
        hd = up(P(2.4, 1.75), 10)
        hood = (hd[0] + 8, hd[1] - 6 - wob)
        out.append(path(f'M{hood[0] - 6:.1f},{hood[1] + 6:.1f} C{hood[0] - 8:.1f},{hood[1] - 2:.1f} {hood[0] - 4:.1f},{hood[1] - 10:.1f} '
                        f'{hood[0]:.1f},{hood[1] - 9:.1f} C{hood[0] + 4:.1f},{hood[1] - 10:.1f} {hood[0] + 8:.1f},{hood[1] - 2:.1f} '
                        f'{hood[0] + 6:.1f},{hood[1] + 6:.1f} Z', GREEN_L, INK, 1.2))
        out.append(gold_dot((hood[0], hood[1] - 4), 1.4, COPPER))
        out.append(dot((hood[0] - 2, hood[1] - 1), 1, EMBER) + dot((hood[0] + 2, hood[1] - 1), 1, EMBER))
    else:
        tail = body[-1]
        dd = f'M{tail[0]:.1f},{tail[1]:.1f} q-8,{4 + wob:.1f} -14,{-2 - wob:.1f}'
        out.append(path(dd, 'none', INK, 4.8) + path(dd, 'none', GREEN_L, 3.2))
    return ''.join(out)


def lotus(c, open_=1.0):
    """A pink lotus with gold-edged petals."""
    out = []
    for k, a in enumerate((-60, -30, 0, 30, 60)):
        tip = (c[0] + math.sin(math.radians(a)) * 8 * open_, c[1] - math.cos(math.radians(a)) * 9)
        col = '#d97f8a' if k % 2 else '#f2b8bd'
        out.append(path(f'M{c[0]:.1f},{c[1]:.1f} Q{(c[0] + tip[0]) / 2 - 3:.1f},{(c[1] + tip[1]) / 2:.1f} {tip[0]:.1f},{tip[1]:.1f} '
                        f'Q{(c[0] + tip[0]) / 2 + 3:.1f},{(c[1] + tip[1]) / 2:.1f} {c[0]:.1f},{c[1]:.1f} Z', col, INK, 1))
    out.append(circle((c[0], c[1] - 3), 1.8, GOLD, GOLD_D, 0.7))
    return ''.join(out)


def altar(state='warded'):
    """The shore altar (2 x 2) where a treasure rests: a stepped stone plinth with a green upper
    step and a lotus, inside a gold ward ring while it holds, the ring broken once a raid gets
    through."""
    out = [box(0.15, 0.15, 1.85, 1.85, 8, top=IVORY_S, left=STONE, right=IVORY_D, band=False)]
    out.append(box(0.45, 0.45, 1.55, 1.55, 8, z0=8, top=IVORY, left=GREEN, right=GREEN_D, band=False))
    c = up(P(1, 1), 16)
    ring = 'stroke-dasharray="1 4" stroke-linecap="round"'
    if state == 'warded':
        out.append(path(f'M{c[0] - 34:.1f},{c[1]:.1f} A34,17 0 0 1 {c[0] + 34:.1f},{c[1]:.1f}', 'none', GOLD, 3, ring))
        out.append(lotus((c[0], c[1] - 1)))
        out.append(path(f'M{c[0] - 34:.1f},{c[1]:.1f} A34,17 0 0 0 {c[0] + 34:.1f},{c[1]:.1f}', 'none', GOLD, 3.2, ring))
        for dx, dy in ((-14, -22), (12, -27), (1, -34)):
            out.append(circle((c[0] + dx, c[1] + dy), 1.6, GOLD, GOLD_D, 0.6))
    else:
        out.append(lotus((c[0], c[1] - 1), 1.25))
        for a0, a1 in ((190, 230), (250, 285), (305, 340)):
            p1 = (c[0] + math.cos(math.radians(a0)) * 34, c[1] + math.sin(math.radians(a0)) * 17)
            p2 = (c[0] + math.cos(math.radians(a1)) * 34, c[1] + math.sin(math.radians(a1)) * 17)
            out.append(path(f'M{p1[0]:.1f},{p1[1]:.1f} A34,17 0 0 1 {p2[0]:.1f},{p2[1]:.1f}', 'none', GOLD, 3))
        out.append(path(f'M{c[0] - 12:.1f},{c[1] - 24:.1f} l4,4 l-3,3 l5,5', 'none', EMBER, 1.8))
    return ''.join(out)


def scaffold(w=2, h=2):
    """Building work on any footprint: bamboo poles tied at three heights with red knots, and
    a stone block waiting."""
    out = [foot_mat(w, h, '#e1c896')]
    for gx, gy in ((0.3, 0.3), (w - 0.3, 0.3), (w - 0.3, h - 0.3), (0.3, h - 0.3)):
        out.append(line(P(gx, gy), up(P(gx, gy), 34), INK, 3.2) + line(P(gx, gy), up(P(gx, gy), 34), WOOD, 1.8))
    for z in (12, 24, 34):
        pl = [up(P(0.3, h - 0.3), z), up(P(w - 0.3, h - 0.3), z), up(P(w - 0.3, 0.3), z)]
        out.append(pline(pl, INK, 2.6) + pline(pl, WOOD, 1.3))
    out.append(line(P(0.3, h - 0.3), up(P(w - 0.3, h - 0.3), 34), INK, 2.2) + line(P(0.3, h - 0.3), up(P(w - 0.3, h - 0.3), 34), WOOD, 1))
    for z in (12, 24, 34):
        out.append(circle(up(P(w - 0.3, h - 0.3), z), 1.6, MAROON, INK, 0.6))
    out.append(poly([up(P(0.8, h - 0.4), 0), up(P(1.3, h - 0.4), 0), up(P(1.3, h - 0.4), 6), up(P(0.8, h - 0.4), 6)], STONE, INK, 1.0))
    return ''.join(out)


# Builders stand a little smaller than fighters, as in the Pattachitra set.
BUILDER_S = 1.1


def builder(pose='raise', second=False):
    """A deva builder in an sandstone turban with a mallet over a stone block. The second builder,
    who joins in chapter two, wears a red turban and a green kilt so the two read apart.
    Poses: raise, swing, strike, follow."""
    sh = -37
    arm = {
        'raise': ((5, sh + 1), (10, sh - 3), (9, sh - 12)),
        'swing': ((5, sh + 1), (11, sh - 2), (15, sh - 5)),
        'strike': ((5, sh + 1), (10, sh + 5), (14, sh + 10)),
        'follow': ((5, sh + 1), (9, sh + 8), (11, sh + 14)),
    }[pose]
    ang = {'raise': -100, 'swing': -40, 'strike': 40, 'follow': 75}[pose]
    hf = arm[2]
    head = (hf[0] + 9 * math.cos(math.radians(ang)), hf[1] + 9 * math.sin(math.radians(ang)))
    mallet = (line(hf, head, INK, 2.6) + line(hf, head, WOOD, 1.2)
              + poly([(head[0] - 3, head[1] - 4), (head[0] + 4, head[1] - 2), (head[0] + 2, head[1] + 5), (head[0] - 5, head[1] + 3)],
                     WOOD_D, INK, 1.1))
    body, _ = person(0, cloth=GREEN if second else IVORY_S, sash=MAROON if not second else GOLD,
                     arms=[((-3, sh + 1), (-5, sh + 8), (-4.5, sh + 15)), arm],
                     crown_kind='turban2' if second else 'turban', front=mallet, s=BUILDER_S)
    stone = poly([(12, -1), (22, -5), (27, 0), (17, 3)], STONE, INK, 1.2) + line((15, -1), (22, -2), IVORY_D, 0.8)
    out = [shadow(10), stone, body]
    if pose == 'strike':
        out.append(''.join(line((20 + dx, -2 + dy), (22 + dx * 1.6, -4 + dy * 1.6), GOLD, 1.2)
                           for dx, dy in ((2, -4), (5, -1), (4, 3))))
    return ''.join(out)
