"""Warli story cards for Churn of Ages: the 14 pictures shown when a chapter opens, a treasure
rises or the campaign ends, drawn as Warli wall paintings.

Each card is the Pattachitra card's scene in Warli's language: white figures and motifs on
red-brown earth (darker earth with white dots for night), a border of triangles and dots,
Mount Mandara as a banded triangle with Vasuki wound round it, devas in white with saffron,
asuras in charcoal. Same sizes as the Pattachitra cards: 720 x 440, and 340 x 210 for the two
small beat cards.
"""
import math

from warli import chapters as K
from warli import fighters as F
from warli.base import (CHAR, CHAR_L, GERU, GERU_D, GERU_DD, GERU_L, GERU_LL, GREEN, SAFFRON, WHITE, circle, dot,
                        ellipse, figure, group, head_top, lerp, line, path, pline, polar, poly, sun, tree, zigzag)

NIGHT = '#3b1b11'
DUSK = '#6b2a14'
LOTUS = '#e98a8a'


def card(w, h, sky, body, night=False, seed=1):
    """A card: earth ground, a border of triangles and dots, and white dots for stars at night."""
    out = [f'<rect width="{w}" height="{h}" fill="{sky}"/>']
    if night:
        for k in range(40):
            x = (k * 97 + seed * 31) % (w - 40) + 20
            y = (k * 53 + seed * 17) % int(h * 0.5) + 18
            out.append(dot((x, y), 1.1 + (k % 3) * 0.4))
    out.append(body)
    b = 14
    out.append(f'<rect x="{b / 2}" y="{b / 2}" width="{w - b}" height="{h - b}" fill="none" stroke="{GERU_DD}" stroke-width="{b}"/>')
    out.append(zigzag((b, b + 3), (w - b, b + 3), 4, int(w / 12), 1.2))
    out.append(zigzag((b, h - b - 1), (w - b, h - b - 1), -4, int(w / 12), 1.2))
    for x in range(10, w, 14):
        out.append(dot((x, 7), 1.3) + dot((x, h - 7), 1.3))
    for y in range(10, h, 14):
        out.append(dot((7, y), 1.3) + dot((w - 7, y), 1.3))
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}">{"".join(out)}</svg>'


def sea(y, w, h, rows=4, fill=GERU_D):
    """The ocean of milk as rows of white waves."""
    out = [f'<rect x="0" y="{y}" width="{w}" height="{h - y}" fill="{fill}"/>']
    for r in range(rows):
        yy = y + 8 + r * 14
        off = 0 if r % 2 == 0 else 14
        d = ' '.join(f'M{x},{yy} q7,-8 14,0 q7,8 14,0' for x in range(-28 + off, w, 28))
        out.append(path(d, 'none', WHITE, 1.2))
    return ''.join(out)


def shore(x0, x1, y, h):
    """A bank of earth on one side of the sea, where a side stands."""
    return poly([(x0, y), (x1, y), (x1 + (20 if x1 > x0 else -20), h), (x0, h)], GERU, WHITE, 1.4)


def mandara(base, h=150, w=74):
    """Mount Mandara, the churning rod: a tall triangle banded in white, Vasuki wound round it."""
    top = (base[0], base[1] - h)
    out = [poly([(base[0] - w / 2, base[1]), top, (base[0] + w / 2, base[1])], GERU_L, WHITE, 1.6)]
    for k in range(1, 6):
        t = k / 6
        a = lerp((base[0] - w / 2, base[1]), top, t)
        b = lerp((base[0] + w / 2, base[1]), top, t)
        out.append(line(a, b, WHITE, 1))
        out.append(path(f'M{a[0]:.1f},{a[1]:.1f} Q{(a[0] + b[0]) / 2:.1f},{a[1] + 8:.1f} {b[0]:.1f},{b[1]:.1f}', 'none', WHITE, 3.4))
        for j in (0.3, 0.5, 0.7):
            p = lerp(a, b, j)
            out.append(dot((p[0], p[1] + 5), 1, GERU_DD))
    return ''.join(out)


