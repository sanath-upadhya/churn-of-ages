"""Character concepts for Churn of Ages: the deva champion and both armies.

Figures face right, feet at (0, 0), y grows downward, units are pixels at map size x1.
"""
import math
from camp_art import (INK, CREAM, CONCH, RED, RED_D, OCHRE, OCHRE_D, INDIGO, INDIGO_D, GREEN, GREEN_D,
                 GOLD, EARTH, EARTH_D, MILK, SAND, f, pts, poly, line, pline, circle, ellipse, path, svg, P, lerp)

DEVA_SKIN = '#f0c27a'
ASURA_SKIN = '#7d9a5a'
ASURA_SKIN_D = '#5f7c43'


def limb(a, b, color, w=5.0, c=None):
    """A limb from a to b (optionally bending through c), ink underlay then colour."""
    pts_ = [a, c, b] if c else [a, b]
    return pline(pts_, INK, w + 3) + pline(pts_, color, w)


def polar(o, ang, r):
    a = math.radians(ang)
    return (o[0] + math.cos(a) * r, o[1] + math.sin(a) * r)


def arm(shoulder, a1, a2, l1, l2, color, w=5.0):
    elbow = polar(shoulder, a1, l1)
    hand = polar(elbow, a2, l2)
    out = limb(shoulder, hand, color, w, elbow)
    out += circle(hand, w * 0.62, color, sw=1.4)
    return out, elbow, hand


def eye_almond(c, ln=6.0, fierce=False):
    x, y = c
    if fierce:
        return (circle(c, 3.0, CONCH, sw=1.3) + circle((x + 0.8, y), 1.4, INK, sw=0)
                + path(f'M{f(x - 4)},{f(y - 4.5)} L{f(x + 4)},{f(y - 2.5)}', 'none', INK, 1.8))
    d = f'M{f(x - ln / 2)},{f(y)} Q{f(x)},{f(y - 3.4)} {f(x + ln / 2 + 1.5)},{f(y + 0.3)} Q{f(x)},{f(y + 2.4)} {f(x - ln / 2)},{f(y)} Z'
    return (path(d, CONCH, INK, 1.2) + circle((x + 0.6, y - 0.1), 1.25, INK, sw=0)
            + path(f'M{f(x - ln / 2 - 0.5)},{f(y - 3.2)} Q{f(x + 1)},{f(y - 5.4)} {f(x + ln / 2 + 1)},{f(y - 3)}', 'none', INK, 1.2)
            + path(f'M{f(x + ln / 2 + 1.5)},{f(y + 0.3)} l2.2,-0.6', 'none', INK, 1))


def head(c, skin, kind):
    """Profile head facing right."""
    x, y = c
    r = 8.5
    out = []
    # Face shape: round skull with a pointed nose on the right.
    d = (f'M{f(x - r)},{f(y)} A{r},{r} 0 0 1 {f(x + r * 0.7)},{f(y - r * 0.7)} '
         f'L{f(x + r + 1.6)},{f(y + 0.6)} L{f(x + r - 0.6)},{f(y + 2.2)} '
         f'Q{f(x + r)},{f(y + 5.5)} {f(x + r * 0.5)},{f(y + r * 0.85)} A{r},{r} 0 0 1 {f(x - r)},{f(y)} Z')
    out.append(path(d, skin, INK, 1.8))
    fierce = kind in ('danava', 'daitya')
    out.append(eye_almond((x + 3.2, y - 1.2), fierce=fierce))
    if fierce:
        # Tusks and a moustache.
        out.append(poly([(x + 4.5, y + 5.2), (x + 5.6, y + 1.8), (x + 6.6, y + 5)], CONCH, sw=1))
        out.append(path(f'M{f(x + 1.5)},{f(y + 3.8)} q3,-2 7.5,0.5 q-3,0.2 -4,2', INK, INK, 1))
    else:
        out.append(path(f'M{f(x + 5.6)},{f(y + 4.8)} q1.5,0.6 2.6,-0.4', 'none', RED, 1.3))
    # Earring.
    out.append(circle((x - 1.2, y + 4), 1.9, GOLD, sw=1))
    return ''.join(out)


def halo(c, r=15):
    out = []
    for k in range(14):
        a = k * 360 / 14
        tip = polar(c, a, r + 5)
        l, rr = polar(c, a - 11, r), polar(c, a + 11, r)
        out.append(poly([l, tip, rr], RED, sw=1))
    out.append(circle(c, r, OCHRE, sw=1.8))
    out.append(circle(c, r - 4, GOLD, sw=1.1))
    return ''.join(out)


