# Maid Brain routine editor: 16x16 pixel-art icon sketches (sheet for review)
from PIL import Image, ImageDraw
import math

PAL = {
 'k': (35,35,35), 'w': (244,244,244), 'l': (200,200,200), 'g': (140,140,140), 'd': (85,85,85),
 'r': (216,60,60), 'R': (142,31,31), 'o': (239,148,51), 'O': (176,96,24), 'y': (245,213,71), 'Y': (184,149,32),
 'n': (76,175,80), 'N': (46,107,49), 'b': (74,144,226), 'B': (36,83,143), 'c': (95,211,211), 'C': (40,140,140),
 'p': (240,140,180), 'P': (190,70,120), 'm': (139,90,43), 'M': (92,58,26), 't': (201,160,99), 'T': (160,120,60),
 's': (240,200,160), 'S': (200,150,110), 'h': (90,60,40), 'v': (155,123,224),
}

def canvas():
    return [['.'] * 16 for _ in range(16)]

def put(c, x, y, ch):
    if 0 <= x < 16 and 0 <= y < 16: c[y][x] = ch

def rect(c, x0, y0, x1, y1, ch):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1): put(c, x, y, ch)

def frame(c, x0, y0, x1, y1, ch):
    for x in range(x0, x1 + 1): put(c, x, y0, ch); put(c, x, y1, ch)
    for y in range(y0, y1 + 1): put(c, x0, y, ch); put(c, x1, y, ch)

def glyph(c, x, y, rows, ch, on='X'):
    for j, row in enumerate(rows):
        for i, v in enumerate(row):
            if v == on: put(c, x + i, y + j, ch)

def art(rows):
    c = canvas()
    assert len(rows) == 16, len(rows)
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, row, len(row))
        for x, ch in enumerate(row): c[y][x] = ch
    return c

def shape(points, fill, outline='k'):
    """a filled polygon, aliased, with a 1-px outline"""
    im = Image.new('L', (16, 16), 0)
    d = ImageDraw.Draw(im)
    d.polygon(points, fill=1, outline=2)
    c = canvas()
    for y in range(16):
        for x in range(16):
            v = im.getpixel((x, y))
            if v == 1: c[y][x] = fill
            elif v == 2: c[y][x] = outline
    return c

def ring(c, cx, cy, r0, r1, ch, gap=None):
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            if r0 <= d <= r1:
                a = math.degrees(math.atan2(dy, dx)) % 360
                if gap and gap[0] <= a <= gap[1]: continue
                put(c, x, y, ch)

def disc(c, cx, cy, r, ch):
    for y in range(16):
        for x in range(16):
            if math.hypot(x + 0.5 - cx, y + 0.5 - cy) <= r: put(c, x, y, ch)

FONT = {
 '0': ['XXX','X.X','X.X','X.X','XXX'], '1': ['.X.','XX.','.X.','.X.','XXX'], '2': ['XXX','..X','XXX','X..','XXX'],
 '3': ['XXX','..X','.XX','..X','XXX'], 'A': ['.X.','X.X','XXX','X.X','X.X'], 'N': ['X..X','XX.X','X.XX','X..X','X..X'],
 'D': ['XX.','X.X','X.X','X.X','XX.'], 'O': ['.X.','X.X','X.X','X.X','.X.'], 'R': ['XX.','X.X','XX.','X.X','X.X'],
 'T': ['XXX','.X.','.X.','.X.','.X.'], '#': ['.X.X.','XXXXX','.X.X.','XXXXX','.X.X.'],
}

def text(c, s, y, ch, scale=1):
    w = sum(len(FONT[t][0]) * scale + scale for t in s) - scale
    x = (16 - w) // 2
    for t in s:
        g = FONT[t]
        for j, row in enumerate(g):
            for i, v in enumerate(row):
                if v == 'X': rect(c, x + i * scale, y + j * scale, x + i * scale + scale - 1, y + j * scale + scale - 1, ch)
        x += len(g[0]) * scale + scale

def chest(c, y0=6):
    rect(c, 2, y0, 13, y0 + 8, 'm'); frame(c, 2, y0, 13, y0 + 8, 'k')
    for x in range(3, 13): put(c, x, y0 + 3, 'M')
    rect(c, 7, y0 + 2, 8, y0 + 4, 'y'); frame(c, 7, y0 + 2, 8, y0 + 4, 'k')
    for x in range(3, 13): put(c, x, y0 + 1, 't')

def loop_arrow(c, col='B'):
    ring(c, 8, 8, 4.6, 6.6, col, gap=(300, 345))
    glyph(c, 11, 1, ['XXXX', '.XXX', '..XX', '...X'], col)

