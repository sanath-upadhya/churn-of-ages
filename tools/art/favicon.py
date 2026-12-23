"""The browser tab icon: a gold amrita pot with one drop above it, on a deep blue square.

Writes into web/public/:
  favicon.svg           the icon modern browsers use (64 by 64 grid)
  favicon.ico           16, 32 and 48 pixel copies for browsers that don't take SVG icons
  apple-touch-icon.png  180 pixels, a full square (iOS rounds the corners itself)

    python3 tools/art/favicon.py

The SVG needs only Python 3. The PNG and ICO files also need cairosvg and Pillow
(python3 -m pip install cairosvg pillow); without them the script writes the SVG and says so.
"""
import io
import os

INK = '#1a1410'
CREAM = '#f3e7cf'
RED = '#b3261e'
OCHRE_D = '#b07a1c'
GOLD = '#e6b53c'
INDIGO = '#2b3a67'

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'web', 'public')


def pot():
    return ''.join([
        # the drop of amrita
        f'<path d="M32 6 C35.6 11.5 38 14.5 38 18 A6 6 0 0 1 26 18 C26 14.5 28.4 11.5 32 6 Z" '
        f'fill="{CREAM}" stroke="{INK}" stroke-width="2.6" stroke-linejoin="round"/>',
        # body
        f'<path d="M24 33 C14 36.5 13.5 51 23 55.5 L41 55.5 C50.5 51 50 36.5 40 33 Z" '
        f'fill="{GOLD}" stroke="{INK}" stroke-width="3" stroke-linejoin="round"/>',
        # red band
        f'<path d="M16 44 C25 47.5 39 47.5 48 44 L47.4 48.6 C39 52 25 52 16.6 48.6 Z" '
        f'fill="{RED}" stroke="{INK}" stroke-width="1.8" stroke-linejoin="round"/>',
        # neck
        f'<path d="M26 33 L27.2 29.5 L36.8 29.5 L38 33 Z" fill="{OCHRE_D}" stroke="{INK}" '
        f'stroke-width="2.6" stroke-linejoin="round"/>',
        # rim
        f'<rect x="22.5" y="25.5" width="19" height="5" rx="2.5" fill="{GOLD}" stroke="{INK}" stroke-width="2.6"/>',
        # shine
        f'<path d="M22 39 C19.8 41.5 19.4 44 19.8 45.5" fill="none" stroke="{CREAM}" '
        f'stroke-width="2.4" stroke-linecap="round"/>',
    ])


def icon(full_square=False):
    """full_square: no rounded corners or outline, for the home screen icon."""
    if full_square:
        tile = f'<rect width="64" height="64" fill="{INDIGO}"/>'
    else:
        tile = f'<rect x="1" y="1" width="62" height="62" rx="13" fill="{INDIGO}" stroke="{INK}" stroke-width="2"/>'
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64">{tile}{pot()}</svg>\n'


def main():
    svg = icon()
    with open(os.path.join(OUT, 'favicon.svg'), 'w') as fh:
        fh.write(svg)
    print('wrote web/public/favicon.svg')
    try:
        import cairosvg
        from PIL import Image
    except ImportError:
        print('cairosvg or Pillow missing: favicon.ico and apple-touch-icon.png not updated')
        return

    def png(source, size):
        data = cairosvg.svg2png(bytestring=source.encode(), output_width=size, output_height=size)
        return Image.open(io.BytesIO(data)).convert('RGBA')

    sizes = [16, 32, 48]
    frames = [png(svg, s) for s in sizes]
    frames[-1].save(os.path.join(OUT, 'favicon.ico'), format='ICO',
                    sizes=[(s, s) for s in sizes], append_images=frames[:-1])
    print('wrote web/public/favicon.ico')
    png(icon(full_square=True), 180).convert('RGB').save(
        os.path.join(OUT, 'apple-touch-icon.png'), optimize=True)
    print('wrote web/public/apple-touch-icon.png')


if __name__ == '__main__':
    main()
