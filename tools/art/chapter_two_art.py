"""Chapter two art for Churn of Ages: Uchchaihshravas, the riders, the stables, the snare stakes
and the opening story panel. Same Pattachitra style and tile maths (56 x 28 tiles) as camp_art.py,
from the approved chapter two concepts.

Characters face right with their feet (or hooves) at (0, 0); y grows downward.
"""
import math
from camp_art import (INK, CREAM, CONCH, RED, RED_D, OCHRE, OCHRE_D, INDIGO, INDIGO_D, GREEN, GREEN_D, LEAF,
                      EARTH, EARTH_D, SAND, MILK, TEAL, TEAL_D, GOLD, P, f, poly, line, pline, circle, ellipse,
                      path, lerp, Box, svg, ground, vb_for)
import camp_art as A
import characters as C
import asura_art as S
from characters import DEVA_SKIN, ASURA_SKIN, ASURA_SKIN_D, limb, polar, arm, head, torso, skirt, shadow

LEG_W = []
WHITE_HORSE = '#fbf6ea'
WHITE_SHADE = '#e4dccb'
BAY = '#c98a3a'
BAY_D = '#9c6526'
NIGHT = '#3a302d'
NIGHT_D = '#241d1b'


# ---------------------------------------------------------------- the horse

def hoof_leg(top, knee, hoof, color, w=4.2):
    w = LEG_W[0] if LEG_W else w
    out = limb(top, hoof, color, w, knee)
    # A dark hoof with a gold anklet.
    d = (hoof[0] - knee[0], hoof[1] - knee[1])
    n = math.hypot(*d) or 1
    ux, uy = d[0] / n, d[1] / n
    out += line((hoof[0] - ux * 4, hoof[1] - uy * 4), (hoof[0] - ux * 4.1, hoof[1] - uy * 4.1), GOLD, 3)
    out += poly([(hoof[0] - 2.6, hoof[1] - 2.2), (hoof[0] + 2.8, hoof[1] - 2.2), (hoof[0] + 3.4, hoof[1] + 0.6),
                 (hoof[0] - 2.8, hoof[1] + 0.6)], INK, sw=0.8)
    return out


GAITS = {
    # (back-far, back-near, front-far, front-near): (hip/shoulder offset, knee, hoof) relative
    'idle': [((-13, -24), (-15, -12), (-15, 0)), ((-17, -24), (-18, -12), (-19, 0)),
             ((13, -24), (14, -12), (14, 0)), ((17, -24), (18, -12), (18, 0))],
    'gallop1': [((-13, -24), (-22, -14), (-26, -3)), ((-17, -24), (-24, -12), (-30, -4)),
                ((13, -24), (23, -20), (30, -14)), ((17, -24), (26, -18), (33, -10))],
    'gallop2': [((-13, -24), (-8, -13), (-2, -6)), ((-17, -24), (-11, -12), (-6, -3)),
                ((13, -24), (12, -12), (6, -6)), ((17, -24), (14, -11), (10, -2))],
}


