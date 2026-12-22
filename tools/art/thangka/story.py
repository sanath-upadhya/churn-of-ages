"""Thangka-inspired story cards for Churn of Ages: the 14 pictures shown when a chapter opens, a
treasure rises or the campaign ends.

Each card is the Pattachitra card's scene painted in the thangka manner: a sky shaded from deep
lapis (or a soft day blue) down to the horizon, swirling clouds with curled tips, Mount Mandara as
a stack of blue-green rocks edged in gold with Vasuki wound round it, a lapis sea of curling
waves, rings of flame for light and fire, and a lapis silk brocade mounting with red and gold
strips. Devas and asuras are the game's own fighters. No Buddhist deities or symbols: gods stand
(none sits cross-legged), halos are plain discs, and there are no lotus thrones. At card size there
is room for the painted detail, so cards are drawn with base.DETAIL = 'full' (export_thangka.py
sets it). Same sizes as the Pattachitra cards: 720 x 440, and 340 x 210 for the two small beat
cards.
"""
import math

from thangka import base as G
from thangka import chapters as K
from thangka import fighters as F
from thangka.base import (BARK, BLOOD, BLUE, CREAM, EARTH, EARTH_D, INK, LEAF, LEAF_D, MAG, NIGHT, NIGHT_D, NIGHT_L,
                       PLUM, POISON, POISON_D, SEA, SEA_LINE, TURQ, TURQ_D, VERM, VERM_D, WALL, WALL_S, YEL, YEL_D, blob,
                       circle, dot, ellipse, figure, fish, group, head_top, leaf, lerp, limbs, line, pat, path, pline,
                       polar, poly, shape, sun, tree, tri_band)

DAY = '#f4ead2'
DUSK = '#e9b07a'
NIGHT_SKY = '#0f1f4c'
SKIES = {DAY: ('#9fc0e8', '#f4ead2'), DUSK: ('#5a3a74', '#efb27a'), NIGHT_SKY: ('#0a1638', '#2a4f9e'),
         '#c0714a': ('#4a1c2a', '#c0714a')}
LOTUS = '#f2b8bd'
SNOW = '#f4f1ea'


def card(w, h, sky, body, night=False, seed=1):
    """A card: a sky shaded down to the horizon, gold stars at night, swirling clouds, the scene,
    and the silk mounting: lapis brocade with gold flecks, then a cinnabar and a gold strip."""
    top, bottom = SKIES.get(sky, (sky, sky))
    dg, gg = G.lin(top, bottom)
    out = [dg + f'<rect width="{w}" height="{h}" fill="{gg}"/>']
    if night:
        for k in range(40):
            x = (k * 97 + seed * 31) % (w - 40) + 20
            y = (k * 53 + seed * 17) % int(h * 0.45) + 18
            out.append(dot((x, y), 1 + (k % 3) * 0.5, G.GOLD_L))
    if w > 400:
        cl = (G.CLOUD, G.CLOUD_S, G.SKY) if sky != NIGHT_SKY else ('#dfe6f5', '#8ea4cf', G.SKY)
        out.append(G.swirl_cloud((w - 120 if seed % 2 else 120, 58), 30, 4, *cl, 1.3))
        out.append(G.swirl_cloud((w * 0.5 + (60 if seed % 2 else -60), 40), 20, 3, *cl, 1.1))
    out.append(body)
    b = 16
    out.append(f'<rect x="{b / 2}" y="{b / 2}" width="{w - b}" height="{h - b}" fill="none" stroke="{G.LAPIS_D}" stroke-width="{b}"/>')
    for x in range(10, w - 4, 16):
        out.append(dot((x, b / 2), 1.5, G.GOLD) + dot((x, h - b / 2), 1.5, G.GOLD))
    for y in range(10, h - 4, 16):
        out.append(dot((b / 2, y), 1.5, G.GOLD) + dot((w - b / 2, y), 1.5, G.GOLD))
    out.append(f'<rect x="{b + 1.5}" y="{b + 1.5}" width="{w - 2 * b - 3}" height="{h - 2 * b - 3}" fill="none" stroke="{G.CIN}" stroke-width="3"/>')
    out.append(f'<rect x="{b}" y="{b}" width="{w - 2 * b}" height="{h - 2 * b}" fill="none" stroke="{G.GOLD_L}" stroke-width="1.6"/>')
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}">'
            f'{"".join(out)}</svg>')