ICONS = []
def icon(name, kind):
    def deco(f):
        ICONS.append((name, kind, f()))
        return f
    return deco

# --- control --------------------------------------------------------------------------------------------------------
@icon('Start', 'control')
def _():
    return shape([(4, 1), (4, 14), (12.5, 7.5)], 'n')

@icon('If', 'control')
def _():
    c = shape([(7.5, 0), (15, 7.5), (7.5, 15), (0, 7.5)], 'y')
    glyph(c, 6, 4, ['.XX.', 'X..X', '...X', '..X.', '.X..', '....', '.X..'], 'k')
    return c

@icon('Else', 'control')
def _():
    c = shape([(7.5, 0), (15, 7.5), (7.5, 15), (0, 7.5)], 'l')
    glyph(c, 5, 5, ['X...X', '.X.X.', '..X..', '.X.X.', 'X...X'], 'r')
    return c

@icon('Repeat', 'control')
def _():
    c = canvas(); loop_arrow(c, 'B'); text(c, '3', 6, 'k'); return c

@icon('While', 'control')
def _():
    c = canvas(); loop_arrow(c, 'B')
    glyph(c, 6, 5, ['..X..'.replace('X', 'X'), '.XXX.', 'XXXXX', '.XXX.', '..X..'], 'y')
    glyph(c, 6, 5, ['..X..', '.X.X.', 'X...X', '.X.X.', '..X..'], 'k')
    return c

@icon('Wait until', 'control')
def _():
    return art([
        '................',
        '...kkkkkkkkkk...',
        '...kTTTTTTTTk...',
        '....kwwwwwwk....',
        '....kyyyyyyk....',
        '.....kyyyyk.....',
        '......kyyk......',
        '.......kk.......',
        '......kwyk......',
        '.....kwwywk.....',
        '....kwwyywwk....',
        '....kwyyyywk....',
        '...kTTTTTTTTk...',
        '...kkkkkkkkkk...',
        '................',
        '................'])

@icon('Stop', 'control')
def _():
    c = shape([(5, 1), (10, 1), (14, 5), (14, 10), (10, 14), (5, 14), (1, 10), (1, 5)], 'r')
    rect(c, 4, 7, 11, 8, 'w')
    return c

# --- actions --------------------------------------------------------------------------------------------------------
@icon('Go to', 'action')
def _():
    return art([
        '................',
        '................',
        '......kkkkk.....',
        '......kmmMk.....',
        '......kmmMk.....',
        '.kkk..kmmMk.....',
        '......kmmMk.....',
        '..kkk.kmmMkkk...',
        '......kmmmmmMkk.',
        '.kkkk.kmmmmmmMk.',
        '......kmmmmmmmk.',
        '......kkkkkkkkk.',
        '......kdddddddk.',
        '.......kkkkkkk..',
        '................',
        '................'])

@icon('Come to you', 'action')
def _():
    return art([
        '................',
        '.......kkkkkk...',
        '.......khhhhk...',
        '.......kssssk...',
        '.......kskksk...',
        '.......kssssk...',
        '.......kkkkkk...',
        '........kbbk....',
        '..kk...kbbbbk...',
        '.kok...kbbbbk...',
        'kooook.kbbbbk...',
        '.kok...kbbbbk...',
        '..kk...kkkkkk...',
        '.........kBk....',
        '.........kkk....',
        '................'])

@icon('Stay', 'action')
def _():
    c = canvas()
    rect(c, 4, 3, 6, 12, 'B'); frame(c, 3, 2, 7, 13, 'k'); rect(c, 4, 3, 6, 12, 'b')
    rect(c, 9, 3, 11, 12, 'b'); frame(c, 8, 2, 12, 13, 'k')
    return c

@icon('Work as', 'action')
def _():
    return art([
        '................',
        '..kkkkkk........',
        '..klllllk.......',
        '..kkkkllk.......',
        '......kllk......',
        '.......kMMk.....',
        '........kMMk....',
        '.........kMMk...',
        '..........kMMk..',
        '...........kMMk.',
        '............kMk.',
        '.............kk.',
        '................',
        '................',
        '................',
        '................'])

@icon('Take', 'action')
def _():
    c = canvas(); chest(c, 7)
    glyph(c, 5, 0, ['..XX..', '.XXXX.', 'XXXXXX', '..XX..', '..XX..', '..XX..'], 'n')
    glyph(c, 5, 0, ['..XX..', '.X..X.', 'X....X', '.....'], 'N')
    return c

