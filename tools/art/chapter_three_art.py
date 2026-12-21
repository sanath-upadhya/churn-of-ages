"""Chapter three art for Churn of Ages: Halahala, the poison, the ritual grounds, tapas, the asura
champion Durjaya and his Vayavyastra, and the two story panels. Same Pattachitra style and tile
maths (56 x 28 tiles) as camp_art.py, from the approved chapter three concepts.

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
from characters import (DEVA_SKIN, ASURA_SKIN, ASURA_SKIN_D, limb, polar, arm, head, torso, skirt, shadow, legs,
                        flame, horns, hair_spiky, crown)

# The poison's palette: night indigo, bruise violet and a sick green.
VENOM_INK = '#1c1630'
VENOM_DARK = '#2e2347'
VENOM_VIOLET = '#6a4c93'
VENOM_GREEN = '#7fae3f'
VENOM_GREEN_L = '#b6d46a'
NEEL = '#3d6fb0'       # the blue of Shiva's throat
ASH = '#a9b9c9'        # ash-pale skin for the story panel
WIND = '#d9eef0'
WIND_D = '#7fb8bd'
STONE_T, STONE_L, STONE_R = '#efe2c4', '#d4bf93', '#b8a274'


def diamond(gx, gy, w=1, h=1, z=0):
    return [P(gx, gy, z), P(gx + w, gy, z), P(gx + w, gy + h, z), P(gx, gy + h, z)]


# ---------------------------------------------------------------- tapas

def diya(c, s=1.0, lit=True):
    """A clay oil lamp with a flame: the tapas icon and the ritual ground's lamps."""
    x, y = c
    out = path(f'M{f(x - 8 * s)},{f(y - 2 * s)} Q{f(x)},{f(y + 7 * s)} {f(x + 8 * s)},{f(y - 2 * s)} '
               f'L{f(x + 11 * s)},{f(y - 4.5 * s)} L{f(x + 6 * s)},{f(y - 3 * s)} Z', EARTH, INK, 1.4)
    out += ellipse((x - 0.5 * s, y - 2.4 * s), 7 * s, 2 * s, EARTH_D, sw=1)
    if lit:
        out += flame((x + 8.5 * s, y - 5 * s), 0.8 * s)
    return out


def tapas_icon(s=1.0):
    """The resource chip's icon: a lamp in a gold ring."""
    return circle((0, 0), 13 * s, OCHRE, sw=1.8) + circle((0, 0), 10 * s, CREAM, sw=1) + diya((-2 * s, 5 * s), 0.85 * s)


# ---------------------------------------------------------------- ritual grounds (2 x 2)

def _lamp_post(c, h=18, cap=GOLD):
    out = line(c, (c[0], c[1] - h), INK, 4) + line(c, (c[0], c[1] - h), cap, 2.2)
    out += diya((c[0] - 1, c[1] - h - 1), 0.55)
    return out


def ritual_ground(glow=True, flame_frame=0):
    """Deva ritual ground (yajnashala): a stepped stone platform, a square fire altar in the
    middle, lamps on the corners, and a saffron pennant at the back."""
    out = []
    base = Box(0.06, 0.06, 1.88, 1.88, 0, 5)
    out.append(base.draw(STONE_T, STONE_L, STONE_R))
    for face in 'LR':
        out.append(base.teeth(face, 0.6, 4.2, 4, RED, sw=0.8))
    step = Box(0.3, 0.3, 1.4, 1.4, 5, 8)
    out.append(step.draw('#f6ecd3', '#e0cfa6', '#c7b385'))
    for face in 'LR':
        out.append(step.dots(face, 6.5, 5, OCHRE, r=0.9))
    # Back lamps and the pennant behind the altar.
    out.append(_lamp_post(P(0.3, 0.3, 8), 16))
    out.append(_lamp_post(P(1.7, 0.3, 8), 16))
    pole_b = P(0.3, 1.7, 8)
    pt = (pole_b[0], pole_b[1] - 44)
    out.append(line(pole_b, pt, INK, 3.2) + line(pole_b, pt, '#8c6a3f', 1.6))
    sway = [0, 2, -1.5][flame_frame % 3]
    out.append(path(f'M{f(pt[0])},{f(pt[1])} L{f(pt[0] - 22)},{f(pt[1] + 5 + sway)} L{f(pt[0])},{f(pt[1] + 11)} Z', OCHRE, INK, 1.5))
    out.append(path(f'M{f(pt[0])},{f(pt[1] + 3)} L{f(pt[0] - 12)},{f(pt[1] + 5.5 + sway / 2)} L{f(pt[0])},{f(pt[1] + 8)} Z', RED, INK, 0.8))
    # The fire altar (havan kund): a stepped square pit.
    kund = Box(0.62, 0.62, 0.76, 0.76, 8, 12)
    out.append(kund.draw('#5a3a22', RED, RED_D))
    out.append(poly(diamond(0.72, 0.72, 0.56, 0.56, 12), INK, sw=1))
    c = P(1, 1, 12)
    if glow:
        out.append(ellipse((c[0], c[1] - 2), 30, 15, 'none', stroke=GOLD, sw=1.6, extra='stroke-dasharray="2 4"'))
    k = [1.0, 1.12, 0.92][flame_frame % 3]
    out.append(flame((c[0] - 5, c[1] + 1), 1.3 * k, -8))
    out.append(flame((c[0] + 5, c[1] + 1), 1.2 / k, 8))
    out.append(flame((c[0], c[1]), 1.7 * k))
    for dx, dy in ((-9, -24), (8, -30), (0, -38)):
        out.append(circle((c[0] + dx, c[1] + dy * k), 1.4, GOLD, sw=0.5))
    # Front lamps.
    out.append(_lamp_post(P(0.3, 1.7, 8), 12))
    out.append(_lamp_post(P(1.7, 1.7, 8), 14))
    return ''.join(out)


