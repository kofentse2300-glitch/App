import json
import math
import os
import struct
import subprocess
import wave
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/grandlinefruits"
DATA = RES / "data/grandlinefruits"


# ---------------------------------------------------------------------------
# Pure-Python PNG Writer (RGBA)
# ---------------------------------------------------------------------------
def write_png(path: Path, width: int, height: int, pixels):
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = bytearray()
    for y in range(height):
        raw.append(0)  # filter type 0
        row = pixels[y]
        for x in range(width):
            r, g, b, a = row[x]
            raw.extend((max(0, min(255, int(r))),
                        max(0, min(255, int(g))),
                        max(0, min(255, int(b))),
                        max(0, min(255, int(a)))))

    def chunk(tag: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    idat = zlib.compress(bytes(raw), 9)
    png_bytes = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", idat) + chunk(b"IEND", b"")
    path.write_bytes(png_bytes)


def lerp(a, b, t):
    return a + (b - a) * t


def mix_rgb(c1, c2, t):
    t = max(0.0, min(1.0, t))
    return (
        lerp(c1[0], c2[0], t),
        lerp(c1[1], c2[1], t),
        lerp(c1[2], c2[2], t),
        lerp(c1[3], c2[3], t) if len(c1) > 3 and len(c2) > 3 else 255,
    )


def make_canvas(w, h, fill=(0, 0, 0, 0)):
    return [[fill for _ in range(w)] for _ in range(h)]


def paint_gum_gum_icon(path: Path):
    w = h = 64
    px = make_canvas(w, h, (0, 0, 0, 0))
    cx, cy = 32.0, 35.0
    rx, ry = 18.5, 19.5

    # Stem (twisted green T-stem with curl)
    for y in range(6, 22):
        for x in range(20, 44):
            # Main vertical stem with slight S curve
            sx = 32.0 + math.sin((y - 10) * 0.25) * 1.8
            dist_v = abs(x - sx)
            # Top cross curl
            in_curl = (y <= 12 and 24 <= x <= 40 and abs(y - (9.5 + math.sin((x - 24) * 0.35) * 2.0)) < 2.2)
            if (dist_v < 2.6 and 10 <= y <= 20) or in_curl:
                shade = 0.5 + 0.5 * ((22 - y) / 16.0) - (x - 32) * 0.04
                base = mix_rgb((36, 98, 38, 255), (144, 222, 92, 255), shade)
                px[y][x] = base

    # Main melon body with directional upper-left light and spiral swirls
    for y in range(14, 58):
        for x in range(11, 53):
            nx = (x - cx) / rx
            ny = (y - cy) / ry
            d = math.hypot(nx, ny)
            if d <= 1.0:
                nz = math.sqrt(max(0.0, 1.0 - d * d))
                # Light direction (-0.45, -0.55, 0.7)
                dot = max(0.0, -0.45 * nx - 0.55 * ny + 0.70 * nz)
                # Devil Fruit spiral pattern (polar coordinates)
                ang = math.atan2(ny, nx)
                swirl = math.sin(d * 13.0 - ang * 3.0) * 0.5 + math.cos(nx * 7.0 + ny * 7.0) * 0.35
                is_swirl = swirl > 0.36
                deep_purple = (72, 32, 118, 255)
                mid_purple = (146, 78, 205, 255)
                bright_lilac = (218, 172, 255, 255)
                swirl_dark = (108, 48, 168, 255)
                swirl_light = (242, 210, 255, 255)
                if is_swirl:
                    col = mix_rgb(swirl_dark, swirl_light, min(1.0, dot * 1.15))
                else:
                    col = mix_rgb(deep_purple, mid_purple, min(1.0, dot * 1.1))
                    if dot > 0.82:
                        col = mix_rgb(col, bright_lilac, (dot - 0.82) * 3.5)
                # Darken rim for crisp silhouette
                if d > 0.88:
                    col = mix_rgb(col, (38, 14, 68, 255), (d - 0.88) / 0.12 * 0.7)
                px[y][x] = col

    write_png(path, w, h, px)


def paint_gum_gum_3d_sheet(path: Path):
    w = h = 64
    px = make_canvas(w, h, (118, 56, 178, 255))
    # Top-left quadrant (0..40, 0..40): purple swirled rind
    for y in range(64):
        for x in range(64):
            if x >= 44 and y < 24:
                # Stem palette (lush leaf greens)
                v = 0.5 + 0.35 * math.sin(x * 0.7 + y * 0.5)
                px[y][x] = mix_rgb((42, 112, 42, 255), (156, 226, 98, 255), v)
            elif y >= 48:
                # Swirl ridge relief highlight palette
                v = 0.5 + 0.4 * math.cos(x * 0.5 - y * 0.6)
                px[y][x] = mix_rgb((152, 92, 215, 255), (242, 206, 255, 255), v)
            else:
                # Spiraling Gomu-Gomu swirl pattern
                cx, cy = 22.0, 24.0
                dx, dy = (x - cx) / 14.0, (y - cy) / 14.0
                r = math.hypot(dx, dy)
                a = math.atan2(dy, dx)
                swirl = math.sin(r * 10.5 + a * 3.0) + 0.4 * math.cos(x * 0.45 - y * 0.45)
                ao = 0.85 + 0.15 * math.sin(x * 0.35) * math.cos(y * 0.35)
                if swirl > 0.35:
                    col = mix_rgb((168, 108, 226, 255), (238, 198, 255, 255), 0.55 * ao)
                else:
                    col = mix_rgb((68, 28, 114, 255), (144, 78, 202, 255), 0.65 * ao)
                px[y][x] = col
    write_png(path, w, h, px)


def paint_straw_hat_icon(path: Path):
    w = h = 64
    px = make_canvas(w, h, (0, 0, 0, 0))
    # Wide tilted brim + dome + iconic red ribbon
    cx, cy = 32.0, 38.0
    for y in range(12, 54):
        for x in range(6, 58):
            # Tilted ellipse for brim
            bx = (x - cx) / 24.0
            by = (y - cy) / 10.5
            bd = math.hypot(bx, by)
            # Crown dome
            dx = (x - cx) / 12.5
            dy = (y - (cy - 7.5)) / 11.5
            dd = math.hypot(dx, dy)
            in_crown = dd <= 1.0 and y <= cy + 2
            in_brim = bd <= 1.0
            if in_crown:
                nz = math.sqrt(max(0.0, 1.0 - dd * dd))
                dot = max(0.0, -0.4 * dx - 0.5 * dy + 0.75 * nz)
                weave = 0.08 * math.sin(x * 1.4) * math.cos(y * 1.6)
                # Red ribbon band near bottom of crown
                if cy - 3.5 <= y <= cy + 1.2:
                    col = mix_rgb((132, 16, 24, 255), (228, 42, 46, 255), min(1.0, dot + 0.15 + weave))
                else:
                    col = mix_rgb((172, 122, 38, 255), (250, 218, 108, 255), min(1.0, dot + weave))
                px[y][x] = col
            elif in_brim:
                # Brim radial straw weave + dark shadow under crown
                ang = math.atan2(by, bx)
                weave = 0.12 * math.sin(bd * 28.0) + 0.07 * math.sin(ang * 16.0)
                light = 0.55 - 0.25 * bx - 0.20 * by + weave
                if bd < 0.62 and y < cy + 2:
                    light -= 0.22
                col = mix_rgb((156, 108, 32, 255), (248, 214, 104, 255), light)
                if bd > 0.90:
                    col = mix_rgb(col, (118, 76, 20, 255), (bd - 0.90) / 0.10 * 0.6)
                px[y][x] = col
    write_png(path, w, h, px)


def paint_straw_hat_armor_sheet(path: Path):
    w = h = 64
    px = make_canvas(w, h, (226, 186, 82, 255))
    # Region 1 (y 0..31): Woven golden straw texture with radial rib grain
    # Region 2 (y 32..47): Crimson cloth ribbon with subtle fabric weave & dark stitch border
    # Region 3 (y 48..63): Warm brown braided chin strap
    for y in range(64):
        for x in range(64):
            if y < 32:
                weave = 0.5 + 0.25 * math.sin(x * 1.15) + 0.15 * math.cos(y * 1.35) + 0.1 * math.sin((x + y) * 0.7)
                px[y][x] = mix_rgb((168, 120, 38, 255), (252, 222, 114, 255), weave)
            elif y < 48:
                stitch = 0.15 if (y == 33 or y == 46) and (x % 3 == 0) else 0.0
                fabric = 0.5 + 0.2 * math.sin(x * 0.8) + 0.15 * math.cos(y * 1.2) - stitch
                px[y][x] = mix_rgb((138, 16, 22, 255), (226, 38, 42, 255), fabric)
            else:
                braid = 0.5 + 0.35 * math.sin((x + y) * 1.2)
                px[y][x] = mix_rgb((88, 52, 24, 255), (146, 94, 48, 255), braid)
    write_png(path, w, h, px)


def paint_rubber_attack_sheet(path: Path):
    w = h = 64
    px = make_canvas(w, h, (238, 186, 152, 255))
    # 4 regions for skin, obsidian Haki, Nika ivory/gold, flame rim
    for y in range(64):
        for x in range(64):
            if x < 32 and y < 32:
                # Warm shaded skin/rubber limb
                grain = 0.55 + 0.25 * math.sin(x * 0.45) * math.cos(y * 0.45)
                px[y][x] = mix_rgb((196, 134, 102, 255), (252, 212, 182, 255), grain)
            elif x >= 32 and y < 32:
                # Armament Haki glossy obsidian-crimson sheen
                sheen = 0.45 + 0.45 * math.sin(x * 0.35 - y * 0.35)
                px[y][x] = mix_rgb((24, 16, 36, 255), (128, 36, 92, 255), sheen)
            elif x < 32 and y >= 32:
                # Gear 5 Nika radiant ivory-gold
                glow = 0.55 + 0.35 * math.cos(x * 0.4 + y * 0.4)
                px[y][x] = mix_rgb((228, 224, 242, 255), (255, 248, 212, 255), glow)
            else:
                # Red Hawk / Red Roc blazing flame gradient
                ember = 0.5 + 0.45 * math.sin(x * 0.5 - y * 0.6)
                px[y][x] = mix_rgb((210, 42, 12, 255), (255, 212, 68, 255), ember)
    write_png(path, w, h, px)


def paint_vfx_ring(path: Path):
    w = h = 64
    px = make_canvas(w, h, (0, 0, 0, 0))
    for y in range(64):
        for x in range(64):
            dx = (x - 31.5) / 30.0
            dy = (y - 31.5) / 30.0
            r = math.hypot(dx, dy)
            if 0.45 <= r <= 1.0:
                alpha = math.sin((r - 0.45) / 0.55 * math.pi) ** 1.6
                px[y][x] = (255, 255, 255, int(alpha * 235))
    write_png(path, w, h, px)


def paint_white_tex(path: Path):
    px = make_canvas(16, 16, (255, 255, 255, 255))
    write_png(path, 16, 16, px)


# ---------------------------------------------------------------------------
# GeckoLib 3D Models (.geo.json, format_version 1.12.0)
# ---------------------------------------------------------------------------
def build_gum_gum_geo():
    cubes = []
    # Multi-layered smooth melon sphere + 8 meridian facets + 6 sculpted spiral ridges
    cubes.append({"origin": [-3.0, 1.0, -3.0], "size": [6.0, 6.0, 6.0], "uv": [4, 4]})
    cubes.append({"origin": [-3.45, 1.75, -2.45], "size": [6.9, 4.5, 4.9], "uv": [6, 8]})
    cubes.append({"origin": [-2.45, 1.75, -3.45], "size": [4.9, 4.5, 6.9], "uv": [8, 6]})
    cubes.append({"origin": [-2.45, 0.55, -2.45], "size": [4.9, 6.9, 4.9], "uv": [10, 10]})
    cubes.append({"origin": [-2.85, 1.35, -2.85], "size": [5.7, 5.3, 5.7], "pivot": [0, 4.0, 0], "rotation": [0, 45, 0], "uv": [6, 6]})
    # 6 angled swirl ribs around fruit equator for unmistakable Devil Fruit silhouette
    for idx, angle in enumerate([0, 30, 60, 90, 120, 150]):
        cubes.append({
            "origin": [-2.95, 2.75, -2.95],
            "size": [5.9, 2.5, 5.9],
            "pivot": [0, 4.0, 0],
            "rotation": [16 if idx % 2 == 0 else -16, angle, 12 if idx < 3 else -12],
            "uv": [4, 48]
        })
    # Signature Gomu Gomu no Mi curled S-vine stem & tendril leaf
    stem_cubes = [
        {"origin": [-0.55, 7.2, -0.55], "size": [1.1, 2.2, 1.1], "pivot": [0, 7.2, 0], "rotation": [0, 0, 8], "uv": [46, 4]},
        {"origin": [-1.8, 9.0, -0.55], "size": [3.4, 1.0, 1.1], "pivot": [0, 9.5, 0], "rotation": [0, 14, -14], "uv": [46, 8]},
        {"origin": [1.1, 8.3, -0.45], "size": [1.2, 1.5, 0.9], "pivot": [1.7, 9.1, 0], "rotation": [0, 0, 34], "uv": [48, 12]},
        {"origin": [-2.5, 8.4, -0.45], "size": [1.3, 1.2, 0.9], "pivot": [-1.9, 9.0, 0], "rotation": [0, 10, -38], "uv": [48, 16]},
    ]
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.gum_gum_fruit",
                "texture_width": 64,
                "texture_height": 64,
                "visible_bounds_width": 2,
                "visible_bounds_height": 2,
                "visible_bounds_offset": [0, 0.5, 0]
            },
            "bones": [
                {"name": "fruit_root", "pivot": [0, 4, 0], "cubes": cubes},
                {"name": "stem", "parent": "fruit_root", "pivot": [0, 7.2, 0], "cubes": stem_cubes}
            ]
        }]
    }


