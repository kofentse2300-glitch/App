#!/usr/bin/env python3
"""
Procedural asset generator for Grand Line: Devil Fruits (Forge 1.20.1 / GeckoLib 4.4.9).
Generates:
  - Sculpted 128x128 RGBA textures (Gum-Gum/Nika Fruit with S-scroll swirls, woven Straw Hat
    with crimson ribbon & Buggy stitches, 16x16 white VFX sheet) using pure-Python zlib PNG.
  - Sculpted multi-segment GeckoLib 1.12.0 .geo.json models (rounded non-blocky silhouettes).
  - GeckoLib .animation.json files (gentle idle, sprint tilt, hat-hold tilt).
  - Item display models (builtin/entity with calibrated GUI/hand/ground transforms).
  - en_us.json localization table.
"""
import json
import math
import os
import random
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "devilfruitsmod"


# ---------------------------------------------------------------------------
# Pure-Python RGBA PNG writer
# ---------------------------------------------------------------------------
class Canvas:
    def __init__(self, w: int, h: int, fill=(0, 0, 0, 255)):
        self.w = w
        self.h = h
        self.buf = bytearray(w * h * 4)
        r, g, b, a = fill
        row = bytes([r, g, b, a]) * w
        for y in range(h):
            self.buf[y * w * 4 : (y + 1) * w * 4] = row

    def set(self, x: int, y: int, rgba):
        if 0 <= x < self.w and 0 <= y < self.h:
            i = (y * self.w + x) * 4
            self.buf[i] = max(0, min(255, int(rgba[0])))
            self.buf[i + 1] = max(0, min(255, int(rgba[1])))
            self.buf[i + 2] = max(0, min(255, int(rgba[2])))
            self.buf[i + 3] = max(0, min(255, int(rgba[3])))

    def get(self, x: int, y: int):
        x = max(0, min(self.w - 1, x))
        y = max(0, min(self.h - 1, y))
        i = (y * self.w + x) * 4
        return (self.buf[i], self.buf[i + 1], self.buf[i + 2], self.buf[i + 3])

    def blend(self, x: int, y: int, rgba, alpha: float):
        if not (0 <= x < self.w and 0 <= y < self.h):
            return
        t = max(0.0, min(1.0, alpha))
        or_, og, ob, oa = self.get(x, y)
        nr = or_ * (1 - t) + rgba[0] * t
        ng = og * (1 - t) + rgba[1] * t
        nb = ob * (1 - t) + rgba[2] * t
        na = max(oa, rgba[3])
        self.set(x, y, (nr, ng, nb, na))

    def save(self, path: Path):
        path.parent.mkdir(parents=True, exist_ok=True)
        raw = bytearray()
        stride = self.w * 4
        for y in range(self.h):
            raw.append(0)  # filter type None
            raw.extend(self.buf[y * stride : (y + 1) * stride])

        def chunk(tag: bytes, data: bytes) -> bytes:
            crc = zlib.crc32(tag + data) & 0xFFFFFFFF
            return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", crc)

        ihdr = struct.pack(">IIBBBBB", self.w, self.h, 8, 6, 0, 0, 0)
        png = (
            b"\x89PNG\r\n\x1a\n"
            + chunk(b"IHDR", ihdr)
            + chunk(b"IDAT", zlib.compress(bytes(raw), 9))
            + chunk(b"IEND", b"")
        )
        path.write_bytes(png)


def lerp(a, b, t):
    return a + (b - a) * t


def lerp_rgb(c1, c2, t):
    t = max(0.0, min(1.0, t))
    return (lerp(c1[0], c2[0], t), lerp(c1[1], c2[1], t), lerp(c1[2], c2[2], t), 255)


def sample_ramp(ramp, t):
    t = max(0.0, min(1.0, t))
    scaled = t * (len(ramp) - 1)
    idx = min(len(ramp) - 2, int(scaled))
    frac = scaled - idx
    return lerp_rgb(ramp[idx], ramp[idx + 1], frac)


def face_uv_box(u, v, w, h, top_uv=None, bot_uv=None):
    top = top_uv if top_uv else (u, v, w, h)
    bot = bot_uv if bot_uv else (u, v, w, h)
    return {
        "north": {"uv": [u, v], "uv_size": [w, h]},
        "east": {"uv": [u, v], "uv_size": [w, h]},
        "south": {"uv": [u, v], "uv_size": [w, h]},
        "west": {"uv": [u, v], "uv_size": [w, h]},
        "up": {"uv": [top[0], top[1]], "uv_size": [top[2], top[3]]},
        "down": {"uv": [bot[0], bot[1]], "uv_size": [bot[2], bot[3]]},
    }


def r3(v):
    return round(float(v), 3)