def asura_ritual_ground(flame_frame=0):
    """Asura ritual ground: a basalt platform, a fire pit ringed with horns, bowls of fire on
    tall posts and a soot banner."""
    out = []
    base = Box(0.06, 0.06, 1.88, 1.88, 0, 5)
    out.append(base.draw(S.BASALT_T, S.BASALT_L, S.BASALT_R))
    for face in 'LR':
        out.append(S.fangs(base, face, 4.8, 1.5, 4))
    out.append(S.flag(P(0.3, 1.7, 5)[0], P(0.3, 1.7, 5)[1] - 46, flame_frame % 3))
    pb = P(0.3, 1.7, 5)
    out.append(line(pb, (pb[0], pb[1] - 48), INK, 3.2) + line(pb, (pb[0], pb[1] - 48), S.IRON_D, 1.6))
    for gx, gy in ((0.3, 0.3), (1.7, 0.3)):
        b = P(gx, gy, 5)
        out.append(line(b, (b[0], b[1] - 16), INK, 3.6) + line(b, (b[0], b[1] - 16), S.IRON, 1.8))
        out.append(S.fire_bowl((b[0], b[1] - 16), 0.7))
    pit = Box(0.55, 0.55, 0.9, 0.9, 5, 9)
    out.append(pit.draw(S.SOOT_L, S.MAROON, S.MAROON_D))
    out.append(poly(diamond(0.66, 0.66, 0.68, 0.68, 9), INK, sw=1))
    c = P(1, 1, 9)
    k = [1.0, 1.15, 0.9][flame_frame % 3]
    out.append(flame((c[0] - 5, c[1]), 1.3 / k, -10))
    out.append(flame((c[0] + 6, c[1]), 1.25 * k, 10))
    out.append(flame((c[0], c[1] - 1), 1.8 * k))
    for a in (200, 250, 290, 340):
        p = (c[0] + math.cos(math.radians(a)) * 24, c[1] + math.sin(math.radians(a)) * 12 + 4)
        out.append(S.horn((p[0], p[1]), 1 if a > 270 else -1, 12, 4))
    for gx, gy in ((0.3, 1.7), (1.7, 1.7)):
        b = P(gx, gy, 5)
        out.append(line(b, (b[0], b[1] - 12), INK, 3.6) + line(b, (b[0], b[1] - 12), S.IRON, 1.8))
        out.append(S.fire_bowl((b[0], b[1] - 12), 0.6))
    return ''.join(out)


# ---------------------------------------------------------------- Halahala on the map