def sea(y, w, h, rows=4, fill=SEA, fishes=True):
    """The ocean: lapis water shaded darker towards the viewer, with rows of curling wave crests."""
    if fill == SEA:
        dg, gg = G.lin('#2b5cb0', G.LAPIS_D)
        out = [dg + f'<rect x="0" y="{y}" width="{w}" height="{h - y}" fill="{gg}"/>']
    else:
        out = [f'<rect x="0" y="{y}" width="{w}" height="{h - y}" fill="{fill}"/>']
    for r in range(rows + 2 if rows else 0):
        yy = y + 14 + r * 17
        if yy > h - 8:
            break
        out.append(G.wave_crests(-20 + (r % 2) * 13, w + 20, yy, 26, 6 + r * 0.5, G.CLOUD if r % 2 == 0 else '#8fb2e3', 1.1))
    return ''.join(out)


def shore(x0, x1, y, h):
    """A ledge of thangka rocks on one side of the sea, where a side stands."""
    left = x1 > x0
    out = []
    xs = [x0 + (k * 44 if left else -k * 44) for k in range(3)]
    for k, cx in enumerate(xs):
        out.append(rock(cx + (20 if left else -20), h - 12, 110 - k * 14, 40 - k * 6))
    return ''.join(out)


def rock(cx, base_y, w, h, fill=None, dark=None, hi=None):
    """One thangka rock: a rounded, flat-topped block shaded blue-green, with a pale top line and
    a gold edge."""
    hi = hi or G.GREEN_L
    dg, g = G.lin(hi, dark or '#2e5677')
    top = base_y - h
    shp = (f'M{cx - w / 2:.1f},{base_y:.1f} C{cx - w / 2 - 4:.1f},{top + h * 0.4:.1f} {cx - w * 0.3:.1f},{top:.1f} {cx - w * 0.1:.1f},{top:.1f} '
           f'L{cx + w * 0.15:.1f},{top + 2:.1f} C{cx + w * 0.35:.1f},{top:.1f} {cx + w / 2 + 3:.1f},{top + h * 0.3:.1f} {cx + w / 2:.1f},{base_y:.1f} Z')
    out = dg + path(shp, g, INK, 1.2)
    out += path(f'M{cx - w * 0.38:.1f},{top + 3:.1f} Q{cx - w * 0.1:.1f},{top - 1:.1f} {cx + w * 0.3:.1f},{top + 3:.1f}', 'none', G.GOLD_L, 1.4)
    out += path(f'M{cx - w * 0.3:.1f},{top + h * 0.45:.1f} q{w * 0.2:.1f},4 {w * 0.45:.1f},0', 'none', hi, 1.0)
    return out


def mandara(base, h=150, w=74):
    """Mount Mandara, the churning rod: a tall stack of gold-edged blue-green rocks narrowing to a
    peak, with Vasuki wound round it, a malachite serpent with a gold belly."""
    cx, by = base
    k_ = h / 150
    out = []
    layers = [(118, 46), (100, 42), (84, 40), (68, 38), (52, 34), (36, 30)]
    y = by
    for k, (lw, lh) in enumerate(layers):
        out.append(rock(cx + (k % 2) * 4 - 2, y, lw * w / 118 * 1.4, lh * k_))
        y -= lh * k_ * 0.78
    out.append(poly([(cx - 12, y + 10), (cx, y - 16), (cx + 12, y + 10)], G.GREEN, INK, 1.2))
    for k in range(4):
        yy = by - 34 * k_ - k * 40 * k_
        rx = (64 - k * 9) * w / 118 * 1.4
        arc = f'M{cx - rx:.1f},{yy:.1f} A{rx:.1f},12 0 0 0 {cx + rx:.1f},{yy - 6:.1f}'
        out.append(path(arc, 'none', INK, 9) + path(arc, 'none', G.GREEN, 6.4))
        out.append(path(f'M{cx - rx * 0.7:.1f},{yy + 6:.1f} A{rx:.1f},12 0 0 0 {cx + rx * 0.7:.1f},{yy + 1:.1f}', 'none', G.GOLD_L, 1.6))
    return ''.join(out)