def make_cube(origin, size, uv, pivot=None, rotation=None, inflate=0.0):
    c = {
        "origin": [r3(x) for x in origin],
        "size": [r3(x) for x in size],
        "uv": uv,
    }
    if inflate != 0.0:
        c["inflate"] = r3(inflate)
    if pivot is not None:
        c["pivot"] = [r3(x) for x in pivot]
    if rotation is not None:
        c["rotation"] = [r3(x) for x in rotation]
    return c


# ---------------------------------------------------------------------------
# 1. Gum-Gum / Hito Hito no Mi, Model: Nika Texture (128x128)
# ---------------------------------------------------------------------------
# UV regions:
#   (0, 0, 64, 64)    - Primary violet rind with tiled swirling Devil Fruit S-scrolls
#   (64, 0, 64, 64)   - Upper sunlit sunlit-lilac rind & single hero S-scroll medallion
#   (0, 64, 64, 64)   - Lower deep indigo-plum shaded rind with swirls
#   (64, 64, 32, 32)  - Raised spiral emblem medallion (close-up crisp swirl)
#   (96, 64, 32, 32)  - Mossy emerald-chartreuse striated stem
#   (64, 96, 32, 32)  - Dark olive/plum recessed calyx collar
#   (96, 96, 32, 32)  - Stem curled tip (bright warm green + faint gold glint)
def draw_spiral_field(canvas, x0, y0, size, ramp, centers, scale=1.0, seed=7):
    rng = random.Random(seed)
    for dy in range(size):
        for dx in range(size):
            u = dx / float(size)
            v = dy / float(size)
            # Soft directional form lighting (top-left warm light)
            lit = 0.52 + 0.18 * (1.0 - v) + 0.10 * (0.5 - abs(u - 0.35))
            # Subtle organic skin grain
            grain = (math.sin(dx * 1.7 + dy * 0.9) * math.cos(dx * 0.6 - dy * 1.4)) * 0.03
            lit += grain + rng.uniform(-0.015, 0.015)

            # Evaluate nearest Devil Fruit S-scroll spiral groove
            best_groove = 0.0
            best_rim = 0.0
            for cx, cy, rad, turns, phase in centers:
                px = (dx - cx) / rad
                py = (dy - cy) / rad
                dist = math.hypot(px, py)
                if dist < 1.05:
                    ang = math.atan2(py, px)
                    # Logarithmic/Archimedean spiral wave
                    wave = math.sin((dist * turns * math.pi * 2.0) - ang * 1.0 + phase)
                    env = math.sin(min(1.0, dist / 1.02) * math.pi)
                    env = max(0.0, env)
                    if wave > 0.32:
                        g = ((wave - 0.32) / 0.68) * env
                        best_groove = max(best_groove, g)
                    elif wave < -0.45:
                        rm = ((-wave - 0.45) / 0.55) * env
                        best_rim = max(best_rim, rm)
                    # Crisp outer S-tail hook notch
                    if 0.72 < dist < 0.94 and 0.15 < ang < 1.1:
                        best_groove = max(best_groove, 0.55)

            val = lit - best_groove * 0.46 + best_rim * 0.24
            col = sample_ramp(ramp, val * scale)
            # Deep crisp plum crease line on darkest groove core
            if best_groove > 0.68:
                col = lerp_rgb(col, (34, 12, 66), (best_groove - 0.68) * 1.9)
            elif best_rim > 0.62:
                col = lerp_rgb(col, (230, 198, 255), (best_rim - 0.62) * 0.75)
            canvas.set(x0 + dx, y0 + dy, col)