def horse(gait='idle', coat=WHITE_HORSE, shade=WHITE_SHADE, mane=OCHRE, cloth=RED, trim=GOLD, heads=1,
          rear=0.0, bridle=RED):
    """A horse in profile facing right, hooves at y = 0. heads=7 draws Uchchaihshravas' fan of necks.
    rear lifts the forequarters (degrees) for a rearing pose."""
    legs = GAITS[gait]
    out = [shadow(26)]
    body_y = -30 if gait == 'idle' else -32
    g = []
    # Far legs first, in shade.
    for i in (0, 2):
        top, knee, hoof = legs[i]
        g.append(hoof_leg((top[0], body_y + 6), knee, hoof, shade))
    # Tail: a long, combed plume.
    tail = (f'M-22,{body_y - 4} C-34,{body_y - 8} -38,{body_y + 6} -34,{body_y + 22} '
            f'C-31,{body_y + 12} -28,{body_y + 6} -22,{body_y + 4} Z')
    g.append(path(tail, mane, INK, 1.6))
    for k in range(3):
        g.append(path(f'M{-24 - k * 3},{body_y - 1 + k} C{-31 - k * 2},{body_y + 4} {-33 - k},{body_y + 10} {-32 - k},{body_y + 16}',
                      'none', INK, 0.8))
    # Body: a long barrel with a full chest, drawn as one path.
    body = (f'M-22,{body_y - 6} C-20,{body_y - 13} -6,{body_y - 12} 6,{body_y - 11} '
            f'C16,{body_y - 11} 22,{body_y - 6} 23,{body_y + 1} C23,{body_y + 7} 19,{body_y + 9} 14,{body_y + 9} '
            f'L-12,{body_y + 9} C-20,{body_y + 9} -25,{body_y + 4} -22,{body_y - 6} Z')
    g.append(path(body, coat, INK, 2))
    # Necks and heads (behind the near legs, over the body).
    necks = []
    if heads == 1:
        necks = [(0, 1.0)]
    else:
        spread = [-48, -32, -16, 0, 16, 30, 44]
        necks = [(a, 0.92) for a in spread]
    if heads == 1:
        g.append(neck_and_head(body_y, 0, 1.0, coat, shade, mane, trim, bridle, rear))
    else:
        # Seven necks fanned from the chest: the back ones first, in shade, the front one last.
        fan = [(-72, 1.15, 0.78), (-52, 1.35, 0.8), (-32, 1.5, 0.82), (44, 1.0, 0.8), (28, 1.25, 0.84),
               (10, 1.45, 0.88), (-11, 1.6, 0.92)]
        for i, (ang, ln, hs) in enumerate(fan):
            col = shade if i < 3 else coat
            g.append(neck_and_head(body_y, ang, hs, col, shade, mane, trim, bridle, rear, length=ln, face=-30 + ang * 0.25))
    # Saddle cloth or jewelled blanket.
    if cloth:
        blanket = [(-9, body_y - 11.5), (8, body_y - 11.5), (9, body_y + 4), (-10, body_y + 4)]
        g.append(poly(blanket, cloth, sw=1.6))
        for k in range(5):
            x0 = -10 + k * 3.8
            g.append(poly([(x0, body_y + 4), (x0 + 3.8, body_y + 4), (x0 + 1.9, body_y + 1)], trim, sw=0.6))
        g.append(line((-9.4, body_y - 8.5), (8.4, body_y - 8.5), trim, 1.4))
    else:
        # A wild horse: a jewelled girth band only.
        g.append(path(f'M-3,{body_y - 11.5} L-2,{body_y + 9}', 'none', INK, 4.2))
        g.append(path(f'M-3,{body_y - 11.5} L-2,{body_y + 9}', 'none', trim, 2.4))
        for k in range(4):
            g.append(circle((-2.6 + k * 0.25, body_y - 7 + k * 4.5), 1.1, RED, sw=0.5))
    # Pattachitra dot rows along the flank.
    for k in range(6):
        g.append(circle((-18 + k * 2.2, body_y + 1 - k * 0.2), 0.9, shade if coat != shade else INK, sw=0))
    # Near legs.
    for i in (1, 3):
        top, knee, hoof = legs[i]
        g.append(hoof_leg((top[0], body_y + 6), knee, hoof, coat))
    if rear:
        out.append(f'<g transform="rotate({-rear} -14 -6)">' + ''.join(g) + '</g>')
    else:
        out.append(''.join(g))
    return ''.join(out)


def neck_and_head(body_y, ang, s, coat, shade, mane, trim, bridle, rear, length=1.0, face=None):
    """One neck rising from the chest at angle ang (0 = the usual forward-up neck)."""
    base = (16, body_y - 6)
    out = []
    # Neck centre line: up and forward, rotated by ang about the chest.
    tip_rel = (11 * s * length, -20 * s * length)
    a = math.radians(ang)
    tip = (base[0] + tip_rel[0] * math.cos(a) - tip_rel[1] * math.sin(a),
           base[1] + tip_rel[0] * math.sin(a) + tip_rel[1] * math.cos(a))
    dx, dy = tip[0] - base[0], tip[1] - base[1]
    n = math.hypot(dx, dy)
    ux, uy = dx / n, dy / n
    nx, ny = -uy, ux
    w0, w1 = (7.5 if length == 1.0 else 5.2) * s, 4.0 * s
    neck = [(base[0] + nx * w0, base[1] + ny * w0), (tip[0] + nx * w1, tip[1] + ny * w1),
            (tip[0] - nx * w1, tip[1] - ny * w1), (base[0] - nx * w0 - ux * 2, base[1] - ny * w0 - uy * 2)]
    out.append(poly(neck, coat, sw=1.8))
    # Mane along the back edge of the neck (the side facing away from the face).
    for k in range(5):
        t = k / 5
        p = lerp((base[0] - nx * w0, base[1] - ny * w0), (tip[0] - nx * w1, tip[1] - ny * w1), t)
        q = (p[0] - nx * 5 * s - ux * 3 * s, p[1] - ny * 5 * s - uy * 3 * s)
        r = lerp((base[0] - nx * w0, base[1] - ny * w0), (tip[0] - nx * w1, tip[1] - ny * w1), t + 0.2)
        out.append(poly([p, q, r], mane, sw=1))
    # Gold collar band.
    c0 = lerp(neck[0], neck[3], 0.0)
    out.append(line(lerp(neck[0], neck[1], 0.25), lerp(neck[3], neck[2], 0.25), INK, 3.4 * s))
    out.append(line(lerp(neck[0], neck[1], 0.25), lerp(neck[3], neck[2], 0.25), trim, 1.8 * s))
    # Head: a long tapering muzzle pointing forward-down from the neck tip.
    hang = math.degrees(math.atan2(uy, ux)) + 95
    rot = hang - 95 + 20 if face is None else face
    out.append(f'<g transform="translate({f(tip[0])} {f(tip[1])}) rotate({f(rot)}) scale({f(s)})">'
               + horse_head(coat, shade, mane, trim, bridle) + '</g>')
    return ''.join(out)