def build_straw_hat_geo():
    # Parented to armorHead (pivot [0, 24, 0]). Head box is [-4, 24, -4] size [8, 8, 8].
    # Raised cleanly above eyes (brim sits at y=30.8..31.5) with 16-segment curved radial brim + domed crown + red ribbon knot!
    crown_cubes = [
        {"origin": [-4.35, 31.0, -4.35], "size": [8.7, 2.2, 8.7], "uv": [4, 4]},
        {"origin": [-3.95, 33.0, -3.95], "size": [7.9, 1.7, 7.9], "uv": [8, 8]},
        {"origin": [-3.1, 34.4, -3.1], "size": [6.2, 1.15, 6.2], "uv": [10, 12]},
        {"origin": [-3.55, 32.8, -3.55], "size": [7.1, 2.0, 7.1], "pivot": [0, 33.8, 0], "rotation": [0, 45, 0], "uv": [6, 6]},
        # Iconic crimson cloth ribbon band + rear fold knot
        {"origin": [-4.55, 31.2, -4.55], "size": [9.1, 1.35, 9.1], "uv": [4, 34]},
        {"origin": [-4.15, 31.25, -4.15], "size": [8.3, 1.3, 8.3], "pivot": [0, 31.8, 0], "rotation": [0, 45, 0], "uv": [8, 36]},
        {"origin": [-1.2, 31.1, 4.1], "size": [2.4, 1.5, 0.9], "uv": [14, 38]},
    ]
    # Smooth 16-segment curved radial brim + subtle stitched rim curve
    brim_cubes = []
    for i in range(16):
        angle = i * 22.5
        brim_cubes.append({
            "origin": [-1.8, 30.7, -8.3],
            "size": [3.6, 0.65, 4.3],
            "pivot": [0, 31.05, 0],
            "rotation": [9.5, angle, 0.0],
            "uv": [4, 14]
        })
    # Chin cord hanging cleanly behind/under the brim
    cord_cubes = [
        {"origin": [-4.5, 25.4, 1.8], "size": [0.7, 5.4, 0.7], "pivot": [-4.1, 30.8, 2.1], "rotation": [14, 0, -10], "uv": [6, 52]},
        {"origin": [3.8, 25.4, 1.8], "size": [0.7, 5.4, 0.7], "pivot": [4.1, 30.8, 2.1], "rotation": [14, 0, 10], "uv": [10, 52]},
        {"origin": [-3.8, 24.8, 2.8], "size": [7.6, 0.7, 0.8], "pivot": [0, 25.1, 3.2], "rotation": [28, 0, 0], "uv": [16, 54]},
    ]
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.straw_hat",
                "texture_width": 64,
                "texture_height": 64,
                "visible_bounds_width": 2.5,
                "visible_bounds_height": 2.5,
                "visible_bounds_offset": [0, 1.75, 0]
            },
            "bones": [
                {"name": "bipedHead", "pivot": [0, 24, 0]},
                {"name": "armorHead", "parent": "bipedHead", "pivot": [0, 24, 0]},
                {"name": "hat_pivot", "parent": "armorHead", "pivot": [0, 31.2, 0], "cubes": crown_cubes + brim_cubes},
                {"name": "hat_cord", "parent": "hat_pivot", "pivot": [0, 30.6, 2.0], "cubes": cord_cubes}
            ]
        }]
    }


