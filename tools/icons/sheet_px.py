# Renders the pixel-style comparison sheet: routine-icons-px-sketch.png, and the 16-px strips.
import sys
sys.path.insert(0, '/root/icons')
from icons_px import G, place
import icons as old
from PIL import Image, ImageDraw, ImageFont

try:
    F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 13)
    FB = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 16)
    FS = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 11)
except OSError:
    F = FB = FS = ImageFont.load_default()

# Psi-like grid colours
GRID_BG = (43, 43, 43); GRID_LINE = (62, 62, 62); PIECE = (28, 28, 28)
WHITE = (240, 240, 240); SHADOW = (0, 0, 0)
# Semiotic Standard palette (approximations from film stills, chrisib/semiotic-standard)
COBB = {'yellow': (247, 164, 0), 'red': (174, 0, 1), 'blue': (26, 57, 124), 'green': (17, 83, 47),
        'grey': (123, 123, 123), 'black': (0, 0, 0), 'white': (255, 255, 255)}
TILE = {'control': ('yellow', 'black'), 'action': ('red', 'white'), 'value': ('grey', 'black'),
        'sensor': ('blue', 'white'), 'operator': ('black', 'white'), 'connector': (None, 'white')}
# variant C: the glyph itself in the category colour, lifted where needed to read on the dark grid
TINT = {'control': (247, 164, 0), 'action': (226, 70, 60), 'value': (200, 200, 200), 'sensor': (110, 150, 230),
        'operator': (240, 240, 240), 'connector': (240, 240, 240)}


def icon(name, variant):
    """the 16 x 16 piece as the editor would draw it (RGBA, transparent outside the piece)"""
    kind = G[name][0]
    grid = place(name)
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = im.load()
    if variant == 'B':
        tile, ink = TILE[kind]
        if tile:
            for y in range(15):
                for x in range(15): px[x, y] = COBB[tile] + (255,)
        ink = COBB[ink] + (255,)
        for y in range(16):
            for x in range(16):
                if grid[y][x]: px[x, y] = ink
        return im
    ink = (WHITE if variant == 'A' else TINT[kind]) + (255,)
    for y in range(16):
        for x in range(16):
            if grid[y][x] and x < 15 and y < 15: px[x + 1, y + 1] = SHADOW + (255,)
    for y in range(16):
        for x in range(16):
            if grid[y][x]: px[x, y] = ink
    return im


def cell(im, variant, kind, scale):
    """an 18 x 18 editor cell holding the piece, scaled"""
    c = Image.new('RGB', (18, 18), GRID_BG)
    d = ImageDraw.Draw(c)
    d.rectangle([0, 0, 17, 17], outline=GRID_LINE)
    if variant != 'B' and kind != 'connector': d.rectangle([1, 1, 16, 16], fill=PIECE)
    c.paste(im, (1, 1), im)
    return c.resize((18 * scale, 18 * scale), Image.NEAREST)


