"""Exports the comic book drawings of the Churn of Ages sprites for the web client.

Run from the repository root:  python3 tools/art/export_comic.py

Writes web/public/art/comic/*.svg and updates web/src/game/artStyleFiles.ts. Each comic book file
takes the name, viewBox and pixel size of its Pattachitra twin in web/public/art/pattachitra/, so
it lands on the same footprint and anchor and the game swaps one for the other unchanged. A sprite
with no comic book drawing yet is simply left out: the game shows the Pattachitra one.

The drawings live in tools/art/comic/. They are the game version of the comic style: heavy black
ink, flat bright colours, halftone dots in the shadows of buildings and one flat shadow colour on
fighters. The 14 story cards use the full inked-panel detail. Needs only Python 3, like export.py;
run export.py first if the Pattachitra set changed.
"""
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import style_files  # noqa: E402
from comic import camp as W  # noqa: E402
from comic import base as G  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
BASE_DIR = os.path.join(ROOT, 'web', 'public', 'art', 'pattachitra')
OUT_DIR = os.path.join(ROOT, 'web', 'public', 'art', 'comic')

PULL_PHASES = {1: 0.0, 2: 2.1, 3: 4.2}  # the Pattachitra rope post's pull frames (camp_art.PHASES)


def camp_drawings(d):
    """The deva camp's chapter-one buildings and its builders."""
    for i in range(3):
        d[f'sabha-{i}.svg'] = lambda i=i: W.sabha(i)
    for i in range(4):
        d[f'fields-{i}.svg'] = lambda i=i: W.fields(i)
        d[f'barracks-{i}.svg'] = lambda i=i: W.barracks(i)
    d['timber-yard.svg'] = W.timber_yard
    for run in ('x', 'y', 'c'):
        d[f'wall-{run}.svg'] = lambda run=run: W.wall_segment(run)
    d['rope-post-rest.svg'] = lambda: W.rope_post(None)
    for i, phase in PULL_PHASES.items():
        d[f'rope-post-pull-{i}.svg'] = lambda phase=phase: W.rope_post(phase)
    d['altar-warded.svg'] = lambda: W.altar('warded')
    d['altar-broken.svg'] = lambda: W.altar('broken')
    for w, h in ((1, 1), (2, 2), (3, 2), (3, 3), (4, 4)):
        d[f'scaffold-{w}x{h}.svg'] = lambda w=w, h=h: W.scaffold(w, h)
    for pose in ('raise', 'swing', 'strike', 'follow'):
        d[f'builder-{pose}.svg'] = lambda pose=pose: W.builder(pose)
        d[f'builder2-{pose}.svg'] = lambda pose=pose: W.builder(pose, second=True)


def fighter_drawings(d):
    """Fighters and beasts, every animation frame, and the astras' effects."""
    from comic import fighters as F
    units = {'GUARDIAN': F.guardian, 'SKY_ARCHER': F.sky_archer, 'DANAVA_WARRIOR': F.danava,
             'DAITYA_SLINGER': F.daitya, 'GANDHARVA_RIDER': F.gandharva_rider, 'NIGHT_RAIDER': F.night_raider,
             'GAJA_RAM': F.gaja_ram, 'ASHMA_YANTRA': F.ashma_yantra}
    for unit, draw in units.items():
        for pose in ('idle', 'walk1', 'walk2', 'attack'):
            d[f'unit-{unit}-{pose}.svg'] = lambda draw=draw, pose=pose: draw(pose)
    for pose in ('idle', 'walk1', 'walk2', 'attack', 'astra'):
        d[f'champion-{pose}.svg'] = lambda pose=pose: F.vira(pose)
        d[f'champion-gem-{pose}.svg'] = lambda pose=pose: F.vira(pose, with_gem=True)
        d[f'durjaya-{pose}.svg'] = lambda pose=pose: F.durjaya(pose)
        d[f'durjaya-gem-{pose}.svg'] = lambda pose=pose: F.durjaya(pose, with_gem=True)
    for pose in ('idle', 'trumpet', 'walk1', 'walk2'):
        d[f'airavata-{pose}.svg'] = lambda pose=pose: F.airavata(pose)
    for i in range(2):
        d[f'flying-stone-{i}.svg'] = lambda i=i: F.flying_stone(i)
    for i in range(3):
        d[f'blast-{i}.svg'] = lambda i=i: F.blast(i)
        d[f'gust-{i}.svg'] = lambda i=i: F.gust(i)


def chapter_drawings(d):
    """The deva camp's buildings from chapters two to seven, the treasures and the poison."""
    from comic import chapters as K
    d['stable.svg'] = K.stable
    d['ritual-ground.svg'] = K.ritual_ground
    d['poison-edge.svg'] = lambda: K.poison_tile('edge')
    d['poison-full.svg'] = lambda: K.poison_tile('full')
    d['fume-2x2.svg'] = K.fume_over
    d['siege-workshop.svg'] = K.siege_workshop
    d['wall-rubble.svg'] = K.wall_rubble
    for run in ('x', 'y', 'c'):
        d[f'blessed-wall-{run}.svg'] = lambda run=run: K.blessed_wall(run)
    d['dais-horse.svg'] = K.dais_horse
    d['gem-altar.svg'] = K.gem_on_altar
    d['tree-altar.svg'] = lambda: K.tree_on_altar('parijata')
    d['camp-tree.svg'] = K.camp_tree
    d['ore-pit.svg'] = K.ore_pit
    d['forge.svg'] = K.forge
    d['watchtower.svg'] = K.watchtower
    d['kalpa-altar.svg'] = lambda: K.tree_on_altar('kalpa')
    d['camp-kalpa.svg'] = K.camp_kalpa
    d['amrita-altar.svg'] = K.amrita_altar
    d['camp-amrita.svg'] = K.camp_amrita