@icon('Store', 'action')
def _():
    c = canvas(); chest(c, 7)
    glyph(c, 5, 0, ['..XX..', '..XX..', '..XX..', 'XXXXXX', '.XXXX.', '..XX..'], 'b')
    return c

@icon('Look in', 'action')
def _():
    c = canvas(); chest(c, 7)
    glyph(c, 3, 1, ['..XXXXXX..', '.XwwwwwwX.', 'XwwwbbwwwX', '.XwwwwwwX.', '..XXXXXX..'], 'k')
    glyph(c, 3, 1, ['..........', '..wwwwww..', '.www..www.', '..wwwwww..', '..........'], 'w')
    glyph(c, 3, 1, ['..........', '..........', '....XX....', '..........', '..........'], 'B')
    return c

@icon('Look around', 'action')
def _():
    c = canvas()
    ring(c, 8, 8, 6.2, 7.6, 'C', gap=(80, 100))
    glyph(c, 2, 5, ['..XXXXXXXX..', '.XwwwwwwwwX.', 'XwwwBBBBwwwX', 'XwwwBkkBwwwX', '.XwwwwwwwwX.', '..XXXXXXXX..'], 'k')
    for y, row in enumerate(['..XXXXXXXX..', '.XwwwwwwwwX.', 'XwwwBBBBwwwX', 'XwwwBkkBwwwX', '.XwwwwwwwwX.', '..XXXXXXXX..']):
        for x, v in enumerate(row):
            if v in 'wBk': put(c, 2 + x, 5 + y, v)
    return c

@icon('Hand over', 'action')
def _():
    return art([
        '................',
        '.....kkkkk......',
        '.....kyyyk......',
        '.....kyYyk......',
        '.....kkkkk......',
        '................',
        '..kk.kk.kk......',
        '.ksskssksskk....',
        '.ksssssssssk.kk.',
        '.kssssssssskksk.',
        '.ksssssssssssk..',
        '..ksssssssssk...',
        '..kSSSSSSSSk....',
        '...kkkkkkkk.....',
        '................',
        '................'])

@icon('Report', 'action')
def _():
    return art([
        '................',
        '..kkkkkkkkkkkk..',
        '.kwwwwwwwwwwwwk.',
        '.kwwwwwwwwwwwwk.',
        '.kwwkkwwkkwwkkwk'[:16],
        '.kwwkkwwkkwwkkwk'[:16],
        '.kwwwwwwwwwwwwk.',
        '.kwwwwwwwwwwwwk.',
        '..kkkkwwkkkkkk..',
        '......kwk.......',
        '......kk........',
        '................',
        '................',
        '................',
        '................',
        '................'])

@icon('Note', 'action')
def _():
    return art([
        '...........kk...',
        '..........kwk...',
        '..kkkkkkkkwkk...',
        '..kwwwwwkwkwk...',
        '..kwkkkkwkkwk...',
        '..kwwwwkwkwwk...',
        '..kwkkkwkkwwk...',
        '..kwwwwkkwwwk...',
        '..kwkkkkkkwwk...',
        '..kwwwwwwwwwk...',
        '..kwkkkkkkwwk...',
        '..kwwwwwwwwwk...',
        '..kwkkkkkwwwk...',
        '..kwwwwwwwwwk...',
        '..kkkkkkkkkkk...',
        '................'])

# --- values: constants ------------------------------------------------------------------------------------------------
@icon('Place', 'value')
def _():
    return art([
        '................',
        '.....kkkkkk.....',
        '....krrrrrrk....',
        '...krrrrrrrrk...',
        '...krrrwwrrrk...',
        '...krrwwwwrrk...',
        '...krrwwwwrrk...',
        '...krrrwwrrrk...',
        '....krrrrrrk....',
        '....krrrrrrk....',
        '.....krrrrk.....',
        '.....krrrrk.....',
        '......krrk......',
        '......krrk......',
        '.......kk.......',
        '................'])

@icon('Text', 'value')
def _():
    c = canvas()
    six = ['.XX', 'X..', 'XXX', 'XXX']
    nine = ['XXX', 'XXX', '..X', 'XX.']
    glyph(c, 2, 3, six, 'k'); glyph(c, 6, 3, six, 'k')
    glyph(c, 7, 9, nine, 'k'); glyph(c, 11, 9, nine, 'k')
    return c

@icon('Hours', 'value')
def _():
    c = canvas(); disc(c, 8, 8, 7, 'k'); disc(c, 8, 8, 6, 'w')
    for x, y in [(7, 2), (8, 2), (13, 7), (13, 8), (7, 13), (8, 13), (2, 7), (2, 8)]: put(c, x, y, 'g')
    for y in range(4, 9): put(c, 7, y, 'k')
    for x in range(7, 11): put(c, x, 8, 'k')
    return c

