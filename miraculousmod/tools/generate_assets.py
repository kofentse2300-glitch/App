#!/usr/bin/env python3
"""
High-craft procedural GeckoLib 4 3D model, texture, glowmask, icon, recipe & lang generator
for Miraculous: Kwami Awakening (Minecraft 1.20.1 Forge). Pure Python stdlib.

Key engineering guarantees:
  - 100% per-face UV with deterministic ShelfPacker: ZERO fractional box-UV truncation,
    ZERO UV overlap, ZERO out-of-bounds pixels.
  - 2x pixel density on armor shells (16x16 face, 16x24 torso, 8x24 limbs) on 256x256 sheets.
  - Open/transparent lower face & eye cutouts on hero masks so the player's own Minecraft skin
    shows cleanly beneath sculpted contoured domino masks (except Hawk Moth's full silver cowl).
  - Crisp, sculpted silhouettes for all 8 suits, all 8 signature weapons, and the Senti-Guardian.
"""
import json, math, struct, zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / "miraculousmod"
DATA = RES / "data" / "miraculousmod"

# ---------------------------------------------------------------------------
# Color & PNG primitives
# ---------------------------------------------------------------------------
def write_png(path: Path, w: int, h: int, pixels):
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = bytearray()
    stride = w * 4
    for y in range(h):
        raw.append(0)
        raw.extend(pixels[y * stride:(y + 1) * stride])
    def chunk(tag: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xffffffff)
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    path.write_bytes(png)

def write_json(path: Path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, separators=(",", ":")) + "\n", encoding="utf-8")

def clamp(v, lo=0, hi=255):
    return lo if v < lo else (hi if v > hi else int(round(v)))

def rgb(s):
    s = s.lstrip("#")
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16))

def shade(c, f, tint=(20, 16, 38)):
    r, g, b = c
    if tint is not None and f < 1.0:
        t = min(0.55, (1.0 - f) * 0.5)
        r = r * (1 - t) + tint[0] * t
        g = g * (1 - t) + tint[1] * t
        b = b * (1 - t) + tint[2] * t
    return (clamp(r * f), clamp(g * f), clamp(b * f))

def mix(c1, c2, t):
    t = max(0.0, min(1.0, t))
    return (clamp(c1[0]*(1-t)+c2[0]*t), clamp(c1[1]*(1-t)+c2[1]*t), clamp(c1[2]*(1-t)+c2[2]*t))

class Canvas:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.buf = bytearray(w * h * 4)
        self.glow = bytearray(w * h * 4)

    def put(self, x, y, col, a=255, glow=None, glow_a=255):
        ix, iy = int(x), int(y)
        if 0 <= ix < self.w and 0 <= iy < self.h:
            i = (iy * self.w + ix) * 4
            if a <= 0:
                self.buf[i:i+4] = b"\x00\x00\x00\x00"
                self.glow[i:i+4] = b"\x00\x00\x00\x00"
                return
            if a >= 255 or self.buf[i+3] == 0:
                self.buf[i:i+4] = bytes((col[0], col[1], col[2], clamp(a)))
            else:
                sa = a / 255.0
                da = self.buf[i+3] / 255.0
                oa = sa + da * (1 - sa)
                for k in range(3):
                    self.buf[i+k] = clamp((col[k]*sa + self.buf[i+k]*da*(1-sa)) / oa)
                self.buf[i+3] = clamp(oa * 255)
            if glow is not None:
                self.glow[i:i+4] = bytes((glow[0], glow[1], glow[2], clamp(glow_a)))

    def clear_rect(self, x0, y0, w, h):
        for dy in range(h):
            for dx in range(w):
                self.put(x0 + dx, y0 + dy, (0, 0, 0), a=0)

    def fill(self, x0, y0, w, h, col, a=255, shade_mode="soft", tint=(18, 14, 34), grain=0.05, border=True, glow=None, glow_a=255):
        for dy in range(h):
            ny = dy / max(1, h - 1)
            for dx in range(w):
                nx = dx / max(1, w - 1)
                if shade_mode == "flat":
                    f = 1.0
                elif shade_mode == "metal":
                    # Specular band across cylinder
                    spec = max(0.0, 1.0 - abs(nx - 0.34) * 3.1) ** 2
                    f = 0.78 + 0.36 * spec + 0.16 * (1.0 - ny)
                elif shade_mode == "gloss":
                    spec = max(0.0, 1.0 - abs(nx - 0.30) * 2.6) ** 2
                    f = 0.84 + 0.30 * spec + 0.14 * (1.0 - ny) - 0.14 * ny
                else:
                    f = 1.15 - 0.28 * ny - 0.16 * abs(nx - 0.36)
                if border and w >= 3 and h >= 3:
                    if dy == 0 or dx == 0:
                        f += 0.08
                    elif dy == h - 1 or dx == w - 1:
                        f -= 0.17
                if grain > 0:
                    hsh = ((dx * 73 + dy * 139 + x0 * 17 + y0 * 31) & 15) / 15.0 - 0.5
                    f += hsh * grain
                self.put(x0 + dx, y0 + dy, shade(col, f, tint), a=a, glow=glow, glow_a=glow_a)

    def grad_v(self, x0, y0, w, h, top_col, bot_col, a=255, glow_bot=None):
        for dy in range(h):
            t = dy / max(1, h - 1)
            c = mix(top_col, bot_col, t)
            g = mix((0, 0, 0), glow_bot, max(0.0, (t - 0.35) / 0.65)) if glow_bot and t > 0.35 else None
            for dx in range(w):
                nx = dx / max(1, w - 1)
                f = 1.06 - 0.16 * abs(nx - 0.38)
                self.put(x0 + dx, y0 + dy, shade(c, f), a=a, glow=g)

    def hline(self, x0, x1, y, col, a=255, glow=None, glow_a=255):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            self.put(x, y, col, a=a, glow=glow, glow_a=glow_a)

    def vline(self, x, y0, y1, col, a=255, glow=None, glow_a=255):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            self.put(x, y, col, a=a, glow=glow, glow_a=glow_a)

    def disc(self, cx, cy, r, col, a=255, glow=None, glow_a=255, rim=False):
        for y in range(int(math.floor(cy - r - 0.5)), int(math.ceil(cy + r + 0.5)) + 1):
            for x in range(int(math.floor(cx - r - 0.5)), int(math.ceil(cx + r + 0.5)) + 1):
                d = math.hypot(x - cx, y - cy)
                if d <= r:
                    c = col
                    if rim and r > 1:
                        nx = (x - cx) / r
                        ny = (y - cy) / r
                        f = 1.18 - 0.35 * (d / r) - 0.16 * nx - 0.18 * ny
                        c = shade(col, f)
                    self.put(x, y, c, a=a, glow=glow, glow_a=glow_a)

    def outline_16(self, col=(18, 12, 22)):
        src = bytes(self.buf)
        for y in range(self.h):
            for x in range(self.w):
                if src[(y * self.w + x) * 4 + 3] == 0:
                    for dx, dy in ((1,0),(-1,0),(0,1),(0,-1)):
                        nx, ny = x + dx, y + dy
                        if 0 <= nx < self.w and 0 <= ny < self.h and src[(ny * self.w + nx) * 4 + 3] > 200:
                            self.put(x, y, col, a=255)
                            break

    def save(self, base_path: Path, save_glow=False):
        write_png(base_path, self.w, self.h, self.buf)
        if save_glow:
            gp = base_path.with_name(base_path.stem + "_glowmask.png")
            write_png(gp, self.w, self.h, self.glow)

# ---------------------------------------------------------------------------
# Strict zero-overlap ShelfPacker + Per-Face UV ModelBuilder
# ---------------------------------------------------------------------------
class ShelfPacker:
    def __init__(self, w, h, pad=0):
        self.w, self.h, self.pad = w, h, pad
        self.x = 0
        self.y = 0
        self.row_h = 0

    def alloc(self, rw, rh):
        rw = max(1, int(rw))
        rh = max(1, int(rh))
        if self.x + rw > self.w:
            self.x = 0
            self.y += self.row_h + self.pad
            self.row_h = 0
        if self.y + rh > self.h:
            raise RuntimeError(f"Atlas {self.w}x{self.h} overflow allocating {rw}x{rh} at y={self.y}")
        rx, ry = self.x, self.y
        self.x += rw + self.pad
        self.row_h = max(self.row_h, rh)
        return (rx, ry, rw, rh)

FACES = ("north", "south", "east", "west", "up", "down")

class GeoBuilder:
    def __init__(self, identifier, tw, th, vis_w=2.0, vis_h=2.5, vis_y=1.0):
        self.identifier = identifier
        self.tw, self.th = tw, th
        self.vis_w, self.vis_h, self.vis_y = vis_w, vis_h, vis_y
        self.packer = ShelfPacker(tw, th, pad=0)
        self.canvas = Canvas(tw, th)
        self.bones = {}
        self.bone_order = []

    def bone(self, name, pivot, parent=None, rotation=None):
        if name not in self.bones:
            b = {"name": name, "pivot": [round(v, 3) for v in pivot], "cubes": []}
            if parent is not None:
                b["parent"] = parent
            if rotation is not None:
                b["rotation"] = [round(v, 3) for v in rotation]
            self.bones[name] = b
            self.bone_order.append(name)
        return self.bones[name]

    def cube(self, bone_name, origin, size, res=None, paint=None, col=None, a=255,
             shade_mode="soft", border=True, glow=None, glow_a=255,
             pivot=None, rotation=None, inflate=0.0, mirror=False, face_res=None):
        """
        Adds a cube with 6 strictly packed, non-overlapping per-face UVs.
        res: (rx, ry, rz) integer pixel sizes for (X, Y, Z) dims.
        """
        sx, sy, sz = size
        if res is None:
            rx = max(2, int(round(abs(sx) * 2)))
            ry = max(2, int(round(abs(sy) * 2)))
            rz = max(2, int(round(abs(sz) * 2)))
        else:
            rx, ry, rz = [max(1, int(v)) for v in res]

        dims = {
            "north": (rx, ry),
            "south": (rx, ry),
            "east":  (rz, ry),
            "west":  (rz, ry),
            "up":    (rx, rz),
            "down":  (rx, rz),
        }
        if face_res:
            dims.update(face_res)

        rects = {}
        uv_dict = {}
        for f in FACES:
            fw, fh = dims[f]
            u, v, rw, rh = self.packer.alloc(fw, fh)
            rects[f] = (u, v, rw, rh)
            uv_dict[f] = {"uv": [u, v], "uv_size": [rw, rh]}

        if col is not None:
            for f in FACES:
                u, v, rw, rh = rects[f]
                fmul = 1.08 if f == "up" else (0.78 if f == "down" else (0.94 if f in ("east", "west") else 1.0))
                fc = shade(col, fmul)
                fg = glow if glow is not None else None
                self.canvas.fill(u, v, rw, rh, fc, a=a, shade_mode=shade_mode, border=border, glow=fg, glow_a=glow_a)

        if paint is not None:
            paint(self.canvas, rects)

        c = {
            "origin": [round(v, 3) for v in origin],
            "size": [round(v, 3) for v in size],
            "uv": uv_dict,
        }
        if inflate != 0.0:
            c["inflate"] = round(inflate, 3)
        if pivot is not None:
            c["pivot"] = [round(v, 3) for v in pivot]
        if rotation is not None:
            c["rotation"] = [round(v, 3) for v in rotation]
        if mirror:
            c["mirror"] = True
        self.bones[bone_name]["cubes"].append(c)
        return rects

    def to_json(self):
        return {
            "format_version": "1.12.0",
            "minecraft:geometry": [{
                "description": {
                    "identifier": self.identifier,
                    "texture_width": self.tw,
                    "texture_height": self.th,
                    "visible_bounds_width": self.vis_w,
                    "visible_bounds_height": self.vis_h,
                    "visible_bounds_offset": [0, self.vis_y, 0],
                },
                "bones": [self.bones[n] for n in self.bone_order],
            }]
        }