def crowd(at, n, kind='deva', s=0.9, flip=False, pose='idle'):
    """A row of figures: devas in white and saffron with spears, asuras in charcoal with horns."""
    out = []
    for k in range(n):
        x = at[0] + (k * -26 if flip else k * 26)
        y = at[1] + (k % 2) * 3
        if kind == 'deva':
            body = F.guardian(pose)
        else:
            body = F.danava('attack' if pose == 'attack' else 'idle')
        out.append(group(body, x, y, s, flip=flip))
    return ''.join(out)


def moon(c, r=16, phase=0.55, face=False):
    out = [circle(c, r, WHITE, WHITE, 1)]
    out.append(circle((c[0] + r * phase * 1.3, c[1] - r * 0.15), r * 0.95, 'none', 'none', 0))
    out.append(f'<circle cx="{c[0] + r * phase * 1.25:.1f}" cy="{c[1] - r * 0.1:.1f}" r="{r * 0.92:.1f}" fill="{NIGHT}"/>')
    if face:
        out.append(path(f'M{c[0] - r * 0.55:.1f},{c[1] - 2:.1f} q3,3 6,0', 'none', GERU_DD, 1.2))
    return ''.join(out)


def rays(c, r0, r1, n=16, color=SAFFRON, sw=1.4, a0=0, a1=360):
    return ''.join(line(polar(c, a0 + (a1 - a0) * k / n, r0), polar(c, a0 + (a1 - a0) * k / n, r1), color, sw) for k in range(n + 1))


def rising_glow(c, w=110):
    """The white churned foam under whatever rises from the sea."""
    return ellipse(c, w / 2, 10, WHITE, WHITE, 1, extra='opacity="0.9"') + ellipse((c[0], c[1] - 2), w / 2 - 12, 6, 'none', GERU_DD, 0.8)


def scene_base(night=False, sky=None, left_n=3, right_n=3, mountain=True, sea_y=310):
    """The shared layout of a rising: the sea, the two shores, devas left, asuras right, Mandara."""
    out = [sea(sea_y, 720, 440)]
    out.append(shore(14, 120, sea_y, 426) + shore(706, 600, sea_y, 426))
    if mountain:
        out.append(mandara((150, sea_y + 6)))
    out.append(crowd((34, 372), left_n, 'deva'))
    out.append(crowd((686, 372), right_n, 'asura', flip=True))
    return ''.join(out)


def warli_woman(c, s=1.0, sari=SAFFRON, pose='idle', fill=WHITE):
    """A Warli woman: the triangle body with a long skirt, a bun, arms free."""
    hip, sh = -30, -50
    out = []
    out.append(poly([(-14, 0), (14, 0), (0, hip)], sari, WHITE, 1.4))
    out.append(poly([(-10, sh), (10, sh), (0, hip)], fill, WHITE, 1.4))
    if pose == 'dance':
        out.append(pline([(-9, sh + 1), (-18, sh - 6), (-22, sh - 16)], WHITE, 1.8))
        out.append(pline([(9, sh + 1), (18, sh + 6), (26, sh + 2)], WHITE, 1.8))
    else:
        out.append(pline([(-9, sh + 1), (-13, sh + 10), (-12, sh + 18)], WHITE, 1.8))
        out.append(pline([(9, sh + 1), (14, sh + 8), (16, sh + 4)], WHITE, 1.8))
    out.append(line((0, sh), (0, sh - 3), WHITE, 2))
    out.append(circle((0, sh - 9), 6, fill, WHITE, 1.4) + circle((5, sh - 14), 3, fill, WHITE, 1.2))
    return group(''.join(out), c[0], c[1], s)


def seated(c, s=1.0, fill=WHITE, accent=SAFFRON):
    """A figure seated cross-legged, as Warli paints a god or a sage."""
    out = [poly([(-18, 0), (18, 0), (0, -14)], accent, WHITE, 1.4)]
    out.append(poly([(-12, -36), (12, -36), (0, -14)], fill, WHITE, 1.4))
    out.append(line((0, -36), (0, -39), WHITE, 2) + circle((0, -46), 7, fill, WHITE, 1.4))
    return group(''.join(out), c[0], c[1], s), (c[0], c[1] - 46 * s)