def build_rubber_attack_geo():
    # Articulated rounded fist with 4 curled fingers, beveled palm, wrist cuff, and tucked thumb
    fist_cubes = [
        {"origin": [-2.5, -2.5, 2.2], "size": [5.0, 5.0, 3.8], "uv": [6, 6]},
        {"origin": [-3.5, -3.3, -3.0], "size": [7.0, 6.6, 6.0], "uv": [4, 4]},
        {"origin": [-2.9, -2.9, -2.6], "size": [5.8, 5.8, 5.2], "pivot": [0, 0, 0], "rotation": [0, 0, 45], "uv": [8, 8]},
        {"origin": [2.1, -3.5, -2.2], "size": [2.3, 3.0, 4.0], "pivot": [3.2, -2.0, -0.5], "rotation": [10, -18, 22], "uv": [8, 14]},
    ]
    for i in range(4):
        fx = -3.4 + i * 1.85
        fist_cubes.append({
            "origin": [fx, -2.2, -4.5],
            "size": [1.55, 3.8, 2.4],
            "pivot": [fx + 0.77, 0, -3.2],
            "rotation": [14, 0, 0],
            "uv": [6, 10]
        })
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.rubber_attack",
                "texture_width": 64,
                "texture_height": 64,
                "visible_bounds_width": 4,
                "visible_bounds_height": 4,
                "visible_bounds_offset": [0, 0, 0]
            },
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {"name": "fist", "parent": "root", "pivot": [0, 0, 0], "cubes": fist_cubes}
            ]
        }]
    }


def write_gecko_animations():
    fruit_anim = {
        "format_version": "1.8.0",
        "animations": {
            "animation.gum_gum_fruit.idle": {
                "loop": True,
                "animation_length": 3.0,
                "bones": {
                    "fruit_root": {
                        "rotation": {"0.0": [0, 0, 0], "1.5": [4, 180, -3], "3.0": [0, 360, 0]},
                        "position": {"0.0": [0, 0, 0], "1.5": [0, 0.8, 0], "3.0": [0, 0, 0]}
                    }
                }
            }
        }
    }
    hat_anim = {
        "format_version": "1.8.0",
        "animations": {
            "animation.straw_hat.idle": {
                "loop": True,
                "animation_length": 2.4,
                "bones": {
                    "hat_cord": {
                        "rotation": {"0.0": [0, 0, 0], "1.2": [6, 0, 4], "2.4": [0, 0, 0]}
                    }
                }
            },
            "animation.straw_hat.hat_hold": {
                "loop": True,
                "animation_length": 2.0,
                "bones": {
                    "hat_pivot": {
                        "rotation": {"0.0": [8, 0, -4], "1.0": [11, 0, -6], "2.0": [8, 0, -4]}
                    },
                    "hat_cord": {
                        "rotation": {"0.0": [8, 0, 3], "1.0": [14, 0, -3], "2.0": [8, 0, 3]}
                    }
                }
            }
        }
    }
    attack_anim = {
        "format_version": "1.8.0",
        "animations": {
            "animation.rubber_attack.strike": {
                "loop": True,
                "animation_length": 0.4,
                "bones": {
                    "fist": {
                        "rotation": {"0.0": [0, 0, 0], "0.2": [0, 0, 180], "0.4": [0, 0, 360]}
                    }
                }
            }
        }
    }
    (ASSETS / "animations").mkdir(parents=True, exist_ok=True)
    (ASSETS / "animations/gum_gum_fruit.animation.json").write_text(json.dumps(fruit_anim, indent=2))
    (ASSETS / "animations/straw_hat.animation.json").write_text(json.dumps(hat_anim, indent=2))
    (ASSETS / "animations/rubber_attack.animation.json").write_text(json.dumps(attack_anim, indent=2))


# ---------------------------------------------------------------------------
# PlayerAnimator v3 JSON Builder
# ---------------------------------------------------------------------------
def make_pa_anim(name: str, end_tick: int, is_loop: bool, return_tick: int, moves: list, begin_tick: int = 0, stop_tick: int = None):
    if stop_tick is None:
        stop_tick = end_tick if is_loop else end_tick + 3
    return {
        "version": 3,
        "name": name,
        "author": "Grand Line Studio",
        "emote": {
            "beginTick": begin_tick,
            "endTick": end_tick,
            "stopTick": stop_tick,
            "isLoop": is_loop,
            "returnTick": return_tick if is_loop else 0,
            "degrees": True,
            "easeBeforeKeyframe": True,
            "moves": moves
        }
    }


