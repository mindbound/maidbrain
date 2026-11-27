# Writes the editor's icon atlas (style A: white glyph, 1-px black shadow at +1,+1, transparent elsewhere), 16 icons a
# row in the order of icons_px.G, and prints that order as a Java array for client/RoutineIcons.java.
# Usage: python3 atlas_px.py <out.png>
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icons_px import G, place
from PIL import Image

WHITE = (240, 240, 240, 255)
SHADOW = (0, 0, 0, 255)


def icon(name):
    grid = place(name)
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            if grid[y][x] and x < 15 and y < 15: px[x + 1, y + 1] = SHADOW
    for y in range(16):
        for x in range(16):
            if grid[y][x]: px[x, y] = WHITE
    return im


if __name__ == '__main__':
    names = list(G)
    rows = (len(names) + 15) // 16
    atlas = Image.new('RGBA', (256, 16 * rows), (0, 0, 0, 0))
    for i, n in enumerate(names): atlas.paste(icon(n), (16 * (i % 16), 16 * (i // 16)))
    atlas.save(sys.argv[1])
    print('{' + ', '.join('"' + n + '"' for n in names) + '}')
    print(len(names), 'icons,', atlas.size)