def lotus_seat(c, w=60, color=LOTUS):
    out = []
    for k in range(-3, 4):
        x = c[0] + k * w / 7
        out.append(path(f'M{x - 7:.1f},{c[1]:.1f} Q{x:.1f},{c[1] - 18 - abs(3 - abs(k)) * 2:.1f} {x + 7:.1f},{c[1]:.1f} Z', color, WHITE, 1.1))
    out.append(ellipse((c[0], c[1] + 2), w / 2 + 4, 5, GERU_DD, WHITE, 1))
    return ''.join(out)


# ---------------------------------------------------------------- the cards

def chapter_2():
    """Uchchaihshravas rises: the seven-headed horse leaping from the foam under a crescent moon."""
    body = scene_base(night=True)
    body += moon((90, 60), 16)
    c = (430, 300)
    body += rising_glow((c[0], c[1] + 12), 140)
    body += rays((c[0] + 50, c[1] - 120), 46, 64, 22, SAFFRON, 1.6, 180, 360)
    body += group(K.seven_headed_horse((0, 0)), c[0] - 20, c[1], 2.0)
    return card(720, 440, NIGHT, body, night=True, seed=2)


def chapter_3():
    """Halahala rises: a black whirl of poison climbing out of the sea."""
    body = scene_base(night=True)
    c = (420, 316)
    body += ellipse(c, 150, 18, '#2a1622', GREEN, 1.4)
    for k in range(9):
        y = c[1] - 20 - k * 28
        rx = 40 + k * 6
        body += path(f'M{c[0] - rx:.1f},{y:.1f} q{rx:.1f},{-20:.1f} {2 * rx:.1f},0 q{-rx:.1f},{22:.1f} {-2 * rx:.1f},0', '#2a1622', GREEN if k % 2 else WHITE, 1.4)
    for k in range(14):
        p = (c[0] + math.sin(k * 1.7) * 60, c[1] - 30 - k * 18)
        body += dot(p, 2.2, GREEN)
    return card(720, 440, NIGHT, body, night=True, seed=3)


def chapter_3_end():
    """Shiva drinks the poison: seated on the snowy peaks, the stream of poison into his throat,
    which glows; devas and asuras small below."""
    body = sea(360, 720, 440)
    for x, h in ((180, 170), (360, 230), (540, 190), (640, 120)):
        body += poly([(x - 120, 360), (x, 360 - h), (x + 120, 360)], GERU_L, WHITE, 1.6)
        body += poly([(x - 30, 360 - h + 52), (x, 360 - h), (x + 30, 360 - h + 52), (x + 10, 360 - h + 42), (x - 6, 360 - h + 50)], WHITE, WHITE, 1)
    c = (360, 206)
    body += rays((c[0], c[1] - 100), 60, 84, 22, SAFFRON, 1.6)
    s, head = seated(c, 2.8)
    body += s
    body += path(f'M{head[0] - 6:.1f},{head[1] - 14:.1f} q6,-10 12,0', 'none', WHITE, 2) + moon((head[0] + 8, head[1] - 18), 5)
    body += path(f'M{head[0] + 14:.1f},{head[1] + 10:.1f} C470,190 560,300 600,350', 'none', '#2a1622', 10)
    body += path(f'M{head[0] + 14:.1f},{head[1] + 10:.1f} C470,190 560,300 600,350', 'none', GREEN, 2.4)
    body += circle((head[0], head[1] + 16), 5, '#5b7fb5', WHITE, 1.2)
    body += ellipse((610, 362), 40, 8, '#2a1622', GREEN, 1.2)
    body += crowd((40, 400), 2, 'deva', 0.7) + crowd((680, 400), 2, 'asura', 0.7, flip=True)
    return card(720, 440, NIGHT, body, night=True, seed=4)


