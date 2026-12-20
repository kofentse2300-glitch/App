#!/usr/bin/env python3
import json
import math
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "deepwake")
DATA = os.path.join(RES, "data", "deepwake")

def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2)

def write_text(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text)

def save_png(path, w, h, pixel_fn):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            r, g, b, a = pixel_fn(x, y, w, h)
            raw.extend((max(0, min(255, int(r))), max(0, min(255, int(g))),
                        max(0, min(255, int(b))), max(0, min(255, int(a)))))
    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 6)) + chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)

def make_shaded_texture(path, w, h, base, accent, pattern="scales"):
    def px(x, y, W, H):
        nx, ny = x / W, y / H
        shade = 0.84 + 0.28 * math.sin(ny * math.pi)
        if pattern == "scales":
            wave = math.sin((x + (y % 4) * 2) * 0.9) * math.cos(y * 0.85)
            mix = 0.5 + 0.5 * wave
        elif pattern == "suckers":
            d = math.hypot((x % 12) - 6, (y % 12) - 6)
            mix = 1.0 if d < 3.0 else 0.0
        elif pattern == "wood":
            mix = 0.5 + 0.5 * math.sin(y * 1.4 + math.sin(x * 0.35) * 2.0)
        else:
            mix = 0.5 + 0.5 * math.sin(nx * 6.28) * math.cos(ny * 6.28)
        r = (base[0] * (1 - mix * 0.45) + accent[0] * (mix * 0.45)) * shade
        g = (base[1] * (1 - mix * 0.45) + accent[1] * (mix * 0.45)) * shade
        b = (base[2] * (1 - mix * 0.45) + accent[2] * (mix * 0.45)) * shade
        return (r, g, b, 255)
    save_png(path, w, h, px)

def make_icon(path, shape_fn):
    save_png(path, 16, 16, shape_fn)

def make_geo(name, tex_w, tex_h, bones):
    write_json(os.path.join(ASSETS, "geo", f"{name}.geo.json"), {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": f"geometry.{name}",
                "texture_width": tex_w,
                "texture_height": tex_h,
                "visible_bounds_width": 6,
                "visible_bounds_height": 6,
                "visible_bounds_offset": [0, 1.5, 0]
            },
            "bones": bones
        }]
    })

def make_anim(name, anims):
    write_json(os.path.join(ASSETS, "animations", f"{name}.animation.json"), {
        "format_version": "1.8.0",
        "animations": anims
    })

# ---------------- TEXTURES: ENTITIES ----------------
make_shaded_texture(os.path.join(ASSETS, "textures", "entity", "kraken_tentacle.png"), 64, 64, (82, 34, 128), (192, 132, 252), "suckers")
make_shaded_texture(os.path.join(ASSETS, "textures", "entity", "megalodon.png"), 64, 64, (45, 62, 82), (218, 228, 238), "scales")
make_shaded_texture(os.path.join(ASSETS, "textures", "entity", "giant_piranha.png"), 64, 64, (132, 24, 32), (245, 165, 36), "scales")
make_shaded_texture(os.path.join(ASSETS, "textures", "entity", "abyssal_manta.png"), 64, 64, (15, 76, 92), (94, 234, 212), "glow")

# 3D item Geo textures
make_shaded_texture(os.path.join(ASSETS, "textures", "item", "deepsea_rod.png"), 32, 32, (112, 72, 38), (56, 189, 248), "wood")
make_shaded_texture(os.path.join(ASSETS, "textures", "item", "tranq_shotgun.png"), 32, 32, (48, 56, 68), (56, 189, 248), "scales")
make_shaded_texture(os.path.join(ASSETS, "textures", "item", "tranq_sniper.png"), 32, 32, (32, 42, 58), (168, 85, 247), "scales")
make_shaded_texture(os.path.join(ASSETS, "textures", "item", "harpoon_gun.png"), 32, 32, (108, 74, 42), (203, 213, 225), "wood")

# Block textures
make_shaded_texture(os.path.join(ASSETS, "textures", "block", "steering_wheel.png"), 16, 16, (124, 80, 40), (234, 179, 8), "wood")
make_shaded_texture(os.path.join(ASSETS, "textures", "block", "buoyancy_crate.png"), 16, 16, (168, 118, 62), (245, 158, 11), "wood")