def poison_tile(stage='full', seed=0):
    """The overlay for one poisoned tile, drawn on the ground at tile (0, 0).
    stage: 'edge' (newly reached, thin), 'full', or 'cleansed' (gold shimmer, briefly)."""
    d = diamond(0, 0)
    out = []
    if stage == 'cleansed':
        out.append(poly(d, GOLD, stroke=OCHRE, sw=1.2, extra='fill-opacity="0.22"'))
        c = P(0.5, 0.5)
        out.append(ellipse(c, 18, 9, 'none', stroke=GOLD, sw=1.6, extra='stroke-dasharray="3 3"'))
        for dx, dy in ((-8, -8), (9, -12), (2, -18), (-14, -2), (14, -3)):
            p = (c[0] + dx, c[1] + dy)
            out.append(path(f'M{f(p[0])},{f(p[1] - 3)} L{f(p[0])},{f(p[1] + 3)} M{f(p[0] - 3)},{f(p[1])} L{f(p[0] + 3)},{f(p[1])}', 'none', GOLD, 1.3))
        return ''.join(out)
    op = 0.5 if stage == 'edge' else 0.82
    out.append(poly(d, VENOM_DARK, stroke=VENOM_INK, sw=1, extra=f'fill-opacity="{op}"'))
    # A rippled inner edge, so neighbouring tiles read as one stain rather than a grid.
    inner = [lerp(P(0.5, 0.5), p, 0.72) for p in d]
    out.append(poly(inner, VENOM_INK, stroke='none', sw=0, extra=f'fill-opacity="{op * 0.6}"'))
    rnd = [((seed * 37 + k * 53) % 100) / 100 for k in range(12)]
    n = 2 if stage == 'edge' else 4
    for k in range(n):
        u, v = 0.25 + rnd[k] * 0.5, 0.25 + rnd[k + 4] * 0.5
        p = P(u, v)
        r = 2.2 + rnd[k + 8] * 2.4
        out.append(circle(p, r, VENOM_GREEN if k % 2 == 0 else VENOM_VIOLET, stroke=VENOM_INK, sw=0.8))
        out.append(circle((p[0] - r * 0.35, p[1] - r * 0.35), r * 0.3, VENOM_GREEN_L, stroke='none', sw=0))
    # Wisps of fume rising off it.
    for k in range(1 if stage == 'edge' else 2):
        p = P(0.35 + 0.3 * k, 0.55 - 0.1 * k)
        h = 16 + rnd[k] * 8
        out.append(path(f'M{f(p[0])},{f(p[1])} q-5,{f(-h * 0.3)} 0,{f(-h * 0.55)} q5,{f(-h * 0.25)} -1,{f(-h)}', 'none',
                        VENOM_VIOLET, 2.2, extra='opacity="0.75"'))
        out.append(path(f'M{f(p[0])},{f(p[1])} q-5,{f(-h * 0.3)} 0,{f(-h * 0.55)} q5,{f(-h * 0.25)} -1,{f(-h)}', 'none',
                        VENOM_GREEN_L, 0.8, extra='opacity="0.75"'))
    return ''.join(out)


def fume_over(w, h, height=40):
    """Fumes curling over a building that stands on poison: drawn above the building sprite."""
    out = []
    for k in range(3):
        p = P(0.3 + k * (w - 0.6) / 2, h - 0.2)
        hh = height + k * 6
        d = f'M{f(p[0])},{f(p[1])} c-8,{f(-hh * 0.3)} 6,{f(-hh * 0.5)} -2,{f(-hh * 0.75)} c-6,-6 4,-10 1,{f(-hh * 0.25)}'
        out.append(path(d, 'none', VENOM_DARK, 4, extra='opacity="0.55"'))
        out.append(path(d, 'none', VENOM_GREEN_L, 1.2, extra='opacity="0.8"'))
    return ''.join(out)


def halahala_column(h=220, w=90):
    """Halahala as it rises from the ocean: a churning column of black-blue fume with serpent-like
    coils and green flecks. Base at (0, 0)."""
    out = []
    puffs = []
    for k in range(9):
        t = k / 8
        y = -t * h
        x = math.sin(t * 5.2) * w * 0.22
        r = w * (0.34 + 0.32 * t)
        puffs.append((x, y, r))
    for x, y, r in puffs:
        out.append(ellipse((x, y), r, r * 0.62, VENOM_DARK, stroke=VENOM_INK, sw=2))
    for x, y, r in puffs[::2]:
        out.append(path(f'M{f(x - r * 0.6)},{f(y)} a{f(r * 0.6)},{f(r * 0.35)} 0 1 1 {f(r * 0.9)},{f(-r * 0.1)}', 'none', VENOM_VIOLET, 2.4))
    # Serpent-like coils winding through the cloud.
    coil = [(math.sin(i / 12 * math.pi) * w * 0.42, -i / 48 * h) for i in range(49)]
    out.append(A.tube(coil, [6 - i * 0.08 for i in range(49)], VENOM_INK, band=VENOM_GREEN, band_every=4))
    for k in range(18):
        a = k * 1.7
        x = math.cos(a) * w * (0.2 + (k % 5) * 0.12)
        y = -((k * 37) % 100) / 100 * h
        out.append(circle((x, y), 2 + (k % 3), VENOM_GREEN_L if k % 2 else VENOM_GREEN, stroke=VENOM_INK, sw=0.8))
    return ''.join(out)


# ---------------------------------------------------------------- Durjaya, the asura champion

