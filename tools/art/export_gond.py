"""Exports the Gond drawings of the Churn of Ages sprites for the web client.

Run from the repository root:  python3 tools/art/export_gond.py

Writes web/public/art/gond/*.svg and updates web/src/game/artStyleFiles.ts. Each Gond file takes
the name, viewBox and pixel size of its Pattachitra twin in web/public/art/pattachitra/, so it
lands on the same footprint and anchor and the game swaps one for the other unchanged. A sprite
with no Gond drawing yet is simply left out: the game shows the Pattachitra one.

The drawings live in tools/art/gond/. Gond fills shapes with patterns, so each file carries the
<pattern>s it uses in its own <defs>. Needs only Python 3, like export.py; run export.py first if
the Pattachitra set changed.
"""
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import style_files  # noqa: E402
from gond import base as G  # noqa: E402
from gond import camp as W  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
BASE_DIR = os.path.join(ROOT, 'web', 'public', 'art', 'pattachitra')
OUT_DIR = os.path.join(ROOT, 'web', 'public', 'art', 'gond')

PULL_PHASES = {1: 0.0, 2: 2.1, 3: 4.2}  # the Pattachitra rope post's pull frames (camp_art.PHASES)


def drawings():
    """{file name: function returning the drawing's SVG body}, in the Pattachitra file's units."""
    d = {}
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
    return d


SVG_HEAD = re.compile(r'<svg[^>]*viewBox="([^"]+)"[^>]*width="([^"]+)"[^>]*height="([^"]+)"')


def frame_of(file):
    """The viewBox and pixel size of the Pattachitra drawing of this file."""
    path = os.path.join(BASE_DIR, file)
    if not os.path.exists(path):
        raise SystemExit(f'{file} has no Pattachitra drawing, so Gond cannot draw it: run export.py first')
    with open(path) as fh:
        m = SVG_HEAD.search(fh.read(400))
    if not m:
        raise SystemExit(f'Could not read the size of {path}')
    return m.group(1), m.group(2), m.group(3)


def render(draw):
    """One drawing's body with the <defs> of the patterns it uses in front of it."""
    G.start()
    body = draw()
    return G.defs() + body


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    for old in os.listdir(OUT_DIR):
        if old.endswith('.svg'):
            os.remove(os.path.join(OUT_DIR, old))
    d = drawings()
    for file, draw in d.items():
        vb, w, h = frame_of(file)
        doc = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{vb}" width="{w}" height="{h}">{render(draw)}</svg>\n'
        with open(os.path.join(OUT_DIR, file), 'w') as fh:
            fh.write(doc)
    style_files.write()
    total = len([f for f in os.listdir(BASE_DIR) if f.endswith('.svg')])
    print(f'Wrote {len(d)} Gond drawings to {os.path.relpath(OUT_DIR, ROOT)} ({total - len(d)} still fall back to Pattachitra)')


if __name__ == '__main__':
    main()
