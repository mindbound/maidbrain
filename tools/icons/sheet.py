import sys
sys.path.insert(0, '/root/icons')
from icons import *
from PIL import Image, ImageDraw, ImageFont

try:
    F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 13)
    FB = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 16)
    FS = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 11)
except OSError:
    F = FB = FS = ImageFont.load_default()

S = 5           # zoom of the big icons
CELL = 16 * S + 8
COLW = CELL + 22
groups = [('Control', ['control']), ('Actions', ['action']), ('Values: constants', ['value']), ('Values: sensors', ['sensor']),
          ('Values: operators', ['operator']), ('Connectors', ['connector'])]
PER_ROW = 10
rows_needed = sum((len([i for i in ICONS if i[1] in ks]) + PER_ROW - 1) // PER_ROW for _, ks in groups)
W = 40 + PER_ROW * COLW
H = 70 + len(groups) * 34 + rows_needed * (CELL + 34) + 420
sheet = Image.new('RGB', (W, H), (250, 250, 248))
d = ImageDraw.Draw(sheet)
d.text((20, 16), 'Maid Brain routines: icon sketches, 16 x 16 (shown 5x; real size and 2x at the bottom)', fill=(30, 30, 30), font=FB)
y = 60
for title, kinds in groups:
    d.text((20, y), title, fill=(60, 60, 60), font=FB)
    y += 28
    items = [i for i in ICONS if i[1] in kinds]
    for n, (name, kind, c) in enumerate(items):
        if n and n % PER_ROW == 0: y += CELL + 34
        x = 20 + (n % PER_ROW) * COLW
        d.rectangle([x, y, x + CELL - 1, y + CELL - 1], fill=BG[kind], outline=EDGE[kind])
        im = to_image(c).resize((16 * S, 16 * S), Image.NEAREST)
        sheet.paste(im, (x + 4, y + 4), im)
        tw = d.textlength(name, font=FS)
        d.text((x + (CELL - tw) / 2, y + CELL + 4), name, fill=(40, 40, 40), font=FS)
    y += CELL + 40

# real size and 2x, on their piece colours
d.text((20, y), 'Real size (1x) and 2x, as in the editor (18-pixel cells)', fill=(60, 60, 60), font=FB)
y += 28
for scale, yy in ((1, y), (2, y + 30)):
    x = 20
    for name, kind, c in ICONS:
        cs = 18 * scale
        d.rectangle([x, yy, x + cs - 1, yy + cs - 1], fill=BG[kind], outline=EDGE[kind])
        im = to_image(c).resize((16 * scale, 16 * scale), Image.NEAREST)
        sheet.paste(im, (x + scale, yy + scale), im)
        x += cs + 2 * scale
        if x > W - 60: break
y += 30 + 44 + 16

# the main tab's example, at 3x
d.text((20, y), "The main tab's example routine on a 7 x 4 grid (3x; items and tasks show the game's own icons in the editor, here stand-ins)", fill=(60, 60, 60), font=FB)
y += 28
byname = {n: (k, c) for n, k, c in ICONS}
def stand_in(letter, colour):
    c = canvas(); disc(c, 8, 8, 6.5, 'k'); disc(c, 8, 8, 5.5, colour)
    return c
wheat = stand_in('W', 'y'); farm = stand_in('F', 'n')
layout = {
    (1, 0): ('value', byname['Number'][1]), (2, 0): ('value', byname['Place'][1]), (3, 0): ('value', farm), (5, 0): ('value', wheat),
    (0, 1): ('control', byname['Start'][1]), (1, 1): ('control', byname['Repeat'][1]), (2, 1): ('action', byname['Go to'][1]),
    (3, 1): ('action', byname['Work as'][1]), (4, 1): ('control', byname['If'][1]), (5, 1): ('action', byname['Store'][1]), (6, 1): ('value', byname['Place'][1]),
    (1, 2): ('action', byname['Report'][1]), (3, 2): ('value', byname['Hours'][1]), (4, 2): ('operator', byname['≥'][1]), (5, 2): ('value', byname['Number'][1]),
    (3, 3): ('value', wheat), (4, 3): ('sensor', byname['in bag'][1]),
}
Z = 3; C = 18 * Z; gx, gy = 20, y
for cx in range(8): d.line([gx + cx * C, gy, gx + cx * C, gy + 4 * C], fill=(200, 200, 200))
for cy in range(5): d.line([gx, gy + cy * C, gx + 7 * C, gy + cy * C], fill=(200, 200, 200))
for (cx, cy), (kind, c) in layout.items():
    x0, y0 = gx + cx * C, gy + cy * C
    d.rectangle([x0 + Z, y0 + Z, x0 + C - Z - 1, y0 + C - Z - 1], fill=BG[kind], outline=EDGE[kind])
    im = to_image(c).resize((16 * Z, 16 * Z), Image.NEAREST)
    sheet.paste(im, (x0 + Z, y0 + Z), im)
# side markers: flow (orange triangles) along row 1, Repeat's next down; values (grey dots)
def flow(x, y, dirn):
    s = 5
    if dirn == 'r': d.polygon([(x - s, y - s), (x + s, y), (x - s, y + s)], fill=(216, 90, 48))
    if dirn == 'd': d.polygon([(x - s, y - s), (x + s, y - s), (x, y + s)], fill=(216, 90, 48))
def dot(x, y): d.ellipse([x - 4, y - 4, x + 4, y + 4], fill=(120, 120, 120))
for cx in range(0, 5): flow(gx + (cx + 1) * C, gy + 1 * C + C // 2, 'r')
flow(gx + 1 * C + C // 2, gy + 2 * C, 'd')
for (cx, cy) in [(1, 1), (2, 1), (3, 1), (5, 1)]: dot(gx + cx * C + C // 2, gy + cy * C)
dot(gx + 6 * C, gy + 1 * C + C // 2); dot(gx + 3 * C + C // 2, gy + 2 * C); dot(gx + 4 * C + C // 2, gy + 2 * C)
dot(gx + 5 * C, gy + 2 * C + C // 2); dot(gx + 4 * C + C // 2, gy + 3 * C); dot(gx + 4 * C, gy + 3 * C + C // 2)
d.text((gx + 7 * C + 20, gy + 10), 'orange: flow (next, body)', fill=(216, 90, 48), font=F)
d.text((gx + 7 * C + 20, gy + 30), 'grey: a value going into a parameter', fill=(100, 100, 100), font=F)
d.text((gx + 7 * C + 20, gy + 50), 'piece colours: violet control, green action, grey value', fill=(60, 60, 60), font=F)
sheet = sheet.crop((0, 0, W, gy + 4 * C + 24))
sheet.save('/root/icons/routine-icons-sketch.png')
# the icons themselves, as one strip of 16x16 textures (what goes into the mod)
strip = Image.new('RGBA', (16 * len(ICONS), 16), (0, 0, 0, 0))
for i, (name, kind, c) in enumerate(ICONS): strip.paste(to_image(c), (16 * i, 0))
strip.save('/root/icons/routine-icons-16.png')
print(len(ICONS), sheet.size)
