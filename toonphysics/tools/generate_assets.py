#!/usr/bin/env python3
"""Generates all procedural RGBA PNG textures, synthesized OGG SFX, and JSON
assets for Toon Physics (Minecraft 1.20.1 Forge). Pure stdlib + ffmpeg."""
import json, math, os, random, struct, subprocess, tempfile, wave, zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / "toonphysics"
DATA = RES / "data" / "toonphysics"

# ---------- Pure-Python PNG Canvas ----------
class Canvas:
    def __init__(self, w, h, bg=(0, 0, 0, 0)):
        self.w = w
        self.h = h
        self.buf = bytearray(w * h * 4)
        if bg != (0, 0, 0, 0):
            r, g, b, a = bg
            row = bytes([r, g, b, a]) * w
            for y in range(h):
                self.buf[y * w * 4:(y + 1) * w * 4] = row

    def set(self, x, y, col):
        xi, yi = int(x), int(y)
        if 0 <= xi < self.w and 0 <= yi < self.h:
            r, g, b, a = col
            idx = (yi * self.w + xi) * 4
            if a >= 255:
                self.buf[idx:idx + 4] = bytes((r, g, b, 255))
            elif a > 0:
                dr, dg, db, da = self.buf[idx:idx + 4]
                sa = a / 255.0
                oa = sa + (da / 255.0) * (1.0 - sa)
                if oa > 0:
                    inv = (da / 255.0) * (1.0 - sa)
                    self.buf[idx] = int((r * sa + dr * inv) / oa)
                    self.buf[idx + 1] = int((g * sa + dg * inv) / oa)
                    self.buf[idx + 2] = int((b * sa + db * inv) / oa)
                    self.buf[idx + 3] = int(oa * 255)

    def get(self, x, y):
        if 0 <= x < self.w and 0 <= y < self.h:
            i = (y * self.w + x) * 4
            return tuple(self.buf[i:i + 4])
        return (0, 0, 0, 0)

    def rect(self, x, y, w, h, col):
        for yy in range(int(y), int(y + h)):
            for xx in range(int(x), int(x + w)):
                self.set(xx, yy, col)

    def disc(self, cx, cy, r, col):
        r2 = r * r
        for yy in range(int(cy - r - 1), int(cy + r + 2)):
            for xx in range(int(cx - r - 1), int(cx + r + 2)):
                if (xx + 0.5 - cx) ** 2 + (yy + 0.5 - cy) ** 2 <= r2:
                    self.set(xx, yy, col)

    def line(self, x0, y0, x1, y1, col, thickness=1.0):
        steps = max(1, int(math.hypot(x1 - x0, y1 - y0) * 2))
        rad = max(0.0, (thickness - 1.0) * 0.5)
        for i in range(steps + 1):
            t = i / steps
            x = x0 + (x1 - x0) * t
            y = y0 + (y1 - y0) * t
            if rad <= 0.1:
                self.set(round(x), round(y), col)
            else:
                self.disc(x + 0.5, y + 0.5, rad + 0.5, col)

    def outline(self, col=(24, 22, 28, 255)):
        pts = []
        for y in range(self.h):
            for x in range(self.w):
                if self.get(x, y)[3] == 0:
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        if self.get(x + dx, y + dy)[3] > 180:
                            pts.append((x, y))
                            break
        for x, y in pts:
            self.set(x, y, col)

    def save(self, path: Path):
        path.parent.mkdir(parents=True, exist_ok=True)
        raw = bytearray()
        stride = self.w * 4
        for y in range(self.h):
            raw.append(0)
            raw.extend(self.buf[y * stride:(y + 1) * stride])
        def chunk(tag, data):
            return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
        ihdr = struct.pack(">IIBBBBB", self.w, self.h, 8, 6, 0, 0, 0)
        png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
        path.write_bytes(png)

def shade(col, factor, alpha=None):
    r, g, b, a = col
    return (
        max(0, min(255, int(r * factor))),
        max(0, min(255, int(g * factor))),
        max(0, min(255, int(b * factor))),
        a if alpha is None else alpha,
    )

def mix(c1, c2, t):
    return tuple(int(c1[i] + (c2[i] - c1[i]) * t) for i in range(4))

INK = (24, 22, 28, 255)
CREAM = (247, 241, 225, 255)
CREAM_D = (218, 206, 180, 255)
RED = (224, 49, 49, 255)
RED_H = (255, 112, 102, 255)
RED_D = (158, 24, 30, 255)
GOLD = (255, 188, 18, 255)
GOLD_H = (255, 242, 178, 255)
GOLD_D = (196, 118, 12, 255)
WOOD = (164, 104, 62, 255)
WOOD_H = (206, 144, 92, 255)
WOOD_D = (108, 64, 34, 255)
BLUE = (37, 99, 235, 255)
BLUE_H = (120, 176, 255, 255)
BLUE_D = (24, 52, 138, 255)
STEEL = (116, 132, 152, 255)
STEEL_H = (203, 213, 225, 255)
STEEL_D = (52, 62, 78, 255)
LEATHER = (92, 48, 32, 255)
GREEN = (34, 197, 94, 255)
SKY = (212, 235, 255, 255)
SKY_D = (158, 202, 244, 255)
WHITE = (255, 255, 255, 255)

