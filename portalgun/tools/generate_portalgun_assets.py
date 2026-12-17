#!/usr/bin/env python3
"""
Procedural high-detail smooth 3D GeckoLib model, animation, and 256x256 shaded
texture (+ AutoGlowingGeoLayer glowmask) generator for the Aperture Portal Gun
(Minecraft 1.20.1 Forge / GeckoLib 4.4.9).

Uses pure Python (math, json, struct, zlib) so it has zero external dependencies.
"""
import json
import math
import pathlib
import struct
import zlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/portalgun"
GEO_PATH = ASSETS / "geo/portal_gun.geo.json"
ANIM_PATH = ASSETS / "animations/portal_gun.animation.json"
TEX_DIR = ASSETS / "textures/item"

TEX_SIZE = 256
CY = 7.6  # Center Y of the gun barrel axis in Blockbench units (1/16 block)


def clamp(v, lo, hi):
    return lo if v < lo else (hi if v > hi else v)


def lerp(a, b, t):
    return a + (b - a) * t


def lerp_rgb(c1, c2, t):
    return (
        int(clamp(lerp(c1[0], c2[0], t), 0, 255)),
        int(clamp(lerp(c1[1], c2[1], t), 0, 255)),
        int(clamp(lerp(c1[2], c2[2], t), 0, 255)),
    )