def crown(c, tall=12, color=GOLD, band=RED):
    x, y = c
    out = [path(f'M{f(x - 7.5)},{f(y - 4)} L{f(x - 4)},{f(y - 4 - tall)} Q{f(x)},{f(y - 7 - tall)} {f(x + 4)},{f(y - 4 - tall)} L{f(x + 7.5)},{f(y - 4)} Z', color, INK, 1.6)]
    out.append(poly([(x - 8.5, y - 6), (x + 8.5, y - 6), (x + 8.5, y - 2.5), (x - 8.5, y - 2.5)], band, sw=1.3))
    for k in range(3):
        out.append(circle((x - 5 + k * 5, y - 4.2), 0.9, CONCH, sw=0))
    out.append(circle((x, y - 8 - tall), 1.8, RED, sw=1))
    for t in (0.35, 0.65):
        out.append(line((x - 7.5 + 3.5 * t * 2, y - 6 - tall * t), (x + 7.5 - 3.5 * t * 2, y - 6 - tall * t), INK, 0.9))
    return ''.join(out)


def hair_spiky(c):
    x, y = c
    spikes = [(x - 9, y + 2), (x - 13, y - 4), (x - 8, y - 6), (x - 10, y - 12), (x - 3, y - 10), (x - 2, y - 15),
              (x + 3, y - 10), (x + 7, y - 12), (x + 6, y - 7), (x + 1, y - 6), (x - 5, y - 3), (x - 6, y + 3)]
    return poly(spikes, INK, sw=1.4)


def horns(c):
    x, y = c
    out = ''
    for dx, s in ((-3, -1), (4, 1)):
        d = f'M{f(x + dx - 2)},{f(y - 7)} Q{f(x + dx + s * 1)},{f(y - 18)} {f(x + dx + s * 6)},{f(y - 19)} Q{f(x + dx + s * 2.5)},{f(y - 13)} {f(x + dx + 2)},{f(y - 7.5)} Z'
        out += path(d, CONCH, INK, 1.2)
    return out


def skirt(hip_y, w_back, w_front, hem_y, color, border, pattern='teeth'):
    top_l, top_r = (-w_back, hip_y - 2), (w_front, hip_y - 2)
    hem_l, hem_r = (-w_back - 2.5, hem_y), (w_front + 3.5, hem_y)
    out = [poly([top_l, top_r, hem_r, hem_l], color, sw=1.8)]
    out.append(poly([(hem_l[0] + 0.4, hem_y - 3.5), (hem_r[0] - 0.4, hem_y - 3.5), hem_r, hem_l], border, sw=1.2))
    n = 5
    for k in range(n):
        x0 = lerp(hem_l, hem_r, k / n)[0]
        x1 = lerp(hem_l, hem_r, (k + 1) / n)[0]
        if pattern == 'teeth':
            out.append(poly([(x0, hem_y), (x1, hem_y), ((x0 + x1) / 2, hem_y - 3.2)], CONCH, sw=0.6))
        else:
            out.append(circle(((x0 + x1) / 2, hem_y - 1.7), 0.9, CONCH, sw=0))
    # Waist sash with a tail.
    out.append(poly([(top_l[0] - 0.5, hip_y - 4.5), (top_r[0] + 0.5, hip_y - 4.5), (top_r[0] + 0.5, hip_y - 1), (top_l[0] - 0.5, hip_y - 1)], border, sw=1.2))
    return ''.join(out)


def torso(hip_y, sh_y, wb, wf, skin, armor=None, armor_trim=GOLD, thread=True):
    d = (f'M{f(-wb)},{f(hip_y - 3)} L{f(-wb - 1)},{f(sh_y + 3)} Q{f(-wb)},{f(sh_y)} {f(-wb + 3)},{f(sh_y)} '
         f'L{f(wf - 2)},{f(sh_y)} Q{f(wf + 2)},{f(sh_y + 1)} {f(wf + 2)},{f(sh_y + 6)} Q{f(wf + 1)},{f(hip_y - 8)} {f(wf)},{f(hip_y - 3)} Z')
    out = [path(d, skin, INK, 1.8)]
    if armor:
        d2 = (f'M{f(-wb + 0.5)},{f(hip_y - 3)} L{f(-wb)},{f(sh_y + 7)} L{f(wf + 1.6)},{f(sh_y + 7)} '
              f'Q{f(wf + 1)},{f(hip_y - 8)} {f(wf - 0.5)},{f(hip_y - 3)} Z')
        out.append(path(d2, armor, INK, 1.5))
        for k in range(3):
            yy = sh_y + 10 + k * 3.6
            out.append(line((-wb + 1, yy), (wf, yy), armor_trim, 1.1))
    # Necklace.
    out.append(path(f'M{f(-wb + 3)},{f(sh_y + 1)} Q{f((wf - wb) / 2 + 1)},{f(sh_y + 6)} {f(wf - 1)},{f(sh_y + 1)}', 'none', INK, 3))
    out.append(path(f'M{f(-wb + 3)},{f(sh_y + 1)} Q{f((wf - wb) / 2 + 1)},{f(sh_y + 6)} {f(wf - 1)},{f(sh_y + 1)}', 'none', GOLD, 1.6))
    if thread and not armor:
        out.append(line((-wb + 1, sh_y + 2), (wf - 0.5, hip_y - 5), CONCH, 1.2))
    return ''.join(out)