# Crisp 16x16 item icons
def icon_wrench(x, y, w, h):
    if (2 <= x <= 13 and 2 <= y <= 13) and (abs(x - y) <= 1 or (x >= 10 and y <= 5) or (x <= 5 and y >= 10)):
        return (56, 189, 248, 255) if (x + y) % 3 == 0 else (186, 204, 220, 255)
    return (0, 0, 0, 0)

def icon_ship(x, y, w, h):
    if 9 <= y <= 12 and 2 <= x <= 13:
        return (138, 90, 44, 255)
    if 3 <= y <= 8 and 7 <= x <= 11:
        return (240, 248, 255, 255)
    if 2 <= y <= 9 and x == 7:
        return (92, 56, 28, 255)
    return (0, 0, 0, 0)

def icon_dart(x, y, w, h):
    if abs(x - (15 - y)) <= 1 and 2 <= x <= 13:
        return (56, 189, 248, 255) if x < 9 else (244, 63, 94, 255)
    return (0, 0, 0, 0)

def icon_fang(x, y, w, h):
    if 3 <= y <= 13 and abs(x - 8) <= max(0, (13 - y) // 3):
        return (248, 250, 252, 255)
    return (0, 0, 0, 0)

def icon_gland(x, y, w, h):
    d = math.hypot(x - 8, y - 8)
    if d <= 5.2:
        return (163, 230, 53, 255) if d < 3.2 else (77, 124, 15, 255)
    return (0, 0, 0, 0)

def icon_sucker(x, y, w, h):
    d = math.hypot(x - 8, y - 8)
    if d <= 5.5:
        return (216, 180, 254, 255) if d < 2.6 else (107, 33, 168, 255)
    return (0, 0, 0, 0)

def icon_fish(x, y, w, h):
    if 5 <= y <= 11 and 3 <= x <= 11 and abs(y - 8) <= (4 - abs(x - 7) * 0.5):
        return (56, 189, 248, 255) if (x + y) % 2 == 0 else (232, 121, 249, 255)
    if 11 <= x <= 14 and abs(y - 8) <= (x - 10):
        return (94, 234, 212, 255)
    return (0, 0, 0, 0)

def icon_crate(x, y, w, h):
    if 2 <= x <= 13 and 2 <= y <= 13:
        if x in (2, 13) or y in (2, 13):
            return (146, 64, 14, 255)
        return (192, 132, 252, 255) if math.hypot(x - 8, y - 8) < 3.2 else (14, 116, 144, 255)
    return (0, 0, 0, 0)

make_icon(os.path.join(ASSETS, "textures", "item", "shipwright_wrench.png"), icon_wrench)
make_icon(os.path.join(ASSETS, "textures", "item", "packed_ship.png"), icon_ship)
make_icon(os.path.join(ASSETS, "textures", "item", "tranq_dart.png"), icon_dart)
make_icon(os.path.join(ASSETS, "textures", "item", "piranha_fang.png"), icon_fang)
make_icon(os.path.join(ASSETS, "textures", "item", "piranha_venom_gland.png"), icon_gland)
make_icon(os.path.join(ASSETS, "textures", "item", "kraken_sucker.png"), icon_sucker)
make_icon(os.path.join(ASSETS, "textures", "item", "megalodon_tooth.png"), icon_fang)
make_icon(os.path.join(ASSETS, "textures", "item", "mythic_fish.png"), icon_fish)
make_icon(os.path.join(ASSETS, "textures", "item", "captured_creature.png"), icon_crate)

# ---------------- GECKOLIB 4 MODELS ----------------
make_geo("kraken_tentacle", 64, 64, [
    {"name": "base", "pivot": [0, 0, 0], "cubes": [{"origin": [-9, 0, -9], "size": [18, 22, 18], "uv": [0, 0]}]},
    {"name": "mid", "parent": "base", "pivot": [0, 22, 0], "cubes": [{"origin": [-7, 22, -7], "size": [14, 22, 14], "uv": [0, 20]}]},
    {"name": "upper", "parent": "mid", "pivot": [0, 44, 0], "cubes": [{"origin": [-5, 44, -5], "size": [10, 20, 10], "uv": [24, 0]}]},
    {"name": "tip", "parent": "upper", "pivot": [0, 64, 0], "cubes": [{"origin": [-3, 64, -3], "size": [6, 16, 6], "uv": [36, 28]}]}
])
make_anim("kraken_tentacle", {
    "animation.kraken_tentacle.idle": {
        "loop": True, "animation_length": 2.4,
        "bones": {
            "base": {"rotation": {"0.0": [4, 0, -6], "1.2": [-4, 0, 6], "2.4": [4, 0, -6]}},
            "mid": {"rotation": {"0.0": [8, 0, 10], "1.2": [-10, 0, -10], "2.4": [8, 0, 10]}},
            "upper": {"rotation": {"0.0": [16, 0, 8], "1.2": [-12, 0, -12], "2.4": [16, 0, 8]}},
            "tip": {"rotation": {"0.0": [28, 0, 0], "1.2": [-18, 0, 14], "2.4": [28, 0, 0]}}
        }
    },
    "animation.kraken_tentacle.slam": {
        "loop": False, "animation_length": 0.9,
        "bones": {
            "base": {"rotation": {"0.0": [-22, 0, 0], "0.45": [48, 0, 0], "0.9": [0, 0, 0]}},
            "mid": {"rotation": {"0.0": [-28, 0, 0], "0.45": [38, 0, 0], "0.9": [0, 0, 0]}},
            "upper": {"rotation": {"0.0": [-25, 0, 0], "0.45": [28, 0, 0], "0.9": [0, 0, 0]}}
        }
    },
    "animation.kraken_tentacle.sedated": {
        "loop": True, "animation_length": 2.0,
        "bones": {
            "base": {"rotation": [52, 0, 0]},
            "mid": {"rotation": [20, 0, 0]},
            "tip": {"rotation": {"0.0": [12, 0, 4], "1.0": [16, 0, -4], "2.0": [12, 0, 4]}}
        }
    }
})

make_geo("megalodon", 64, 64, [
    {"name": "body", "pivot": [0, 12, 0], "cubes": [{"origin": [-11, 4, -22], "size": [22, 18, 42], "uv": [0, 0]}]},
    {"name": "dorsal", "parent": "body", "pivot": [0, 22, -2], "cubes": [{"origin": [-2, 22, -8], "size": [4, 14, 12], "uv": [24, 0]}]},
    {"name": "jaw", "parent": "body", "pivot": [0, 8, -22], "cubes": [{"origin": [-9, 4, -36], "size": [18, 6, 14], "uv": [0, 24]}]},
    {"name": "tail", "parent": "body", "pivot": [0, 13, 20], "cubes": [{"origin": [-5, 6, 20], "size": [10, 14, 20], "uv": [18, 24]}]},
    {"name": "fin_l", "parent": "body", "pivot": [11, 9, -6], "cubes": [{"origin": [11, 7, -10], "size": [16, 3, 12], "uv": [0, 44]}]},
    {"name": "fin_r", "parent": "body", "pivot": [-11, 9, -6], "cubes": [{"origin": [-27, 7, -10], "size": [16, 3, 12], "uv": [0, 44]}]}
])
make_anim("megalodon", {
    "animation.megalodon.swim": {
        "loop": True, "animation_length": 1.2,
        "bones": {
            "tail": {"rotation": {"0.0": [0, -18, 0], "0.6": [0, 18, 0], "1.2": [0, -18, 0]}},
            "body": {"rotation": {"0.0": [0, 4, 0], "0.6": [0, -4, 0], "1.2": [0, 4, 0]}}
        }
    },
    "animation.megalodon.bite": {
        "loop": False, "animation_length": 0.5,
        "bones": {"jaw": {"rotation": {"0.0": [0, 0, 0], "0.2": [34, 0, 0], "0.5": [0, 0, 0]}}}
    },
    "animation.megalodon.sedated": {
        "loop": True, "animation_length": 2.0,
        "bones": {"body": {"rotation": [0, 0, 18]}}
    }
})

make_geo("giant_piranha", 64, 64, [
    {"name": "body", "pivot": [0, 9, 0], "cubes": [{"origin": [-6, 2, -12], "size": [12, 16, 24], "uv": [0, 0]}]},
    {"name": "jaw", "parent": "body", "pivot": [0, 6, -12], "cubes": [{"origin": [-5, 3, -18], "size": [10, 6, 7], "uv": [0, 26]}]},
    {"name": "tail", "parent": "body", "pivot": [0, 10, 12], "cubes": [{"origin": [-2, 4, 12], "size": [4, 12, 10], "uv": [26, 0]}]},
    {"name": "fin_top", "parent": "body", "pivot": [0, 18, 0], "cubes": [{"origin": [-1, 18, -5], "size": [2, 6, 12], "uv": [30, 24]}]}
])
make_anim("giant_piranha", {
    "animation.giant_piranha.swim": {
        "loop": True, "animation_length": 0.8,
        "bones": {"tail": {"rotation": {"0.0": [0, -24, 0], "0.4": [0, 24, 0], "0.8": [0, -24, 0]}}}
    },
    "animation.giant_piranha.chomp": {
        "loop": False, "animation_length": 0.35,
        "bones": {"jaw": {"rotation": {"0.0": [0, 0, 0], "0.18": [38, 0, 0], "0.35": [0, 0, 0]}}}
    },
    "animation.giant_piranha.sedated": {
        "loop": True, "animation_length": 2.0,
        "bones": {"body": {"rotation": [0, 0, 26]}}
    }
})

make_geo("abyssal_manta", 64, 64, [
    {"name": "body", "pivot": [0, 6, 0], "cubes": [{"origin": [-8, 3, -12], "size": [16, 5, 24], "uv": [0, 0]}]},
    {"name": "wing_l", "parent": "body", "pivot": [8, 5, 0], "cubes": [{"origin": [8, 4, -10], "size": [22, 2, 18], "uv": [0, 28]}]},
    {"name": "wing_r", "parent": "body", "pivot": [-8, 5, 0], "cubes": [{"origin": [-30, 4, -10], "size": [22, 2, 18], "uv": [0, 28]}]},
    {"name": "tail", "parent": "body", "pivot": [0, 5, 12], "cubes": [{"origin": [-1, 4, 12], "size": [2, 2, 24], "uv": [20, 12]}]}
])
make_anim("abyssal_manta", {
    "animation.abyssal_manta.glide": {
        "loop": True, "animation_length": 2.0,
        "bones": {
            "wing_l": {"rotation": {"0.0": [0, 0, -14], "1.0": [0, 0, 18], "2.0": [0, 0, -14]}},
            "wing_r": {"rotation": {"0.0": [0, 0, 14], "1.0": [0, 0, -18], "2.0": [0, 0, 14]}}
        }
    }
})

# 3D GeckoLib Items (Fishing Rod, Tranq Shotgun, Tranq Sniper, Harpoon Gun)
for item_name, cubes in [
    ("deepsea_rod", [
        {"origin": [-1, 0, -2], "size": [2, 6, 2], "uv": [0, 0]},
        {"origin": [-1.5, 4, -4], "size": [3, 3, 3], "uv": [8, 0]},
        {"origin": [-0.5, 6, -2], "size": [1, 20, 1], "uv": [16, 0]}
    ]),
    ("tranq_shotgun", [
        {"origin": [-2, 0, -6], "size": [4, 4, 14], "uv": [0, 0]},
        {"origin": [-1.5, 4, -10], "size": [3, 3, 14], "uv": [0, 12]},
        {"origin": [-1.5, -3, 3], "size": [3, 5, 4], "uv": [18, 0]}
    ]),
    ("tranq_sniper", [
        {"origin": [-1.5, 0, -6], "size": [3, 4, 16], "uv": [0, 0]},
        {"origin": [-1, 2, -20], "size": [2, 2, 16], "uv": [0, 14]},
        {"origin": [-1.5, 4.5, -8], "size": [3, 3, 10], "uv": [16, 8]},
        {"origin": [-1.5, -3, 4], "size": [3, 5, 4], "uv": [18, 0]}
    ]),
    ("harpoon_gun", [
        {"origin": [-2, 0, -6], "size": [4, 4, 14], "uv": [0, 0]},
        {"origin": [-0.5, 3, -18], "size": [1, 1, 18], "uv": [0, 16]},
        {"origin": [-3, 2.5, -16], "size": [6, 2, 2], "uv": [14, 14]}
    ])
]:
    make_geo(item_name, 32, 32, [{"name": "root", "pivot": [0, 2, 0], "cubes": cubes}])
    anim_key = "cast" if item_name == "deepsea_rod" else "fire"
    make_anim(item_name, {
        f"animation.{item_name}.idle": {"loop": True, "animation_length": 1.0, "bones": {"root": {"rotation": [0, 0, 0]}}},
        f"animation.{item_name}.{anim_key}": {
            "loop": False, "animation_length": 0.4,
            "bones": {"root": {"rotation": {"0.0": [0, 0, 0], "0.1": [-16, 0, 0], "0.4": [0, 0, 0]}}}
        }
    })

# ---------------- PLAYER ANIMATOR CLIPS ----------------
for p_anim, arm_x in [("rod_cast", -115), ("gun_shoot", -85), ("sniper_aim", -92), ("harpoon_fire", -78)]:
    write_json(os.path.join(ASSETS, "player_animation", f"{p_anim}.json"), {
        "format_version": "1.8.0",
        "animations": {
            p_anim: {
                "loop": False,
                "animation_length": 0.45,
                "bones": {
                    "rightArm": {
                        "rotation": {"0.0": [0, 0, 0], "0.15": [arm_x, -6, 0], "0.45": [0, 0, 0]}
                    }
                }
            }
        }
    })

# ---------------- CUSTOM SHADERS ----------------
write_json(os.path.join(ASSETS, "shaders", "deepwake_pack.json"), {
    "id": "deepwake_core",
    "name": "Deepwake Ocean Shaders",
    "vertex": "core/deepwake_ocean.vsh",
    "fragment": "core/deepwake_ocean.fsh",
    "foamIntensity": 1.35,
    "waveBrightness": 1.08
})

write_json(os.path.join(ASSETS, "shaders", "core", "deepwake_ocean.json"), {
    "blend": { "func": "add", "srcrgb": "srcalpha", "dstrgb": "1-srcalpha" },
    "vertex": "deepwake:deepwake_ocean",
    "fragment": "deepwake:deepwake_ocean",
    "attributes": [ "Position", "Color", "UV0" ],
    "samplers": [],
    "uniforms": [
        { "name": "ModelViewMat", "type": "matrix4x4", "count": 16, "values": [ 1,0,0,0, 0,1,0,0, 0,0,1,0, 0,0,0,1 ] },
        { "name": "ProjMat", "type": "matrix4x4", "count": 16, "values": [ 1,0,0,0, 0,1,0,0, 0,0,1,0, 0,0,0,1 ] },
        { "name": "ColorModulator", "type": "float", "count": 4, "values": [ 1,1,1,1 ] },
        { "name": "DeepwakeTime", "type": "float", "count": 1, "values": [ 0 ] },
        { "name": "WindStrength", "type": "float", "count": 1, "values": [ 0.6 ] },
        { "name": "TsunamiAlert", "type": "float", "count": 1, "values": [ 0 ] }
    ]
})

write_text(os.path.join(ASSETS, "shaders", "core", "deepwake_ocean.vsh"), """#version 150
in vec3 Position;
in vec4 Color;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec4 vertexColor;
out vec2 texCoord0;
out float waveDist;

void main() {
    vec4 mvPos = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * mvPos;
    vertexColor = Color;
    texCoord0 = UV0;
    waveDist = length(mvPos.xyz);
}
""")

write_text(os.path.join(ASSETS, "shaders", "core", "deepwake_ocean.fsh"), """#version 150
uniform vec4 ColorModulator;
uniform float DeepwakeTime;
uniform float WindStrength;
uniform float TsunamiAlert;

in vec4 vertexColor;
in vec2 texCoord0;
in float waveDist;

out vec4 fragColor;

void main() {
    float ripple = sin(texCoord0.x * 12.566 + DeepwakeTime * 2.4) * cos(texCoord0.y * 12.566 - DeepwakeTime * 1.9);
    float sheen = clamp(0.06 * WindStrength + 0.08 * ripple, -0.05, 0.25);
    vec3 col = vertexColor.rgb + vec3(sheen * 0.55, sheen * 0.85, sheen * 1.15);
    col = mix(col, col * vec3(0.75, 0.90, 1.15) + vec3(0.08, 0.14, 0.20), TsunamiAlert * 0.35);
    float fade = clamp(1.0 - waveDist / 68.0, 0.0, 1.0);
    fragColor = vec4(col, vertexColor.a * fade) * ColorModulator;
}
""")

# ---------------- BLOCKSTATES & MODELS ----------------
write_json(os.path.join(ASSETS, "blockstates", "buoyancy_crate.json"), {"variants": {"": {"model": "deepwake:block/buoyancy_crate"}}})
write_json(os.path.join(ASSETS, "blockstates", "steering_wheel.json"), {
    "variants": {
        "facing=north": {"model": "deepwake:block/steering_wheel"},
        "facing=south": {"model": "deepwake:block/steering_wheel", "y": 180},
        "facing=east": {"model": "deepwake:block/steering_wheel", "y": 90},
        "facing=west": {"model": "deepwake:block/steering_wheel", "y": 270}
    }
})
write_json(os.path.join(ASSETS, "models", "block", "buoyancy_crate.json"), {
    "parent": "minecraft:block/cube_all",
    "textures": {"all": "deepwake:block/buoyancy_crate"}
})
write_json(os.path.join(ASSETS, "models", "block", "steering_wheel.json"), {
    "parent": "minecraft:block/cube_all",
    "textures": {"all": "deepwake:block/steering_wheel"}
})
write_json(os.path.join(ASSETS, "models", "item", "buoyancy_crate.json"), {"parent": "deepwake:block/buoyancy_crate"})
write_json(os.path.join(ASSETS, "models", "item", "steering_wheel.json"), {"parent": "deepwake:block/steering_wheel"})

for simple in ["shipwright_wrench", "packed_ship", "tranq_dart", "piranha_fang", "piranha_venom_gland",
               "kraken_sucker", "megalodon_tooth", "captured_creature", "mythic_fish"]:
    write_json(os.path.join(ASSETS, "models", "item", f"{simple}.json"), {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": f"deepwake:item/{simple}"}
    })

for geo_item in ["deepsea_rod", "tranq_shotgun", "tranq_sniper", "harpoon_gun"]:
    write_json(os.path.join(ASSETS, "models", "item", f"{geo_item}.json"), {
        "parent": "builtin/entity",
        "textures": {"particle": f"deepwake:item/{geo_item}"}
    })

for egg in ["kraken_spawn_egg", "megalodon_spawn_egg", "piranha_spawn_egg", "manta_spawn_egg"]:
    write_json(os.path.join(ASSETS, "models", "item", f"{egg}.json"), {"parent": "minecraft:item/template_spawn_egg"})

# ---------------- LANG ----------------
write_json(os.path.join(ASSETS, "lang", "en_us.json"), {
    "itemGroup.deepwake": "Deepwake",
    "key.categories.deepwake": "Deepwake",
    "key.deepwake.reel_fish": "Reel Fish (Spam R)",
    "block.deepwake.steering_wheel": "Ship Steering Wheel",
    "block.deepwake.buoyancy_crate": "Buoyancy Float Crate",
    "item.deepwake.shipwright_wrench": "Shipwright Wrench",
    "item.deepwake.packed_ship": "Packed Ship",
    "item.deepwake.deepsea_rod": "3D Deepsea Fishing Rod",
    "item.deepwake.tranq_shotgun": "Tranquilizer Shotgun",
    "item.deepwake.tranq_sniper": "Tranquilizer Sniper",
    "item.deepwake.harpoon_gun": "Harpoon Launcher",
    "item.deepwake.tranq_dart": "Tranquilizer Dart",
    "item.deepwake.piranha_fang": "Giant Piranha Fang",
    "item.deepwake.piranha_venom_gland": "Piranha Venom Gland",
    "item.deepwake.kraken_sucker": "Kraken Sucker",
    "item.deepwake.megalodon_tooth": "Megalodon Tooth",
    "item.deepwake.captured_creature": "Captured Specimen Crate",
    "item.deepwake.mythic_fish": "Mythic Deep-Sea Fish",
    "item.deepwake.kraken_spawn_egg": "Kraken Tentacle Spawn Egg",
    "item.deepwake.megalodon_spawn_egg": "Megalodon Spawn Egg",
    "item.deepwake.piranha_spawn_egg": "Giant Piranha Spawn Egg",
    "item.deepwake.manta_spawn_egg": "Abyssal Manta Spawn Egg",
    "entity.deepwake.custom_ship": "Custom Vessel",
    "entity.deepwake.kraken_tentacle": "Kraken Tentacle",
    "entity.deepwake.megalodon": "Megalodon",
    "entity.deepwake.giant_piranha": "Giant Piranha",
    "entity.deepwake.abyssal_manta": "Abyssal Manta",
    "effect.deepwake.sedated": "Sedated",
    "generator.deepwake.deepwake_ocean": "Deepwake Endless Ocean"
})

# ---------------- RECIPES ----------------
write_json(os.path.join(DATA, "recipes", "shipwright_wrench.json"), {
    "type": "minecraft:crafting_shaped",
    "pattern": [" I ", " SI", "S  "],
    "key": {"I": {"item": "minecraft:iron_ingot"}, "S": {"item": "minecraft:oak_planks"}},
    "result": {"item": "deepwake:shipwright_wrench", "count": 1}
})
write_json(os.path.join(DATA, "recipes", "steering_wheel.json"), {
    "type": "minecraft:crafting_shaped",
    "pattern": ["PSP", "SGS", "PSP"],
    "key": {"P": {"item": "minecraft:oak_planks"}, "S": {"item": "minecraft:stick"}, "G": {"item": "minecraft:gold_ingot"}},
    "result": {"item": "deepwake:steering_wheel", "count": 1}
})
write_json(os.path.join(DATA, "recipes", "buoyancy_crate.json"), {
    "type": "minecraft:crafting_shaped",
    "pattern": ["PPP", "PWP", "PPP"],
    "key": {"P": {"item": "minecraft:oak_planks"}, "W": {"item": "minecraft:white_wool"}},
    "result": {"item": "deepwake:buoyancy_crate", "count": 2}
})
write_json(os.path.join(DATA, "recipes", "tranq_dart_piranha.json"), {
    "type": "minecraft:crafting_shaped",
    "pattern": [" F ", " V ", " P "],
    "key": {
        "F": {"item": "deepwake:piranha_fang"},
        "V": {"item": "deepwake:piranha_venom_gland"},
        "P": {"item": "minecraft:feather"}
    },
    "result": {"item": "deepwake:tranq_dart", "count": 12}
})
write_json(os.path.join(DATA, "recipes", "tranq_shotgun.json"), {
    "type": "minecraft:crafting_shaped",
    "pattern": ["IIP", "IDF", "  S"],
    "key": {
        "I": {"item": "minecraft:iron_ingot"},
        "P": {"item": "deepwake:piranha_fang"},
        "D": {"item": "deepwake:tranq_dart"},
        "F": {"item": "minecraft:flint"},
        "S": {"item": "minecraft:oak_planks"}
    },
    "result": {"item": "deepwake:tranq_shotgun", "count": 1}
})
write_json(os.path.join(DATA, "recipes", "tranq_sniper.json"), {
    "type": "minecraft:crafting_shaped",
    "pattern": [" GI", "IMD", "S  "],
    "key": {
        "G": {"item": "minecraft:spyglass"},
        "I": {"item": "minecraft:iron_ingot"},
        "M": {"item": "deepwake:megalodon_tooth"},
        "D": {"item": "deepwake:tranq_dart"},
        "S": {"item": "minecraft:oak_planks"}
    },
    "result": {"item": "deepwake:tranq_sniper", "count": 1}
})
write_json(os.path.join(DATA, "recipes", "harpoon_gun.json"), {
    "type": "minecraft:crafting_shaped",
    "pattern": [" II", "SRI", "S  "],
    "key": {
        "I": {"item": "minecraft:iron_ingot"},
        "S": {"item": "minecraft:oak_planks"},
        "R": {"item": "minecraft:string"}
    },
    "result": {"item": "deepwake:harpoon_gun", "count": 1}
})
write_json(os.path.join(DATA, "recipes", "deepsea_rod.json"), {
    "type": "minecraft:crafting_shaped",
    "pattern": ["  I", " IS", "I S"],
    "key": {"I": {"item": "minecraft:stick"}, "S": {"item": "minecraft:string"}},
    "result": {"item": "deepwake:deepsea_rod", "count": 1}
})

# ---------------- WORLD PRESET: ENDLESS DEEP OCEAN + SINGLE ISLAND ----------------
write_json(os.path.join(DATA, "worldgen", "world_preset", "deepwake_ocean.json"), {
    "dimensions": {
        "minecraft:overworld": {
            "type": "minecraft:overworld",
            "generator": {
                "type": "deepwake:ocean_world",
                "biome_source": {
                    "type": "minecraft:fixed",
                    "biome": "minecraft:deep_ocean"
                }
            }
        }
    }
})
write_json(os.path.join(RES, "data", "minecraft", "tags", "worldgen", "world_preset", "normal.json"), {
    "replace": False,
    "values": ["deepwake:deepwake_ocean"]
})

print("All Deepwake assets, GeckoLib models, PlayerAnimator clips, shaders, recipes & worldgen preset generated!")
