#!/usr/bin/env python3
"""Generate pixel-art item texture and mod logo PNGs using only Python stdlib."""
import math
import struct
import zlib
from pathlib import Path


def write_png(path: Path, width: int, height: int, rgba_bytes: bytes) -> None:
    assert len(rgba_bytes) == width * height * 4

    def chunk(chunk_type: bytes, data: bytes) -> bytes:
        body = chunk_type + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    raw = bytearray()
    stride = width * 4
    for y in range(height):
        raw.append(0)  # filter type None
        raw.extend(rgba_bytes[y * stride : (y + 1) * stride])

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


def make_rigging_wand(out_path: Path) -> None:
    # 16x16 shaded walnut + brushed brass rigging wand with faceted amber-gold keyframe head
    # and tiny crisp X/Y/Z axis accent pips.
    palette = {
        ".": (0, 0, 0, 0),
        "o": (26, 22, 20, 255),      # dark outline
        "w": (78, 52, 34, 255),      # walnut shadow
        "W": (118, 80, 52, 255),     # walnut mid
        "h": (152, 108, 72, 255),    # walnut highlight
        "b": (132, 98, 40, 255),     # brass shadow
        "B": (201, 158, 68, 255),    # brass mid
        "G": (244, 212, 124, 255),   # brass glint
        "s": (62, 74, 92, 255),      # steel shadow
        "S": (124, 142, 168, 255),   # steel mid
        "L": (196, 212, 232, 255),   # steel highlight
        "a": (214, 132, 24, 255),    # amber core shadow
        "A": (250, 184, 54, 255),    # amber core mid
        "C": (255, 240, 178, 255),   # amber core specular
        "r": (232, 76, 76, 255),     # X axis pip (red)
        "g": (74, 198, 114, 255),    # Y axis pip (green)
        "u": (72, 152, 240, 255),    # Z axis pip (blue)
    }
    grid = [
        "...........o....",
        "..........oGo...",
        ".........oSCGo..",
        "........oLCACBo.",
        ".......oSGAaABo.",
        "......obBsaABo..",
        "......oBGbBBo...",
        ".......obBGor...",
        "......owhBBo....",
        ".....owhWbo..u..",
        "....owhWwo......",
        "...owhWwo.......",
        "..owhWwo...g....",
        ".obBWwo.........",
        ".oBGbo..........",
        "..ooo...........",
    ]
    assert len(grid) == 16 and all(len(row) == 16 for row in grid)
    # Remove detached stray decorative pips; embed subtle RGB collar & gimbal pips directly on silhouette
    grid = [
        "...........g....",
        "..........oGo...",
        ".........oLCGo..",
        "........oSCACBo.",
        ".......oSGAaABor",
        "......oSGAaABo..",
        ".......oBsaBo...",
        "......obBGbo....",
        ".....oBGBWo.....",
        "....owhWbo......",
        "...owhWwo.......",
        "..owhWwo........",
        ".owhWwo.........",
        ".obBwo..........",
        ".oBGbo..........",
        "..ooo...........",
    ]
    assert len(grid) == 16 and all(len(row) == 16 for row in grid)
    buf = bytearray()
    for row in grid:
        for ch in row:
            buf.extend(palette[ch])
    write_png(out_path, 16, 16, bytes(buf))


def blend(dst, src):
    sa = src[3] / 255.0
    da = dst[3] / 255.0
    oa = sa + da * (1.0 - sa)
    if oa <= 1e-6:
        return (0, 0, 0, 0)
    r = (src[0] * sa + dst[0] * da * (1.0 - sa)) / oa
    g = (src[1] * sa + dst[1] * da * (1.0 - sa)) / oa
    b = (src[2] * sa + dst[2] * da * (1.0 - sa)) / oa
    return (int(r), int(g), int(b), int(oa * 255))