@icon('True', 'value')
def _():
    c = canvas()
    glyph(c, 1, 3, ['...........XX', '..........XXX', '.........XXX.', '........XXX..', 'XX.....XXX...', 'XXX...XXX....', '.XXX.XXX.....', '..XXXXX......', '...XXX.......', '....X........'], 'n')
    return c

@icon('False', 'value')
def _():
    c = canvas()
    glyph(c, 2, 2, ['XX........XX', 'XXX......XXX', '.XXX....XXX.', '..XXX..XXX..', '...XXXXXX...', '....XXXX....', '....XXXX....', '...XXXXXX...', '..XXX..XXX..', '.XXX....XXX.', 'XXX......XXX', 'XX........XX'], 'r')
    return c

@icon('Number', 'value')
def _():
    c = canvas(); text(c, '32', 3, 'k', 2); return c

# --- values: sensors --------------------------------------------------------------------------------------------------
@icon('in bag', 'sensor')
def _():
    return art([
        '................',
        '......kkkk......',
        '.....kttttk.....',
        '......kTTk......',
        '.....kkkkkk.....',
        '....kttttttk....',
        '...kttttttttk...',
        '..kttttttttttk..',
        '..ktttTTTTtttk..',
        '.ktttTttttTtttk.',
        '.ktttTttttTtttk.',
        '.ktttttttttttTk.',
        '.kTtttttttttTTk.',
        '..kTTTTTTTTTTk..',
        '...kkkkkkkkkk...',
        '................'])

@icon('in containers', 'sensor')
def _():
    c = canvas(); chest(c, 7); text(c, '#', 0, 'k'); return c

@icon('hostiles in sight', 'sensor')
def _():
    return art([
        '................',
        '....kkkkkkkk....',
        '...kwwwwwwwwk...',
        '..kwwwwwwwwwwk..',
        '..kwwwwwwwwwwk..',
        '..kwkkkwwkkkwk..',
        '..kwkrkwwkrkwk..',
        '..kwkkkwwkkkwk..',
        '..kwwwwkkwwwwk..',
        '...kwwwwwwwwk...',
        '....kwkwkwkk....',
        '....kwkwkwkk....',
        '.....kkkkkk.....',
        '................',
        '................',
        '................'])

HEART = ['.kk...kk.', 'kXXk.kXXk', 'kXXXkXXXk', 'kXXXXXXXk', '.kXXXXXk.', '..kXXXk..', '...kXk...', '....k....']
@icon('health', 'sensor')
def _():
    c = canvas()
    for y, row in enumerate(HEART):
        for x, v in enumerate(row):
            if v == 'k': put(c, 3 + x, 4 + y, 'k')
            elif v == 'X': put(c, 3 + x, 4 + y, 'r')
    put(c, 5, 6, 'w')
    return c

@icon('food', 'sensor')
def _():
    return art([
        '................',
        '................',
        '................',
        '....kkkkkkkk....',
        '..kkttttttttkk..',
        '.kttTttTttTtttk.',
        '.ktttTttTttTttk.',
        'kttttttttttttttk',
        'kTttttttttttttTk',
        'kTTttttttttttTTk',
        '.kTTTTTTTTTTTTk.',
        '..kkkkkkkkkkkk..',
        '................',
        '................',
        '................',
        '................'])

@icon('time', 'sensor')
def _():
    c = canvas()
    for a in range(0, 360, 45):
        x = 8 + 6.5 * math.cos(math.radians(a)); y = 8 + 6.5 * math.sin(math.radians(a))
        put(c, int(x), int(y), 'o')
    disc(c, 8, 8, 4.2, 'k'); disc(c, 8, 8, 3.4, 'y')
    return c

@icon('raining', 'sensor')
def _():
    return art([
        '................',
        '......kkkk......',
        '....kkwwwwk.....',
        '...kwwwwwwwkk...',
        '..kwwwwwwwwwwk..',
        '.kwwwwwwwwwwwwk.',
        '.kllllllllllllk.',
        '..kkkkkkkkkkkk..',
        '................',
        '...b...b...b....',
        '..b...b...b.....',
        '................',
        '....b...b...b...',
        '...b...b...b....',
        '................',
        '................'])