def kf(tick: int, easing: str = "inOutSine", **parts):
    obj = {"tick": tick, "easing": easing}
    obj.update(parts)
    return obj


def build_all_player_animations():
    pa_dir = ASSETS / "player_animation"
    pa_dir.mkdir(parents=True, exist_ok=True)
    anims = {}

    # 1. Luffy Walk (confident swaggering stride)
    anims["luffy_walk"] = make_pa_anim("luffy_walk", 20, True, 0, [
        kf(0, "inOutSine",
           torso={"pitch": 4, "yaw": -5, "roll": 0},
           rightArm={"pitch": 22, "yaw": 0, "roll": 8, "bend": 12, "axis": 0},
           leftArm={"pitch": -20, "yaw": 0, "roll": -8, "bend": 12, "axis": 0},
           rightLeg={"pitch": -26, "yaw": 0, "roll": 0, "bend": 10, "axis": 0},
           leftLeg={"pitch": 26, "yaw": 0, "roll": 0, "bend": 15, "axis": 0}),
        kf(10, "inOutSine",
           torso={"pitch": 6, "yaw": 5, "roll": 0},
           rightArm={"pitch": -20, "yaw": 0, "roll": 8, "bend": 12, "axis": 0},
           leftArm={"pitch": 22, "yaw": 0, "roll": -8, "bend": 12, "axis": 0},
           rightLeg={"pitch": 26, "yaw": 0, "roll": 0, "bend": 15, "axis": 0},
           leftLeg={"pitch": -26, "yaw": 0, "roll": 0, "bend": 10, "axis": 0}),
        kf(20, "inOutSine",
           torso={"pitch": 4, "yaw": -5, "roll": 0},
           rightArm={"pitch": 22, "yaw": 0, "roll": 8, "bend": 12, "axis": 0},
           leftArm={"pitch": -20, "yaw": 0, "roll": -8, "bend": 12, "axis": 0},
           rightLeg={"pitch": -26, "yaw": 0, "roll": 0, "bend": 10, "axis": 0},
           leftLeg={"pitch": 26, "yaw": 0, "roll": 0, "bend": 15, "axis": 0}),
    ])

    # 2. Luffy Run (deep forward-leaning anime sprint with arms sweeping back/pumping)
    anims["luffy_run"] = make_pa_anim("luffy_run", 12, True, 0, [
        kf(0, "inOutSine",
           body={"y": 0.05},
           head={"pitch": -14},
           torso={"pitch": 24, "yaw": -10, "bend": 12, "axis": 0},
           rightArm={"pitch": 58, "yaw": 12, "roll": 14, "bend": 28, "axis": 0},
           leftArm={"pitch": 34, "yaw": -10, "roll": -14, "bend": 35, "axis": 0},
           rightLeg={"pitch": -48, "bend": 30, "axis": 0},
           leftLeg={"pitch": 46, "bend": 24, "axis": 0}),
        kf(6, "inOutSine",
           body={"y": 0.12},
           head={"pitch": -14},
           torso={"pitch": 26, "yaw": 10, "bend": 12, "axis": 0},
           rightArm={"pitch": 34, "yaw": 10, "roll": 14, "bend": 35, "axis": 0},
           leftArm={"pitch": 58, "yaw": -12, "roll": -14, "bend": 28, "axis": 0},
           rightLeg={"pitch": 46, "bend": 24, "axis": 0},
           leftLeg={"pitch": -48, "bend": 30, "axis": 0}),
        kf(12, "inOutSine",
           body={"y": 0.05},
           head={"pitch": -14},
           torso={"pitch": 24, "yaw": -10, "bend": 12, "axis": 0},
           rightArm={"pitch": 58, "yaw": 12, "roll": 14, "bend": 28, "axis": 0},
           leftArm={"pitch": 34, "yaw": -10, "roll": -14, "bend": 35, "axis": 0},
           rightLeg={"pitch": -48, "bend": 30, "axis": 0},
           leftLeg={"pitch": 46, "bend": 24, "axis": 0}),
    ])

    # 3. Luffy Gear 5 Goofy Bounding Run
    anims["luffy_run_g5"] = make_pa_anim("luffy_run_g5", 10, True, 0, [
        kf(0, "outBack",
           body={"y": 0.25},
           head={"pitch": -10, "roll": -8},
           torso={"pitch": 18, "roll": -6},
           rightArm={"pitch": -115, "roll": 28, "bend": 25, "axis": 0},
           leftArm={"pitch": 62, "roll": -26, "bend": 35, "axis": 0},
           rightLeg={"pitch": -62, "bend": 55, "axis": 0},
           leftLeg={"pitch": 58, "bend": 48, "axis": 0}),
        kf(5, "outBack",
           body={"y": 0.05},
           head={"pitch": -8, "roll": 8},
           torso={"pitch": 22, "roll": 6},
           rightArm={"pitch": 62, "roll": 26, "bend": 35, "axis": 0},
           leftArm={"pitch": -115, "roll": -28, "bend": 25, "axis": 0},
           rightLeg={"pitch": 58, "bend": 48, "axis": 0},
           leftLeg={"pitch": -62, "bend": 55, "axis": 0}),
        kf(10, "outBack",
           body={"y": 0.25},
           head={"pitch": -10, "roll": -8},
           torso={"pitch": 18, "roll": -6},
           rightArm={"pitch": -115, "roll": 28, "bend": 25, "axis": 0},
           leftArm={"pitch": 62, "roll": -26, "bend": 35, "axis": 0},
           rightLeg={"pitch": -62, "bend": 55, "axis": 0},
           leftLeg={"pitch": 58, "bend": 48, "axis": 0}),
    ])

    # 4. Luffy Jump (energetic tucked knee & fist-raise)
    anims["luffy_jump"] = make_pa_anim("luffy_jump", 14, False, 0, [
        kf(0, "outCubic",
           torso={"pitch": 10},
           rightArm={"pitch": -125, "roll": 18, "bend": 22, "axis": 0},
           leftArm={"pitch": 36, "roll": -22, "bend": 35, "axis": 0},
           rightLeg={"pitch": -52, "bend": 58, "axis": 0},
           leftLeg={"pitch": 18, "bend": 24, "axis": 0}),
        kf(8, "inOutSine",
           torso={"pitch": 14},
           rightArm={"pitch": -135, "roll": 22, "bend": 20, "axis": 0},
           leftArm={"pitch": 42, "roll": -26, "bend": 38, "axis": 0},
           rightLeg={"pitch": -46, "bend": 52, "axis": 0},
           leftLeg={"pitch": 22, "bend": 28, "axis": 0}),
        kf(14, "inOutSine",
           torso={"pitch": 4},
           rightArm={"pitch": -25, "roll": 8, "bend": 10, "axis": 0},
           leftArm={"pitch": 10, "roll": -10, "bend": 10, "axis": 0},
           rightLeg={"pitch": -10, "bend": 12, "axis": 0},
           leftLeg={"pitch": 6, "bend": 8, "axis": 0}),
    ])

    # 5. ICONIC LUFFY STRAW HAT IDLE POSE (looped while wearing 3D Straw Hat and idle!)
    # Right hand reaches up to gently grip/adjust the front brim of the Straw Hat, slight confident head tilt, left hand at hip!
    anims["luffy_idle_strawhat"] = make_pa_anim("luffy_idle_strawhat", 44, True, 8, [
        kf(0, "inOutSine",
           head={"pitch": 10, "yaw": -8, "roll": 4},
           torso={"pitch": 3, "yaw": -6, "roll": 2},
           rightArm={"pitch": -142, "yaw": -28, "roll": -16, "bend": -62, "axis": 0},
           leftArm={"pitch": 12, "yaw": 14, "roll": -22, "bend": -26, "axis": 0},
           rightLeg={"pitch": -4, "yaw": 8, "roll": 4},
           leftLeg={"pitch": 6, "yaw": -6, "roll": -4}),
        kf(8, "inOutSine",
           head={"pitch": 14, "yaw": -10, "roll": 5},
           torso={"pitch": 4, "yaw": -6, "roll": 2},
           rightArm={"pitch": -148, "yaw": -32, "roll": -18, "bend": -68, "axis": 0},
           leftArm={"pitch": 14, "yaw": 16, "roll": -24, "bend": -28, "axis": 0},
           rightLeg={"pitch": -4, "yaw": 8, "roll": 4},
           leftLeg={"pitch": 6, "yaw": -6, "roll": -4}),
        kf(26, "inOutSine",
           head={"pitch": 11, "yaw": -7, "roll": 3},
           torso={"pitch": 2, "yaw": -5, "roll": 1},
           rightArm={"pitch": -144, "yaw": -29, "roll": -16, "bend": -64, "axis": 0},
           leftArm={"pitch": 11, "yaw": 14, "roll": -21, "bend": -25, "axis": 0},
           rightLeg={"pitch": -4, "yaw": 8, "roll": 4},
           leftLeg={"pitch": 6, "yaw": -6, "roll": -4}),
        kf(44, "inOutSine",
           head={"pitch": 14, "yaw": -10, "roll": 5},
           torso={"pitch": 4, "yaw": -6, "roll": 2},
           rightArm={"pitch": -148, "yaw": -32, "roll": -18, "bend": -68, "axis": 0},
           leftArm={"pitch": 14, "yaw": 16, "roll": -24, "bend": -28, "axis": 0},
           rightLeg={"pitch": -4, "yaw": 8, "roll": 4},
           leftLeg={"pitch": 6, "yaw": -6, "roll": -4}),
    ])

    # 6. Transformations (Clean anime keyframed poses)
    anims["transform_base"] = make_pa_anim("transform_base", 18, False, 0, [
        kf(0, "outCubic", torso={"pitch": 8}, rightArm={"pitch": -35, "roll": 18}, leftArm={"pitch": -35, "roll": -18}),
        kf(9, "outBack", head={"pitch": -6}, torso={"pitch": -4}, rightArm={"pitch": 16, "roll": 26}, leftArm={"pitch": 16, "roll": -26}),
        kf(18, "inOutSine", head={"pitch": 0}, torso={"pitch": 0}, rightArm={"pitch": 0, "roll": 0}, leftArm={"pitch": 0, "roll": 0}),
    ])
    anims["transform_gear2"] = make_pa_anim("transform_gear2", 28, False, 0, [
        # Classic Gear 2 crouch: fist planted near knee, head down, then explosive steam burst stance
        kf(0, "outCubic", body={"y": -0.22}, head={"pitch": 22}, torso={"pitch": 32},
           rightArm={"pitch": -28, "roll": 10, "bend": -45, "axis": 0},
           leftArm={"pitch": 22, "roll": -24, "bend": -30, "axis": 0},
           rightLeg={"pitch": -48, "bend": 65, "axis": 0}, leftLeg={"pitch": 32, "bend": 45, "axis": 0}),
        kf(14, "inOutSine", body={"y": -0.28}, head={"pitch": 26}, torso={"pitch": 38},
           rightArm={"pitch": -18, "roll": 6, "bend": -60, "axis": 0},
           leftArm={"pitch": 34, "roll": -28, "bend": -35, "axis": 0},
           rightLeg={"pitch": -54, "bend": 72, "axis": 0}, leftLeg={"pitch": 38, "bend": 52, "axis": 0}),
        kf(20, "outBack", body={"y": 0.05}, head={"pitch": -12}, torso={"pitch": -8},
           rightArm={"pitch": 24, "roll": 44}, leftArm={"pitch": 24, "roll": -44},
           rightLeg={"pitch": -14, "bend": 15, "axis": 0}, leftLeg={"pitch": 14, "bend": 15, "axis": 0}),
        kf(28, "inOutSine", body={"y": 0}, head={"pitch": 0}, torso={"pitch": 4},
           rightArm={"pitch": 0, "roll": 0}, leftArm={"pitch": 0, "roll": 0},
           rightLeg={"pitch": 0, "bend": 0, "axis": 0}, leftLeg={"pitch": 0, "bend": 0, "axis": 0}),
    ])
    anims["transform_gear3"] = make_pa_anim("transform_gear3", 28, False, 0, [
        # Thumb-bite & colossal arm inflation stance
        kf(0, "outCubic", head={"pitch": 8, "yaw": 12}, torso={"pitch": -4, "yaw": -8},
           rightArm={"pitch": -118, "yaw": -38, "roll": -12, "bend": -78, "axis": 0},
           leftArm={"pitch": 18, "roll": -20}),
        kf(14, "inOutSine", head={"pitch": -14, "yaw": 6}, torso={"pitch": -10, "yaw": -10},
           rightArm={"pitch": -92, "yaw": -18, "roll": 32, "bend": -35, "axis": 0},
           leftArm={"pitch": 24, "roll": -32}),
        kf(21, "outBack", head={"pitch": -4}, torso={"pitch": 6, "yaw": 14},
           rightArm={"pitch": -62, "roll": 48, "bend": 0, "axis": 0},
           leftArm={"pitch": 18, "roll": -26}),
        kf(28, "inOutSine", torso={"pitch": 0, "yaw": 0}, rightArm={"pitch": 0, "roll": 0}, leftArm={"pitch": 0, "roll": 0}),
    ])
    anims["transform_gear4_bounce"] = make_pa_anim("transform_gear4_bounce", 32, False, 0, [
        # Arm-bite + muscular bounce crouch + roar
        kf(0, "outCubic", body={"y": -0.1}, head={"pitch": 14, "yaw": 16},
           rightArm={"pitch": -105, "yaw": -32, "bend": -70, "axis": 0},
           leftArm={"pitch": -42, "roll": -28, "bend": -40, "axis": 0}),
        kf(14, "inBack", body={"y": -0.2}, head={"pitch": -18}, torso={"pitch": -12},
           rightArm={"pitch": -45, "roll": 55, "bend": -45, "axis": 0},
           leftArm={"pitch": -45, "roll": -55, "bend": -45, "axis": 0},
           rightLeg={"pitch": -25, "bend": 35, "axis": 0}, leftLeg={"pitch": -25, "bend": 35, "axis": 0}),
        kf(22, "outBack", body={"y": 0.25}, head={"pitch": -22}, torso={"pitch": -14},
           rightArm={"pitch": -35, "roll": 68, "bend": -35, "axis": 0},
           leftArm={"pitch": -35, "roll": -68, "bend": -35, "axis": 0},
           rightLeg={"pitch": -15, "bend": 20, "axis": 0}, leftLeg={"pitch": -15, "bend": 20, "axis": 0}),
        kf(32, "inOutSine", body={"y": 0}, head={"pitch": 0}, torso={"pitch": 4},
           rightArm={"pitch": 0, "roll": 0}, leftArm={"pitch": 0, "roll": 0},
           rightLeg={"pitch": 0, "bend": 0, "axis": 0}, leftLeg={"pitch": 0, "bend": 0, "axis": 0}),
    ])
    anims["transform_gear4_snake"] = make_pa_anim("transform_gear4_snake", 30, False, 0, [
        # Coiled serpentine guard + piercing glance
        kf(0, "outCubic", head={"pitch": 12}, torso={"pitch": 16, "yaw": -28},
           rightArm={"pitch": -78, "yaw": 25, "roll": 28, "bend": -65, "axis": 0},
           leftArm={"pitch": -56, "yaw": -22, "roll": -22, "bend": -55, "axis": 0}),
        kf(16, "outExpo", head={"pitch": -8, "yaw": 12}, torso={"pitch": 10, "yaw": 26},
           rightArm={"pitch": -88, "yaw": 8, "roll": 48, "bend": -20, "axis": 0},
           leftArm={"pitch": 34, "roll": -38, "bend": -30, "axis": 0}),
        kf(30, "inOutSine", head={"pitch": 0, "yaw": 0}, torso={"pitch": 0, "yaw": 0},
           rightArm={"pitch": 0, "roll": 0}, leftArm={"pitch": 0, "roll": 0}),
    ])
    anims["transform_gear5"] = make_pa_anim("transform_gear5", 36, False, 0, [
        # Drums of Liberation heartbeat levitation & iconic laugh pose!
        kf(0, "inOutSine", body={"y": 0.15}, head={"pitch": 20}, torso={"pitch": 18},
           rightArm={"pitch": -45, "roll": 35, "bend": -40, "axis": 0},
           leftArm={"pitch": -45, "roll": -35, "bend": -40, "axis": 0},
           rightLeg={"pitch": -22, "bend": 35, "axis": 0}, leftLeg={"pitch": 18, "bend": 30, "axis": 0}),
        kf(16, "outBack", body={"y": 0.65}, head={"pitch": -28, "roll": 8}, torso={"pitch": -18},
           rightArm={"pitch": -145, "roll": 42, "bend": -20, "axis": 0},
           leftArm={"pitch": -132, "roll": -46, "bend": -28, "axis": 0},
           rightLeg={"pitch": -38, "bend": 55, "axis": 0}, leftLeg={"pitch": 24, "bend": 38, "axis": 0}),
        kf(28, "inOutSine", body={"y": 0.45}, head={"pitch": -16, "roll": -6}, torso={"pitch": -10},
           rightArm={"pitch": -125, "roll": 36}, leftArm={"pitch": -115, "roll": -36},
           rightLeg={"pitch": -24, "bend": 36, "axis": 0}, leftLeg={"pitch": 12, "bend": 20, "axis": 0}),
        kf(36, "inOutSine", body={"y": 0}, head={"pitch": 0, "roll": 0}, torso={"pitch": 0},
           rightArm={"pitch": 0, "roll": 0}, leftArm={"pitch": 0, "roll": 0},
           rightLeg={"pitch": 0, "bend": 0, "axis": 0}, leftLeg={"pitch": 0, "bend": 0, "axis": 0}),
    ])

    # 7. Helper to generate crisp anticipation -> impact -> follow-through -> recovery attack anims
    def add_punch_anim(key, wind_torso_yaw, strike_torso_yaw, right_pitch, left_pitch, length=14, lunge_y=0.0, lunge_z=0.0, kick=False):
        hit = max(3, int(length * 0.3))
        hold = max(hit + 2, int(length * 0.65))
        if kick:
            moves = [
                kf(0, "inBack", torso={"pitch": -14, "yaw": wind_torso_yaw},
                   rightArm={"pitch": -40, "roll": 35}, leftArm={"pitch": -40, "roll": -35},
                   rightLeg={"pitch": 35, "bend": 35, "axis": 0}),
                kf(hit, "outExpo", body={"y": lunge_y, "z": lunge_z},
                   torso={"pitch": -24, "yaw": strike_torso_yaw},
                   rightArm={"pitch": 25, "roll": 45}, leftArm={"pitch": 25, "roll": -45},
                   rightLeg={"pitch": -108, "bend": 5, "axis": 0}),
                kf(hold, "inOutSine", torso={"pitch": -18, "yaw": strike_torso_yaw * 0.6},
                   rightLeg={"pitch": -88, "bend": 12, "axis": 0}),
                kf(length, "inOutSine", body={"y": 0, "z": 0}, torso={"pitch": 0, "yaw": 0},
                   rightArm={"pitch": 0, "roll": 0}, leftArm={"pitch": 0, "roll": 0},
                   rightLeg={"pitch": 0, "bend": 0, "axis": 0}),
            ]
        else:
            moves = [
                kf(0, "inBack", torso={"pitch": 6, "yaw": wind_torso_yaw},
                   rightArm={"pitch": 42, "roll": 18, "bend": -25, "axis": 0},
                   leftArm={"pitch": -24, "roll": -18, "bend": -18, "axis": 0}),
                kf(hit, "outExpo", body={"y": lunge_y, "z": lunge_z},
                   torso={"pitch": 16, "yaw": strike_torso_yaw},
                   rightArm={"pitch": right_pitch, "yaw": -8, "roll": 6, "bend": 0, "axis": 0},
                   leftArm={"pitch": left_pitch, "yaw": 8, "roll": -6, "bend": 0, "axis": 0}),
                kf(hold, "inOutSine",
                   torso={"pitch": 10, "yaw": strike_torso_yaw * 0.65},
                   rightArm={"pitch": right_pitch * 0.85, "roll": 8},
                   leftArm={"pitch": left_pitch * 0.85, "roll": -8}),
                kf(length, "inOutSine", body={"y": 0, "z": 0}, torso={"pitch": 0, "yaw": 0},
                   rightArm={"pitch": 0, "yaw": 0, "roll": 0, "bend": 0, "axis": 0},
                   leftArm={"pitch": 0, "yaw": 0, "roll": 0, "bend": 0, "axis": 0}),
            ]
        anims[key] = make_pa_anim(key, length, False, 0, moves)

    # All Ability Animations
    add_punch_anim("anim_pistol", 28, -32, -94, 24, length=12)
    add_punch_anim("anim_bazooka", 0, 0, -96, -96, length=16, lunge_z=0.15)
    add_punch_anim("anim_gatling", 20, -20, -88, -88, length=16)
    add_punch_anim("anim_rifle", 42, -46, -98, 30, length=14)
    add_punch_anim("anim_rocket", 0, 0, -108, -108, length=14, lunge_y=0.12)
    add_punch_anim("anim_red_hawk", 48, -52, -96, 36, length=18, lunge_z=0.18)
    add_punch_anim("anim_elephant_gun", 34, -36, -112, 24, length=18, lunge_y=0.14)
    add_punch_anim("anim_battle_axe", 10, -10, -120, -120, length=20, lunge_y=0.35, kick=True)
    add_punch_anim("anim_grizzly_magnum", 0, 0, -102, -102, length=20, lunge_z=0.2)
    add_punch_anim("anim_red_roc", 44, -44, -122, 32, length=22, lunge_y=0.25)
    add_punch_anim("anim_kong_gun", 36, -38, -98, 28, length=16, lunge_z=0.2)
    add_punch_anim("anim_king_kong_gun", 42, -46, -115, 36, length=24, lunge_y=0.3)
    add_punch_anim("anim_culverin", 32, -32, -92, -35, length=15)
    add_punch_anim("anim_rhino_schneider", 18, -18, 30, 30, length=18, lunge_y=0.22, kick=True)
    add_punch_anim("anim_jet_organ", 24, -24, -92, -92, length=16)
    add_punch_anim("anim_king_cobra", 46, -48, -98, 32, length=20, lunge_z=0.2)
    add_punch_anim("anim_dawn_whip", 38, -42, -45, -45, length=14, lunge_y=0.15, kick=True)
    add_punch_anim("anim_dawn_rocket", 0, 0, -112, -112, length=15, lunge_y=0.22)
    add_punch_anim("anim_star_gun", 54, -56, -96, 36, length=18, lunge_z=0.22)
    add_punch_anim("anim_gigant", 0, 0, -145, -145, length=22, lunge_y=0.4)
    add_punch_anim("anim_lightning_grab", -30, 34, -148, -40, length=18, lunge_y=0.25)
    add_punch_anim("anim_bajrang_gun", 35, -35, -162, 24, length=28, lunge_y=0.55)

    # 24 Unique Left-Click Combo Animations (4 distinct hits per form!)
    # Base: 1=Quick Jab, 2=Left Hook, 3=Whip Kick, 4=Rubber Uppercut
    add_punch_anim("combo_base_1", 22, -26, -90, 18, length=8)
    add_punch_anim("combo_base_2", -24, 28, 18, -92, length=8)
    add_punch_anim("combo_base_3", 20, -24, -25, 25, length=9, kick=True)
    add_punch_anim("combo_base_4", 34, -38, -124, 28, length=10, lunge_y=0.12)

    # Gear 2: 1=Jet Jab, 2=Jet Cross, 3=Jet Stamp Kick, 4=Mach Spin Hook
    add_punch_anim("combo_g2_1", 28, -32, -96, 28, length=6, lunge_z=0.12)
    add_punch_anim("combo_g2_2", -30, 34, 28, -96, length=6, lunge_z=0.12)
    add_punch_anim("combo_g2_3", 15, -20, 35, -35, length=7, lunge_y=0.1, kick=True)
    add_punch_anim("combo_g2_4", 46, -50, -94, -35, length=8, lunge_z=0.16)

    # Gear 3: 1=Heavy Right Slam, 2=Giant Left Sweep, 3=Titan Heel, 4=Dual Smash
    add_punch_anim("combo_g3_1", 32, -36, -108, 22, length=10)
    add_punch_anim("combo_g3_2", -34, 38, 22, -108, length=10)
    add_punch_anim("combo_g3_3", 20, -24, -40, 40, length=11, lunge_y=0.18, kick=True)
    add_punch_anim("combo_g3_4", 0, 0, -118, -118, length=12, lunge_y=0.15)

    # Gear 4 Bounce-Man: 1=Spring Jab, 2=Cannon Hook, 3=Bound Knee, 4=Piston Slam
    add_punch_anim("combo_g4b_1", 30, -34, -95, 24, length=8, lunge_y=0.08)
    add_punch_anim("combo_g4b_2", -32, 36, 24, -95, length=8, lunge_y=0.08)
    add_punch_anim("combo_g4b_3", 16, -20, 30, -30, length=9, lunge_y=0.18, kick=True)
    add_punch_anim("combo_g4b_4", 0, 0, -106, -106, length=10, lunge_z=0.18)

    # Gear 4 Snake-Man: 1=Fang Jab, 2=Viper Whip, 3=Python Cross, 4=Coiled Fang
    add_punch_anim("combo_g4s_1", 32, -36, -92, 26, length=6, lunge_z=0.14)
    add_punch_anim("combo_g4s_2", -34, 38, 26, -92, length=6, lunge_z=0.14)
    add_punch_anim("combo_g4s_3", 42, -46, -90, -82, length=7)
    add_punch_anim("combo_g4s_4", -40, 46, -86, -98, length=8, lunge_z=0.18)

    # Gear 5 Nika: 1=Toon Slap, 2=Spinning Mallet Fist, 3=Dawn Cartwheel Kick, 4=Sun-God Haymaker
    add_punch_anim("combo_g5_1", 36, -42, -98, -28, length=7, lunge_y=0.12)
    add_punch_anim("combo_g5_2", -38, 44, -28, -98, length=7, lunge_y=0.12)
    add_punch_anim("combo_g5_3", 28, -32, -120, -120, length=8, lunge_y=0.22, kick=True)
    add_punch_anim("combo_g5_4", 58, -62, -110, 38, length=10, lunge_y=0.20, lunge_z=0.20)

    for key, obj in anims.items():
        (pa_dir / f"{key}.json").write_text(json.dumps(obj, indent=2), encoding="utf-8")


