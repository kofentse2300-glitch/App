#!/usr/bin/env python3
import json
import math
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources", "assets", "yonkofruits")


def write_json(rel, obj):
    path = os.path.join(RES, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2)


def write_png(rel, w, h, pixel_fn):
    path = os.path.join(RES, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            r, g, b, a = pixel_fn(x, y, w, h)
            raw.extend((max(0, min(255, int(r))), max(0, min(255, int(g))),
                        max(0, min(255, int(b))), max(0, min(255, int(a)))))

    def chunk(tag, data):
        return struct.pack("!I", len(data)) + tag + data + struct.pack("!I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack("!IIBBBBB", w, h, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(bytes(raw), 6))
    png += chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)


def make_geo(identifier, tex_w, tex_h, bones):
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": f"geometry.{identifier}",
                    "texture_width": tex_w,
                    "texture_height": tex_h,
                    "visible_bounds_width": 8,
                    "visible_bounds_height": 8,
                    "visible_bounds_offset": [0, 2, 0]
                },
                "bones": bones
            }
        ]
    }


def cube(origin, size, uv, rotation=None, pivot=None, inflate=0.0):
    c = {"origin": origin, "size": size, "uv": uv}
    if inflate:
        c["inflate"] = inflate
    if rotation:
        c["rotation"] = rotation
        c["pivot"] = pivot if pivot else [
            origin[0] + size[0] / 2.0,
            origin[1] + size[1] / 2.0,
            origin[2] + size[2] / 2.0
        ]
    return c