def raid_drawings(d):
    """The asura camp as raids show it, the pieces only raids show, and the panels' small
    pictures."""
    from comic import asura as S
    for i in range(3):
        d[f'asura-sabha-{i}.svg'] = lambda i=i: S.sabha(i)
    for i in range(4):
        d[f'asura-fields-{i}.svg'] = lambda i=i: S.fields(i)
    d['asura-timber-yard.svg'] = S.timber_yard
    d['asura-barracks.svg'] = S.barracks
    for run in ('x', 'y', 'c'):
        d[f'asura-wall-{run}.svg'] = lambda run=run: S.wall_segment(run)
    d['asura-rope-post-rest.svg'] = lambda: W.rope_post(None, asura=True)
    for i, phase in PULL_PHASES.items():
        d[f'asura-rope-post-pull-{i}.svg'] = lambda phase=phase: W.rope_post(phase, asura=True)
    d['asura-stable.svg'] = S.stable
    d['asura-ritual-ground.svg'] = S.ritual_ground
    d['asura-siege-workshop.svg'] = S.siege_workshop
    d['asura-wall-rubble.svg'] = S.wall_rubble
    d['asura-ore-pit.svg'] = S.ore_pit
    d['asura-forge.svg'] = S.forge
    d['asura-camp-amrita.svg'] = S.camp_amrita
    for run in ('x', 'y', 'c'):
        d[f'stockade-{run}.svg'] = lambda run=run: S.stockade(run)
        d[f'hedge-{run}.svg'] = lambda run=run: S.hedge(run)
    d['stockade-gate.svg'] = lambda: S.stockade('x', gate=True)
    d['stockade-rubble.svg'] = S.stockade_rubble
    d['hedge-gate.svg'] = lambda: S.hedge('x', gate=True)
    d['hedge-rubble.svg'] = S.hedge_rubble
    d['snare-taut.svg'] = lambda: S.snare('taut')
    d['snare-cut.svg'] = lambda: S.snare('cut')
    d['seal-stone.svg'] = lambda: S.seal_stone(False)
    d['seal-stone-broken.svg'] = lambda: S.seal_stone(True)
    d['fire-brazier.svg'] = lambda: S.brazier(True)
    d['fire-brazier-out.svg'] = lambda: S.brazier(False)
    d['raid-warning.svg'] = S.raid_warning
    d['amrita-pot.svg'] = S.amrita_pot
    d['svarbhanu-disguised.svg'] = S.svarbhanu_disguised


SECTIONS = [camp_drawings, fighter_drawings, chapter_drawings, raid_drawings]
STORY_CARDS = False


def drawings():
    """{file name: function returning the drawing's SVG body}, in the Pattachitra file's units."""
    d = {}
    for section in SECTIONS:
        section(d)
    return d


SVG_HEAD = re.compile(r'<svg[^>]*viewBox="([^"]+)"[^>]*width="([^"]+)"[^>]*height="([^"]+)"')


def frame_of(file):
    """The viewBox and pixel size of the Pattachitra drawing of this file."""
    path = os.path.join(BASE_DIR, file)
    if not os.path.exists(path):
        raise SystemExit(f'{file} has no Pattachitra drawing, so comic book cannot draw it: run export.py first')
    with open(path) as fh:
        m = SVG_HEAD.search(fh.read(400))
    if not m:
        raise SystemExit(f'Could not read the size of {path}')
    return m.group(1), m.group(2), m.group(3)


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    for old in os.listdir(OUT_DIR):
        if old.endswith('.svg'):
            os.remove(os.path.join(OUT_DIR, old))
    d = drawings()
    for file, draw in d.items():
        vb, w, h = frame_of(file)
        doc = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{vb}" width="{w}" height="{h}">{draw()}</svg>\n'
        with open(os.path.join(OUT_DIR, file), 'w') as fh:
            fh.write(doc)
    # The story cards are whole pictures at the Pattachitra cards' sizes (720 x 440, 340 x 210),
    # drawn with the full painting detail: slim, jewelled figures.
    G.DETAIL = 'full'
    try:
        cards = {}
        if STORY_CARDS:
            from comic import story as T
            cards = T.CARDS
        for file, draw in cards.items():
            vb, w, h = frame_of(file)
            doc = draw()
            if f'viewBox="{vb}"' not in doc[:200] or f'width="{w}" height="{h}"' not in doc[:200]:
                raise SystemExit(f'The comic book {file} is not the size of its Pattachitra twin ({w} x {h})')
            with open(os.path.join(OUT_DIR, file), 'w') as fh:
                fh.write(doc + '\n')
            d[file] = draw
    finally:
        G.DETAIL = 'game'
    style_files.write()
    total = len([f for f in os.listdir(BASE_DIR) if f.endswith('.svg')])
    print(f'Wrote {len(d)} comic book drawings to {os.path.relpath(OUT_DIR, ROOT)} ({total - len(d)} still fall back to Pattachitra)')


if __name__ == '__main__':
    main()