def legs(hip_y, step, skin, w=4.6):
    back = limb((-1.5, hip_y), (-3 - step, -1.5), skin, w)
    front = limb((2.5, hip_y), (4 + step, -1.5), skin, w)
    feet = (ellipse((-1.5 - step, -1.2), 3.4, 1.7, skin, sw=1.3)
            + ellipse((5.6 + step, -1.2), 3.4, 1.7, skin, sw=1.3)
            + line((-5.5 - step, -3.6), (-0.2 - step, -3.6), GOLD, 1.3)
            + line((2.2 + step, -3.6), (7.4 + step, -3.6), GOLD, 1.3))
    return back, front, feet


def shadow(r=11):
    return ellipse((1, 0), r, r * 0.38, INK, stroke='none', sw=0, extra='fill-opacity="0.2"')


# ---------------------------------------------------------------- the five characters

def guardian(pose='idle'):
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 2}[pose]
    out = [shadow(12)]
    hip, sh = -20, -36
    bl, fl, feet = legs(hip, step, DEVA_SKIN)
    # Spear in the back hand, held behind the shield.
    if pose == 'attack':
        a_back, s_tip = (-8, 80), ((26, -40), (-6, -24))
    else:
        a_back, s_tip = (-60, 100), ((10, -66), (2, -10))
    ab, _, hb = arm((-3, sh + 3), 100 if pose != 'attack' else 30, a_back[0] if pose != 'attack' else -10, 7, 7, DEVA_SKIN)
    out.append(ab)
    tip, butt = s_tip
    sp_dir = (tip[0] - butt[0], tip[1] - butt[1])
    out.append(limb(butt, tip, OCHRE_D, 1.6))
    n = math.hypot(*sp_dir)
    ux, uy = sp_dir[0] / n, sp_dir[1] / n
    blade = [tip, (tip[0] - ux * 7 - uy * 2.6, tip[1] - uy * 7 + ux * 2.6), (tip[0] + ux * 3.5, tip[1] + uy * 3.5),
             (tip[0] - ux * 7 + uy * 2.6, tip[1] - uy * 7 - ux * 2.6)]
    out.append(poly(blade, '#d5dadf', sw=1.2))
    out.append(line((tip[0] - ux * 8, tip[1] - uy * 8), (tip[0] - ux * 10, tip[1] - uy * 10), RED, 3))
    out += [bl, fl, feet]
    out.append(skirt(hip, 6, 7, -9, INDIGO, OCHRE))
    out.append(torso(hip, sh, 6, 7, DEVA_SKIN, armor=INDIGO, armor_trim=OCHRE))
    out.append(head((3, sh - 9.5), DEVA_SKIN, 'deva'))
    # Conical helmet.
    out.append(path(f'M{f(-6.5)},{f(sh - 14)} Q{f(1)},{f(sh - 30)} {f(10)},{f(sh - 15)} Z', OCHRE, INK, 1.6))
    out.append(poly([(-7.5, sh - 15.5), (11, sh - 15.5), (11, sh - 12.5), (-7.5, sh - 12.5)], RED, sw=1.2))
    out.append(circle((2, sh - 25), 1.6, RED, sw=0.9))
    # Front arm holds a big round shield.
    fa, _, fh = arm((6, sh + 3), 70, 0, 6, 5, DEVA_SKIN)
    out.append(fa)
    sc = (fh[0] + 3, fh[1] - 1)
    out.append(ellipse(sc, 9, 11, RED, sw=2))
    for k in range(8):
        p = polar(sc, k * 45, 6.8)
        out.append(ellipse(p, 1.4, 1.4, GOLD, sw=0.7))
    out.append(ellipse(sc, 3.6, 4.4, OCHRE, sw=1.3))
    out.append(circle(sc, 1.4, INK, sw=0))
    return ''.join(out)