def make_models():
    # 1. Sculpted 3D Swirling Devil Fruit
    write_json("geo/devil_fruit_3d.geo.json", make_geo("devil_fruit_3d", 64, 64, [
        {"name": "root", "pivot": [0, 6, 0], "cubes": [
            cube([-5, 1, -5], [10, 10, 10], [0, 0]),
            cube([-4, 0, -4], [8, 12, 8], [0, 20], inflate=0.15),
            cube([-6, 2.5, -4], [12, 7, 8], [24, 24], inflate=0.1),
            cube([-4, 2.5, -6], [8, 7, 12], [20, 40], inflate=0.1),
        ]},
        {"name": "stem", "parent": "root", "pivot": [0, 11.5, 0], "cubes": [
            cube([-1, 11.5, -1], [2, 4.5, 2], [44, 0]),
            cube([-1, 15, 0], [2, 2, 3.5], [44, 8], rotation=[25, 0, 0], pivot=[0, 15, 0]),
            cube([0.8, 13.5, -1.5], [3.5, 1.2, 2.5], [44, 15], rotation=[0, 0, -28], pivot=[1, 14, 0]),
        ]}
    ]))

    # 2. Sun God Nika Gear 4 / Gear 5 Transformation Avatar (Cloud Hagoromo Scarf + Billowing Hair)
    hagoromo_cubes = []
    for i in range(12):
        a = (math.pi * 2.0 * i) / 12.0
        rx = math.cos(a) * 14.0
        rz = math.sin(a) * 14.0
        ry = 22.0 + math.sin(a * 2.0) * 3.5
        hagoromo_cubes.append(cube([rx - 2.6, ry - 2.2, rz - 2.6], [5.2, 4.4, 5.2], [0, 0], inflate=0.35))
    write_json("geo/nika_avatar.geo.json", make_geo("nika_avatar", 64, 64, [
        {"name": "root", "pivot": [0, 16, 0]},
        {"name": "hagoromo", "parent": "root", "pivot": [0, 22, 0], "cubes": hagoromo_cubes},
        {"name": "halo", "parent": "root", "pivot": [0, 26, 8], "cubes": [
            cube([-10, 32, 7], [20, 3, 2], [0, 16]),
            cube([-10, 15, 7], [20, 3, 2], [0, 16]),
            cube([-12, 17, 7], [3, 16, 2], [0, 24]),
            cube([9, 17, 7], [3, 16, 2], [0, 24]),
        ]},
        {"name": "steam_left", "parent": "root", "pivot": [-10, 18, 2], "cubes": [
            cube([-14, 14, -2], [6, 8, 6], [24, 16], inflate=0.5),
            cube([-16, 21, -1], [5, 6, 5], [24, 32], inflate=0.4),
        ]},
        {"name": "steam_right", "parent": "root", "pivot": [10, 18, 2], "cubes": [
            cube([8, 14, -2], [6, 8, 6], [24, 16], inflate=0.5),
            cube([11, 21, -1], [5, 6, 5], [24, 32], inflate=0.4),
        ]}
    ]))

    # 3. Colossal Articulated Fist (Jet Pistol / Kong Gun / Red Hawk / Bajrang Gun)
    write_json("geo/nika_fist.geo.json", make_geo("nika_fist", 128, 128, [
        {"name": "root", "pivot": [0, 0, 0]},
        {"name": "arm", "parent": "root", "pivot": [0, 0, 0], "cubes": [
            cube([-6, -6, 6], [12, 12, 26], [0, 0]),
            cube([-8, -8, 4], [16, 16, 5], [0, 42], inflate=0.4),
        ]},
        {"name": "hand", "parent": "arm", "pivot": [0, 0, 4], "cubes": [
            cube([-9.5, -8.5, -11], [19, 17, 16], [0, 68]),
            # Knuckles & fingers curled
            cube([-9, -7, -14], [4.2, 11, 5], [64, 0]),
            cube([-4.3, -7.5, -14.5], [4.2, 12, 5.5], [64, 18]),
            cube([0.4, -7.5, -14.5], [4.2, 12, 5.5], [64, 18]),
            cube([5.1, -6.5, -14], [4.0, 10.5, 5], [64, 0]),
            # Thumb
            cube([8.5, -2.5, -9], [4.5, 9.5, 6.5], [64, 38], rotation=[0, 0, 22], pivot=[9, 0, -6]),
        ]}
    ]))

    # 4. Full Azure Dragon (Uo Uo no Mi, Model: Seiryu)
    write_json("geo/dragon_beast.geo.json", make_geo("dragon_beast", 128, 128, [
        {"name": "root", "pivot": [0, 18, 0]},
        {"name": "head", "parent": "root", "pivot": [0, 26, -18], "cubes": [
            cube([-6, 22, -32], [12, 10, 14], [0, 0]),
            cube([-4.5, 22.5, -42], [9, 6, 11], [0, 26]),
            cube([-4.2, 19.5, -40], [8.4, 3.2, 10], [42, 0]),  # lower jaw
            cube([-7, 29, -25], [2.5, 11, 3], [0, 44], rotation=[-28, 0, -18], pivot=[-6, 30, -24]),  # antler L
            cube([4.5, 29, -25], [2.5, 11, 3], [0, 44], rotation=[-28, 0, 18], pivot=[6, 30, -24]),    # antler R
            cube([-9, 25, -40], [5, 1, 1], [14, 44]),  # whisker L
            cube([4, 25, -40], [5, 1, 1], [14, 44]),   # whisker R
            cube([-5, 31, -24], [10, 5, 10], [52, 20]),  # mane crest
        ]},
        {"name": "neck", "parent": "root", "pivot": [0, 24, -10], "cubes": [
            cube([-5, 20, -18], [10, 10, 14], [0, 62]),
            cube([-2, 30, -18], [4, 4, 14], [48, 42]),
        ]},
        {"name": "body_mid", "parent": "root", "pivot": [0, 20, 4], "cubes": [
            cube([-6.5, 15, -4], [13, 12, 20], [0, 88]),
            cube([-2.5, 27, -4], [5, 5, 20], [60, 62]),
        ]},
        {"name": "tail_1", "parent": "body_mid", "pivot": [0, 18, 16], "cubes": [
            cube([-4.8, 15, 16], [9.6, 9, 18], [62, 88]),
            cube([-2, 24, 16], [4, 4, 18], [48, 42]),
        ]},
        {"name": "tail_2", "parent": "tail_1", "pivot": [0, 18, 34], "cubes": [
            cube([-3.5, 16, 34], [7, 7, 16], [70, 0]),
            cube([-5, 14, 46], [10, 10, 10], [82, 26], inflate=0.6),  # flame tail tuft
        ]},
        {"name": "claw_fl", "parent": "neck", "pivot": [-6, 18, -12], "cubes": [cube([-11, 10, -14], [5, 10, 5], [0, 44])]},
        {"name": "claw_fr", "parent": "neck", "pivot": [6, 18, -12], "cubes": [cube([6, 10, -14], [5, 10, 5], [0, 44])]},
        {"name": "claw_bl", "parent": "body_mid", "pivot": [-7, 14, 10], "cubes": [cube([-12, 6, 8], [5, 10, 5], [0, 44])]},
        {"name": "claw_br", "parent": "body_mid", "pivot": [7, 14, 10], "cubes": [cube([7, 6, 8], [5, 10, 5], [0, 44])]},
    ]))

    # 5. Dragon Hybrid Form (Horns, Scaled Pauldrons, Flame Mane, Tail)
    write_json("geo/dragon_hybrid.geo.json", make_geo("dragon_hybrid", 64, 64, [
        {"name": "root", "pivot": [0, 16, 0]},
        {"name": "horns", "parent": "root", "pivot": [0, 32, 0], "cubes": [
            cube([-6, 31, -2], [2.5, 9, 2.5], [0, 0], rotation=[-22, 0, -24], pivot=[-5, 31, 0]),
            cube([3.5, 31, -2], [2.5, 9, 2.5], [0, 0], rotation=[-22, 0, 24], pivot=[5, 31, 0]),
        ]},
        {"name": "pauldrons", "parent": "root", "pivot": [0, 24, 0], "cubes": [
            cube([-12, 20, -4.5], [6, 7, 9], [16, 0]),
            cube([6, 20, -4.5], [6, 7, 9], [16, 0]),
            cube([-5.5, 22, 3.5], [11, 8, 4], [0, 18]),
        ]},
        {"name": "tail", "parent": "root", "pivot": [0, 12, 4], "cubes": [
            cube([-3, 9, 3], [6, 6, 12], [0, 32], rotation=[-25, 0, 0], pivot=[0, 12, 4]),
            cube([-2, 3, 13], [4, 4, 12], [26, 32], rotation=[-12, 0, 0], pivot=[0, 5, 13]),
            cube([-3.5, 1, 23], [7, 7, 7], [28, 16], inflate=0.4),
        ]}
    ]))

    # 6. Magnet Fruit — Punk Rotten / Punk Gibson Mech Exosuit
    write_json("geo/magnet_mech.geo.json", make_geo("magnet_mech", 128, 128, [
        {"name": "root", "pivot": [0, 16, 0]},
        {"name": "torso_frame", "parent": "root", "pivot": [0, 24, 4], "cubes": [
            cube([-10, 16, -6], [20, 18, 12], [0, 0]),
            cube([-4, 21, -7.2], [8, 8, 2.5], [68, 0]),  # glowing magenta core
            cube([-13, 30, -5], [26, 6, 10], [0, 34]),
        ]},
        {"name": "arm_gibson", "parent": "root", "pivot": [14, 24, 0], "cubes": [
            cube([11, 16, -6], [9, 14, 12], [0, 54]),
            cube([12, 6, -9], [11, 12, 16], [44, 54]),  # giant magnetized gauntlet
            cube([10, 2, -11], [4, 8, 4], [0, 86]),
            cube([15, 2, -11], [4, 8, 4], [0, 86]),
            cube([20, 2, -11], [4, 8, 4], [0, 86]),
        ]},
        {"name": "arm_left", "parent": "root", "pivot": [-14, 24, 0], "cubes": [
            cube([-20, 12, -5], [8, 16, 10], [74, 20]),
        ]},
        {"name": "coil_l", "parent": "torso_frame", "pivot": [-12, 34, 6], "cubes": [cube([-16, 30, 3], [6, 14, 6], [98, 54])]},
        {"name": "coil_r", "parent": "torso_frame", "pivot": [12, 34, 6], "cubes": [cube([10, 30, 3], [6, 14, 6], [98, 54])]},
    ]))

    # 7. Damned Punk Railgun Cannon
    write_json("geo/magnet_cannon.geo.json", make_geo("magnet_cannon", 128, 128, [
        {"name": "root", "pivot": [0, 0, 0], "cubes": [
            cube([-6, -6, -2], [12, 12, 14], [0, 0]),
            cube([-5.5, -5, -26], [3.2, 10, 24], [0, 28]),  # rail L
            cube([2.3, -5, -26], [3.2, 10, 24], [0, 28]),   # rail R
            cube([-2.2, -2.5, -24], [4.4, 5, 22], [58, 0]), # glowing plasma core
            cube([-7, -7, -14], [14, 14, 4], [58, 30]),     # magnetic ring coil 1
            cube([-7, -7, -23], [14, 14, 4], [58, 30]),     # magnetic ring coil 2
        ]}
    ]))

    # 8. Punk Corna Dio Mechanical Bull
    write_json("geo/magnet_bull.geo.json", make_geo("magnet_bull", 128, 128, [
        {"name": "root", "pivot": [0, 12, 0]},
        {"name": "chassis", "parent": "root", "pivot": [0, 14, 0], "cubes": [
            cube([-9, 9, -14], [18, 14, 28], [0, 0]),
            cube([-7, 23, -10], [14, 6, 12], [0, 44]),
            cube([-11, 20, -6], [3, 10, 3], [60, 44]),  # exhaust L
            cube([8, 20, -6], [3, 10, 3], [60, 44]),    # exhaust R
        ]},
        {"name": "bull_head", "parent": "chassis", "pivot": [0, 18, -14], "cubes": [
            cube([-7, 13, -24], [14, 11, 11], [66, 0]),
            cube([-18, 20, -22], [12, 3.5, 3.5], [66, 26], rotation=[0, 22, 18], pivot=[-7, 20, -20]),  # horn L
            cube([6, 20, -22], [12, 3.5, 3.5], [66, 26], rotation=[0, -22, -18], pivot=[7, 20, -20]),   # horn R
        ]},
        {"name": "legs", "parent": "chassis", "pivot": [0, 9, 0], "cubes": [
            cube([-10, 0, -12], [5, 10, 5], [0, 68]),
            cube([5, 0, -12], [5, 10, 5], [0, 68]),
            cube([-10, 0, 8], [5, 10, 5], [0, 68]),
            cube([5, 0, 8], [5, 10, 5], [0, 68]),
        ]}
    ]))

    # 9. Full Phoenix Beast Form
    write_json("geo/phoenix_beast.geo.json", make_geo("phoenix_beast", 128, 128, [
        {"name": "root", "pivot": [0, 16, 0]},
        {"name": "torso", "parent": "root", "pivot": [0, 16, 0], "cubes": [
            cube([-5.5, 12, -10], [11, 9, 20], [0, 0]),
            cube([-4, 17, -18], [8, 7, 9], [0, 32]),  # head
            cube([-1.5, 18, -24], [3, 3, 6], [36, 32]),  # beak
            cube([-1, 24, -17], [2, 6, 8], [56, 32], rotation=[18, 0, 0], pivot=[0, 24, -15]),  # crest
        ]},
        {"name": "wing_l", "parent": "torso", "pivot": [-6, 18, -4], "cubes": [
            cube([-24, 17, -8], [18, 3, 12], [0, 52]),
            cube([-38, 17.5, -5], [16, 2.2, 10], [0, 70]),
            cube([-46, 18, -3], [10, 1.5, 7], [0, 88]),
        ]},
        {"name": "wing_r", "parent": "torso", "pivot": [6, 18, -4], "cubes": [
            cube([6, 17, -8], [18, 3, 12], [0, 52]),
            cube([22, 17.5, -5], [16, 2.2, 10], [0, 70]),
            cube([36, 18, -3], [10, 1.5, 7], [0, 88]),
        ]},
        {"name": "tail", "parent": "torso", "pivot": [0, 15, 10], "cubes": [
            cube([-6, 14, 10], [12, 2.5, 18], [64, 0]),
            cube([-3.5, 13, 26], [7, 2, 18], [64, 24]),
            cube([-10, 14, 18], [5, 2, 20], [64, 52], rotation=[0, -14, 0], pivot=[-5, 15, 18]),
            cube([5, 14, 18], [5, 2, 20], [64, 52], rotation=[0, 14, 0], pivot=[5, 15, 18]),
        ]}
    ]))

    # 10. Hybrid Phoenix Wings + Mantle
    write_json("geo/phoenix_hybrid.geo.json", make_geo("phoenix_hybrid", 128, 128, [
        {"name": "root", "pivot": [0, 22, 4]},
        {"name": "wing_l", "parent": "root", "pivot": [-4, 24, 4], "cubes": [
            cube([-22, 18, 2], [18, 10, 3], [0, 0], rotation=[0, 12, 8], pivot=[-4, 24, 4]),
            cube([-38, 22, 5], [18, 12, 2.5], [0, 18], rotation=[0, 16, 18], pivot=[-22, 26, 4]),
            cube([-46, 28, 8], [10, 9, 2], [0, 36]),
        ]},
        {"name": "wing_r", "parent": "root", "pivot": [4, 24, 4], "cubes": [
            cube([4, 18, 2], [18, 10, 3], [0, 0], rotation=[0, -12, -8], pivot=[4, 24, 4]),
            cube([20, 22, 5], [18, 12, 2.5], [0, 18], rotation=[0, -16, -18], pivot=[22, 26, 4]),
            cube([36, 28, 8], [10, 9, 2], [0, 36]),
        ]},
        {"name": "mantle", "parent": "root", "pivot": [0, 24, 2], "cubes": [
            cube([-10, 22, -4], [20, 4, 10], [48, 0], inflate=0.4),
        ]}
    ]))

    # 11. Tornado Vortex (Dragon Twister)
    rings = []
    for i in range(5):
        r = 5 + i * 3.5
        y = i * 8
        rings.append({"name": f"ring_{i}", "parent": "root", "pivot": [0, y, 0], "cubes": [
            cube([-r, y, -r], [r * 2, 4, 3], [0, 0]),
            cube([-r, y, r - 3], [r * 2, 4, 3], [0, 0]),
            cube([-r, y, -r], [3, 4, r * 2], [0, 10]),
            cube([r - 3, y, -r], [3, 4, r * 2], [0, 10]),
        ]})
    write_json("geo/tornado_vortex.geo.json", make_geo("tornado_vortex", 64, 64, [
        {"name": "root", "pivot": [0, 16, 0]}
    ] + rings))

    # 12. Beam Bolt (Boro Breath / Damned Punk Laser)
    write_json("geo/beam_bolt.geo.json", make_geo("beam_bolt", 64, 64, [
        {"name": "root", "pivot": [0, 0, 0], "cubes": [
            cube([-3.5, -3.5, -28], [7, 7, 56], [0, 0]),
            cube([-6, -6, -24], [12, 12, 48], [0, 20], inflate=0.35),
        ]}
    ]))

    # 13. Shockwave Ring (Conqueror's Haki / Repel / Imperial Flame / Transformations)
    write_json("geo/shockwave_ring.geo.json", make_geo("shockwave_ring", 64, 64, [
        {"name": "root", "pivot": [0, 2, 0], "cubes": [
            cube([-12, 0, -12], [24, 2.5, 3], [0, 0]),
            cube([-12, 0, 9], [24, 2.5, 3], [0, 0]),
            cube([-12, 0, -12], [3, 2.5, 24], [0, 10]),
            cube([9, 0, -12], [3, 2.5, 24], [0, 10]),
        ]},
        {"name": "outer", "parent": "root", "pivot": [0, 2, 0], "cubes": [
            cube([-16, 0.5, -16], [32, 1.5, 2.5], [0, 20], rotation=[0, 45, 0], pivot=[0, 1, 0]),
            cube([-16, 0.5, 13.5], [32, 1.5, 2.5], [0, 20], rotation=[0, 45, 0], pivot=[0, 1, 0]),
        ]}
    ]))