def generate_gum_gum_texture():
    c = Canvas(128, 128, (94, 46, 156, 255))
    violet_mid = [
        (38, 15, 72),
        (72, 30, 124),
        (114, 54, 182),
        (158, 92, 224),
        (206, 148, 248),
        (238, 212, 255),
    ]
    violet_top = [
        (54, 24, 96),
        (96, 44, 158),
        (138, 76, 206),
        (184, 120, 240),
        (224, 178, 255),
        (250, 236, 255),
    ]
    violet_bot = [
        (24, 8, 48),
        (48, 18, 88),
        (80, 34, 138),
        (118, 58, 184),
        (158, 96, 218),
    ]

    mid_centers = [
        (16, 16, 15, 2.3, 0.2),
        (48, 16, 15, 2.3, 2.1),
        (32, 36, 16, 2.4, 4.0),
        (14, 50, 14, 2.2, 1.3),
        (50, 50, 14, 2.2, 3.4),
    ]
    draw_spiral_field(c, 0, 0, 64, violet_mid, mid_centers, seed=11)
    draw_spiral_field(c, 64, 0, 64, violet_top, mid_centers, seed=17)
    draw_spiral_field(c, 0, 64, 64, violet_bot, mid_centers, seed=23)

    # Single hero medallion swirl (64, 64, 32, 32)
    draw_spiral_field(
        c, 64, 64, 32, violet_top, [(16, 16, 14.5, 2.6, 0.5)], seed=31
    )
    # Darken outer border of medallion for crisp silhouette
    for dy in range(32):
        for dx in range(32):
            d = math.hypot(dx - 15.5, dy - 15.5)
            if d > 13.0:
                c.blend(64 + dx, 64 + dy, (42, 16, 78, 255), min(1.0, (d - 13.0) / 3.0))

    # Emerald striated stem (96, 64, 32, 32)
    stem_ramp = [
        (26, 68, 28),
        (52, 114, 44),
        (88, 164, 62),
        (134, 206, 86),
        (182, 232, 126),
    ]
    for dy in range(32):
        for dx in range(32):
            u = dx / 31.0
            v = dy / 31.0
            # Cylindrical shading + twisted vertical fiber ridges
            cyl = math.sin(u * math.pi)
            ridge = 0.5 + 0.5 * math.sin((dx * 1.1 + dy * 0.45))
            val = 0.22 + cyl * 0.52 + ridge * 0.20 + (1.0 - v) * 0.08
            c.set(96 + dx, 64 + dy, sample_ramp(stem_ramp, val))

    # Calyx collar (64, 96, 32, 32)
    calyx_ramp = [
        (22, 42, 24),
        (40, 74, 34),
        (68, 112, 46),
        (98, 144, 64),
    ]
    for dy in range(32):
        for dx in range(32):
            d = math.hypot(dx - 15.5, dy - 15.5) / 16.0
            val = 0.15 + (1.0 - min(1.0, d)) * 0.65 + 0.15 * math.sin(dx * 0.9)
            c.set(64 + dx, 96 + dy, sample_ramp(calyx_ramp, val))

    # Stem tip (96, 96, 32, 32)
    for dy in range(32):
        for dx in range(32):
            d = math.hypot(dx - 15.5, dy - 15.5) / 16.0
            val = 0.35 + (1.0 - min(1.0, d)) * 0.65
            c.set(96 + dx, 96 + dy, sample_ramp(stem_ramp, val))

    c.save(ASSETS / "textures" / "item" / "gum_gum_fruit.png")