if __name__ == '__main__' and len(sys.argv) > 1 and sys.argv[1] == 'preview':
    names = list(G)
    Z = 6
    W = 10
    out = Image.new('RGB', (W * 18 * Z, ((len(names) + W - 1) // W) * 18 * Z * 2), (20, 20, 20))
    for i, n in enumerate(names):
        x, y = (i % W) * 18 * Z, (i // W) * 18 * Z * 2
        out.paste(cell(icon(n, 'A'), 'A', G[n][0], Z), (x, y))
        out.paste(cell(icon(n, 'B'), 'B', G[n][0], Z), (x, y + 18 * Z))
    out.save('/root/icons/preview.png')
    print(out.size)


def build():
    names = list(G)
    groups = [('Control', 'control'), ('Actions', 'action'), ('Values: constants', 'value'), ('Values: sensors', 'sensor'),
              ('Values: operators', 'operator'), ('Connectors', 'connector')]
    Z = 4; CS = 18 * Z; TRIP = 3 * CS + 4; GAP = 26; PER = 5
    W = 40 + PER * (TRIP + GAP)
    sheet = Image.new('RGB', (W, 4200), (250, 250, 248))
    d = ImageDraw.Draw(sheet)
    d.text((20, 14), 'Maid Brain routines: icon sketches, pixel style (second sheet, for comparison)', fill=(30, 30, 30), font=FB)
    d.text((20, 38), 'Each piece three ways, shown 4x: A white on the dark grid with a 1-px shadow (after Psi); '
           'B flat tiles in the Semiotic Standard colours (after Ron Cobb);', fill=(70, 70, 70), font=F)
    d.text((20, 56), 'C the glyph in its category colour on the dark grid. Every glyph: one tone, odd width and height, '
           'bounding box centred on pixel (7, 7) of the 16 x 16 texture.', fill=(70, 70, 70), font=F)
    y = 88
    for title, kind in groups:
        d.text((20, y), title, fill=(60, 60, 60), font=FB)
        y += 26
        items = [n for n in names if G[n][0] == kind]
        for i, n in enumerate(items):
            if i and i % PER == 0: y += CS + 30
            x = 20 + (i % PER) * (TRIP + GAP)
            for j, v in enumerate('ABC'):
                sheet.paste(cell(icon(n, v), v, kind, Z), (x + j * (CS + 2), y))
            tw = d.textlength(n, font=FS)
            d.text((x + (TRIP - tw) / 2, y + CS + 4), n, fill=(40, 40, 40), font=FS)
        y += CS + 36
    # key for the three columns
    d.text((20, y), 'In each triplet: A (left), B (middle), C (right). B colours: yellow control, red actions, grey constants, '
           'blue sensors, black operators (Cobb\'s green is left free).', fill=(70, 70, 70), font=F)
    y += 34

    # real size and 2x, all three and the first sketch, in 18-pixel cells
    d.text((20, y), 'Real size (1x) and 2x, in the editor\'s 18-pixel cells; the first sketch for comparison', fill=(60, 60, 60), font=FB)
    y += 28
    oldmap = {n: (k, c) for n, k, c in old.ICONS}
    def oldcell(n, scale):
        k, c = oldmap[n]
        im = Image.new('RGB', (18, 18), old.BG[k])
        ImageDraw.Draw(im).rectangle([0, 0, 17, 17], outline=old.EDGE[k])
        o = old.to_image(c); im.paste(o, (1, 1), o)
        return im.resize((18 * scale, 18 * scale), Image.NEAREST)
    rows = [('A', lambda n, s: cell(icon(n, 'A'), 'A', G[n][0], s)), ('B', lambda n, s: cell(icon(n, 'B'), 'B', G[n][0], s)),
            ('C', lambda n, s: cell(icon(n, 'C'), 'C', G[n][0], s)), ('first', oldcell)]
    for label, fn in rows:
        d.text((20, y + 3), label, fill=(60, 60, 60), font=F)
        for i, n in enumerate(names):
            sheet.paste(fn(n, 1), (70 + i * 18, y))
        y += 22
    y += 10
    half = (len(names) + 1) // 2
    for label, fn in rows:
        d.text((20, y + 10), label, fill=(60, 60, 60), font=F)
        for part in (0, 1):
            for i, n in enumerate(names[part * half:(part + 1) * half]):
                sheet.paste(fn(n, 2), (70 + i * 36, y + part * 38))
        y += 82
    y += 10

    # the main tab's example routine, three ways
    d.text((20, y), "The main tab's example routine on a 7 x 4 grid, 3x (items and tasks show the game's own icons; here stand-ins)",
           fill=(60, 60, 60), font=FB)
    y += 28
    def stand_in(colour):
        c = old.canvas(); old.disc(c, 8, 8, 6.5, 'k'); old.disc(c, 8, 8, 5.5, colour)
        return old.to_image(c)
    wheat, farm = stand_in('y'), stand_in('n')
    layout = {(1, 0): 'Number', (2, 0): 'Place', (3, 0): farm, (5, 0): wheat,
              (0, 1): 'Start', (1, 1): 'Repeat', (2, 1): 'Go to', (3, 1): 'Work as', (4, 1): 'If', (5, 1): 'Store', (6, 1): 'Place',
              (1, 2): 'Report', (3, 2): 'Hours', (4, 2): '≥', (5, 2): 'Number', (3, 3): wheat, (4, 3): 'in bag'}
    # markers: (cell, side, direction) with side 'r' (right edge) or 'b' (bottom edge) of the cell
    flow = [((c, 1), 'r', 'r') for c in range(5)] + [((1, 1), 'b', 'd')]
    vals = [((1, 0), 'b', 'd'), ((2, 0), 'b', 'd'), ((3, 0), 'b', 'd'), ((5, 0), 'b', 'd'), ((5, 1), 'r', 'l'),
            ((3, 1), 'b', 'u'), ((4, 1), 'b', 'u'), ((4, 2), 'r', 'l'), ((4, 2), 'b', 'u'), ((3, 3), 'r', 'r')]
    Zg = 3
    for vi, v in enumerate('ABC'):
        gw, gh = 7 * 18, 4 * 18
        g_im = Image.new('RGB', (gw + 1, gh + 1), GRID_BG)
        gd = ImageDraw.Draw(g_im)
        for cx in range(8): gd.line([cx * 18, 0, cx * 18, gh], fill=GRID_LINE)
        for cy in range(5): gd.line([0, cy * 18, gw, cy * 18], fill=GRID_LINE)
        for (cx, cy), what in layout.items():
            if isinstance(what, str):
                kind = G[what][0]; im = icon(what, v)
            else:
                kind = 'value'; im = what
                if v == 'B':
                    t = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
                    ImageDraw.Draw(t).rectangle([0, 0, 14, 14], fill=COBB['grey'])
                    t.paste(what, (0, 0), what); im = t
            if v != 'B': gd.rectangle([cx * 18 + 1, cy * 18 + 1, cx * 18 + 16, cy * 18 + 16], fill=PIECE)
            g_im.paste(im, (cx * 18 + 1, cy * 18 + 1), im)
        def tri(cxy, side, dirn, colour):
            cx, cy = cxy
            if side == 'r': mx, my = cx * 18 + 17.5, cy * 18 + 8.5
            else: mx, my = cx * 18 + 8.5, cy * 18 + 17.5
            pts = {'r': [(mx - 1, my - 2), (mx + 1, my), (mx - 1, my + 2)], 'l': [(mx + 1, my - 2), (mx - 1, my), (mx + 1, my + 2)],
                   'd': [(mx - 2, my - 1), (mx + 2, my - 1), (mx, my + 1)], 'u': [(mx - 2, my + 1), (mx + 2, my + 1), (mx, my - 1)]}[dirn]
            gd.polygon(pts, fill=colour)
        for m in flow: tri(*m, COBB['yellow'] if v != 'B' else (255, 255, 255))
        for m in vals: tri(*m, (170, 170, 170))
        big = g_im.resize(((gw + 1) * Zg, (gh + 1) * Zg), Image.NEAREST)
        gx = 20 + vi * ((gw + 1) * Zg + 24)
        sheet.paste(big, (gx, y))
        d.text((gx, y + (gh + 1) * Zg + 6), {'A': 'A: white, after Psi', 'B': 'B: Semiotic Standard tiles',
                                              'C': 'C: category-coloured glyphs'}[v], fill=(60, 60, 60), font=F)
    y += 4 * 18 * Zg + 30
    d.text((20, y), 'Markers on the cell edges: yellow (white in B) flow, the next step or a loop\'s body; grey a value '
           'going into a parameter, pointing the way it goes.', fill=(70, 70, 70), font=F)
    y += 26
    sheet = sheet.crop((0, 0, W, y))
    sheet.save('/root/icons/routine-icons-px-sketch.png')
    # the textures themselves: one strip per variant, 16 x 16 each, in sheet order
    for v in 'ABC':
        strip = Image.new('RGBA', (16 * len(names), 16), (0, 0, 0, 0))
        for i, n in enumerate(names): strip.paste(icon(n, v), (16 * i, 0))
        strip.save(f'/root/icons/routine-icons-px-{v}-16.png')
    # and the bare glyphs (white, no shadow): what an Aseprite edit would start from
    strip = Image.new('RGBA', (16 * len(names), 16), (0, 0, 0, 0))
    px = strip.load()
    for i, n in enumerate(names):
        grid = place(n)
        for yy in range(16):
            for xx in range(16):
                if grid[yy][xx]: px[16 * i + xx, yy] = (255, 255, 255, 255)
    strip.save('/root/icons/routine-icons-px-glyphs-16.png')
    print(sheet.size)


if __name__ == '__main__' and len(sys.argv) == 1:
    build()