def horse_head(coat, shade, mane, trim, bridle):
    """A horse's head at the neck's tip (0, 0), muzzle pointing right and a little down."""
    out = []
    d = ('M-4,-4 C0,-8 6,-7 10,-3 L17,2 C19,3.5 18.5,7 15.5,7.5 L8,7 C4,7 0,6 -4,4 Z')
    out.append(path(d, coat, INK, 1.8))
    # Ears.
    out.append(poly([(-2.5, -5), (-1, -11), (1.5, -5.5)], coat, sw=1.4))
    out.append(poly([(0.5, -5.8), (2.8, -10.5), (4, -5.4)], shade, sw=1.2))
    # Forelock.
    out.append(path('M-1,-5.5 q3,-3 6,0 q-2,1 -4,3 Z', mane, INK, 1))
    # Almond eye and nostril.
    out.append(path('M4,-1.8 Q6.5,-3.6 9,-1.4 Q6.5,0 4,-1.8 Z', CONCH, INK, 1))
    out.append(circle((7, -1.7), 0.9, INK, sw=0))
    out.append(circle((15.5, 3.2), 0.9, INK, sw=0))
    out.append(path('M13.5,6.5 q2,-1 4,0', 'none', INK, 0.9))
    # Bridle.
    if bridle:
        out.append(line((2, -4.5), (3, 5.5), bridle, 1.6))
        out.append(line((3, 1.5), (14, 4.5), bridle, 1.4))
        out.append(circle((2.8, -0.5), 1.3, trim, sw=0.6))
    # Forehead jewel (tilak).
    out.append(circle((5, -5.2), 1.2, RED, sw=0.6))
    return ''.join(out)


def uchchaihshravas(gait='idle', rear=0.0):
    """The seven-headed white horse, drawn 1.6x a rider's horse."""
    LEG_W.append(3.0)
    try:
        body = horse(gait, WHITE_HORSE, WHITE_SHADE, GOLD, None, GOLD, heads=7, rear=rear, bridle=None)
    finally:
        LEG_W.clear()
    # A radiance of red and gold rays behind the heads, as Pattachitra marks the divine.
    c = (24, -62)
    rays = []
    for k in range(17):
        a = -200 + k * 13
        tip = polar(c, a, 40)
        l, r = polar(c, a - 5, 27), polar(c, a + 5, 27)
        rays.append(poly([l, tip, r], RED if k % 2 else OCHRE, sw=1))
    rays.append(path(f'M{f(c[0] - 27 * math.cos(math.radians(20)))},{f(c[1] + 27 * math.sin(math.radians(20)))} '
                     f'A27,27 0 1 1 {f(c[0] + 27)},{f(c[1] + 4)}', GOLD, INK, 1.6))
    if rear:
        halo = f'<g transform="rotate({-rear} -14 -6)">{"".join(rays)}</g>'
    else:
        halo = ''.join(rays)
    return f'<g transform="scale(1.6)">{halo}{body}</g>'


# ---------------------------------------------------------------- riders

def seated_rider(skin, hip, lean=0, cloth=INDIGO, border=OCHRE, armor=None, armor_trim=GOLD):
    """A rider's body sitting at hip = (x, y): thigh forward along the horse, shin down its side."""
    hx, hy = hip
    out = []
    # Near leg: thigh forward, shin down and back, foot with an anklet.
    knee = (hx + 8, hy + 3)
    foot = (hx + 5, hy + 13)
    out.append(limb((hx, hy), foot, skin, 4.8, knee))
    out.append(ellipse((foot[0] + 1.5, foot[1] + 0.6), 3, 1.6, skin, sw=1.2))
    out.append(line((foot[0] - 1.5, foot[1] - 2), (foot[0] + 3, foot[1] - 2), GOLD, 1.2))
    # Short dhoti over the thigh.
    out.append(poly([(hx - 5, hy - 3), (hx + 7, hy - 2), (hx + 9, hy + 4), (hx - 4, hy + 4)], cloth, sw=1.5))
    out.append(poly([(hx + 5.5, hy - 2), (hx + 9, hy + 4), (hx + 6, hy + 4.5)], border, sw=1))
    # Torso above the hip, leaning forward.
    tors = torso(0, -16, 5.5, 6.5, skin, armor=armor, armor_trim=armor_trim)
    out.append(f'<g transform="translate({f(hx)} {f(hy)}) rotate({lean})">{tors}</g>')
    sh = (hx + 1 + math.sin(math.radians(lean)) * 16, hy - 16 * math.cos(math.radians(lean)))
    return ''.join(out), sh


def lance(hand, ang, ln, pennant=RED):
    a = polar(hand, ang + 180, ln * 0.3)
    b = polar(hand, ang, ln * 0.7)
    out = limb(a, b, OCHRE_D, 1.6)
    d = (math.cos(math.radians(ang)), math.sin(math.radians(ang)))
    nrm = (-d[1], d[0])
    tip = (b[0] + d[0] * 7, b[1] + d[1] * 7)
    out += poly([(b[0] + nrm[0] * 2.4, b[1] + nrm[1] * 2.4), tip, (b[0] - nrm[0] * 2.4, b[1] - nrm[1] * 2.4)], '#d5dadf', sw=1.1)
    # Pennant just below the blade.
    p0 = (b[0] - d[0] * 2, b[1] - d[1] * 2)
    p1 = (b[0] - d[0] * 9, b[1] - d[1] * 9)
    fl = (p0[0] - nrm[0] * 9 - d[0] * 5, p0[1] - nrm[1] * 9 - d[1] * 5)
    out += poly([p0, fl, p1], pennant, sw=1.1)
    return out