# ---------------------------------------------------------------------------
# 2. Gum-Gum Fruit Sculpted 3D Geo Model (1.12.0)
# ---------------------------------------------------------------------------
def generate_gum_gum_geo():
    body_cubes = []
    cy = 5.4  # center height in model units

    uv_mid = face_uv_box(
        4, 4, 56, 56, top_uv=(68, 4, 56, 56), bot_uv=(4, 68, 56, 56)
    )
    uv_top = face_uv_box(68, 4, 56, 56)
    uv_bot = face_uv_box(4, 68, 56, 56)
    uv_med = face_uv_box(66, 66, 28, 28)

    # Inner solid core
    body_cubes.append(make_cube([-3.6, cy - 3.4, -3.6], [7.2, 6.8, 7.2], uv_mid))

    # 8 overlapping rotated radial sculpted slices to create a lush rounded sphere
    # (far rounder and smoother than any cube!)
    rings = [
        # (y_off, half_h, radius, uv)
        (0.0, 2.05, 4.45, uv_mid),
        (1.65, 1.45, 3.85, uv_top),
        (2.85, 0.95, 2.75, uv_top),
        (3.55, 0.55, 1.55, uv_top),
        (-1.65, 1.45, 3.85, uv_bot),
        (-2.85, 0.95, 2.65, uv_bot),
        (-3.50, 0.50, 1.45, uv_bot),
    ]
    for y_off, hh, rad, uv in rings:
        # 4 overlapped bars rotated at 0, 22.5, 45, 67.5 deg -> 16-sided smooth contour!
        chord = rad * 0.42
        for k in range(4):
            ang = k * 45.0
            body_cubes.append(
                make_cube(
                    [-rad, cy + y_off - hh, -chord],
                    [rad * 2.0, hh * 2.0, chord * 2.0],
                    uv,
                    pivot=[0, cy + y_off, 0],
                    rotation=[0, ang, 0],
                )
            )
            body_cubes.append(
                make_cube(
                    [-chord, cy + y_off - hh, -rad],
                    [chord * 2.0, hh * 2.0, rad * 2.0],
                    uv,
                    pivot=[0, cy + y_off, 0],
                    rotation=[0, ang, 0],
                )
            )

    # Raised embossed swirl medallions hugging the fruit surface via radial spoke bones (guaranteed tangent!)
    med_bones = []
    for i in range(6):
        ang_deg = i * 60.0 + 15.0
        med_bones.append({
            "name": f"med_eq_{i}",
            "parent": "fruit_body",
            "pivot": [0, cy, 0],
            "rotation": [0, r3(ang_deg), 0],
            "cubes": [make_cube([-1.3, cy - 1.3, 4.18], [2.6, 2.6, 0.42], uv_med)],
        })
    for i in range(4):
        ang_deg = i * 90.0 + 45.0
        med_bones.append({
            "name": f"med_up_{i}",
            "parent": "fruit_body",
            "pivot": [0, cy, 0],
            "rotation": [0, r3(ang_deg), 0],
            "cubes": [make_cube([-1.05, cy - 1.05, 3.82], [2.1, 2.1, 0.40], uv_med, pivot=[0, cy, 0], rotation=[34, 0, 0])],
        })

    # Stem & calyx
    uv_calyx = face_uv_box(66, 98, 28, 28)
    uv_stem = face_uv_box(98, 66, 28, 28, top_uv=(98, 98, 28, 28))
    uv_tip = face_uv_box(98, 98, 28, 28)

    stem_cubes = []
    # 4-petal recessed green calyx crown at top
    for k in range(2):
        stem_cubes.append(
            make_cube(
                [-1.35, cy + 3.85, -1.35],
                [2.7, 0.65, 2.7],
                uv_calyx,
                pivot=[0, cy + 4.1, 0],
                rotation=[0, k * 45.0, 0],
            )
        )
    # Iconic gracefully curled S-scroll stem rising and spiraling sideways!
    stem_segs = [
        # (x, y, z, rx, rz, w, h)
        (0.0, cy + 4.3, 0.0, 0, -8, 1.15, 1.4),
        (0.25, cy + 5.4, 0.0, 4, -22, 0.98, 1.4),
        (0.85, cy + 6.4, 0.05, 6, -48, 0.86, 1.4),
        (1.80, cy + 7.1, 0.08, 4, -84, 0.76, 1.35),
        (2.85, cy + 7.0, 0.06, 0, -132, 0.68, 1.2),
        (3.35, cy + 6.2, 0.02, -4, -188, 0.58, 1.05),
        (2.90, cy + 5.5, 0.0, -4, -245, 0.50, 0.85),
    ]
    for idx, (sx, sy, sz, rx, rz, sw, sh) in enumerate(stem_segs):
        uv = uv_tip if idx == len(stem_segs) - 1 else uv_stem
        stem_cubes.append(
            make_cube(
                [sx - sw * 0.5, sy - 0.1, sz - sw * 0.5],
                [sw, sh, sw],
                uv,
                pivot=[sx, sy, sz],
                rotation=[rx, 0, rz],
            )
        )

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": "geometry.gum_gum_fruit",
                    "texture_width": 128,
                    "texture_height": 128,
                    "visible_bounds_width": 2.0,
                    "visible_bounds_height": 2.0,
                    "visible_bounds_offset": [0, 0.5, 0],
                },
                "bones": [
                    {"name": "root", "pivot": [0, 0, 0]},
                    {
                        "name": "fruit_body",
                        "parent": "root",
                        "pivot": [0, cy, 0],
                        "cubes": body_cubes,
                    },
                    {
                        "name": "stem",
                        "parent": "fruit_body",
                        "pivot": [0, cy + 4.1, 0],
                        "cubes": stem_cubes,
                    },
                    *med_bones,
                ],
            }
        ],
    }
    p = ASSETS / "geo" / "gum_gum_fruit.geo.json"
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(geo, separators=(",", ":")))

    anim = {
        "format_version": "1.8.0",
        "animations": {
            "idle": {
                "loop": True,
                "animation_length": 2.4,
                "bones": {
                    "fruit_body": {
                        "position": {
                            "0.0": [0, 0.0, 0],
                            "1.2": [0, 0.55, 0],
                            "2.4": [0, 0.0, 0],
                        },
                        "rotation": {
                            "0.0": [0, 0, -2.0],
                            "1.2": [2.0, 0, 2.0],
                            "2.4": [0, 0, -2.0],
                        },
                    },
                    "stem": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "1.2": [0, 0, -5.0],
                            "2.4": [0, 0, 0],
                        }
                    },
                },
            }
        },
    }
    ap = ASSETS / "animations" / "gum_gum_fruit.animation.json"
    ap.parent.mkdir(parents=True, exist_ok=True)
    ap.write_text(json.dumps(anim, separators=(",", ":")))