# ---------------------------------------------------------------------------
# Sound Synthesizer (.wav -> .ogg via ffmpeg)
# ---------------------------------------------------------------------------
def synth_ogg(path: Path, duration: float, fn):
    path.parent.mkdir(parents=True, exist_ok=True)
    sr = 22050
    n = int(sr * duration)
    wav_path = path.with_suffix(".wav")
    with wave.open(str(wav_path), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(sr)
        frames = bytearray()
        for i in range(n):
            t = i / sr
            val = max(-0.95, min(0.95, fn(t, duration)))
            frames.extend(struct.pack("<h", int(val * 32767)))
        wf.writeframes(bytes(frames))
    subprocess.run(
        ["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav_path), "-c:a", "libvorbis", "-q:a", "3", str(path)],
        check=True
    )
    wav_path.unlink(missing_ok=True)


def build_sounds():
    sdir = ASSETS / "sounds"
    sdir.mkdir(parents=True, exist_ok=True)
    # 1. rubber_stretch: elastic rising twang
    synth_ogg(sdir / "rubber_stretch.ogg", 0.28, lambda t, d: math.sin(2 * math.pi * (140 + 380 * (t / d)) * t) * math.exp(-3.5 * t) * 0.6)
    # 2. rubber_snap: snappy whip crack
    synth_ogg(sdir / "rubber_snap.ogg", 0.22, lambda t, d: (math.sin(2 * math.pi * (420 * math.exp(-8 * t)) * t) + 0.35 * math.sin(2 * math.pi * 190 * t)) * math.exp(-10 * t) * 0.75)
    # 3. haki_clash: metallic resonant ring + sub bass
    synth_ogg(sdir / "haki_clash.ogg", 0.45, lambda t, d: (math.sin(2 * math.pi * 92 * t) * math.exp(-5 * t) * 0.55 + math.sin(2 * math.pi * 680 * t) * math.exp(-9 * t) * 0.35))
    # 4. gear2_steam: pressurized jet hiss
    synth_ogg(sdir / "gear2_steam.ogg", 0.55, lambda t, d: (math.sin(2 * math.pi * 110 * t) * 0.25 + math.sin(t * 9731.0) * 0.35) * math.sin(math.pi * t / d) * 0.5)
    # 5. gear3_inflate: deep balloon expansion swell
    synth_ogg(sdir / "gear3_inflate.ogg", 0.55, lambda t, d: math.sin(2 * math.pi * (75 + 90 * (t / d)) * t) * math.sin(math.pi * t / d) * 0.7)
    # 6. gear4_bounce: deep rubber boing drum
    synth_ogg(sdir / "gear4_bounce.ogg", 0.42, lambda t, d: math.sin(2 * math.pi * (88 + 45 * math.sin(18 * t)) * t) * math.exp(-4.5 * t) * 0.75)
    # 7. gear5_drums: Drums of Liberation double heartbeat ("DOOM-dut-DA-DA")
    def drums(t, d):
        hits = [(0.0, 72.0), (0.16, 94.0), (0.34, 76.0), (0.48, 108.0)]
        v = 0.0
        for ht, freq in hits:
            if t >= ht:
                dt = t - ht
                v += math.sin(2 * math.pi * freq * math.exp(-3 * dt) * dt) * math.exp(-11 * dt) * 0.75
        return v
    synth_ogg(sdir / "gear5_drums.ogg", 0.75, drums)
    # 8. heavy_impact: earth-shattering sub thud
    synth_ogg(sdir / "heavy_impact.ogg", 0.50, lambda t, d: (math.sin(2 * math.pi * (110 * math.exp(-6 * t) + 38) * t) * 0.8 + math.sin(t * 4123.0) * 0.25) * math.exp(-6.5 * t))
    # 9. lightning_crackle: sharp electric snap
    synth_ogg(sdir / "lightning_crackle.ogg", 0.45, lambda t, d: (math.sin(t * 14321.0) * 0.5 + math.sin(2 * math.pi * 520 * t) * 0.35) * math.exp(-7 * t))
    # 10. fruit_eat: mystic chime swallow
    synth_ogg(sdir / "fruit_eat.ogg", 0.50, lambda t, d: (math.sin(2 * math.pi * 330 * t) + 0.6 * math.sin(2 * math.pi * 495 * t)) * math.exp(-5 * t) * 0.5)

    sounds_json = {
        name: {"sounds": [f"grandlinefruits:{name}"]}
        for name in [
            "rubber_stretch", "rubber_snap", "haki_clash", "gear2_steam",
            "gear3_inflate", "gear4_bounce", "gear5_drums", "heavy_impact",
            "lightning_crackle", "fruit_eat"
        ]
    }
    (ASSETS / "sounds.json").write_text(json.dumps(sounds_json, indent=2), encoding="utf-8")


# ---------------------------------------------------------------------------
# Item JSONs, Lang, Recipes, Loot
# ---------------------------------------------------------------------------
def build_jsons_and_lang():
    (ASSETS / "models/item").mkdir(parents=True, exist_ok=True)
    (ASSETS / "lang").mkdir(parents=True, exist_ok=True)
    (DATA / "recipes").mkdir(parents=True, exist_ok=True)

    # Note: Both items also use GeckoLib BlockEntityWithoutLevelRenderer for 3D in-hand/world rendering,
    # and clean item icons as fallback/GUI sprite!
    (ASSETS / "models/item/gum_gum_fruit.json").write_text(json.dumps({
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "grandlinefruits:item/gum_gum_fruit"}
    }, indent=2))
    (ASSETS / "models/item/straw_hat.json").write_text(json.dumps({
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "grandlinefruits:item/straw_hat"}
    }, indent=2))

    lang = {
        "itemGroup.grandlinefruits": "Grand Line: Devil Fruits",
        "item.grandlinefruits.gum_gum_fruit": "Gomu Gomu no Mi (Hito Hito no Mi, Model: Nika)",
        "item.grandlinefruits.straw_hat": "Luffy's Straw Hat",
        "entity.grandlinefruits.rubber_attack": "Rubber Strike",
        "key.categories.grandlinefruits": "Grand Line: Devil Fruits",
        "key.grandlinefruits.transform": "Transform Gear (J)",
        "key.grandlinefruits.ability_r": "Ability 1 (R)",
        "key.grandlinefruits.ability_g": "Ability 2 (G)",
        "key.grandlinefruits.ability_z": "Ability 3 (Z)",
        "key.grandlinefruits.ability_c": "Ability 4 (C)",
        "key.grandlinefruits.ability_x": "Ability 5 (X)",
        "message.grandlinefruits.ate_fruit": "Your body surges with the power of the Gum-Gum / Sun God Nika Fruit! Press J to shift Gears!",
        "message.grandlinefruits.no_fruit": "You haven't eaten the Gum-Gum Fruit yet!"
    }
    (ASSETS / "lang/en_us.json").write_text(json.dumps(lang, indent=2), encoding="utf-8")

    # Survival crafting recipes so players can obtain both in Survival immediately if desired
    (DATA / "recipes/straw_hat.json").write_text(json.dumps({
        "type": "minecraft:crafting_shaped",
        "pattern": ["WWW", "WRW", "   "],
        "key": {
            "W": {"item": "minecraft:wheat"},
            "R": {"item": "minecraft:red_wool"}
        },
        "result": {"item": "grandlinefruits:straw_hat", "count": 1}
    }, indent=2))
    (DATA / "recipes/gum_gum_fruit.json").write_text(json.dumps({
        "type": "minecraft:crafting_shaped",
        "pattern": ["ADA", "DGD", "ADA"],
        "key": {
            "A": {"item": "minecraft:amethyst_shard"},
            "D": {"item": "minecraft:purple_dye"},
            "G": {"item": "minecraft:enchanted_golden_apple"}
        },
        "result": {"item": "grandlinefruits:gum_gum_fruit", "count": 1}
    }, indent=2))