def gada(hand, ang, ln=20):
    """A mace: an iron shaft with a ribbed round head."""
    a = polar(hand, ang + 180, 4)
    b = polar(hand, ang, ln)
    out = line(a, b, INK, 3.6) + line(a, b, S.COPPER, 2)
    out += circle(b, 6, S.IRON, sw=1.5)
    for k in range(4):
        out += line(polar(b, ang + 45 + k * 90, 2), polar(b, ang + 45 + k * 90, 6), INK, 0.9)
    out += circle(polar(b, ang, 6.5), 1.6, S.IRON_D, sw=0.8)
    return out


def wind_orb(c, r=7, spin=0):
    """The Vayavyastra held in the hand: a small whirl of wind."""
    out = circle(c, r, WIND, stroke=WIND_D, sw=1.3, extra='fill-opacity="0.7"')
    for k in range(3):
        a = spin + k * 120
        p1 = polar(c, a, r * 0.2)
        p2 = polar(c, a + 70, r * 0.95)
        out += path(f'M{f(p1[0])},{f(p1[1])} Q{f(polar(c, a + 40, r * 0.75)[0])},{f(polar(c, a + 40, r * 0.75)[1])} {f(p2[0])},{f(p2[1])}', 'none', TEAL, 1.4)
    return out


def durjaya(pose='idle'):
    """The asura champion, drawn 1.3x the size of a troop, like Vira: green skin, horns, an iron
    crown, maroon armour trimmed in bone, a mace in one hand and the wind astra in the other."""
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 3, 'astra': 1}[pose]
    out = [shadow(15)]
    g = []
    hip, sh = -20, -37
    hc = (3, sh - 9.5)
    # Dark mantle flaring behind.
    g.append(path(f'M-5,{sh + 2} C-18,{sh + 5} -22,{sh + 16} -17,{sh + 27} C-13,{sh + 20} -10,{sh + 13} -4,{sh + 8} Z', S.SOOT, INK, 1.5))
    g.append(path(f'M-17,{sh + 27} l-2,3 M-17,{sh + 27} l1,3.5', 'none', S.EMBER, 1.2))
    bl, fl, feet = legs(hip, step, ASURA_SKIN, 5.4)
    # Back arm: the wind astra.
    if pose == 'astra':
        ab, _, hb = arm((-3, sh + 3), -135, -70, 7, 7, ASURA_SKIN, 5.4)
    else:
        ab, _, hb = arm((-3, sh + 3), 115, 85, 7, 6, ASURA_SKIN, 5.4)
    g.append(ab)
    if pose != 'astra':
        g.append(wind_orb((hb[0], hb[1] + 1), 4.5))
    g += [bl, fl, feet]
    g.append(skirt(hip, 7, 8, -8, S.MAROON, S.BONE))
    g.append(torso(hip, sh, 7.5, 8.5, ASURA_SKIN, armor=S.MAROON, armor_trim=S.BONE))
    g.append(hair_spiky(hc))
    g.append(head(hc, ASURA_SKIN, 'danava'))
    g.append(horns(hc))
    g.append(crown(hc, 9, S.IRON, S.EMBER))
    if pose == 'astra':
        g.append(wind_orb((hb[0] + 3, hb[1] - 13), 10, 30))
        for k in range(3):
            a = -150 + k * 40
            p1, p2 = polar((hb[0] + 3, hb[1] - 13), a, 13), polar((hb[0] + 3, hb[1] - 13), a + 25, 19)
            g.append(path(f'M{f(p1[0])},{f(p1[1])} Q{f(polar((hb[0] + 3, hb[1] - 13), a + 10, 18)[0])},{f(polar((hb[0] + 3, hb[1] - 13), a + 10, 18)[1])} {f(p2[0])},{f(p2[1])}', 'none', WIND_D, 1.3))
    # Front arm: the mace.
    if pose == 'attack':
        fa, _, fh = arm((7, sh + 3), -40, -15, 6, 6, ASURA_SKIN, 5.4)
        ang = 20
    else:
        fa, _, fh = arm((7, sh + 3), 70, 10, 6, 6, ASURA_SKIN, 5.4)
        ang = -60
    g.append(gada(fh, ang, 20))
    g.append(fa)
    g.append(circle(lerp((7, sh + 3), fh, 0.45), 1.8, S.BONE, sw=0.8))
    out.append('<g transform="scale(1.3)">' + ''.join(g) + '</g>')
    return ''.join(out)