def write_png(path: pathlib.Path, w: int, h: int, rgba: bytearray):
    def chunk(tag: bytes, data: bytes) -> bytes:
        return (
            struct.pack("!I", len(data))
            + tag
            + data
            + struct.pack("!I", zlib.crc32(tag + data) & 0xFFFFFFFF)
        )

    raw = bytearray()
    stride = w * 4
    for y in range(h):
        raw.append(0)  # filter type None
        start = y * stride
        raw.extend(rgba[start : start + stride])
    compressed = zlib.compress(bytes(raw), level=6)
    ihdr = struct.pack("!IIBBBBB", w, h, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", compressed) + chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


def make_canvas():
    return bytearray(TEX_SIZE * TEX_SIZE * 4)


def set_px(buf: bytearray, x: int, y: int, r: int, g: int, b: int, a: int = 255):
    if 0 <= x < TEX_SIZE and 0 <= y < TEX_SIZE:
        i = (y * TEX_SIZE + x) * 4
        buf[i] = clamp(r, 0, 255)
        buf[i + 1] = clamp(g, 0, 255)
        buf[i + 2] = clamp(b, 0, 255)
        buf[i + 3] = clamp(a, 0, 255)


def hash2(x: int, y: int) -> float:
    n = (x * 374761393 + y * 668265263) ^ (x * y * 1274126177)
    n = (n ^ (n >> 13)) * 1274126177
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


# Material UV tile map on 256x256 sheet: (u, v, w, h) — each tile has 2px safe bleed padding
TILES = {
    "ceramic_top":    (2,   2,  60, 60),  # Bright glossy white ceramic (upper highlight)
    "ceramic_mid":    (66,  2,  60, 60),  # Sleek neutral cool-white ceramic with seam
    "ceramic_bot":    (130, 2,  60, 60),  # Soft shaded cool-grey ceramic underside
    "ceramic_stripe": (194, 2,  60, 60),  # White ceramic with crisp dark racing stripe
    "gunmetal":       (2,   66, 60, 60),  # Matte dark anodized gunmetal chassis
    "titanium":       (66,  66, 60, 60),  # Brushed machined titanium struts & collars
    "carbon":         (130, 66, 60, 60),  # Woven diagonal carbon-fiber ergonomic grip
    "vent":           (194, 66, 60, 60),  # Recessed louvered dark cooling vents
    "copper_cable":   (2,  130, 60, 60),  # Braided dark copper/graphite conduit hose
    "glass":          (66, 130, 60, 60),  # Translucent frosted containment tube glass
    "glow_core":      (130,130, 60, 60),  # Radiant plasma core (white-hot center -> hue)
    "glow_strip":     (194,130, 60, 60),  # Crisp emissive status bar / muzzle emitter
    "glow_dim":       (2,  194, 60, 60),  # Soft inner chamber glow / gyroscope ring
    "dark_lens":      (66, 194, 60, 60),  # Deep recessed emitter dish with central glow
    "claw_arm":       (130,194, 60, 60),  # Precision gunmetal/titanium emitter claw strut
    "bolt_accent":    (194,194, 60, 60),  # Metallic collar plate with subtle rivets
}


def paint_tile(base, glow, key, fn):
    u0, v0, w, h = TILES[key]
    for dy in range(-2, h + 2):
        for dx in range(-2, w + 2):
            fx = clamp(dx / max(1, w - 1), 0.0, 1.0)
            fy = clamp(dy / max(1, h - 1), 0.0, 1.0)
            bcol, gcol = fn(fx, fy, dx, dy)
            set_px(base, u0 + dx, v0 + dy, *bcol)
            if gcol is not None:
                set_px(glow, u0 + dx, v0 + dy, *gcol)


def generate_textures():
    palettes = {
        "idle": {
            "deep": (18, 128, 168),
            "mid":  (88, 224, 252),
            "hot":  (236, 252, 255),
            "glass": (165, 228, 245),
        },
        "blue": {
            "deep": (8, 92, 235),
            "mid":  (32, 184, 255),
            "hot":  (222, 246, 255),
            "glass": (135, 208, 255),
        },
        "orange": {
            "deep": (218, 62, 6),
            "mid":  (255, 142, 24),
            "hot":  (255, 242, 208),
            "glass": (255, 198, 145),
        },
    }

    for name, pal in palettes.items():
        base = make_canvas()
        glow = make_canvas()

        def ceramic_fn(tint_top, tint_bot, stripe=False):
            def fn(fx, fy, dx, dy):
                # Smooth cylindrical glossy specular highlight across fy
                spec = math.exp(-((fy - 0.30) ** 2) / 0.045) * 0.22
                c = lerp_rgb(tint_top, tint_bot, fy)
                r = int(c[0] + spec * 255)
                g = int(c[1] + spec * 255)
                b = int(c[2] + spec * 255)
                # Subtle micro porcelain finish grain
                n = (hash2(dx, dy) - 0.5) * 4.0
                r, g, b = int(r + n), int(g + n), int(b + n)
                # Hairline precision panel seam
                if abs(fx - 0.5) < 0.018 and 0.08 < fy < 0.92:
                    r, g, b = int(r * 0.84), int(g * 0.86), int(b * 0.89)
                if dy in (1, 58) or dx in (1, 58):
                    r, g, b = int(r * 0.92), int(g * 0.93), int(b * 0.95)
                # Optional sleek Aperture-style dark accent stripe
                if stripe and 0.36 <= fy <= 0.54:
                    r, g, b = 34, 38, 46
                    if 0.43 <= fy <= 0.47:
                        sc = lerp_rgb((58, 64, 76), pal["mid"], 0.45)
                        r, g, b = sc
                return (clamp(r, 0, 255), clamp(g, 0, 255), clamp(b, 0, 255), 255), None
            return fn

        paint_tile(base, glow, "ceramic_top", ceramic_fn((250, 252, 255), (228, 234, 242)))
        paint_tile(base, glow, "ceramic_mid", ceramic_fn((234, 239, 246), (200, 208, 219)))
        paint_tile(base, glow, "ceramic_bot", ceramic_fn((198, 206, 218), (156, 166, 180)))
        paint_tile(base, glow, "ceramic_stripe", ceramic_fn((238, 242, 248), (206, 214, 224), stripe=True))

        def gunmetal_fn(fx, fy, dx, dy):
            c = lerp_rgb((58, 63, 72), (30, 33, 40), fy)
            grain = (hash2(dx, dy // 2) - 0.5) * 10
            spec = math.exp(-((fy - 0.25) ** 2) / 0.03) * 18
            edge = 14 if (dx in (1, 58) or dy in (1, 58)) else 0
            return (
                clamp(int(c[0] + grain + spec + edge), 0, 255),
                clamp(int(c[1] + grain + spec + edge), 0, 255),
                clamp(int(c[2] + grain + spec + edge), 0, 255),
                255,
            ), None

        paint_tile(base, glow, "gunmetal", gunmetal_fn)

        def titanium_fn(fx, fy, dx, dy):
            c = lerp_rgb((168, 176, 188), (94, 102, 114), fy)
            brush = (hash2(dx // 4, dy) - 0.5) * 18
            spec = math.exp(-((fy - 0.28) ** 2) / 0.025) * 42
            seam = -26 if (dx in (1, 58) or dy in (1, 58)) else 0
            return (
                clamp(int(c[0] + brush + spec + seam), 0, 255),
                clamp(int(c[1] + brush + spec + seam), 0, 255),
                clamp(int(c[2] + brush + spec + seam), 0, 255),
                255,
            ), None

        paint_tile(base, glow, "titanium", titanium_fn)

        def carbon_fn(fx, fy, dx, dy):
            cell = ((dx // 2) + (dy // 2)) & 1
            hi = (48, 52, 60) if cell == 0 else (28, 31, 36)
            sheen = math.sin((fx + fy) * math.pi) * 10
            return (
                clamp(int(hi[0] + sheen), 0, 255),
                clamp(int(hi[1] + sheen), 0, 255),
                clamp(int(hi[2] + sheen), 0, 255),
                255,
            ), None

        paint_tile(base, glow, "carbon", carbon_fn)

        def vent_fn(fx, fy, dx, dy):
            slot = (dy % 8) < 4 and 0.14 < fx < 0.86
            if slot:
                depth = (dy % 8) / 3.0
                c = lerp_rgb((12, 14, 18), (28, 32, 38), depth)
                # Tiny warm/cool inner glow bleed in deepest vent center
                if 0.35 < fx < 0.65 and 0.3 < fy < 0.7 and (dy % 8) == 1:
                    gc = lerp_rgb((14, 16, 20), pal["deep"], 0.45)
                    return (*gc, 255), (*pal["deep"], 90)
                return (*c, 255), None
            c = lerp_rgb((78, 84, 94), (50, 54, 62), fy)
            return (*c, 255), None

        paint_tile(base, glow, "vent", vent_fn)

        def cable_fn(fx, fy, dx, dy):
            rib = math.sin(dx * 0.95) * 0.5 + 0.5
            braid = ((dx + dy) & 3) == 0
            c = lerp_rgb((36, 32, 34), (118, 72, 46), rib * (0.85 if braid else 0.35))
            cyl = math.sin(fy * math.pi)
            r = int(c[0] * (0.45 + 0.75 * cyl))
            g = int(c[1] * (0.45 + 0.75 * cyl))
            b = int(c[2] * (0.45 + 0.75 * cyl))
            return (r, g, b, 255), None

        paint_tile(base, glow, "copper_cable", cable_fn)

        def glass_fn(fx, fy, dx, dy):
            gc = pal["glass"]
            # Crisp thin specular streak + faint etched measurement ring
            streak = math.exp(-((fy - 0.22) ** 2) / 0.004)
            ring = 1.0 if (abs(fx - 0.25) < 0.015 or abs(fx - 0.75) < 0.015) else 0.0
            rim = 1.0 if (fx < 0.06 or fx > 0.94) else 0.0
            a = int(clamp(54 + streak * 115 + ring * 38 + rim * 70, 38, 195))
            r = int(clamp(gc[0] + streak * 110 + ring * 45, 0, 255))
            g = int(clamp(gc[1] + streak * 110 + ring * 45, 0, 255))
            b = int(clamp(gc[2] + streak * 110 + ring * 45, 0, 255))
            gcol = (*pal["mid"], int(ring * 55 + rim * 35)) if (ring > 0 or rim > 0) else None
            return (r, g, b, a), gcol

        paint_tile(base, glow, "glass", glass_fn)

        def glow_core_fn(fx, fy, dx, dy):
            dist = math.hypot((fx - 0.5) * 2.0, (fy - 0.5) * 2.0)
            t = clamp(1.0 - dist * 0.85, 0.0, 1.0)
            swirl = math.sin(math.atan2(fy - 0.5, fx - 0.5) * 4.0 + dist * 6.0) * 0.12
            t2 = clamp(t + swirl, 0.0, 1.0)
            if t2 > 0.55:
                c = lerp_rgb(pal["mid"], pal["hot"], (t2 - 0.55) / 0.45)
            else:
                c = lerp_rgb(pal["deep"], pal["mid"], t2 / 0.55)
            return (*c, 255), (*c, 255)

        paint_tile(base, glow, "glow_core", glow_core_fn)

        def glow_strip_fn(fx, fy, dx, dy):
            edge = abs(fy - 0.5) * 2.0
            if edge > 0.82:
                return (34, 38, 46, 255), None
            t = clamp(1.0 - edge / 0.82, 0.0, 1.0)
            c = lerp_rgb(pal["mid"], pal["hot"], t ** 1.4)
            return (*c, 255), (*c, 245)

        paint_tile(base, glow, "glow_strip", glow_strip_fn)

        def glow_dim_fn(fx, fy, dx, dy):
            band = math.sin(fy * math.pi)
            c = lerp_rgb(pal["deep"], pal["mid"], band)
            return (*c, 235), (*c, 210)

        paint_tile(base, glow, "glow_dim", glow_dim_fn)

        def dark_lens_fn(fx, fy, dx, dy):
            dist = math.hypot((fx - 0.5) * 2.0, (fy - 0.5) * 2.0)
            if dist < 0.45:
                c = lerp_rgb(pal["hot"], pal["mid"], dist / 0.45)
                return (*c, 255), (*c, 255)
            if dist < 0.72:
                c = lerp_rgb(pal["deep"], (18, 22, 30), (dist - 0.45) / 0.27)
                ga = int(clamp((1.0 - (dist - 0.45) / 0.27) * 200, 0, 200))
                return (*c, 255), (*pal["deep"], ga) if ga > 8 else None
            return (22, 25, 32, 255), None

        paint_tile(base, glow, "dark_lens", dark_lens_fn)

        def claw_arm_fn(fx, fy, dx, dy):
            c = lerp_rgb((82, 88, 100), (34, 38, 46), fy)
            if 0.42 < fx < 0.58:
                c = lerp_rgb(c, (150, 158, 170), 0.55)
            if dy in (1, 58):
                c = (130, 138, 150)
            return (*c, 255), None

        paint_tile(base, glow, "claw_arm", claw_arm_fn)

        def bolt_accent_fn(fx, fy, dx, dy):
            c = lerp_rgb((132, 140, 154), (72, 78, 90), fy)
            if abs(fy - 0.5) < 0.08:
                c = (44, 48, 56)
            for rx in (0.2, 0.5, 0.8):
                if math.hypot(fx - rx, fy - 0.5) < 0.06:
                    c = (205, 212, 222)
            return (*c, 255), None

        paint_tile(base, glow, "bolt_accent", bolt_accent_fn)

        write_png(TEX_DIR / f"portal_gun_{name}.png", TEX_SIZE, TEX_SIZE, base)
        write_png(TEX_DIR / f"portal_gun_{name}_glowmask.png", TEX_SIZE, TEX_SIZE, glow)


def uv_for(mat: str, u_pad: int = 2, v_pad: int = 2):
    u, v, w, h = TILES[mat]
    face = {"uv": [u + u_pad, v + v_pad], "uv_size": [w - 2 * u_pad, h - 2 * v_pad]}
    return {d: dict(face) for d in ("north", "south", "east", "west", "up", "down")}


def r3(v):
    return round(float(v), 3)


def make_cube(origin, size, mat, pivot=None, rotation=None, inflate=0.0):
    c = {
        "origin": [r3(origin[0]), r3(origin[1]), r3(origin[2])],
        "size": [r3(size[0]), r3(size[1]), r3(size[2])],
        "uv": uv_for(mat),
    }
    if pivot is not None:
        c["pivot"] = [r3(pivot[0]), r3(pivot[1]), r3(pivot[2])]
    if rotation is not None:
        c["rotation"] = [r3(rotation[0]), r3(rotation[1]), r3(rotation[2])]
    if inflate != 0.0:
        c["inflate"] = r3(inflate)
    return c


def build_loft_shell(
    bones: list,
    parent: str,
    prefix: str,
    profile: list,  # list of (z, radius)
    segments: int,
    thickness: float,
    mat_fn,         # fn(seg_idx, ring_idx, angle_deg) -> mat name or None (to skip / cutaway)
    overlap: float = 1.24,
    z_overlap: float = 1.12,
    y_center: float = CY,
):
    """Creates a silky-smooth faceted rotational shell around the Z axis using
    per-stave azimuth child bones (rotation [0, 0, angle_deg]) and tangent-tilted
    longitudinal rib cubes (rotation [slope_deg, 0, 0]) — zero Euler twist or gaps."""
    step_deg = 360.0 / segments
    step_rad = math.radians(step_deg)
    for s in range(segments):
        ang = s * step_deg  # 0 = top (+Y), 90 = left/right, 180 = bottom (-Y)
        cubes = []
        for i in range(len(profile) - 1):
            mat = mat_fn(s, i, ang)
            if mat is None:
                continue
            z0, r0 = profile[i]
            z1, r1 = profile[i + 1]
            zm = 0.5 * (z0 + z1)
            rm = 0.5 * (r0 + r1)
            dz = z1 - z0
            dr = r1 - r0
            seg_len = math.hypot(dz, dr) * z_overlap
            # Width of stave panel at max radius of segment with generous overlap
            width = 2.0 * max(r0, r1, 0.25) * math.tan(step_rad * 0.5) * overlap
            # Slope: in Bedrock, rotating around +X moves +Y toward +Z (positive slope when dr > 0?
            # Verify: right-hand rule around +X: Y->Z, so -Z moves toward +Y. Thus +rx raises -Z,
            # lowers +Z. We want y(z) = rm + (dr/dz)*(z - zm), so at +Z (+dz) we want +dr => rx = -atan2(dr, dz).
            slope_deg = math.degrees(math.atan2(dr, dz)) if dz != 0 else 0.0
            cubes.append(
                make_cube(
                    origin=[-width * 0.5, y_center + rm - thickness * 0.5, zm - seg_len * 0.5],
                    size=[width, thickness, seg_len],
                    mat=mat,
                    pivot=[0.0, y_center + rm, zm],
                    rotation=[slope_deg, 0.0, 0.0],
                )
            )
        if cubes:
            bones.append({
                "name": f"{prefix}_s{s}",
                "parent": parent,
                "pivot": [0.0, y_center, 0.0],
                "rotation": [0.0, 0.0, r3(ang)],
                "cubes": cubes,
            })


def build_ring(bones, parent, prefix, z, r_out, thickness, depth, segments, mat, y_center=CY):
    build_loft_shell(
        bones, parent, prefix,
        profile=[(z - depth * 0.5, r_out), (z + depth * 0.5, r_out)],
        segments=segments,
        thickness=thickness,
        mat_fn=lambda s, i, a: mat,
        overlap=1.22,
        z_overlap=1.0,
        y_center=y_center,
    )


def build_cable(bones, parent, name, pts, radius, mat="copper_cable"):
    """Builds a smooth segmented curved hose connecting 3D points."""
    for i in range(len(pts) - 1):
        x0, y0, z0 = pts[i]
        x1, y1, z1 = pts[i + 1]
        dx, dy, dz = x1 - x0, y1 - y0, z1 - z0
        length = math.sqrt(dx * dx + dy * dy + dz * dz)
        if length < 0.001:
            continue
        yaw = math.degrees(math.atan2(dx, dz))
        horiz = math.hypot(dx, dz)
        pitch = math.degrees(math.atan2(dy, horiz))
        bones.append({
            "name": f"{name}_{i}",
            "parent": parent,
            "pivot": [r3(x0), r3(y0), r3(z0)],
            "rotation": [r3(pitch), r3(yaw), 0.0],
            "cubes": [
                make_cube(
                    origin=[x0 - radius, y0 - radius, z0 - 0.08],
                    size=[radius * 2.0, radius * 2.0, length + 0.18],
                    mat=mat,
                )
            ],
        })


def build_geometry():
    bones = []

    def add_bone(name, parent=None, pivot=(0, CY, 0), rotation=None, cubes=None):
        b = {"name": name, "pivot": [r3(pivot[0]), r3(pivot[1]), r3(pivot[2])], "cubes": cubes or []}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = [r3(rotation[0]), r3(rotation[1]), r3(rotation[2])]
        bones.append(b)

    add_bone("root", pivot=(0, 0, 0))
    add_bone("gun_body", parent="root", pivot=(0, CY, -1.0))

    # 1. Rear teardrop glossy white ceramic cowling (16-sided smooth aerodynamic shell)
    add_bone("rear_shell", parent="gun_body", pivot=(0, CY, 4.5))
    rear_profile = [
        (1.4, 2.72),
        (2.4, 3.28),
        (3.8, 3.62),
        (5.2, 3.50),
        (6.4, 3.00),
        (7.4, 2.18),
        (8.1, 1.20),
        (8.5, 0.42),
    ]

    def rear_mat(s, i, ang):
        # Soft cutaway arch underneath the front half of the rear shell (for cuff & grip)
        dist_bot = abs(((ang - 180 + 180) % 360) - 180)
        if i in (0, 1) and dist_bot <= 50:
            return None
        if i in (2, 3) and dist_bot <= 32:
            return None
        # Recessed dark cooling louver vents along mid-lower flanks
        if i in (2, 3) and (95 <= ang <= 125 or 235 <= ang <= 265):
            return "vent"
        # Sleek dark accent racing stripe flanking the dorsal ridge
        if i in (1, 2, 3, 4) and (38 <= ang <= 52 or 308 <= ang <= 322):
            return "ceramic_stripe"
        # Smooth spherical light-direction shading ramp
        dist_top = min(ang, 360 - ang)
        if dist_top <= 58:
            return "ceramic_top"
        if dist_top <= 118:
            return "ceramic_mid"
        return "ceramic_bot"

    build_loft_shell(bones, "rear_shell", "rear", rear_profile, segments=16, thickness=0.46, mat_fn=rear_mat)

    # Rounded rear tail medallion cap
    add_bone("rear_cap", parent="rear_shell", pivot=(0, CY, 8.5), cubes=[
        make_cube([-0.68, CY - 0.68, 8.22], [1.36, 1.36, 0.42], "gunmetal"),
        make_cube([-0.42, CY - 0.42, 8.48], [0.84, 0.84, 0.24], "titanium"),
    ])

    # Internal dark recessed rear chassis core (prevents seeing gaps inside rear shell)
    add_bone("chassis", parent="gun_body", pivot=(0, CY, 0.0), cubes=[
        make_cube([-1.8, CY - 1.8, 1.35], [3.6, 3.6, 4.4], "gunmetal"),
        make_cube([-1.5, CY - 1.5, -3.65], [3.0, 3.0, 0.36], "gunmetal"),
        make_cube([-1.5, CY - 1.5, 0.85], [3.0, 3.0, 0.42], "gunmetal"),
        # Glowing interior end-cap emitter nodes facing the suspended core
        make_cube([-0.65, CY - 0.65, -3.38], [1.3, 1.3, 0.22], "dark_lens"),
        make_cube([-0.65, CY - 0.65, 0.72], [1.3, 1.3, 0.22], "dark_lens"),
        # Twin upper-side machined titanium support struts spanning the chamber
        make_cube([1.85, CY + 0.15, -3.85], [0.42, 0.42, 5.15], "titanium"),
        make_cube([-2.27, CY + 0.15, -3.85], [0.42, 0.42, 5.15], "titanium"),
        # Twin lower-side machined titanium support struts
        make_cube([1.40, CY - 1.70, -3.85], [0.38, 0.38, 5.15], "titanium"),
        make_cube([-1.78, CY - 1.70, -3.85], [0.38, 0.38, 5.15], "titanium"),
        # Sleek lower gunmetal spine keel bar beneath chamber
        make_cube([-0.55, CY - 2.30, -4.05], [1.10, 0.44, 5.45], "gunmetal"),
    ])

    # Flanged 16-sided machined titanium & gunmetal collars framing the glass chamber
    build_ring(bones, "chassis", "collar_rear_out", 1.32, 2.66, 0.42, 0.56, 16, "bolt_accent")
    build_ring(bones, "chassis", "collar_rear_in",  0.96, 2.15, 0.40, 0.36, 16, "gunmetal")
    build_ring(bones, "chassis", "collar_front_out",-3.78, 2.48, 0.40, 0.56, 16, "bolt_accent")
    build_ring(bones, "chassis", "collar_front_in", -3.42, 2.04, 0.38, 0.34, 16, "gunmetal")

    # 4 sleek curved braided copper/graphite conduit hoses hugging the waist
    for side in (-1, 1):
        tag = "r" if side > 0 else "l"
        build_cable(bones, "chassis", f"cable_hi_{tag}", [
            (side * 2.10, CY + 1.05,  2.2),
            (side * 2.62, CY + 1.22,  0.6),
            (side * 2.74, CY + 1.10, -1.2),
            (side * 2.52, CY + 1.00, -2.9),
            (side * 2.02, CY + 0.90, -4.2),
        ], radius=0.17)
        build_cable(bones, "chassis", f"cable_lo_{tag}", [
            (side * 1.95, CY - 1.35,  2.4),
            (side * 2.48, CY - 1.65,  0.6),
            (side * 2.58, CY - 1.72, -1.2),
            (side * 2.38, CY - 1.55, -2.9),
            (side * 1.88, CY - 1.25, -4.2),
        ], radius=0.16)

    # 2. Ergonomic forearm cuff & sculpted carbon-fiber pistol grip
    add_bone("grip_assembly", parent="gun_body", pivot=(0, CY - 2.6, 2.5), cubes=[
        # Curved angled pistol grip (multi-segment taper)
        make_cube([-0.68, CY - 5.10, 0.85], [1.36, 2.95, 1.48], "carbon", pivot=[0, CY - 2.5, 1.5], rotation=[20, 0, 0]),
        make_cube([-0.62, CY - 5.45, 1.15], [1.24, 0.65, 1.60], "gunmetal", pivot=[0, CY - 2.5, 1.5], rotation=[20, 0, 0]),
        # Sleek trigger guard loop
        make_cube([-0.24, CY - 3.70, -0.35], [0.48, 0.24, 1.45], "gunmetal"),
        make_cube([-0.24, CY - 3.65, -0.45], [0.48, 1.15, 0.24], "gunmetal", pivot=[0, CY - 2.8, -0.3], rotation=[16, 0, 0]),
        # Brushed aluminum trigger blade
        make_cube([-0.16, CY - 3.28, 0.35], [0.32, 0.72, 0.22], "titanium", pivot=[0, CY - 2.7, 0.4], rotation=[18, 0, 0]),
        # Lower forearm palm rail
        make_cube([-1.15, CY - 2.85, 2.40], [2.30, 0.46, 4.10], "gunmetal"),
        make_cube([-0.92, CY - 3.00, 2.80], [1.84, 0.34, 3.30], "carbon"),
    ])

    # 3. Exposed frosted translucent glass containment cylinder (16-sided smooth!)
    add_bone("chamber_glass", parent="gun_body", pivot=(0, CY, -1.25))
    build_loft_shell(
        bones, "chamber_glass", "glass",
        profile=[(-3.38, 1.66), (-1.25, 1.72), (0.88, 1.66)],
        segments=16,
        thickness=0.14,
        mat_fn=lambda s, i, a: "glass",
        overlap=1.08,
        z_overlap=1.02,
    )

    # 4. Suspended glowing plasma energy core & dual counter-rotating gyro rings
    add_bone("energy_core", parent="gun_body", pivot=(0, CY, -1.25))
    add_bone("core_orb", parent="energy_core", pivot=(0, CY, -1.25))
    build_loft_shell(
        bones, "core_orb", "orb",
        profile=[
            (-2.05, 0.16),
            (-1.82, 0.52),
            (-1.52, 0.76),
            (-1.25, 0.84),
            (-0.98, 0.76),
            (-0.68, 0.52),
            (-0.45, 0.16),
        ],
        segments=12,
        thickness=0.22,
        mat_fn=lambda s, i, a: "glow_core",
        overlap=1.28,
        z_overlap=1.18,
    )

    # Gyro ring A & B (12-sided glowing rings spinning around the orb)
    add_bone("core_ring_a", parent="energy_core", pivot=(0, CY, -1.25), rotation=[32, 0, 20])
    build_ring(bones, "core_ring_a", "ringa", -1.25, 1.24, 0.14, 0.18, 12, "glow_dim")
    add_bone("core_ring_b", parent="energy_core", pivot=(0, CY, -1.25), rotation=[-28, 35, -15])
    build_ring(bones, "core_ring_b", "ringb", -1.25, 1.06, 0.12, 0.16, 12, "glow_strip")

    # 5. Sweeping dorsal ceramic bridge spine arching over the chamber (with glowing status bar!)
    add_bone("upper_spine", parent="gun_body", pivot=(0, CY + 2.8, -1.25))
    spine_pts = [
        ( 2.0, CY + 3.05, 2.25),
        ( 0.6, CY + 2.98, 1.98),
        (-1.2, CY + 2.88, 1.82),
        (-2.9, CY + 2.72, 1.90),
        (-4.3, CY + 2.52, 2.15),
    ]
    for i in range(len(spine_pts) - 1):
        z0, y0, w0 = spine_pts[i]
        z1, y1, w1 = spine_pts[i + 1]
        zm, ym, wm = 0.5 * (z0 + z1), 0.5 * (y0 + y1), 0.5 * (w0 + w1)
        dz, dy = z1 - z0, y1 - y0
        slen = math.hypot(dz, dy) * 1.14
        slope = math.degrees(math.atan2(dy, dz))
        # Curved white ceramic dorsal arch plate
        add_bone(f"spine_seg_{i}", parent="upper_spine", pivot=(0, ym, zm), rotation=(slope, 0, 0), cubes=[
            make_cube([-wm * 0.5, ym - 0.18, zm - slen * 0.5], [wm, 0.42, slen], "ceramic_top"),
            make_cube([-wm * 0.42, ym - 0.34, zm - slen * 0.48], [wm * 0.84, 0.22, slen * 0.96], "gunmetal"),
            # Side beveled ceramic skirts
            make_cube([wm * 0.46, ym - 0.42, zm - slen * 0.48], [0.36, 0.56, slen * 0.96], "ceramic_mid",
                      pivot=[wm * 0.46, ym, zm], rotation=[0, 0, 28]),
            make_cube([-wm * 0.46 - 0.36, ym - 0.42, zm - slen * 0.48], [0.36, 0.56, slen * 0.96], "ceramic_mid",
                      pivot=[-wm * 0.46, ym, zm], rotation=[0, 0, -28]),
        ])
    # Iconic bright glowing dorsal status indicator bar (clearly visible in 1st-person!)
    add_bone("status_bar", parent="upper_spine", pivot=(0, CY + 3.16, -1.25), rotation=(4.2, 0, 0), cubes=[
        make_cube([-0.42, CY + 3.06, -3.25], [0.84, 0.24, 4.15], "gunmetal"),
        make_cube([-0.26, CY + 3.18, -3.05], [0.52, 0.18, 3.75], "glow_strip"),
    ])

    # 6. Front aerodynamic tapered white ceramic barrel shroud (16-sided smooth!)
    add_bone("front_shell", parent="gun_body", pivot=(0, CY, -6.2))
    front_profile = [
        (-8.9, 1.56),
        (-7.9, 2.02),
        (-6.5, 2.52),
        (-5.1, 2.74),
        (-3.8, 2.54),
    ]

    def front_mat(s, i, ang):
        # Sleek ventral cutaway scoop exposing the dark anodized actuator underneath
        dist_bot = abs(((ang - 180 + 180) % 360) - 180)
        if i in (0, 1) and dist_bot <= 36:
            return None
        if i == 2 and dist_bot <= 22:
            return None
        # Crisp glowing energy micro-vents on left & right flanks
        if i == 1 and (82 <= ang <= 98 or 262 <= ang <= 278):
            return "glow_strip"
        if i in (1, 2, 3) and (38 <= ang <= 52 or 308 <= ang <= 322):
            return "ceramic_stripe"
        dist_top = min(ang, 360 - ang)
        if dist_top <= 58:
            return "ceramic_top"
        if dist_top <= 118:
            return "ceramic_mid"
        return "ceramic_bot"

    build_loft_shell(bones, "front_shell", "front", front_profile, segments=16, thickness=0.40, mat_fn=front_mat)

    # Dark anodized inner barrel sleeve inside front shroud
    build_loft_shell(
        bones, "front_shell", "barrel_in",
        profile=[(-9.35, 1.24), (-4.0, 1.62)],
        segments=12,
        thickness=0.30,
        mat_fn=lambda s, i, a: "gunmetal",
    )

    # 7. Precision muzzle emitter ring & recessed glowing plasma lens
    add_bone("muzzle_ring", parent="front_shell", pivot=(0, CY, -9.2))
    build_ring(bones, "muzzle_ring", "muz_outer", -9.22, 1.48, 0.34, 0.72, 16, "bolt_accent")
    build_ring(bones, "muzzle_ring", "muz_lip",   -9.68, 1.32, 0.24, 0.34, 16, "gunmetal")
    build_ring(bones, "muzzle_ring", "muz_glow",  -9.64, 1.12, 0.22, 0.28, 16, "glow_strip")
    add_bone("muzzle_lens", parent="muzzle_ring", pivot=(0, CY, -9.35), cubes=[
        make_cube([-0.96, CY - 0.96, -9.38], [1.92, 1.92, 0.24], "dark_lens"),
    ])

    # 8. Three iconic articulated 3-joint curved emitter prongs (120 degrees apart!)
    claw_defs = [
        ("claw_top",   0.0),
        ("claw_left",  120.0),
        ("claw_right", 240.0),
    ]
    for cname, deg in claw_defs:
        add_bone(f"{cname}_mount", parent="front_shell", pivot=(0, CY, -8.8), rotation=(0, 0, deg), cubes=[
            make_cube([-0.42, CY + 1.18, -9.15], [0.84, 0.62, 0.92], "gunmetal"),
        ])
        # Joint 1: sweeps outward & forward (+Y, -Z) -> positive X rotation tilts -Z toward +Y
        add_bone(f"{cname}_base", parent=f"{cname}_mount", pivot=(0, CY + 1.56, -8.72), rotation=(-42, 0, 0), cubes=[
            make_cube([-0.32, CY + 1.40, -10.35], [0.64, 0.42, 1.80], "claw_arm"),
            make_cube([-0.26, CY + 1.72, -10.05], [0.52, 0.22, 1.15], "ceramic_top"),
            # Joint knuckle cylinder
            make_cube([-0.40, CY + 1.32, -10.52], [0.80, 0.54, 0.42], "titanium"),
        ])
        # Joint 2: curves smoothly forward & slightly inward (-X rotation back from +42)
        add_bone(f"{cname}_mid", parent=f"{cname}_base", pivot=(0, CY + 1.58, -10.32), rotation=(48, 0, 0), cubes=[
            make_cube([-0.24, CY + 1.44, -12.05], [0.48, 0.34, 1.85], "claw_arm"),
            make_cube([-0.14, CY + 1.24, -11.75], [0.28, 0.20, 1.30], "copper_cable"),
            make_cube([-0.30, CY + 1.38, -12.18], [0.60, 0.42, 0.34], "titanium"),
        ])
        # Joint 3: curves sharply inward toward focal point with glowing plasma emitter nib!
        add_bone(f"{cname}_tip", parent=f"{cname}_mid", pivot=(0, CY + 1.56, -12.00), rotation=(44, 0, 0), cubes=[
            make_cube([-0.18, CY + 1.44, -13.15], [0.36, 0.28, 1.25], "gunmetal"),
            make_cube([-0.14, CY + 1.44, -13.55], [0.28, 0.24, 0.48], "titanium"),
            # Glowing emitter pin nib
            make_cube([-0.16, CY + 1.42, -13.86], [0.32, 0.28, 0.38], "glow_core"),
        ])

    # Tiny floating focal plasma spark (scale 0 in idle, flashes on fire/reload)
    add_bone("muzzle_spark", parent="front_shell", pivot=(0, CY, -10.65), cubes=[
        make_cube([-0.42, CY - 0.42, -11.07], [0.84, 0.84, 0.84], "glow_core",
                  pivot=[0, CY, -10.65], rotation=[45, 45, 0]),
    ])

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": "geometry.portal_gun",
                    "texture_width": TEX_SIZE,
                    "texture_height": TEX_SIZE,
                    "visible_bounds_width": 3,
                    "visible_bounds_height": 2,
                    "visible_bounds_offset": [0, 0.5, 0],
                },
                "bones": bones,
            }
        ],
    }
    GEO_PATH.parent.mkdir(parents=True, exist_ok=True)
    GEO_PATH.write_text(json.dumps(geo, separators=(",", ":")), encoding="utf-8")
    total_cubes = sum(len(b["cubes"]) for b in bones)
    print(f"Wrote {GEO_PATH.name}: {len(bones)} bones, {total_cubes} cubes")


def build_animations():
    def kf(vec, easing="easeInOutSine"):
        return {"vector": vec, "easing": easing}

    def claw_flare(base_deg, mid_deg, tip_deg, t_peak=0.05, t_end=0.45):
        out = {}
        for c in ("claw_top", "claw_left", "claw_right"):
            out[f"{c}_base"] = {"rotation": {
                "0.0": kf([0, 0, 0], "easeOutCubic"),
                f"{t_peak}": kf([base_deg, 0, 0], "easeOutCubic"),
                f"{t_end * 0.65:.2f}": kf([-base_deg * 0.14, 0, 0], "easeInOutSine"),
                f"{t_end}": kf([0, 0, 0], "easeInOutSine"),
            }}
            out[f"{c}_mid"] = {"rotation": {
                "0.0": kf([0, 0, 0], "easeOutCubic"),
                f"{t_peak + 0.02:.2f}": kf([mid_deg, 0, 0], "easeOutCubic"),
                f"{t_end}": kf([0, 0, 0], "easeInOutSine"),
            }}
            out[f"{c}_tip"] = {"rotation": {
                "0.0": kf([0, 0, 0], "easeOutCubic"),
                f"{t_peak + 0.03:.2f}": kf([tip_deg, 0, 0], "easeOutCubic"),
                f"{t_end}": kf([0, 0, 0], "easeInOutSine"),
            }}
        return out

    fire_blue_bones = {
        "gun_body": {
            "position": {
                "0.0": kf([0, 0, 0], "easeOutCubic"),
                "0.05": kf([0, 0.28, 1.85], "easeOutCubic"),
                "0.18": kf([0, -0.08, -0.25], "easeInOutSine"),
                "0.45": kf([0, 0, 0], "easeInOutSine"),
            },
            "rotation": {
                "0.0": kf([0, 0, 0], "easeOutCubic"),
                "0.05": kf([-7.5, -1.2, -2.5], "easeOutCubic"),
                "0.22": kf([1.0, 0.3, 0.5], "easeInOutSine"),
                "0.45": kf([0, 0, 0], "easeInOutSine"),
            },
        },
        "front_shell": {
            "position": {
                "0.0": kf([0, 0, 0], "easeOutCubic"),
                "0.04": kf([0, 0, 0.65], "easeOutCubic"),
                "0.30": kf([0, 0, 0], "easeInOutSine"),
            }
        },
        "core_orb": {
            "scale": {
                "0.0": kf([1.0, 1.0, 1.0]),
                "0.04": kf([1.42, 1.42, 1.42], "easeOutCubic"),
                "0.18": kf([0.82, 0.82, 0.82], "easeInOutSine"),
                "0.45": kf([1.0, 1.0, 1.0], "easeInOutSine"),
            }
        },
        "core_ring_a": {"rotation": {"0.0": [0, 0, 0], "0.45": [360, 180, 360]}},
        "core_ring_b": {"rotation": {"0.0": [0, 0, 0], "0.45": [-360, -240, 180]}},
        "muzzle_spark": {
            "scale": {
                "0.0": [0.0, 0.0, 0.0],
                "0.04": [2.2, 2.2, 2.2],
                "0.14": [0.0, 0.0, 0.0],
            },
            "rotation": {"0.0": [0, 0, 0], "0.14": [0, 0, 140]},
        },
        **claw_flare(-24, 14, 10),
    }

    fire_orange_bones = json.loads(json.dumps(fire_blue_bones))
    fire_orange_bones["gun_body"]["rotation"]["0.05"] = kf([-8.0, 1.4, 2.8], "easeOutCubic")
    fire_orange_bones["core_ring_a"] = {"rotation": {"0.0": [0, 0, 0], "0.45": [-360, 180, -360]}}

    reload_bones = {
        "gun_body": {
            "position": {
                "0.0": kf([0, 0, 0]),
                "0.18": kf([-0.6, -0.5, 0.9], "easeInOutSine"),
                "0.48": kf([-0.4, 0.35, 1.2], "easeInOutSine"),
                "0.68": kf([0, 0.15, -0.35], "easeOutCubic"),
                "0.90": kf([0, 0, 0], "easeInOutSine"),
            },
            "rotation": {
                "0.0": kf([0, 0, 0]),
                "0.18": kf([-14, 18, -22], "easeInOutSine"),
                "0.45": kf([10, 14, -16], "easeInOutSine"),
                "0.66": kf([-3, -2, 4], "easeOutCubic"),
                "0.90": kf([0, 0, 0], "easeInOutSine"),
            },
        },
        "upper_spine": {
            "position": {
                "0.0": [0, 0, 0],
                "0.22": kf([0, 0.55, 0.2], "easeOutCubic"),
                "0.55": kf([0, 0.55, 0.2], "easeInOutSine"),
                "0.72": kf([0, 0, 0], "easeInCubic"),
            }
        },
        "front_shell": {
            "position": {
                "0.0": [0, 0, 0],
                "0.25": kf([0, 0, -0.65], "easeOutCubic"),
                "0.58": kf([0, 0, 0.45], "easeInCubic"),
                "0.85": kf([0, 0, 0], "easeInOutSine"),
            }
        },
        "core_orb": {
            "scale": {
                "0.0": [1, 1, 1],
                "0.25": kf([0.35, 0.35, 0.35], "easeInSine"),
                "0.55": kf([1.45, 1.45, 1.45], "easeOutCubic"),
                "0.90": kf([1, 1, 1], "easeInOutSine"),
            }
        },
        "core_ring_a": {"rotation": {"0.0": [0, 0, 0], "0.90": [720, 360, 720]}},
        "core_ring_b": {"rotation": {"0.0": [0, 0, 0], "0.90": [-720, -540, 360]}},
        "muzzle_spark": {
            "scale": {
                "0.0": [0, 0, 0],
                "0.52": [0, 0, 0],
                "0.60": [1.5, 1.5, 1.5],
                "0.75": [0, 0, 0],
            }
        },
        **claw_flare(-32, 20, 16, t_peak=0.28, t_end=0.88),
    }

    idle_bones = {
        "gun_body": {
            "position": {
                "0.0": kf([0, 0.0, 0]),
                "1.5": kf([0, 0.16, 0.08]),
                "3.0": kf([0, 0.0, 0]),
            },
            "rotation": {
                "0.0": kf([0, 0, 0]),
                "1.5": kf([0.6, 0, 0.4]),
                "3.0": kf([0, 0, 0]),
            },
        },
        "core_orb": {
            "scale": {
                "0.0": kf([0.96, 0.96, 0.96]),
                "1.5": kf([1.06, 1.06, 1.06]),
                "3.0": kf([0.96, 0.96, 0.96]),
            },
            "rotation": {"0.0": [0, 0, 0], "3.0": [0, 360, 0]},
        },
        "core_ring_a": {"rotation": {"0.0": [0, 0, 0], "3.0": [360, 0, 180]}},
        "core_ring_b": {"rotation": {"0.0": [0, 0, 0], "3.0": [-180, 360, -360]}},
        "muzzle_spark": {"scale": [0.0, 0.0, 0.0]},
        "claw_top_base":   {"rotation": {"0.0": kf([0, 0, 0]), "1.5": kf([-2.2, 0, 0]), "3.0": kf([0, 0, 0])}},
        "claw_left_base":  {"rotation": {"0.0": kf([0, 0, 0]), "1.5": kf([-2.2, 0, 0]), "3.0": kf([0, 0, 0])}},
        "claw_right_base": {"rotation": {"0.0": kf([0, 0, 0]), "1.5": kf([-2.2, 0, 0]), "3.0": kf([0, 0, 0])}},
        "claw_top_tip":    {"rotation": {"0.0": kf([0, 0, 0]), "1.5": kf([2.5, 0, 0]), "3.0": kf([0, 0, 0])}},
        "claw_left_tip":   {"rotation": {"0.0": kf([0, 0, 0]), "1.5": kf([2.5, 0, 0]), "3.0": kf([0, 0, 0])}},
        "claw_right_tip":  {"rotation": {"0.0": kf([0, 0, 0]), "1.5": kf([2.5, 0, 0]), "3.0": kf([0, 0, 0])}},
    }

    anims = {
        "format_version": "1.8.0",
        "animations": {
            "idle":        {"loop": True,  "animation_length": 3.0,  "bones": idle_bones},
            "fire_blue":   {"loop": False, "animation_length": 0.45, "bones": fire_blue_bones},
            "fire_orange": {"loop": False, "animation_length": 0.45, "bones": fire_orange_bones},
            "reload":      {"loop": False, "animation_length": 0.90, "bones": reload_bones},
        },
    }
    ANIM_PATH.parent.mkdir(parents=True, exist_ok=True)
    ANIM_PATH.write_text(json.dumps(anims, indent=2), encoding="utf-8")
    print(f"Wrote {ANIM_PATH.name}: {len(anims['animations'])} animations")


if __name__ == "__main__":
    generate_textures()
    build_geometry()
    build_animations()
    print("All Portal Gun 3D assets generated successfully.")