def chapter_4():
    """Airavata rises: the white elephant stepping out of the foam under the sun, trunk raised."""
    body = scene_base()
    body += sun((600, 70), 22, SAFFRON)
    c = (440, 312)
    body += rising_glow((c[0], c[1] + 6), 180)
    body += group(F.airavata('trumpet'), c[0], c[1], 1.9)
    return card(720, 440, GERU, body)


def chapter_4_stockade():
    """The asuras ring Airavata with a stockade: the iso camp scene, as on the raid map."""
    from camp_art import P
    from warli import asura as S
    from warli import camp as W
    items = []
    ox, oy, sc = 360, 120, 1.4

    def at(gx, gy, svg, depth):
        x, y = P(gx, gy)
        items.append((depth, f'<g transform="translate({ox + x * sc:.1f} {oy + y * sc:.1f}) scale({sc})">{svg}</g>'))
    ground = [P(0, 0), P(9, 0), P(9, 9), P(0, 9)]
    base = poly([(ox + x * sc, oy + y * sc) for x, y in ground], GERU_D, WHITE, 2)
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
    body = sea(0, 720, 440, 0, DUSK) + base + ''.join(s for _, s in sorted(items))
    return card(720, 440, DUSK, body)


def chapter_5():
    """The Kaustubha gem and Parijata rise: the gem in a shaft of light, the flowering tree beside."""
    body = scene_base()
    g = (300, 200)
    body += poly([(g[0] - 26, 40), (g[0] + 26, 40), (g[0] + 60, 312), (g[0] - 60, 312)], '#c66a3c', 'none', 0, extra='opacity="0.5"')
    body += rising_glow((g[0], 318), 120) + F.gem(g, 34) + rays(g, 44, 58, 12, SAFFRON, 1.8)
    body += rising_glow((470, 318), 140) + group(K.wish_tree((0, 0), 80, 36, bloom=True), 470, 318, 2.6)
    return card(720, 440, GERU, body)


def chapter_6():
    """Kalpavriksha rises: the wish-fulfilling tree, hung with fruit, under the sun."""
    body = scene_base(mountain=False)
    body += mandara((600, 316))
    body += sun((90, 70), 22, SAFFRON)
    body += rising_glow((380, 318), 200) + group(K.wish_tree((0, 0), 100, 44), 380, 318, 2.6)
    return card(720, 440, GERU, body)


def chapter_7():
    """Dhanvantari rises holding the pot of amrita, in a burst of light."""
    body = scene_base(mountain=False)
    body += mandara((600, 316))
    c = (360, 300)
    body += rays((c[0], c[1] - 120), 60, 240, 28, SAFFRON, 1.2)
    body += rising_glow((c[0], c[1] + 14), 160)
    fig, (hb, hf) = figure('idle', WHITE, SAFFRON, s=3.4, arms=[((-8, -37), (-14, -30), (-16, -40)), ((8, -37), (16, -30), (18, -36))])
    body += group(fig, c[0], c[1])
    body += K.amrita_pot((c[0] + hf[0] + 8, c[1] + hf[1] + 10), 2.0)
    body += rays((c[0], c[1] + head_top(3.4) + 10), 22, 34, 12, SAFFRON, 1.6, 180, 360)
    return card(720, 440, GERU, body)


def sudarshana(c, r=16):
    out = [circle(c, r, SAFFRON, WHITE, 1.6), circle(c, r * 0.4, GERU_DD, WHITE, 1.2)]
    for k in range(12):
        out.append(line(polar(c, k * 30, r * 0.4), polar(c, k * 30, r), WHITE, 1))
        out.append(poly([polar(c, k * 30 - 6, r), polar(c, k * 30, r + 6), polar(c, k * 30 + 6, r)], SAFFRON, WHITE, 0.8))
    return ''.join(out)