# ---------------------------------------------------------------------------
# Hero Palettes (rich, cohesive, cool-shadow / warm-highlight show palettes)
# ---------------------------------------------------------------------------
HEROES = {
    "ladybug": {
        "name": "Ladybug", "jewel": "Ladybug Earrings", "weapon": "Ladybug's Yo-Yo",
        "primary": "#DC143C", "dark": "#8E0B26", "light": "#FF476F",
        "secondary": "#161520", "accent": "#FF2E63", "glow": "#FF4D79",
        "trim": "#F8FAFC", "hair": "#131C3A", "hair_hi": "#2B427A", "eye": "#2E8BFF",
    },
    "cat": {
        "name": "Cat Noir", "jewel": "Cat Ring", "weapon": "Cat Noir's Baton",
        "primary": "#1A1D26", "dark": "#0D0F16", "light": "#353B4E",
        "secondary": "#282D3D", "accent": "#F2C94C", "glow": "#39FF7A",
        "trim": "#CBD5E1", "hair": "#F5D042", "hair_hi": "#FFF0A6", "eye": "#39FF7A",
    },
    "fox": {
        "name": "Rena Rouge", "jewel": "Fox Necklace", "weapon": "Rena Rouge's Flute",
        "primary": "#E56314", "dark": "#9E3B08", "light": "#FF8F3D",
        "secondary": "#F8F3E8", "accent": "#1B1822", "glow": "#FFB84D",
        "trim": "#FFE1A8", "hair": "#4A210D", "hair_hi": "#E86A17", "eye": "#D98A2B",
    },
    "turtle": {
        "name": "Carapace", "jewel": "Turtle Bracelet", "weapon": "Carapace's Shield",
        "primary": "#1F7A44", "dark": "#104526", "light": "#36B56A",
        "secondary": "#6FA34B", "accent": "#17201B", "glow": "#4CFFA0",
        "trim": "#B7E884", "hair": "#231B16", "hair_hi": "#3D2F26", "eye": "#8C5828",
    },
    "bee": {
        "name": "Queen Bee", "jewel": "Bee Comb", "weapon": "Queen Bee's Spinning Top",
        "primary": "#F2B705", "dark": "#B27F00", "light": "#FFE047",
        "secondary": "#17151D", "accent": "#2E2A38", "glow": "#FFE866",
        "trim": "#FFF7C2", "hair": "#F7D959", "hair_hi": "#FFF4B8", "eye": "#40A8E8",
    },
    "butterfly": {
        "name": "Hawk Moth", "jewel": "Butterfly Brooch", "weapon": "Hawk Moth's Cane",
        "primary": "#512B78", "dark": "#2C1447", "light": "#7E4BB0",
        "secondary": "#B9C0CE", "accent": "#ECE9F6", "glow": "#C96BFF",
        "trim": "#E2E8F0", "hair": "#D8C894", "hair_hi": "#F4ECC8", "eye": "#6FA3C8",
    },
    "peacock": {
        "name": "Mayura", "jewel": "Peacock Brooch", "weapon": "Mayura's Fan",
        "primary": "#17347A", "dark": "#0C1B44", "light": "#2C5AC2",
        "secondary": "#149AA8", "accent": "#C91C6A", "glow": "#2AE6F2",
        "trim": "#FF4FD8", "hair": "#16204D", "hair_hi": "#2E4799", "eye": "#E03A7C",
    },
    "dragon": {
        "name": "Ryuko", "jewel": "Dragon Choker", "weapon": "Ryuko's Dragon Sword",
        "primary": "#B81424", "dark": "#6E0812", "light": "#E83244",
        "secondary": "#16161F", "accent": "#F2C14E", "glow": "#FFD15C",
        "trim": "#5CE1E6", "hair": "#151F3E", "hair_hi": "#2E4480", "eye": "#B54A24",
    },
}

# ---------------------------------------------------------------------------
# 1. SCULPTED 3D SUITS (256x256 per-face UV, zero overlap, open player face!)
# ---------------------------------------------------------------------------
def paint_domino_mask(c: Canvas, rect, base_col, hi_col, spot_col=None, stripe_col=None, glow_rim=None, full_cowl=False):
    """Paints a sleek curved contoured domino mask across a 16x16 front face, leaving skin transparent!"""
    u, v, w, h = rect
    c.clear_rect(u, v, w, h)
    if full_cowl:
        # Hawk Moth's iconic sleek silver-steel cowl visor with sculpted eye & mouth cutouts!
        for dy in range(h):
            ny = dy / (h - 1)
            for dx in range(w):
                nx = dx / (w - 1)
                # Eye cutouts (rows 7..9, cols 3..5 and 10..12)
                if 7 <= dy <= 9 and (3 <= dx <= 5 or 10 <= dx <= 12):
                    continue
                # Chin/mouth opening (rows 12..14, cols 5..10)
                if 12 <= dy <= 14 and 5 <= dx <= 10:
                    continue
                spec = max(0.0, 1.0 - abs(nx - 0.35) * 2.5) ** 2
                col = shade(base_col, 0.84 + 0.28 * spec + 0.14 * (1 - ny))
                # Darker metallic seam down center forehead
                if dx in (7, 8) and dy < 7:
                    col = shade(col, 0.86)
                c.put(u + dx, v + dy, col)
        # Subtle glowing violet eye-visor rim
        if glow_rim:
            for ex in (2, 6, 9, 13):
                c.put(u + ex, v + 8, glow_rim, glow=glow_rim, glow_a=160)
        return

    # Contoured butterfly/domino mask across y=5..10 (sweeps up at temples, dips at nose bridge!)
    for dy in range(h):
        for dx in range(w):
            # Symmetric distance from center x=7.5
            ax = abs(dx - 7.5)
            in_mask = False
            if 5 <= dy <= 10:
                if ax <= 1.2 and 7 <= dy <= 9:
                    in_mask = True  # sleek nose bridge
                elif 1.2 < ax <= 5.8:
                    # Curved almond wing mask
                    cy = 7.9 - (ax - 2.0) * 0.28
                    rx, ry = 3.2, 2.55
                    if ((ax - 3.6) / rx) ** 2 + ((dy - cy) / ry) ** 2 <= 1.05:
                        in_mask = True
                elif 5.8 < ax <= 7.8 and 5 <= dy <= 8:
                    # Tapered cat/butterfly wing-tip at temples
                    if dy <= 8 - (ax - 6.0) * 0.9:
                        in_mask = True
            if not in_mask:
                continue
            # Clean transparent eye cutouts!
            if ((dx - 4.0) / 1.55) ** 2 + ((dy - 8.1) / 1.15) ** 2 <= 0.95:
                continue
            if ((dx - 11.0) / 1.55) ** 2 + ((dy - 8.1) / 1.15) ** 2 <= 0.95:
                continue
            # Shaded glossy mask surface
            f = 1.16 - 0.14 * (dy - 5) / 5.0 - 0.08 * (ax / 7.5)
            col = shade(base_col, f)
            if dy == 5:
                col = mix(col, hi_col, 0.45)
            if spot_col and ((dx in (2, 13) and dy == 7) or (dx in (7, 8) and dy == 7) or (dx in (4, 11) and dy == 6)):
                col = spot_col
            if stripe_col and dy in (6, 9) and ax > 2.2:
                col = stripe_col
            c.put(u + dx, v + dy, col, glow=glow_rim if (glow_rim and dy == 6 and ax in (2.5, 3.5, 4.5, 5.5)) else None, glow_a=120)

def paint_spots(c: Canvas, rect, spot_col, pts, radius=1.35):
    u, v, w, h = rect
    for sx, sy in pts:
        px = u + sx * w
        py = v + sy * h
        c.disc(px, py, radius, spot_col, rim=True)

