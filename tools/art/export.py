"""Exports the approved Churn of Ages art as SVG files for the web client.

Run from the repository root:  python3 tools/art/export.py

Writes web/public/art/pattachitra/*.svg, web/src/game/artManifest.ts and
web/src/game/artStyleFiles.ts (through style_files.py). The drawings use the camp map's
own tile maths (56 x 28 pixel tiles), so each building's anchor is the screen point of its
footprint's back corner, the same point the map code gets from gridToScreen(x, y).
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import camp_art as A  # noqa: E402
import characters as C  # noqa: E402
import asura_art as S  # noqa: E402
import chapter_two_art as X  # noqa: E402
import chapter_three_art as Y  # noqa: E402
import chapter_four_art as Z  # noqa: E402
import chapter_five_art as F  # noqa: E402
import chapter_six_art as K  # noqa: E402
import chapter_seven_art as N  # noqa: E402
import style_files  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
ART_ROOT = os.path.join(ROOT, 'web', 'public', 'art')
# Pattachitra is the game's own style: every sprite has a Pattachitra drawing, and any other
# style falls back to it for a drawing it doesn't have yet.
BASE_STYLE = 'pattachitra'
OUT_DIR = os.path.join(ART_ROOT, BASE_STYLE)
MANIFEST = os.path.join(ROOT, 'web', 'src', 'game', 'artManifest.ts')

# Troops are drawn large for review; on the map they show at this share of that size.
CHARACTER_SCALE = 0.6


def write_svg(name, body, vb, scale=1.0):
    x, y, w, h = vb
    ww, hh = round(w * scale), round(h * scale)
    doc = (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{A.f(x)} {A.f(y)} {A.f(w)} {A.f(h)}" '
           f'width="{ww}" height="{hh}">{body}</svg>\n')
    with open(os.path.join(OUT_DIR, name + '.svg'), 'w') as fh:
        fh.write(doc)
    # Where local point (0, 0) lands in the image, in image pixels.
    return {'file': name + '.svg', 'width': ww, 'height': hh,
            'anchorX': round(-x * scale, 2), 'anchorY': round(-y * scale, 2)}


def building(name, body, w, h, top):
    return write_svg(name, body, A.vb_for(w, h, top))


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    for old in os.listdir(OUT_DIR):
        if old.endswith('.svg'):
            os.remove(os.path.join(OUT_DIR, old))
    art = {}
    for i in range(3):
        art[f'sabha-{i}'] = building(f'sabha-{i}', A.sabha(i), 4, 4, 128)
    for i in range(4):
        art[f'fields-{i}'] = building(f'fields-{i}', A.fields(i), 2, 2, 22)
    art['timber-yard'] = building('timber-yard', A.timber_yard(), 2, 2, 60)
    for i in range(A.PENNANT_FRAMES):
        art[f'barracks-{i}'] = building(f'barracks-{i}', A.barracks(i), 3, 3, 40)
    for run in ('x', 'y', 'c'):
        art[f'wall-{run}'] = building(f'wall-{run}', A.wall_segment(0, 0, run), 1, 1, 30)
    art['rope-post-rest'] = building('rope-post-rest', A.rope_post(None, 0, None), 3, 2, 86)
    for i, phase in enumerate(A.PHASES[1:], start=1):
        art[f'rope-post-pull-{i}'] = building(f'rope-post-pull-{i}', A.rope_post(None, 0, phase), 3, 2, 86)
    art['altar-warded'] = building('altar-warded', A.altar('warded'), 2, 2, 42)
    art['altar-broken'] = building('altar-broken', A.altar('broken'), 2, 2, 42)
    # Chapter two: the stables, deva and asura, on the same 3 x 3 footprint.
    art['stable'] = building('stable', X.stable(), 3, 3, 60)
    art['asura-stable'] = building('asura-stable', X.asura_stable(), 3, 3, 60)
    # Chapter three: the ritual grounds, deva and asura, on the same 2 x 2 footprint.
    art['ritual-ground'] = building('ritual-ground', Y.ritual_ground(), 2, 2, 70)
    art['asura-ritual-ground'] = building('asura-ritual-ground', Y.asura_ritual_ground(), 2, 2, 70)
    # Halahala on the map: one tile just reached and one fully covered, and the fumes over a
    # 2 x 2 field or timber yard standing on it.
    art['poison-edge'] = building('poison-edge', Y.poison_tile('edge', 3), 1, 1, 30)
    art['poison-full'] = building('poison-full', Y.poison_tile('full', 5), 1, 1, 30)
    art['fume-2x2'] = building('fume-2x2', Y.fume_over(2, 2, 34), 2, 2, 60)
    # Chapter four: the siege workshops, deva and asura, on the same 3 x 3 footprint, and a broken
    # wall tile of each side for raid maps.
    art['siege-workshop'] = building('siege-workshop', Z.siege_workshop(), 3, 3, 80)
    art['asura-siege-workshop'] = building('asura-siege-workshop', Z.asura_siege_workshop(), 3, 3, 80)
    art['wall-rubble'] = building('wall-rubble', Z.wall_rubble(0, 0), 1, 1, 30)
    art['asura-wall-rubble'] = building('asura-wall-rubble', Z.wall_rubble(0, 0, True), 1, 1, 30)
    # Airavata's raid: the stockade round the shore altar, its gate, and a broken stake; and a
    # deva wall under Airavata's blessing, for the camp that holds him.
    for run in ('x', 'y', 'c', 'gate'):
        art[f'stockade-{run}'] = building(f'stockade-{run}', Z.stockade_segment(0, 0, run), 1, 1, 60)
    art['stockade-rubble'] = building('stockade-rubble', Z.stockade_rubble(0, 0), 1, 1, 30)
    for run in ('x', 'y', 'c'):
        art[f'blessed-wall-{run}'] = building(f'blessed-wall-{run}', Z.blessed_wall(0, 0, run), 1, 1, 50)
    # The horse's raid map: the dais with the horse on it, and the snare stakes. The game draws the
    # ropes from each standing stake to the horse.
    art['dais-horse'] = building('dais-horse', X.dais_with_horse(), 3, 3, 96)
    art['snare-taut'] = building('snare-taut', X.snare_stake('taut', None), 1, 1, 44)
    art['snare-cut'] = building('snare-cut', X.snare_stake('cut'), 1, 1, 44)
    # Chapter five's gem raid: the shore altar with the Kaustubha gem floating over it, and the
    # asura seal stones round it. The game draws the chains from each standing stone to the gem.
    art['gem-altar'] = building('gem-altar', F.altar_with_gem(0), 2, 2, 84)
    art['seal-stone'] = building('seal-stone', F.seal_stone('bound', None), 1, 1, 56)
    art['seal-stone-broken'] = building('seal-stone-broken', F.seal_stone('broken', None), 1, 1, 56)
    # The Parijata tree's raid map: the altar the tree grows from, and the asuras' thorn hedge round
    # it, with its gate and a broken tile; and the tree as it stands in the camp that holds it.
    art['tree-altar'] = building('tree-altar', F.altar_with_tree(), 2, 2, 112)
    for run in ('x', 'y', 'c', 'gate'):
        art[f'hedge-{run}'] = building(f'hedge-{run}', F.hedge_segment(0, 0, run), 1, 1, 44)
    art['hedge-rubble'] = building('hedge-rubble', F.hedge_rubble(0, 0), 1, 1, 30)
    art['camp-tree'] = building('camp-tree', F.camp_tree(), 1, 1, 92)
    # Chapter six: the ore pits, deva and asura, on the same 2 x 2 footprint.
    art['ore-pit'] = building('ore-pit', K.ore_pit(2), 2, 2, 70)
    art['asura-ore-pit'] = building('asura-ore-pit', K.ore_pit(2, asura=True), 2, 2, 70)
    art['forge'] = building('forge', K.forge(), 2, 2, 100)
    art['asura-forge'] = building('asura-forge', K.forge(asura=True), 2, 2, 100)
    # The watchtower is the devas' own: the rival never builds one, so both sides draw it alike.
    art['watchtower'] = building('watchtower', K.watchtower(), 2, 2, 175)
    # The Kalpavriksha's raid map: its altar, and the asura fire braziers round it, lit and put out;
    # and the tree as it stands in the camp that holds it.
    art['kalpa-altar'] = building('kalpa-altar', K.altar_with_kalpavriksha(), 2, 2, 150)
    art['fire-brazier'] = building('fire-brazier', K.brazier('lit'), 1, 1, 70)
    art['fire-brazier-out'] = building('fire-brazier-out', K.brazier('broken'), 1, 1, 70)
    art['camp-kalpa'] = building('camp-kalpa', K.camp_kalpavriksha(), 2, 2, 140)
    art['amrita-altar'] = building('amrita-altar', N.altar_with_amrita(), 2, 2, 110)
    art['camp-amrita'] = building('camp-amrita', N.camp_amrita(), 2, 2, 120)
    art['asura-camp-amrita'] = building('asura-camp-amrita', N.camp_amrita(True), 2, 2, 120)
    for w, h in ((1, 1), (2, 2), (3, 2), (3, 3), (4, 4)):
        art[f'scaffold-{w}x{h}'] = building(f'scaffold-{w}x{h}', A.scaffold(w, h), w, h, 36)

    # The asura rival's camp: same footprints and anchors as the deva buildings above.
    for i in range(3):
        art[f'asura-sabha-{i}'] = building(f'asura-sabha-{i}', S.sabha(i), 4, 4, 128)
    for i in range(4):
        art[f'asura-fields-{i}'] = building(f'asura-fields-{i}', S.fields(i), 2, 2, 22)
    art['asura-timber-yard'] = building('asura-timber-yard', S.timber_yard(), 2, 2, 60)
    art['asura-barracks'] = building('asura-barracks', S.barracks(), 3, 3, 52)
    for run in ('x', 'y', 'c'):
        art[f'asura-wall-{run}'] = building(f'asura-wall-{run}', S.wall_segment(0, 0, run), 1, 1, 30)
    art['asura-rope-post-rest'] = building('asura-rope-post-rest', S.rope_post(None, 0, None), 3, 2, 86)
    for i, pose in enumerate(S.HEAD_POSES[1:], start=1):
        art[f'asura-rope-post-pull-{i}'] = building(f'asura-rope-post-pull-{i}', S.rope_post(None, 0, pose), 3, 2, 86)

    units = {'GUARDIAN': C.guardian, 'SKY_ARCHER': C.sky_archer,
             'DANAVA_WARRIOR': C.danava, 'DAITYA_SLINGER': C.daitya}
    for key, name, fn, poses, top in C.CHARS:
        unit = next((u for u, g in units.items() if g is fn), None)
        prefix = f'unit-{unit}' if unit else 'champion'
        for pose in poses:
            art[f'{prefix}-{pose}'] = write_svg(f'{prefix}-{pose}', fn(pose), (-34, -top, 68, top + 18),
                                               CHARACTER_SCALE)
    # Chapter two's riders: drawn wider than foot troops, on the same scale and anchor rule.
    for unit, fn, poses in (('GANDHARVA_RIDER', X.gandharva_rider, {'idle': 'idle', 'walk1': 'gallop1',
                                                                  'walk2': 'gallop2', 'attack': 'charge'}),
                            ('NIGHT_RAIDER', X.night_raider, {'idle': 'idle', 'walk1': 'gallop1',
                                                             'walk2': 'gallop2', 'attack': 'attack'})):
        for key, pose in poses.items():
            art[f'unit-{unit}-{key}'] = write_svg(f'unit-{unit}-{key}', fn(pose), (-56, -92, 112, 116),
                                                  CHARACTER_SCALE)
    # Chapter four's Gaja ram: a wheeled machine, wider than a rider, on the same scale and anchor rule.
    for key, pose in {'idle': 'idle', 'walk1': 'roll1', 'walk2': 'roll2', 'attack': 'strike'}.items():
        art[f'unit-GAJA_RAM-{key}'] = write_svg(f'unit-GAJA_RAM-{key}', Z.gaja_ram(pose), (-56, -72, 124, 90),
                                                CHARACTER_SCALE)
    # The asuras' Ashma yantra: rolls on its frame (idle and wind as its two rolling frames) and
    # throws. Its thrown stone, in flight and landing, is drawn over raid maps.
    for key, pose in {'idle': 'idle', 'walk1': 'idle', 'walk2': 'wind', 'attack': 'throw'}.items():
        art[f'unit-ASHMA_YANTRA-{key}'] = write_svg(f'unit-ASHMA_YANTRA-{key}', Z.ashma_yantra(pose),
                                                    (-56, -94, 112, 112), CHARACTER_SCALE)
    for i in range(2):
        art[f'flying-stone-{i}'] = write_svg(f'flying-stone-{i}', Z.flying_stone(i), (-34, -24, 60, 34))
    # Airavata, who stands in the camp that holds him: a little larger than a troop.
    for pose in ('idle', 'trumpet', 'walk1', 'walk2'):
        art[f'airavata-{pose}'] = write_svg(f'airavata-{pose}', Z.airavata(pose), (-66, -118, 140, 142),
                                            CHARACTER_SCALE)
    for pose in C.BUILDER_POSES:
        art[f'builder-{pose}'] = write_svg(f'builder-{pose}', C.builder(pose), C.BUILDER_VIEWBOX, CHARACTER_SCALE)
    for pose in C.BUILDER_POSES:
        art[f'builder2-{pose}'] = write_svg(f'builder2-{pose}', C.second_builder(pose), C.BUILDER_VIEWBOX,
                                            CHARACTER_SCALE)
    for i in range(3):
        art[f'blast-{i}'] = write_svg(f'blast-{i}', C.blast(i), (-56, -40, 112, 70))
    # Chapter three's asura champion, 1.3 times a troop's size like Vira, and his astra's gust.
    for pose in ('idle', 'walk1', 'walk2', 'attack', 'astra'):
        art[f'durjaya-{pose}'] = write_svg(f'durjaya-{pose}', Y.durjaya(pose), (-56, -128, 128, 146),
                                           CHARACTER_SCALE)
    # Chapter five: Vira, and Durjaya, wearing the Kaustubha gem, on their own scale and anchors.
    for pose in ('idle', 'walk1', 'walk2', 'attack', 'astra'):
        art[f'champion-gem-{pose}'] = write_svg(f'champion-gem-{pose}', F.vira_with_gem(pose), (-34, -90, 68, 108),
                                                CHARACTER_SCALE)
        art[f'durjaya-gem-{pose}'] = write_svg(f'durjaya-gem-{pose}', F.durjaya_with_gem(pose), (-56, -128, 128, 146),
                                               CHARACTER_SCALE)
    for i in range(3):
        art[f'gust-{i}'] = write_svg(f'gust-{i}', Y.vayavyastra(i), (-56, -46, 112, 76))

    # Story panels: whole pictures for the chapter opening cards, not map sprites.
    with open(os.path.join(OUT_DIR, 'story-chapter-2.svg'), 'w') as fh:
        fh.write(X.story_panel() + '\n')
    with open(os.path.join(OUT_DIR, 'story-chapter-3.svg'), 'w') as fh:
        fh.write(Y.poison_panel() + '\n')
    with open(os.path.join(OUT_DIR, 'story-chapter-3-end.svg'), 'w') as fh:
        fh.write(Y.drinking_panel() + '\n')
    with open(os.path.join(OUT_DIR, 'story-chapter-4.svg'), 'w') as fh:
        fh.write(Z.airavata_panel() + '\n')
    with open(os.path.join(OUT_DIR, 'story-chapter-4-stockade.svg'), 'w') as fh:
        fh.write(Z.stockade_panel() + '\n')
    with open(os.path.join(OUT_DIR, 'story-chapter-5.svg'), 'w') as fh:
        fh.write(F.rising_panel() + '\n')
    with open(os.path.join(OUT_DIR, 'story-chapter-6.svg'), 'w') as fh:
        fh.write(K.kalpa_panel() + '\n')
    with open(os.path.join(OUT_DIR, 'story-chapter-7.svg'), 'w') as fh:
        fh.write(N.dhanvantari_panel() + '\n')
    with open(os.path.join(OUT_DIR, 'story-svarbhanu.svg'), 'w') as fh:
        fh.write(N.eclipse_panel() + '\n')
    with open(os.path.join(OUT_DIR, 'story-mohini.svg'), 'w') as fh:
        fh.write(N.mohini_panel() + '\n')
    with open(os.path.join(OUT_DIR, 'story-victory.svg'), 'w') as fh:
        fh.write(N.victory_panel() + '\n')
    with open(os.path.join(OUT_DIR, 'story-defeat.svg'), 'w') as fh:
        fh.write(N.defeat_panel() + '\n')
    with open(os.path.join(OUT_DIR, 'story-chandra.svg'), 'w') as fh:
        fh.write(N.beat_panel('chandra', cid='p7f') + '\n')
    with open(os.path.join(OUT_DIR, 'story-lakshmi.svg'), 'w') as fh:
        fh.write(N.beat_panel('lakshmi', cid='p7g') + '\n')
    # The conch on the watchtower's raid warning bar; the page shows it as an image, not on the map.
    write_svg('raid-warning', K.warning_bell(1.0), (-12, -16, 44, 32))
    write_svg('amrita-pot', N.amrita_pot(1.0, glow=False), (-14, -34, 28, 36))
    write_svg('svarbhanu-disguised', N.svarbhanu('disguised'), (-75, -90, 150, 100))

    px, py = A.rope_plaque_centre()
    lines = [
        '// Generated by tools/art/export.py from the approved art concepts. Do not edit by hand;',
        '// change the drawings there and run it again.',
        '',
        'export interface ArtSprite {',
        '  file: string;',
        '  width: number;',
        '  height: number;',
        '  /** Where the sprite\'s anchor sits in the image, in pixels. For a building that is its',
        '   * footprint\'s back corner; for a character, the point between its feet. */',
        '  anchorX: number;',
        '  anchorY: number;',
        '}',
        '',
        'export const ART = {',
    ]
    for key, s in art.items():
        lines.append(f"  '{key}': {{ file: '{s['file']}', width: {s['width']}, height: {s['height']}, "
                     f"anchorX: {s['anchorX']}, anchorY: {s['anchorY']} }},")
    lines += [
        '} satisfies Record<string, ArtSprite>;',
        '',
        'export type ArtKey = keyof typeof ART;',
        '',
        '/** Centre of the rope post\'s blank worker plaque, relative to the sprite\'s anchor. */',
        f'export const ROPE_PLAQUE = {{ x: {round(px, 2)}, y: {round(py, 2)} }};',
        '',
        '/** Radius across of the flame ring in each blast frame, in sprite pixels. */',
        'export const BLAST_RING_RX = [10, 36, 44];',
        '',
        '/** Radius across of the Vayavyastra\'s whirl in each gust frame, in sprite pixels. */',
        'export const GUST_RING_RX = [12, 40, 46];',
        '',
    ]
    with open(MANIFEST, 'w') as fh:
        fh.write('\n'.join(lines))
    style_files.write()
    print(f'Wrote {len(art)} sprites to {os.path.relpath(OUT_DIR, ROOT)} and {os.path.relpath(MANIFEST, ROOT)}')


if __name__ == '__main__':
    main()