def vayavyastra(frame):
    """Vayavyastra's gust on the ground, 3 frames: a spinning knot, a wide whirl that throws
    troops back, and dust settling."""
    out = []
    rx = [12, 40, 46][frame]
    ry = rx / 2
    if frame == 0:
        out.append(ellipse((0, 0), rx, ry, WIND, stroke=WIND_D, sw=2, extra='fill-opacity="0.75"'))
        out.append(wind_orb((0, -10), 9, 20))
        for k in range(6):
            p1, p2 = polar((0, -6), k * 60, 11), polar((0, -6), k * 60 + 30, 17)
            out.append(path(f'M{f(p1[0])},{f(p1[1])} L{f(p2[0])},{f(p2[1])}', 'none', TEAL, 1.6))
        return ''.join(out)
    if frame == 1:
        out.append(ellipse((0, 0), rx, ry, WIND, stroke=WIND_D, sw=2.4, extra='fill-opacity="0.35"'))
        # Spiral arms sweeping outward.
        for k in range(4):
            pts_ = []
            for i in range(14):
                a = math.radians(k * 90 + i * 22)
                r = 4 + i * 2.6
                pts_.append((math.cos(a) * r, math.sin(a) * r * 0.5 - i * 0.6))
            out.append(pline(pts_, WIND_D, 3.4) + pline(pts_, CONCH, 1.4))
        # Leaves and grit flung out.
        for k in range(9):
            a = math.radians(k * 40 + 10)
            p = (math.cos(a) * rx * 0.95, math.sin(a) * ry * 0.95 - 6)
            out.append(f'<ellipse cx="{f(p[0])}" cy="{f(p[1])}" rx="3.2" ry="1.4" fill="{LEAF if k % 2 else EARTH}" stroke="{INK}" stroke-width="0.7" transform="rotate({k * 40} {f(p[0])} {f(p[1])})"/>')
        return ''.join(out)
    out.append(ellipse((0, 0), rx, ry, '#cdb98f', stroke=INK, sw=1.6, extra='fill-opacity="0.3"'))
    for k in range(6):
        a = math.radians(k * 60 + 15)
        p = (math.cos(a) * rx * 0.7, math.sin(a) * ry * 0.7)
        out.append(path(f'M{f(p[0] - 6)},{f(p[1])} q6,-5 12,0', 'none', '#a39a8a', 1.4, extra='opacity="0.75"'))
    return ''.join(out)


# ---------------------------------------------------------------- story panels

def _frame(w, h, inner_fill):
    out = [f'<rect x="0" y="0" width="{w}" height="{h}" fill="{RED}"/>',
           f'<rect x="16" y="16" width="{w - 32}" height="{h - 32}" fill="{OCHRE}" stroke="{INK}" stroke-width="2"/>']
    for i in range(int((w - 32) / 16)):
        x = 16 + i * 16
        out.append(poly([(x, 24), (x + 16, 24), (x + 8, 16)], RED, sw=0.8))
        out.append(poly([(x, h - 24), (x + 16, h - 24), (x + 8, h - 16)], RED, sw=0.8))
    for i in range(int((h - 32) / 16)):
        y = 16 + i * 16
        out.append(poly([(24, y), (24, y + 16), (16, y + 8)], RED, sw=0.8))
        out.append(poly([(w - 24, y), (w - 24, y + 16), (w - 16, y + 8)], RED, sw=0.8))
    x0, y0, iw, ih = 24, 24, w - 48, h - 48
    out.append(f'<rect x="{x0}" y="{y0}" width="{iw}" height="{ih}" fill="{inner_fill}" stroke="{INK}" stroke-width="3"/>')
    return out, (x0, y0, iw, ih)


def _sea(x0, iw, top, rows=4, fill=MILK, wave='#7f97ad', bottom=600):
    g = [f'<rect x="{x0}" y="{top}" width="{iw}" height="{bottom}" fill="{fill}"/>']
    for r in range(rows):
        yy = top + 8 + r * 22
        for i in range(int(iw / 28) + 2):
            xx = x0 - 14 + i * 28 + (r % 2) * 14
            g.append(path(f'M{xx},{yy + 10} a14,14 0 0 1 28,0', 'none', wave, 1.6))
    return g