def svarbhanu():
    """Svarbhanu unmasked: the sun and moon point him out, and the chakra stops him."""
    body = f'<rect x="0" y="330" width="720" height="110" fill="{GERU_D}"/>'
    body += sun((110, 90), 26, SAFFRON) + moon((600, 80), 22)
    body += path('M140,100 Q250,140 360,180', 'none', WHITE, 1.2, extra='stroke-dasharray="3 5"')
    body += path('M580,100 Q470,140 380,180', 'none', WHITE, 1.2, extra='stroke-dasharray="3 5"')
    body += sudarshana((370, 190))
    body += group(F.durjaya('idle'), 360, 380, 1.3)
    body += crowd((60, 390), 3, 'deva')
    body += warli_woman((560, 390), 1.4)
    return card(720, 440, NIGHT, body, night=True, seed=9)


def mohini():
    """Mohini's dance: she dances with the pot while the asuras stand spellbound."""
    body = f'<rect x="0" y="330" width="720" height="110" fill="{GERU_D}"/>'
    body += sun((110, 80), 24, SAFFRON)
    body += crowd((60, 392), 3, 'deva')
    body += warli_woman((330, 392), 2.2, LOTUS, 'dance')
    body += K.amrita_pot((330 + 26 * 2.2 + 4, 392 - 48 * 2.2), 1.2)
    for k in range(4):
        x = 470 + k * 52
        body += group(F.danava('idle'), x, 392, 1.0)
        c = (x, 392 + head_top() - 10)
        body += path(f'M{c[0] - 7:.1f},{c[1]:.1f} a7,3 0 1 1 14,0 a4,2 0 1 1 -8,0', 'none', LOTUS, 1.4)
    for x, y in ((240, 160), (420, 140), (520, 200)):
        body += path(f'M{x},{y} q4,-8 8,0 q4,8 8,0', 'none', LOTUS, 1.4)
    return card(720, 440, DUSK, body)


def victory():
    """The devas win: Mohini pours amrita for the devas in a line, Lakshmi on her lotus behind."""
    body = sea(300, 720, 440, 2)
    body += f'<rect x="0" y="350" width="720" height="90" fill="{GERU}"/>'
    body += sun((100, 80), 26, SAFFRON)
    body += lotus_seat((470, 300), 110) + group(seated((0, 0), 1.0, WHITE, LOTUS)[0], 470, 292, 1.9)
    body += warli_woman((170, 402), 1.8, LOTUS)
    body += K.amrita_pot((214, 312), 1.2)
    body += path('M222,312 q12,10 18,30', 'none', WHITE, 1.4, extra='stroke-dasharray="2 3"')
    body += crowd((260, 402), 6, 'deva', 1.0)
    return card(720, 440, GERU, body)


def defeat():
    """The asuras keep the amrita: they raise the pot and Durjaya stands over the devas."""
    body = sea(300, 720, 440, 2)
    body += f'<rect x="0" y="350" width="720" height="90" fill="{GERU_D}"/>'
    body += mandara((150, 306))
    body += crowd((40, 404), 3, 'deva', 1.0)
    for k, x in enumerate((420, 500)):
        body += group(F.danava('attack'), x, 404, 1.1)
    body += K.amrita_pot((462, 300), 1.6)
    body += group(F.durjaya('attack'), 620, 404, 1.0)
    return card(720, 440, '#5a2a1c', body)


def chandra():
    """Chandra, the moon, rises from the sea (a small beat card)."""
    body = sea(150, 340, 210, 3)
    body += moon((170, 92), 40, 0.5, face=True)
    return card(340, 210, NIGHT, body, night=True, seed=13)


def lakshmi():
    """Lakshmi rises on her lotus, a lotus in each hand (a small beat card)."""
    body = sea(150, 340, 210, 3)
    body += lotus_seat((170, 160), 90)
    s, head = seated((170, 150), 1.6, WHITE, LOTUS)
    body += s
    for x in (130, 210):
        body += line((x, 120), (x, 92), WHITE, 1.2) + path(f'M{x - 6},{92} Q{x},{78} {x + 6},{92} Z', LOTUS, WHITE, 1)
    body += rays((170, 72), 18, 26, 10, SAFFRON, 1.2, 180, 360)
    return card(340, 210, GERU, body)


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
