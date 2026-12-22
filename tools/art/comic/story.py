"""Comic book story cards for Churn of Ages: the 14 pictures shown when a chapter opens, a
treasure rises or the campaign ends.

Each card is the Pattachitra card's scene drawn as a comic panel: a flat bright sky with a band of
halftone dots (a deep blue night with white stars), a white gutter and a heavy black panel border,
Mount Mandara as a blue-grey peak with a halftone shadow and Vasuki wound round it in green, a
bright blue sea with white wave curls, devas in the hero colours with yellow halos, asuras in
purple and acid green with horns and red eyes. At card size there is room for the inked-panel
detail, so cards are drawn with base.DETAIL = 'full' (export_comic.py sets it): halftone shadows
on the fighters too, eye whites and speed lines. Same sizes as the Pattachitra cards: 720 x 440,
and 340 x 210 for the two small beat cards.
"""
import math

from comic import base as G
from comic import chapters as K
from comic import fighters as F
from comic.base import (BARK, BLOOD, BLUE, CREAM, EARTH, EARTH_D, INK, LEAF, LEAF_D, MAG, NIGHT, NIGHT_D, NIGHT_L,
                       PLUM, POISON, POISON_D, SEA, SEA_LINE, TURQ, TURQ_D, VERM, VERM_D, WALL, WALL_S, YEL, YEL_D, blob,
                       circle, dot, ellipse, figure, fish, group, head_top, leaf, lerp, limbs, line, pat, path, pline,
                       polar, poly, shape, sun, tree, tri_band)

DAY = '#bfe6ff'
DUSK = '#ffb36b'
NIGHT_SKY = '#16285a'
LOTUS = '#ff9fc0'
SNOW = '#ffffff'


def card(w, h, sky, body, night=False, seed=1):
    """A comic panel: a flat sky with a band of halftone dots along its top (white stars at night),
    the scene, then a white gutter round the edge and a heavy black panel border."""
    dot_ = G.darker(sky, 0.82) if not night else '#24408a'
    defs, band = G.tone(sky, dot_, 1.6, 7.0)
    out = [f'<rect width="{w}" height="{h}" fill="{sky}"/>', defs, f'<rect width="{w}" height="{h * 0.3:.0f}" fill="{band}"/>']
    if night:
        for k in range(40):
            x = (k * 97 + seed * 31) % (w - 40) + 20
            y = (k * 53 + seed * 17) % int(h * 0.5) + 18
            r = 1.1 + (k % 3) * 0.5
            out.append(poly([(x, y - r * 2), (x + r * 0.6, y - r * 0.6), (x + r * 2, y), (x + r * 0.6, y + r * 0.6), (x, y + r * 2),
                             (x - r * 0.6, y + r * 0.6), (x - r * 2, y), (x - r * 0.6, y - r * 0.6)], '#ffffff', 'none', 0))
    out.append(body)
    g = 10 if w > 400 else 6
    out.append(f'<rect x="{g / 2}" y="{g / 2}" width="{w - g}" height="{h - g}" fill="none" stroke="#ffffff" stroke-width="{g}"/>')
    out.append(f'<rect x="{g + 2}" y="{g + 2}" width="{w - 2 * g - 4}" height="{h - 2 * g - 4}" fill="none" stroke="{INK}" stroke-width="4"/>')
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}">'
            f'{"".join(out)}</svg>')