def make_gecko_animations():
    simple_spin = {
        "format_version": "1.8.0",
        "animations": {
            "idle": {
                "loop": True,
                "animation_length": 2.0,
                "bones": {
                    "root": {
                        "rotation": {"0.0": [0, 0, 0], "1.0": [0, 180, 0], "2.0": [0, 360, 0]},
                        "position": {"0.0": [0, 0, 0], "1.0": [0, 2.0, 0], "2.0": [0, 0, 0]}
                    }
                }
            },
            "fly": {
                "loop": True,
                "animation_length": 1.2,
                "bones": {
                    "root": {
                        "rotation": {"0.0": [0, 0, 0], "0.6": [0, 180, 0], "1.2": [0, 360, 0]},
                        "position": {"0.0": [0, 0, 0], "0.6": [0, 3.0, 0], "1.2": [0, 0, 0]}
                    }
                }
            },
            "active": {
                "loop": True,
                "animation_length": 0.8,
                "bones": {
                    "root": {
                        "rotation": {"0.0": [0, 0, 0], "0.4": [0, 180, 0], "0.8": [0, 360, 0]}
                    }
                }
            }
        }
    }

    for name in ["devil_fruit_3d", "shockwave_ring", "beam_bolt", "nika_fist", "magnet_cannon", "magnet_bull"]:
        write_json(f"animations/{name}.animation.json", simple_spin)

    # Tornado multi-tier counter-rotation
    tornado_bones = {}
    for i in range(5):
        direction = 360 if i % 2 == 0 else -360
        tornado_bones[f"ring_{i}"] = {"rotation": {"0.0": [0, 0, 0], "0.5": [0, direction / 2, 0], "1.0": [0, direction, 0]}}
    write_json("animations/tornado_vortex.animation.json", {
        "format_version": "1.8.0",
        "animations": {
            "active": {"loop": True, "animation_length": 1.0, "bones": tornado_bones},
            "idle": {"loop": True, "animation_length": 1.2, "bones": tornado_bones}
        }
    })

    # Nika avatar swirling cloud hagoromo
    write_json("animations/nika_avatar.animation.json", {
        "format_version": "1.8.0",
        "animations": {
            "idle": {
                "loop": True,
                "animation_length": 1.6,
                "bones": {
                    "hagoromo": {"rotation": {"0.0": [0, 0, 0], "0.8": [0, 180, 0], "1.6": [0, 360, 0]}},
                    "steam_left": {"position": {"0.0": [0, 0, 0], "0.8": [0, 2.5, 0], "1.6": [0, 0, 0]}},
                    "steam_right": {"position": {"0.0": [0, 2.5, 0], "0.8": [0, 0, 0], "1.6": [0, 2.5, 0]}},
                }
            },
            "fly": {
                "loop": True,
                "animation_length": 0.9,
                "bones": {
                    "hagoromo": {"rotation": {"0.0": [12, 0, 0], "0.45": [12, 180, 0], "0.9": [12, 360, 0]}},
                    "halo": {"rotation": {"0.0": [0, 0, 0], "0.9": [0, 0, 360]}}
                }
            }
        }
    })

    # Dragon beast serpentine undulation
    dragon_anim = {
        "format_version": "1.8.0",
        "animations": {
            "idle": {
                "loop": True,
                "animation_length": 2.0,
                "bones": {
                    "head": {"rotation": {"0.0": [0, 0, 0], "1.0": [6, 8, 0], "2.0": [0, 0, 0]}},
                    "body_mid": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, -10, 0], "2.0": [0, 0, 0]}},
                    "tail_1": {"rotation": {"0.0": [0, -12, 0], "1.0": [0, 14, 0], "2.0": [0, -12, 0]}},
                    "tail_2": {"rotation": {"0.0": [0, 16, 0], "1.0": [0, -18, 0], "2.0": [0, 16, 0]}}
                }
            },
            "fly": {
                "loop": True,
                "animation_length": 1.2,
                "bones": {
                    "root": {"position": {"0.0": [0, 0, 0], "0.6": [0, 4, 0], "1.2": [0, 0, 0]}},
                    "head": {"rotation": {"0.0": [-6, -8, 0], "0.6": [6, 8, 0], "1.2": [-6, -8, 0]}},
                    "tail_1": {"rotation": {"0.0": [0, -18, 0], "0.6": [0, 18, 0], "1.2": [0, -18, 0]}},
                    "tail_2": {"rotation": {"0.0": [0, 22, 0], "0.6": [0, -22, 0], "1.2": [0, 22, 0]}}
                }
            },
            "active": {
                "loop": True,
                "animation_length": 0.8,
                "bones": {
                    "root": {"rotation": {"0.0": [0, 0, 0], "0.4": [0, 18, 0], "0.8": [0, -18, 0]}}
                }
            }
        }
    }
    write_json("animations/dragon_beast.animation.json", dragon_anim)
    write_json("animations/dragon_hybrid.animation.json", {
        "format_version": "1.8.0",
        "animations": {
            "idle": {
                "loop": True, "animation_length": 1.8,
                "bones": {"tail": {"rotation": {"0.0": [0, -14, 0], "0.9": [0, 14, 0], "1.8": [0, -14, 0]}}}
            },
            "fly": {
                "loop": True, "animation_length": 1.0,
                "bones": {"tail": {"rotation": {"0.0": [10, -22, 0], "0.5": [-10, 22, 0], "1.0": [10, -22, 0]}}}
            }
        }
    })

    # Magnet mech breathing & hovering coils
    write_json("animations/magnet_mech.animation.json", {
        "format_version": "1.8.0",
        "animations": {
            "idle": {
                "loop": True, "animation_length": 1.6,
                "bones": {
                    "arm_gibson": {"rotation": {"0.0": [0, 0, 0], "0.8": [-8, 0, 4], "1.6": [0, 0, 0]}},
                    "coil_l": {"position": {"0.0": [0, 0, 0], "0.8": [0, 2.5, 0], "1.6": [0, 0, 0]}},
                    "coil_r": {"position": {"0.0": [0, 2.5, 0], "0.8": [0, 0, 0], "1.6": [0, 2.5, 0]}}
                }
            },
            "fly": {
                "loop": True, "animation_length": 1.0,
                "bones": {
                    "root": {"position": {"0.0": [0, 0, 0], "0.5": [0, 2.0, 0], "1.0": [0, 0, 0]}},
                    "arm_gibson": {"rotation": {"0.0": [-22, 0, 0], "0.5": [-14, 0, 0], "1.0": [-22, 0, 0]}}
                }
            },
            "active": {
                "loop": True, "animation_length": 0.6,
                "bones": {
                    "arm_gibson": {"rotation": {"0.0": [-75, 0, 0], "0.3": [15, 0, 0], "0.6": [-75, 0, 0]}}
                }
            }
        }
    })

    # Phoenix wing flapping (Beast & Hybrid)
    phoenix_anim = {
        "format_version": "1.8.0",
        "animations": {
            "idle": {
                "loop": True, "animation_length": 1.6,
                "bones": {
                    "wing_l": {"rotation": {"0.0": [0, 0, -12], "0.8": [0, 0, 22], "1.6": [0, 0, -12]}},
                    "wing_r": {"rotation": {"0.0": [0, 0, 12], "0.8": [0, 0, -22], "1.6": [0, 0, 12]}}
                }
            },
            "fly": {
                "loop": True, "animation_length": 0.75,
                "bones": {
                    "wing_l": {"rotation": {"0.0": [0, 0, -34], "0.38": [0, 0, 38], "0.75": [0, 0, -34]}},
                    "wing_r": {"rotation": {"0.0": [0, 0, 34], "0.38": [0, 0, -38], "0.75": [0, 0, 34]}}
                }
            },
            "active": {
                "loop": True, "animation_length": 0.6,
                "bones": {
                    "wing_l": {"rotation": {"0.0": [0, 0, -40], "0.3": [0, 0, 44], "0.6": [0, 0, -40]}},
                    "wing_r": {"rotation": {"0.0": [0, 0, 40], "0.3": [0, 0, -44], "0.6": [0, 0, 40]}}
                }
            }
        }
    }
    write_json("animations/phoenix_beast.animation.json", phoenix_anim)
    write_json("animations/phoenix_hybrid.animation.json", phoenix_anim)