def ground_band(y, dark=False):
    """A meadow (or a dark field) along the foot of a card, shaded, with a gold line along its top
    and a few small rocks."""
    dg, gg = G.lin('#5a3c4c', '#22151e') if dark else G.lin('#a9d096', '#4f8a5c')
    out = [dg + f'<rect x="0" y="{y}" width="720" height="{440 - y}" fill="{gg}"/>',
           line((0, y), (720, y), G.GOLD_L, 1.6)]
    for x in (60, 300, 520, 680):
        out.append(rock(x, y + 22, 46, 14, dark='#3d2a3a' if dark else None))
    return ''.join(out)


def crowd(at, n, kind='deva', s=0.9, flip=False, pose='idle'):
    """A row of figures: devas with spears and shields, asuras with horns and red blades."""
    out = []
    for k in range(n):
        x = at[0] + (k * -26 if flip else k * 26)
        y = at[1] + (k % 2) * 3
        body = F.guardian(pose) if kind == 'deva' else F.danava('attack' if pose == 'attack' else 'idle')
        out.append(group(body, x, y, s, flip=flip))
    return ''.join(out)


def moon(c, r=16, phase=0.55, face=False, sky=NIGHT_SKY):
    """A gold crescent moon (cut with a mask, so it sits cleanly on a shaded sky), with a sleepy
    face when face is set."""
    m = G.uid('m')
    out = [f'<defs><mask id="{m}"><circle cx="{c[0]:.1f}" cy="{c[1]:.1f}" r="{r + 2:.1f}" fill="#fff"/>'
           f'<circle cx="{c[0] + r * phase * 1.25:.1f}" cy="{c[1] - r * 0.1:.1f}" r="{r * 0.92:.1f}" fill="#000"/></mask></defs>']
    out.append(f'<g mask="url(#{m})">' + circle(c, r, G.GOLD_L, INK, 1.2) + '</g>')
    if face:
        out.append(path(f'M{c[0] - r * 0.6:.1f},{c[1] - 3:.1f} q3,3 6,0', 'none', INK, 1.3)
                   + dot((c[0] - r * 0.5, c[1] + 6), 1.4, G.CIN))
    return ''.join(out)


