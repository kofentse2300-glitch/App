#!/usr/bin/env python3
"""Generates every JSON, texture and shader file of Saint Frontier. Run from the repo root."""
import json, os, random
import numpy as np
from PIL import Image, ImageDraw

R = "src/main/resources"
A = R + "/assets/saintfrontier"
D = R + "/data/saintfrontier"
ID = "saintfrontier"


def w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        if isinstance(data, str):
            f.write(data)
        else:
            json.dump(data, f, indent=1)


# ---------------------------------------------------------------- blocks
FAMILIES = {  # name: (base colour, pattern)
    "marble": ((232, 230, 236), "slab"), "marble_brick": ((218, 214, 224), "brick"),
    "blue_roof": ((52, 96, 168), "tile"), "red_roof": ((176, 52, 48), "tile"),
    "dark_roof": ((54, 52, 66), "tile"), "jade_roof": ((46, 150, 120), "tile"),
    "ice_stone": ((176, 220, 240), "brick"), "weathered_wood": ((140, 100, 70), "plank"),
    "ancient_stone": ((110, 112, 122), "brick"), "charred_wood": ((44, 36, 36), "plank"),
    "dragon_scale": ((200, 110, 40), "scale"),
}
FULL = {
    "plaster": ((236, 224, 198), "plain"), "timber": ((98, 66, 44), "plank"),
    "gold_trim": ((226, 184, 70), "gold"), "coral_stone": ((226, 150, 140), "brick"),
    "living_wood": ((120, 92, 60), "bark"), "glow_leaf": ((120, 220, 150), "leaf"),
    "obsidian_tile": ((50, 36, 76), "tile"), "ember_stone": ((120, 40, 30), "ember"),
    "rune_stone": ((96, 100, 112), "rune"), "rune_glow": ((90, 220, 240), "rune"),
    "star_crystal": ((170, 240, 255), "crystal"), "lacquer": ((186, 40, 44), "plank"),
}
SHAPED = {"marble_pillar": ((232, 230, 236), "slab"), "lacquer_pillar": ((186, 40, 44), "plank"),
          "paper_lantern": ((250, 214, 120), "lantern")}
SPECIAL = {"waypoint_shrine": ((150, 230, 250), "crystal"), "rune_pedestal": ((110, 112, 124), "rune"),
           "star_altar": ((140, 200, 240), "crystal")}