def draw_star(c, cx, cy, r_out, r_in, points, fill, hi, out=INK, rot=-math.pi / 2):
    verts = []
    for i in range(points * 2):
        ang = rot + i * math.pi / points
        r = r_out if i % 2 == 0 else r_in
        verts.append((cx + math.cos(ang) * r, cy + math.sin(ang) * r))
    for y in range(int(cy - r_out - 2), int(cy + r_out + 3)):
        for x in range(int(cx - r_out - 2), int(cx + r_out + 3)):
            px, py = x + 0.5, y + 0.5
            inside = False
            j = len(verts) - 1
            for i in range(len(verts)):
                xi, yi = verts[i]
                xj, yj = verts[j]
                if ((yi > py) != (yj > py)) and (px < (xj - xi) * (py - yi) / (yj - yi + 1e-9) + xi):
                    inside = not inside
                j = i
            if inside:
                t = max(0.0, min(1.0, (cy - py + r_out * 0.4) / (r_out * 1.4)))
                c.set(x, y, mix(fill, hi, t * 0.65))
    if out is not None:
        c.outline(out)

def fill_textured_box(c, x, y, w, h, base, seed=1, grain_h=False, border=True):
    rng = random.Random(seed)
    for yy in range(h):
        for xx in range(w):
            v = 1.0
            if grain_h:
                v += math.sin((yy + rng.random() * 0.8) * 0.9) * 0.08
            else:
                v += (rng.random() - 0.5) * 0.06
            # Top-left key light shading
            v += (0.5 - yy / max(1, h - 1)) * 0.14
            v += (0.5 - xx / max(1, w - 1)) * 0.08
            c.set(x + xx, y + yy, shade(base, v))
    if border:
        for xx in range(w):
            c.set(x + xx, y, INK)
            c.set(x + xx, y + h - 1, INK)
        for yy in range(h):
            c.set(x, y + yy, INK)
            c.set(x + w - 1, y + yy, INK)
        # Inner crisp specular highlight along top/left
        for xx in range(1, max(1, w - 1)):
            c.set(x + xx, y + 1, shade(base, 1.32))
        for yy in range(1, max(1, h - 1)):
            c.set(x + 1, y + yy, shade(base, 1.2))