def rays(c, r0, r1, n=16, color=YEL, sw=1.4, a0=0, a1=360):
    """Light or fire round something rising: a ring of thangka flames, or, for a long burst,
    shafts of gold light behind a flame ring."""
    out = []
    if r1 > r0 * 2:
        step = (a1 - a0) / n
        for k in range(n + 1):
            a = a0 + step * k
            out.append(poly([polar(c, a - step * 0.22, r0), polar(c, a, r1), polar(c, a + step * 0.22, r0)], G.GOLD_L, 'none', 0,
                            extra='opacity="0.5"'))
        out.append(G.flame_ring(c, r0, r0, n=max(9, n // 2), a0=a0, a1=a1, tongue=0.6, sw=1.0))
        return ''.join(out)
    return G.flame_ring(c, r0, r0, n=n, a0=a0, a1=a1, tongue=(r1 - r0) / r0 * 1.2, sw=1.0)


def rising_glow(c, w=110):
    """The churned foam under whatever rises from the sea: a pale oval with curling crests."""
    return (ellipse(c, w / 2, 10, G.CLOUD, G.SKY, 1.2)
            + G.wave_crests(c[0] - w / 2 + 8, c[0] + w / 2 - 14, c[1] + 4, 22, 6, G.SKY, 1.1))


def scene_base(night=False, sky=None, left_n=3, right_n=3, mountain=True, sea_y=310):
    """The shared layout of a rising: the sea, the two shores, devas left, asuras right, Mandara."""
    out = [sea(sea_y, 720, 440)]
    out.append(shore(14, 120, sea_y, 426) + shore(706, 600, sea_y, 426))
    if mountain:
        out.append(mandara((150, sea_y + 6)))
    out.append(crowd((34, 372), left_n, 'deva'))
    out.append(crowd((686, 372), right_n, 'asura', flip=True))
    return ''.join(out)


def gond_woman(c, s=1.0, sari=LOTUS, pose='idle', blouse=YEL):
    """A Gond woman: a long flared skirt with a dotted border, a blouse, a bun with a flower,
    arms free (raised when she dances)."""
    hip, sh = -30, -50
    skin = G.DEVA_SKIN
    out = [shape([(-14, 0), (14, 0), (6, hip), (-6, hip)], sari, 'dots', CREAM, VERM, 1.3, 2.6, 0.9)]
    out.append(shape([(-6, hip), (6, hip), (9, sh + 4), (5, sh), (-5, sh), (-9, sh + 4)], blouse, 'dash', VERM, None, 1.2, s=0.8))
    if pose == 'dance':
        out.append(limbs([(-8, sh + 2), (-18, sh - 6), (-22, sh - 16)], skin, 3))
        out.append(limbs([(8, sh + 2), (18, sh + 6), (26, sh + 2)], skin, 3))
    else:
        out.append(limbs([(-8, sh + 2), (-13, sh + 10), (-12, sh + 18)], skin, 3))
        out.append(limbs([(8, sh + 2), (14, sh + 8), (16, sh + 4)], skin, 3))
    out.append(line((0, sh), (0, sh - 3), INK, 3.6) + line((0, sh), (0, sh - 3), skin, 2))
    hc = (0.5, sh - 9)
    out.append(path(f'M{hc[0] - 6:.1f},{hc[1]:.1f} C{hc[0] - 9:.1f},{hc[1] + 10:.1f} {hc[0] - 7:.1f},{hc[1] + 20:.1f} {hc[0] - 3:.1f},{hc[1] + 26:.1f} '
                    f'L{hc[0] + 1:.1f},{hc[1] + 6:.1f} Z', G.HAIR, INK, 1))
    out.append(circle((-4.5, sh - 14), 3.6, G.HAIR, INK, 1) + circle(hc, 6, skin, INK, 1.2))
    out.append(path(f'M{hc[0] - 6:.1f},{hc[1] + 0.5:.1f} C{hc[0] - 5.5:.1f},{hc[1] - 7:.1f} {hc[0] + 4:.1f},{hc[1] - 8:.1f} {hc[0] + 5.6:.1f},{hc[1] - 2.5:.1f} '
                    f'C{hc[0] + 1:.1f},{hc[1] - 4:.1f} {hc[0] - 2:.1f},{hc[1] - 3:.1f} {hc[0] - 3:.1f},{hc[1] + 1:.1f} Z', G.HAIR, 'none', 0))
    out.append(ellipse((hc[0] + 2.4, hc[1] - 0.6), 1.8, 1.1, CREAM, INK, 0.6) + dot((hc[0] + 2.8, hc[1] - 0.6), 0.7))
    out.append(circle((-6.5, sh - 16.4), 1.6, CREAM, INK, 0.5) + G.gold_dot((hc[0] - 1, hc[1] + 4.5), 1.1))
    out.append(G.gold_path(f'M-5,{sh + 1} Q0,{sh + 7} 5,{sh + 1}', 1.2) + G.bead_row((-4.5, sh + 2), (4.5, sh + 2), 5, 0.7))
    out.append(G.gold_poly([(hc[0] - 4, hc[1] - 5), (hc[0] - 1, hc[1] - 9), (hc[0] + 3, hc[1] - 8), (hc[0] + 4, hc[1] - 5)]))
    return group(''.join(out), c[0], c[1], s)


def seated(c, s=1.0, fill=None, accent=LOTUS, skin=None):
    """A god or goddess standing (in this style no figure sits cross-legged, so nothing reads as a
    Buddha): the painted figure with a plain nimbus. Returns (svg, head position)."""
    skin = skin or G.DEVA_SKIN
    body, _ = G.person(0, skin, G._shade(skin, 0.8) if skin.startswith('#') else G.PEACH_D, fill or G.GREEN, accent, None, 'kirita')
    return group(body, c[0], c[1], s), (c[0] + 2.2 * s, c[1] - 46 * s)


def lotus_seat(c, w=60, color=LOTUS):
    """In place of a lotus seat (left out on purpose): a curling wave crest and foam."""
    return (ellipse(c, w / 2, 8, G.CLOUD, G.SKY, 1.2)
            + G.wave_crests(c[0] - w / 2 + 6, c[0] + w / 2 - 12, c[1] + 3, 20, 6, G.SKY, 1.1))


# ---------------------------------------------------------------- the cards

def chapter_2():
    """Uchchaihshravas rises: the seven-headed horse leaping from the foam under a crescent moon."""
    body = scene_base(night=True)
    body += moon((90, 60), 16)
    c = (430, 300)
    body += rising_glow((c[0], c[1] + 12), 140)
    body += rays((c[0] + 50, c[1] - 120), 46, 64, 22, YEL, 1.6, 180, 360)
    body += group(K.seven_headed_horse((0, 0)), c[0] - 20, c[1], 2.0)
    return card(720, 440, NIGHT_SKY, body, night=True, seed=2)


def chapter_3():
    """Halahala rises: a whirl of dark poison cloud with venom-green curls, climbing out of the sea
    inside a great ring of flames; storm clouds the poison stirs up gather in the sky."""
    body = sea(300, 720, 440)
    body += G.swirl_cloud((520, 120), 30, 4, '#8c7ca3', '#4a3d62', '#cdbbe8', 1.2)
    body += mandara((150, 330))
    c = (420, 330)
    body += G.flame_ring((c[0], c[1] - 118), 112, 132, n=19, a0=150, a1=390, tongue=0.42, sw=1.4)
    dh, gh = G.lin('#3b2346', '#120a18')
    body += dh + ellipse((c[0], c[1] - 118), 100, 120, gh, INK, 1.2)
    for k in range(7):
        y = c[1] - 18 - k * 34
        x = c[0] + math.sin(k * 1.1) * 14
        body += G.swirl_cloud((x, y), 42 - k * 3.4, 4, '#4a2c55', '#2a1830', POISON, 1.4)
    for k in range(16):
        a = k * 2.4
        body += circle((c[0] + math.cos(a) * (40 + (k % 4) * 14), c[1] - 40 - k * 13), 2.2 if k % 3 else 3, POISON, INK, 0.6)
    body += shore(14, 120, 300, 426) + shore(706, 600, 300, 426)
    body += crowd((52, 400), 3, 'deva', 1.3) + crowd((668, 400), 3, 'asura', 1.3, flip=True)
    return card(720, 440, NIGHT_SKY, body, night=True, seed=3)


def chapter_3_end():
    """Shiva drinks the poison: he stands on the snowy peaks, blue-skinned, trident in hand and the
    crescent moon in his hair, the stream of poison running to his throat, which turns blue;
    devas and asuras small below."""
    body = sea(360, 720, 440)
    for x, h in ((180, 170), (360, 230), (540, 190), (640, 120)):
        dg, gg = G.lin('#9cc3df', '#3d6a92')
        body += dg + poly([(x - 120, 360), (x, 360 - h), (x + 120, 360)], gg, INK, 1.6)
        body += poly([(x - 30, 360 - h + 52), (x, 360 - h), (x + 30, 360 - h + 52), (x + 10, 360 - h + 42), (x - 6, 360 - h + 50)],
                     SNOW, INK, 1)
        body += pline([(x - 120, 360), (x, 360 - h), (x + 120, 360)], G.GOLD_L, 1.2)
    c = (360, 172)
    k = 2.1
    body += rays((c[0] + 4, c[1] - 98), 40, 58, 20, YEL, 1.6)
    s, head = seated(c, k, fill='#f4ecda', accent=G.CIN, skin='#7fa7d8')
    body += s
    tri_b, tri_t = (c[0] + 24, c[1] + 4), (c[0] + 29, c[1] - 140)
    body += line(tri_b, tri_t, INK, 4.4) + line(tri_b, tri_t, G.IRON_L, 2.4)
    for dx in (-9, 0, 9):
        body += path(f'M{tri_t[0]:.1f},{tri_t[1] + 14:.1f} Q{tri_t[0] + dx:.1f},{tri_t[1] + 10:.1f} {tri_t[0] + dx * 1.1:.1f},{tri_t[1] - (12 if dx == 0 else 4):.1f}',
                     'none', INK, 3.4) + path(f'M{tri_t[0]:.1f},{tri_t[1] + 14:.1f} Q{tri_t[0] + dx:.1f},{tri_t[1] + 10:.1f} {tri_t[0] + dx * 1.1:.1f},{tri_t[1] - (12 if dx == 0 else 4):.1f}',
                                              'none', G.IRON_L, 1.8)
    body += moon((head[0] - 6, head[1] - 26), 6, sky='#1b1622')
    stream = f'M{head[0] + 14:.1f},{head[1] + 16:.1f} C470,190 560,300 600,350'
    body += path(stream, 'none', INK, 12) + path(stream, 'none', POISON_D, 9) + path(stream, 'none', POISON, 3, 'stroke-dasharray="2 4"')
    body += circle((head[0] + 3, head[1] + 18), 5, BLUE, INK, 1.2)
    body += ellipse((610, 362), 40, 8, POISON, INK, 1.2)
    body += crowd((40, 400), 2, 'deva', 0.7) + crowd((680, 400), 2, 'asura', 0.7, flip=True)
    return card(720, 440, NIGHT_SKY, body, night=True, seed=4)


def chapter_4():
    """Airavata rises: the white elephant stepping out of the foam under the sun, trunk raised."""
    body = scene_base()
    body += sun((600, 70), 22)
    c = (440, 312)
    body += rising_glow((c[0], c[1] + 6), 180)
    body += group(F.airavata('trumpet'), c[0], c[1], 1.9)
    return card(720, 440, DAY, body)


def chapter_4_stockade():
    """The asuras ring Airavata with a stockade: the iso camp scene, as on the raid map."""
    from camp_art import P
    from thangka import asura as S
    from thangka import camp as W
    items = []
    ox, oy, sc = 360, 120, 1.4

    def at(gx, gy, svg, depth):
        x, y = P(gx, gy)
        items.append((depth, f'<g transform="translate({ox + x * sc:.1f} {oy + y * sc:.1f}) scale({sc})">{svg}</g>'))
    ground = [P(0, 0), P(9, 0), P(9, 9), P(0, 9)]
    base = poly([(ox + x * sc, oy + y * sc) for x, y in ground], G.GROUND, INK, 2)
    for k in range(9):
        at(k, 0, S.stockade('x'), k)
        at(k, 8, S.stockade('x'), k + 16)
        at(0, k, S.stockade('y'), k)
        at(8, k, S.stockade('y'), k + 8 + 0.5)
    at(3, 3, W.altar('warded'), 9)
    a = P(4, 4)
    items.append((10.5, group(F.airavata('idle'), ox + a[0] * sc, oy + a[1] * sc - 10, 0.9)))
    for gx, gy in ((2, 6), (6, 2), (6.5, 6)):
        q = P(gx, gy)
        items.append((gx + gy, group(F.danava('idle'), ox + q[0] * sc, oy + q[1] * sc, 0.8)))
    body = sea(0, 720, 440, 0, DUSK, fishes=False) + base + ''.join(s for _, s in sorted(items))
    return card(720, 440, DUSK, body)


def chapter_5():
    """The Kaustubha gem and Parijata rise: the gem in a shaft of light, the flowering tree beside."""
    body = scene_base()
    g = (300, 200)
    body += poly([(g[0] - 26, 40), (g[0] + 26, 40), (g[0] + 60, 312), (g[0] - 60, 312)], YEL, 'none', 0, extra='opacity="0.45"')
    body += rising_glow((g[0], 318), 120) + F.gem(g, 34) + rays(g, 44, 58, 12, YEL, 1.8)
    body += rising_glow((470, 318), 140) + group(K.wish_tree((0, 0), 80, 36, bloom=True), 470, 318, 2.6)
    return card(720, 440, DAY, body)


def chapter_6():
    """Kalpavriksha rises: the wish-fulfilling tree, hung with fruit, under the sun."""
    body = scene_base(mountain=False)
    body += mandara((600, 316))
    body += sun((90, 70), 22)
    body += rising_glow((380, 318), 200) + group(K.wish_tree((0, 0), 100, 44, YEL), 380, 318, 2.6)
    return card(720, 440, DAY, body)


def chapter_7():
    """Dhanvantari rises holding the pot of amrita, in a burst of light."""
    body = scene_base(mountain=False)
    body += mandara((600, 316))
    c = (360, 300)
    body += rays((c[0], c[1] - 120), 60, 240, 28, YEL, 1.2)
    body += rising_glow((c[0], c[1] + 14), 160)
    fig, (hb, hf) = figure('idle', CREAM, TURQ, s=3.4, arms=[((-8, -37), (-14, -30), (-16, -40)), ((8, -37), (16, -30), (18, -36))])
    body += group(fig, c[0], c[1])
    body += K.amrita_pot((c[0] + hf[0] + 8, c[1] + hf[1] + 10), 2.0)
    return card(720, 440, DAY, body)


def sudarshana(c, r=16):
    """Vishnu's discus, the Sudarshana chakra: a spinning blade-edged weapon wreathed in flames."""
    out = [G.flame_ring(c, r + 6, r + 6, n=13, a0=0, a1=360, tongue=0.5, sw=0.9)]
    for k in range(12):
        out.append(poly([polar(c, k * 30 - 6, r), polar(c, k * 30, r + 7), polar(c, k * 30 + 6, r)], VERM, INK, 0.8))
    out.append(blob(c, r, r, YEL, 'dots', VERM, sw=1.5))
    out.append(circle(c, r * 0.4, TURQ, INK, 1.2))
    for k in range(12):
        out.append(line(polar(c, k * 30, r * 0.4), polar(c, k * 30, r), INK, 0.9))
    return ''.join(out)


def svarbhanu():
    """Svarbhanu unmasked: the sun and moon point him out, and the chakra stops him."""
    body = ground_band(330)
    body += sun((110, 90), 26) + moon((600, 80), 22)
    body += path('M140,100 Q250,140 360,180', 'none', CREAM, 1.6, extra='stroke-dasharray="3 5"')
    body += path('M580,100 Q470,140 380,180', 'none', CREAM, 1.6, extra='stroke-dasharray="3 5"')
    body += sudarshana((370, 190))
    body += group(F.durjaya('idle'), 360, 380, 1.3)
    body += crowd((60, 390), 3, 'deva')
    body += gond_woman((560, 390), 1.4)
    return card(720, 440, NIGHT_SKY, body, night=True, seed=9)


def mohini():
    """Mohini's dance: she dances with the pot while the asuras stand spellbound."""
    body = ground_band(330)
    body += sun((110, 80), 24)
    body += crowd((60, 392), 3, 'deva')
    body += gond_woman((330, 392), 2.2, LOTUS, 'dance')
    body += K.amrita_pot((330 + 26 * 2.2 + 4, 392 - 48 * 2.2), 1.2)
    for k in range(4):
        x = 470 + k * 52
        body += group(F.danava('idle'), x, 392, 1.0)
        c = (x, 392 + head_top() - 16)
        body += path(f'M{c[0] - 7:.1f},{c[1]:.1f} a7,3 0 1 1 14,0 a4,2 0 1 1 -8,0', 'none', MAG, 1.8)
    for x, y in ((240, 160), (420, 140), (520, 200)):
        body += path(f'M{x},{y} q4,-8 8,0 q4,8 8,0', 'none', MAG, 1.8)
    return card(720, 440, DUSK, body)


def victory():
    """The devas win: Mohini pours amrita for the devas in a line, Lakshmi standing on the foam
    behind."""
    body = sea(300, 720, 440, 2)
    body += ground_band(350)
    body += sun((100, 80), 26)
    body += group(seated((0, 0), 1.0, G.ROSE, G.GOLD)[0], 470, 300, 1.9) + lotus_seat((470, 300), 110)
    body += gond_woman((170, 402), 1.8, LOTUS)
    body += K.amrita_pot((214, 312), 1.2)
    body += path('M222,312 q12,10 18,30', 'none', TURQ, 1.8, extra='stroke-dasharray="2 3"')
    body += crowd((260, 402), 6, 'deva', 1.0)
    return card(720, 440, DAY, body)


def defeat():
    """The asuras keep the amrita: they raise the pot and Durjaya stands over the devas."""
    body = sea(300, 720, 440, 2)
    body += ground_band(350, dark=True)
    body += mandara((150, 306))
    body += crowd((40, 404), 3, 'deva', 1.0)
    for x in (420, 500):
        body += group(F.danava('attack'), x, 404, 1.1)
    body += K.amrita_pot((462, 300), 1.6)
    body += group(F.durjaya('attack'), 620, 404, 1.0)
    return card(720, 440, '#c0714a', body)


def chandra():
    """Chandra, the moon, rises from the sea (a small beat card)."""
    body = sea(150, 340, 210, 3)
    body += moon((170, 92), 40, 0.5, face=True)
    return card(340, 210, NIGHT_SKY, body, night=True, seed=13)


def lakshmi():
    """Lakshmi rises from the waves, a lotus in each hand (a small beat card). She stands on the
    foam: no lotus throne."""
    body = sea(150, 340, 210, 3)
    k = 1.75
    s, head = seated((170, 166), k, G.ROSE, G.GOLD)
    body += s + lotus_seat((170, 166), 80)
    for hx, hy in ((-4.5, -22), (8, -22)):
        x, y = 170 + hx * k, 166 + hy * k
        body += line((x, y), (x + 2, y - 26), LEAF_D, 1.6)
        body += path(f'M{x - 4:.1f},{y - 26:.1f} Q{x + 2:.1f},{y - 40:.1f} {x + 8:.1f},{y - 26:.1f} Z', LOTUS, INK, 1)
    return card(340, 210, DAY, body)


CARDS = {
    'story-chapter-2.svg': chapter_2,
    'story-chapter-3.svg': chapter_3,
    'story-chapter-3-end.svg': chapter_3_end,
    'story-chapter-4.svg': chapter_4,
    'story-chapter-4-stockade.svg': chapter_4_stockade,
    'story-chapter-5.svg': chapter_5,
    'story-chapter-6.svg': chapter_6,
    'story-chapter-7.svg': chapter_7,
    'story-svarbhanu.svg': svarbhanu,
    'story-mohini.svg': mohini,
    'story-victory.svg': victory,
    'story-defeat.svg': defeat,
    'story-chandra.svg': chandra,
    'story-lakshmi.svg': lakshmi,
}
