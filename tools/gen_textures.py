#!/usr/bin/env python3
"""Generates every texture of the mod procedurally (needs Pillow). Edit colours/patterns and re-run:
    python3 tools/gen_textures.py
Output goes to src/main/resources/assets/webslinger/textures/."""
import os
from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "webslinger", "textures")
RED = (196, 24, 32, 255)
DRED = (140, 14, 22, 255)
BLUE = (30, 56, 150, 255)
DBLUE = (18, 34, 100, 255)
WEB = (150, 18, 26, 255)     # subtle darker-red web lines on red
WEBB = (22, 40, 115, 255)    # subtle darker-blue web lines on blue
WHITE = (245, 245, 250, 255)
BLACK = (12, 12, 14, 255)
GRAY = (110, 114, 124, 255)
LGRAY = (170, 174, 184, 255)
CLEAR = (0, 0, 0, 0)

def save(img, *path):
    p = os.path.join(OUT, *path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)

def fill(d, box, col):
    x0, y0, x1, y1 = box           # x1,y1 exclusive
    d.rectangle([x0, y0, x1 - 1, y1 - 1], fill=col)

def webbing(d, box, col=WEB):
    """Spider-web pattern on a rectangular face: radial lines from the centre + a ring."""
    x0, y0, x1, y1 = box
    cx, cy = (x0 + x1 - 1) / 2.0, (y0 + y1 - 1) / 2.0
    for (tx, ty) in [(x0, y0), (x1 - 1, y0), (x0, y1 - 1), (x1 - 1, y1 - 1),
                     (cx, y0), (cx, y1 - 1), (x0, cy), (x1 - 1, cy)]:
        d.line([cx, cy, tx, ty], fill=col)
    w, h = (x1 - x0) / 2.0, (y1 - y0) / 2.0
    for k in (0.9,):
        pts = [(cx, cy - h * k), (cx + w * k, cy), (cx, cy + h * k), (cx - w * k, cy), (cx, cy - h * k)]
        d.line(pts, fill=col)

def clip_draw(img, box, fn):
    """Run fn on a temp layer and paste only inside box so lines never leak into neighbouring UV faces."""
    x0, y0, x1, y1 = box
    tile = img.crop((x0, y0, x1, y1))
    td = ImageDraw.Draw(tile)
    fn(td, (0, 0, x1 - x0, y1 - y0))
    img.paste(tile, (x0, y0))

# ---------------------------------------------------------------- armor layers (64x32)
def face(img, box, base, web=True):
    d = ImageDraw.Draw(img)
    fill(d, box, base)
    if web:
        clip_draw(img, box, lambda td, b: webbing(td, b, WEB if base in (RED, DRED) else WEBB))