def sky_archer(pose='idle'):
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 1}[pose]
    out = []
    # A spiral cloud under the feet: sky archers float a little above the ground.
    lift = -5
    out.append(shadow(10))
    cl = (f'M-9,{lift + 2} q-4,-5 1,-7 q3,-5 8,-2 q4,-4 8,0 q5,0 4,5 q2,4 -3,4 Z')
    out.append(path(cl, CONCH, INK, 1.5))
    out.append(path(f'M-4,{lift - 3} q2,-2 4,0 q1,2 -1,2.5', 'none', '#9fb2c4', 1.2))
    out.append(path(f'M4,{lift - 4} q2,-2 4,0 q1,2 -1,2.5', 'none', '#9fb2c4', 1.2))
    g = []
    hip, sh = -20, -36
    bl, fl, feet = legs(hip, step * 0.6, DEVA_SKIN, 4.2)
    # Quiver on the back.
    g.append(poly([(-9, sh + 2), (-5, sh - 1), (1, sh + 16), (-3, sh + 19)], RED, sw=1.5))
    for dx in (0, 2.5, 5):
        g.append(line((-8.5 + dx * 0.6, sh), (-10 + dx * 0.6, sh - 6), INK, 1.2))
        g.append(poly([(-10 + dx * 0.6, sh - 6), (-12 + dx * 0.6, sh - 8), (-9 + dx * 0.6, sh - 9)], CONCH, sw=0.8))
    if pose == 'attack':
        ab, _, hb = arm((-3, sh + 3), -10, 0, 7, 5, DEVA_SKIN, 4.2)
    else:
        ab, _, hb = arm((-3, sh + 3), 110, 70, 7, 6, DEVA_SKIN, 4.2)
    g.append(ab)
    g += [bl, fl, feet]
    g.append(skirt(hip, 5.5, 6.5, -10, CONCH, INDIGO, 'dots'))
    g.append(torso(hip, sh, 5.5, 6.5, DEVA_SKIN))
    g.append(poly([(-5.5, sh + 1), (-3, sh), (6.5, hip - 4), (4, hip - 3)], INDIGO, sw=1.1))
    hc = (3, sh - 9.5)
    # Hair knot and headband with a peacock feather.
    g.append(circle((hc[0] - 6, hc[1] - 6), 4, INK, sw=1))
    g.append(path(f'M{f(hc[0] - 8.5)},{f(hc[1] - 1)} A8.5,8.5 0 0 1 {f(hc[0] + 6.5)},{f(hc[1] - 5.5)} L{f(hc[0] + 4)},{f(hc[1] - 3)} Q{f(hc[0] - 3)},{f(hc[1] - 6)} {f(hc[0] - 8.5)},{f(hc[1] + 1)} Z', INK, INK, 1))
    g.append(head(hc, DEVA_SKIN, 'deva'))
    g.append(path(f'M{f(hc[0] - 8)},{f(hc[1] - 3)} Q{f(hc[0])},{f(hc[1] - 9)} {f(hc[0] + 7.5)},{f(hc[1] - 5)}', 'none', INK, 3.4))
    g.append(path(f'M{f(hc[0] - 8)},{f(hc[1] - 3)} Q{f(hc[0])},{f(hc[1] - 9)} {f(hc[0] + 7.5)},{f(hc[1] - 5)}', 'none', OCHRE, 1.8))
    fp = (hc[0] - 6, hc[1] - 7)
    g.append(path(f'M{f(fp[0])},{f(fp[1])} Q{f(fp[0] - 5)},{f(fp[1] - 4)} {f(fp[0] - 8)},{f(fp[1] - 9)}', 'none', GREEN_D, 1.6))
    g.append(ellipse((fp[0] - 8.5, fp[1] - 10), 2.6, 3.4, TEAL_EYE, sw=1, extra=f'transform="rotate(-35 {f(fp[0] - 8.5)} {f(fp[1] - 10)})"'))
    g.append(circle((fp[0] - 8.5, fp[1] - 10), 1.2, INDIGO, sw=0))
    # Front arm holds the bow out in front.
    if pose == 'attack':
        fa, _, fh = arm((6, sh + 3), -8, -4, 6, 6, DEVA_SKIN, 4.2)
    else:
        fa, _, fh = arm((6, sh + 3), 75, 20, 6, 5, DEVA_SKIN, 4.2)
    bx, by = fh
    if pose == 'attack':
        top, bot = (bx - 2, by - 15), (bx - 2, by + 15)
        bow = f'M{f(top[0])},{f(top[1])} Q{f(bx + 9)},{f(by)} {f(bot[0])},{f(bot[1])}'
        g.append(path(bow, 'none', INK, 3.6) + path(bow, 'none', GOLD, 2))
        g.append(pline([top, hb, bot], CREAM, 0.9))
        g.append(line(hb, (bx + 9, by), INK, 1.5))
        g.append(poly([(bx + 9, by), (bx + 5, by - 2.2), (bx + 5, by + 2.2)], '#d5dadf', sw=0.9))
    else:
        top, bot = (bx + 7, by - 14), (bx - 3, by + 12)
        bow = f'M{f(top[0])},{f(top[1])} Q{f(bx + 9)},{f(by + 4)} {f(bot[0])},{f(bot[1])}'
        g.append(path(bow, 'none', INK, 3.6) + path(bow, 'none', GOLD, 2))
        g.append(line(top, bot, CREAM, 0.9))
    g.append(fa)
    out.append(f'<g transform="translate(0 {lift})">' + ''.join(g) + '</g>')
    return ''.join(out)


TEAL_EYE = '#2f6461'


