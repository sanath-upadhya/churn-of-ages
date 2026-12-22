"""Warli drawings of the deva camp's chapter-one buildings and its builders."""
import math

from warli.base import (CHAR, GERU, GERU_D, GERU_DD, GERU_L, GERU_LL, SAFFRON, WHITE, P, box, circle, dancers,
                        dot, ellipse, figure, foot_mat, group, lerp, line, path, pennant, pline, poly, roof, shadow,
                        sun, tree, up, zigzag)


def sabha(flag=0):
    """The Sabha (4 x 4): a big thatched hall on a plinth, a tarpa dance in its yard and a
    saffron pennant on the roof. flag 0 to 2: the pennant's flutter frames."""
    out = [foot_mat(4, 4)]
    out.append(box(0.35, 0.35, 3.65, 3.65, 8, top=GERU, band=False))
    out.append(dancers(*P(2.95, 3.05), 20, 8, 8))
    out.append(box(0.9, 0.7, 2.9, 2.7, 46, door=0.5))
    r, apex = roof(0.9, 0.7, 2.9, 2.7, 46, 58)
    out.append(r)
    out.append(pennant(apex, 30, flag))
    out.append(sun(up(lerp(P(2.9, 0.7), P(2.9, 2.7), 0.5), 28)))
    return ''.join(out)


def sprout(p, stage):
    """One crop plant: a stalk and two leaves, taller each stage, with a saffron head when ripe."""
    if stage == 0:
        return dot(p, 1.0)
    h = 3 + stage * 3
    return (line(p, (p[0], p[1] - h), WHITE, 1.1)
            + line((p[0], p[1] - h * 0.55), (p[0] - 3, p[1] - h * 0.85), WHITE, 1.0)
            + line((p[0], p[1] - h * 0.55), (p[0] + 3, p[1] - h * 0.85), WHITE, 1.0)
            + (dot((p[0], p[1] - h - 1.5), 1.6, SAFFRON) if stage >= 3 else ''))


def fields(stage=3, crop=SAFFRON):
    """Fields (2 x 2): ploughed rows with crops at growth stage 0 to 3."""
    out = [poly([P(0.08, 0.08), P(1.92, 0.08), P(1.92, 1.92), P(0.08, 1.92)], GERU_D, WHITE, 1.2)]
    for i in range(1, 5):
        out.append(line(P(0.08, i * 0.38), P(1.92, i * 0.38), GERU_DD, 1.2))
    plants = sorted((P(0.25 + i * 0.3, 0.2 + j * 0.38) for j in range(5) for i in range(6)), key=lambda q: q[1])
    for p in plants:
        out.append(sprout(p, stage).replace(SAFFRON, crop))
    return ''.join(out)


def log_pile(at=(0.8, 1.4), fill=GERU_L, end=GERU_LL):
    out = []
    for k, (dx, dy) in enumerate(((0, 0), (0.35, -0.15), (0.18, -0.35))):
        gx, gy = at[0] + dx, at[1] + dy
        a, b = up(P(gx, gy), 6 + k * 2), up(P(gx + 0.6, gy - 0.3), 6 + k * 2)
        out.append(line(a, b, WHITE, 7) + line(a, b, fill, 4.4))
        out.append(circle(b, 3.4, end, WHITE, 1.2) + dot(b, 0.8))
    return ''.join(out)


def timber_yard():
    """Timber yard (2 x 2): two Warli trees and a pile of logs."""
    return foot_mat(2, 2) + tree(P(0.5, 0.5), 34, 18) + tree(P(1.5, 0.45), 28, 14) + log_pile()


def crossed_spears(at):
    return (line((at[0] - 6, at[1]), (at[0] + 8, at[1] - 26), WHITE, 1.4)
            + line((at[0] + 8, at[1]), (at[0] - 6, at[1] - 26), WHITE, 1.4)
            + poly([(at[0] + 8, at[1] - 26), (at[0] + 5, at[1] - 20), (at[0] + 9.5, at[1] - 20)], WHITE, WHITE, 0.8)
            + poly([(at[0] - 6, at[1] - 26), (at[0] - 7.5, at[1] - 20), (at[0] - 3, at[1] - 20)], WHITE, WHITE, 0.8))


def barracks(pennant_frame=0):
    """Barracks (3 x 3): a long hut with a ridged roof, spears by the door and a pennant."""
    out = [foot_mat(3, 3)]
    out.append(box(0.4, 0.5, 2.6, 2.4, 28, door=0.4))
    r, apex = roof(0.4, 0.5, 2.6, 2.4, 28, 26, ridge=0.5)
    out.append(r + pennant(apex, 26, pennant_frame))
    out.append(crossed_spears(P(0.9, 2.55)))
    return ''.join(out)


WALL_H = 14


def wall_box(run):
    return {'x': (0, 0.3, 1, 0.7), 'y': (0.3, 0, 0.7, 1)}.get(run, (0.25, 0.25, 0.75, 0.75))