def make_player_animations():
    def pa(name, length, loop, bones):
        write_json(f"player_animation/{name}.json", {
            "format_version": "1.8.0",
            "animations": {
                name: {
                    "loop": loop,
                    "animation_length": length,
                    "bones": bones
                }
            }
        })

    # Gum-Gum / Nika
    pa("nika_idle", 1.2, True, {
        "body": {"position": {"0.0": [0, 0, 0], "0.6": [0, 1.5, 0], "1.2": [0, 0, 0]}},
        "rightArm": {"rotation": {"0.0": [-18, 0, 16], "0.6": [-32, 0, 26], "1.2": [-18, 0, 16]}},
        "leftArm": {"rotation": {"0.0": [-18, 0, -16], "0.6": [-32, 0, -26], "1.2": [-18, 0, -16]}}
    })
    pa("nika_run", 0.6, True, {
        "torso": {"rotation": {"0.0": [24, 0, 0], "0.3": [28, 0, 0], "0.6": [24, 0, 0]}},
        "rightArm": {"rotation": {"0.0": [55, 0, 22], "0.3": [68, 0, 28], "0.6": [55, 0, 22]}},
        "leftArm": {"rotation": {"0.0": [55, 0, -22], "0.3": [68, 0, -28], "0.6": [55, 0, -22]}}
    })
    pa("nika_punch", 0.55, False, {
        "torso": {"rotation": {"0.0": [0, 0, 0], "0.15": [0, -28, 0], "0.3": [14, 40, 0], "0.55": [0, 0, 0]}},
        "rightArm": {"rotation": {"0.0": [0, 0, 0], "0.15": [45, 0, 28], "0.3": [-92, 0, 4], "0.55": [0, 0, 0]}},
        "leftArm": {"rotation": {"0.0": [0, 0, 0], "0.15": [-32, 0, -18], "0.3": [42, 0, -20], "0.55": [0, 0, 0]}}
    })
    pa("nika_transform", 0.9, False, {
        "body": {"position": {"0.0": [0, 0, 0], "0.35": [0, -2.5, 0], "0.65": [0, 3.0, 0], "0.9": [0, 0, 0]}},
        "rightArm": {"rotation": {"0.0": [0, 0, 0], "0.35": [-45, 0, 32], "0.65": [-155, 0, 24], "0.9": [0, 0, 0]}},
        "leftArm": {"rotation": {"0.0": [0, 0, 0], "0.35": [-45, 0, -32], "0.65": [-155, 0, -24], "0.9": [0, 0, 0]}}
    })
    pa("nika_drum", 1.1, False, {
        "body": {"position": {"0.0": [0, 0, 0], "0.5": [0, 4.5, 0], "1.1": [0, 0, 0]}},
        "head": {"rotation": {"0.0": [0, 0, 0], "0.5": [-24, 0, 0], "1.1": [0, 0, 0]}},
        "rightArm": {"rotation": {"0.0": [0, 0, 0], "0.5": [-142, 0, 36], "1.1": [0, 0, 0]}},
        "leftArm": {"rotation": {"0.0": [0, 0, 0], "0.5": [-142, 0, -36], "1.1": [0, 0, 0]}}
    })

    # Dragon
    pa("dragon_idle", 1.4, True, {
        "rightArm": {"rotation": {"0.0": [-14, 0, 22], "0.7": [-22, 0, 28], "1.4": [-14, 0, 22]}},
        "leftArm": {"rotation": {"0.0": [-14, 0, -22], "0.7": [-22, 0, -28], "1.4": [-14, 0, -22]}}
    })
    pa("dragon_fly", 0.9, True, {
        "torso": {"rotation": {"0.0": [28, 0, 0], "0.45": [34, 0, 0], "0.9": [28, 0, 0]}},
        "rightArm": {"rotation": {"0.0": [40, 0, 35], "0.45": [50, 0, 45], "0.9": [40, 0, 35]}},
        "leftArm": {"rotation": {"0.0": [40, 0, -35], "0.45": [50, 0, -45], "0.9": [40, 0, -35]}}
    })
    pa("dragon_breath", 0.85, False, {
        "head": {"rotation": {"0.0": [0, 0, 0], "0.25": [-26, 0, 0], "0.5": [8, 0, 0], "0.85": [0, 0, 0]}},
        "rightArm": {"rotation": {"0.0": [0, 0, 0], "0.35": [-38, 0, 52], "0.85": [0, 0, 0]}},
        "leftArm": {"rotation": {"0.0": [0, 0, 0], "0.35": [-38, 0, -52], "0.85": [0, 0, 0]}}
    })
    pa("dragon_slam", 0.7, False, {
        "torso": {"rotation": {"0.0": [0, 0, 0], "0.25": [-22, 0, 0], "0.45": [36, 0, 0], "0.7": [0, 0, 0]}},
        "rightArm": {"rotation": {"0.0": [0, 0, 0], "0.25": [-160, 0, 14], "0.45": [-28, 0, 6], "0.7": [0, 0, 0]}},
        "leftArm": {"rotation": {"0.0": [0, 0, 0], "0.25": [-160, 0, -14], "0.45": [-28, 0, -6], "0.7": [0, 0, 0]}}
    })
    pa("dragon_transform", 0.95, False, {
        "head": {"rotation": {"0.0": [0, 0, 0], "0.45": [-30, 0, 0], "0.95": [0, 0, 0]}},
        "rightArm": {"rotation": {"0.0": [0, 0, 0], "0.45": [-120, 0, 54], "0.95": [0, 0, 0]}},
        "leftArm": {"rotation": {"0.0": [0, 0, 0], "0.45": [-120, 0, -54], "0.95": [0, 0, 0]}}
    })

    # Magnet
    pa("magnet_idle", 1.3, True, {
        "rightArm": {"rotation": {"0.0": [-42, 0, 14], "0.65": [-50, 0, 18], "1.3": [-42, 0, 14]}},
        "leftArm": {"rotation": {"0.0": [-16, 0, -14], "0.65": [-22, 0, -18], "1.3": [-16, 0, -14]}}
    })
    pa("magnet_repel", 0.55, False, {
        "torso": {"rotation": {"0.0": [0, 0, 0], "0.22": [14, 0, 0], "0.55": [0, 0, 0]}},
        "rightArm": {"rotation": {"0.0": [0, 0, 0], "0.22": [-92, 0, 10], "0.55": [0, 0, 0]}},
        "leftArm": {"rotation": {"0.0": [0, 0, 0], "0.22": [-92, 0, -10], "0.55": [0, 0, 0]}}
    })
    pa("magnet_attract", 0.65, False, {
        "rightArm": {"rotation": {"0.0": [0, 0, 0], "0.2": [-90, -12, 12], "0.45": [-45, 0, 26], "0.65": [0, 0, 0]}},
        "leftArm": {"rotation": {"0.0": [0, 0, 0], "0.2": [-90, 12, -12], "0.45": [-45, 0, -26], "0.65": [0, 0, 0]}}
    })
    pa("magnet_railgun", 0.9, False, {
        "torso": {"rotation": {"0.0": [0, 0, 0], "0.45": [6, -18, 0], "0.9": [0, 0, 0]}},
        "rightArm": {"rotation": {"0.0": [0, 0, 0], "0.45": [-92, -8, 4], "0.9": [0, 0, 0]}},
        "leftArm": {"rotation": {"0.0": [0, 0, 0], "0.45": [-86, 26, -14], "0.9": [0, 0, 0]}}
    })
    pa("magnet_transform", 0.85, False, {
        "rightArm": {"rotation": {"0.0": [0, 0, 0], "0.35": [-70, 24, 38], "0.65": [-30, -16, 14], "0.85": [0, 0, 0]}},
        "leftArm": {"rotation": {"0.0": [0, 0, 0], "0.35": [-70, -24, -38], "0.65": [-30, 16, -14], "0.85": [0, 0, 0]}}
    })

    # Phoenix
    pa("phoenix_idle", 1.4, True, {
        "body": {"position": {"0.0": [0, 1.5, 0], "0.7": [0, 3.0, 0], "1.4": [0, 1.5, 0]}},
        "rightArm": {"rotation": {"0.0": [-12, 0, 32], "0.7": [-18, 0, 46], "1.4": [-12, 0, 32]}},
        "leftArm": {"rotation": {"0.0": [-12, 0, -32], "0.7": [-18, 0, -46], "1.4": [-12, 0, -32]}}
    })
    pa("phoenix_fly", 0.85, True, {
        "torso": {"rotation": {"0.0": [32, 0, 0], "0.42": [38, 0, 0], "0.85": [32, 0, 0]}},
        "rightArm": {"rotation": {"0.0": [-24, 0, 74], "0.42": [-24, 0, 48], "0.85": [-24, 0, 74]}},
        "leftArm": {"rotation": {"0.0": [-24, 0, -74], "0.42": [-24, 0, -48], "0.85": [-24, 0, -74]}}
    })
    pa("phoenix_dive", 0.65, False, {
        "torso": {"rotation": {"0.0": [0, 0, 0], "0.3": [42, 0, 0], "0.65": [0, 0, 0]}},
        "rightLeg": {"rotation": {"0.0": [0, 0, 0], "0.3": [-68, 0, 0], "0.65": [0, 0, 0]}},
        "leftLeg": {"rotation": {"0.0": [0, 0, 0], "0.3": [34, 0, 0], "0.65": [0, 0, 0]}},
        "rightArm": {"rotation": {"0.0": [0, 0, 0], "0.3": [38, 0, 56], "0.65": [0, 0, 0]}},
        "leftArm": {"rotation": {"0.0": [0, 0, 0], "0.3": [38, 0, -56], "0.65": [0, 0, 0]}}
    })
    pa("phoenix_heal", 1.0, False, {
        "head": {"rotation": {"0.0": [0, 0, 0], "0.5": [-22, 0, 0], "1.0": [0, 0, 0]}},
        "rightArm": {"rotation": {"0.0": [0, 0, 0], "0.5": [-100, 0, 68], "1.0": [0, 0, 0]}},
        "leftArm": {"rotation": {"0.0": [0, 0, 0], "0.5": [-100, 0, -68], "1.0": [0, 0, 0]}}
    })
    pa("phoenix_transform", 0.9, False, {
        "rightArm": {"rotation": {"0.0": [0, 0, 0], "0.45": [-85, 0, 88], "0.9": [0, 0, 0]}},
        "leftArm": {"rotation": {"0.0": [0, 0, 0], "0.45": [-85, 0, -88], "0.9": [0, 0, 0]}}
    })