def main():
    paint_gum_gum_icon(ASSETS / "textures/item/gum_gum_fruit.png")
    paint_gum_gum_3d_sheet(ASSETS / "textures/entity/gum_gum_fruit_3d.png")
    paint_straw_hat_icon(ASSETS / "textures/item/straw_hat.png")
    paint_straw_hat_armor_sheet(ASSETS / "textures/armor/straw_hat.png")
    paint_rubber_attack_sheet(ASSETS / "textures/entity/rubber_attack.png")
    paint_vfx_ring(ASSETS / "textures/misc/vfx_ring.png")
    paint_white_tex(ASSETS / "textures/misc/white.png")

    (ASSETS / "geo").mkdir(parents=True, exist_ok=True)
    (ASSETS / "geo/gum_gum_fruit.geo.json").write_text(json.dumps(build_gum_gum_geo(), indent=2))
    (ASSETS / "geo/straw_hat.geo.json").write_text(json.dumps(build_straw_hat_geo(), indent=2))
    (ASSETS / "geo/rubber_attack.geo.json").write_text(json.dumps(build_rubber_attack_geo(), indent=2))

    write_gecko_animations()
    build_all_player_animations()
    build_sounds()
    build_jsons_and_lang()
    print("Generated all textures, 3D GeckoLib models, PlayerAnimator animations, OGG sounds, and JSONs!")


if __name__ == "__main__":
    main()