def wall_segment(run='x', body=GERU_L, side=GERU_D, top=GERU_LL, h=WALL_H):
    """A mud wall, one tile: a low block along its run (or a post at a corner) with a band of
    triangles along its top edge."""
    x0, y0, x1, y1 = wall_box(run)
    out = box(x0, y0, x1, y1, h, top=top, left=body, right=side, band=False)
    a, b, c = up(P(x0, y1), h), up(P(x1, y1), h), up(P(x1, y0), h)
    return out + zigzag(a, b, 3, 3, 1.1) + zigzag(b, c, 3, 2, 1.1)


def serpent_coils(base, phase=None, body=WHITE, mark=GERU_DD, turns=3, z0=10, step=11):
    """Vasuki wound round the churning post: coils of a white band with dark scale marks. phase
    (None at rest) makes the coils swell as the rope is pulled."""
    wob = 0 if phase is None else math.sin(phase) * 3
    out = []
    for k in range(turns):
        c = up(base, z0 + k * step)
        rx = 12 + (wob if k % 2 else -wob * 0.5)
        out.append(ellipse(c, rx, 4.8, 'none', body, 3.4))
        for a in (20, 70, 120, 160):
            out.append(dot(polar_e(c, a, rx, 4.8), 0.8, mark))
    return out, wob


def polar_e(c, deg, rx, ry):
    a = math.radians(deg)
    return (c[0] + rx * math.cos(a), c[1] + ry * math.sin(a))


# Where the game writes the live worker count on the rope post, relative to the sprite's anchor
# (camp_art.rope_plaque_centre); the slot dots go 21 px below it.
PLAQUE = (0.0, -59.92)


def rope_post(phase=None, asura=False):
    """The rope post (3 x 2): a deck with the churning post, Vasuki wound round it and his body
    lying along the deck. A white disc on the post holds the live worker count and a board below
    it the slot dots, at the same spot as on the Pattachitra post. phase: None at rest, else a
    pull frame. The asura post shows the serpent's head, which the asuras held."""
    wood, wood_l, wood_d = (CHAR, '#3d2a20', GERU_DD) if asura else (GERU_L, GERU_LL, GERU_D)
    out = [box(0.06, 0.06, 2.88, 1.88, 6, top=GERU_D if asura else GERU, left=wood, right=wood_l, band=False)]
    for k in range(1, 7):
        out.append(line(up(P(0.06 + k * 0.4, 0.06), 6), up(P(0.06 + k * 0.4, 1.88), 6), wood_d, 1))
    base = up(P(0.5, 0.5), 6)
    wob = 0 if phase is None else math.sin(phase) * 3
    # The serpent's body along the deck, behind the post first, then the coils, then the tail.
    body = [up(P(0.5, 0.5), 9), up(P(1.3, 0.9), 8 + wob * 0.4), up(P(2.0, 0.7), 8 - wob * 0.4),
            up(P(2.6, 1.3), 8 + wob * 0.6), up(P(2.4, 1.75), 7)]
    out.append(pline(body, WHITE, 10) + pline(body, GERU_DD if not asura else CHAR, 6.4))
    for i in range(len(body) - 1):
        for t in (0.25, 0.5, 0.75):
            out.append(dot(lerp(body[i], body[i + 1], t), 1.1, WHITE))
    top = (0.0, PLAQUE[1] - 22)
    out.append(line(base, top, WHITE, 7) + line(base, top, wood, 4))
    out.append(poly([top, (top[0] - 7, top[1] + 8), (top[0] + 7, top[1] + 8)], CHAR if asura else SAFFRON, WHITE, 1.2))
    coils, _ = serpent_coils(base, phase)
    out += coils
    # The count disc, kept plain so the game's number reads on it; the slot dots go below it.
    out.append(circle(PLAQUE, 12, WHITE, wood, 2) + circle(PLAQUE, 14.5, 'none', WHITE, 1))
    if asura:
        hd = up(P(2.4, 1.75), 10)
        hood = (hd[0] + 8, hd[1] - 6 - wob)
        out.append(ellipse(hood, 6, 7.5, WHITE, WHITE, 1) + ellipse(hood, 3.4, 4.8, CHAR, 'none', 0))
        out.append(dot((hood[0] - 1.5, hood[1] - 2), 0.9, SAFFRON) + dot((hood[0] + 1.5, hood[1] - 2), 0.9, SAFFRON))
    else:
        tail = body[-1]
        out.append(path(f'M{tail[0]:.1f},{tail[1]:.1f} q-8,{4 + wob:.1f} -14,{-2 - wob:.1f}', 'none', WHITE, 3))
    return ''.join(out)


def lotus(c, open_=1.0):
    out = []
    for a in (-60, -30, 0, 30, 60):
        tip = (c[0] + math.sin(math.radians(a)) * 8 * open_, c[1] - math.cos(math.radians(a)) * 9)
        out.append(path(f'M{c[0]:.1f},{c[1]:.1f} Q{(c[0] + tip[0]) / 2 - 3:.1f},{(c[1] + tip[1]) / 2:.1f} {tip[0]:.1f},{tip[1]:.1f} '
                        f'Q{(c[0] + tip[0]) / 2 + 3:.1f},{(c[1] + tip[1]) / 2:.1f} {c[0]:.1f},{c[1]:.1f} Z', GERU_L, WHITE, 1.1))
    return ''.join(out)