def poison_panel(w=720, h=440, cid='p3a'):
    """Halahala rises: the ocean turns dark round the mountain, a column of poison boils up, and
    the devas and asuras on both banks fall back with their arms up."""
    out, (x0, y0, iw, ih) = _frame(w, h, '#1f2546')
    out.append(f'<clipPath id="{cid}"><rect x="{x0}" y="{y0}" width="{iw}" height="{ih}"/></clipPath>')
    g = []
    for i in range(22):
        sx = x0 + 20 + (i * 137) % (iw - 40)
        sy = y0 + 14 + (i * 61) % 120
        g.append(path(f'M{sx},{sy - 2} L{sx},{sy + 2} M{sx - 2},{sy} L{sx + 2},{sy}', 'none', '#7f87a8', 1))
    # Mount Mandara and Vasuki, smaller and to the left, as in chapter two's panel.
    mx, base_y = x0 + 150, y0 + 290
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
    g += _sea(x0, iw, sea_top, 4, '#8c93a8', '#4b4f6a')
    # A dark stain spreading over the milk.
    g.append(ellipse((x0 + 400, sea_top + 34), 210, 30, VENOM_DARK, stroke=VENOM_INK, sw=2, extra='fill-opacity="0.85"'))
    for k in range(10):
        p = (x0 + 230 + k * 36, sea_top + 26 + (k % 3) * 9)
        g.append(circle(p, 3 + k % 3, VENOM_GREEN, stroke=VENOM_INK, sw=0.8))
    # The poison column.
    g.append(f'<g transform="translate({x0 + 400} {sea_top + 30})">{halahala_column(250, 120)}</g>')
    # Banks, and both sides falling back.
    bank_y = y0 + 330
    g.append(poly([(x0 - 5, bank_y - 18), (x0 + 140, bank_y - 18), (x0 + 165, ih + y0 + 5), (x0 - 5, ih + y0 + 5)], SAND, sw=2.5))
    g.append(poly([(x0 + iw + 5, bank_y - 18), (x0 + iw - 150, bank_y - 18), (x0 + iw - 175, ih + y0 + 5), (x0 + iw + 5, ih + y0 + 5)], SAND, sw=2.5))
    for i in range(3):
        g.append(f'<g transform="translate({x0 + 110 - i * 36} {bank_y + 4}) scale(-0.95 0.95)">{C.guardian("walk1" if i % 2 else "idle")}</g>')
    for i in range(3):
        g.append(f'<g transform="translate({x0 + iw - 110 + i * 36} {bank_y + 4}) scale(0.95)">{C.danava("walk2" if i % 2 else "idle")}</g>')
    out.append(f'<g clip-path="url(#{cid})">{"".join(g)}</g>')
    return f'<svg viewBox="0 0 {w} {h}" width="{w}" height="{h}" xmlns="http://www.w3.org/2000/svg">{"".join(out)}</svg>'