def vira(pose='idle'):
    """The deva champion, drawn 1.3x the size of a troop."""
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 2.5, 'astra': 1}[pose]
    out = [shadow(14)]
    g = []
    hip, sh = -20, -36
    hc = (3, sh - 9.5)
    g.append(halo(hc, 13))
    # Flowing scarf behind.
    g.append(path(f'M-5,{sh + 2} C-16,{sh + 4} -20,{sh + 14} -15,{sh + 24} C-12,{sh + 18} -10,{sh + 12} -4,{sh + 8} Z', RED, INK, 1.5))
    g.append(path(f'M-15,{sh + 24} l-2,3 M-15,{sh + 24} l1,3.5', 'none', GOLD, 1.2))
    bl, fl, feet = legs(hip, step, DEVA_SKIN, 5)
    # Back arm: holds the Agneyastra, a javelin of fire.
    if pose == 'astra':
        ab, _, hb = arm((-3, sh + 3), -140, -60, 7, 7, DEVA_SKIN, 5)
    elif pose == 'attack':
        ab, _, hb = arm((-3, sh + 3), 140, 120, 7, 6, DEVA_SKIN, 5)
    else:
        ab, _, hb = arm((-3, sh + 3), 110, 80, 7, 6, DEVA_SKIN, 5)
    g.append(ab)
    if pose != 'astra':
        g.append(astra_javelin(hb, -105, 50, lit=False))
    g += [bl, fl, feet]
    g.append(skirt(hip, 6.5, 7.5, -8, RED, GOLD))
    g.append(torso(hip, sh, 6.5, 7.5, DEVA_SKIN, armor=GOLD, armor_trim=RED))
    g.append(path(f'M{f(hc[0] - 6)},{f(hc[1] - 2)} Q{f(hc[0] - 14)},{f(hc[1] + 8)} {f(hc[0] - 9)},{f(hc[1] + 14)} Q{f(hc[0] - 5)},{f(hc[1] + 9)} {f(hc[0] - 2)},{f(hc[1] + 6)} Z', INK, INK, 1))
    g.append(head(hc, DEVA_SKIN, 'deva'))
    g.append(crown(hc, 13))
    if pose == 'astra':
        g.append(astra_javelin(hb, -25, 34))
    # Front arm: a sword.
    if pose == 'attack':
        fa, _, fh = arm((6, sh + 3), 10, -15, 6, 6, DEVA_SKIN, 5)
        ang = -25
    else:
        fa, _, fh = arm((6, sh + 3), 70, 0, 6, 5, DEVA_SKIN, 5)
        ang = -70 if pose != 'astra' else -60
    tip = polar(fh, ang, 19)
    base = polar(fh, ang, 3)
    nrm = (math.cos(math.radians(ang + 90)) * 2.3, math.sin(math.radians(ang + 90)) * 2.3)
    blade = [(base[0] + nrm[0], base[1] + nrm[1]), polar(fh, ang, 16), tip, (base[0] - nrm[0], base[1] - nrm[1])]
    g.append(poly(blade, '#dfe3e7', sw=1.3))
    g.append(line(polar(fh, ang, -3), polar(fh, ang, 3), GOLD, 3))
    g.append(line((fh[0] - nrm[0] * 1.6 + math.cos(math.radians(ang)) * 3, fh[1] - nrm[1] * 1.6 + math.sin(math.radians(ang)) * 3),
                  (fh[0] + nrm[0] * 1.6 + math.cos(math.radians(ang)) * 3, fh[1] + nrm[1] * 1.6 + math.sin(math.radians(ang)) * 3), INK, 2.4))
    g.append(fa)
    out.append('<g transform="scale(1.3)">' + ''.join(g) + '</g>')
    return ''.join(out)


def flame(c, s=1.0, rot=0):
    x, y = c
    layers = [(RED, 1.0), (OCHRE, 0.68), (CONCH, 0.36)]
    out = []
    for col, k in layers:
        h, w = 12 * s * k, 5 * s * k
        d = f'M{f(x)},{f(y - h)} C{f(x + w)},{f(y - h * 0.4)} {f(x + w)},{f(y + w * 0.6)} {f(x)},{f(y + w * 0.7)} C{f(x - w)},{f(y + w * 0.6)} {f(x - w)},{f(y - h * 0.4)} {f(x)},{f(y - h)} Z'
        out.append(path(d, col, INK, 1.2 if col == RED else 0.8))
    return f'<g transform="rotate({rot} {f(x)} {f(y)})">' + ''.join(out) + '</g>'


def astra_javelin(hand, ang, ln, lit=True):
    a = polar(hand, ang + 180, ln * 0.35)
    b = polar(hand, ang, ln * 0.65)
    out = limb(a, b, GOLD, 1.8)
    out += flame(b, 0.9 if lit else 0.6, ang + 90)
    if lit:
        for k in range(3):
            p = polar(b, ang + 180 + (k - 1) * 25, 9)
            out += circle(p, 1.1, OCHRE, sw=0.5)
    return out