def make_logo(out_path: Path) -> None:
    # 256x256 clean dark slate emblem with subtle grid, wireframe bone joints, and amber keyframe diamond
    w = h = 256
    pixels = [(20, 24, 32, 255)] * (w * h)

    def put(x, y, col):
        if 0 <= x < w and 0 <= y < h:
            pixels[y * w + x] = blend(pixels[y * w + x], col)

    def fill_rect(x0, y0, x1, y1, col):
        for y in range(max(0, int(y0)), min(h, int(y1))):
            for x in range(max(0, int(x0)), min(w, int(x1))):
                put(x, y, col)

    def draw_line(x0, y0, x1, y1, thickness, col):
        steps = max(1, int(math.hypot(x1 - x0, y1 - y0) * 2))
        r = thickness / 2.0
        for i in range(steps + 1):
            t = i / steps
            cx = x0 + (x1 - x0) * t
            cy = y0 + (y1 - y0) * t
            for dy in range(int(-r - 1), int(r + 2)):
                for dx in range(int(-r - 1), int(r + 2)):
                    d = math.hypot(dx, dy)
                    if d <= r:
                        put(int(cx + dx), int(cy + dy), col)

    def fill_diamond(cx, cy, rad, col):
        for y in range(int(cy - rad - 1), int(cy + rad + 2)):
            for x in range(int(cx - rad - 1), int(cx + rad + 2)):
                if abs(x - cx) + abs(y - cy) <= rad:
                    put(x, y, col)

    # Background radial shading & crisp hairline grid
    for y in range(h):
        for x in range(w):
            dx = (x - 128) / 140.0
            dy = (y - 110) / 140.0
            dist = min(1.0, math.hypot(dx, dy))
            base = int(34 - 16 * dist)
            pixels[y * w + x] = (base, base + 5, base + 14, 255)

    for g in range(32, 256, 32):
        fill_rect(g, 0, g + 1, h, (148, 163, 184, 18))
        fill_rect(0, g, w, g + 1, (148, 163, 184, 18))

    # Outer border frame
    fill_rect(12, 12, 244, 16, (71, 85, 105, 180))
    fill_rect(12, 240, 244, 244, (71, 85, 105, 180))
    fill_rect(12, 12, 16, 244, (71, 85, 105, 180))
    fill_rect(240, 12, 244, 244, (71, 85, 105, 180))

    # Stylized voxel humanoid skeleton in dynamic waving/hero pose
    bone_col = (226, 232, 240, 245)
    head = (128, 66)
    neck = (128, 86)
    pelvis = (124, 138)
    l_sh = (100, 92)
    r_sh = (156, 90)
    l_hand = (74, 128)
    r_hand = (188, 52)
    l_foot = (100, 188)
    r_foot = (152, 184)

    # Head block
    fill_rect(108, 44, 148, 82, (51, 65, 85, 255))
    fill_rect(108, 44, 148, 48, (148, 163, 184, 220))
    fill_rect(108, 44, 112, 82, (100, 116, 139, 220))
    fill_rect(116, 58, 124, 66, (250, 184, 54, 255))
    fill_rect(132, 58, 140, 66, (250, 184, 54, 255))

    # Bones
    for a, b in [
        (neck, pelvis), (l_sh, r_sh), (l_sh, l_hand), (r_sh, r_hand),
        (pelvis, l_foot), (pelvis, r_foot)
    ]:
        draw_line(a[0], a[1], b[0], b[1], 7, bone_col)

    # Subtle 3D axis triad near pelvis
    draw_line(124, 138, 164, 138, 3, (239, 68, 68, 220))
    draw_line(124, 138, 124, 100, 3, (34, 197, 94, 220))
    draw_line(124, 138, 102, 156, 3, (59, 130, 246, 220))

    # Joint nodes
    for j in [neck, pelvis, l_sh, r_sh, l_hand, r_hand, l_foot, r_foot]:
        fill_diamond(j[0], j[1], 8, (15, 23, 42, 255))
        fill_diamond(j[0], j[1], 5, (250, 184, 54, 255))

    # Bottom timeline strip with keyframe diamonds
    fill_rect(36, 212, 220, 216, (100, 116, 139, 220))
    for kx, active in [(56, False), (104, False), (128, True), (172, False), (204, False)]:
        rad = 11 if active else 7
        col = (250, 184, 54, 255) if active else (148, 163, 184, 255)
        fill_diamond(kx, 214, rad, col)
    fill_rect(127, 196, 129, 230, (250, 184, 54, 200))

    buf = bytearray()
    for p in pixels:
        buf.extend(p)
    write_png(out_path, w, h, bytes(buf))


if __name__ == "__main__":
    root = Path(__file__).resolve().parent.parent
    res = root / "src" / "main" / "resources"
    make_rigging_wand(res / "assets" / "rigstudio" / "textures" / "item" / "rigging_wand.png")
    make_logo(res / "rigstudio_logo.png")
    print("Generated RigStudio textures successfully.")