def paint_torso_details(c: Canvas, rects, hid, h):
    prim, dark, hi = rgb(h["primary"]), rgb(h["dark"]), rgb(h["light"])
    sec, acc, glow, trim = rgb(h["secondary"]), rgb(h["accent"]), rgb(h["glow"]), rgb(h["trim"])
    fu, fv, fw, fh = rects["north"]
    bu, bv, bw, bh = rects["south"]

    # Base sculpted bodysuit on all faces
    for f in FACES:
        u, v, w, ht = rects[f]
        mode = "gloss" if hid in ("ladybug", "bee", "dragon") else ("metal" if hid == "cat" else "soft")
        c.fill(u, v, w, ht, prim, shade_mode=mode, grain=0.05)

    # Subtle high collar & anatomical rib/chest contour lines on front/back
    for (u, v, w, ht) in ((fu, fv, fw, fh), (bu, bv, bw, bh)):
        c.fill(u + 4, v, 8, 3, sec, shade_mode="soft", border=False)
        c.hline(u + 2, u + 13, v + 3, shade(prim, 0.72))
        c.hline(u + 1, u + 14, v + 18, sec)  # waist seam
        c.hline(u + 1, u + 14, v + 19, shade(sec, 0.75))

    if hid == "ladybug":
        pts = [(0.24,0.28),(0.76,0.28),(0.50,0.44),(0.22,0.62),(0.78,0.62),(0.50,0.78),(0.32,0.90),(0.68,0.90)]
        paint_spots(c, rects["north"], sec, pts, 1.55)
        paint_spots(c, rects["south"], sec, pts, 1.55)
        for sf in ("east", "west"):
            paint_spots(c, rects[sf], sec, [(0.5, 0.3), (0.5, 0.65)], 1.25)
        # Sleek red-rimmed black collar with glowing crimson micro-seam
        c.hline(fu + 4, fu + 11, fv + 2, glow, glow=glow, glow_a=150)
    elif hid == "cat":
        # Center silver zipper + glossy leather panels + pectoral seam
        c.vline(fu + 7, fv + 3, fv + 21, trim, glow=None)
        c.vline(fu + 8, fv + 3, fv + 21, shade(trim, 0.72))
        for y in range(4, 18, 4):
            c.put(fu + 7, fv + y, acc)
        # Subtle glowing green collar seam under gold bell
        c.hline(fu + 5, fu + 10, fv + 2, glow, glow=glow, glow_a=180)
        # Back shoulder-blade muscle seams
        c.fill(bu + 3, bv + 4, 4, 6, shade(prim, 1.18), border=False)
        c.fill(bu + 9, bv + 4, 4, 6, shade(prim, 1.18), border=False)
    elif hid == "fox":
        # Iconic fluffy white fox chest V-plastron & dark orange shoulder gradient!
        for dy in range(4, 19):
            half = max(1, int(5.5 - (dy - 4) * 0.25))
            c.hline(fu + 8 - half, fu + 7 + half, fv + dy, shade(sec, 1.04 - dy * 0.01))
        # Black lower-waist sash & bright orange trim
        c.fill(fu, fv + 17, 16, 4, acc, border=False)
        c.fill(bu, bv + 17, 16, 4, acc, border=False)
        c.hline(fu, fu + 15, fv + 17, glow, glow=glow, glow_a=170)
        c.hline(bu, bu + 15, bv + 17, glow, glow=glow, glow_a=170)
        # Pendant gem on white chest
        c.fill(fu + 6, fv + 4, 4, 3, acc, border=False)
        c.put(fu + 7, fv + 5, glow, glow=glow); c.put(fu + 8, fv + 5, trim, glow=trim)
    elif hid == "turtle":
        # Olive-green hexagonal armored plastron plates on chest
        c.fill(fu + 2, fv + 3, 12, 14, sec, shade_mode="soft")
        c.hline(fu + 3, fu + 12, fv + 8, dark)
        c.hline(fu + 3, fu + 12, fv + 13, dark)
        c.vline(fu + 7, fv + 3, fv + 17, dark)
        c.fill(fu + 6, fv + 5, 4, 3, glow, border=False, glow=glow, glow_a=200)
        # Dark strap harness crossing chest
        for i in range(14):
            c.put(fu + 2 + i * 11 // 13, fv + 3 + i, acc)
            c.put(fu + 13 - i * 11 // 13, fv + 3 + i, acc)
        c.fill(fu, fv + 18, 16, 3, acc)
        c.fill(fu + 6, fv + 18, 4, 3, glow, glow=glow)
    elif hid == "bee":
        # Iconic bold black diagonal-chevron wasp stripes & black chest yoke!
        c.fill(fu, fv, 16, 6, sec, shade_mode="gloss", border=False)
        c.fill(bu, bv, 16, 6, sec, shade_mode="gloss", border=False)
        for sy in (9, 14, 19):
            c.fill(fu, fv + sy, 16, 3, sec, shade_mode="gloss", border=False)
            c.fill(bu, bv + sy, 16, 3, sec, shade_mode="gloss", border=False)
            c.hline(fu, fu + 15, fv + sy - 1, glow, glow=glow, glow_a=150)
        for sf in ("east", "west"):
            u, v, w, ht = rects[sf]
            c.fill(u, v, w, 6, sec, border=False)
            for sy in (9, 14, 19):
                c.fill(u, v + sy, w, 3, sec, border=False)
    elif hid == "butterfly":
        # Crisp tailored deep-purple double-breasted waistcoat with white butterfly-wing lapels!
        c.fill(fu + 4, fv + 2, 8, 19, dark, shade_mode="soft")
        # White butterfly-shaped cravat lapels!
        for dy in range(3, 12):
            span = 1 + int(math.sin((dy - 3) / 8.0 * math.pi) * 4.5)
            c.hline(fu + 8 - span, fu + 7 + span, fv + dy, acc)
        # Glowing violet butterfly brooch pin at throat!
        c.fill(fu + 6, fv + 5, 4, 3, glow, border=False, glow=glow)
        c.put(fu + 7, fv + 6, (255, 255, 255), glow=(255, 255, 255))
        # Double row silver waistcoat buttons
        for by in (12, 15, 18):
            c.put(fu + 5, fv + by, trim)
            c.put(fu + 10, fv + by, trim)
    elif hid == "peacock":
        # Regal midnight-cobalt bodice with cascading teal/magenta feather embroidery & brooch!
        c.fill(fu + 3, fv + 3, 10, 14, dark, shade_mode="gloss")
        for dy in range(4, 16):
            span = max(1, 5 - (dy - 4) // 2)
            col = mix(sec, trim, (dy - 4) / 12.0)
            c.hline(fu + 8 - span, fu + 7 + span, fv + dy, col)
        # Glowing peacock fan brooch
        c.fill(fu + 6, fv + 4, 4, 4, glow, border=False, glow=glow)
        c.put(fu + 7, fv + 5, trim, glow=trim); c.put(fu + 8, fv + 5, trim, glow=trim)
        # Crisp magenta-cyan waist sash
        c.fill(fu, fv + 17, 16, 3, trim, border=False)
        c.hline(fu, fu + 15, fv + 18, glow, glow=glow, glow_a=180)
    elif hid == "dragon":
        # Iconic bold crimson & obsidian asymmetrical Eastern dragon suit with glowing gold trim!
        c.fill(fu, fv, 16, 5, sec, shade_mode="gloss", border=False)
        c.fill(bu, bv, 16, 5, sec, shade_mode="gloss", border=False)
        # Diagonal black & gold chest wrap
        for dy in range(4, 20):
            edge = int(12 - (dy - 4) * 0.55)
            c.hline(fu, fu + max(2, edge - 2), fv + dy, sec)
            c.put(fu + max(2, edge - 1), fv + dy, acc, glow=glow)
            c.put(fu + max(2, edge), fv + dy, acc, glow=glow)
        # Gold chest emblem (dragon bead)
        c.disc(fu + 7.5, fv + 8.5, 2.1, acc, glow=glow)
        c.put(fu + 7, fv + 8, trim, glow=trim)
        # Gold-trimmed black waist obi
        c.fill(fu, fv + 18, 16, 4, sec)
        c.hline(fu, fu + 15, fv + 18, acc, glow=glow)
        c.hline(bu, bu + 15, bv + 18, acc, glow=glow)

def paint_limb_details(c: Canvas, rects, hid, h, is_arm=True):
    prim, dark, sec = rgb(h["primary"]), rgb(h["dark"]), rgb(h["secondary"])
    acc, glow, trim = rgb(h["accent"]), rgb(h["glow"]), rgb(h["trim"])
    for f in FACES:
        u, v, w, ht = rects[f]
        mode = "metal" if hid == "cat" else ("gloss" if hid in ("ladybug", "bee", "dragon") else "soft")
        c.fill(u, v, w, ht, prim, shade_mode=mode, grain=0.04)
        if f in ("north", "south", "east", "west") and ht >= 16:
            if hid == "ladybug":
                paint_spots(c, rects[f], sec, [(0.38, 0.25), (0.65, 0.55), (0.42, 0.80)], 1.15)
            elif hid == "cat":
                # Sleek dark leather gauntlet / thigh cuff + glowing green seam
                c.fill(u, v + ht - 7, w, 7, dark, shade_mode="metal")
                c.hline(u, u + w - 1, v + ht - 7, glow, glow=glow, glow_a=170)
                if is_arm:
                    c.hline(u, u + w - 1, v + ht - 2, acc)
            elif hid == "fox":
                # Crisp white glove/sock cuff + black forearm/shin fade!
                c.fill(u, v + ht - 9, w, 9, acc, border=False)
                c.fill(u, v + ht - 11, w, 2, sec, border=False)
                c.hline(u, u + w - 1, v + ht - 11, glow, glow=glow, glow_a=140)
            elif hid == "turtle":
                c.fill(u, v + ht - 8, w, 8, dark)
                c.fill(u, v + 5, w, 3, sec, border=False)
                c.hline(u, u + w - 1, v + ht - 8, glow, glow=glow, glow_a=160)
            elif hid == "bee":
                c.fill(u, v, w, 5, sec, border=False)
                c.fill(u, v + ht - 8, w, 8, sec, border=False)
                c.hline(u, u + w - 1, v + 10, sec)
                c.hline(u, u + w - 1, v + 11, sec)
                c.hline(u, u + w - 1, v + ht - 8, glow, glow=glow, glow_a=160)
            elif hid == "butterfly":
                # Crisp tailored black dress gloves / dark trousers with silver cuff
                if is_arm:
                    c.fill(u, v + ht - 6, w, 6, (26, 20, 38))
                    c.hline(u, u + w - 1, v + ht - 6, trim)
                else:
                    c.fill(u, v, w, ht, dark, shade_mode="soft")
                    c.vline(u + w // 2, v, v + ht - 1, shade(prim, 1.15))
            elif hid == "peacock":
                c.fill(u, v + ht - 8, w, 8, dark, border=False)
                c.hline(u, u + w - 1, v + ht - 8, glow, glow=glow, glow_a=170)
                c.hline(u, u + w - 1, v + ht - 7, trim)
            elif hid == "dragon":
                c.fill(u, v + ht - 8, w, 8, sec, border=False)
                c.hline(u, u + w - 1, v + ht - 8, acc, glow=glow)
                c.hline(u, u + w - 1, v + 6, acc, glow=glow, glow_a=140)

def paint_boot_details(c: Canvas, rects, hid, h):
    prim, dark, sec = rgb(h["primary"]), rgb(h["dark"]), rgb(h["secondary"])
    acc, glow, trim = rgb(h["accent"]), rgb(h["glow"]), rgb(h["trim"])
    base = dark if hid in ("cat", "butterfly", "peacock", "turtle") else (sec if hid in ("fox", "bee", "dragon") else prim)
    for f in FACES:
        u, v, w, ht = rects[f]
        c.fill(u, v, w, ht, base, shade_mode="metal" if hid == "cat" else "gloss")
        if f in ("north", "south", "east", "west") and ht >= 6:
            c.hline(u, u + w - 1, v + 0, glow, glow=glow, glow_a=190)
            c.hline(u, u + w - 1, v + 1, trim if hid in ("butterfly", "fox", "ladybug") else acc)
            c.hline(u, u + w - 1, v + ht - 1, (14, 14, 20))  # sole
            if hid == "ladybug":
                paint_spots(c, rects[f], sec, [(0.35, 0.52), (0.72, 0.48)], 1.0)

def build_suit(hid, h):
    g = GeoBuilder(f"geometry.miraculousmod.suit_{hid}", 256, 256, vis_w=2.4, vis_h=3.0, vis_y=1.1)
    # Exact GeckoLib 4 GeoArmorRenderer bones
    g.bone("armorHead", [0, 24, 0])
    g.bone("armorBody", [0, 24, 0])
    g.bone("armorRightArm", [-5, 22, 0])
    g.bone("armorLeftArm", [5, 22, 0])
    g.bone("armorRightLeg", [-1.9, 12, 0])
    g.bone("armorLeftLeg", [1.9, 12, 0])
    g.bone("armorRightBoot", [-1.9, 12, 0])
    g.bone("armorLeftBoot", [1.9, 12, 0])

    prim, dark, hi = rgb(h["primary"]), rgb(h["dark"]), rgb(h["light"])
    sec, acc, glow, trim = rgb(h["secondary"]), rgb(h["accent"]), rgb(h["glow"]), rgb(h["trim"])
    hair, hair_hi = rgb(h["hair"]), rgb(h["hair_hi"])

    # --- HEAD SHELL: open player face + sculpted domino mask (16x16 per face!) ---
    def paint_head(c, rects):
        for f in FACES:
            c.clear_rect(*rects[f])
        if hid == "butterfly":
            # Full sculpted silver cowl on all 4 sides + top
            for f in ("south", "east", "west", "up"):
                c.fill(*rects[f], sec, shade_mode="metal", grain=0.03)
            paint_domino_mask(c, rects["north"], sec, trim, glow_rim=glow, full_cowl=True)
        else:
            mask_col = prim if hid in ("ladybug", "fox", "bee", "turtle", "dragon") else (prim if hid == "peacock" else rgb("#161822"))
            spot_col = sec if hid == "ladybug" else None
            stripe_col = sec if hid == "bee" else None
            paint_domino_mask(c, rects["north"], mask_col, hi, spot_col=spot_col, stripe_col=stripe_col,
                              glow_rim=glow if hid in ("cat", "dragon", "peacock") else None)
            # Subtle mask temple straps on east/west sides near eye level (facing -Z north front)
            for sf in ("east", "west"):
                u, v, w, ht = rects[sf]
                c.fill(u + (w - 4 if sf == "east" else 0), v + 6, 4, 3, shade(mask_col, 0.85), border=False)
            # Sculpted hair cap crown on back/top/rear sides (keeps face 100% visible!)
            if hid in ("ladybug", "cat", "fox", "bee", "dragon", "peacock"):
                c.grad_v(*rects["south"], hair_hi, hair)
                c.fill(*rects["up"], hair_hi, shade_mode="gloss", grain=0.08)
                for sf in ("east", "west"):
                    u, v, w, ht = rects[sf]
                    if sf == "east":
                        c.grad_v(u, v, w - 5, 11, hair_hi, hair)
                    else:
                        c.grad_v(u + 5, v, w - 5, 11, hair_hi, hair)
            elif hid == "turtle":
                # Carapace's iconic dark-green hooded cowl framing the head!
                for f in ("south", "east", "west", "up"):
                    c.fill(*rects[f], prim, shade_mode="soft", grain=0.05)
                # Glowing trim along front edge of hood
                c.hline(rects["up"][0], rects["up"][0] + 15, rects["up"][1] + 15, glow, glow=glow, glow_a=150)

    g.cube("armorHead", [-4, 24, -4], [8, 8, 8], res=(16, 16, 16), inflate=0.42, paint=paint_head)

    # Sculpted 3D swept bangs / hairline crest & subtle ear jewels on head (non-blocky!)
    if hid != "butterfly":
        # Raised contoured 3D mask wing-tips flanking the temples!
        mcol = prim if hid != "cat" else rgb("#1C202E")
        g.cube("armorHead", [-4.6, 27.6, -4.55], [1.4, 1.3, 0.35], res=(4, 4, 2), col=mcol,
               pivot=[-3.8, 28.2, -4.4], rotation=[0, 16, -24], shade_mode="gloss")
        g.cube("armorHead", [3.2, 27.6, -4.55], [1.4, 1.3, 0.35], res=(4, 4, 2), col=mcol,
               pivot=[3.8, 28.2, -4.4], rotation=[0, -16, 24], shade_mode="gloss")

    # --- CORE TORSO, ARMS, LEGS, BOOTS (2x resolution!) ---
    g.cube("armorBody", [-4, 12, -2], [8, 12, 4], res=(16, 24, 8), inflate=0.34,
           paint=lambda c, r: paint_torso_details(c, r, hid, h))
    g.cube("armorRightArm", [-8, 12, -2], [4, 12, 4], res=(8, 24, 8), inflate=0.32,
           paint=lambda c, r: paint_limb_details(c, r, hid, h, True))
    g.cube("armorLeftArm", [4, 12, -2], [4, 12, 4], res=(8, 24, 8), inflate=0.32,
           paint=lambda c, r: paint_limb_details(c, r, hid, h, True))
    g.cube("armorRightLeg", [-3.9, 0, -2], [4, 12, 4], res=(8, 24, 8), inflate=0.26,
           paint=lambda c, r: paint_limb_details(c, r, hid, h, False))
    g.cube("armorLeftLeg", [-0.1, 0, -2], [4, 12, 4], res=(8, 24, 8), inflate=0.26,
           paint=lambda c, r: paint_limb_details(c, r, hid, h, False))
    g.cube("armorRightBoot", [-3.9, 0, -2], [4, 5.2, 4], res=(8, 10, 8), inflate=0.44,
           paint=lambda c, r: paint_boot_details(c, r, hid, h))
    g.cube("armorLeftBoot", [-0.1, 0, -2], [4, 5.2, 4], res=(8, 10, 8), inflate=0.44,
           paint=lambda c, r: paint_boot_details(c, r, hid, h))

    # --- Sculpted sleek belt & buckle on armorBody (all heroes) ---
    g.cube("armorBody", [-4.3, 12.6, -2.35], [8.6, 1.3, 4.7], res=(16, 3, 8), col=sec, shade_mode="metal")
    g.cube("armorBody", [-1.2, 12.3, -2.65], [2.4, 1.9, 0.55], res=(6, 4, 2), col=acc, glow=glow, glow_a=190, shade_mode="metal")

    # --- Sleek sculpted shoulder caps / pads (adds instant heroic silhouette!) ---
    cap_col = sec if hid in ("bee", "dragon") else (dark if hid == "cat" else prim)
    g.cube("armorRightArm", [-8.5, 21.0, -2.4], [4.6, 3.0, 4.8], res=(8, 6, 8), col=cap_col, shade_mode="gloss",
           pivot=[-6, 22.5, 0], rotation=[0, 0, 8])
    g.cube("armorLeftArm", [3.9, 21.0, -2.4], [4.6, 3.0, 4.8], res=(8, 6, 8), col=cap_col, shade_mode="gloss",
           pivot=[6, 22.5, 0], rotation=[0, 0, -8])

    # --- HERO-SPECIFIC SCULPTED 3D SILHOUETTE & ANIMATED CHILD BONES ---
    if hid == "ladybug":
        # Swept asymmetric dark-blue bangs
        g.cube("armorHead", [-4.2, 30.2, -4.65], [5.2, 2.2, 0.7], res=(10, 4, 2), col=hair, rotation=[0, 0, -8], pivot=[-1.5, 31.3, -4.3])
        g.cube("armorHead", [0.8, 30.6, -4.6], [3.4, 1.8, 0.7], res=(6, 4, 2), col=hair_hi, rotation=[0, 0, 12], pivot=[2.5, 31.5, -4.2])
        # Glowing spotted Ladybug earrings!
        for sx in (-4.6, 4.1):
            g.cube("armorHead", [sx, 26.2, -0.6], [0.55, 1.1, 1.1], res=(2, 3, 3), col=prim, glow=glow)
        # Iconic twin bouncy blue pigtails with flowing crimson ribbons!
        for side, sgn in (("left", 1), ("right", -1)):
            g.bone(f"pigtail_{side}", [sgn * 4.4, 28.4, 3.6], parent="armorHead")
            g.cube(f"pigtail_{side}", [sgn * 4.4 - 1.1, 25.4, 3.0], [2.2, 3.6, 2.2], res=(5, 8, 5), col=hair,
                   pivot=[sgn * 4.4, 28.4, 3.6], rotation=[18, 0, sgn * 20], shade_mode="gloss")
            g.cube(f"pigtail_{side}", [sgn * 4.4 - 0.85, 22.6, 3.9], [1.7, 3.2, 1.7], res=(4, 7, 4), col=hair_hi,
                   pivot=[sgn * 4.4, 25.6, 4.4], rotation=[24, 0, sgn * 14], shade_mode="gloss")
            # Crimson hair tie & twin flowing ribbons
            g.cube(f"pigtail_{side}", [sgn * 4.4 - 1.25, 27.6, 2.9], [2.5, 0.9, 2.4], res=(6, 2, 6), col=prim, glow=glow)
            g.bone(f"ribbon_{side}", [sgn * 4.4, 27.6, 4.8], parent=f"pigtail_{side}")
            g.cube(f"ribbon_{side}", [sgn * 4.4 - 0.55, 21.8, 4.7], [1.1, 5.8, 0.3], res=(3, 12, 1), col=hi, glow=glow, glow_a=150,
                   pivot=[sgn * 4.4, 27.6, 4.8], rotation=[34, 0, sgn * 24])
        # Hip yo-yo holster
        g.cube("armorBody", [3.6, 11.4, 0.5], [1.8, 3.0, 3.0], res=(4, 7, 7), col=prim,
               paint=lambda c, r: (c.fill(*r["east"], prim, shade_mode="gloss"), paint_spots(c, r["east"], sec, [(0.5,0.5),(0.25,0.3),(0.75,0.3),(0.25,0.7),(0.75,0.7)], 0.85)))

    elif hid == "cat":
        # Tousled golden-blonde bangs sweeping dramatically across forehead
        g.cube("armorHead", [-4.3, 30.0, -4.7], [3.6, 2.5, 0.9], res=(7, 5, 2), col=hair, rotation=[0, 0, -14], pivot=[-2.5, 31.5, -4.2])
        g.cube("armorHead", [-1.0, 30.5, -4.75], [3.2, 2.0, 0.9], res=(6, 4, 2), col=hair_hi, rotation=[0, 0, 10], pivot=[0.5, 31.6, -4.3])
        g.cube("armorHead", [1.6, 30.1, -4.65], [2.8, 2.3, 0.85], res=(6, 5, 2), col=hair, rotation=[0, 0, 18], pivot=[3.0, 31.4, -4.2])
        # Sleek sculpted layered pointed Cat Ears!
        for side, sgn in (("left", 1), ("right", -1)):
            g.bone(f"ear_{side}", [sgn * 2.9, 32.3, -0.4], parent="armorHead")
            g.cube(f"ear_{side}", [sgn * 2.9 - 1.15, 32.0, -1.1], [2.3, 2.8, 1.5], res=(6, 7, 4), col=prim,
                   pivot=[sgn * 2.9, 32.2, -0.4], rotation=[10, sgn * -12, sgn * 16], shade_mode="metal")
            g.cube(f"ear_{side}", [sgn * 2.9 - 0.7, 34.4, -0.75], [1.4, 1.6, 1.0], res=(4, 4, 3), col=dark,
                   pivot=[sgn * 2.9, 32.2, -0.4], rotation=[10, sgn * -12, sgn * 16])
            # Subtle inner emerald/dark ear recess
            g.cube(f"ear_{side}", [sgn * 2.9 - 0.6, 32.5, -1.2], [1.2, 1.7, 0.3], res=(3, 4, 1), col=rgb("#1F4730"), glow=glow, glow_a=90,
                   pivot=[sgn * 2.9, 32.2, -0.4], rotation=[10, sgn * -12, sgn * 16])
        # Iconic gleaming 3D gold Cat Bell at throat!
        g.cube("armorBody", [-1.15, 21.1, -3.15], [2.3, 2.3, 1.7], res=(6, 6, 4), col=acc, shade_mode="metal", glow=acc, glow_a=140)
        g.cube("armorBody", [-0.6, 21.4, -3.28], [1.2, 0.6, 0.3], res=(3, 2, 1), col=dark)
        # Holstered baton across lower back
        g.cube("armorBody", [-3.6, 13.0, 2.45], [7.2, 1.2, 1.2], res=(14, 3, 3), col=trim, shade_mode="metal",
               pivot=[0, 13.6, 3.0], rotation=[0, 0, -28])
        # Articulated 4-segment leather belt-tail!
        g.bone("tail_1", [0, 13.0, 2.4], parent="armorBody")
        g.cube("tail_1", [-0.55, 11.4, 2.2], [1.1, 1.1, 4.2], res=(3, 3, 8), col=dark, pivot=[0, 12.2, 2.4], rotation=[-24, 0, 0])
        g.bone("tail_2", [0, 10.6, 5.9], parent="tail_1")
        g.cube("tail_2", [-0.48, 9.8, 5.6], [0.96, 0.96, 4.2], res=(3, 3, 8), col=prim, pivot=[0, 10.4, 5.9], rotation=[-12, 0, 0])
        g.bone("tail_3", [0, 9.4, 9.5], parent="tail_2")
        g.cube("tail_3", [-0.42, 8.9, 9.2], [0.84, 0.84, 3.8], res=(3, 3, 8), col=dark, glow=glow, glow_a=90, pivot=[0, 9.4, 9.5], rotation=[18, 0, 0])

    elif hid == "fox":
        # Wavy chestnut-to-orange swept bangs & high ponytail
        g.cube("armorHead", [-4.2, 30.2, -4.6], [4.5, 2.1, 0.8], res=(9, 4, 2), col=hair, rotation=[0, 0, -10], pivot=[-2, 31.2, -4.2])
        g.cube("armorHead", [0.4, 30.2, -4.6], [3.8, 2.1, 0.8], res=(8, 4, 2), col=hair_hi, rotation=[0, 0, 12], pivot=[2.3, 31.2, -4.2])
        g.bone("ponytail", [0, 29.8, 4.2], parent="armorHead")
        g.cube("ponytail", [-1.6, 24.0, 3.9], [3.2, 6.2, 2.4], res=(6, 12, 5), col=hair, pivot=[0, 29.8, 4.2], rotation=[22, 0, 0])
        g.cube("ponytail", [-1.3, 21.0, 5.2], [2.6, 3.6, 2.0], res=(5, 7, 4), col=hair_hi, pivot=[0, 24.2, 5.8], rotation=[28, 0, 0])
        # Tall tufted Fox Ears (orange outside, fluffy white inside, glowing amber tip!)
        for side, sgn in (("left", 1), ("right", -1)):
            g.bone(f"ear_{side}", [sgn * 2.9, 32.2, -0.5], parent="armorHead")
            g.cube(f"ear_{side}", [sgn * 2.9 - 1.25, 32.0, -1.2], [2.5, 3.8, 1.6], res=(6, 9, 4), col=prim,
                   pivot=[sgn * 2.9, 32.2, -0.5], rotation=[10, sgn * -14, sgn * 18])
            g.cube(f"ear_{side}", [sgn * 2.9 - 0.75, 32.6, -1.3], [1.5, 2.5, 0.3], res=(4, 6, 1), col=sec,
                   pivot=[sgn * 2.9, 32.2, -0.5], rotation=[10, sgn * -14, sgn * 18])
            g.cube(f"ear_{side}", [sgn * 2.9 - 0.7, 35.4, -0.8], [1.4, 1.5, 1.1], res=(4, 4, 3), col=sec, glow=glow, glow_a=120,
                   pivot=[sgn * 2.9, 32.2, -0.5], rotation=[10, sgn * -14, sgn * 18])
        # Fluffy curved 3-segment Fox-Tail sash!
        g.bone("tail_1", [0, 12.8, 2.5], parent="armorBody")
        g.cube("tail_1", [-1.6, 9.8, 2.2], [3.2, 3.2, 5.2], res=(7, 7, 10), col=prim, pivot=[0, 11.4, 2.5], rotation=[-32, 0, 0])
        g.bone("tail_2", [0, 8.6, 6.2], parent="tail_1")
        g.cube("tail_2", [-1.9, 7.6, 5.8], [3.8, 3.8, 4.6], res=(8, 8, 9), col=hi, pivot=[0, 9.2, 6.2], rotation=[-10, 0, 0])
        g.bone("tail_3", [0, 7.8, 9.8], parent="tail_2")
        g.cube("tail_3", [-1.5, 7.0, 9.6], [3.0, 3.0, 4.2], res=(6, 6, 8), col=sec, glow=glow, glow_a=110, pivot=[0, 8.4, 9.8], rotation=[16, 0, 0])

    elif hid == "turtle":
        # Sculpted peaked hood brim & glowing amber-tinted visor rim
        g.cube("armorHead", [-4.5, 31.8, -5.0], [9.0, 1.1, 1.6], res=(16, 3, 4), col=prim, rotation=[12, 0, 0], pivot=[0, 32.3, -4.2])
        g.cube("armorHead", [-3.8, 27.9, -4.65], [7.6, 1.7, 0.35], res=(14, 4, 1), col=rgb("#E5C04B"), a=185, glow=glow, glow_a=130)
        # Iconic beveled hexagonal 3D Turtle-Shell backpack!
        g.bone("shell_pack", [0, 18.0, 2.6], parent="armorBody")
        g.cube("shell_pack", [-4.4, 13.0, 2.3], [8.8, 10.4, 2.2], res=(14, 16, 5), col=dark, shade_mode="metal")
        g.cube("shell_pack", [-3.6, 13.8, 4.2], [7.2, 8.8, 1.6], res=(12, 14, 4), col=sec,
               paint=lambda c, r: (
                   c.fill(*r["south"], sec, shade_mode="gloss"),
                   c.fill(r["south"][0]+4, r["south"][1]+5, 4, 4, glow, glow=glow),
                   c.hline(r["south"][0]+2, r["south"][0]+9, r["south"][1]+4, dark),
                   c.hline(r["south"][0]+2, r["south"][0]+9, r["south"][1]+9, dark),
               ))
        # Armored knee & elbow guards
        for bn, ox in (("armorRightLeg", -3.4), ("armorLeftLeg", 0.4)):
            g.cube(bn, [ox, 4.8, -2.55], [3.0, 2.6, 0.65], res=(6, 5, 2), col=sec, glow=glow, glow_a=130)

    elif hid == "bee":
        # Golden-blonde swept crown hair + high iconic chignon bun + Bee Comb crown jewel!
        g.cube("armorHead", [-4.2, 30.3, -4.6], [8.4, 2.0, 0.85], res=(14, 4, 2), col=hair, shade_mode="gloss")
        g.bone("ponytail", [0, 31.8, 2.8], parent="armorHead")
        g.cube("ponytail", [-2.2, 31.2, 1.4], [4.4, 3.8, 3.8], res=(8, 7, 7), col=hair_hi, shade_mode="gloss")
        g.cube("ponytail", [-1.4, 24.5, 4.4], [2.8, 7.6, 2.2], res=(6, 14, 5), col=hair, pivot=[0, 31.6, 3.8], rotation=[20, 0, 0])
        # Ornate golden Bee Comb pinned to bun!
        g.cube("armorHead", [-2.0, 34.4, 0.8], [4.0, 1.4, 0.9], res=(8, 3, 2), col=prim, glow=glow, shade_mode="metal", rotation=[-22, 0, 0], pivot=[0, 34.4, 1.2])
        # Twin translucent gossamer iridescent Bee Wings!
        for side, sgn in (("left", 1), ("right", -1)):
            g.bone(f"wing_{side}", [sgn * 1.6, 21.0, 2.7], parent="armorBody")
            g.cube(f"wing_{side}", [sgn * (1.4 if sgn > 0 else 9.6), 17.8, 2.8], [8.2, 4.8, 0.3], res=(14, 8, 1),
                   col=trim, a=145, glow=glow, glow_a=110, pivot=[sgn * 1.6, 20.6, 2.7], rotation=[10, sgn * -28, sgn * 18])
            g.cube(f"wing_{side}", [sgn * (1.4 if sgn > 0 else 7.0), 14.8, 2.9], [5.6, 3.2, 0.3], res=(10, 6, 1),
                   col=trim, a=130, glow=glow, glow_a=95, pivot=[sgn * 1.6, 16.8, 2.7], rotation=[12, sgn * -34, sgn * -12])

    elif hid == "butterfly":
        # Dramatic tall upturned aristocratic collar framing Hawk Moth's silver cowl!
        g.cube("armorBody", [-4.6, 22.8, -1.2], [0.6, 3.8, 3.8], res=(2, 8, 8), col=prim, pivot=[-4.3, 23.0, 0.6], rotation=[0, 0, -18])
        g.cube("armorBody", [4.0, 22.8, -1.2], [0.6, 3.8, 3.8], res=(2, 8, 8), col=prim, pivot=[4.3, 23.0, 0.6], rotation=[0, 0, 18])
        g.cube("armorBody", [-4.5, 22.8, 2.2], [9.0, 4.2, 0.6], res=(16, 8, 2), col=dark, pivot=[0, 23.0, 2.5], rotation=[18, 0, 0])
        # Sweeping split aristocratic coattails!
        g.bone("cape", [0, 13.0, 2.4], parent="armorBody")
        g.cube("cape", [-4.3, 3.2, 2.2], [4.0, 9.8, 0.45], res=(8, 18, 1), col=prim, pivot=[-2.3, 13.0, 2.4], rotation=[14, 0, -6])
        g.cube("cape", [0.3, 3.2, 2.2], [4.0, 9.8, 0.45], res=(8, 18, 1), col=prim, pivot=[2.3, 13.0, 2.4], rotation=[14, 0, 6])
        # Subtle glowing violet lapel butterfly crest on chest
        g.cube("armorBody", [-2.2, 19.6, -2.65], [4.4, 2.2, 0.3], res=(9, 5, 1), col=acc, glow=glow, glow_a=120)

    elif hid == "peacock":
        # Mayura's iconic tilted crimson-and-navy wide-brimmed feathered pillbox hat!
        g.bone("hat_crest", [1.4, 32.0, 0.0], parent="armorHead")
        g.cube("hat_crest", [-4.6, 31.8, -4.4], [9.6, 0.7, 9.2], res=(16, 2, 16), col=dark,
               pivot=[0.5, 32.2, 0.0], rotation=[-8, 0, -14])
        g.cube("hat_crest", [-2.4, 32.4, -2.4], [5.4, 2.4, 5.2], res=(10, 5, 10), col=prim,
               pivot=[0.5, 32.2, 0.0], rotation=[-8, 0, -14])
        # Sweeping crimson-magenta plume feather on hat!
        g.cube("hat_crest", [1.8, 33.4, -0.5], [1.6, 5.8, 0.35], res=(4, 12, 1), col=acc, glow=trim, glow_a=170,
               pivot=[2.6, 33.4, -0.3], rotation=[12, -16, -34])
        # High dramatic feathered collar
        g.cube("armorBody", [-4.6, 22.8, 1.8], [9.2, 3.8, 0.5], res=(16, 7, 1), col=sec, glow=glow, glow_a=130, pivot=[0, 23.0, 2.0], rotation=[20, 0, 0])
        # Cascading iridescent 5-feather peacock tail-train!
        g.bone("tail_fan", [0, 12.8, 2.5], parent="armorBody")
        for i in range(-2, 3):
            ang = i * 19
            g.cube("tail_fan", [-1.2 + i * 0.4, 2.4 + abs(i) * 1.1, 2.5], [2.4, 10.6 - abs(i) * 1.0, 0.32],
                   res=(6, 18, 1), pivot=[0, 12.8, 2.6], rotation=[18 + abs(i) * 3, 0, ang],
                   paint=lambda c, r, _sec=sec, _prim=prim, _trim=trim, _glow=glow: (
                       c.grad_v(*r["south"], _prim, _sec),
                       c.grad_v(*r["north"], _prim, _sec),
                       c.disc(r["south"][0] + 2.5, r["south"][1] + 13.5, 1.9, _trim, glow=_trim),
                       c.disc(r["south"][0] + 2.5, r["south"][1] + 13.5, 0.9, _glow, glow=_glow),
                   ))

    elif hid == "dragon":
        # Sleek midnight-blue angled bob-cut bangs
        g.cube("armorHead", [-4.3, 29.8, -4.65], [4.0, 2.6, 0.8], res=(8, 5, 2), col=hair, rotation=[0, 0, -10], pivot=[-2.3, 31.2, -4.2])
        g.cube("armorHead", [0.4, 30.2, -4.65], [3.9, 2.2, 0.8], res=(8, 4, 2), col=hair_hi, rotation=[0, 0, 10], pivot=[2.3, 31.3, -4.2])
        # Iconic twin curved black-and-gold Dragon Horns!
        for side, sgn in (("left", 1), ("right", -1)):
            g.bone(f"horn_{side}", [sgn * 2.6, 32.0, -1.2], parent="armorHead")
            g.cube(f"horn_{side}", [sgn * 2.6 - 0.75, 31.8, -1.8], [1.5, 3.0, 1.4], res=(4, 6, 4), col=sec,
                   pivot=[sgn * 2.6, 32.0, -1.2], rotation=[-28, 0, sgn * 18])
            g.cube(f"horn_{side}", [sgn * 2.6 - 0.5, 34.4, -0.4], [1.0, 2.8, 1.0], res=(3, 6, 3), col=acc, glow=glow,
                   pivot=[sgn * 2.6, 34.4, -0.2], rotation=[-46, 0, sgn * 24])
        # Dramatic crimson-and-gold upright warrior collar + twin flowing obi sash ribbons!
        g.cube("armorBody", [-4.5, 23.0, 1.9], [9.0, 3.2, 0.5], res=(16, 6, 1), col=sec, pivot=[0, 23.0, 2.1], rotation=[16, 0, 0])
        g.bone("sash_left", [2.6, 13.0, 2.5], parent="armorBody")
        g.bone("sash_right", [-2.6, 13.0, 2.5], parent="armorBody")
        for side, sgn in (("left", 1), ("right", -1)):
            g.cube(f"sash_{side}", [sgn * 2.6 - 0.9, 4.2, 2.4], [1.8, 8.8, 0.3], res=(4, 16, 1),
                   col=prim, glow=glow, glow_a=120, pivot=[sgn * 2.6, 13.0, 2.5], rotation=[16, 0, sgn * 14])

    write_json(ASSETS / "geo" / f"suit_{hid}.geo.json", g.to_json())
    g.canvas.save(ASSETS / "textures" / "armor" / f"suit_{hid}.png", save_glow=True)

    # Secondary gentle idle animations for animated suit child bones
    sb = {}
    if hid == "ladybug":
        sb = {
            "pigtail_left": {"rotation": {"0.0": [0,0,0], "0.8": [6,0,5], "1.6": [0,0,0]}},
            "pigtail_right": {"rotation": {"0.0": [0,0,0], "0.8": [6,0,-5], "1.6": [0,0,0]}},
            "ribbon_left": {"rotation": {"0.0": [0,0,0], "0.4": [14,8,6], "0.8": [-6,-6,-4], "1.2": [10,4,8], "1.6": [0,0,0]}},
            "ribbon_right": {"rotation": {"0.0": [0,0,0], "0.4": [10,-8,-6], "0.8": [-6,6,4], "1.2": [14,-4,-8], "1.6": [0,0,0]}},
        }
    elif hid == "cat":
        sb = {
            "ear_left": {"rotation": {"0.0": [0,0,0], "1.0": [0,0,0], "1.15": [-8,0,10], "1.3": [0,0,0], "2.0": [0,0,0]}},
            "tail_1": {"rotation": {"0.0": [0,-12,0], "1.0": [0,12,0], "2.0": [0,-12,0]}},
            "tail_2": {"rotation": {"0.0": [0,-18,0], "1.0": [0,18,0], "2.0": [0,-18,0]}},
            "tail_3": {"rotation": {"0.0": [6,-22,0], "1.0": [-6,22,0], "2.0": [6,-22,0]}},
        }
    elif hid == "fox":
        sb = {
            "ponytail": {"rotation": {"0.0": [0,0,0], "0.9": [8,0,4], "1.8": [0,0,0]}},
            "tail_1": {"rotation": {"0.0": [0,-10,0], "0.9": [0,10,0], "1.8": [0,-10,0]}},
            "tail_2": {"rotation": {"0.0": [4,-14,0], "0.9": [-4,14,0], "1.8": [4,-14,0]}},
            "tail_3": {"rotation": {"0.0": [6,-16,0], "0.9": [-6,16,0], "1.8": [6,-16,0]}},
        }
    elif hid == "bee":
        sb = {
            "wing_left": {"rotation": {"0.0": [0,-8,0], "0.1": [0,18,8], "0.2": [0,-8,0]}},
            "wing_right": {"rotation": {"0.0": [0,8,0], "0.1": [0,-18,-8], "0.2": [0,8,0]}},
        }
    elif hid == "butterfly":
        sb = {"cape": {"rotation": {"0.0": [0,0,0], "1.0": [8,0,0], "2.0": [0,0,0]}}}
    elif hid == "peacock":
        sb = {"tail_fan": {"rotation": {"0.0": [0,0,0], "1.1": [7,0,0], "2.2": [0,0,0]}}}
    elif hid == "dragon":
        sb = {
            "sash_left": {"rotation": {"0.0": [0,0,0], "0.7": [14,0,8], "1.4": [0,0,0]}},
            "sash_right": {"rotation": {"0.0": [0,0,0], "0.7": [10,0,-8], "1.4": [0,0,0]}},
        }
    elif hid == "turtle":
        sb = {"shell_pack": {"rotation": {"0.0": [0,0,0], "1.0": [0,0,0]}}}
    anim_len = 0.2 if hid == "bee" else (2.2 if hid == "peacock" else (1.4 if hid == "dragon" else 2.0))
    if hid == "ladybug": anim_len = 1.6
    elif hid == "fox": anim_len = 1.8
    elif hid == "turtle": anim_len = 1.0
    write_json(ASSETS / "animations" / f"suit_{hid}.animation.json", {
        "format_version": "1.8.0",
        "animations": {"idle": {"loop": True, "animation_length": anim_len, "bones": sb}}
    })

# ---------------------------------------------------------------------------
# 2. SCULPTED 3D WEAPONS (128x128 per-face UV, zero overlap, crisp grips!)
# ---------------------------------------------------------------------------
def build_weapon(hid, h):
    g = GeoBuilder(f"geometry.miraculousmod.weapon_{hid}", 128, 128, vis_w=2.4, vis_h=3.2, vis_y=1.0)
    g.bone("root", [0, 0, 0])
    g.bone("head", [0, 8, 0], parent="root")

    prim, dark, hi = rgb(h["primary"]), rgb(h["dark"]), rgb(h["light"])
    sec, acc, glow, trim = rgb(h["secondary"]), rgb(h["accent"]), rgb(h["glow"]), rgb(h["trim"])

    if hid == "ladybug":
        # Layered octagonal twin-shell spotted Yo-Yo with glowing center string groove!
        def paint_disc_face(c, r):
            for f in FACES:
                c.fill(*r[f], prim, shade_mode="gloss")
            for f in ("east", "west", "north", "south"):
                if r[f][2] >= 10:
                    paint_spots(c, r[f], sec, [(0.5,0.5),(0.24,0.26),(0.76,0.26),(0.24,0.74),(0.76,0.74)], 1.6)
        # Main flat cylinder via rotated overlapping octagonal slabs
        for rot_z in (0, 45):
            g.cube("head", [-3.4, 4.6, -1.9], [6.8, 6.8, 1.3], res=(12, 12, 3), pivot=[0, 8, 0], rotation=[0, 0, rot_z], paint=paint_disc_face)
            g.cube("head", [-3.4, 4.6, 0.6], [6.8, 6.8, 1.3], res=(12, 12, 3), pivot=[0, 8, 0], rotation=[0, 0, rot_z], paint=paint_disc_face)
        # Glowing pink-white axle & coiled string groove
        g.cube("head", [-2.4, 5.6, -0.6], [4.8, 4.8, 1.2], res=(8, 8, 3), col=trim, glow=glow)
        # Small sleek red-white string finger-loop
        g.cube("root", [-0.35, 1.5, -0.35], [0.7, 3.6, 0.7], res=(2, 6, 2), col=trim, glow=glow, glow_a=150)

    elif hid == "cat":
        # Sleek brushed-silver & obsidian telescopic Baton with glowing emerald paw band!
        g.bone("tip_top", [0, 14, 0], parent="head")
        g.bone("tip_bot", [0, 2, 0], parent="head")
        g.cube("head", [-0.95, 2.0, -0.95], [1.9, 12.0, 1.9], res=(4, 18, 4), col=sec, shade_mode="metal")
        # Glowing emerald paw emblem band in center
        g.cube("head", [-1.15, 6.5, -1.15], [2.3, 3.0, 2.3], res=(6, 6, 6), col=dark,
               paint=lambda c, r: [
                   (c.fill(*r[f], dark, shade_mode="metal"),
                    c.disc(r[f][0]+2.5, r[f][1]+3.2, 1.2, glow, glow=glow),
                    c.put(r[f][0]+1, r[f][1]+1, glow, glow=glow),
                    c.put(r[f][0]+4, r[f][1]+1, glow, glow=glow))
                   for f in ("north", "south", "east", "west")
               ])
        # Telescoping metallic chrome shafts
        g.cube("tip_top", [-0.75, 13.5, -0.75], [1.5, 10.5, 1.5], res=(4, 16, 4), col=trim, shade_mode="metal")
        g.cube("tip_top", [-1.05, 23.2, -1.05], [2.1, 1.6, 2.1], res=(5, 4, 5), col=dark, glow=glow, glow_a=190)
        g.cube("tip_bot", [-0.75, -8.0, -0.75], [1.5, 10.5, 1.5], res=(4, 16, 4), col=trim, shade_mode="metal")
        g.cube("tip_bot", [-1.05, -8.8, -1.05], [2.1, 1.6, 2.1], res=(5, 4, 5), col=dark, glow=glow, glow_a=190)

    elif hid == "fox":
        # Slender banded amber-orange Rena Rouge Flute with finger holes & flared bell tassel!
        g.cube("head", [-0.85, -3.0, -0.85], [1.7, 23.0, 1.7], res=(4, 28, 4), col=prim, shade_mode="gloss",
               paint=lambda c, r: (
                   [c.fill(*r[f], prim, shade_mode="gloss") for f in FACES],
                   [c.fill(r["north"][0]+1, r["north"][1]+4+i*3, 2, 1, acc) for i in range(6)],
                   [c.hline(r[f][0], r[f][0]+r[f][2]-1, r[f][1]+1, sec, glow=glow, glow_a=120) for f in ("north","south","east","west")],
               ))
        for ry in (-2.0, 5.0, 12.5, 18.8):
            g.cube("head", [-1.05, ry, -1.05], [2.1, 1.1, 2.1], res=(5, 3, 5), col=sec, shade_mode="metal")
        g.cube("head", [-1.35, 19.8, -1.35], [2.7, 1.8, 2.7], res=(6, 4, 6), col=glow, glow=glow, glow_a=180)
        # Fluffy white/orange tassel at base
        g.bone("tassel", [0, -3.2, 0], parent="head")
        g.cube("tassel", [-0.65, -7.2, -0.65], [1.3, 4.0, 1.3], res=(3, 8, 3), col=sec, glow=glow, glow_a=120)

    elif hid == "turtle":
        # Beveled layered hexagonal Turtle-Shell Shield with glowing lime hex scutes!
        for rz in (0, 30, 60):
            g.cube("head", [-5.4, 2.6, -1.1], [10.8, 10.8, 1.5], res=(12, 12, 3), col=dark, shade_mode="metal",
                   pivot=[0, 8, 0], rotation=[0, 0, rz])
        for rz in (0, 30, 60):
            g.cube("head", [-4.0, 4.0, -2.0], [8.0, 8.0, 1.1], res=(10, 10, 2), col=sec, shade_mode="gloss",
                   pivot=[0, 8, 0], rotation=[0, 0, rz])
        g.cube("head", [-2.2, 5.8, -2.6], [4.4, 4.4, 0.8], res=(8, 8, 2), col=glow, glow=glow)
        # Rear leather forearm grip strap
        g.cube("head", [-1.0, 5.5, 0.4], [2.0, 5.0, 1.6], res=(4, 8, 3), col=acc)

    elif hid == "bee":
        # Tiered golden-and-black striped hexagonal Spinning Top with needle stinger!
        g.cube("head", [-3.8, 9.2, -3.8], [7.6, 2.2, 7.6], res=(10, 4, 10), col=prim, shade_mode="gloss")
        g.cube("head", [-4.1, 8.2, -4.1], [8.2, 1.1, 8.2], res=(10, 3, 10), col=sec, glow=glow, glow_a=150)
        g.cube("head", [-3.0, 6.2, -3.0], [6.0, 2.0, 6.0], res=(8, 4, 8), col=prim, shade_mode="gloss")
        g.cube("head", [-2.1, 4.6, -2.1], [4.2, 1.6, 4.2], res=(6, 4, 6), col=sec)
        g.cube("head", [-1.2, 3.0, -1.2], [2.4, 1.6, 2.4], res=(4, 4, 4), col=glow, glow=glow)
        g.cube("head", [-0.5, 0.6, -0.5], [1.0, 2.4, 1.0], res=(3, 5, 3), col=trim, shade_mode="metal", glow=glow, glow_a=180)
        # Top spindle & cord ring
        g.cube("head", [-1.0, 11.4, -1.0], [2.0, 2.8, 2.0], res=(4, 5, 4), col=sec, shade_mode="metal")

    elif hid == "butterfly":
        # Tall aristocratic ebony Cane with glowing violet butterfly orb pommel & extendable Rapier!
        g.bone("blade", [0, 20, 0], parent="head")
        g.cube("head", [-0.7, -7.0, -0.7], [1.4, 27.0, 1.4], res=(3, 30, 3), col=dark, shade_mode="metal")
        g.cube("head", [-0.95, -7.5, -0.95], [1.9, 1.6, 1.9], res=(4, 4, 4), col=trim, shade_mode="metal")
        g.cube("head", [-0.95, 18.6, -0.95], [1.9, 1.8, 1.9], res=(4, 4, 4), col=trim, shade_mode="metal")
        # Spherical glowing amethyst pommel with butterfly wing collar!
        g.cube("head", [-1.8, 20.2, -1.8], [3.6, 3.6, 3.6], res=(7, 7, 7), col=prim, glow=glow, shade_mode="gloss")
        g.cube("head", [-3.6, 20.6, -0.3], [7.2, 2.4, 0.6], res=(12, 5, 2), col=trim, glow=glow, glow_a=160)
        # Hidden silver-violet rapier blade (slides cleanly up when active!)
        g.cube("blade", [-0.35, 19.5, -0.35], [0.7, 13.5, 0.7], res=(2, 16, 2), col=acc, glow=glow, glow_a=200)

    elif hid == "peacock":
        # Ornate 9-ribbed pleated Peacock Fan with glowing magenta-teal eye-spots!
        g.cube("head", [-1.1, 3.2, -0.9], [2.2, 3.0, 1.8], res=(5, 6, 4), col=dark, shade_mode="metal")
        g.cube("head", [-0.9, 4.0, -1.05], [1.8, 1.8, 2.1], res=(4, 4, 4), col=rgb("#F2C14E"), glow=glow)
        for i in range(-4, 5):
            bn = f"rib_{i+4}"
            g.bone(bn, [0, 4.8, 0], parent="head")
            ang = i * 16.5
            g.cube(bn, [-1.05, 4.8, -0.18 + (i % 2) * 0.14], [2.1, 10.8 - abs(i) * 0.45, 0.3],
                   res=(5, 16, 1), pivot=[0, 4.8, 0], rotation=[0, 0, ang],
                   paint=lambda c, r, _p=prim, _s=sec, _t=trim, _g=glow: (
                       c.grad_v(*r["north"], _s, _p),
                       c.grad_v(*r["south"], _s, _p),
                       c.disc(r["north"][0]+2, r["north"][1]+3, 1.5, _t, glow=_t),
                       c.disc(r["north"][0]+2, r["north"][1]+3, 0.7, _g, glow=_g),
                       c.disc(r["south"][0]+2, r["south"][1]+3, 1.5, _t, glow=_t),
                       c.disc(r["south"][0]+2, r["south"][1]+3, 0.7, _g, glow=_g),
                   ))

    elif hid == "dragon":
        # Refined Eastern Dragon Jian Sword: swept twin-wing gold crossguard, fuller-grooved blade, tassel!
        # Wrapped crimson hilt & gold ring pommel
        g.cube("head", [-0.65, -0.5, -0.65], [1.3, 6.2, 1.3], res=(3, 10, 3), col=dark)
        for hy in (0.5, 2.2, 3.9):
            g.cube("head", [-0.78, hy, -0.78], [1.56, 0.7, 1.56], res=(4, 2, 4), col=prim)
        g.cube("head", [-1.2, -2.2, -1.2], [2.4, 1.8, 2.4], res=(5, 4, 5), col=acc, glow=glow, shade_mode="metal")
        g.bone("tassel", [0, -2.2, 0], parent="head")
        g.cube("tassel", [-0.5, -6.2, -0.5], [1.0, 4.0, 1.0], res=(2, 7, 2), col=prim, glow=glow, glow_a=150)
        # Swept twin-wing golden dragon crossguard + cyan dragon-orb gem
        g.cube("head", [-3.8, 5.4, -0.95], [7.6, 1.6, 1.9], res=(12, 4, 4), col=acc, glow=glow, glow_a=160, shade_mode="metal")
        g.cube("head", [-4.6, 6.4, -0.65], [1.8, 1.8, 1.3], res=(4, 4, 3), col=acc, glow=glow, pivot=[-3.7, 6.4, 0], rotation=[0, 0, 28])
        g.cube("head", [2.8, 6.4, -0.65], [1.8, 1.8, 1.3], res=(4, 4, 3), col=acc, glow=glow, pivot=[3.7, 6.4, 0], rotation=[0, 0, -28])
        g.cube("head", [-0.95, 5.3, -1.15], [1.9, 1.8, 2.3], res=(4, 4, 4), col=trim, glow=trim)
        # Sleek tapered double-edged steel Jian blade with glowing crimson-gold fuller!
        g.cube("head", [-1.25, 7.0, -0.35], [2.5, 16.5, 0.7], res=(6, 26, 2), col=rgb("#E6ECF5"), shade_mode="metal",
               paint=lambda c, r: (
                   c.fill(*r["north"], rgb("#E6ECF5"), shade_mode="metal"),
                   c.fill(*r["south"], rgb("#E6ECF5"), shade_mode="metal"),
                   c.vline(r["north"][0]+2, r["north"][1]+3, r["north"][1]+24, acc, glow=glow),
                   c.vline(r["north"][0]+3, r["north"][1]+3, r["north"][1]+24, prim, glow=prim),
                   c.vline(r["south"][0]+2, r["south"][1]+3, r["south"][1]+24, acc, glow=glow),
                   c.vline(r["south"][0]+3, r["south"][1]+3, r["south"][1]+24, prim, glow=prim),
               ))
        g.cube("head", [-0.9, 23.5, -0.28], [1.8, 4.0, 0.56], res=(4, 8, 2), col=rgb("#F8FAFC"), shade_mode="metal", glow=glow, glow_a=120)
        g.cube("head", [-0.45, 27.5, -0.2], [0.9, 2.6, 0.4], res=(2, 5, 1), col=(255, 255, 255), glow=glow)

    write_json(ASSETS / "geo" / f"weapon_{hid}.geo.json", g.to_json())
    g.canvas.save(ASSETS / "textures" / "weapon" / f"weapon_{hid}.png", save_glow=True)

    # Dynamic idle + active GeckoLib animations!
    if hid == "ladybug":
        idle = {"head": {"rotation": {"0.0": [0,0,0], "0.8": [0,0,180], "1.6": [0,0,360]}}}
        active = {"head": {"rotation": {"0.0": [0,0,0], "0.2": [0,0,360]}}}
        il, al = 1.6, 0.2
    elif hid == "bee":
        idle = {"head": {"rotation": {"0.0": [0,0,0], "0.6": [0,360,0]}}}
        active = {"head": {"rotation": {"0.0": [0,0,0], "0.18": [0,720,0]}}}
        il, al = 0.6, 0.18
    elif hid == "cat":
        idle = {"tip_top": {"position": {"0.0": [0,0,0], "1.0": [0,0,0]}}, "tip_bot": {"position": {"0.0": [0,0,0], "1.0": [0,0,0]}}}
        active = {"tip_top": {"position": {"0.0": [0,0,0], "0.15": [0,9,0], "0.45": [0,9,0], "0.6": [0,0,0]}},
                  "tip_bot": {"position": {"0.0": [0,0,0], "0.15": [0,-7,0], "0.45": [0,-7,0], "0.6": [0,0,0]}}}
        il, al = 1.0, 0.6
    elif hid == "butterfly":
        idle = {"blade": {"position": {"0.0": [0,-12,0], "1.0": [0,-12,0]}}}
        active = {"blade": {"position": {"0.0": [0,-12,0], "0.12": [0,2,0], "0.5": [0,2,0], "0.65": [0,-12,0]}}}
        il, al = 1.0, 0.65
    elif hid == "peacock":
        idle = {f"rib_{i+4}": {"rotation": {"0.0": [0,0,-i*11], "1.0": [0,0,-i*11]}} for i in range(-4, 5)}
        active = {f"rib_{i+4}": {"rotation": {"0.0": [0,0,-i*11], "0.12": [0,0,i*2], "0.5": [0,0,i*2], "0.65": [0,0,-i*11]}} for i in range(-4, 5)}
        il, al = 1.0, 0.65
    else:
        idle = {"head": {"rotation": {"0.0": [0,0,0], "1.0": [0,0,0]}}}
        active = {"head": {"rotation": {"0.0": [0,0,0], "0.2": [0,0,360]}}} if hid == "turtle" else {"head": {"rotation": {"0.0": [0,0,0], "0.25": [8,0,0], "0.5": [0,0,0]}}}
        il, al = 1.0, (0.2 if hid == "turtle" else 0.5)
    write_json(ASSETS / "animations" / f"weapon_{hid}.animation.json", {
        "format_version": "1.8.0",
        "animations": {
            "idle": {"loop": True, "animation_length": il, "bones": idle},
            "active": {"loop": True, "animation_length": al, "bones": active},
        }
    })

# ---------------------------------------------------------------------------
# 3. REMADE TOWERING SENTIMONSTER (Peacock Senti-Guardian, 256x256 per-face UV)
# ---------------------------------------------------------------------------
def build_sentimonster():
    g = GeoBuilder("geometry.miraculousmod.sentimonster", 256, 256, vis_w=4.0, vis_h=4.5, vis_y=1.6)
    navy, deep, teal, mag, cyan, gold = rgb("#142868"), rgb("#0A1336"), rgb("#149EB0"), rgb("#E82E96"), rgb("#3CF2FF"), rgb("#F2C94C")

    g.bone("root", [0, 0, 0])
    g.bone("body", [0, 22, 0], parent="root")
    g.bone("head", [0, 34, 0], parent="body")
    g.bone("right_arm", [-9, 31, 0], parent="body")
    g.bone("left_arm", [9, 31, 0], parent="body")
    g.bone("wing_right", [-5, 31, 4], parent="body")
    g.bone("wing_left", [5, 31, 4], parent="body")
    g.bone("halo", [0, 34, 5], parent="body")

    # Sculpted tapered ethereal armored torso & floating skirt
    g.cube("body", [-5.5, 22, -3.5], [11, 12, 7], res=(16, 18, 10), col=navy, shade_mode="metal")
    g.cube("body", [-3.8, 15, -2.5], [7.6, 7.5, 5], res=(12, 12, 8), col=deep, shade_mode="gloss")
    # Glowing Amok Heart Core in chest!
    g.cube("body", [-2.2, 26, -4.1], [4.4, 4.8, 1.2], res=(8, 8, 3), col=mag, glow=mag)
    g.cube("body", [-1.1, 27.3, -4.4], [2.2, 2.2, 0.7], res=(4, 4, 2), col=cyan, glow=cyan)
    # Floating layered ethereal waist ribbons
    for i in (-2, -1, 0, 1, 2):
        g.cube("body", [i * 2.1 - 0.9, 4.5 + abs(i) * 1.4, -1.2 + (i % 2) * 0.8], [1.8, 11.0 - abs(i) * 1.2, 0.45],
               res=(4, 16, 1), col=teal if i % 2 == 0 else navy, a=210, glow=cyan if i == 0 else mag, glow_a=140,
               pivot=[i * 2.1, 15.5, 0], rotation=[8, 0, i * 6])

    # Crested horned sapphire knight helm + glowing magenta visor
    g.cube("head", [-4.0, 34.5, -4.0], [8, 8.5, 8], res=(14, 14, 14), col=navy, shade_mode="metal",
           paint=lambda c, r: (
               [c.fill(*r[f], navy, shade_mode="metal") for f in FACES],
               c.fill(r["north"][0]+2, r["north"][1]+5, 10, 3, mag, glow=mag),
               c.hline(r["north"][0]+3, r["north"][0]+10, r["north"][1]+6, cyan, glow=cyan),
           ))
    for sgn in (-1, 1):
        g.cube("head", [sgn * 3.0 - 0.8, 41.5, -1.2], [1.6, 5.5, 1.6], res=(4, 10, 4), col=gold, glow=cyan,
               pivot=[sgn * 3.0, 42.0, -0.4], rotation=[-24, 0, sgn * 22])

    # Floating shoulder pauldrons & twin crescent feather-blade arms
    for side, sgn in (("right", -1), ("left", 1)):
        bn = f"{side}_arm"
        ox = -12.5 if sgn < 0 else 6.0
        g.cube(bn, [ox, 29.5, -3.6], [6.5, 5.2, 7.2], res=(10, 8, 10), col=teal, shade_mode="metal",
               pivot=[sgn * 8.5, 32, 0], rotation=[0, 0, sgn * -16])
        ax = -10.8 if sgn < 0 else 7.2
        g.cube(bn, [ax, 19.0, -1.8], [3.6, 11.0, 3.6], res=(6, 16, 6), col=navy, shade_mode="metal")
        # Glowing crescent feather-blade extending from gauntlet!
        g.cube(bn, [ax + 1.0, 8.5, -0.45], [1.6, 12.5, 0.9], res=(4, 18, 2), col=cyan, glow=mag)

    # 7-feather radiant Peacock Fan-Halo behind shoulders!
    for i in range(-3, 4):
        ang = i * 24
        g.cube("halo", [-1.6, 34, 4.8], [3.2, 16.0 - abs(i) * 1.4, 0.45], res=(6, 18, 1),
               pivot=[0, 34, 5.0], rotation=[-12, 0, ang],
               paint=lambda c, r: (
                   c.grad_v(*r["north"], teal, navy),
                   c.grad_v(*r["south"], teal, navy),
                   c.disc(r["north"][0]+2.5, r["north"][1]+3.5, 1.9, mag, glow=mag),
                   c.disc(r["north"][0]+2.5, r["north"][1]+3.5, 0.9, cyan, glow=cyan),
               ))

    # Sweeping translucent twin wings
    for side, sgn in (("right", -1), ("left", 1)):
        bn = f"wing_{side}"
        wx = -20.0 if sgn < 0 else 5.0
        g.cube(bn, [wx, 23.0, 4.2], [15.0, 10.0, 0.45], res=(16, 12, 1), col=teal, a=180, glow=cyan, glow_a=120,
               pivot=[sgn * 5, 30, 4.4], rotation=[14, sgn * -24, sgn * 16])

    write_json(ASSETS / "geo" / "sentimonster.geo.json", g.to_json())
    g.canvas.save(ASSETS / "textures" / "entity" / "sentimonster.png", save_glow=True)

    write_json(ASSETS / "animations" / "sentimonster.animation.json", {
        "format_version": "1.8.0",
        "animations": {
            "idle": {
                "loop": True, "animation_length": 2.0,
                "bones": {
                    "body": {"position": {"0.0": [0,0,0], "1.0": [0,2.6,0], "2.0": [0,0,0]}},
                    "wing_left": {"rotation": {"0.0": [0,-10,0], "1.0": [0,14,10], "2.0": [0,-10,0]}},
                    "wing_right": {"rotation": {"0.0": [0,10,0], "1.0": [0,-14,-10], "2.0": [0,10,0]}},
                    "halo": {"rotation": {"0.0": [0,0,0], "1.0": [0,0,8], "2.0": [0,0,0]}},
                }
            },
            "attack": {
                "loop": False, "animation_length": 0.5,
                "bones": {
                    "body": {"rotation": {"0.0": [-14,0,0], "0.22": [22,0,0], "0.5": [0,0,0]}},
                    "right_arm": {"rotation": {"0.0": [-140,0,30], "0.22": [-20,0,-20], "0.5": [0,0,0]}},
                    "left_arm": {"rotation": {"0.0": [-140,0,-30], "0.22": [-20,0,20], "0.5": [0,0,0]}},
                }
            }
        }
    })

# ---------------------------------------------------------------------------
# 4. CRISP 16x16 INVENTORY ICONS
# ---------------------------------------------------------------------------
def build_icons():
    for hid, h in HEROES.items():
        prim, dark, sec, acc, glow, trim = rgb(h["primary"]), rgb(h["dark"]), rgb(h["secondary"]), rgb(h["accent"]), rgb(h["glow"]), rgb(h["trim"])
        # Jewel icon
        ic = Canvas(16, 16)
        if hid == "ladybug":
            ic.disc(5, 8, 3.2, prim, rim=True); ic.disc(11, 8, 3.2, prim, rim=True)
            for px, py in ((5,8),(4,7),(6,7),(11,8),(10,7),(12,7)): ic.put(px, py, sec)
        elif hid == "cat":
            ic.disc(8, 8, 4.8, sec, rim=True); ic.disc(8, 8, 2.2, (0,0,0), a=0)
            ic.fill(5, 3, 6, 4, (14,14,20), border=False)
            ic.disc(8, 5, 1.3, glow); ic.put(7, 4, glow); ic.put(9, 4, glow)
        elif hid == "fox":
            ic.fill(6, 5, 4, 6, prim, shade_mode="gloss"); ic.fill(7, 10, 2, 4, sec, border=False)
            ic.hline(4, 11, 3, trim)
        elif hid == "turtle":
            ic.disc(8, 8, 5.0, acc, rim=True); ic.disc(8, 8, 2.6, (0,0,0), a=0)
            ic.disc(8, 4, 2.2, prim, rim=True); ic.put(8, 4, glow)
        elif hid == "bee":
            ic.fill(3, 5, 10, 3, prim, shade_mode="gloss")
            for tx in (4, 6, 8, 10, 12): ic.vline(tx, 8, 12, prim)
            ic.put(8, 6, sec); ic.put(7, 6, glow)
        elif hid == "butterfly":
            ic.disc(5, 7, 2.6, glow, rim=True); ic.disc(11, 7, 2.6, glow, rim=True)
            ic.disc(6, 10, 2.0, prim); ic.disc(10, 10, 2.0, prim); ic.vline(8, 5, 12, trim)
        elif hid == "peacock":
            for i in range(-2, 3): ic.fill(7 + i * 2, 5 + abs(i), 2, 6, prim if i % 2 == 0 else sec, border=False)
            ic.disc(8, 10, 1.8, trim)
        elif hid == "dragon":
            ic.hline(3, 12, 8, sec); ic.hline(3, 12, 9, prim)
            ic.disc(8, 9, 2.2, acc, rim=True); ic.put(8, 9, glow)
        ic.outline_16()
        ic.save(ASSETS / "textures" / "item" / f"miraculous_{hid}.png")

        # 4 Suit piece icons
        for slot in ("helmet", "chestplate", "leggings", "boots"):
            sc = Canvas(16, 16)
            if slot == "helmet":
                sc.fill(3, 5, 10, 6, prim, shade_mode="gloss")
                sc.clear_rect(4, 7, 3, 2); sc.clear_rect(9, 7, 3, 2)
                sc.hline(4, 11, 5, glow)
            elif slot == "chestplate":
                sc.fill(2, 3, 12, 4, prim, shade_mode="gloss")
                sc.fill(4, 6, 8, 8, prim, shade_mode="gloss")
                sc.fill(6, 6, 4, 2, glow, border=False)
                sc.hline(4, 11, 11, sec)
            elif slot == "leggings":
                sc.fill(4, 3, 8, 4, prim, shade_mode="gloss")
                sc.fill(4, 7, 3, 7, prim, shade_mode="gloss")
                sc.fill(9, 7, 3, 7, prim, shade_mode="gloss")
                sc.hline(4, 11, 4, glow)
            elif slot == "boots":
                sc.fill(3, 7, 4, 6, dark if hid == "cat" else prim, shade_mode="gloss")
                sc.fill(9, 7, 4, 6, dark if hid == "cat" else prim, shade_mode="gloss")
                sc.hline(3, 6, 7, glow); sc.hline(9, 12, 7, glow)
            sc.outline_16()
            sc.save(ASSETS / "textures" / "item" / f"suit_{hid}_{slot}.png")

    # Miracle Box icon
    mb = Canvas(16, 16)
    mb.fill(3, 4, 10, 9, rgb("#9E1124"), shade_mode="gloss")
    mb.hline(4, 11, 3, rgb("#D41A33"))
    mb.hline(3, 12, 8, rgb("#F2C14E"))
    mb.fill(6, 6, 4, 4, rgb("#1A141A"), border=False)
    mb.put(7, 7, rgb("#F2C14E")); mb.put(8, 8, rgb("#F2C14E"))
    mb.put(8, 7, rgb("#FF4D6D")); mb.put(7, 8, rgb("#39FF7A"))
    mb.outline_16((20, 12, 16))
    mb.save(ASSETS / "textures" / "item" / "miracle_box.png")

# ---------------------------------------------------------------------------
# 5. ITEM MODELS, RECIPES & LANG
# ---------------------------------------------------------------------------
def build_models_recipes_lang():
    lang = {
        "itemGroup.miraculousmod.miraculous": "Miraculous: Kwami Awakening",
        "key.categories.miraculousmod": "Miraculous Mod",
        "key.miraculousmod.transform": "Transform / Detransform",
        "key.miraculousmod.ability_r": "Signature Move / Hold to Swing (R)",
        "key.miraculousmod.ability_z": "Tactical Skill (Z)",
        "key.miraculousmod.ability_g": "Special Power / Ultimate (G)",
        "item.miraculousmod.miracle_box": "Chinese Miracle Box",
        "entity.miraculousmod.thrown_shield": "Carapace's Shield",
        "entity.miraculousmod.akuma": "Akuma",
        "entity.miraculousmod.feather_projectile": "Amok Feather",
        "entity.miraculousmod.mirage_decoy": "Mirage Decoy",
        "entity.miraculousmod.sentimonster": "Senti-Guardian",
    }
    write_json(ASSETS / "models" / "item" / "miracle_box.json", {
        "parent": "item/generated", "textures": {"layer0": "miraculousmod:item/miracle_box"}
    })
    write_json(DATA / "recipes" / "miracle_box.json", {
        "type": "minecraft:crafting_shaped",
        "pattern": ["GNG", "RDR", "GGG"],
        "key": {
            "G": {"item": "minecraft:gold_ingot"},
            "N": {"item": "minecraft:nether_star"},
            "R": {"item": "minecraft:redstone_block"},
            "D": {"item": "minecraft:diamond"},
        },
        "result": {"item": "miraculousmod:miracle_box"}
    })
    recipe_cores = {
        "ladybug": "minecraft:redstone_block",
        "cat": "minecraft:emerald_block",
        "fox": "minecraft:blaze_powder",
        "turtle": "minecraft:scute",
        "bee": "minecraft:honeycomb_block",
        "butterfly": "minecraft:amethyst_block",
        "peacock": "minecraft:prismarine_crystals",
        "dragon": "minecraft:lightning_rod",
    }
    for hid, h in HEROES.items():
        lang[f"item.miraculousmod.miraculous_{hid}"] = h["jewel"]
        lang[f"item.miraculousmod.weapon_{hid}"] = h["weapon"]
        lang[f"item.miraculousmod.suit_{hid}_helmet"] = f"{h['name']} Mask"
        lang[f"item.miraculousmod.suit_{hid}_chestplate"] = f"{h['name']} Suit"
        lang[f"item.miraculousmod.suit_{hid}_leggings"] = f"{h['name']} Leggings"
        lang[f"item.miraculousmod.suit_{hid}_boots"] = f"{h['name']} Boots"

        write_json(ASSETS / "models" / "item" / f"miraculous_{hid}.json", {
            "parent": "item/generated", "textures": {"layer0": f"miraculousmod:item/miraculous_{hid}"}
        })
        for slot in ("helmet", "chestplate", "leggings", "boots"):
            write_json(ASSETS / "models" / "item" / f"suit_{hid}_{slot}.json", {
                "parent": "item/generated", "textures": {"layer0": f"miraculousmod:item/suit_{hid}_{slot}"}
            })

        # Tailored grip-aligned GeoItemRenderer display transforms
        if hid == "turtle":
            tp = {"rotation": [0, 90, 0], "translation": [2.2, 0.5, 1.0], "scale": [0.95, 0.95, 0.95]}
            fp = {"rotation": [0, 110, 0], "translation": [1.0, 1.0, -1.5], "scale": [0.68, 0.68, 0.68]}
            gui = {"rotation": [12, 16, 0], "translation": [0, 0, 0], "scale": [0.78, 0.78, 0.78]}
        elif hid in ("cat", "butterfly", "dragon", "fox"):
            tp = {"rotation": [0, 0, 0], "translation": [0, 1.0, 1.0], "scale": [0.92, 0.92, 0.92]}
            fp = {"rotation": [-18, -12, 10], "translation": [2.0, 2.0, 0.0], "scale": [0.72, 0.72, 0.72]}
            gui = {"rotation": [16, -24, 38], "translation": [0, -1.5, 0], "scale": [0.54, 0.54, 0.54]}
        else:
            tp = {"rotation": [0, 0, 0], "translation": [0, -0.5, 1.0], "scale": [0.85, 0.85, 0.85]}
            fp = {"rotation": [-10, -14, 8], "translation": [1.8, 1.8, -0.5], "scale": [0.70, 0.70, 0.70]}
            gui = {"rotation": [18, -22, 18], "translation": [0, 0, 0], "scale": [0.82, 0.82, 0.82]}

        write_json(ASSETS / "models" / "item" / f"weapon_{hid}.json", {
            "parent": "builtin/entity",
            "gui_light": "front",
            "display": {
                "thirdperson_righthand": tp,
                "thirdperson_lefthand": tp,
                "firstperson_righthand": fp,
                "firstperson_lefthand": fp,
                "gui": gui,
                "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.58, 0.58, 0.58]},
            }
        })
        write_json(DATA / "recipes" / f"miraculous_{hid}.json", {
            "type": "minecraft:crafting_shaped",
            "pattern": [" G ", "DCD", " G "],
            "key": {
                "G": {"item": "minecraft:gold_ingot"},
                "D": {"item": "minecraft:diamond"},
                "C": {"item": recipe_cores[hid]},
            },
            "result": {"item": f"miraculousmod:miraculous_{hid}"}
        })
    write_json(ASSETS / "lang" / "en_us.json", lang)

def main():
    for hid, h in HEROES.items():
        build_suit(hid, h)
        build_weapon(hid, h)
    build_sentimonster()
    build_icons()
    build_models_recipes_lang()
    print(f"Remade 8 sculpted per-face-UV suits (256x256), 8 weapons (128x128), Senti-Guardian, icons, recipes & lang.")

if __name__ == "__main__":
    main()