def danava(pose='idle'):
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 3}[pose]
    out = [shadow(13)]
    hip, sh = -20, -37
    bl, fl, feet = legs(hip, step, ASURA_SKIN, 5.2)
    ab, _, hb = arm((-4, sh + 3), 115, 80, 7, 6, ASURA_SKIN, 5.2)
    out.append(ab)
    out += [bl, fl, feet]
    out.append(skirt(hip, 7, 8, -9, RED, INK))
    out.append(torso(hip, sh, 7.5, 8.5, ASURA_SKIN, thread=False))
    # Chest markings.
    out.append(path(f'M-2,{sh + 9} q2,3 5,0 M1,{sh + 12} q2,3 5,0', 'none', ASURA_SKIN_D, 1.3))
    hc = (3, sh - 9.5)
    out.append(hair_spiky(hc))
    out.append(head(hc, ASURA_SKIN, 'danava'))
    out.append(horns(hc))
    # Curved sword (khadga), raised overhead to strike.
    if pose == 'attack':
        fa, _, fh = arm((7, sh + 3), -30, -10, 6, 6, ASURA_SKIN, 5.2)
        ang = 30
    else:
        fa, _, fh = arm((7, sh + 3), 70, 10, 6, 6, ASURA_SKIN, 5.2)
        ang = -55
    tip = polar(fh, ang, 22)
    mid = polar(fh, ang, 12)
    bend = (math.cos(math.radians(ang + 90)), math.sin(math.radians(ang + 90)))
    d = (f'M{f(fh[0] + bend[0] * 2)},{f(fh[1] + bend[1] * 2)} Q{f(mid[0] + bend[0] * 7)},{f(mid[1] + bend[1] * 7)} {f(tip[0])},{f(tip[1])} '
         f'Q{f(mid[0] + bend[0] * 1)},{f(mid[1] + bend[1] * 1)} {f(fh[0] - bend[0] * 2)},{f(fh[1] - bend[1] * 2)} Z')
    out.append(path(d, '#dfe3e7', INK, 1.4))
    out.append(line(polar(fh, ang, -3), polar(fh, ang, 2), INK, 3.6))
    out.append(line(polar(fh, ang, -3), polar(fh, ang, 2), RED_D, 2))
    out.append(fa)
    # Arm bands.
    return ''.join(out)


def daitya(pose='idle'):
    step = {'idle': 0, 'walk1': 5, 'walk2': -5, 'attack': 1}[pose]
    out = [shadow(11)]
    hip, sh = -20, -36
    bl, fl, feet = legs(hip, step, ASURA_SKIN, 4.6)
    ab, _, hb = arm((-3, sh + 3), 110, 85, 7, 6, ASURA_SKIN, 4.6)
    out.append(ab)
    # Pouch of stones at the hip.
    out.append(ellipse((-6, hip + 3), 3.4, 4, EARTH_D, sw=1.3))
    out += [bl, fl, feet]
    out.append(skirt(hip, 6, 7, -10, OCHRE_D, RED, 'dots'))
    out.append(torso(hip, sh, 6, 7, ASURA_SKIN, thread=False))
    out.append(poly([(-6, sh + 1), (-3.5, sh), (7, hip - 4), (4.5, hip - 3)], RED, sw=1.1))
    hc = (3, sh - 9.5)
    # Shaggy hair tied with a red band.
    out.append(path(f'M{f(hc[0] - 9)},{f(hc[1] + 4)} Q{f(hc[0] - 13)},{f(hc[1] - 6)} {f(hc[0] - 4)},{f(hc[1] - 11)} Q{f(hc[0] + 5)},{f(hc[1] - 13)} {f(hc[0] + 8)},{f(hc[1] - 5)} L{f(hc[0] - 4)},{f(hc[1] - 3)} Q{f(hc[0] - 6)},{f(hc[1] + 2)} {f(hc[0] - 9)},{f(hc[1] + 4)} Z', INK, INK, 1))
    out.append(head(hc, ASURA_SKIN, 'daitya'))
    out.append(path(f'M{f(hc[0] - 8)},{f(hc[1] - 5)} Q{f(hc[0])},{f(hc[1] - 10)} {f(hc[0] + 7)},{f(hc[1] - 6)}', 'none', INK, 3.4))
    out.append(path(f'M{f(hc[0] - 8)},{f(hc[1] - 5)} Q{f(hc[0])},{f(hc[1] - 10)} {f(hc[0] + 7)},{f(hc[1] - 6)}', 'none', RED, 1.8))
    out.append(path(f'M{f(hc[0] - 8)},{f(hc[1] - 5)} l-4,2 M{f(hc[0] - 8)},{f(hc[1] - 5)} l-3,4', 'none', RED, 1.6))
    # Sling: whirled overhead to throw, hanging loose otherwise.
    if pose == 'attack':
        fa, _, fh = arm((6, sh + 3), -75, -100, 6, 6, DAITYA_ARM, 4.6)
        loop_c = (fh[0] + 1, fh[1] - 6)
        out.append(ellipse(loop_c, 10, 3.2, 'none', stroke=CREAM, sw=1.2, extra='stroke-dasharray="3 2"'))
        out.append(line(fh, (loop_c[0] + 9, loop_c[1] - 1), INK, 1))
        out.append(circle((loop_c[0] + 10, loop_c[1] - 1), 2.4, '#9a9488', sw=1.2))
    else:
        fa, _, fh = arm((6, sh + 3), 75, 60, 6, 5, DAITYA_ARM, 4.6)
        out.append(pline([fh, (fh[0] + 2, fh[1] + 8), (fh[0] + 5, fh[1] + 9)], INK, 1.1))
        out.append(circle((fh[0] + 4, fh[1] + 9.5), 2.2, '#9a9488', sw=1.1))
    out.append(fa)
    return ''.join(out)


DAITYA_ARM = ASURA_SKIN


# ---------------------------------------------------------------- the astra's blast