def gandharva_rider(pose='idle'):
    """The deva fast unit: a Gandharva rider on a bay horse, with a lance and a conch at the hip."""
    gait = {'idle': 'idle', 'gallop1': 'gallop1', 'gallop2': 'gallop2', 'charge': 'gallop1'}[pose]
    out = [horse(gait, BAY, BAY_D, INK, RED, GOLD)]
    body_y = -30 if gait == 'idle' else -32
    hip = (-1, body_y - 10)
    lean = 12 if pose != 'idle' else 4
    # Far arm holds the reins.
    body, sh = seated_rider(DEVA_SKIN, hip, lean, INDIGO, OCHRE)
    fa_back, _, hb = arm((sh[0] - 3, sh[1] + 3), 70, 20, 6, 6, DEVA_SKIN, 4.4)
    out.append(fa_back)
    out.append(line(hb, (17, body_y - 22), INK, 0.9))
    out.append(body)
    # Conch at the hip, the Gandharvas' instrument.
    out.append(path(f'M{f(hip[0] - 7)},{f(hip[1] + 1)} q-4,2 -2,6 q3,1 6,-2 Z', CONCH, INK, 1.1))
    hc = (sh[0] + 2, sh[1] - 9.5)
    out.append(head(hc, DEVA_SKIN, 'deva'))
    # Ochre turban with a red plume.
    x, y = hc
    out.append(path(f'M{f(x - 8.8)},{f(y - 2)} Q{f(x - 8)},{f(y - 13)} {f(x + 1)},{f(y - 12.5)} '
                    f'Q{f(x + 9)},{f(y - 11.5)} {f(x + 8.6)},{f(y - 3.5)} Z', OCHRE, INK, 1.5))
    out.append(path(f'M{f(x - 8.5)},{f(y - 4)} Q{f(x)},{f(y - 7.5)} {f(x + 8.5)},{f(y - 4.5)}', 'none', RED, 1.5))
    out.append(path(f'M{f(x - 2)},{f(y - 12)} q-4,-8 -10,-7 q4,2 6,7 Z', RED, INK, 1.1))
    # Near arm: the lance, upright at rest, couched forward to charge.
    if pose == 'charge':
        na, _, hn = arm((sh[0] + 4, sh[1] + 3), 20, 5, 6, 6, DEVA_SKIN, 4.6)
        out.append(lance(hn, -4, 46))
    else:
        na, _, hn = arm((sh[0] + 4, sh[1] + 3), 75, -10, 6, 5, DEVA_SKIN, 4.6)
        out.append(lance(hn, -78 if pose == 'idle' else -60, 44))
    out.append(na)
    out.append(circle(hn, 2.6, DEVA_SKIN, sw=1.2))
    return ''.join(out)


def torch(hand, ang=-80):
    top = polar(hand, ang, 12)
    out = limb(polar(hand, ang + 180, 4), top, EARTH_D, 1.8)
    out += C.flame(top, 0.75, ang + 90)
    return out


def night_raider(pose='idle'):
    """The asura fast unit: a night raider on a black horse, torch in one hand, curved blade in the other."""
    gait = {'idle': 'idle', 'gallop1': 'gallop1', 'gallop2': 'gallop2', 'attack': 'gallop2'}[pose]
    out = [horse(gait, NIGHT, NIGHT_D, S.EMBER, S.MAROON, S.COPPER, bridle=S.COPPER)]
    body_y = -30 if gait == 'idle' else -32
    hip = (-1, body_y - 10)
    lean = 14 if pose != 'idle' else 5
    body, sh = seated_rider(ASURA_SKIN, hip, lean, S.SOOT, S.EMBER)
    fa_back, _, hb = arm((sh[0] - 3, sh[1] + 3), -110 if pose != 'idle' else 100, -80 if pose != 'idle' else 80,
                         6, 6, ASURA_SKIN, 4.6)
    out.append(fa_back)
    out.append(torch(hb, -95 if pose != 'idle' else -80))
    out.append(body)
    hc = (sh[0] + 2, sh[1] - 9.5)
    out.append(C.hair_spiky(hc))
    out.append(head(hc, ASURA_SKIN, 'danava'))
    out.append(C.horns(hc))
    # A dark cloak streaming behind.
    out.append(path(f'M{f(sh[0] - 4)},{f(sh[1] + 1)} C{f(sh[0] - 14)},{f(sh[1] + 2)} {f(sh[0] - 22)},{f(sh[1] + 8)} '
                    f'{f(sh[0] - 26)},{f(sh[1] + 16)} C{f(sh[0] - 16)},{f(sh[1] + 12)} {f(sh[0] - 9)},{f(sh[1] + 11)} '
                    f'{f(sh[0] - 3)},{f(sh[1] + 8)} Z', S.SOOT, INK, 1.3))
    if pose == 'attack':
        na, _, hn = arm((sh[0] + 4, sh[1] + 3), -20, 15, 6, 6, ASURA_SKIN, 4.8)
        ang = 40
    else:
        na, _, hn = arm((sh[0] + 4, sh[1] + 3), 75, 15, 6, 5, ASURA_SKIN, 4.8)
        ang = -50
    tip = polar(hn, ang, 20)
    mid = polar(hn, ang, 11)
    bend = (math.cos(math.radians(ang + 90)), math.sin(math.radians(ang + 90)))
    d = (f'M{f(hn[0] + bend[0] * 2)},{f(hn[1] + bend[1] * 2)} Q{f(mid[0] + bend[0] * 7)},{f(mid[1] + bend[1] * 7)} '
         f'{f(tip[0])},{f(tip[1])} Q{f(mid[0] + bend[0])},{f(mid[1] + bend[1])} {f(hn[0] - bend[0] * 2)},{f(hn[1] - bend[1] * 2)} Z')
    out.append(path(d, '#dfe3e7', INK, 1.3))
    out.append(na)
    out.append(circle(hn, 2.6, ASURA_SKIN, sw=1.2))
    return ''.join(out)


