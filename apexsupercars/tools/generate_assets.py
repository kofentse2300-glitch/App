import math
import os
import struct
import subprocess
import wave
import zlib
from pathlib import Path

BASE = Path(__file__).resolve().parent.parent / "src/main/resources/assets/apexsupercars"
MODEL_DIR = BASE / "models/entity"
TEX_ENT_DIR = BASE / "textures/entity"
TEX_ITEM_DIR = BASE / "textures/item"
SOUND_DIR = BASE / "sounds"

# ==============================================================================
# 1. PURE-PYTHON PNG WRITER & PROCEDURAL TEXTURE PAINTER
# ==============================================================================
def write_png(path: Path, width: int, height: int, pixels):
    """pixels: list of (r, g, b, a) ints 0..255, row-major top-to-bottom."""
    raw = bytearray()
    for y in range(height):
        raw.append(0)  # filter type 0
        row_start = y * width
        for x in range(width):
            r, g, b, a = pixels[row_start + x]
            raw.extend((r & 255, g & 255, b & 255, a & 255))

    def chunk(tag: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    idat = zlib.compress(bytes(raw), 9)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", idat) + chunk(b"IEND", b"")
    path.write_bytes(png)

def clamp(v, lo=0.0, hi=1.0):
    return lo if v < lo else (hi if v > hi else v)

def lerp(a, b, t):
    return a + (b - a) * t

def lerp_rgb(c1, c2, t):
    t = clamp(t)
    return (
        int(lerp(c1[0], c2[0], t)),
        int(lerp(c1[1], c2[1], t)),
        int(lerp(c1[2], c2[2], t)),
    )

def paint_car_texture(path: Path, primary, highlight, shadow, accent):
    """Paints a 512x512 multi-zone hypercar livery texture:
    UV Layout:
      u in [0.0, 0.5], v in [0.0, 0.5]: Sculpted painted body (metallic gradient + racing stripe + carbon fade)
      u in [0.5, 1.0], v in [0.0, 0.5]: Twill exposed carbon-fiber weave (aero splitter, diffuser, side blades, wing)
      u in [0.0, 0.5], v in [0.5, 1.0]: Tinted cockpit canopy glass + specular reflection band
      u in [0.5, 1.0], v in [0.5, 1.0]: Emissive LED headlights, brake lightbar, & trim accents
    """
    W, H = 512, 512
    px = [(0, 0, 0, 255)] * (W * H)
    for y in range(H):
        v = y / (H - 1)
        for x in range(W):
            u = x / (W - 1)
            if u < 0.5 and v < 0.5:
                # Painted metallic crimson/obsidian/cobalt body zone
                lu = u * 2.0
                lv = v * 2.0
                # Curved metallic highlight & lower carbon fade like Apollo IE
                sheen = math.exp(-((lv - 0.35) * 3.2) ** 2) * 0.45
                fade = clamp((lv - 0.65) / 0.35)
                base_col = lerp_rgb(primary, highlight, sheen)
                base_col = lerp_rgb(base_col, shadow, clamp(lv * 0.45))
                # Carbon weave fade near lower rocker zone
                twill = 1.0 if ((x // 2 + y // 2) % 4 < 2) else 0.72
                carbon = (int(26 * twill), int(28 * twill), int(32 * twill))
                col = lerp_rgb(base_col, carbon, fade * 0.85)
                # Subtle racing pinstripe along center edge
                if 0.04 < lu < 0.065:
                    col = lerp_rgb(col, accent, 0.85)
                # Panel seam micro-detail
                if abs(lu - 0.5) < 0.004 or abs(lv - 0.5) < 0.004:
                    col = lerp_rgb(col, (12, 12, 15), 0.55)
                px[y * W + x] = (*col, 255)
            elif u >= 0.5 and v < 0.5:
                # Exposed 2x2 twill carbon fiber weave
                diag = (x + y) % 8
                diag2 = (x - y) % 8
                weave = 1.0 if (diag < 4 and (x // 2) % 2 == 0) or (diag2 < 4 and (y // 2) % 2 == 1) else 0.62
                r = int(20 + 24 * weave)
                g = int(22 + 24 * weave)
                b = int(26 + 26 * weave)
                # Pinstripe trim along bottom of carbon zone (v near 0.47)
                if 0.455 < v < 0.485:
                    px[y * W + x] = (*accent, 255)
                else:
                    px[y * W + x] = (r, g, b, 255)
            elif u < 0.5 and v >= 0.5:
                # Tinted smoked canopy glass with diagonal sky reflection
                lu = u * 2.0
                lv = (v - 0.5) * 2.0
                refl = math.exp(-(((lu * 0.7 + lv * 0.5) - 0.55) * 6.0) ** 2) * 0.55
                col = lerp_rgb((14, 18, 26), (110, 145, 175), refl)
                # Subtle sun-strip banner at top of windshield
                if lv < 0.14:
                    col = lerp_rgb(col, accent, 0.45)
                px[y * W + x] = (*col, 215)
            else:
                # Emissive lights & mechanical trim zone
                lu = (u - 0.5) * 2.0
                lv = (v - 0.5) * 2.0
                if lv < 0.34:
                    # Cool white/cyan LED DRL headlight strip
                    glow = 1.0 - abs(lv - 0.17) * 4.0
                    c = lerp_rgb((200, 225, 255), (255, 255, 255), clamp(glow))
                    px[y * W + x] = (*c, 255)
                elif lv < 0.67:
                    # Aggressive crimson tail lightbar
                    glow = 1.0 - abs(lv - 0.50) * 4.0
                    c = lerp_rgb((180, 14, 22), (255, 55, 45), clamp(glow))
                    px[y * W + x] = (*c, 255)
                else:
                    # Titanium exhaust tips & caliper metal
                    brushed = 0.85 + 0.15 * math.sin(x * 0.7)
                    c = (int(85 * brushed), int(88 * brushed), int(94 * brushed))
                    if lu > 0.6:
                        c = accent  # brake caliper color
                    px[y * W + x] = (*c, 255)
    write_png(path, W, H, px)

def paint_wheel_texture(path: Path, caliper_rgb):
    W, H = 256, 256
    px = [(24, 24, 28, 255)] * (W * H)
    for y in range(H):
        v = y / (H - 1)
        for x in range(W):
            u = x / (W - 1)
            if u < 0.5:
                # Tire rubber + angled sport tread
                lu = u * 2.0
                tread = ((int(v * 28 + abs(lu - 0.5) * 6)) % 3 == 0)
                base = 20 if tread else 32
                sidewall = math.sin(lu * math.pi)
                val = int(base + 12 * sidewall)
                px[y * W + x] = (val, val, val + 3, 255)
            else:
                if v < 0.65:
                    # Satin forged gunmetal/black alloy spokes
                    brushed = 0.85 + 0.15 * math.cos(x * 0.5 + y * 0.3)
                    px[y * W + x] = (int(46 * brushed), int(48 * brushed), int(54 * brushed), 255)
                elif v < 0.85:
                    # Carbon-ceramic drilled rotor
                    hole = ((x % 12 - 6) ** 2 + (y % 12 - 6) ** 2) < 6
                    val = 45 if hole else 128
                    px[y * W + x] = (val, val, val + 5, 255)
                else:
                    # Centerlock nut + caliper accent
                    px[y * W + x] = (*caliper_rgb, 255)
    write_png(path, W, H, px)

def paint_cockpit_texture(path: Path):
    W, H = 256, 256
    px = [(20, 20, 24, 255)] * (W * H)
    for y in range(H):
        v = y / (H - 1)
        for x in range(W):
            u = x / (W - 1)
            if u < 0.5 and v < 0.5:
                # Alcantara charcoal suede with crimson stitching
                grain = ((x * 37 ^ y * 17) % 9) - 4
                r, g, b = 30 + grain, 30 + grain, 34 + grain
                if 0.44 < v < 0.47 and (x // 4) % 2 == 0:
                    r, g, b = 215, 32, 42
                px[y * W + x] = (clamp_byte(r), clamp_byte(g), clamp_byte(b), 255)
            elif u >= 0.5 and v < 0.5:
                # Carbon fiber dashboard weave
                weave = 1.0 if ((x // 2 + y // 2) % 4 < 2) else 0.65
                px[y * W + x] = (int(34 * weave), int(36 * weave), int(40 * weave), 255)
            else:
                # Glowing digital telemetry display cluster
                lu = u
                lv = (v - 0.5) * 2.0
                # Dark OLED screen with crisp cyan/red tach arc & speed bars
                r, g, b = 10, 14, 20
                if 0.12 < lv < 0.88 and 0.08 < lu < 0.92:
                    # Tachometer arc bars
                    bar = (lu - 0.12) / 0.76
                    if 0.18 < lv < 0.34 and (int(lu * 40) % 2 == 0):
                        if bar < 0.65:
                            r, g, b = 30, 215, 245
                        elif bar < 0.85:
                            r, g, b = 245, 175, 30
                        else:
                            r, g, b = 245, 45, 55
                    # Digital center readout blocks
                    if 0.45 < lv < 0.75 and 0.35 < lu < 0.65:
                        r, g, b = 235, 245, 255
                    if 0.78 < lv < 0.86 and 0.20 < lu < 0.80:
                        r, g, b = 45, 210, 130  # fuel/armor bar
                px[y * W + x] = (r, g, b, 255)
    write_png(path, W, H, px)

def clamp_byte(v):
    return max(0, min(255, int(v)))

def paint_item_icon(path: Path, kind: str, accent=(210, 28, 44)):
    W, H = 32, 32
    px = [(0, 0, 0, 0)] * (W * H)
    def setp(x, y, col):
        if 0 <= x < W and 0 <= y < H:
            px[y * W + x] = (*col, 255)
    def dist(x, y, cx, cy):
        return math.hypot(x - cx, y - cy)

    for y in range(H):
        for x in range(W):
            if kind == "car_key":
                # Sleek aerodynamic hypercar top-profile key fob
                dx = (x - 16) / 11.0
                dy = (y - 16) / 6.2
                r2 = dx * dx + dy * dy
                if r2 < 1.0:
                    shade = 1.0 - (y - 10) / 14.0 * 0.4
                    col = lerp_rgb((24, 24, 28), accent, clamp(1.1 - r2 * 0.7))
                    col = tuple(clamp_byte(c * shade) for c in col)
                    if r2 > 0.78:
                        col = (18, 18, 22)
                    setp(x, y, col)
                # Rear wing silhouette
                if 3 <= x <= 7 and 9 <= y <= 22:
                    setp(x, y, (32, 34, 38))
                # Canopy glass glint
                if -0.25 < dx < 0.35 and abs(dy) < 0.45:
                    setp(x, y, (140, 195, 235))
            elif kind == "fuel_can":
                # Racing red jerrycan with yellow nozzle & handle
                if 7 <= x <= 24 and 8 <= y <= 27:
                    if x in (7, 24) or y in (8, 27):
                        setp(x, y, (40, 10, 12))
                    else:
                        shade = 1.0 - (x - 7) / 22.0 * 0.3
                        col = (clamp_byte(215 * shade), clamp_byte(32 * shade), clamp_byte(38 * shade))
                        if abs((x - 15) - (y - 18)) <= 1 or abs((x - 15) + (y - 18)) <= 1:
                            if 11 <= x <= 20 and 13 <= y <= 23:
                                col = (155, 18, 24)
                        setp(x, y, col)
                if 9 <= x <= 14 and 5 <= y <= 7:
                    setp(x, y, (235, 190, 40))  # nozzle
                if 17 <= x <= 23 and 5 <= y <= 8:
                    setp(x, y, (40, 42, 48))  # handle
            elif kind == "repair_kit":
                # Carbon-kevlar toolbox with crimson cross & metallic latch
                if 4 <= x <= 27 and 9 <= y <= 26:
                    if x in (4, 27) or y in (9, 26):
                        setp(x, y, (22, 24, 28))
                    else:
                        weave = 1.0 if (x + y) % 2 == 0 else 0.85
                        col = (int(56 * weave), int(60 * weave), int(68 * weave))
                        # White medical/repair cross
                        if (14 <= x <= 17 and 13 <= y <= 22) or (11 <= x <= 20 and 16 <= y <= 19):
                            col = (235, 50, 58)
                        setp(x, y, col)
                if 11 <= x <= 20 and 6 <= y <= 9:
                    setp(x, y, (175, 182, 192))
            elif kind == "car_wrench":
                # Diagonal titanium racing wrench
                u = (x + y) / 2.0
                v = (x - y) / 2.0
                if abs(v) < 2.1 and 7 <= u <= 25:
                    setp(x, y, (195, 205, 218))
                if dist(x, y, 23, 23) < 4.5 and dist(x, y, 25, 25) > 2.2:
                    setp(x, y, (220, 228, 240))
                if dist(x, y, 8, 8) < 4.0 and dist(x, y, 6.5, 6.5) > 1.8:
                    setp(x, y, (220, 228, 240))
    write_png(path, W, H, px)

# ==============================================================================
# 2. SCULPTED SMOOTH CURVE OBJ MESH BUILDER (APOLLO IE INSPIRED)
# ==============================================================================
class ObjBuilder:
    def __init__(self):
        self.verts = []
        self.uvs = []
        self.faces = []  # list of ((vi, ui), (vi, ui), (vi, ui))

    def add_quad(self, p0, p1, p2, p3, uv0, uv1, uv2, uv3, flip=False):
        i0 = len(self.verts) + 1
        self.verts.extend([p0, p1, p2, p3])
        self.uvs.extend([uv0, uv1, uv2, uv3])
        if flip:
            self.faces.append(((i0, i0), (i0+3, i0+3), (i0+2, i0+2)))
            self.faces.append(((i0, i0), (i0+2, i0+2), (i0+1, i0+1)))
        else:
            self.faces.append(((i0, i0), (i0+1, i0+1), (i0+2, i0+2)))
            self.faces.append(((i0, i0), (i0+2, i0+2), (i0+3, i0+3)))

    def loft_sections(self, sections, u_range=(0.05, 0.45), v_range=(0.05, 0.45), closed_ring=False, cap_ends=False):
        """sections: list of rings, each ring is list of (x, y, z) points with equal count."""
        n_sec = len(sections)
        n_pts = len(sections[0])
        base_v = len(self.verts) + 1
        for si, ring in enumerate(sections):
            v_t = si / max(1, n_sec - 1)
            v_coord = lerp(v_range[0], v_range[1], v_t)
            for pi, p in enumerate(ring):
                u_t = pi / max(1, n_pts - (0 if closed_ring else 1))
                u_coord = lerp(u_range[0], u_range[1], u_t)
                self.verts.append(p)
                self.uvs.append((u_coord, v_coord))

        def idx(si, pi):
            return base_v + si * n_pts + (pi % n_pts)

        face_start = len(self.faces)
        limit = n_pts if closed_ring else n_pts - 1
        for si in range(n_sec - 1):
            for pi in range(limit):
                a = idx(si, pi)
                b = idx(si, pi + 1)
                c = idx(si + 1, pi + 1)
                d = idx(si + 1, pi)
                self.faces.append(((a, a), (b, b), (c, c)))
                self.faces.append(((a, a), (c, c), (d, d)))

        if cap_ends and n_pts >= 3:
            for si, rev in ((0, True), (n_sec - 1, False)):
                cx = sum(p[0] for p in sections[si]) / n_pts
                cy = sum(p[1] for p in sections[si]) / n_pts
                cz = sum(p[2] for p in sections[si]) / n_pts
                c_idx = len(self.verts) + 1
                self.verts.append((cx, cy, cz))
                self.uvs.append(((u_range[0] + u_range[1]) * 0.5, (v_range[0] + v_range[1]) * 0.5))
                for pi in range(limit):
                    a = idx(si, pi)
                    b = idx(si, pi + 1)
                    if rev:
                        self.faces.append(((c_idx, c_idx), (b, b), (a, a)))
                    else:
                        self.faces.append(((c_idx, c_idx), (a, a), (b, b)))

        # Ensure outward winding relative to this loft's centroid via signed flux
        sub_verts = self.verts[base_v - 1:]
        cx = sum(v[0] for v in sub_verts) / len(sub_verts)
        cy = sum(v[1] for v in sub_verts) / len(sub_verts)
        cz = sum(v[2] for v in sub_verts) / len(sub_verts)
        flux = 0.0
        for (v0, _), (v1, _), (v2, _) in self.faces[face_start:]:
            p0 = self.verts[v0 - 1]
            p1 = self.verts[v1 - 1]
            p2 = self.verts[v2 - 1]
            ux, uy, uz = p1[0] - p0[0], p1[1] - p0[1], p1[2] - p0[2]
            vx, vy, vz = p2[0] - p0[0], p2[1] - p0[1], p2[2] - p0[2]
            nx = uy * vz - uz * vy
            ny = uz * vx - ux * vz
            nz = ux * vy - uy * vx
            fcx = (p0[0] + p1[0] + p2[0]) / 3.0 - cx
            fcy = (p0[1] + p1[1] + p2[1]) / 3.0 - cy
            fcz = (p0[2] + p1[2] + p2[2]) / 3.0 - cz
            flux += fcx * nx + fcy * ny + fcz * nz
        if flux < 0.0:
            for fi in range(face_start, len(self.faces)):
                f0, f1, f2 = self.faces[fi]
                self.faces[fi] = (f0, f2, f1)

    def compute_smooth_normals(self):
        # Weld coincident vertices by rounded position for silky-smooth Gouraud shading across curved panels
        accum = {}
        face_normals = []
        for f in self.faces:
            p0 = self.verts[f[0][0] - 1]
            p1 = self.verts[f[1][0] - 1]
            p2 = self.verts[f[2][0] - 1]
            ux, uy, uz = p1[0] - p0[0], p1[1] - p0[1], p1[2] - p0[2]
            vx, vy, vz = p2[0] - p0[0], p2[1] - p0[1], p2[2] - p0[2]
            nx = uy * vz - uz * vy
            ny = uz * vx - ux * vz
            nz = ux * vy - uy * vx
            face_normals.append((nx, ny, nz))
            for vi, _ in f:
                key = tuple(round(c, 4) for c in self.verts[vi - 1])
                cur = accum.get(key, [0.0, 0.0, 0.0])
                cur[0] += nx
                cur[1] += ny
                cur[2] += nz
                accum[key] = cur
        norms = []
        for v in self.verts:
            key = tuple(round(c, 4) for c in v)
            nx, ny, nz = accum.get(key, [0.0, 1.0, 0.0])
            l = math.sqrt(nx * nx + ny * ny + nz * nz)
            if l < 1e-7:
                norms.append((0.0, 1.0, 0.0))
            else:
                norms.append((nx / l, ny / l, nz / l))
        return norms

    def save(self, path: Path):
        norms = self.compute_smooth_normals()
        lines = ["# Apex Supercars sculpted mesh"]
        for x, y, z in self.verts:
            lines.append(f"v {x:.5f} {y:.5f} {z:.5f}")
        for u, v in self.uvs:
            lines.append(f"vt {u:.5f} {1.0 - v:.5f}")
        for nx, ny, nz in norms:
            lines.append(f"vn {nx:.5f} {ny:.5f} {nz:.5f}")
        for (v0, u0), (v1, u1), (v2, u2) in self.faces:
            lines.append(f"f {v0}/{u0}/{v0} {v1}/{u1}/{v1} {v2}/{u2}/{v2}")
        path.write_text("\n".join(lines) + "\n", encoding="utf-8")

def build_supercar_meshes():
    # Note: In our car local space:
    # +Z = Front (+2.35), -Z = Rear (-2.30), +Y = Up, +X = Left, -X = Right
    # 1. CHASSIS BODY (sculpted low-slung hypercar shell with recessed cabin well & curved fenders)
    body = ObjBuilder()
    z_stations = [
        -2.22, -2.02, -1.75, -1.42, -1.05, -0.60, -0.15, 0.35, 0.85, 1.25, 1.55, 1.85, 2.12, 2.28
    ]
    # Profile parameters at each Z: (half_width, deck_y, fender_peak_y, sill_y, belt_x_ratio)
    profiles = [
        (0.94, 0.78, 0.84, 0.32, 0.92),  # -2.22 rear tail
        (1.08, 0.82, 0.92, 0.24, 0.94),  # -2.02 rear deck
        (1.16, 0.86, 0.98, 0.22, 0.96),  # -1.75 rear haunch
        (1.18, 0.88, 1.00, 0.30, 0.96),  # -1.42 rear wheel arch peak
        (1.10, 0.84, 0.93, 0.22, 0.92),  # -1.05 rear intake flare
        (1.02, 0.72, 0.82, 0.19, 0.88),  # -0.60 sculpted waist
        (1.00, 0.56, 0.78, 0.19, 0.86),  # -0.15 recessed cabin tub
        (1.02, 0.58, 0.80, 0.19, 0.88),  # +0.35 recessed cowl tub
        (1.08, 0.69, 0.84, 0.20, 0.92),  # +0.85 front fender rise
        (1.14, 0.66, 0.86, 0.28, 0.95),  # +1.25 front arch
        (1.12, 0.56, 0.80, 0.28, 0.95),  # +1.55 front wheel arch drop
        (0.98, 0.44, 0.62, 0.20, 0.90),  # +1.85 nose dive
        (0.78, 0.32, 0.44, 0.17, 0.84),  # +2.12 front tip taper
        (0.48, 0.24, 0.28, 0.16, 0.70),  # +2.28 pointed apex nose
    ]
    sections = []
    for z, (hw, dy, fy, sy, bx) in zip(z_stations, profiles):
        pts = [
            (0.0,         dy,              z),
            (hw * 0.36,   dy + 0.02,       z),
            (hw * 0.74,   fy,              z),
            (hw * 0.96,   fy - 0.10,       z),
            (hw * bx,     (fy + sy) * 0.52, z),
            (hw * 0.94,   sy + 0.08,       z),
            (hw * 0.82,   sy,              z),
            (hw * 0.40,   0.16,            z),
            (0.0,         0.15,            z),
            (-hw * 0.40,  0.16,            z),
            (-hw * 0.82,  sy,              z),
            (-hw * 0.94,  sy + 0.08,       z),
            (-hw * bx,    (fy + sy) * 0.52, z),
            (-hw * 0.96,  fy - 0.10,       z),
            (-hw * 0.74,  fy,              z),
            (-hw * 0.36,  dy + 0.02,       z),
        ]
        sections.append(pts)
    body.loft_sections(sections, u_range=(0.04, 0.46), v_range=(0.04, 0.46), closed_ring=True, cap_ends=True)
    body.save(MODEL_DIR / "chassis_body.obj")

    # 2. FIXED AERO CARBON (Front splitter, side skirts, rear diffuser, wing pylons - wing airfoil itself is separate!)
    aero = ObjBuilder()
    splitter_secs = [
        [(-0.78, 0.15, 2.02), (0.78, 0.15, 2.02), (0.82, 0.11, 2.02), (-0.82, 0.11, 2.02)],
        [(-0.62, 0.16, 2.26), (0.62, 0.16, 2.26), (0.65, 0.11, 2.26), (-0.65, 0.11, 2.26)],
        [(-0.34, 0.16, 2.40), (0.34, 0.16, 2.40), (0.36, 0.12, 2.40), (-0.36, 0.12, 2.40)],
    ]
    aero.loft_sections(splitter_secs, u_range=(0.54, 0.96), v_range=(0.04, 0.44), closed_ring=True, cap_ends=True)

    for side in (1.0, -1.0):
        blade = [
            [(side * 0.96, 0.14, -1.05), (side * 1.12, 0.15, -1.05), (side * 1.14, 0.24, -1.05), (side * 1.00, 0.24, -1.05)],
            [(side * 0.94, 0.14, -0.10), (side * 1.08, 0.15, -0.10), (side * 1.08, 0.22, -0.10), (side * 0.96, 0.22, -0.10)],
            [(side * 0.96, 0.14,  0.90), (side * 1.10, 0.15,  0.90), (side * 1.10, 0.24,  0.90), (side * 0.98, 0.24,  0.90)],
        ]
        aero.loft_sections(blade, u_range=(0.54, 0.96), v_range=(0.04, 0.44), closed_ring=True, cap_ends=True)
        fin = [
            [(side * 0.96, 0.28, -0.55), (side * 1.13, 0.30, -0.55), (side * 1.15, 0.72, -0.78), (side * 0.96, 0.70, -0.78)],
            [(side * 0.96, 0.28, -0.45), (side * 1.11, 0.30, -0.45), (side * 1.13, 0.72, -0.68), (side * 0.96, 0.70, -0.68)],
        ]
        aero.loft_sections(fin, u_range=(0.54, 0.96), v_range=(0.04, 0.44), closed_ring=True, cap_ends=True)
        pylon = [
            [(side * 0.36, 0.84, -1.78), (side * 0.41, 0.84, -1.78), (side * 0.41, 0.84, -2.08), (side * 0.36, 0.84, -2.08)],
            [(side * 0.36, 1.25, -1.94), (side * 0.41, 1.25, -1.94), (side * 0.41, 1.25, -2.14), (side * 0.36, 1.25, -2.14)],
        ]
        aero.loft_sections(pylon, u_range=(0.54, 0.96), v_range=(0.04, 0.44), closed_ring=True, cap_ends=True)

    # Rear diffuser fins
    for dx in (-0.54, -0.30, 0.0, 0.30, 0.54):
        dfin = [
            [(dx - 0.025, 0.14, -2.26), (dx + 0.025, 0.14, -2.26), (dx + 0.025, 0.34, -2.22), (dx - 0.025, 0.34, -2.22)],
            [(dx - 0.025, 0.14, -1.92), (dx + 0.025, 0.14, -1.92), (dx + 0.025, 0.24, -1.92), (dx - 0.025, 0.24, -1.92)],
        ]
        aero.loft_sections(dfin, u_range=(0.54, 0.96), v_range=(0.04, 0.44), closed_ring=True, cap_ends=True)
    aero.save(MODEL_DIR / "aero_carbon.obj")

    # 2B. ACTIVE SWAN-NECK REAR WING (Pivoted at 0, 1.25, -2.02 for DRS & Airbrake animations!)
    rw = ObjBuilder()
    wing_x = [-1.18, -0.85, -0.42, 0.0, 0.42, 0.85, 1.18]
    wing_secs = []
    for wx in wing_x:
        arch_y = 0.05 * math.cos(wx * 1.2)
        sweep_z = -0.14 * (abs(wx) / 1.18) ** 1.6
        wing_secs.append([
            (wx, arch_y + 0.02, sweep_z + 0.22),
            (wx, arch_y + 0.05, sweep_z),
            (wx, arch_y + 0.09, sweep_z - 0.24),
            (wx, arch_y + 0.05, sweep_z - 0.26),
            (wx, arch_y + 0.01, sweep_z),
            (wx, arch_y - 0.01, sweep_z + 0.20),
        ])
    rw.loft_sections(wing_secs, u_range=(0.54, 0.96), v_range=(0.04, 0.48), closed_ring=True, cap_ends=True)
    for side in (-1.0, 1.0):
        endplate = [
            [(side * 1.17, -0.15,  0.12), (side * 1.21, -0.15,  0.12), (side * 1.21,  0.13, -0.40), (side * 1.17,  0.13, -0.40)],
            [(side * 1.17, -0.23, -0.33), (side * 1.21, -0.23, -0.33), (side * 1.21,  0.01, -0.42), (side * 1.17,  0.01, -0.42)],
        ]
        rw.loft_sections(endplate, u_range=(0.54, 0.96), v_range=(0.04, 0.48), closed_ring=True, cap_ends=True)
    rw.save(MODEL_DIR / "rear_wing.obj")

    # 2C. DIHEDRAL BUTTERFLY DOORS (Left & Right, pivoted at +-0.96, 0.72, 0.54)
    for side_name, s in (("door_left", 1.0), ("door_right", -1.0)):
        dr = ObjBuilder()
        # Main sculpted carbon+paint door skin stretching from pivot (z=0) back to z=-1.08
        door_secs = [
            [(s * 0.02, -0.46,  0.00), (s * 0.12, -0.46,  0.00), (s * 0.14,  0.02,  0.00), (s * 0.02,  0.04,  0.00)],
            [(s * 0.01, -0.48, -0.48), (s * 0.10, -0.48, -0.48), (s * 0.12,  0.00, -0.48), (s * 0.01,  0.03, -0.48)],
            [(s * 0.02, -0.44, -1.06), (s * 0.13, -0.44, -1.06), (s * 0.15,  0.04, -1.06), (s * 0.02,  0.06, -1.06)],
        ]
        dr.loft_sections(door_secs, u_range=(0.08, 0.42), v_range=(0.08, 0.42), closed_ring=True, cap_ends=True)
        # Sculpted wing-mirror pod mounted near front edge of door
        mirror_secs = [
            [(s * 0.10, 0.03, -0.02), (s * 0.28, 0.07, -0.08), (s * 0.28, 0.14, -0.08), (s * 0.10, 0.08, -0.02)],
            [(s * 0.10, 0.03, -0.14), (s * 0.26, 0.07, -0.18), (s * 0.26, 0.14, -0.18), (s * 0.10, 0.08, -0.14)],
        ]
        dr.loft_sections(mirror_secs, u_range=(0.54, 0.96), v_range=(0.04, 0.44), closed_ring=True, cap_ends=True)
        dr.save(MODEL_DIR / f"{side_name}.obj")

    # 2D. ACTIVE ROOF INTAKE SCOOP (Pivoted at 0, 1.15, -0.30, flips slightly open on Nitro & Wall Climb)
    rs = ObjBuilder()
    scoop_secs = [
        [(-0.20, 0.00,  0.00), (0.20, 0.00,  0.00), (0.18, 0.07,  0.00), (-0.18, 0.07,  0.00)],
        [(-0.17, 0.00, -0.45), (0.17, 0.00, -0.45), (0.14, 0.05, -0.45), (-0.14, 0.05, -0.45)],
    ]
    rs.loft_sections(scoop_secs, u_range=(0.54, 0.96), v_range=(0.04, 0.44), closed_ring=True, cap_ends=True)
    rs.save(MODEL_DIR / "roof_scoop.obj")

    # 3. TEARDROP COCKPIT CANOPY GLASS
    glass = ObjBuilder()
    canopy_stations = [
        (-0.88, 0.40, 0.82, 0.86),
        (-0.50, 0.62, 0.78, 1.04),
        (-0.10, 0.72, 0.74, 1.16),
        ( 0.28, 0.72, 0.74, 1.15),
        ( 0.65, 0.66, 0.72, 0.96),
        ( 1.02, 0.50, 0.68, 0.72),
    ]
    c_secs = []
    for z, cw, bot_y, top_y in canopy_stations:
        c_secs.append([
            (-cw,        bot_y,                        z),
            (-cw * 0.82, bot_y + (top_y - bot_y) * 0.62, z),
            (-cw * 0.45, top_y - 0.02,                 z),
            (0.0,        top_y,                        z),
            ( cw * 0.45, top_y - 0.02,                 z),
            ( cw * 0.82, bot_y + (top_y - bot_y) * 0.62, z),
            ( cw,        bot_y,                        z),
        ])
    glass.loft_sections(c_secs, u_range=(0.05, 0.45), v_range=(0.54, 0.96), closed_ring=False, cap_ends=True)
    glass.save(MODEL_DIR / "canopy_glass.obj")

    # 4. EMISSIVE LIGHTS & EXHAUST PIPES
    lights = ObjBuilder()
    for side in (-1.0, 1.0):
        hl = [
            [(side * 0.56, 0.36, 2.08), (side * 0.84, 0.50, 1.84), (side * 0.86, 0.54, 1.82), (side * 0.58, 0.39, 2.06)],
            [(side * 0.55, 0.35, 2.11), (side * 0.83, 0.49, 1.87), (side * 0.85, 0.53, 1.85), (side * 0.57, 0.38, 2.09)],
        ]
        lights.loft_sections(hl, u_range=(0.55, 0.95), v_range=(0.54, 0.64), closed_ring=True, cap_ends=True)
        tl = [
            [(side * 0.25, 0.64, -2.23), (side * 0.84, 0.72, -2.14), (side * 0.86, 0.75, -2.14), (side * 0.25, 0.67, -2.23)],
            [(side * 0.25, 0.64, -2.26), (side * 0.84, 0.72, -2.17), (side * 0.86, 0.75, -2.17), (side * 0.25, 0.67, -2.26)],
        ]
        lights.loft_sections(tl, u_range=(0.55, 0.95), v_range=(0.72, 0.82), closed_ring=True, cap_ends=True)
    for ex, ey in ((0.0, 0.48), (-0.11, 0.43), (0.11, 0.43)):
        r = 0.048
        ring_a = [(ex + r * math.cos(a), ey + r * math.sin(a), -2.22) for a in [i * math.pi / 4 for i in range(8)]]
        ring_b = [(ex + r * math.cos(a), ey + r * math.sin(a), -2.33) for a in [i * math.pi / 4 for i in range(8)]]
        lights.loft_sections([ring_a, ring_b], u_range=(0.55, 0.75), v_range=(0.88, 0.96), closed_ring=True, cap_ends=True)
    lights.save(MODEL_DIR / "emissive_lights.obj")

    # 4B. EXHAUST NITRO FLAME CONES (Pivoted at 0, 0.46, -2.33, scaled dynamically during Nitro C & shifts!)
    flames = ObjBuilder()
    for ex, ey in ((0.0, 0.02), (-0.11, -0.03), (0.11, -0.03)):
        r0 = 0.042
        r1 = 0.012
        ring_0 = [(ex + r0 * math.cos(a), ey + r0 * math.sin(a),  0.00) for a in [i * math.pi / 4 for i in range(8)]]
        ring_1 = [(ex + r1 * math.cos(a), ey + r1 * math.sin(a), -0.65) for a in [i * math.pi / 4 for i in range(8)]]
        flames.loft_sections([ring_0, ring_1], u_range=(0.56, 0.92), v_range=(0.54, 0.64), closed_ring=True, cap_ends=True)
    flames.save(MODEL_DIR / "exhaust_flames.obj")

    # 5. WHEEL (Centered at 0,0,0, rotating around X axis, radius = 0.38, width = 0.32)
    wheel = ObjBuilder()
    n_ang = 24
    prof = [
        (-0.14, 0.25),
        (-0.16, 0.33),
        (-0.14, 0.38),
        ( 0.00, 0.385),
        ( 0.14, 0.38),
        ( 0.16, 0.33),
        ( 0.14, 0.25),
    ]
    t_secs = []
    for ai in range(n_ang + 1):
        ang = ai * 2.0 * math.pi / n_ang
        cy, cz = math.cos(ang), math.sin(ang)
        t_secs.append([(px_o, pr * cy, pr * cz) for px_o, pr in prof])
    wheel.loft_sections(t_secs, u_range=(0.04, 0.46), v_range=(0.02, 0.98), closed_ring=False, cap_ends=False)

    rim_prof = [(-0.12, 0.24), (0.12, 0.24), (0.14, 0.26), (-0.14, 0.26)]
    r_secs = []
    for ai in range(n_ang + 1):
        ang = ai * 2.0 * math.pi / n_ang
        cy, cz = math.cos(ang), math.sin(ang)
        r_secs.append([(px_o, pr * cy, pr * cz) for px_o, pr in rim_prof])
    wheel.loft_sections(r_secs, u_range=(0.55, 0.95), v_range=(0.05, 0.58), closed_ring=True, cap_ends=False)

    for si in range(10):
        ang = si * 2.0 * math.pi / 10.0
        for branch in (-0.12, 0.12):
            a0 = ang
            a1 = ang + branch
            y0, z0 = 0.06 * math.cos(a0), 0.06 * math.sin(a0)
            y1, z1 = 0.24 * math.cos(a1), 0.24 * math.sin(a1)
            dy, dz = -math.sin(a1) * 0.018, math.cos(a1) * 0.018
            for face_x in (-0.12, 0.12):
                in_x = face_x * 0.78
                spoke = [
                    [(in_x, y0 - dy, z0 - dz), (face_x, y0 - dy, z0 - dz), (face_x, y0 + dy, z0 + dz), (in_x, y0 + dy, z0 + dz)],
                    [(in_x, y1 - dy, z1 - dz), (face_x, y1 - dy, z1 - dz), (face_x, y1 + dy, z1 + dz), (in_x, y1 + dy, z1 + dz)],
                ]
                wheel.loft_sections(spoke, u_range=(0.55, 0.95), v_range=(0.05, 0.58), closed_ring=True, cap_ends=True)
    wheel.save(MODEL_DIR / "wheel.obj")

    # 5B. GLOWING BRAKE ROTOR RING (Rendered emissive inside wheels when braking with Shift!)
    rotor = ObjBuilder()
    disc_secs = []
    for ai in range(17):
        ang = ai * 2.0 * math.pi / 16.0
        cy, cz = math.cos(ang), math.sin(ang)
        disc_secs.append([(-0.04, 0.21 * cy, 0.21 * cz), (0.04, 0.21 * cy, 0.21 * cz), (0.04, 0.08 * cy, 0.08 * cz), (-0.04, 0.08 * cy, 0.08 * cz)])
    rotor.loft_sections(disc_secs, u_range=(0.55, 0.95), v_range=(0.68, 0.82), closed_ring=True, cap_ends=False)
    rotor.save(MODEL_DIR / "brake_rotors.obj")

    # 6. FIRST-PERSON COCKPIT INTERIOR (elevated dashboard + glowing cluster + A-pillars + seats)
    cockpit = ObjBuilder()
    dash_secs = [
        [(-0.68, 0.58, 0.60), (-0.68, 0.76, 0.70), (-0.68, 0.74, 0.92), (-0.68, 0.44, 0.86)],
        [( 0.00, 0.60, 0.64), ( 0.00, 0.78, 0.74), ( 0.00, 0.75, 0.95), ( 0.00, 0.46, 0.88)],
        [( 0.34, 0.62, 0.60), ( 0.34, 0.84, 0.70), ( 0.34, 0.80, 0.92), ( 0.34, 0.46, 0.86)],
        [( 0.68, 0.58, 0.60), ( 0.68, 0.76, 0.70), ( 0.68, 0.74, 0.92), ( 0.68, 0.44, 0.86)],
    ]
    cockpit.loft_sections(dash_secs, u_range=(0.54, 0.96), v_range=(0.04, 0.46), closed_ring=True, cap_ends=True)

    cockpit.add_quad(
        (0.20, 0.705, 0.585), (0.48, 0.705, 0.585),
        (0.48, 0.825, 0.605), (0.20, 0.825, 0.605),
        (0.08, 0.56), (0.92, 0.56), (0.92, 0.92), (0.08, 0.92)
    )
    console_secs = [
        [(-0.10, 0.30, -0.30), (0.10, 0.30, -0.30), (0.11, 0.52, -0.30), (-0.11, 0.52, -0.30)],
        [(-0.12, 0.30,  0.66), (0.12, 0.30,  0.66), (0.13, 0.60,  0.66), (-0.13, 0.60,  0.66)],
    ]
    cockpit.loft_sections(console_secs, u_range=(0.05, 0.45), v_range=(0.05, 0.45), closed_ring=True, cap_ends=True)

    for side in (-1.0, 1.0):
        pillar = [
            [(side * 0.64, 0.70, 0.88), (side * 0.70, 0.70, 0.88), (side * 0.70, 0.74, 0.82), (side * 0.64, 0.74, 0.82)],
            [(side * 0.52, 1.12, 0.28), (side * 0.58, 1.12, 0.28), (side * 0.58, 1.16, 0.22), (side * 0.52, 1.16, 0.22)],
        ]
        cockpit.loft_sections(pillar, u_range=(0.05, 0.45), v_range=(0.05, 0.45), closed_ring=True, cap_ends=True)
    header = [
        [(-0.56, 1.11, 0.22), (-0.56, 1.16, 0.22), (-0.56, 1.16, 0.30), (-0.56, 1.11, 0.30)],
        [( 0.56, 1.11, 0.22), ( 0.56, 1.16, 0.22), ( 0.56, 1.16, 0.30), ( 0.56, 1.11, 0.30)],
    ]
    cockpit.loft_sections(header, u_range=(0.05, 0.45), v_range=(0.05, 0.45), closed_ring=True, cap_ends=True)
    cockpit.save(MODEL_DIR / "cockpit_interior.obj")

    # 7. STEERING WHEEL
    sw = ObjBuilder()
    n_sw = 20
    rim_r = 0.145
    tube_r = 0.017
    sw_secs = []
    for ai in range(n_sw + 1):
        ang = ai * 2.0 * math.pi / n_sw
        cx, cy = math.cos(ang), math.sin(ang)
        if cy < -0.65:
            cy = -0.65
        rx, ry = rim_r * cx, rim_r * cy
        ring = []
        for ti in range(6):
            ta = ti * 2.0 * math.pi / 6.0
            nx = cx * math.cos(ta)
            ny = cy * math.cos(ta)
            nz = math.sin(ta)
            ring.append((rx + tube_r * nx, ry + tube_r * ny, tube_r * nz))
        sw_secs.append(ring)
    sw.loft_sections(sw_secs, u_range=(0.05, 0.45), v_range=(0.05, 0.45), closed_ring=True, cap_ends=False)
    for sx in (-0.13, 0.13):
        spoke = [
            [(0.0, -0.02, -0.012), (0.0, 0.02, -0.012), (0.0, 0.02, 0.012), (0.0, -0.02, 0.012)],
            [(sx,  -0.016, -0.010), (sx,  0.016, -0.010), (sx,  0.016, 0.010), (sx,  -0.016, 0.010)],
        ]
        sw.loft_sections(spoke, u_range=(0.54, 0.96), v_range=(0.04, 0.44), closed_ring=True, cap_ends=True)
    hub = [
        [(-0.04, -0.04, -0.02), (0.04, -0.04, -0.02), (0.04, 0.04, -0.02), (-0.04, 0.04, -0.02)],
        [(-0.03, -0.03,  0.05), (0.03, -0.03,  0.05), (0.03, 0.03,  0.05), (-0.03, 0.03,  0.05)],
    ]
    sw.loft_sections(hub, u_range=(0.54, 0.96), v_range=(0.04, 0.44), closed_ring=True, cap_ends=True)
    sw.save(MODEL_DIR / "steering_wheel.obj")


# ==============================================================================
# 3. SYNTHESIZED CUSTOM SOUND EFFECTS (.WAV -> .OGG VIA FFMPEG)
# ==============================================================================
def write_ogg(name: str, samples, sr=22050):
    wav_path = SOUND_DIR / f"{name}.wav"
    ogg_path = SOUND_DIR / f"{name}.ogg"
    with wave.open(str(wav_path), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(sr)
        buf = bytearray()
        for s in samples:
            v = max(-32767, min(32767, int(s * 32767)))
            buf.extend(struct.pack("<h", v))
        wf.writeframes(bytes(buf))
    subprocess.run(
        ["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav_path), "-c:a", "libvorbis", "-q:a", "4", str(ogg_path)],
        check=True
    )
    wav_path.unlink(missing_ok=True)

def gen_sounds():
    sr = 22050
    # 1. V12 engine loop (2.0s seamless loop at base ~82Hz fundamental + harmonics)
    dur = 2.0
    n = int(sr * dur)
    f0 = 82.0  # integer cycles in 2s = 164
    samples = []
    for i in range(n):
        t = i / sr
        w = 2.0 * math.pi * f0 * t
        s = (
            0.42 * math.sin(w)
            + 0.28 * math.sin(2 * w + 0.3)
            + 0.20 * math.sin(3 * w + 0.6)
            + 0.14 * math.sin(4 * w)
            + 0.10 * math.sin(6 * w)
            + 0.06 * math.sin(1.5 * w)  # exhaust growl subharmonic
        )
        samples.append(s * 0.48)
    write_ogg("engine_loop", samples, sr)

    # 2. Engine ignition roar (1.1s)
    n = int(sr * 1.1)
    samples = []
    phase = 0.0
    for i in range(n):
        t = i / sr
        env = min(1.0, t / 0.08) * math.exp(-max(0.0, t - 0.28) * 2.2)
        freq = 55.0 + 185.0 * math.exp(-((t - 0.24) * 5.0) ** 2) + 40.0 * t
        phase += 2.0 * math.pi * freq / sr
        s = 0.5 * math.sin(phase) + 0.3 * math.sin(2 * phase) + 0.2 * math.sin(3 * phase)
        samples.append(s * env * 0.75)
    write_ogg("engine_start", samples, sr)

    # 3. Gear shift exhaust crackle/pop (0.25s)
    n = int(sr * 0.25)
    samples = []
    seed = 12345
    for i in range(n):
        t = i / sr
        seed = (seed * 1103515245 + 12345) & 0x7FFFFFFF
        noise = (seed / 0x3FFFFFFF) - 1.0
        env = math.exp(-t * 22.0)
        pop = math.sin(2 * math.pi * (160 - 90 * t) * t) * 0.6 + noise * 0.4
        samples.append(pop * env * 0.8)
    write_ogg("gear_shift", samples, sr)

    # 4. Supercar dual-tone horn (0.45s)
    n = int(sr * 0.45)
    samples = []
    for i in range(n):
        t = i / sr
        env = min(1.0, t / 0.02) * min(1.0, (0.45 - t) / 0.04)
        s = 0.5 * math.sin(2 * math.pi * 415 * t) + 0.45 * math.sin(2 * math.pi * 523.25 * t) + 0.15 * math.sin(2 * math.pi * 830 * t)
        samples.append(s * env * 0.55)
    write_ogg("horn", samples, sr)

    # 5. Tire screech (0.5s)
    n = int(sr * 0.5)
    samples = []
    seed = 999
    for i in range(n):
        t = i / sr
        seed = (seed * 1103515245 + 12345) & 0x7FFFFFFF
        noise = (seed / 0x3FFFFFFF) - 1.0
        env = min(1.0, t / 0.05) * math.exp(-t * 3.5)
        s = 0.6 * math.sin(2 * math.pi * (1120 + 90 * math.sin(t * 24)) * t) + 0.25 * noise
        samples.append(s * env * 0.45)
    write_ogg("tire_screech", samples, sr)

    # 6. Mob flatten crunch/thud (0.35s)
    n = int(sr * 0.35)
    samples = []
    seed = 777
    for i in range(n):
        t = i / sr
        seed = (seed * 1103515245 + 12345) & 0x7FFFFFFF
        noise = (seed / 0x3FFFFFFF) - 1.0
        env = math.exp(-t * 14.0)
        thud = math.sin(2 * math.pi * (120 * math.exp(-t * 8.0)) * t)
        samples.append((0.65 * thud + 0.35 * noise * math.exp(-t * 22.0)) * env * 0.85)
    write_ogg("mob_flatten", samples, sr)

    # 7. Crash metallic thud (0.4s)
    n = int(sr * 0.4)
    samples = []
    seed = 4242
    for i in range(n):
        t = i / sr
        seed = (seed * 1103515245 + 12345) & 0x7FFFFFFF
        noise = (seed / 0x3FFFFFFF) - 1.0
        env = math.exp(-t * 11.0)
        s = 0.5 * math.sin(2 * math.pi * 85 * t) + 0.3 * math.sin(2 * math.pi * 210 * t) + 0.35 * noise
        samples.append(s * env * 0.7)
    write_ogg("crash_thud", samples, sr)

    # 8. Repair kit ratchet wrench (0.55s)
    n = int(sr * 0.55)
    samples = []
    for i in range(n):
        t = i / sr
        click = ((int(t * 22) % 2) == 0)
        local_t = (t * 22) % 1.0
        env = math.exp(-local_t * 8.0) if click else 0.05
        s = math.sin(2 * math.pi * 880 * t) * 0.5 + math.sin(2 * math.pi * 1420 * t) * 0.4
        samples.append(s * env * 0.5)
    write_ogg("repair_kit", samples, sr)

    # 9. Refuel glug (0.5s)
    n = int(sr * 0.5)
    samples = []
    for i in range(n):
        t = i / sr
        mod = 0.5 + 0.5 * math.sin(2 * math.pi * 11 * t)
        f = 210 + 140 * mod
        s = math.sin(2 * math.pi * f * t) * (0.4 + 0.6 * mod) * math.exp(-t * 2.0)
        samples.append(s * 0.55)
    write_ogg("refuel", samples, sr)

def main():
    print("Painting textures...")
    paint_car_texture(
        TEX_ENT_DIR / "car_crimson.png",
        primary=(178, 20, 38),
        highlight=(238, 62, 74),
        shadow=(72, 10, 20),
        accent=(235, 42, 54),
    )
    paint_car_texture(
        TEX_ENT_DIR / "car_obsidian.png",
        primary=(34, 36, 44),
        highlight=(84, 88, 98),
        shadow=(14, 15, 18),
        accent=(238, 174, 42),
    )
    paint_car_texture(
        TEX_ENT_DIR / "car_cobalt.png",
        primary=(24, 72, 196),
        highlight=(64, 156, 245),
        shadow=(12, 26, 78),
        accent=(56, 212, 248),
    )
    paint_wheel_texture(TEX_ENT_DIR / "wheel_forged.png", caliper_rgb=(218, 28, 42))
    paint_cockpit_texture(TEX_ENT_DIR / "cockpit_interior.png")

    paint_item_icon(TEX_ITEM_DIR / "supercar_crimson.png", "car_key", (218, 28, 46))
    paint_item_icon(TEX_ITEM_DIR / "supercar_obsidian.png", "car_key", (236, 174, 44))
    paint_item_icon(TEX_ITEM_DIR / "supercar_cobalt.png", "car_key", (46, 146, 245))
    paint_item_icon(TEX_ITEM_DIR / "fuel_can.png", "fuel_can")
    paint_item_icon(TEX_ITEM_DIR / "repair_kit.png", "repair_kit")
    paint_item_icon(TEX_ITEM_DIR / "car_wrench.png", "car_wrench")

    print("Sculpting smooth 3D hypercar OBJ meshes...")
    build_supercar_meshes()

    print("Synthesizing custom .ogg sound effects...")
    gen_sounds()
    print("Asset generation complete!")

if __name__ == "__main__":
    main()