def make_textures():
    def swirl_fn(c1, c2, stem=(84, 62, 36)):
        def fn(x, y, w, h):
            if x >= 42 and y <= 24:
                return (stem[0], stem[1], stem[2], 255)
            d = math.sin(x * 0.45 + y * 0.25) * math.cos(y * 0.45 - x * 0.2)
            t = 0.5 + 0.5 * d
            if t > 0.72:
                return (c2[0], c2[1], c2[2], 255)
            return (int(c1[0] * (0.82 + 0.22 * t)), int(c1[1] * (0.82 + 0.22 * t)), int(c1[2] * (0.82 + 0.22 * t)), 255)
        return fn

    def gradient_fn(c1, c2, alpha=240, glow_band=False):
        def fn(x, y, w, h):
            t = (math.sin(x * 0.22) * math.cos(y * 0.22) + 1.0) * 0.5
            if glow_band and ((x // 6 + y // 6) % 3 == 0):
                t = min(1.0, t + 0.35)
            return (
                c1[0] + (c2[0] - c1[0]) * t,
                c1[1] + (c2[1] - c1[1]) * t,
                c1[2] + (c2[2] - c1[2]) * t,
                alpha
            )
        return fn

    # 3D Devil Fruit textures
    write_png("textures/entity/fruit_gum_nika.png", 64, 64, swirl_fn((148, 86, 224), (242, 232, 255), (101, 67, 33)))
    write_png("textures/entity/fruit_dragon.png", 64, 64, swirl_fn((16, 132, 214), (255, 146, 56), (92, 64, 38)))
    write_png("textures/entity/fruit_magnet.png", 64, 64, swirl_fn((106, 76, 168), (232, 121, 249), (74, 74, 88)))
    write_png("textures/entity/fruit_phoenix.png", 64, 64, swirl_fn((14, 165, 233), (250, 204, 21), (120, 82, 26)))

    # 3D Entity/Transformation textures
    write_png("textures/entity/nika_avatar.png", 64, 64, gradient_fn((240, 244, 255), (255, 255, 255), 225, True))
    write_png("textures/entity/nika_fist.png", 128, 128, gradient_fn((24, 18, 22), (220, 38, 38), 255, True))
    write_png("textures/entity/dragon_beast.png", 128, 128, gradient_fn((14, 116, 198), (56, 189, 248), 255, True))
    write_png("textures/entity/dragon_hybrid.png", 64, 64, gradient_fn((14, 116, 198), (249, 115, 22), 255, True))
    write_png("textures/entity/magnet_mech.png", 128, 128, gradient_fn((71, 85, 105), (217, 70, 239), 255, True))
    write_png("textures/entity/magnet_cannon.png", 128, 128, gradient_fn((51, 65, 85), (232, 121, 249), 255, True))
    write_png("textures/entity/magnet_bull.png", 128, 128, gradient_fn((100, 116, 139), (168, 85, 247), 255, True))
    write_png("textures/entity/phoenix_beast.png", 128, 128, gradient_fn((6, 182, 212), (250, 204, 21), 245, True))
    write_png("textures/entity/phoenix_hybrid.png", 128, 128, gradient_fn((14, 165, 233), (253, 224, 71), 240, True))
    write_png("textures/entity/tornado_vortex.png", 64, 64, gradient_fn((125, 211, 252), (241, 245, 249), 185, False))
    write_png("textures/entity/beam_bolt.png", 64, 64, gradient_fn((249, 115, 22), (254, 240, 138), 235, True))
    write_png("textures/entity/shockwave_ring.png", 64, 64, gradient_fn((248, 250, 252), (56, 189, 248), 200, True))

    # Crisp 2D item icon for sea_prism_shard
    def shard_icon(x, y, w, h):
        dx = abs(x - 7.5)
        dy = abs(y - 7.5)
        if dx * 1.4 + dy < 6.8:
            t = max(0.0, min(1.0, (x + y) / 16.0))
            return (int(56 + 130 * t), int(189 + 55 * t), int(238 + 15 * t), 255)
        return (0, 0, 0, 0)
    write_png("textures/item/sea_prism_shard.png", 16, 16, shard_icon)


def make_item_models_and_lang():
    for fruit_item in ["gum_nika_fruit", "dragon_fruit", "magnet_fruit", "phoenix_fruit"]:
        write_json(f"models/item/{fruit_item}.json", {
            "parent": "builtin/entity",
            "display": {
                "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [0, 2, 1], "scale": [0.55, 0.55, 0.55]},
                "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [1, 2, 0], "scale": [0.5, 0.5, 0.5]},
                "gui": {"rotation": [25, 45, 0], "translation": [0, 0, 0], "scale": [0.75, 0.75, 0.75]},
                "ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]}
            }
        })

    write_json("models/item/sea_prism_shard.json", {
        "parent": "item/generated",
        "textures": {"layer0": "yonkofruits:item/sea_prism_shard"}
    })

    write_json("lang/en_us.json", {
        "itemGroup.yonkofruits": "Yonko Devil Fruits",
        "item.yonkofruits.gum_nika_fruit": "Hito Hito no Mi, Model: Nika (Gum-Gum)",
        "item.yonkofruits.dragon_fruit": "Uo Uo no Mi, Model: Seiryu (Azure Dragon)",
        "item.yonkofruits.magnet_fruit": "Jiki Jiki no Mi (Magnet Fruit)",
        "item.yonkofruits.phoenix_fruit": "Tori Tori no Mi, Model: Phoenix",
        "item.yonkofruits.sea_prism_shard": "Sea Prism Shard (Power Purge)",
        "entity.yonkofruits.ability_vfx": "Devil Fruit Effect",
        "entity.yonkofruits.transformation_avatar": "Devil Fruit Form",
        "key.categories.yonkofruits": "Yonko Devil Fruits",
        "key.yonkofruits.cycle_form": "Cycle Form / Transformation",
        "key.yonkofruits.toggle_flight": "Toggle Flight",
        "key.yonkofruits.ability_1": "Ability 1 (Z)",
        "key.yonkofruits.ability_2": "Ability 2 (X)",
        "key.yonkofruits.ability_3": "Ability 3 (C)",
        "key.yonkofruits.ability_4": "Ability 4 (V)",
        "key.yonkofruits.ability_5": "Ability 5 (G)",
        "key.yonkofruits.ability_6": "Ultimate Ability 6 (B)"
    })


if __name__ == "__main__":
    make_models()
    make_gecko_animations()
    make_player_animations()
    make_textures()
    make_item_models_and_lang()
    print("Generated all GeckoLib models, animations, playerAnimator poses, textures, and lang files.")