# ---------------------------------------------------------------- stables (3 x 3)

def hay(c, s=1.0):
    x, y = c
    out = [ellipse((x, y), 9 * s, 5 * s, GOLD, sw=1.4)]
    for k in range(5):
        a = -60 + k * 30
        p = polar((x, y - 1), a - 90, 7 * s)
        out.append(line((x + (k - 2) * 2 * s, y + 1), p, OCHRE_D, 0.9))
    return ''.join(out)


def _stable(pal):
    """A stable on a 3 x 3 footprint: a roofed stall hall along the back and an open paddock at the
    front with a fence, a trough and a horse. pal holds the side's colours."""
    out = []
    plinth = Box(0.1, 0.1, 2.8, 2.8, 0, 3)
    out.append(plinth.draw(*pal['plinth']))
    for face in 'LR':
        out.append(plinth.dots(face, 1.5, 6, pal['dot'], r=0.9))
    # Stall hall along the back: x 0.2..2.8, y 0.2..1.5.
    hall = Box(0.25, 0.25, 2.5, 1.2, 3, 26)
    out.append(hall.draw(pal['wall'], pal['wall'], pal['wall_d'], top_face=False))
    for face in 'LR':
        out.append(hall.band(face, 3, 7, pal['band']))
    out.append(hall.teeth('L', 20, 26, 4, pal['tooth']))
    out.append(hall.teeth('R', 20, 26, 4, pal['tooth']))
    L = hall.L
    # Three stall doors, each with a horse's head looking out of the middle one.
    for i, u in enumerate((0.35, 1.05, 1.75)):
        out.append(poly([L(u, 7), L(u + 0.45, 7), L(u + 0.45, 18), L(u + 0.225, 21), L(u, 18)], pal['door_frame'], sw=1.3))
        out.append(poly([L(u + 0.06, 7), L(u + 0.39, 7), L(u + 0.39, 17), L(u + 0.225, 19.5), L(u + 0.06, 17)], INK, sw=0.8))
        out.append(line(L(u + 0.06, 12), L(u + 0.39, 12), pal['door_frame'], 1.6))
        if i == 1:
            hp = L(u + 0.2, 17)
            out.append(f'<g transform="translate({f(hp[0])} {f(hp[1])}) scale(0.62)">' + horse_head(pal['horse'], pal['horse_d'], pal['mane'], pal['trim'], pal['bridle']) + '</g>')
    # Roof: a ridged roof over the hall only.
    z, zr = 26, 44
    Et, Er, Eb, El = P(0.05, 0.05, z), P(2.95, 0.05, z), P(2.95, 1.65, z), P(0.05, 1.65, z)
    R1, R2 = P(0.7, 0.85, zr), P(2.3, 0.85, zr)
    out.append(poly([Et, Er, R2, R1], pal['roof_back'], sw=2))
    out.append(poly([Et, El, R1], pal['roof_l'], sw=2))
    out.append(poly([Eb, Er, R2], pal['roof_r'], sw=2))
    out.append(poly([El, Eb, R2, R1], pal['roof'], sw=2))
    for t in (0.33, 0.66):
        out.append(line(lerp(El, R1, t), lerp(Eb, R2, t), pal['roof_line'], 1.1))
    for t in (0.5,):
        out.append(line(lerp(Eb, R2, t), lerp(Er, R2, t), pal['roof_line'], 1.1))
    n = 10
    for i in range(n):
        p0, p1 = lerp(El, Eb, i / n), lerp(El, Eb, (i + 1) / n)
        out.append(poly([p0, p1, ((p0[0] + p1[0]) / 2, (p0[1] + p1[1]) / 2 + 4)], pal['eave'], sw=0.8))
    out.append(line(R1, R2, INK, 4.5))
    out.append(line(R1, R2, pal['ridge'], 2.2))
    out.append(pline([El, Eb, Er], INK, 2.6))
    out.append(pal['finial'](R1, R2))
    # Paddock at the front: hay, trough, horse, fence.
    out.append(hay(P(0.65, 2.1, 3), 0.9))
    tr = Box(1.75, 1.85, 0.85, 0.35, 3, 8)
    out.append(tr.draw(TEAL, pal['trough'], pal['trough_d']))
    out.append(poly([tr.T(0.07, 0.07), tr.T(0.78, 0.07), tr.T(0.78, 0.28), tr.T(0.07, 0.28)], MILK, sw=0.8))
    hp = P(1.45, 2.45, 3)
    out.append(f'<g transform="translate({f(hp[0])} {f(hp[1])}) scale(0.62)">'
               + horse('idle', pal['horse'], pal['horse_d'], pal['mane'], pal['cloth'], pal['trim'], bridle=pal['bridle']) + '</g>')
    # Fence along the front edges with posts.
    front = [(0.2, 2.8), (2.8, 2.8), (2.8, 1.75)]
    for (g1, g2) in zip(front, front[1:]):
        for zz in (6, 11):
            a, b = P(*g1, zz), P(*g2, zz)
            out.append(line(a, b, INK, 3.2))
            out.append(line(a, b, pal['fence'], 1.6))
    for gx, gy in ((0.2, 2.8), (1.0, 2.8), (1.9, 2.8), (2.8, 2.8), (2.8, 2.3), (2.8, 1.75)):
        a, b = P(gx, gy, 3), P(gx, gy, 14)
        out.append(line(a, b, INK, 4))
        out.append(line(a, b, pal['post'], 2.2))
        out.append(circle(b, 1.6, pal['trim'], sw=0.8))
    return ''.join(out)