def sea(y, w, h, rows=4, fill=SEA, fishes=True):
    """The ocean: bright blue water with a halftone band of darker blue and rows of white wave
    curls, and a few fish."""
    d_, g_ = G.tone(fill, G.darker(fill, 0.75), 1.4, 6.0)
    out = [f'<rect x="0" y="{y}" width="{w}" height="{h - y}" fill="{fill}"/>', d_,
           f'<rect x="0" y="{y + (h - y) * 0.55:.0f}" width="{w}" height="{(h - y) * 0.45 + 1:.0f}" fill="{g_}"/>',
           line((0, y), (w, y), INK, 2.0)]
    for r in range(rows):
        yy = y + 8 + r * 14
        off = 0 if r % 2 == 0 else 14
        d = ' '.join(f'M{x},{yy} q7,-8 14,0' for x in range(-28 + off, w, 28))
        out.append(path(d, 'none', SEA_LINE, 1.8))
    if fishes and rows >= 2:
        for k in range(max(1, w // 160)):
            out.append(fish((60 + k * 160 + (k % 2) * 40, y + 22 + (k % 2) * 14), 1.6, (G.GOLD, G.MAROON, G.ROSE)[k % 3], G.GOLD))
    return ''.join(out)


def shore(x0, x1, y, h):
    """A bank of earth on one side of the sea, where a side stands."""
    return poly([(x0, y), (x1, y), (x1 + (20 if x1 > x0 else -20), h), (x0, h)], '#d99a55', INK, 1.4)


def mandara(base, h=150, w=74):
    """Mount Mandara, the churning rod: a soft blue-grey peak with lighter ridges and a gold
    outline, Vasuki wound round it as a green serpent with a gold line."""
    top = (base[0], base[1] - h)
    out = [poly([(base[0] - w / 2, base[1]), top, (base[0] + w / 2, base[1])], '#8fa6c4', INK, 1.4)]
    _d, _g = G.tone('#6c84a6', '#3e5578', 1.3, 5.0)
    out.append(_d + poly([(base[0] + 2, base[1]), top, (base[0] + w / 2, base[1])], _g, 'none', 0))
    for k in range(1, 5):
        a = lerp((base[0] - w / 2, base[1]), top, k / 5)
        out.append(path(f'M{a[0]:.1f},{a[1]:.1f} l{6 + k:.1f},{-6:.1f} l{5:.1f},{4:.1f}', 'none', '#ffffff', 1.4))
    out.append(pline([(base[0] - w / 2, base[1]), top, (base[0] + w / 2, base[1])], INK, 1.6))
    for k in range(1, 6):
        t = k / 6
        a = lerp((base[0] - w / 2, base[1]), top, t)
        b = lerp((base[0] + w / 2, base[1]), top, t)
        d = f'M{a[0]:.1f},{a[1]:.1f} Q{(a[0] + b[0]) / 2:.1f},{a[1] + 8:.1f} {b[0]:.1f},{b[1]:.1f}'
        out.append(path(d, 'none', INK, 6) + path(d, 'none', G.GREEN, 4) + path(d, 'none', G.GOLD, 1.0))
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
    """A white crescent moon, with a sleepy face when face is set."""
    out = [circle(c, r, '#fff6c8', INK, 1.2)]
    out.append(f'<circle cx="{c[0] + r * phase * 1.25:.1f}" cy="{c[1] - r * 0.1:.1f}" r="{r * 0.92:.1f}" fill="{sky}"/>')
    if face:
        out.append(path(f'M{c[0] - r * 0.6:.1f},{c[1] - 3:.1f} q3,3 6,0', 'none', INK, 1.3)
                   + dot((c[0] - r * 0.5, c[1] + 6), 1.4, VERM))
    return ''.join(out)


def rays(c, r0, r1, n=16, color=YEL, sw=1.4, a0=0, a1=360):
    """Pointed Gond rays between radii r0 and r1."""
    out = []
    step = (a1 - a0) / n
    for k in range(n + 1):
        a = a0 + step * k
        out.append(poly([polar(c, a - step * 0.25, r0), polar(c, a, r1), polar(c, a + step * 0.25, r0)], color, INK, 0.7))
    return ''.join(out)


def rising_glow(c, w=110):
    """The churned foam under whatever rises from the sea: a cream oval with a beaded edge."""
    return (ellipse(c, w / 2, 10, CREAM, INK, 1.1)
            + ellipse((c[0], c[1]), w / 2 - 5, 6, 'none', G.GOLD, 1.4, 'stroke-dasharray="1 4" stroke-linecap="round"'))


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
    """A figure seated cross-legged, as Gond paints a god or a sage."""
    skin = skin or G.DEVA_SKIN
    out = [shape([(-18, 0), (18, 0), (8, -14), (-8, -14)], accent, 'dots', CREAM, VERM, 1.3, 2.4, 0.9)]
    out.append(shape([(-8, -14), (8, -14), (11, -32), (6, -36), (-6, -36), (-11, -32)], fill or YEL, 'dash', VERM, None, 1.3, s=0.8))
    out.insert(0, circle((0.5, -47), 12, 'none', G.GOLD, 2.2))
    out.append(G.gold_path('M-6,-35 Q0,-28 6,-35', 1.4) + G.bead_row((-5.5, -34), (5.5, -34), 6, 0.8))
    out.append(line((0, -36), (0, -39), INK, 3.6) + line((0, -36), (0, -39), skin, 2))
    out.append(circle((-5, -49), 4, G.HAIR, INK, 1) + circle((0.5, -46), 7, skin, INK, 1.3))
    out.append(path('M-6.5,-46 C-6.5,-53 7,-54 7.5,-48 C3,-50 -1,-49 -3,-45 Z', G.HAIR, 'none', 0))
    out.append(G.gold_poly([(-5.5, -51), (6.5, -51), (5, -57), (0.5, -64), (-4, -57)]) + circle((0.5, -55.5), 1.4, G.MAROON, INK, 0.5))
    out.append(ellipse((3.2, -46.6), 2, 1.2, CREAM, INK, 0.6) + dot((3.6, -46.6), 0.8) + G.gold_dot((-1, -42.5), 1.1))
    return group(''.join(out), c[0], c[1], s), (c[0], c[1] - 46 * s)


def lotus_seat(c, w=60, color=LOTUS):
    out = []
    for k in range(-3, 4):
        x = c[0] + k * w / 7
        out.append(path(f'M{x - 7:.1f},{c[1]:.1f} Q{x:.1f},{c[1] - 18 - abs(3 - abs(k)) * 2:.1f} {x + 7:.1f},{c[1]:.1f} Z',
                        MAG if k % 2 else color, INK, 1.1))
        out.append(dot((x, c[1] - 6 - abs(3 - abs(k))), 0.9, CREAM))
    out.append(ellipse((c[0], c[1] + 2), w / 2 + 4, 5, LEAF, INK, 1))
    return ''.join(out)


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
    """Halahala rises: a dark whirl of poison, spotted and sour green, climbing out of the sea."""
    body = scene_base(night=True)
    c = (420, 316)
    body += ellipse(c, 150, 18, pat('dots', POISON, PLUM, 1.6), INK, 1.4)
    for k in range(9):
        y = c[1] - 20 - k * 28
        rx = 40 + k * 6
        d = f'M{c[0] - rx:.1f},{y:.1f} q{rx:.1f},-20 {2 * rx:.1f},0 q{-rx:.1f},22 {-2 * rx:.1f},0'
        body += path(d, pat('dots', PLUM, POISON, 1.4) if k % 2 else pat('dots', POISON_D, POISON, 1.4), INK, 1.4)
    for k in range(14):
        p = (c[0] + math.sin(k * 1.7) * 60, c[1] - 30 - k * 18)
        body += circle(p, 2.4, POISON, INK, 0.6)
    return card(720, 440, NIGHT_SKY, body, night=True, seed=3)


def chapter_3_end():
    """Shiva drinks the poison: seated on the snowy peaks, the stream of poison into his throat,
    which turns blue; devas and asuras small below."""
    body = sea(360, 720, 440)
    for x, h in ((180, 170), (360, 230), (540, 190), (640, 120)):
        body += poly([(x - 120, 360), (x, 360 - h), (x + 120, 360)], pat('lines', '#7c8aa8', '#5d6a88', 1.4), INK, 1.6)
        body += poly([(x - 30, 360 - h + 52), (x, 360 - h), (x + 30, 360 - h + 52), (x + 10, 360 - h + 42), (x - 6, 360 - h + 50)],
                     SNOW, INK, 1)
    c = (360, 206)
    body += rays((c[0], c[1] - 100), 60, 84, 22, YEL, 1.6)
    s, head = seated(c, 2.8, fill=TURQ, accent=LEAF, skin='#7fa7d8')
    body += s
    body += moon((head[0] + 8, head[1] - 18), 5, sky='#7fa7d8')
    stream = f'M{head[0] + 14:.1f},{head[1] + 10:.1f} C470,190 560,300 600,350'
    body += path(stream, 'none', INK, 12) + path(stream, 'none', POISON_D, 9) + path(stream, 'none', POISON, 3, 'stroke-dasharray="2 4"')
    body += circle((head[0], head[1] + 16), 5, BLUE, INK, 1.2)
    body += ellipse((610, 362), 40, 8, pat('dots', POISON, PLUM, 1.4), INK, 1.2)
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
    from comic import asura as S
    from comic import camp as W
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
    """Vishnu's discus: a turning yellow wheel with pointed blades."""
    out = []
    for k in range(12):
        out.append(poly([polar(c, k * 30 - 6, r), polar(c, k * 30, r + 7), polar(c, k * 30 + 6, r)], VERM, INK, 0.8))
    out.append(blob(c, r, r, YEL, 'dots', VERM, sw=1.5))
    out.append(circle(c, r * 0.4, TURQ, INK, 1.2))
    for k in range(12):
        out.append(line(polar(c, k * 30, r * 0.4), polar(c, k * 30, r), INK, 0.9))
    return ''.join(out)


def svarbhanu():
    """Svarbhanu unmasked: the sun and moon point him out, and the chakra stops him."""
    body = f'<rect x="0" y="330" width="720" height="110" fill="{pat("dots", EARTH, EARTH_D, 1.6)}"/>'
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
    body = f'<rect x="0" y="330" width="720" height="110" fill="{pat("dots", EARTH, EARTH_D, 1.6)}"/>'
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
    """The devas win: Mohini pours amrita for the devas in a line, Lakshmi on her lotus behind."""
    body = sea(300, 720, 440, 2)
    body += f'<rect x="0" y="350" width="720" height="90" fill="{pat("dots", EARTH, EARTH_D, 1.6)}"/>'
    body += sun((100, 80), 26)
    body += lotus_seat((470, 300), 110) + group(seated((0, 0), 1.0, YEL, LOTUS)[0], 470, 292, 1.9)
    body += gond_woman((170, 402), 1.8, LOTUS)
    body += K.amrita_pot((214, 312), 1.2)
    body += path('M222,312 q12,10 18,30', 'none', TURQ, 1.8, extra='stroke-dasharray="2 3"')
    body += crowd((260, 402), 6, 'deva', 1.0)
    return card(720, 440, DAY, body)


def defeat():
    """The asuras keep the amrita: they raise the pot and Durjaya stands over the devas."""
    body = sea(300, 720, 440, 2)
    body += f'<rect x="0" y="350" width="720" height="90" fill="{pat("dots", PLUM, NIGHT, 1.6)}"/>'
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
    """Lakshmi rises on her lotus, a lotus in each hand (a small beat card)."""
    body = sea(150, 340, 210, 3)
    body += lotus_seat((170, 160), 90)
    s, head = seated((170, 150), 1.6, YEL, LOTUS)
    body += s
    for x in (130, 210):
        body += line((x, 120), (x, 92), LEAF_D, 1.6) + path(f'M{x - 6},{92} Q{x},{78} {x + 6},{92} Z', LOTUS, INK, 1)
    body += rays((170, 72), 18, 26, 10, YEL, 1.2, 180, 360)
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