def build_textures():
    tex = ASSETS / "textures"

    # 1. Pure white 16x16 solid utility texture (for colored extruded voxel doodles & beams)
    Canvas(16, 16, WHITE).save(tex / "entity" / "white_pixel.png")

    # 2. Giant Mallet 3D sheet (64x64)
    # Regions matching GiantMalletModel UV layout (all explicit):
    #   (0,0,64,32): Barrel red/cream stripes + brass rim + bolts
    #   (0,32,32,32): Hardwood handle with grain + leather grip + brass pommel
    #   (32,32,32,32): Steel/brass impact faceplate + star emblem + rivets
    m = Canvas(64, 64, RED)
    fill_textured_box(m, 0, 0, 64, 32, RED, seed=10, grain_h=True, border=False)
    for sx in (6, 7, 8, 55, 56, 57):
        for sy in range(32):
            m.set(sx, sy, mix(GOLD_D, GOLD_H, 1.0 - sy / 31.0))
        m.set(sx, 0, INK); m.set(sx, 31, INK)
    for sy in (12, 13, 14, 15, 16, 17, 18, 19):
        for sx in range(10, 54):
            m.set(sx, sy, mix(CREAM, CREAM_D, (sy - 12) / 7.0))
    for sx in range(10, 54):
        m.set(sx, 11, INK); m.set(sx, 20, INK)
    # Barrel rivets
    for rx in (7, 56):
        for ry in (4, 10, 16, 22, 27):
            m.set(rx, ry, GOLD_H)
            m.set(rx + 1, ry + 1, INK)
    # Star emblems on barrel mid
    draw_star(m, 22, 15.5, 4.2, 1.8, 5, GOLD, GOLD_H, out=None)
    draw_star(m, 41, 15.5, 4.2, 1.8, 5, GOLD, GOLD_H, out=None)
    # Wood handle (0,32,32,32)
    fill_textured_box(m, 0, 32, 32, 32, WOOD, seed=11, grain_h=True, border=True)
    # Leather grip wrap (0,48,32,12)
    fill_textured_box(m, 0, 48, 32, 12, LEATHER, seed=12, grain_h=True, border=True)
    for gx in range(2, 30, 4):
        m.line(gx, 49, gx + 2, 58, INK)
        m.line(gx + 1, 49, gx + 3, 58, shade(LEATHER, 1.45))
    # Brass pommel / collar strip (0,60,32,4)
    fill_textured_box(m, 0, 60, 32, 4, GOLD, seed=13, border=False)
    # Impact faceplate (32,32,32,32)
    fill_textured_box(m, 32, 32, 32, 32, STEEL, seed=14, border=True)
    m.rect(35, 35, 26, 26, GOLD_D)
    m.rect(37, 37, 22, 22, CREAM)
    m.rect(39, 39, 18, 18, CREAM_D)
    for rx in (34, 60):
        for ry in (34, 60):
            m.rect(rx, ry, 2, 2, GOLD_H)
    draw_star(m, 48, 48, 7.5, 3.2, 5, RED, RED_H, out=None)
    m.save(tex / "entity" / "giant_mallet_3d.png")

    # 3. Wheel-leg spinning blur (64x64) - 2 alternating dynamic cartoon swirl frames
    for idx, rot_off in enumerate((0.0, 0.7)):
        wc = Canvas(64, 64)
        cx, cy = 32, 32
        for y in range(64):
            for x in range(64):
                dx, dy = (x + 0.5 - cx) / 28.0, (y + 0.5 - cy) / 25.0
                r = math.hypot(dx, dy)
                if 0.2 < r < 1.05:
                    ang = math.atan2(dy, dx) + rot_off
                    swirl = math.sin(ang * 3.0 + r * 7.5)
                    swirl2 = math.sin(ang * 5.0 - r * 5.0)
                    rim = max(0.0, 1.0 - abs(r - 0.76) * 3.2)
                    shoe = max(0.0, math.sin(ang * 2.0 + r * 2.2) - 0.25)
                    if r > 0.88 and swirl > 0.25:
                        wc.set(x, y, (24, 22, 28, int(190 * (1.05 - r) / 0.17)))
                    elif shoe > 0.35 and 0.52 < r < 0.94:
                        col = mix(RED, CREAM, max(0, swirl2))
                        wc.set(x, y, (col[0], col[1], col[2], int(210 * min(1.0, rim + 0.35))))
                    elif swirl > -0.15:
                        alpha = int(min(220, (rim * 180 + (swirl + 0.15) * 90)))
                        col = mix(CREAM, WHITE, max(0.0, swirl))
                        wc.set(x, y, (col[0], col[1], col[2], alpha))
        wc.save(tex / "entity" / f"wheel_blur_{idx}.png")

    # 4. Dizzy Star 32x32
    ds = Canvas(32, 32)
    draw_star(ds, 16, 16, 13.5, 5.8, 5, GOLD, GOLD_H, out=INK)
    ds.disc(13.5, 13, 2.0, WHITE)
    ds.save(tex / "entity" / "dizzy_star.png")

    # 5. Painted Tunnel Frame 64x64 (arched ACME black tunnel with painted cobblestone rim & rails)
    tf = Canvas(64, 64)
    for y in range(64):
        for x in range(64):
            dx = (x + 0.5 - 32.0) / 28.0
            dy = (y + 0.5 - 34.0) / 28.0
            in_arch = (y >= 34 and abs(dx) <= 1.0) or (y < 34 and dx * dx + dy * dy <= 1.0)
            if in_arch:
                # Outer painted brick/stone arch rim
                r = abs(dx) if y >= 34 else math.hypot(dx, dy)
                if r > 0.80:
                    ang = math.atan2(y - 34, x - 32) if y < 34 else (y * 0.25)
                    seam = (abs(math.sin(ang * 5.0)) < 0.1) or r > 0.94 or r < 0.84
                    tf.set(x, y, INK if seam else mix(CREAM_D, STEEL_H, 0.4 + 0.2 * math.sin(ang * 9)))
                else:
                    # Deep pitch-black tunnel with concentric painted depth rings
                    depth = max(0.0, min(1.0, r / 0.80))
                    ring = 1.0 if abs(math.sin(depth * math.pi * 6.0)) < 0.14 else 0.0
                    base = mix((10, 12, 26, 255), (28, 34, 58, 255), 1.0 - depth)
                    if ring > 0:
                        base = mix(base, (96, 132, 214, 255), 0.35 * (1.0 - depth * 0.6))
                    tf.set(x, y, base)
    # Glowing vanishing arch glow & painted railroad tracks on bottom
    tf.disc(32, 39, 7, (48, 72, 138, 255))
    tf.disc(32, 39, 4, (130, 178, 255, 255))
    tf.line(18, 63, 29, 44, CREAM_D, 1.5)
    tf.line(46, 63, 35, 44, CREAM_D, 1.5)
    for ty in (48, 52, 56, 60, 63):
        t = (ty - 44) / 20.0
        tf.line(32 - 3 - t * 14, ty, 32 + 3 + t * 14, ty, WOOD, 1.2)
    tf.save(tex / "entity" / "tunnel_frame.png")

    # 6. Painted Door Frame 64x64 (arched whimsical wooden plank cartoon door with brass knob)
    df = Canvas(64, 64)
    for y in range(4, 64):
        for x in range(10, 54):
            dx = (x + 0.5 - 32.0) / 22.0
            dy = (y + 0.5 - 24.0) / 20.0
            inside = (y >= 24) or (dx * dx + dy * dy <= 1.0)
            if inside:
                border = x < 14 or x > 49 or y > 61 or (y < 24 and dx * dx + dy * dy > 0.72)
                if border:
                    df.set(x, y, INK if (x in (10, 13, 50, 53) or y in (62, 63)) else BLUE_D)
                else:
                    plank = (x // 9) % 2
                    col = WOOD if plank == 0 else mix(WOOD, WOOD_H, 0.35)
                    if x % 9 == 0:
                        col = INK
                    else:
                        col = shade(col, 0.92 + 0.14 * math.sin(y * 0.25 + plank))
                    df.set(x, y, col)
    # Recessed top cream window + brass knob + iron strap hinges
    df.rect(24, 18, 16, 12, INK)
    df.rect(26, 20, 12, 8, SKY)
    df.line(32, 20, 32, 28, INK); df.line(26, 24, 38, 24, INK)
    df.rect(14, 24, 10, 4, INK); df.rect(15, 25, 8, 2, STEEL_H)
    df.rect(14, 48, 10, 4, INK); df.rect(15, 49, 8, 2, STEEL_H)
    df.disc(45, 38, 3.6, INK); df.disc(45, 38, 2.5, GOLD); df.disc(44, 37, 1.0, GOLD_H)
    df.outline(INK)
    df.save(tex / "entity" / "door_frame.png")

    # 7. Item icons (32x32 crisp shaded + ink outline)
    # Giant mallet icon (also fallback texture)
    mi = Canvas(32, 32)
    mi.line(6, 26, 20, 12, WOOD, 4.0)
    mi.line(6, 26, 11, 21, LEATHER, 4.5)
    mi.disc(5.5, 26.5, 2.4, GOLD)
    # Diagonal mallet head
    for y in range(2, 22):
        for x in range(10, 30):
            u = (x - 20) * 0.707 + (y - 10) * 0.707
            v = -(x - 20) * 0.707 + (y - 10) * 0.707
            if abs(u) <= 8.5 and abs(v) <= 5.5:
                if abs(u) > 6.5:
                    mi.set(x, y, GOLD if v < 0 else GOLD_D)
                elif abs(v) < 1.8:
                    mi.set(x, y, CREAM)
                else:
                    mi.set(x, y, RED_H if v < 0 else RED)
    draw_star(mi, 20, 10, 2.6, 1.2, 5, GOLD_H, WHITE, out=None)
    mi.outline(INK)
    mi.save(tex / "item" / "giant_mallet.png")

    # Ink Brush 32x32
    bi = Canvas(32, 32)
    bi.line(5, 27, 19, 13, WOOD, 3.6)
    bi.line(5, 27, 10, 22, RED, 4.0)
    bi.line(18, 14, 22, 10, GOLD, 4.8)
    for y in range(3, 13):
        for x in range(20, 29):
            d = math.hypot(x - 24.5, y - 7.5)
            if d < 3.6 or (x > 24 and y < 8 and d < 5.0):
                bi.set(x, y, BLUE_H if (x + y < 31) else BLUE_D)
    bi.disc(26.5, 5.5, 1.3, WHITE)
    bi.outline(INK)
    bi.save(tex / "item" / "ink_brush.png")

    # Studio Wrench 32x32
    wi = Canvas(32, 32)
    wi.line(6, 26, 22, 10, STEEL, 4.2)
    wi.line(6, 26, 21, 11, STEEL_H, 1.8)
    wi.disc(23, 9, 5.2, STEEL)
    wi.disc(25.5, 6.5, 2.8, (0, 0, 0, 0))
    wi.disc(6, 26, 3.5, GOLD)
    wi.disc(6, 26, 1.4, (0, 0, 0, 0))
    # Clear jaw gap properly
    for y in range(2, 10):
        for x in range(22, 30):
            if math.hypot(x - 25.5, y - 6.5) < 2.8:
                i = (y * 32 + x) * 4
                wi.buf[i:i + 4] = b"\x00\x00\x00\x00"
    wi.outline(INK)
    wi.save(tex / "item" / "studio_wrench.png")

    # 8. Block textures (16x16) for Cartoon Pocket Studio
    # Checker floor (cream & ink-slate)
    bc = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            dark = ((x // 8) + (y // 8)) % 2 == 1
            col = (54, 62, 82, 255) if dark else CREAM
            if x % 8 == 0 or y % 8 == 0:
                col = INK
            elif x % 8 == 1 and y % 8 == 1:
                col = shade(col, 1.15)
            bc.set(x, y, col)
    bc.save(tex / "block" / "toon_canvas_checker.png")

    # Sky cloud wall
    bs = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            bs.set(x, y, mix(SKY_D, SKY, y / 15.0))
    bs.disc(5, 9, 3.0, WHITE); bs.disc(9, 8, 3.5, WHITE); bs.disc(12, 9.5, 2.5, WHITE)
    for x in range(3, 14):
        bs.set(x, 12, shade(SKY_D, 0.85))
    bs.save(tex / "block" / "toon_canvas_sky.png")

    # Cream studio paper wall with subtle halftone corner dots
    bw = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            col = CREAM if (x + y) % 4 != 0 else mix(CREAM, CREAM_D, 0.35)
            if x in (0, 15) or y in (0, 15):
                col = mix(CREAM_D, INK, 0.35)
            bw.set(x, y, col)
    bw.save(tex / "block" / "toon_canvas_wall.png")

    # Cobalt & gold studio trim
    bt = Canvas(16, 16)
    fill_textured_box(bt, 0, 0, 16, 16, BLUE, seed=21, border=True)
    bt.rect(1, 6, 14, 4, GOLD)
    bt.rect(1, 6, 14, 1, GOLD_H)
    bt.save(tex / "block" / "toon_canvas_trim.png")

    # 9. Custom Particle Sprite Sets (16x16 each)
    for i, rot in enumerate((0.0, 0.4, 0.8)):
        p = Canvas(16, 16)
        r = 6.5 - i * 0.8
        draw_star(p, 8, 8, r, r * 0.42, 5, GOLD if i < 2 else GOLD_H, WHITE, out=INK, rot=rot)
        p.save(tex / "particle" / f"toon_star_{i}.png")

    for i, col in enumerate((GOLD, RED, WHITE)):
        p = Canvas(16, 16)
        draw_star(p, 8, 8, 7.2 - i * 0.5, 3.0, 9, col, WHITE, out=INK, rot=i * 0.25)
        p.disc(8, 8, 2.5, WHITE)
        p.save(tex / "particle" / f"toon_pow_{i}.png")

    for i in range(4):
        p = Canvas(16, 16)
        s = 1.0 - i * 0.14
        a = int(245 - i * 35)
        c1 = (252, 249, 242, a)
        c2 = (218, 212, 200, a)
        p.disc(6, 8, 4.0 * s, c2); p.disc(10, 8.5, 3.6 * s, c2); p.disc(8, 6, 3.8 * s, c1)
        p.disc(7.5, 7, 3.2 * s, c1)
        p.outline((36, 34, 42, a))
        p.save(tex / "particle" / f"toon_dust_{i}.png")

    for i, col in enumerate((INK, BLUE, GOLD)):
        p = Canvas(16, 16)
        p.disc(8, 8, 4.5 - i * 0.6, col)
        p.disc(11, 5, 1.8, col)
        p.disc(6.5, 6.5, 1.3, WHITE)
        p.save(tex / "particle" / f"toon_ink_{i}.png")

    # Coyote sweat / exclamation particle
    p0 = Canvas(16, 16)
    p0.disc(8, 10.5, 3.6, BLUE_H)
    p0.line(8, 3, 6, 9, BLUE_H, 2.2); p0.line(8, 3, 10, 9, BLUE_H, 2.2)
    p0.disc(7, 9.5, 1.2, WHITE); p0.outline(INK)
    p0.save(tex / "particle" / "toon_sweat_0.png")

    p1 = Canvas(16, 16)
    p1.rect(6, 2, 4, 8, RED); p1.rect(7, 3, 2, 6, GOLD_H)
    p1.rect(6, 12, 4, 3, RED); p1.rect(7, 13, 2, 1, GOLD_H)
    p1.outline(INK)
    p1.save(tex / "particle" / "toon_sweat_1.png")

    for i in range(3):
        p = Canvas(16, 16)
        rad = 3.5 + i * 1.8
        for y in range(16):
            for x in range(16):
                d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
                if abs(d - rad) < 1.35:
                    p.set(x, y, (255, 248, 224, 240 - i * 40))
        p.outline(INK)
        p.save(tex / "particle" / f"toon_ring_{i}.png")

    # 10. Mod Logo 128x128
    logo = Canvas(128, 128, CREAM)
    for y in range(128):
        for x in range(128):
            if ((x // 16) + (y // 16)) % 2 == 1:
                logo.set(x, y, (232, 224, 204, 255))
    logo.disc(64, 64, 52, BLUE)
    logo.disc(64, 64, 46, GOLD)
    draw_star(logo, 64, 64, 42, 22, 10, RED, RED_H, out=None)
    draw_star(logo, 64, 64, 26, 12, 5, CREAM, WHITE, out=None)
    for x in range(128):
        for t in range(4):
            logo.set(x, t, INK); logo.set(x, 127 - t, INK)
    for y in range(128):
        for t in range(4):
            logo.set(t, y, INK); logo.set(127 - t, y, INK)
    logo.save(RES / "toonphysics_logo.png")

# ---------- Procedural Cartoon Sound Synthesizer ----------
SR = 22050

def write_ogg(name, samples):
    out = ASSETS / "sounds" / f"{name}.ogg"
    out.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tf:
        wav_path = tf.name
    try:
        with wave.open(wav_path, "wb") as wf:
            wf.setnchannels(1)
            wf.setsampwidth(2)
            wf.setframerate(SR)
            data = bytearray()
            for s in samples:
                clamped = max(-0.98, min(0.98, s))
                data.extend(struct.pack("<h", int(clamped * 32767)))
            wf.writeframes(bytes(data))
        subprocess.run(
            ["ffmpeg", "-y", "-loglevel", "error", "-i", wav_path, "-c:a", "libvorbis", "-q:a", "4", str(out)],
            check=True,
        )
    finally:
        if os.path.exists(wav_path):
            os.unlink(wav_path)

def synth(dur, fn):
    n = int(SR * dur)
    return [fn(i / SR, i / max(1, n - 1)) for i in range(n)]

def build_sounds():
    rng = random.Random(42)
    def boing(t, u):
        freq = 140 + 280 * (1 - math.exp(-t * 9)) + 75 * math.sin(t * 58) * (1 - u)
        env = math.sin(min(1, t * 80) * math.pi / 2) * ((1 - u) ** 1.35)
        return env * (0.7 * math.sin(2 * math.pi * freq * t) + 0.3 * math.sin(4 * math.pi * freq * t))
    write_ogg("boing", synth(0.55, boing))

    def wheel_spin(t, u):
        # Rapid zipper/bongo foot scramble
        rate = 18 + 38 * u
        freq = 220 + 420 * u + 120 * math.sin(t * rate * math.pi * 2)
        env = math.sin(u * math.pi) ** 0.5
        return env * 0.55 * math.sin(2 * math.pi * freq * t) * (0.6 + 0.4 * math.sin(t * 90))
    write_ogg("wheel_spin", synth(0.45, wheel_spin))

    def slide_whistle_down(t, u):
        # Smooth pitch drop with phase integration approx
        f = 1380 * (0.20 ** (u ** 1.25))
        phase = 2 * math.pi * (1380 * t * (0.20 ** (u ** 1.25 * 0.45)))
        env = math.sin(min(1, u * 12) * math.pi / 2) * ((1 - u) ** 0.45)
        return env * 0.55 * (math.sin(phase) + 0.15 * math.sin(phase * 2))
    write_ogg("slide_whistle_down", synth(0.65, slide_whistle_down))

    def coyote_gulp(t, u):
        f = 260 + 460 * math.sin(u * math.pi * 1.3)
        env = math.sin(u * math.pi) ** 0.6
        return env * 0.65 * math.sin(2 * math.pi * f * t)
    write_ogg("coyote_gulp", synth(0.22, coyote_gulp))

    def mallet_pop(t, u):
        f = 190 + 780 * (u ** 0.6)
        env = ((1 - u) ** 1.6) * min(1, t * 200)
        chime = 0.25 * math.sin(2 * math.pi * 1046 * t) * math.exp(-t * 14)
        return env * 0.65 * math.sin(2 * math.pi * f * t) + chime
    write_ogg("mallet_pop", synth(0.28, mallet_pop))

    def mallet_whoosh(t, u):
        env = math.sin(u * math.pi) ** 0.9
        n = rng.uniform(-1, 1) * 0.35
        tone = math.sin(2 * math.pi * (160 + 260 * math.sin(u * math.pi)) * t) * 0.35
        return env * (n + tone)
    write_ogg("mallet_whoosh", synth(0.26, mallet_whoosh))

    def mallet_bonk(t, u):
        # Classic hollow cartoon wood-block + timpani bonk with pitch dip & bounce
        f = 155 + 240 * math.exp(-t * 28) + 38 * math.sin(t * 48)
        env = math.exp(-t * 7.5) * min(1, t * 400)
        thump = math.sin(2 * math.pi * f * t) * 0.72
        hollow = math.sin(2 * math.pi * f * 2.42 * t) * 0.28 * math.exp(-t * 16)
        snap = rng.uniform(-1, 1) * 0.3 * math.exp(-t * 65)
        return env * (thump + hollow) + snap
    write_ogg("mallet_bonk", synth(0.42, mallet_bonk))

    def dizzy_stars(t, u):
        chirp = math.sin(t * 22 * math.pi)
        f = 1150 + 520 * chirp
        env = math.sin(u * math.pi) ** 0.7
        return env * 0.4 * math.sin(2 * math.pi * f * t)
    write_ogg("dizzy_stars", synth(0.48, dizzy_stars))

    def squash_inflate(t, u):
        f = 180 + 520 * (u ** 1.4)
        env = math.sin(u * math.pi) ** 0.4
        return env * 0.6 * math.sin(2 * math.pi * f * t)
    write_ogg("squash_inflate", synth(0.30, squash_inflate))

    def rug_pull(t, u):
        rip = rng.uniform(-1, 1) * 0.42 * (0.5 + 0.5 * math.sin(t * 140))
        rumble = math.sin(2 * math.pi * (85 - 35 * u) * t) * 0.52
        env = min(1, t * 40) * ((1 - u) ** 0.75)
        return env * (rip + rumble)
    write_ogg("rug_pull", synth(0.50, rug_pull))

    def doodle_scribble(t, u):
        gate = 1.0 if math.sin(t * 70) > -0.2 else 0.1
        return gate * rng.uniform(-1, 1) * 0.28 * math.sin(u * math.pi) * (0.6 + 0.4 * math.sin(t * 620))
    write_ogg("doodle_scribble", synth(0.32, doodle_scribble))

    def doodle_pop(t, u):
        f = 340 + 680 * (1 - math.exp(-t * 18))
        env = math.exp(-t * 9.0) * min(1, t * 250)
        return env * 0.6 * (math.sin(2 * math.pi * f * t) + 0.25 * math.sin(3 * math.pi * f * t))
    write_ogg("doodle_pop", synth(0.28, doodle_pop))

    def tunnel_whoosh(t, u):
        f = 280 + 180 * math.sin(u * math.pi)
        env = math.sin(u * math.pi) ** 1.1
        return env * (0.4 * math.sin(2 * math.pi * f * t) + 0.2 * rng.uniform(-1, 1))
    write_ogg("tunnel_whoosh", synth(0.34, tunnel_whoosh))

    def anvil_clang(t, u):
        env = math.exp(-t * 5.2) * min(1, t * 500)
        return env * (
            0.42 * math.sin(2 * math.pi * 587 * t)
            + 0.30 * math.sin(2 * math.pi * 932 * t)
            + 0.22 * math.sin(2 * math.pi * 1479 * t)
        )
    write_ogg("anvil_clang", synth(0.60, anvil_clang))

    def bomb_pow(t, u):
        env = math.exp(-t * 6.0) * min(1, t * 300)
        boom = math.sin(2 * math.pi * (120 * math.exp(-t * 8) + 42) * t) * 0.65
        noise = rng.uniform(-1, 1) * 0.38 * math.exp(-t * 9)
        return env * (boom + noise)
    write_ogg("bomb_pow", synth(0.55, bomb_pow))

    def gui_click(t, u):
        f = 520 + 260 * u
        env = math.exp(-t * 40) * min(1, t * 500)
        return env * 0.55 * math.sin(2 * math.pi * f * t)
    write_ogg("gui_click", synth(0.10, gui_click))

# ---------- JSON Definitions ----------
def write_json(path: Path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n", encoding="utf-8")

def build_json():
    sounds = [
        "boing", "wheel_spin", "slide_whistle_down", "coyote_gulp",
        "mallet_pop", "mallet_whoosh", "mallet_bonk", "dizzy_stars",
        "squash_inflate", "rug_pull", "doodle_scribble", "doodle_pop",
        "tunnel_whoosh", "anvil_clang", "bomb_pow", "gui_click",
        "wall_splat", "skid_screech", "pinwheel_whoosh", "air_stomp",
    ]
    write_json(ASSETS / "sounds.json", {
        s: {
            "subtitle": f"subtitles.toonphysics.{s}",
            "sounds": [f"toonphysics:{s}"],
        } for s in sounds
    })

    # Particles
    particles = {
        "toon_star": ["toonphysics:toon_star_0", "toonphysics:toon_star_1", "toonphysics:toon_star_2"],
        "toon_pow": ["toonphysics:toon_pow_0", "toonphysics:toon_pow_1", "toonphysics:toon_pow_2"],
        "toon_dust": ["toonphysics:toon_dust_0", "toonphysics:toon_dust_1", "toonphysics:toon_dust_2", "toonphysics:toon_dust_3"],
        "toon_ink": ["toonphysics:toon_ink_0", "toonphysics:toon_ink_1", "toonphysics:toon_ink_2"],
        "toon_sweat": ["toonphysics:toon_sweat_0", "toonphysics:toon_sweat_1"],
        "toon_ring": ["toonphysics:toon_ring_0", "toonphysics:toon_ring_1", "toonphysics:toon_ring_2"],
    }
    for name, frames in particles.items():
        write_json(ASSETS / "particles" / f"{name}.json", {"textures": frames})

    # Blocks
    blocks = ["toon_canvas_checker", "toon_canvas_sky", "toon_canvas_wall", "toon_canvas_trim"]
    for b in blocks:
        write_json(ASSETS / "blockstates" / f"{b}.json", {
            "variants": {"": {"model": f"toonphysics:block/{b}"}}
        })
        write_json(ASSETS / "models" / "block" / f"{b}.json", {
            "parent": "minecraft:block/cube_all",
            "textures": {"all": f"toonphysics:block/{b}"}
        })
        write_json(ASSETS / "models" / "item" / f"{b}.json", {
            "parent": f"toonphysics:block/{b}"
        })

    # Items
    write_json(ASSETS / "models" / "item" / "giant_mallet.json", {
        "parent": "builtin/entity",
        "gui_light": "front",
        "textures": {"particle": "toonphysics:item/giant_mallet"},
        "display": {
            "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [1.0, 1.0, 1.0]},
            "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [1.0, 1.0, 1.0]},
            "firstperson_righthand": {"rotation": [0, -15, 0], "translation": [2, 1, -2], "scale": [0.82, 0.82, 0.82]},
            "firstperson_lefthand": {"rotation": [0, 15, 0], "translation": [2, 1, -2], "scale": [0.82, 0.82, 0.82]},
            "gui": {"rotation": [18, 35, -35], "translation": [-1, -2, 0], "scale": [0.58, 0.58, 0.58]},
            "ground": {"rotation": [0, 0, 35], "translation": [0, 4, 0], "scale": [0.65, 0.65, 0.65]},
            "fixed": {"rotation": [0, 0, -45], "translation": [0, 0, 0], "scale": [0.75, 0.75, 0.75]},
        },
    })
    for it in ("ink_brush", "studio_wrench"):
        write_json(ASSETS / "models" / "item" / f"{it}.json", {
            "parent": "minecraft:item/handheld",
            "textures": {"layer0": f"toonphysics:item/{it}"}
        })

    # Crafting recipes
    write_json(DATA / "recipes" / "giant_mallet.json", {
        "type": "minecraft:crafting_shaped",
        "pattern": ["RRR", "GSG", " S "],
        "key": {
            "R": {"item": "minecraft:red_wool"},
            "G": {"item": "minecraft:gold_ingot"},
            "S": {"item": "minecraft:stick"},
        },
        "result": {"item": "toonphysics:giant_mallet", "count": 1},
    })
    write_json(DATA / "recipes" / "ink_brush.json", {
        "type": "minecraft:crafting_shaped",
        "pattern": ["  I", " G ", "S  "],
        "key": {
            "I": {"item": "minecraft:ink_sac"},
            "G": {"item": "minecraft:gold_nugget"},
            "S": {"item": "minecraft:stick"},
        },
        "result": {"item": "toonphysics:ink_brush", "count": 1},
    })
    write_json(DATA / "recipes" / "studio_wrench.json", {
        "type": "minecraft:crafting_shaped",
        "pattern": [" N ", " IN", "I  "],
        "key": {
            "I": {"item": "minecraft:iron_ingot"},
            "N": {"item": "minecraft:gold_nugget"},
        },
        "result": {"item": "toonphysics:studio_wrench", "count": 1},
    })

    # Translations
    lang = {
        "itemGroup.toonphysics": "Toon Physics",
        "item.toonphysics.giant_mallet": "Hammerspace Giant Mallet",
        "item.toonphysics.ink_brush": "ACME Ink Brush",
        "item.toonphysics.studio_wrench": "Toon Studio Wrench",
        "block.toonphysics.toon_canvas_checker": "Toon Canvas Checker",
        "block.toonphysics.toon_canvas_sky": "Toon Canvas Sky",
        "block.toonphysics.toon_canvas_wall": "Toon Canvas Wall",
        "block.toonphysics.toon_canvas_trim": "Toon Canvas Trim",
        "entity.toonphysics.rug_pull_block": "Pulled Terrain Block",
        "entity.toonphysics.painted_portal": "Painted Tunnel",
        "entity.toonphysics.doodle_creature": "Living Doodle",
        "entity.toonphysics.doodle_prop": "Cartoon Prop",
        "key.categories.toonphysics": "Toon Physics",
        "key.toonphysics.mallet": "Pull / Stow Pocket Mallet",
        "key.toonphysics.rug_pull": "Rug Pull Terrain (Shift: Restore)",
        "key.toonphysics.stretch_hang": "Elastic Boing / Coyote Hang / Squash",
        "key.toonphysics.studio_gui": "Open Toon Studio GUI",
        "screen.toonphysics.studio": "Toon Studio — Mob Rig & Animation",
        "screen.toonphysics.sketchpad": "ACME Sketchpad",
    }
    for s in sounds:
        lang[f"subtitles.toonphysics.{s}"] = s.replace("_", " ").title()
    write_json(ASSETS / "lang" / "en_us.json", lang)

if __name__ == "__main__":
    build_textures()
    build_sounds()
    build_json()
    print("Generated all Toon Physics textures, OGG sounds, and JSON files.")