def _deva_finial(R1, R2):
    out = ''
    for R in (R1, R2):
        out += (f'<g transform="translate({f(R[0])} {f(R[1] - 2)}) rotate(-25) scale(0.55)">'
                + horse_head(GOLD, OCHRE, OCHRE_D, RED, None) + '</g>')
    return out


def _asura_finial(R1, R2):
    return S.horn(R1, -1, 12, 4) + S.horn(R2, 1, 12, 4)


DEVA_STABLE = dict(plinth=('#e9d7ae', EARTH, EARTH_D), dot=CONCH, wall=INDIGO, wall_d=INDIGO_D, band=RED,
                   tooth=OCHRE, door_frame=OCHRE, roof='#b3261e', roof_back='#9e221b', roof_l='#c43a2a',
                   roof_r=RED_D, roof_line=INK, eave=OCHRE, ridge=GOLD, finial=_deva_finial, trough=EARTH,
                   trough_d=EARTH_D, horse=BAY, horse_d=BAY_D, mane=INK, cloth=RED, trim=GOLD, bridle=RED,
                   fence=OCHRE, post=RED)
ASURA_STABLE = dict(plinth=(S.BASALT_T, S.BASALT_L, S.BASALT_R), dot=S.IRON_L, wall=S.MAROON, wall_d=S.MAROON_D,
                    band=S.SOOT, tooth=S.BONE, door_frame=S.COPPER, roof='#3a2a29', roof_back='#2a1f1f',
                    roof_l='#4a3634', roof_r='#241a1a', roof_line='#6e5a55', eave=S.BONE, ridge=S.COPPER,
                    finial=_asura_finial, trough=S.SOOT_L, trough_d=S.SOOT, horse=NIGHT, horse_d=NIGHT_D,
                    mane=S.EMBER, cloth=S.MAROON, trim=S.COPPER, bridle=S.COPPER, fence=S.IRON, post=S.SOOT_L)


def stable():
    """The deva stable (ashvashala), where Gandharva riders train."""
    return _stable(DEVA_STABLE)


def asura_stable():
    """The asura stable, where the rival trains night raiders."""
    return _stable(ASURA_STABLE)


# ---------------------------------------------------------------- snare stakes (1 x 1)