# ---------------------------------------------------------------------------
# 3. 3D Straw Hat Texture (128x128) & Sculpted Geo Model
# ---------------------------------------------------------------------------
# UV regions:
#   (0, 0, 64, 64)    - Top woven straw brim (radial/braided concentric golden bands)
#   (64, 0, 64, 64)   - Domed woven straw crown (tighter warm golden braid)
#   (0, 64, 64, 64)   - Underside of brim (warmer shaded amber AO straw)
#   (64, 64, 64, 32)  - Crimson scarlet cloth ribbon (rich folds + fine stitch edge)
#   (64, 96, 32, 32)  - Crown top patch with subtle Buggy 3 stitched cross-scars
#   (96, 96, 32, 32)  - Braided brown leather chin cord & knot
def draw_straw_weave(canvas, x0, y0, size, ramp, seed=42, concentric=True, ao_edge=False):
    rng = random.Random(seed)
    for dy in range(size):
        for dx in range(size):
            u = dx / float(size)
            v = dy / float(size)
            if concentric:
                # Braided horizontal rows (runs radially along angled brim wedges)
                row = math.sin(v * math.pi * 16.0)
                weave = math.sin((u * 14.0 + (dy // 4) * 1.1) * math.pi)
                band_jitter = math.sin((dy // 4) * 3.7 + seed) * 0.06
            else:
                row = math.sin(v * math.pi * 12.0)
                weave = math.sin((u * 12.0 + (dy // 5) * 1.3) * math.pi)
                band_jitter = math.cos((dy // 5) * 2.9 + seed) * 0.06

            val = 0.56 + row * 0.14 + weave * 0.12 + band_jitter + rng.uniform(-0.04, 0.04)
            # Soft gradient from inner (v=0) to outer brim (v=1)
            if ao_edge:
                if v < 0.22:
                    val -= (0.22 - v) * 1.35  # deep AO tuck next to ribbon/head
                elif v > 0.86:
                    val -= (v - 0.86) * 0.75  # subtle rolled outer rim edge
            col = sample_ramp(ramp, val)
            canvas.set(x0 + dx, y0 + dy, col)


def generate_straw_hat_texture():
    c = Canvas(128, 128, (226, 178, 72, 255))
    straw_bright = [
        (132, 86, 22),
        (178, 124, 34),
        (218, 168, 56),
        (240, 202, 92),
        (252, 228, 146),
        (255, 244, 194),
    ]
    straw_crown = [
        (118, 74, 18),
        (164, 112, 30),
        (206, 156, 50),
        (232, 192, 82),
        (248, 220, 134),
    ]
    straw_under = [
        (78, 48, 14),
        (114, 72, 20),
        (152, 102, 30),
        (184, 132, 44),
    ]
    draw_straw_weave(c, 0, 0, 64, straw_bright, seed=101, concentric=True, ao_edge=True)
    draw_straw_weave(c, 64, 0, 64, straw_crown, seed=202, concentric=False, ao_edge=False)
    draw_straw_weave(c, 0, 64, 64, straw_under, seed=303, concentric=True, ao_edge=True)

    # Crimson ribbon (64, 64, 64, 32)
    red_ramp = [
        (92, 10, 18),
        (146, 18, 28),
        (194, 28, 40),
        (224, 48, 58),
        (242, 84, 88),
    ]
    rng = random.Random(404)
    for dy in range(32):
        v = dy / 31.0
        for dx in range(64):
            u = dx / 63.0
            # Soft cylindrical highlight along middle-upper band + delicate fabric folds
            fold = math.sin(u * math.pi * 6.0 + v * 1.4) * 0.11
            grain = math.sin(dx * 1.9) * math.sin(dy * 2.1) * 0.03
            shade = 0.34 + math.sin(v * math.pi) * 0.42 + fold + grain + rng.uniform(-0.02, 0.02)
            # Subtle seam darkening at top and bottom hem
            if dy <= 2 or dy >= 29:
                shade -= 0.28
            # Tiny stitched hem thread every 4 px
            if (dy == 3 or dy == 28) and (dx % 4 in (0, 1)):
                shade += 0.12
            c.set(64 + dx, 64 + dy, sample_ramp(red_ramp, shade))

    # Crown top with subtle stitched Buggy scars (64, 96, 32, 32)
    draw_straw_weave(c, 64, 96, 32, straw_bright, seed=505, concentric=False, ao_edge=False)
    stitch_col = (72, 42, 20, 255)
    for line_x in (10, 16, 22):
        for dy in range(8, 24):
            ox = int(round(math.sin((dy - 8) * 0.2) * 1.2))
            c.blend(64 + line_x + ox, 96 + dy, stitch_col, 0.82)
            if dy % 4 == 0:
                c.blend(64 + line_x + ox - 1, 96 + dy, (52, 28, 12, 255), 0.72)
                c.blend(64 + line_x + ox + 1, 96 + dy, (52, 28, 12, 255), 0.72)

    # Braided brown leather chin cord (96, 96, 32, 32)
    cord_ramp = [(66, 38, 18), (104, 62, 30), (138, 86, 44), (168, 112, 62)]
    for dy in range(32):
        for dx in range(32):
            tw = 0.5 + 0.5 * math.sin((dx + dy * 1.5) * 1.4)
            c.set(96 + dx, 96 + dy, sample_ramp(cord_ramp, 0.25 + tw * 0.65))

    c.save(ASSETS / "textures" / "armor" / "straw_hat.png")


def generate_straw_hat_geo():
    hat_cubes = []
    # Player head occupies x:[-4,4], y:[24,32], z:[-4,4], pivot at [0, 24, 0]
    brim_y = 30.15

    uv_brim = face_uv_box(
        4, 4, 56, 56, top_uv=(4, 4, 56, 56), bot_uv=(4, 68, 56, 56)
    )
    uv_crown = face_uv_box(68, 4, 56, 56)
    uv_crown_top = face_uv_box(66, 98, 28, 28)
    uv_ribbon = face_uv_box(66, 66, 60, 28)
    uv_cord = face_uv_box(98, 98, 28, 28)

    # 1. 16-segment wide circular sculpted brim via radial spoke bones (downward slope mathematically verified)
    spoke_bones = []
    n_brim = 16
    inner_r = 4.30
    outer_r = 11.15
    seg_len = outer_r - inner_r + 0.25
    seg_w = 2.0 * math.pi * outer_r / n_brim + 0.48
    for i in range(n_brim):
        ang_deg = i * (360.0 / n_brim)
        ar = math.radians(ang_deg)
        # Classic subtle Luffy front/back brim dip (symmetric under sign flip)
        front_dip = math.cos(ar * 2.0) * 3.0
        pitch = 10.5 + front_dip  # positive = downward outward -> rotX_json = -pitch
        drop = math.sin(math.radians(pitch)) * (outer_r - inner_r)
        reach = inner_r + math.cos(math.radians(pitch)) * (outer_r - inner_r)
        spoke_bones.append({
            "name": f"brim_{i}",
            "parent": "hat_mesh",
            "pivot": [0, r3(brim_y), 0],
            "rotation": [0, r3(ang_deg), 0],
            "cubes": [
                make_cube(
                    [-seg_w * 0.5, brim_y - 0.42, inner_r - 0.15],
                    [seg_w, 0.84, seg_len],
                    uv_brim,
                    pivot=[0, brim_y, inner_r],
                    rotation=[-pitch, 0, 0],
                ),
                # Soft rolled outer rim lip hugging the outer edge
                make_cube(
                    [-seg_w * 0.50, brim_y - drop - 0.42, reach - 0.45],
                    [seg_w * 1.00, 0.72, 1.05],
                    uv_brim,
                    pivot=[0, brim_y - drop, reach],
                    rotation=[-(pitch + 16.0), 0, 0],
                ),
            ],
        })

    # 2. Inner crisp crimson cloth ribbon band (12 spoke segments hugging the crown base)
    n_rib = 12
    rib_r = 5.06
    rib_w = 2.0 * math.pi * rib_r / n_rib + 0.52
    for i in range(n_rib):
        ang_deg = i * (360.0 / n_rib)
        spoke_bones.append({
            "name": f"ribbon_{i}",
            "parent": "hat_mesh",
            "pivot": [0, r3(brim_y), 0],
            "rotation": [0, r3(ang_deg), 0],
            "cubes": [
                make_cube(
                    [-rib_w * 0.5, brim_y + 0.12, rib_r - 0.42],
                    [rib_w, 2.05, 0.84],
                    uv_ribbon,
                    pivot=[0, brim_y + 1.1, rib_r],
                    rotation=[-4.5, 0, 0],
                )
            ],
        })
    # Neat folded ribbon knot seam at the back (+Z is south/back on worn helmet)
    hat_cubes.append(
        make_cube(
            [-1.15, brim_y + 0.35, rib_r - 0.08],
            [2.3, 1.68, 0.62],
            uv_ribbon,
            pivot=[0, brim_y + 1.15, rib_r],
            rotation=[-4.5, 0, 0],
        )
    )

    # 3. Sculpted smooth rounded multi-tier domed crown (rises from y=30.3 to y=36.0)
    crown_tiers = [
        # (y_bottom, height, radius, uv)
        (brim_y + 0.15, 2.1, 4.92, uv_crown),
        (brim_y + 2.05, 1.45, 4.55, uv_crown),
        (brim_y + 3.25, 1.15, 3.85, uv_crown),
        (brim_y + 4.15, 0.85, 2.85, uv_crown_top),
        (brim_y + 4.75, 0.58, 1.72, uv_crown_top),
    ]
    for yb, ch, rad, uv in crown_tiers:
        chord = rad * 0.42
        for k in range(3):
            ang = k * 30.0
            hat_cubes.append(
                make_cube(
                    [-rad, yb, -chord],
                    [rad * 2.0, ch, chord * 2.0],
                    uv,
                    pivot=[0, yb, 0],
                    rotation=[0, ang, 0],
                )
            )
            hat_cubes.append(
                make_cube(
                    [-chord, yb, -rad],
                    [chord * 2.0, ch, rad * 2.0],
                    uv,
                    pivot=[0, yb, 0],
                    rotation=[0, ang, 0],
                )
            )

    # 4. Subtle hanging brown chin-cord tucked neatly behind/along the jawline
    cord_cubes = [
        make_cube([-4.55, 24.4, 0.6], [0.42, 5.5, 0.42], uv_cord, pivot=[-4.35, 29.8, 0.8], rotation=[16, 0, -5]),
        make_cube([4.13, 24.4, 0.6], [0.42, 5.5, 0.42], uv_cord, pivot=[4.35, 29.8, 0.8], rotation=[16, 0, 5]),
        make_cube([-4.05, 24.2, 2.3], [8.1, 0.42, 0.42], uv_cord, pivot=[0, 24.4, 2.5], rotation=[18, 0, 0]),
    ]

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": "geometry.straw_hat",
                    "texture_width": 128,
                    "texture_height": 128,
                    "visible_bounds_width": 2.5,
                    "visible_bounds_height": 3.0,
                    "visible_bounds_offset": [0, 1.5, 0],
                },
                "bones": [
                    {"name": "bipedHead", "pivot": [0, 24, 0]},
                    {"name": "armorHead", "parent": "bipedHead", "pivot": [0, 24, 0]},
                    {
                        "name": "hat_mesh",
                        "parent": "armorHead",
                        "pivot": [0, 30.2, 0],
                        "cubes": hat_cubes,
                    },
                    {
                        "name": "hat_cord",
                        "parent": "hat_mesh",
                        "pivot": [0, 29.8, 0.8],
                        "cubes": cord_cubes,
                    },
                    *spoke_bones,
                    {"name": "bipedBody", "pivot": [0, 24, 0]},
                    {"name": "armorBody", "parent": "bipedBody", "pivot": [0, 24, 0]},
                    {"name": "bipedRightArm", "pivot": [-4, 22, 0]},
                    {"name": "armorRightArm", "parent": "bipedRightArm", "pivot": [-4, 22, 0]},
                    {"name": "bipedLeftArm", "pivot": [4, 22, 0]},
                    {"name": "armorLeftArm", "parent": "bipedLeftArm", "pivot": [4, 22, 0]},
                    {"name": "bipedRightLeg", "pivot": [-2, 12, 0]},
                    {"name": "armorRightLeg", "parent": "bipedRightLeg", "pivot": [-2, 12, 0]},
                    {"name": "armorRightBoot", "parent": "bipedRightLeg", "pivot": [-2, 12, 0]},
                    {"name": "bipedLeftLeg", "pivot": [2, 12, 0]},
                    {"name": "armorLeftLeg", "parent": "bipedLeftLeg", "pivot": [2, 12, 0]},
                    {"name": "armorLeftBoot", "parent": "bipedLeftLeg", "pivot": [2, 12, 0]},
                ],
            }
        ],
    }
    p = ASSETS / "geo" / "straw_hat.geo.json"
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(geo, separators=(",", ":")))

    anim = {
        "format_version": "1.8.0",
        "animations": {
            "idle": {
                "loop": True,
                "animation_length": 3.0,
                "bones": {
                    "hat_mesh": {
                        "rotation": {
                            "0.0": [-2.0, 0, -0.6],
                            "1.5": [-3.2, 0, 0.6],
                            "3.0": [-2.0, 0, -0.6],
                        }
                    },
                    "hat_cord": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "1.5": [3.0, 0, 0],
                            "3.0": [0, 0, 0],
                        }
                    },
                },
            },
            "hat_hold": {
                "loop": True,
                "animation_length": 2.4,
                "bones": {
                    "hat_mesh": {
                        "rotation": {
                            "0.0": [8.5, 0, 2.2],
                            "1.2": [9.8, 0, 1.5],
                            "2.4": [8.5, 0, 2.2],
                        },
                        "position": {"0.0": [0, -0.35, -0.3]},
                    }
                },
            },
            "sprint": {
                "loop": True,
                "animation_length": 0.6,
                "bones": {
                    "hat_mesh": {
                        "rotation": {
                            "0.0": [-10.0, 0, -1.8],
                            "0.3": [-13.0, 0, 1.8],
                            "0.6": [-10.0, 0, -1.8],
                        }
                    },
                    "hat_cord": {
                        "rotation": {
                            "0.0": [18.0, 0, 0],
                            "0.3": [24.0, 0, 0],
                            "0.6": [18.0, 0, 0],
                        }
                    },
                },
            },
        },
    }
    ap = ASSETS / "animations" / "straw_hat.animation.json"
    ap.parent.mkdir(parents=True, exist_ok=True)
    ap.write_text(json.dumps(anim, separators=(",", ":")))


# ---------------------------------------------------------------------------
# 4. Pure-white 16x16 texture for smooth procedural 3D VFX meshes
# ---------------------------------------------------------------------------
def generate_white_vfx_texture():
    c = Canvas(16, 16, (255, 255, 255, 255))
    c.save(ASSETS / "textures" / "vfx" / "white.png")


# ---------------------------------------------------------------------------
# 5. Item display models (builtin/entity for GeoItemRenderer)
# ---------------------------------------------------------------------------
def generate_item_models():
    fruit_model = {
        "parent": "builtin/entity",
        "gui_light": "front",
        "display": {
            "thirdperson_righthand": {"rotation": [12, 25, 0], "translation": [0, 1.5, 0.5], "scale": [0.58, 0.58, 0.58]},
            "thirdperson_lefthand": {"rotation": [12, -25, 0], "translation": [0, 1.5, 0.5], "scale": [0.58, 0.58, 0.58]},
            "firstperson_righthand": {"rotation": [0, 35, 0], "translation": [1.0, 2.5, 0], "scale": [0.68, 0.68, 0.68]},
            "firstperson_lefthand": {"rotation": [0, -35, 0], "translation": [1.0, 2.5, 0], "scale": [0.68, 0.68, 0.68]},
            "ground": {"translation": [0, 2.5, 0], "scale": [0.62, 0.62, 0.62]},
            "gui": {"rotation": [20, 35, -8], "translation": [-0.5, 0.5, 0], "scale": [1.02, 1.02, 1.02]},
            "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, -0.5], "scale": [0.95, 0.95, 0.95]},
        },
    }
    hat_model = {
        "parent": "builtin/entity",
        "gui_light": "front",
        "display": {
            "thirdperson_righthand": {"rotation": [45, 0, 0], "translation": [0, -8.5, 4.0], "scale": [0.48, 0.48, 0.48]},
            "thirdperson_lefthand": {"rotation": [45, 0, 0], "translation": [0, -8.5, 4.0], "scale": [0.48, 0.48, 0.48]},
            "firstperson_righthand": {"rotation": [15, 25, 0], "translation": [1.0, -9.0, 0.0], "scale": [0.52, 0.52, 0.52]},
            "firstperson_lefthand": {"rotation": [15, -25, 0], "translation": [1.0, -9.0, 0.0], "scale": [0.52, 0.52, 0.52]},
            "ground": {"translation": [0, -10.0, 0], "scale": [0.5, 0.5, 0.5]},
            "gui": {"rotation": [28, 30, 0], "translation": [0, -12.5, 0], "scale": [0.68, 0.68, 0.68]},
            "fixed": {"rotation": [-75, 0, 0], "translation": [0, 0, -12.0], "scale": [0.68, 0.68, 0.68]},
        },
    }
    md = ASSETS / "models" / "item"
    md.mkdir(parents=True, exist_ok=True)
    (md / "gum_gum_fruit.json").write_text(json.dumps(fruit_model, indent=2))
    (md / "straw_hat.json").write_text(json.dumps(hat_model, indent=2))


# ---------------------------------------------------------------------------
# 6. Localization (en_us.json)
# ---------------------------------------------------------------------------
def generate_lang():
    lang = {
        "itemGroup.devilfruitsmod.main": "Grand Line: Devil Fruits",
        "item.devilfruitsmod.gum_gum_fruit": "Gum-Gum Fruit (Hito Hito no Mi, Model: Nika)",
        "item.devilfruitsmod.straw_hat": "Straw Hat",
        "key.category.devilfruitsmod": "Grand Line: Devil Fruits",
        "key.devilfruitsmod.transform": "Transform / Next Gear",
        "key.devilfruitsmod.ability_r": "Ability 1 (R)",
        "key.devilfruitsmod.ability_g": "Ability 2 (G)",
        "key.devilfruitsmod.ability_z": "Ability 3 (Z)",
        "key.devilfruitsmod.ability_c": "Ability 4 (C)",
        "key.devilfruitsmod.ability_x": "Ability 5 (X)",
        "key.devilfruitsmod.ability_v": "Ultimate / Finisher (V)",
        "form.devilfruitsmod.base": "No Gear",
        "form.devilfruitsmod.gear_2": "Gear 2",
        "form.devilfruitsmod.gear_3": "Gear 3",
        "form.devilfruitsmod.gear_4_bounce": "Gear 4: Bounce-Man",
        "form.devilfruitsmod.gear_4_snake": "Gear 4: Snake-Man",
        "form.devilfruitsmod.gear_5": "Gear 5: Nika",
    }
    ld = ASSETS / "lang"
    ld.mkdir(parents=True, exist_ok=True)
    (ld / "en_us.json").write_text(json.dumps(lang, indent=2))


def main():
    generate_gum_gum_texture()
    generate_gum_gum_geo()
    generate_straw_hat_texture()
    generate_straw_hat_geo()
    generate_white_vfx_texture()
    generate_item_models()
    generate_lang()
    print("Generated all textures, GeckoLib 3D models, animations, item models, and lang.")


if __name__ == "__main__":
    main()