@icon('season', 'sensor')
def _():
    return art([
        '................',
        '...........kk...',
        '........kkkok...',
        '......kkooook...',
        '.....kooyooook..',
        '....koooyoooook.',
        '...koooyooooook.',
        '...kooyoooooOk..',
        '..koooyooooOk...',
        '..kooyoooOOk....',
        '..koyoooOkk.....',
        '..kyOOOkk.......',
        '.kykkkk.........',
        '.kk.............',
        'k...............',
        '................'])

@icon('master near', 'sensor')
def _():
    c = canvas(); ring(c, 8, 8, 6.4, 7.4, 'g')
    glyph(c, 5, 4, ['kkkkkk', 'khhhhk', 'kssssk', 'kskksk', 'kssssk', 'kkkkkk', '.kbbk.', 'kbbbbk'], 'k', on='k')
    for y, row in enumerate(['kkkkkk', 'khhhhk', 'kssssk', 'kskksk', 'kssssk', 'kkkkkk', '.kbbk.', 'kbbbbk']):
        for x, v in enumerate(row):
            if v != '.': put(c, 5 + x, 4 + y, v)
    return c

@icon('favorability', 'sensor')
def _():
    c = canvas()
    for y, row in enumerate(HEART):
        for x, v in enumerate(row):
            if v == 'k': put(c, 2 + x, 6 + y, 'k')
            elif v == 'X': put(c, 2 + x, 6 + y, 'p')
    glyph(c, 9, 0, ['...X...', '...X...', '..XXX..', 'XXXXXXX', '..XXX..', '...X...', '...X...'], 'y')
    return c

@icon('last step worked', 'sensor')
def _():
    c = canvas(); rect(c, 2, 2, 13, 13, 'w'); frame(c, 1, 1, 14, 14, 'k')
    glyph(c, 3, 4, ['........X', '.......XX', '......XX.', 'X....XX..', 'XX..XX...', '.XXXX....', '..XX.....'], 'n')
    glyph(c, 11, 9, ['X.X', '.X.', 'X.X'], 'r')
    return c

@icon('loop count', 'sensor')
def _():
    c = canvas(); loop_arrow(c, 'B'); text(c, '#', 6, 'k'); return c

# --- operators ------------------------------------------------------------------------------------------------------
def op(name, rows):
    @icon(name, 'operator')
    def _():
        c = canvas()
        h = len(rows); w = len(rows[0])
        glyph(c, (16 - w) // 2, (16 - h) // 2, rows, 'k')
        return c

op('+', ['..XX..', '..XX..', 'XXXXXX', 'XXXXXX', '..XX..', '..XX..'])
op('-', ['XXXXXX', 'XXXXXX'])
op('×', ['XX..XX', '.XXXX.', '..XX..', '.XXXX.', 'XX..XX'])
op('÷', ['..XX..', '......', 'XXXXXX', 'XXXXXX', '......', '..XX..'])
op('=', ['XXXXXX', 'XXXXXX', '......', 'XXXXXX', 'XXXXXX'])
op('≠', ['....XX', 'XXXXXX', 'XXXXXX', '..XX..', 'XXXXXX', 'XXXXXX', 'XX....'])
LT = ['......XX', '....XXXX', '..XXXX..', 'XXXX....', '..XXXX..', '....XXXX', '......XX']
op('<', LT)
op('≤', LT[1:6] + ['........', 'XXXXXXXX'])
op('>', [r[::-1] for r in LT])
op('≥', [r[::-1] for r in LT[1:6]] + ['........', 'XXXXXXXX'])

def word(name, s):
    @icon(name, 'operator')
    def _():
        c = canvas(); text(c, s, 5, 'k'); return c

word('and', 'AND'); word('or', 'OR'); word('not', 'NOT')

@icon('Connector', 'connector')
def _():
    c = canvas(); rect(c, 0, 7, 15, 8, 'O'); return c

@icon('Connector (turn)', 'connector')
def _():
    c = canvas(); rect(c, 0, 7, 8, 8, 'O'); rect(c, 7, 7, 8, 15, 'O'); return c

# --- render ---------------------------------------------------------------------------------------------------------
BG = {'control': (233, 228, 251), 'action': (225, 245, 238), 'value': (236, 234, 228), 'sensor': (236, 234, 228),
      'operator': (236, 234, 228), 'connector': (245, 245, 245)}
EDGE = {'control': (83, 74, 183), 'action': (15, 110, 86), 'value': (95, 94, 90), 'sensor': (95, 94, 90),
        'operator': (95, 94, 90), 'connector': (180, 180, 180)}

def to_image(c, bg=None):
    im = Image.new('RGBA', (16, 16), bg + (255,) if bg else (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            ch = c[y][x]
            if ch != '.': im.putpixel((x, y), PAL[ch] + (255,))
    return im