def snare_stake(state='taut', toward=(-40, -20)):
    """An asura snare stake that holds one of the horse's ropes: an iron-bound post with a rope
    running toward the horse. state 'taut' or 'cut'. With toward None the taut rope is left out,
    for the game to draw from the stake to the horse wherever they stand."""
    out = []
    base = Box(0.3, 0.3, 0.4, 0.4, 0, 3)
    out.append(base.draw(S.BASALT_T, S.BASALT_L, S.BASALT_R))
    p0, p1 = P(0.5, 0.5, 3), P(0.5, 0.5, 26)
    if state == 'cut':
        p1 = P(0.5, 0.5, 14)
    out.append(line(p0, p1, INK, 7))
    out.append(line(p0, p1, S.SOOT_L, 5))
    for zz in (6, 12) + ((20,) if state == 'taut' else ()):
        pp = P(0.5, 0.5, zz)
        out.append(line((pp[0] - 3.4, pp[1]), (pp[0] + 3.4, pp[1]), S.IRON, 2.2))
    if state == 'taut':
        top = P(0.5, 0.5, 24)
        out.append(circle((top[0], top[1] - 4), 3.4, 'none', stroke=INK, sw=3))
        out.append(circle((top[0], top[1] - 4), 3.4, 'none', stroke=S.IRON_L, sw=1.4))
        if toward is not None:
            end = (top[0] + toward[0], top[1] - 4 + toward[1])
            mid = lerp((top[0], top[1] - 4), end, 0.5)
            dpath = f'M{f(top[0])},{f(top[1] - 4)} Q{f(mid[0])},{f(mid[1] + 6)} {f(end[0])},{f(end[1])}'
            out.append(path(dpath, 'none', INK, 3.6))
            out.append(path(dpath, 'none', S.EMBER, 1.8, extra='stroke-dasharray="3 2"'))
        out.append(C.flame((top[0] + 5, top[1] - 12), 0.4))
    else:
        # Splintered top and the rope's frayed end on the ground.
        top = p1
        out.append(poly([(top[0] - 3, top[1]), (top[0] - 1, top[1] - 6), (top[0] + 0.5, top[1] - 2),
                         (top[0] + 2, top[1] - 7), (top[0] + 3, top[1])], S.SOOT_L, sw=1.2))
        g = P(0.95, 0.7, 0)
        out.append(path(f'M{f(top[0])},{f(top[1] + 6)} q8,6 14,3 q4,-1 8,2', 'none', INK, 3.4))
        out.append(path(f'M{f(top[0])},{f(top[1] + 6)} q8,6 14,3 q4,-1 8,2', 'none', S.EMBER, 1.6, extra='stroke-dasharray="3 2"'))
        out.append(path(f'M{f(top[0] + 22)},{f(top[1] + 11)} l3,-2 M{f(top[0] + 22)},{f(top[1] + 11)} l3,1 M{f(top[0] + 22)},{f(top[1] + 11)} l2,3', 'none', S.EMBER, 1))
    return ''.join(out)


def shore_dais():
    """The 3 x 3 shore dais where Uchchaihshravas stands: white stone with a lotus frieze."""
    out = []
    t1 = Box(0.1, 0.1, 2.8, 2.8, 0, 6)
    out.append(t1.draw('#efe2c4', '#cdb98f', '#b09c72'))
    for face in 'LR':
        fn = t1.L if face == 'L' else t1.R
        for k in range(9):
            u = (k + 0.5) / 9 * 2.8
            p = fn(u, 1.2)
            out.append(path(f'M{f(p[0] - 4)},{f(p[1])} q4,-6 8,0', OCHRE, INK, 0.9))
    # Foam swirls on the top.
    for gx, gy in ((0.6, 0.7), (2.2, 0.6), (0.7, 2.2), (2.3, 2.3)):
        c = P(gx, gy, 6)
        out.append(path(f'M{f(c[0] - 7)},{f(c[1])} q3.5,-4 7,0 q3.5,4 7,0', 'none', '#9fb2c4', 1.4))
    return ''.join(out)


def dais_with_horse():
    """The shore dais with Uchchaihshravas standing on it, as the horse's raid map shows it."""
    c = P(1.5, 1.5, 6)
    return shore_dais() + f'<g transform="translate({f(c[0])} {f(c[1])}) scale(0.62)">{uchchaihshravas("idle")}</g>'


# ---------------------------------------------------------------- story panel