def tex(base, pattern, seed):
    rng = np.random.RandomState(seed)
    img = np.zeros((16, 16, 3), dtype=np.float32)
    img[:] = base
    noise = rng.uniform(-9, 9, (16, 16, 1))
    img += noise
    if pattern == "brick":
        for y in range(16):
            for x in range(16):
                if y % 8 == 0 or (x + (4 if (y // 8) % 2 else 0)) % 8 == 0:
                    img[y, x] *= 0.72
    elif pattern == "slab":
        img[:, 0] *= 0.84
        img[0, :] *= 0.84
        for _ in range(3):
            y = rng.randint(0, 16)
            img[y, :] *= 0.94
    elif pattern == "tile":
        for y in range(16):
            for x in range(16):
                r = y % 4
                img[y, x] *= (1.1 - 0.08 * r)
                if (x + (2 if (y // 4) % 2 else 0)) % 4 == 0:
                    img[y, x] *= 0.8
    elif pattern == "plank":
        for y in range(16):
            if y % 4 == 0:
                img[y] *= 0.7
            img[y] *= 1.0 + 0.03 * ((y * 7) % 5 - 2)
    elif pattern == "bark":
        for x in range(16):
            img[:, x] *= 0.85 + 0.15 * ((x * 5) % 4) / 3
    elif pattern == "scale":
        for y in range(16):
            for x in range(16):
                cx = (x + (4 if (y // 4) % 2 else 0)) % 8 - 4
                cy = y % 4
                d = (cx * cx) / 16 + cy * 0.18
                img[y, x] *= 1.15 - 0.45 * min(1, d)
    elif pattern == "leaf":
        for _ in range(26):
            img[rng.randint(0, 16), rng.randint(0, 16)] = (255, 250, 190)
    elif pattern == "gold":
        img[::4] *= 0.85
        img[:, ::5] *= 1.08
    elif pattern == "ember":
        for _ in range(30):
            img[rng.randint(0, 16), rng.randint(0, 16)] = (255, 170 + rng.randint(0, 60), 40)
    elif pattern == "rune":
        img[0, :] *= 0.7
        img[:, 0] *= 0.7
        for (x, y) in [(5, 4), (5, 5), (5, 6), (6, 6), (7, 6), (7, 7), (7, 8), (9, 4), (10, 5), (11, 6), (10, 9), (9, 10), (8, 11)]:
            img[y, x] = np.clip(np.array(base) * 0.4 + np.array([140, 230, 255]) * 0.6, 0, 255)
    elif pattern == "crystal":
        for i in range(16):
            img[i, (i * 3) % 16] = (255, 255, 255)
            img[(i * 5) % 16, i] *= 1.15
    elif pattern == "lantern":
        img[:, ::4] *= 0.78
        img[::5] *= 0.8
        img[5:11, 5:11] = (255, 244, 190)
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB")


def block_assets():
    names = []
    seed = 1
    allb = {}
    for n, v in {**FAMILIES, **FULL, **SHAPED, **SPECIAL}.items():
        allb[n] = v
    for n, (col, pat) in allb.items():
        seed += 1
        tex(col, pat, seed).save(f"{A}/textures/block/{n}.png") if os.path.isdir(f"{A}/textures/block") else (os.makedirs(f"{A}/textures/block", exist_ok=True), tex(col, pat, seed).save(f"{A}/textures/block/{n}.png"))
    for n in list(FAMILIES) + list(FULL):
        w(f"{A}/models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{ID}:block/{n}"}})
        w(f"{A}/models/item/{n}.json", {"parent": f"{ID}:block/{n}"})
        if n in FULL:
            w(f"{A}/blockstates/{n}.json", {"variants": {"": {"model": f"{ID}:block/{n}"}}})
    for n in FAMILIES:
        w(f"{A}/blockstates/{n}.json", {"variants": {"": {"model": f"{ID}:block/{n}"}}})
        t = {"bottom": f"{ID}:block/{n}", "top": f"{ID}:block/{n}", "side": f"{ID}:block/{n}"}
        for suffix, parent in [("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")]:
            w(f"{A}/models/block/{n}_stairs{suffix}.json", {"parent": f"minecraft:block/{parent}", "textures": t})
        w(f"{A}/models/block/{n}_slab.json", {"parent": "minecraft:block/slab", "textures": t})
        w(f"{A}/models/block/{n}_slab_top.json", {"parent": "minecraft:block/slab_top", "textures": t})
        w(f"{A}/models/item/{n}_stairs.json", {"parent": f"{ID}:block/{n}_stairs"})
        w(f"{A}/models/item/{n}_slab.json", {"parent": f"{ID}:block/{n}_slab"})
        # stairs blockstate
        v = {}
        base = {"east": 0, "south": 90, "west": 180, "north": 270}
        for facing, b in base.items():
            for half in ("bottom", "top"):
                for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                    model = {"straight": "", "inner_left": "_inner", "inner_right": "_inner", "outer_left": "_outer", "outer_right": "_outer"}[shape]
                    left = shape.endswith("left")
                    if half == "bottom":
                        y = b - 90 if left and shape != "straight" else b
                        e = {"model": f"{ID}:block/{n}_stairs{model}"}
                    else:
                        y = b if (left or shape == "straight") else b + 90
                        e = {"model": f"{ID}:block/{n}_stairs{model}", "x": 180}
                    y %= 360
                    if y:
                        e["y"] = y
                    e["uvlock"] = True
                    v[f"facing={facing},half={half},shape={shape}"] = e
        w(f"{A}/blockstates/{n}_stairs.json", {"variants": v})
        w(f"{A}/blockstates/{n}_slab.json", {"variants": {
            "type=bottom": {"model": f"{ID}:block/{n}_slab"},
            "type=top": {"model": f"{ID}:block/{n}_slab_top"},
            "type=double": {"model": f"{ID}:block/{n}"}}})
    # shaped
    for n in ("marble_pillar", "lacquer_pillar"):
        t = {"t": f"{ID}:block/{n}", "particle": f"{ID}:block/{n}"}
        els = [{"from": [2, 0, 4], "to": [14, 16, 12], "faces": {k: {"texture": "#t"} for k in ("north", "south", "east", "west", "up", "down")}},
               {"from": [4, 0, 2], "to": [12, 16, 14], "faces": {k: {"texture": "#t"} for k in ("north", "south", "east", "west", "up", "down")}}]
        w(f"{A}/models/block/{n}.json", {"textures": t, "elements": els})
        w(f"{A}/blockstates/{n}.json", {"variants": {"": {"model": f"{ID}:block/{n}"}}})
        w(f"{A}/models/item/{n}.json", {"parent": f"{ID}:block/{n}"})
    faces = lambda: {k: {"texture": "#t"} for k in ("north", "south", "east", "west", "up", "down")}
    w(f"{A}/models/block/paper_lantern.json", {"textures": {"t": f"{ID}:block/paper_lantern", "particle": f"{ID}:block/paper_lantern"}, "elements": [
        {"from": [5, 0, 5], "to": [11, 2, 11], "faces": faces()},
        {"from": [4, 2, 4], "to": [12, 13, 12], "faces": faces()},
        {"from": [5, 13, 5], "to": [11, 15, 11], "faces": faces()}]})
    w(f"{A}/models/block/waypoint_shrine.json", {"textures": {"t": f"{ID}:block/waypoint_shrine", "b": f"{ID}:block/marble", "particle": f"{ID}:block/waypoint_shrine"}, "elements": [
        {"from": [2, 0, 2], "to": [14, 3, 14], "faces": {k: {"texture": "#b"} for k in ("north", "south", "east", "west", "up", "down")}},
        {"from": [4, 3, 4], "to": [12, 5, 12], "faces": {k: {"texture": "#b"} for k in ("north", "south", "east", "west", "up", "down")}},
        {"from": [5.5, 5, 5.5], "to": [10.5, 16, 10.5], "faces": faces()},
        {"from": [7, 8, 7], "to": [9, 16, 9], "rotation": {"origin": [8, 12, 8], "axis": "y", "angle": 45}, "faces": faces()}]})
    w(f"{A}/models/block/rune_pedestal.json", {"textures": {"t": f"{ID}:block/rune_pedestal", "particle": f"{ID}:block/rune_pedestal"}, "elements": [
        {"from": [2, 0, 2], "to": [14, 3, 14], "faces": faces()},
        {"from": [4, 3, 4], "to": [12, 10, 12], "faces": faces()},
        {"from": [3, 10, 3], "to": [13, 12, 13], "faces": faces()}]})
    w(f"{A}/models/block/star_altar.json", {"textures": {"t": f"{ID}:block/star_altar", "b": f"{ID}:block/ancient_stone", "particle": f"{ID}:block/star_altar"}, "elements": [
        {"from": [0, 0, 0], "to": [16, 6, 16], "faces": {k: {"texture": "#b"} for k in ("north", "south", "east", "west", "up", "down")}},
        {"from": [3, 6, 3], "to": [13, 12, 13], "faces": faces()},
        {"from": [6, 12, 6], "to": [10, 15, 10], "rotation": {"origin": [8, 13, 8], "axis": "y", "angle": 45}, "faces": faces()}]})
    for n in ("paper_lantern",) + tuple(SPECIAL):
        w(f"{A}/blockstates/{n}.json", {"variants": {"": {"model": f"{ID}:block/{n}"}}})
        w(f"{A}/models/item/{n}.json", {"parent": f"{ID}:block/{n}"})
    # loot
    for n in list(FAMILIES) + list(FULL) + list(SHAPED):
        entry = {"type": "minecraft:item", "name": f"{ID}:{n}"}
        w(f"{D}/loot_tables/blocks/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [entry], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
        if n in FAMILIES:
            w(f"{D}/loot_tables/blocks/{n}_stairs.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{ID}:{n}_stairs"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
            w(f"{D}/loot_tables/blocks/{n}_slab.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{ID}:{n}_slab", "functions": [
                {"function": "minecraft:set_count", "count": 2, "add": False, "conditions": [{"condition": "minecraft:block_state_property", "block": f"{ID}:{n}_slab", "properties": {"type": "double"}}]},
                {"function": "minecraft:explosion_decay"}]}]}]})
    return allb


# ---------------------------------------------------------------- items
ITEM_ICONS = {
    "gold_coin": "coin", "fish_scale": "scale", "dragon_scale_item": "scale2", "elf_leaf": "leaf", "oni_coal": "coal",
    "star_shard": "shard", "rune_tablet": "tablet", "tide_sigil": "sigil:#3aa0e0", "dragon_sigil": "sigil:#e0a030",
    "verdant_sigil": "sigil:#50c860", "ember_sigil": "sigil:#e04828", "scaly_gauntlet": "gauntlet", "dragon_horn": "horn",
    "oni_mask": "mask", "elf_stew": "bowl:#7ec850", "dockside_grill": "fish", "dragon_jerky": "jerky", "oni_bun": "bun",
    "wind_glider": "glider", "waypoint_scroll": "scroll",
}


def icon(kind):
    S = 16
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    k, _, arg = kind.partition(":")
    if k == "coin":
        d.ellipse([2, 2, 13, 13], fill=(240, 196, 60), outline=(150, 100, 20)); d.ellipse([5, 5, 10, 10], outline=(190, 140, 30)); d.point((4, 4), fill=(255, 250, 200))
    elif k in ("scale", "scale2"):
        c = (70, 170, 220) if k == "scale" else (220, 120, 50)
        d.polygon([(8, 1), (14, 6), (11, 14), (5, 14), (2, 6)], fill=c, outline=tuple(int(v * .6) for v in c)); d.line([(8, 3), (8, 12)], fill=tuple(min(255, int(v * 1.3)) for v in c))
    elif k == "leaf":
        d.polygon([(3, 13), (2, 5), (8, 1), (14, 3), (13, 10), (7, 14)], fill=(90, 200, 120), outline=(30, 110, 60)); d.line([(3, 13), (12, 4)], fill=(230, 255, 210))
    elif k == "coal":
        d.polygon([(3, 10), (5, 4), (11, 3), (14, 8), (11, 13), (5, 13)], fill=(40, 34, 38), outline=(10, 10, 14)); d.point((10, 5), fill=(255, 120, 40)); d.point((6, 9), fill=(255, 90, 30))
    elif k == "shard":
        d.polygon([(8, 0), (12, 6), (9, 15), (5, 13), (4, 5)], fill=(150, 225, 255), outline=(60, 130, 210)); d.line([(8, 2), (7, 12)], fill=(255, 255, 255))
    elif k == "tablet":
        d.rounded_rectangle([3, 1, 12, 14], 2, fill=(120, 124, 140), outline=(60, 62, 76)); d.line([(6, 5), (9, 5)], fill=(150, 235, 255)); d.line([(6, 8), (9, 8)], fill=(150, 235, 255)); d.point((7, 11), fill=(150, 235, 255))
    elif k == "sigil":
        d.ellipse([1, 1, 14, 14], fill=(50, 50, 64), outline=(220, 190, 90)); d.regular_polygon((8, 8, 5), 6, fill=arg, outline=(255, 255, 255))
    elif k == "gauntlet":
        d.rectangle([4, 7, 11, 14], fill=(60, 160, 170), outline=(20, 70, 90)); d.rectangle([3, 2, 12, 7], fill=(80, 190, 190), outline=(20, 70, 90))
        for x in (4, 6, 8, 10):
            d.point((x, 4), fill=(200, 255, 240)); d.point((x + 1, 10), fill=(30, 110, 130))
    elif k == "horn":
        d.arc([1, 1, 15, 17], 200, 340, fill=(240, 232, 210), width=4); d.line([(2, 8), (4, 14)], fill=(240, 232, 210), width=3); d.line([(14, 6), (13, 12)], fill=(190, 160, 90), width=2)
    elif k == "mask":
        d.ellipse([2, 1, 13, 14], fill=(200, 40, 40), outline=(90, 10, 20)); d.polygon([(4, 1), (5, -1), (6, 3)], fill=(240, 230, 210)); d.polygon([(11, 1), (10, -1), (9, 3)], fill=(240, 230, 210))
        d.rectangle([4, 6, 6, 7], fill=(255, 230, 80)); d.rectangle([9, 6, 11, 7], fill=(255, 230, 80)); d.line([(5, 11), (10, 11)], fill=(250, 250, 250))
    elif k == "bowl":
        d.chord([1, 3, 14, 17], 0, 180, fill=(170, 110, 70), outline=(90, 60, 40)); d.ellipse([2, 4, 13, 8], fill=arg)
    elif k == "fish":
        d.ellipse([2, 5, 12, 11], fill=(230, 150, 90), outline=(120, 60, 30)); d.polygon([(11, 8), (15, 4), (15, 12)], fill=(210, 120, 70)); d.point((4, 7), fill=(0, 0, 0))
        for x in (5, 7, 9):
            d.line([(x, 6), (x, 10)], fill=(90, 40, 20))
    elif k == "jerky":
        d.rounded_rectangle([2, 5, 13, 10], 2, fill=(150, 70, 50), outline=(80, 30, 24)); d.line([(4, 7), (11, 7)], fill=(200, 110, 80))
    elif k == "bun":
        d.ellipse([2, 4, 14, 13], fill=(240, 220, 180), outline=(150, 110, 70)); d.arc([4, 5, 12, 11], 200, 340, fill=(200, 170, 120))
    elif k == "glider":
        d.polygon([(1, 11), (8, 3), (15, 11), (8, 9)], fill=(240, 90, 80), outline=(120, 30, 40)); d.line([(8, 3), (8, 14)], fill=(110, 80, 50))
    elif k == "scroll":
        d.rectangle([3, 3, 12, 13], fill=(240, 226, 190), outline=(150, 120, 80)); d.ellipse([1, 2, 5, 14], fill=(215, 190, 140), outline=(150, 120, 80)); d.ellipse([10, 2, 14, 14], fill=(215, 190, 140), outline=(150, 120, 80))
        d.line([(6, 6), (10, 6)], fill=(90, 60, 40)); d.line([(6, 9), (10, 9)], fill=(90, 60, 40))
    return im


def item_assets():
    os.makedirs(f"{A}/textures/item", exist_ok=True)
    for n, kind in ITEM_ICONS.items():
        icon(kind).resize((16, 16), Image.NEAREST).save(f"{A}/textures/item/{n}.png")
        w(f"{A}/models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{ID}:item/{n}"}})
    # star steel: a real 3D blade built from tapered boxes
    steel = (214, 232, 250)
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = (214 + (x * 3) % 20, 232 + (y * 2) % 14, 250, 255)
    im.save(f"{A}/textures/item/star_steel_tex.png")
    gold = Image.new("RGBA", (16, 16), (226, 184, 70, 255))
    for i in range(16):
        gold.putpixel((i, i), (255, 230, 130, 255))
    gold.save(f"{A}/textures/item/star_steel_gold.png")
    gem = Image.new("RGBA", (16, 16), (120, 230, 255, 255))
    for i in range(0, 16, 3):
        gem.putpixel((i, 15 - i), (255, 255, 255, 255))
    gem.save(f"{A}/textures/item/star_steel_gem.png")
    f6 = lambda t: {k: {"texture": t} for k in ("north", "south", "east", "west", "up", "down")}
    els = [
        {"from": [7.0, 6, 7.2], "to": [9.0, 12, 8.8], "faces": f6("#blade")},
        {"from": [7.2, 12, 7.3], "to": [8.8, 17, 8.7], "faces": f6("#blade")},
        {"from": [7.5, 17, 7.5], "to": [8.5, 19.5, 8.5], "faces": f6("#blade")},
        {"from": [7.8, 19.5, 7.7], "to": [8.2, 21, 8.3], "faces": f6("#blade")},
        {"from": [7.7, 6, 6.8], "to": [8.3, 18, 9.2], "faces": f6("#blade")},
        {"from": [4.5, 4.4, 7], "to": [11.5, 6, 9], "faces": f6("#gold")},
        {"from": [3.6, 4.0, 7.2], "to": [4.5, 6.4, 8.8], "faces": f6("#gold")},
        {"from": [11.5, 4.0, 7.2], "to": [12.4, 6.4, 8.8], "faces": f6("#gold")},
        {"from": [7.4, 0.8, 7.4], "to": [8.6, 4.4, 8.6], "faces": f6("#gold")},
        {"from": [7.0, -0.8, 7.0], "to": [9.0, 0.8, 9.0], "faces": f6("#gem")},
        {"from": [7.2, 5.9, 6.6], "to": [8.8, 7.5, 7.4], "faces": f6("#gem")},
    ]
    disp = {
        "gui": {"rotation": [0, 0, 45], "translation": [0, -1, 0], "scale": [0.62, 0.62, 0.62]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
        "fixed": {"rotation": [0, 90, 45], "translation": [0, 0, 0], "scale": [0.6, 0.6, 0.6]},
        "thirdperson_righthand": {"rotation": [75, 0, 0], "translation": [0, 3, 1], "scale": [0.8, 0.8, 0.8]},
        "thirdperson_lefthand": {"rotation": [75, 0, 0], "translation": [0, 3, 1], "scale": [0.8, 0.8, 0.8]},
        "firstperson_righthand": {"rotation": [45, 0, 0], "translation": [0, 4, 0], "scale": [0.7, 0.7, 0.7]},
        "firstperson_lefthand": {"rotation": [45, 0, 0], "translation": [0, 4, 0], "scale": [0.7, 0.7, 0.7]},
    }
    w(f"{A}/models/item/star_steel.json", {"textures": {"blade": f"{ID}:item/star_steel_tex", "gold": f"{ID}:item/star_steel_gold", "gem": f"{ID}:item/star_steel_gem", "particle": f"{ID}:item/star_steel_tex"}, "elements": els, "display": disp})
    # creative tab icon helper (uses star steel) -- nothing else needed
    for n in ("dragon_horn", "oni_mask"):
        pass


# ---------------------------------------------------------------- data
def data_files():
    w(f"{D}/dimension_type/world.json", {
        "ultrawarm": False, "natural": True, "coordinate_scale": 1.0, "has_skylight": True, "has_ceiling": False,
        "ambient_light": 0.08, "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0, "piglin_safe": False,
        "bed_works": True, "respawn_anchor_works": False, "has_raids": False, "logical_height": 384, "min_y": -64, "height": 384,
        "infiniburn": "#minecraft:infiniburn_overworld", "effects": "minecraft:overworld"})
    biomes = {
        "saint_plains": (0.8, 0.4, 0x8EC9FF, 0xD8E8F8, 0x3F9EE0, 0x2060A0, 0x7BC850, 0x9CD860),
        "docks": (0.9, 0.6, 0x7EC0F0, 0xC8E6F4, 0x2CA8D8, 0x105888, 0x70C060, 0x90D070),
        "peaks": (-0.4, 0.5, 0xA8C8F0, 0xE0ECF8, 0x4AA0E0, 0x2060A0, 0xA8D0C8, 0xB0D8D0),
        "forest": (0.7, 0.9, 0xA8B8F8, 0xF0D0F0, 0x50B8D0, 0x206890, 0x5CCB78, 0x7CE090),
        "hell": (1.6, 0.0, 0x3A1418, 0x7A2418, 0xC04020, 0x601810, 0x8A6A40, 0x9A7040),
        "ruins": (0.5, 0.3, 0x586890, 0x6A7098, 0x4880B0, 0x203868, 0x5E8E70, 0x6EA080),
    }
    for n, (t, dfl, sky, fog, wat, watfog, grass, foliage) in biomes.items():
        w(f"{D}/worldgen/biome/{n}.json", {
            "temperature": t, "downfall": dfl, "has_precipitation": n != "hell" and n != "ruins", "temperature_modifier": "none" if t > 0.15 or t < -0.1 else "none",
            "effects": {"sky_color": sky, "fog_color": fog, "water_color": wat, "water_fog_color": watfog, "grass_color": grass, "foliage_color": foliage,
                        **({"particle": {"options": {"type": "minecraft:ash"}, "probability": 0.02}} if n == "hell" else {}),
                        **({"particle": {"options": {"type": "minecraft:end_rod"}, "probability": 0.004}} if n == "forest" else {}),
                        **({"particle": {"options": {"type": "minecraft:snowflake"}, "probability": 0.01}} if n == "peaks" else {})},
            "spawners": {"monster": [], "creature": [], "ambient": [], "axolotls": [], "underground_water_creature": [], "water_creature": [], "water_ambient": [], "misc": []},
            "spawn_costs": {}, "carvers": {}, "features": []})
        # a snowy biome must not be below 0.15 w/o precipitation=snow; vanilla decides by temperature, fine.
    w(f"{D}/dimension/world.json", {"type": f"{ID}:world", "generator": {"type": f"{ID}:saint", "biome_source": {
        "type": f"{ID}:regions", "saint": f"{ID}:saint_plains", "docks": f"{ID}:docks", "peaks": f"{ID}:peaks",
        "forest": f"{ID}:forest", "hell": f"{ID}:hell", "ruins": f"{ID}:ruins"}}})


# ---------------------------------------------------------------- shaders
def shader_files():
    sp = f"{A}/shaders/program"
    sp_post = f"{A}/shaders/post"
    vsh = """#version 150

in vec4 Position;

uniform mat4 ProjMat;
uniform vec2 OutSize;

out vec2 texCoord;
out vec2 oneTexel;

void main() {
    vec4 outPos = ProjMat * vec4(Position.xy, 0.0, 1.0);
    gl_Position = vec4(outPos.xy, 0.2, 1.0);
    texCoord = outPos.xy * 0.5 + 0.5;
    oneTexel = 1.0 / OutSize;
}
"""
    w(f"{sp}/anime.vsh", vsh)
    w(f"{sp}/dream.vsh", vsh)
    w(f"{sp}/anime.fsh", """#version 150

uniform sampler2D DiffuseSampler;

uniform float Levels;
uniform float EdgeStrength;
uniform float Saturation;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

float luma(vec3 c) {
    return dot(c, vec3(0.299, 0.587, 0.114));
}

void main() {
    vec3 c = texture(DiffuseSampler, texCoord).rgb;
    vec3 cu = texture(DiffuseSampler, texCoord + oneTexel * vec2(0.0, -1.0)).rgb;
    vec3 cd = texture(DiffuseSampler, texCoord + oneTexel * vec2(0.0, 1.0)).rgb;
    vec3 cl = texture(DiffuseSampler, texCoord + oneTexel * vec2(-1.0, 0.0)).rgb;
    vec3 cr = texture(DiffuseSampler, texCoord + oneTexel * vec2(1.0, 0.0)).rgb;

    // smoothed brightness: soft cel bands without texture grain
    float L = (luma(c) * 4.0 + luma(cu) + luma(cd) + luma(cl) + luma(cr)) / 8.0;
    float x = L * Levels;
    float f = floor(x);
    float q = (f + smoothstep(0.3, 0.7, fract(x))) / Levels;
    float shade = clamp(q / max(L, 0.02), 0.7, 1.45);
    vec3 cel = c * mix(1.0, shade, 0.55);

    // vibrance: dull colours get boosted most
    float g = luma(cel);
    float sat = max(cel.r, max(cel.g, cel.b)) - min(cel.r, min(cel.g, cel.b));
    cel = mix(vec3(g), cel, 1.0 + Saturation * (1.0 - sat));
    cel = pow(clamp(cel, 0.0, 1.0), vec3(0.9)) * 1.07;
    cel *= vec3(1.03, 1.0, 0.97);

    // thin ink lines only on strong silhouettes
    float tl = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2(-1.0, -1.0)).rgb);
    float tr = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2(1.0, -1.0)).rgb);
    float bl = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2(-1.0, 1.0)).rgb);
    float br = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2(1.0, 1.0)).rgb);
    float gx = -tl - 2.0 * luma(cl) - bl + tr + 2.0 * luma(cr) + br;
    float gy = -tl - 2.0 * luma(cu) - tr + bl + 2.0 * luma(cd) + br;
    float edge = smoothstep(0.75, 1.4, length(vec2(gx, gy)) * EdgeStrength);

    vec3 ink = cel * 0.3;
    fragColor = vec4(mix(cel, ink, edge * 0.7), 1.0);
}
""")
    w(f"{sp}/dream.fsh", """#version 150

uniform sampler2D DiffuseSampler;

uniform float Glow;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

void main() {
    vec3 c = texture(DiffuseSampler, texCoord).rgb;
    vec3 sum = vec3(0.0);
    float total = 0.0;
    for (int i = -3; i <= 3; i++) {
        for (int j = -3; j <= 3; j++) {
            float wgt = 1.0 / (1.0 + float(i * i + j * j));
            vec3 s = texture(DiffuseSampler, texCoord + oneTexel * vec2(float(i), float(j)) * 3.0).rgb;
            float bright = max(max(s.r, s.g), s.b);
            sum += s * smoothstep(0.55, 1.0, bright) * wgt;
            total += wgt;
        }
    }
    vec3 bloom = sum / total * Glow;
    vec3 outc = c + bloom;
    outc = mix(outc, outc * vec3(1.06, 0.98, 1.08), 0.5);
    fragColor = vec4(outc, 1.0);
}
""")
    base_uniforms = [
        {"name": "ProjMat", "type": "matrix4x4", "count": 16, "values": [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]},
        {"name": "InSize", "type": "float", "count": 2, "values": [1.0, 1.0]},
        {"name": "OutSize", "type": "float", "count": 2, "values": [1.0, 1.0]},
    ]
    w(f"{sp}/anime.json", {
        "blend": {"func": "add", "srcrgb": "one", "dstrgb": "zero"},
        "vertex": f"{ID}:anime", "fragment": f"{ID}:anime", "attributes": ["Position"],
        "samplers": [{"name": "DiffuseSampler"}],
        "uniforms": base_uniforms + [
            {"name": "Levels", "type": "float", "count": 1, "values": [4.0]},
            {"name": "EdgeStrength", "type": "float", "count": 1, "values": [1.0]},
            {"name": "Saturation", "type": "float", "count": 1, "values": [0.7]}]})
    w(f"{sp}/dream.json", {
        "blend": {"func": "add", "srcrgb": "one", "dstrgb": "zero"},
        "vertex": f"{ID}:dream", "fragment": f"{ID}:dream", "attributes": ["Position"],
        "samplers": [{"name": "DiffuseSampler"}],
        "uniforms": base_uniforms + [{"name": "Glow", "type": "float", "count": 1, "values": [1.4]}]})
    for n in ("anime", "dream"):
        w(f"{sp_post}/{n}.json", {
            "targets": ["swap"],
            "passes": [
                {"name": f"{ID}:{n}", "intarget": "minecraft:main", "outtarget": "swap"},
                {"name": "minecraft:blit", "intarget": "swap", "outtarget": "minecraft:main"}]})


# ---------------------------------------------------------------- lang
def lang(allb):
    out = {"itemGroup.saintfrontier": "Saint Frontier", "key.categories.saintfrontier": "Saint Frontier",
           "key.saintfrontier.shader": "Cycle Shader"}
    def nice(s):
        return " ".join(p.capitalize() for p in s.replace("_item", "").split("_"))
    for n in allb:
        out[f"block.{ID}.{n}"] = nice(n)
        if n in FAMILIES:
            out[f"block.{ID}.{n}_stairs"] = nice(n) + " Stairs"
            out[f"block.{ID}.{n}_slab"] = nice(n) + " Slab"
    out[f"item.{ID}.star_steel"] = "Star Steel"
    out["key.saintfrontier.journal"] = "Journal"
    out["key.saintfrontier.rush"] = "Comet Rush"
    out["key.saintfrontier.starfall"] = "Starfall Burst"
    out["key.saintfrontier.volley"] = "Crescent Volley"
    out["key.saintfrontier.form"] = "Transform"
    out[f"effect.{ID}.bleeding"] = "Bleeding"
    out[f"entity.{ID}.spire"] = "Diamond Spire"
    out[f"entity.{ID}.npc"] = "Villager"
    for m in ("drowned_fishman", "deep_husk", "frost_wolf", "snow_wyrmling", "stone_golem", "thorn_sprite", "rotwood_stalker", "ember_imp", "bone_oni", "haunt", "eldritch_eye", "void_crawler", "kraken", "glacierfang", "heartwood_wraith", "old_oni_warlord", "eldritch_watcher", "void_herald"):
        out[f"entity.{ID}.{m}"] = nice(m)
    out[f"entity.{ID}.old_oni_warlord"] = "Hollow Oni Warlord"
    out[f"entity.{ID}.heartwood_wraith"] = "Heartwood Wraith"
    for n in ITEM_ICONS:
        out[f"item.{ID}.{n}"] = nice(n)
    w(f"{A}/lang/en_us.json", out)


def combat_textures():
    import random
    from PIL import Image, ImageDraw
    ent = f"{A}/textures/entity"
    os.makedirs(ent, exist_ok=True)
    Image.new("RGBA", (16, 16), (255, 255, 255, 255)).save(f"{ent}/white.png")
    rnd = random.Random(7)
    pal = {"oni": ((120, 14, 18), (190, 40, 30), (240, 200, 160)),
           "sea": ((14, 90, 120), (40, 190, 200), (200, 245, 250)),
           "dragon": ((150, 80, 16), (232, 170, 40), (255, 236, 150))}
    for name, (dark, mid, light) in pal.items():
        im = Image.new("RGBA", (64, 64), mid + (255,))
        d = ImageDraw.Draw(im)
        for y in range(64):
            k = y / 63
            c = tuple(int(dark[i] + (mid[i] - dark[i]) * (1 - abs(k - 0.5) * 2)) for i in range(3))
            d.line([(0, y), (63, y)], fill=c + (255,))
        for _ in range(180):
            x, y = rnd.randrange(64), rnd.randrange(64)
            d.point((x, y), fill=(light if rnd.random() < 0.3 else dark) + (255,))
        im.save(f"{ent}/form_{name}.png")
    # bleeding icon (18x18)
    ic = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    d = ImageDraw.Draw(ic)
    d.polygon([(9, 2), (14, 10), (13, 14), (9, 16), (5, 14), (4, 10)], fill=(168, 8, 14, 255), outline=(70, 0, 4, 255))
    d.ellipse([6, 8, 8, 11], fill=(255, 150, 150, 255))
    os.makedirs(f"{A}/textures/mob_effect", exist_ok=True)
    ic.save(f"{A}/textures/mob_effect/bleeding.png")


if __name__ == "__main__":
    os.makedirs(f"{A}/textures/block", exist_ok=True)
    allb = block_assets()
    item_assets()
    data_files()
    shader_files()
    lang(allb)
    import entities
    entities.all_entities()
    combat_textures()
    print("ok")