def _seated_figure(c, s=1.0):
    """Shiva seated cross-legged on a tiger skin, drawn calm and still, holding the cup of poison
    to his lips: ash-pale skin, piled matted hair with a crescent moon and the river's ribbon, a
    serpent round the neck, and the throat turning blue. Facing right."""
    x, y = c
    out = []
    k = s
    def P2(px, py):
        return (x + px * k, y + py * k)
    # Tiger skin under him.
    out.append(path(f'M{f(P2(-60, 6)[0])},{f(P2(-60, 6)[1])} Q{f(P2(0, -4)[0])},{f(P2(0, -4)[1])} {f(P2(62, 6)[0])},{f(P2(62, 6)[1])} '
                    f'L{f(P2(56, 18)[0])},{f(P2(56, 18)[1])} Q{f(P2(0, 12)[0])},{f(P2(0, 12)[1])} {f(P2(-56, 18)[0])},{f(P2(-56, 18)[1])} Z', OCHRE, INK, 2))
    for i in range(7):
        px = -48 + i * 16
        out.append(path(f'M{f(P2(px, 4)[0])},{f(P2(px, 4)[1])} q{f(3 * k)},{f(5 * k)} 0,{f(11 * k)}', 'none', INK, 2.2))
    # Crossed legs.
    out.append(path(f'M{f(P2(-40, 2)[0])},{f(P2(-40, 2)[1])} Q{f(P2(-38, -16)[0])},{f(P2(-38, -16)[1])} {f(P2(0, -14)[0])},{f(P2(0, -14)[1])} '
                    f'Q{f(P2(40, -16)[0])},{f(P2(40, -16)[1])} {f(P2(42, 2)[0])},{f(P2(42, 2)[1])} Q{f(P2(0, 8)[0])},{f(P2(0, 8)[1])} {f(P2(-40, 2)[0])},{f(P2(-40, 2)[1])} Z', ASH, INK, 2))
    out.append(path(f'M{f(P2(-30, -10)[0])},{f(P2(-30, -10)[1])} Q{f(P2(0, -2)[0])},{f(P2(0, -2)[1])} {f(P2(30, -10)[0])},{f(P2(30, -10)[1])}', 'none', INK, 1.4))
    # Lower garment, also tiger skin.
    out.append(path(f'M{f(P2(-24, -14)[0])},{f(P2(-24, -14)[1])} L{f(P2(24, -14)[0])},{f(P2(24, -14)[1])} L{f(P2(20, -34)[0])},{f(P2(20, -34)[1])} L{f(P2(-20, -34)[0])},{f(P2(-20, -34)[1])} Z', OCHRE, INK, 1.8))
    for i in range(4):
        px = -14 + i * 9
        out.append(path(f'M{f(P2(px, -32)[0])},{f(P2(px, -32)[1])} q{f(2 * k)},{f(6 * k)} 0,{f(14 * k)}', 'none', INK, 1.8))
    # Torso.
    out.append(path(f'M{f(P2(-19, -34)[0])},{f(P2(-19, -34)[1])} L{f(P2(-23, -76)[0])},{f(P2(-23, -76)[1])} Q{f(P2(0, -84)[0])},{f(P2(0, -84)[1])} {f(P2(23, -76)[0])},{f(P2(23, -76)[1])} L{f(P2(19, -34)[0])},{f(P2(19, -34)[1])} Z', ASH, INK, 2))
    out.append(line(P2(-18, -74), P2(14, -38), CONCH, 1.6))
    # Rudraksha beads.
    for i in range(9):
        a = math.radians(200 + i * 17.5)
        p = P2(math.cos(a) * 16, -72 - math.sin(a) * 10 + 4)
        out.append(circle(p, 1.8 * k, '#7a3b22', sw=0.6))
    # Serpent round the neck.
    neck = [P2(-14, -80), P2(-6, -74), P2(6, -74), P2(14, -80), P2(20, -88), P2(22, -96)]
    out.append(A.tube(neck, [3.2 * k] * 6, TEAL, band=GOLD, band_every=2))
    out.append(ellipse(P2(23, -99), 4 * k, 3 * k, TEAL, sw=1.2))
    # Back arm resting on the knee, palm up.
    out.append(limb(P2(-20, -72), P2(-34, -12), ASH, 7 * k, P2(-34, -44)))
    # Head and the blue throat.
    hc = P2(2, -104)
    out.append(path(f'M{f(P2(-7, -84)[0])},{f(P2(-7, -84)[1])} L{f(P2(-6, -94)[0])},{f(P2(-6, -94)[1])} L{f(P2(9, -94)[0])},{f(P2(9, -94)[1])} L{f(P2(9, -84)[0])},{f(P2(9, -84)[1])} Z', NEEL, INK, 1.6))
    out.append(f'<g transform="translate({f(hc[0])} {f(hc[1])}) scale({f(1.55 * k)})">{head((0, 0), ASH, "deva")}</g>')
    # Third eye, a calm closed eye.
    out.append(ellipse(P2(6, -114), 1.6 * k, 3 * k, RED, sw=0.8))
    out.append(path(f'M{f(P2(4, -103.5)[0])},{f(P2(4, -103.5)[1])} q{f(3 * k)},{f(2 * k)} {f(7 * k)},0', 'none', INK, 1.6))
    # Matted hair piled high, with the crescent moon.
    jata = (f'M{f(P2(-12, -108)[0])},{f(P2(-12, -108)[1])} Q{f(P2(-22, -130)[0])},{f(P2(-22, -130)[1])} {f(P2(-6, -146)[0])},{f(P2(-6, -146)[1])} '
            f'Q{f(P2(6, -156)[0])},{f(P2(6, -156)[1])} {f(P2(14, -142)[0])},{f(P2(14, -142)[1])} Q{f(P2(18, -126)[0])},{f(P2(18, -126)[1])} {f(P2(10, -114)[0])},{f(P2(10, -114)[1])} '
            f'L{f(P2(-4, -116)[0])},{f(P2(-4, -116)[1])} Q{f(P2(-8, -112)[0])},{f(P2(-8, -112)[1])} {f(P2(-12, -108)[0])},{f(P2(-12, -108)[1])} Z')
    out.append(path(jata, '#3a2a1e', INK, 1.8))
    for i in range(4):
        out.append(path(f'M{f(P2(-12 + i * 6, -118 - i * 3)[0])},{f(P2(-12 + i * 6, -118 - i * 3)[1])} q{f(3 * k)},{f(-10 * k)} {f(8 * k)},{f(-14 * k)}', 'none', OCHRE_D, 1.1))
    mc = P2(12, -146)
    out.append(path(f'M{f(mc[0] - 7 * k)},{f(mc[1] - 4 * k)} a{f(8 * k)},{f(8 * k)} 0 1 0 {f(13 * k)},{f(4 * k)} a{f(6 * k)},{f(6 * k)} 0 1 1 {f(-13 * k)},{f(-4 * k)} Z', CONCH, INK, 1.2))
    # The river's ribbon falling from the hair.
    out.append(path(f'M{f(P2(-14, -128)[0])},{f(P2(-14, -128)[1])} q{f(-14 * k)},{f(10 * k)} {f(-10 * k)},{f(26 * k)} q{f(4 * k)},{f(10 * k)} {f(-6 * k)},{f(18 * k)}', 'none', '#9cc3dd', 3))
    # Front arm raising the cup to his lips.
    cup = P2(22, -98)
    out.append(limb(P2(20, -72), (cup[0] - 2 * k, cup[1] + 4 * k), ASH, 7 * k, P2(34, -80)))
    out.append(path(f'M{f(cup[0] - 7 * k)},{f(cup[1] - 3 * k)} Q{f(cup[0])},{f(cup[1] + 6 * k)} {f(cup[0] + 7 * k)},{f(cup[1] - 3 * k)} Z', '#7a4a24', INK, 1.4))
    out.append(ellipse((cup[0], cup[1] - 3 * k), 7 * k, 2 * k, VENOM_DARK, sw=1))
    return ''.join(out)