def story_panel(w=720, h=440):
    """Chapter two's opening panel: the horse bursting from the ocean of milk, Mount Mandara behind
    with Vasuki coiled round it, the devas at the tail and the asuras at the head, in a Pattachitra
    frame."""
    out = []
    out.append(f'<rect x="0" y="0" width="{w}" height="{h}" fill="{RED}"/>')
    out.append(f'<rect x="10" y="10" width="{w - 20}" height="{h - 20}" fill="{INK}"/>')
    # Border of ochre teeth and white dots.
    inner = (24, 24, w - 48, h - 48)
    out.append(f'<rect x="16" y="16" width="{w - 32}" height="{h - 32}" fill="{OCHRE}" stroke="{INK}" stroke-width="2"/>')
    for i in range(int((w - 32) / 16)):
        x = 16 + i * 16
        out.append(poly([(x, 24), (x + 16, 24), (x + 8, 16)], RED, sw=0.8))
        out.append(poly([(x, h - 24), (x + 16, h - 24), (x + 8, h - 16)], RED, sw=0.8))
    for i in range(int((h - 32) / 16)):
        y = 16 + i * 16
        out.append(poly([(24, y), (24, y + 16), (16, y + 8)], RED, sw=0.8))
        out.append(poly([(w - 24, y), (w - 24, y + 16), (w - 16, y + 8)], RED, sw=0.8))
    x0, y0, iw, ih = inner
    out.append(f'<rect x="{x0}" y="{y0}" width="{iw}" height="{ih}" fill="{INDIGO}" stroke="{INK}" stroke-width="3"/>')
    out.append(f'<clipPath id="panelclip"><rect x="{x0}" y="{y0}" width="{iw}" height="{ih}"/></clipPath>')
    g = []
    # Night sky: stars and a crescent.
    for i in range(36):
        sx = x0 + 20 + (i * 137) % (iw - 40)
        sy = y0 + 14 + (i * 61) % 150
        g.append(path(f'M{sx},{sy - 3} L{sx},{sy + 3} M{sx - 3},{sy} L{sx + 3},{sy}', 'none', GOLD, 1.2))
    g.append(path(f'M{x0 + 80},{y0 + 50} a22,22 0 1 0 22,30 a17,17 0 1 1 -22,-30 Z', CONCH, INK, 1.5))
    # Mount Mandara: a tall striped cone, left of centre.
    mx, base_y = x0 + 210, y0 + 300
    g.append(poly([(mx - 70, base_y), (mx, y0 + 40), (mx + 70, base_y)], '#8c6a3f', sw=2.5))
    for k in range(6):
        yy = y0 + 70 + k * 38
        half = 70 * (yy - (y0 + 40)) / (base_y - (y0 + 40))
        g.append(line((mx - half, yy), (mx + half, yy), INK, 1.5))
        for j in range(int(half / 8)):
            g.append(circle((mx - half + 8 + j * 16, yy + 8), 2, GREEN, sw=0.8))
    g.append(poly([(mx - 12, y0 + 62), (mx, y0 + 40), (mx + 12, y0 + 62)], CONCH, sw=1.5))
    # Vasuki coiled round the mountain: two bands of scaled teal.
    for k, yy in enumerate((y0 + 150, y0 + 215)):
        half = 70 * (yy - (y0 + 40)) / (base_y - (y0 + 40))
        cl = [(mx - half - 6 + t * (2 * half + 12) / 20, yy + 10 * math.sin(t / 20 * math.pi)) for t in range(21)]
        g.append(A.tube(cl, [7] * 21, TEAL, band=GOLD, band_every=2, dots=CONCH))
    # The ocean of milk, in waves.
    sea_top = y0 + 280
    g.append(f'<rect x="{x0}" y="{sea_top}" width="{iw}" height="{ih}" fill="{MILK}"/>')
    for r in range(4):
        yy = sea_top + 8 + r * 22
        for i in range(int(iw / 28) + 2):
            xx = x0 - 14 + i * 28 + (r % 2) * 14
            g.append(path(f'M{xx},{yy + 10} a14,14 0 0 1 28,0', 'none', '#7f97ad', 1.6))
    # Two sand banks: the devas on the left, the asuras on the right.
    bank_y = y0 + 318
    g.append(poly([(x0 - 5, bank_y - 18), (x0 + 150, bank_y - 18), (x0 + 175, ih + y0 + 5), (x0 - 5, ih + y0 + 5)], SAND, sw=2.5))
    g.append(poly([(x0 + iw + 5, bank_y - 18), (x0 + iw - 165, bank_y - 18), (x0 + iw - 190, ih + y0 + 5), (x0 + iw + 5, ih + y0 + 5)], SAND, sw=2.5))
    # Rope ends: Vasuki's tail to the devas, his head to the asuras.
    tail = [(mx - 72, y0 + 225), (mx - 100, y0 + 255), (x0 + 130, y0 + 282), (x0 + 60, y0 + 288), (x0 + 18, y0 + 284)]
    g.append(A.tube(tail, [7, 6.5, 6, 4.5, 2.5], TEAL, band=GOLD, band_every=1))
    headline = [(mx + 72, y0 + 225), (x0 + 330, y0 + 258), (x0 + 450, y0 + 270), (x0 + iw - 170, y0 + 282), (x0 + iw - 60, y0 + 286)]
    g.append(A.tube(headline, [7, 7, 7, 7, 7], TEAL, band=GOLD, band_every=1))
    g.append(f'<g transform="translate({x0 + iw - 40} {y0 + 268}) scale(1.4)">{S.cobra_head((0, 0), rear=0.3)}</g>')
    for i in range(3):
        g.append(f'<g transform="translate({x0 + 40 + i * 36} {bank_y}) scale(0.95)">{C.guardian("attack")}</g>')
    for i in range(3):
        g.append(f'<g transform="translate({x0 + iw - 80 - i * 36} {bank_y}) scale(-0.95 0.95)">{C.danava("attack")}</g>')
    # The horse bursting up from the foam, rearing, with spray around it.
    hx, hy = x0 + 440, sea_top + 40
    g.append(f'<g transform="translate({hx} {hy}) scale(1.35)">{uchchaihshravas("gallop1", rear=18)}</g>')
    for dx, dy, r in ((-90, -10, 14), (-60, 8, 18), (40, 6, 16), (75, -6, 12), (-20, 14, 20), (10, 18, 22)):
        g.append(circle((hx + dx, hy + dy), r, CONCH, stroke='#7f97ad', sw=1.6))
    # A golden radiance behind the heads.
    out.append(f'<g clip-path="url(#panelclip)">{"".join(g)}</g>')
    return f'<svg viewBox="0 0 {w} {h}" width="{w}" height="{h}" xmlns="http://www.w3.org/2000/svg">{"".join(out)}</svg>'


def char_svg(body, top, width=110, scale=2.0, ground_=True, left=55):
    pre = ''
    if ground_:
        pre = poly([(-40, 0), (0, -20), (40, 0), (0, 20)], SAND, stroke='#d8bc84', sw=1)
    return svg(pre + body, (-left, -top, width, top + 22), scale=scale)