def altar(state='warded'):
    """The shore altar (2 x 2) where a treasure rests: a stepped plinth with a lotus, inside a
    dotted ward ring while it holds, the ring broken once a raid gets through."""
    out = [box(0.15, 0.15, 1.85, 1.85, 8, top=GERU, band=False)]
    out.append(box(0.45, 0.45, 1.55, 1.55, 8, z0=8, top=GERU_L, left=GERU_L, right=GERU_LL, band=False))
    c = up(P(1, 1), 16)
    if state == 'warded':
        out.append(path(f'M{c[0] - 34:.1f},{c[1]:.1f} A34,17 0 0 1 {c[0] + 34:.1f},{c[1]:.1f}', 'none', WHITE, 2, extra='stroke-dasharray="2 4"'))
        out.append(lotus((c[0], c[1] - 1)))
        out.append(path(f'M{c[0] - 34:.1f},{c[1]:.1f} A34,17 0 0 0 {c[0] + 34:.1f},{c[1]:.1f}', 'none', WHITE, 2.2, extra='stroke-dasharray="2 4"'))
        for dx, dy in ((-14, -22), (12, -27), (1, -34)):
            out.append(dot((c[0] + dx, c[1] + dy), 1.4, SAFFRON))
    else:
        out.append(lotus((c[0], c[1] - 1), 1.25))
        for a0, a1 in ((190, 230), (250, 285), (305, 340)):
            p1, p2 = (c[0] + math.cos(math.radians(a0)) * 34, c[1] + math.sin(math.radians(a0)) * 17), \
                     (c[0] + math.cos(math.radians(a1)) * 34, c[1] + math.sin(math.radians(a1)) * 17)
            out.append(path(f'M{p1[0]:.1f},{p1[1]:.1f} A34,17 0 0 1 {p2[0]:.1f},{p2[1]:.1f}', 'none', WHITE, 2))
        out.append(path(f'M{c[0] - 12:.1f},{c[1] - 24:.1f} l4,4 l-3,3 l5,5', 'none', SAFFRON, 1.6))
    return ''.join(out)


def scaffold(w=2, h=2):
    """Building work on any footprint: bamboo poles tied at three heights."""
    out = [foot_mat(w, h, GERU_D)]
    corners = ((0.3, 0.3), (w - 0.3, 0.3), (w - 0.3, h - 0.3), (0.3, h - 0.3))
    for gx, gy in corners:
        out.append(line(P(gx, gy), up(P(gx, gy), 34), WHITE, 1.6))
    for z in (12, 24, 34):
        out.append(pline([up(P(0.3, h - 0.3), z), up(P(w - 0.3, h - 0.3), z), up(P(w - 0.3, 0.3), z)], WHITE, 1.1))
    out.append(line(P(0.3, h - 0.3), up(P(w - 0.3, h - 0.3), 34), WHITE, 0.9))
    for z in (12, 24, 34):
        p = up(P(w - 0.3, h - 0.3), z)
        out.append(dot(p, 1.6, SAFFRON))
    return ''.join(out)


# Builders stand a little smaller than fighters, as in the Pattachitra set.
BUILDER_S = 1.12


def builder(pose='raise', second=False):
    """A deva builder with a mallet over a stone block. The second builder, who joins in chapter
    two, ties a white headcloth so the two read apart. Poses: raise, swing, strike, follow."""
    sh = -38
    arm = {
        'raise': ((8, sh + 1), (14, sh - 4), (12, sh - 14)),
        'swing': ((8, sh + 1), (16, sh - 2), (20, sh - 6)),
        'strike': ((8, sh + 1), (15, sh + 6), (20, sh + 12)),
        'follow': ((8, sh + 1), (13, sh + 9), (16, sh + 15)),
    }[pose]
    body, (_, hf) = figure('idle', WHITE, SAFFRON, s=BUILDER_S, arms=[((-8, sh + 1), (-12, sh + 9), (-11, sh + 17)), arm])
    ang = {'raise': -100, 'swing': -40, 'strike': 40, 'follow': 75}[pose]
    head = (hf[0] + 10 * math.cos(math.radians(ang)), hf[1] + 10 * math.sin(math.radians(ang)))
    mallet = line(hf, head, WHITE, 1.8) + circle(head, 3.6, GERU_L, WHITE, 1.3)
    stone = poly([(16, -2), (30, -6), (34, 0), (20, 4)], GERU_L, WHITE, 1.2)
    out = [shadow(10), stone, body, mallet]
    if second:
        ht = (0, (-40 - 10.4) * BUILDER_S)
        out.append(path(f'M{-6:.1f},{ht[1] + 4:.1f} q6,-5 12,0', 'none', WHITE, 2.4)
                   + line((6, ht[1] + 4), (10, ht[1] + 8), WHITE, 1.4))
    if pose == 'strike':
        out.append(''.join(line((24 + dx, -2 + dy), (26 + dx * 1.6, -4 + dy * 1.6), SAFFRON, 1.2)
                           for dx, dy in ((2, -4), (5, -1), (4, 3))))
    return ''.join(out)