def drinking_panel(w=720, h=440, cid='p3b'):
    """The poison is drunk: Shiva on a snowy peak drinks Halahala, which streams to his cup from
    the ocean below; the devas and asuras stand on the banks with joined palms."""
    out, (x0, y0, iw, ih) = _frame(w, h, INDIGO)
    out.append(f'<clipPath id="{cid}"><rect x="{x0}" y="{y0}" width="{iw}" height="{ih}"/></clipPath>')
    g = []
    for i in range(36):
        sx = x0 + 20 + (i * 137) % (iw - 40)
        sy = y0 + 14 + (i * 61) % 150
        g.append(path(f'M{sx},{sy - 3} L{sx},{sy + 3} M{sx - 3},{sy} L{sx + 3},{sy}', 'none', GOLD, 1.2))
    # Snow peaks.
    for px, ph, pw in ((x0 + 100, 190, 130), (x0 + 260, 250, 170), (x0 + 430, 210, 150)):
        g.append(poly([(px - pw, y0 + 330), (px, y0 + 330 - ph), (px + pw, y0 + 330)], '#d9dfe8', sw=2.5))
        g.append(poly([(px - pw * 0.32, y0 + 330 - ph * 0.68), (px, y0 + 330 - ph), (px + pw * 0.32, y0 + 330 - ph * 0.68),
                       (px + pw * 0.12, y0 + 330 - ph * 0.6), (px, y0 + 330 - ph * 0.66), (px - pw * 0.14, y0 + 330 - ph * 0.6)], CONCH, sw=1.6))
    # A golden radiance behind the figure.
    fx, fy = x0 + 250, y0 + 280
    for k in range(18):
        a = k * 20
        tip = polar((fx + 2, fy - 104), a, 78)
        l, r = polar((fx + 2, fy - 104), a - 7, 58), polar((fx + 2, fy - 104), a + 7, 58)
        g.append(poly([l, tip, r], OCHRE, sw=1))
    g.append(circle((fx + 2, fy - 104), 58, GOLD, sw=2))
    g.append(_seated_figure((fx, fy), 1.0))
    # The ocean below with the last of the poison streaming up to the cup.
    sea_top = y0 + 340
    g += _sea(x0, iw, sea_top, 3)
    stream = [(x0 + 470, sea_top + 18), (x0 + 450, sea_top - 40), (x0 + 400, y0 + 240), (x0 + 330, y0 + 200), (fx + 24, fy - 100)]
    g.append(A.tube(stream, [16, 13, 9, 6, 3], VENOM_DARK, band=VENOM_VIOLET, band_every=1))
    g.append(ellipse((x0 + 470, sea_top + 22), 70, 12, VENOM_DARK, stroke=VENOM_INK, sw=2, extra='fill-opacity="0.8"'))
    # Banks: devas left, asuras right, palms joined.
    bank_y = y0 + 372
    g.append(poly([(x0 - 5, bank_y - 14), (x0 + 120, bank_y - 14), (x0 + 140, ih + y0 + 5), (x0 - 5, ih + y0 + 5)], SAND, sw=2.5))
    g.append(poly([(x0 + iw + 5, bank_y - 14), (x0 + iw - 110, bank_y - 14), (x0 + iw - 130, ih + y0 + 5), (x0 + iw + 5, ih + y0 + 5)], SAND, sw=2.5))
    for i in range(2):
        g.append(f'<g transform="translate({x0 + 40 + i * 40} {bank_y + 6}) scale(0.8)">{C.guardian("idle")}</g>')
    for i in range(2):
        g.append(f'<g transform="translate({x0 + iw - 40 - i * 40} {bank_y + 6}) scale(-0.8 0.8)">{C.danava("idle")}</g>')
    out.append(f'<g clip-path="url(#{cid})">{"".join(g)}</g>')
    return f'<svg viewBox="0 0 {w} {h}" width="{w}" height="{h}" xmlns="http://www.w3.org/2000/svg">{"".join(out)}</svg>'


def char_svg(body, top, width=110, scale=2.0, ground_=True, left=55):
    pre = poly([(-40, 0), (0, -20), (40, 0), (0, 20)], SAND, stroke='#d8bc84', sw=1) if ground_ else ''
    return svg(pre + body, (-left, -top, width, top + 22), scale=scale)