def armor_layer_1():
    img = Image.new("RGBA", (64, 32), CLEAR)
    d = ImageDraw.Draw(img)
    # head: top, bottom, right, front, left, back
    for box in [(8, 0, 16, 8), (16, 0, 24, 8), (0, 8, 8, 16), (16, 8, 24, 16), (24, 8, 32, 16)]:
        face(img, box, RED)
    face(img, (8, 8, 16, 16), RED, web=False)          # front face kept clean for the lenses
    # lenses: white with black rim, angled like the classic mask
    for (lx, rx) in [(9, 13)]:
        for (ex, sign) in [(lx, 1), (rx, -1)]:
            d.polygon([(ex, 12), (ex + 2, 11), (ex + 2, 13), (ex, 13)], fill=BLACK)
            d.rectangle([ex + (0 if sign > 0 else 0), 12, ex + 1, 12], fill=WHITE)
            d.point((ex + 1, 12), fill=WHITE)
            d.point((ex, 12), fill=WHITE)
    # body: top, bottom, right, front, left, back  (red chest, blue lower torso & sides)
    face(img, (20, 16, 28, 20), RED)
    face(img, (28, 16, 36, 20), BLUE)
    face(img, (16, 20, 20, 32), BLUE)
    face(img, (28, 20, 32, 32), BLUE)
    face(img, (32, 20, 40, 32), RED)
    face(img, (20, 20, 28, 32), RED, web=False)
    clip_draw(img, (20, 20, 28, 32), lambda td, b: webbing(td, b))
    fill(d, (20, 28, 28, 32), BLUE)                      # blue waist
    # spider emblem on chest front (u 20..27, v 20..31)
    d.rectangle([23, 22, 24, 24], fill=BLACK)            # body
    d.rectangle([23, 21, 24, 21], fill=BLACK)            # head
    for (x0, y0, x1, y1) in [(21, 21, 22, 22), (21, 24, 22, 25), (25, 21, 26, 22), (25, 24, 26, 25),
                             (20, 23, 22, 23), (25, 23, 27, 23), (21, 26, 22, 26), (25, 26, 26, 26)]:
        d.rectangle([x0, y0, x1, y1], fill=BLACK)
    # arms (right arm region, left arm reuses it): red shoulder, blue forearm
    for box in [(44, 16, 48, 20), (48, 16, 52, 20)]:
        face(img, box, RED)
    for box in [(40, 20, 44, 32), (44, 20, 48, 32), (48, 20, 52, 32), (52, 20, 56, 32)]:
        face(img, box, RED)
        fill(d, (box[0], 27, box[2], 32), BLUE)
    # boots (only the lower 4 rows of the leg regions): red with dark soles
    for box in [(0, 28, 4, 32), (4, 28, 8, 32), (8, 28, 12, 32), (12, 28, 16, 32)]:
        fill(d, box, RED)
        d.line([box[0], 31, box[2] - 1, 31], fill=DRED)
    fill(d, (8, 16, 12, 20), DRED)                       # sole
    return img

def armor_layer_2():
    img = Image.new("RGBA", (64, 32), CLEAR)
    d = ImageDraw.Draw(img)
    # waist band on the body region (rows 20..23 of the front/back/sides)
    for box in [(16, 20, 20, 24), (20, 20, 28, 24), (28, 20, 32, 24), (32, 20, 40, 24)]:
        fill(d, box, DBLUE)
    for box in [(28, 16, 36, 20)]:
        fill(d, box, DBLUE)
    # legs: blue with web lines, red knee-high accent bands at the bottom
    for box in [(4, 16, 8, 20), (8, 16, 12, 20), (0, 20, 4, 32), (4, 20, 8, 32), (8, 20, 12, 32), (12, 20, 16, 32)]:
        face(img, box, BLUE)
    return img

# ---------------------------------------------------------------- 16x16 item icons
def px(img, rows, pal):
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), pal[ch])

PAL = {"R": RED, "r": DRED, "B": BLUE, "b": DBLUE, "K": BLACK, "W": WHITE, "G": GRAY, "g": LGRAY}

def icon_mask():
    img = Image.new("RGBA", (16, 16), CLEAR)
    px(img, [
        "................",
        "................",
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "...RRRRRRRRRR...",
        "...RRRRRRRRRR...",
        "...RKKRRRRKKR...",
        "...RKWKRRKWKR...",
        "...RRKKRRKKRR...",
        "...RRRRRRRRRR...",
        "...rRRRRRRRRr...",
        "...rRR.RR.RRr...",
        "...rr......rr...",
        "................",
        "................",
        "................"], PAL)
    return img

def icon_suit():
    img = Image.new("RGBA", (16, 16), CLEAR)
    px(img, [
        "................",
        "..RRR......RRR..",
        ".RRRRRRRRRRRRRR.",
        ".RRRRRRRRRRRRRR.",
        ".RRRRRRKKRRRRRR.",
        ".RRRRRKRRKRRRRR.",
        ".RRBRRRKKRRRBRR.",
        ".BBBRRKRRKRRBBB.",
        ".BBB.RRRRRR.BBB.",
        ".BBB.BBBBBB.BBB.",
        ".bbb.BBBBBB.bbb.",
        "..b..BBBBBB..b..",
        ".....BBBBBB.....",
        ".....bbbbbb.....",
        "................",
        "................"], PAL)
    return img