def blast(frame):
    """Agneyastra blast on the ground, 3 frames: spark, ring of flame, dying embers."""
    out = []
    rx = [10, 36, 44][frame]
    ry = rx / 2
    if frame == 0:
        out.append(ellipse((0, 0), rx, ry, OCHRE, stroke=RED, sw=2, extra='fill-opacity="0.8"'))
        out.append(flame((0, -2), 1.6))
        for k in range(8):
            a = k * 45
            p1, p2 = polar((0, -6), a, 9), polar((0, -6), a, 15)
            out.append(line(p1, p2, RED, 2))
        return ''.join(out)
    out.append(ellipse((0, 0), rx, ry, OCHRE if frame == 1 else '#5a3a22', stroke=RED if frame == 1 else INK, sw=2.4,
                       extra=f'fill-opacity="{0.55 if frame == 1 else 0.35}"'))
    n = 12
    items = []
    for k in range(n):
        a = math.radians(k * 360 / n)
        p = (math.cos(a) * rx * 0.86, math.sin(a) * ry * 0.86)
        items.append(p)
    items.sort(key=lambda p: p[1])
    for p in items:
        if frame == 1:
            out.append(flame(p, 1.3))
        else:
            out.append(flame(p, 0.6))
            out.append(path(f'M{f(p[0] - 2)},{f(p[1] - 8)} q-2,-4 1,-7 q3,-3 1,-7', 'none', '#8a8278', 1.3, extra='opacity="0.7"'))
    if frame == 1:
        out.append(flame((0, -3), 1.9))
    return ''.join(out)


# ---------------------------------------------------------------- sheet pieces

# ---------------------------------------------------------------- the builder

BUILDER_POSES = ['raise', 'swing', 'strike', 'follow']
BUILDER_TOP = 62
# The builder's drawing is wider than a fighter's, for the stone block at their side.
BUILDER_VIEWBOX = (-34, -BUILDER_TOP, 76, BUILDER_TOP + 18)
STONE = '#ddd0b0'
STONE_TOP = '#efe4c8'
STONE_SIDE = '#c4b38c'


def _rot(p, c, deg):
    a = math.radians(deg)
    x, y = p[0] - c[0], p[1] - c[1]
    return (c[0] + x * math.cos(a) - y * math.sin(a), c[1] + x * math.sin(a) + y * math.cos(a))


def _ik(s, h, l1, l2, bend=1):
    """Elbow for an arm from shoulder s to hand h (bend=1 bends one way, -1 the other)."""
    dx, dy = h[0] - s[0], h[1] - s[1]
    d = min(math.hypot(dx, dy), l1 + l2 - 0.01)
    a = math.atan2(dy, dx)
    b = math.acos(max(-1, min(1, (l1 * l1 + d * d - l2 * l2) / (2 * l1 * d))))
    ang = a + bend * b
    return (s[0] + math.cos(ang) * l1, s[1] + math.sin(ang) * l1)


def _stone_block():
    x0, x1, y0 = 15, 31, -15
    k = (4.5, -3.5)
    out = [poly([(x0, y0), (x1, y0), (x1 + k[0], y0 + k[1]), (x0 + k[0], y0 + k[1])], STONE_TOP, sw=1.5)]
    out.append(poly([(x1, y0), (x1 + k[0], y0 + k[1]), (x1 + k[0], k[1]), (x1, 0)], STONE_SIDE, sw=1.5))
    out.append(poly([(x0, 0), (x1, 0), (x1, y0), (x0, y0)], STONE, sw=1.6))
    for xx in (19, 23, 27):
        out.append(line((xx, y0 + 4), (xx + 1.5, y0 + 7), STONE_SIDE, 1.1))
    for i in range(5):
        out.append(circle((x0 + 2.5 + i * 2.8, -3), 0.8, RED, sw=0))
    return ''.join(out)


def _mallet(hand, head_c):
    dx, dy = head_c[0] - hand[0], head_c[1] - hand[1]
    n = math.hypot(dx, dy)
    ux, uy = dx / n, dy / n
    nx, ny = -uy, ux
    out = [limb(hand, head_c, EARTH_D, 1.8)]
    hw, hl = 3.4, 5.2
    c = [(head_c[0] + nx * hl - ux * hw, head_c[1] + ny * hl - uy * hw),
         (head_c[0] + nx * hl + ux * hw, head_c[1] + ny * hl + uy * hw),
         (head_c[0] - nx * hl + ux * hw, head_c[1] - ny * hl + uy * hw),
         (head_c[0] - nx * hl - ux * hw, head_c[1] - ny * hl - uy * hw)]
    out.append(poly(c, EARTH, sw=1.4))
    for t in (0.22, 0.78):
        out.append(line(lerp(c[0], c[3], t), lerp(c[1], c[2], t), GOLD, 1.3))
    return ''.join(out)


def _spark(c):
    out = []
    for i in range(7):
        a = -160 + i * 23
        out.append(line(polar(c, a, 3), polar(c, a, 9), INK, 2.6))
        out.append(line(polar(c, a, 3), polar(c, a, 9), GOLD, 1.3))
    out.append(circle(c, 2.0, CONCH, sw=0.8))
    return ''.join(out)