def icon_pants():
    img = Image.new("RGBA", (16, 16), CLEAR)
    px(img, [
        "................",
        "................",
        "...bbbbbbbbbb...",
        "...BBBBBBBBBB...",
        "...BBBBBBBBBB...",
        "...BBBBBBBBBB...",
        "...BBBBBBBBBB...",
        "...BBBB..BBBB...",
        "...BBBB..BBBB...",
        "...BBBB..BBBB...",
        "...BBBB..BBBB...",
        "...BBBB..BBBB...",
        "...bbbb..bbbb...",
        "................",
        "................",
        "................"], PAL)
    return img

def icon_boots():
    img = Image.new("RGBA", (16, 16), CLEAR)
    px(img, [
        "................",
        "................",
        "................",
        "................",
        "...RRRR..RRRR...",
        "...RRRR..RRRR...",
        "...RRRR..RRRR...",
        "...RRRR..RRRR...",
        "..RRRRR.RRRRR...",
        ".RRRRRR.RRRRRR..",
        ".rrrrrr.rrrrrr..",
        "................",
        "................",
        "................",
        "................",
        "................"], PAL)
    return img

def icon_shooters():
    img = Image.new("RGBA", (16, 16), CLEAR)
    px(img, [
        "................",
        "................",
        "....GGGGGGGG....",
        "...GggggggggG...",
        "..GgGGGGGGGGgG..",
        "..GgRRRRRRRRgG..",
        "..GgRRRRRRRRgG..",
        "..GgGGGGGGGGgG..",
        "..GgKKKKKKWWgG..",
        "..GgGGGGGGWWgG..",
        "...GggggggggG...",
        "....GGGGGGGG....",
        "................",
        "................",
        "................",
        "................"], PAL)
    return img

def icon_web_ball():
    img = Image.new("RGBA", (16, 16), CLEAR)
    d = ImageDraw.Draw(img)
    d.ellipse([3, 3, 12, 12], fill=(238, 238, 246, 255), outline=(170, 172, 190, 255))
    d.line([3, 7, 12, 7], fill=(150, 152, 175, 255))
    d.line([7, 3, 7, 12], fill=(150, 152, 175, 255))
    d.line([4, 4, 11, 11], fill=(150, 152, 175, 255))
    d.line([11, 4, 4, 11], fill=(150, 152, 175, 255))
    return img

def effect_webbed():
    img = Image.new("RGBA", (18, 18), CLEAR)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 17, 17], fill=(60, 62, 74, 255))
    c = (232, 232, 244, 255)
    for (x, y) in [(1, 1), (16, 1), (1, 16), (16, 16), (9, 1), (9, 16), (1, 9), (16, 9)]:
        d.line([8.5, 8.5, x, y], fill=c)
    for k in (3, 6):
        d.polygon([(8.5, 8.5 - k), (8.5 + k, 8.5), (8.5, 8.5 + k), (8.5 - k, 8.5)], outline=c)
    return img

if __name__ == "__main__":
    save(armor_layer_1(), "models", "armor", "spider_suit_layer_1.png")
    save(armor_layer_2(), "models", "armor", "spider_suit_layer_2.png")
    save(icon_mask(), "item", "spider_mask.png")
    save(icon_suit(), "item", "spider_suit.png")
    save(icon_pants(), "item", "spider_pants.png")
    save(icon_boots(), "item", "spider_boots.png")
    save(icon_shooters(), "item", "web_shooters.png")
    save(icon_web_ball(), "item", "web_ball.png")
    save(effect_webbed(), "mob_effect", "webbed.png")
    print("textures written to", os.path.abspath(OUT))