def _chips(c, t):
    out = []
    for vx, vy, s in ((-5, -9, 1.6), (4, -11, 1.3), (8, -6, 1.4)):
        x = c[0] + vx * (0.6 + t)
        y = c[1] + vy * (0.6 + t) + 10 * t * t
        out.append(poly([(x - s, y), (x, y - s), (x + s, y + s * 0.4)], STONE_TOP, sw=0.8))
    return ''.join(out)


def builder(pose='raise'):
    """A deva builder in a cream dhoti and ochre headcloth, hammering a stone block at their side.
    Poses: raise, swing, strike (spark and chips), follow (chips falling)."""
    hip_y, sh_y = -20, -36
    pivot = (0.5, hip_y)
    lean = 14
    out = [shadow(13), _stone_block()]
    bl, fl, feet = legs(hip_y, 4, DEVA_SKIN)
    back_sh = _rot((-3, sh_y + 3), pivot, lean)
    front_sh = _rot((6, sh_y + 3), pivot, lean)
    hc = _rot((3, sh_y - 9.5), pivot, lean)
    # Back arm steadies the block.
    back_hand = (17.5, -16.5)
    out.append(limb(back_sh, back_hand, DEVA_SKIN, 4.6, _ik(back_sh, back_hand, 10.5, 10.5)))
    out.append(circle(back_hand, 2.9, DEVA_SKIN, sw=1.3))
    out += [bl, fl, feet]
    body = skirt(hip_y, 6, 7, -11, CREAM, RED) + torso(hip_y, sh_y, 6, 7, DEVA_SKIN)
    out.append(f'<g transform="rotate({lean} {f(pivot[0])} {f(pivot[1])})">{body}</g>')
    # Head kept level, with a knotted ochre headcloth.
    out.append(head(hc, DEVA_SKIN, 'deva'))
    hx, hy = hc
    out.append(path(f'M{f(hx - 9)},{f(hy - 1.5)} Q{f(hx - 9)},{f(hy - 12)} {f(hx + 1)},{f(hy - 11.5)} '
                    f'Q{f(hx + 9.5)},{f(hy - 10.5)} {f(hx + 8.8)},{f(hy - 3.5)} Z', OCHRE, INK, 1.5))
    out.append(path(f'M{f(hx - 9.2)},{f(hy - 3)} Q{f(hx)},{f(hy - 6.5)} {f(hx + 9)},{f(hy - 4)}', 'none', RED, 1.6))
    out.append(path(f'M{f(hx - 8)},{f(hy - 4)} q-6,1 -7,7 q3,-2 6,-3 Z', OCHRE, INK, 1.2))
    # Front arm swings the mallet: the hand and the mallet's head in each pose.
    fx, fy = front_sh
    hand, head_m = {
        'raise': ((fx - 3, fy - 13), (fx - 12, fy - 22)),
        'swing': ((fx + 9, fy - 10), (fx + 19, fy - 17)),
        'strike': ((fx + 6, fy + 9), (21.5, -21)),
        'follow': ((fx + 6, fy + 7), (21.5, -23.5)),
    }[pose]
    elbow = _ik(front_sh, hand, 8.5, 8.5, bend=1 if pose in ('strike', 'follow') else -1)
    out.append(_mallet(hand, head_m))
    out.append(limb(front_sh, hand, DEVA_SKIN, 4.6, elbow))
    out.append(circle(hand, 2.9, DEVA_SKIN, sw=1.3))
    out.append(circle(lerp(front_sh, elbow, 0.6), 1.6, GOLD, sw=0.8))
    if pose == 'strike':
        out.append(_spark((28, -16.5)))
        out.append(_chips((25, -18), 0.0))
    elif pose == 'follow':
        out.append(_chips((25, -18), 0.8))
    return ''.join(out)


def second_builder(pose='raise'):
    """The second builder, who joins in chapter two: the same builder in an indigo headcloth, so
    the two read apart on the map."""
    return builder(pose).replace(f'fill="{OCHRE}"', f'fill="{INDIGO}"', 2)


CHARS = [
    ('vira', 'Vira', vira, ['idle', 'walk1', 'walk2', 'attack', 'astra'], 90),
    ('guardian', 'Guardian', guardian, ['idle', 'walk1', 'walk2', 'attack'], 70),
    ('archer', 'Sky archer', sky_archer, ['idle', 'walk1', 'walk2', 'attack'], 76),
    ('danava', 'Danava warrior', danava, ['idle', 'walk1', 'walk2', 'attack'], 74),
    ('daitya', 'Daitya slinger', daitya, ['idle', 'walk1', 'walk2', 'attack'], 74),
]


def char_svg(fn, pose, top, scale=3.0, ground=True):
    body = ''
    if ground:
        body += poly([(-28, 0), (0, -14), (28, 0), (0, 14)], SAND, stroke='#d8bc84', sw=1)
    body += fn(pose)
    return svg(body, (-34, -top, 68, top + 18), scale=scale, label=pose)
