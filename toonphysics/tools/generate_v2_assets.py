#!/usr/bin/env python3
"""Generates Toon Physics v2.0.0 assets:
- 9 jagged starburst comic word-pop PNGs (128x64) in textures/fx/
- Upgraded vibrant 128x128 Roadrunner figure-8 wheel_blur_0/1.png
- 4 new phase-accumulated cartoon OGG SFX (wall_splat, skid_screech, pinwheel_whoosh, air_stomp)
  plus punchier v2 boing.ogg and mallet_bonk.ogg
- Updates sounds.json and lang/en_us.json (preserving existing keys)
Pure Python stdlib + ffmpeg (libvorbis).
"""
import json, math, os, random, struct, subprocess, tempfile, wave, zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "toonphysics"
SR = 22050
INK = (20, 18, 24, 255)


class Canvas:
    def __init__(self, w, h):
        self.w = w
        self.h = h
        self.buf = bytearray(w * h * 4)

    def set(self, x, y, col):
        xi, yi = int(x), int(y)
        if 0 <= xi < self.w and 0 <= yi < self.h:
            r, g, b, a = col
            if a <= 0:
                return
            idx = (yi * self.w + xi) * 4
            if a >= 255:
                self.buf[idx:idx + 4] = bytes((r, g, b, 255))
            else:
                dr, dg, db, da = self.buf[idx:idx + 4]
                sa = a / 255.0
                inv = (da / 255.0) * (1.0 - sa)
                oa = sa + inv
                if oa > 0:
                    self.buf[idx] = int((r * sa + dr * inv) / oa)
                    self.buf[idx + 1] = int((g * sa + dg * inv) / oa)
                    self.buf[idx + 2] = int((b * sa + db * inv) / oa)
                    self.buf[idx + 3] = int(oa * 255)

    def get(self, x, y):
        if 0 <= x < self.w and 0 <= y < self.h:
            i = (y * self.w + x) * 4
            return (self.buf[i], self.buf[i + 1], self.buf[i + 2], self.buf[i + 3])
        return (0, 0, 0, 0)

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


def lerp_col(c1, c2, t):
    t = max(0.0, min(1.0, t))
    return (
        int(c1[0] + (c2[0] - c1[0]) * t),
        int(c1[1] + (c2[1] - c1[1]) * t),
        int(c1[2] + (c2[2] - c1[2]) * t),
        255,
    )


# Bold 5x7 uppercase bitmap glyphs
FONT = {
    "A": ["01110", "10001", "10001", "11111", "10001", "10001", "10001"],
    "B": ["11110", "10001", "10001", "11110", "10001", "10001", "11110"],
    "C": ["01111", "10000", "10000", "10000", "10000", "10000", "01111"],
    "D": ["11110", "10001", "10001", "10001", "10001", "10001", "11110"],
    "E": ["11111", "10000", "10000", "11110", "10000", "10000", "11111"],
    "F": ["11111", "10000", "10000", "11110", "10000", "10000", "10000"],
    "G": ["01111", "10000", "10000", "10111", "10001", "10001", "01110"],
    "H": ["10001", "10001", "10001", "11111", "10001", "10001", "10001"],
    "I": ["11111", "00100", "00100", "00100", "00100", "00100", "11111"],
    "K": ["10001", "10010", "10100", "11000", "10100", "10010", "10001"],
    "L": ["10000", "10000", "10000", "10000", "10000", "10000", "11111"],
    "M": ["10001", "11011", "10101", "10101", "10001", "10001", "10001"],
    "N": ["10001", "11001", "10101", "10011", "10001", "10001", "10001"],
    "O": ["01110", "10001", "10001", "10001", "10001", "10001", "01110"],
    "P": ["11110", "10001", "10001", "11110", "10000", "10000", "10000"],
    "R": ["11110", "10001", "10001", "11110", "10100", "10010", "10001"],
    "S": ["01111", "10000", "10000", "01110", "00001", "00001", "11110"],
    "T": ["11111", "00100", "00100", "00100", "00100", "00100", "00100"],
    "W": ["10001", "10001", "10001", "10101", "10101", "11011", "10001"],
    "Y": ["10001", "10001", "01010", "00100", "00100", "00100", "00100"],
    "Z": ["11111", "00001", "00010", "00100", "01000", "10000", "11111"],
    "!": ["01100", "01100", "01100", "01100", "01100", "00000", "01100"],
}

# (filename, label, outer_burst_col, inner_burst_col, text_top, text_bot, seed)
WORDS = [
    ("bonk",  "BONK!",  (255, 212, 36),  (255, 248, 170), (255, 62, 52),   (198, 22, 34),  11),
    ("pow",   "POW!",   (255, 76, 48),   (255, 228, 72),  (255, 248, 200), (255, 192, 24), 22),
    ("wham",  "WHAM!",  (255, 138, 28),  (255, 236, 98),  (255, 44, 68),   (166, 16, 42),  33),
    ("boing", "BOING!", (52, 216, 138),  (228, 255, 152), (255, 242, 72),  (255, 140, 24), 44),
    ("splat", "SPLAT!", (168, 72, 244),  (255, 136, 224), (255, 244, 88),  (255, 166, 28), 55),
    ("zip",   "ZIP!",   (48, 184, 255),  (208, 248, 255), (255, 236, 46),  (255, 132, 18), 66),
    ("clang", "CLANG!", (182, 202, 226), (242, 249, 255), (255, 208, 42),  (224, 96, 24),  77),
    ("boom",  "BOOM!",  (242, 46, 38),   (255, 204, 48),  (255, 252, 224), (255, 142, 26), 88),
    ("yikes", "YIKES!", (255, 228, 52),  (255, 252, 214), (236, 42, 128),  (138, 18, 96),  99),
]


def make_word_pop(label, c_out, c_in, t_top, t_bot, seed):
    W, H = 128, 64
    c = Canvas(W, H)
    rng = random.Random(seed)
    cx, cy = W * 0.5, H * 0.5
    spikes = 14
    radii_out = [1.0 + rng.uniform(-0.14, 0.16) for _ in range(spikes)]
    radii_in = [0.60 + rng.uniform(-0.08, 0.08) for _ in range(spikes)]

    def burst_radius(ang, scale=1.0):
        u = (ang % (2.0 * math.pi)) / (2.0 * math.pi) * spikes * 2.0
        idx = int(u)
        frac = u - idx
        r0 = radii_out[idx // 2 % spikes] if idx % 2 == 0 else radii_in[idx // 2 % spikes]
        r1 = radii_out[(idx + 1) // 2 % spikes] if (idx + 1) % 2 == 0 else radii_in[(idx + 1) // 2 % spikes]
        return (r0 + (r1 - r0) * frac) * scale

    rx, ry = 55.0, 26.5
    # Drop shadow behind burst
    for y in range(H):
        for x in range(W):
            dx = (x - (cx + 3.0)) / rx
            dy = (y - (cy + 3.0)) / ry
            d = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            if d <= burst_radius(ang, 1.07):
                c.set(x, y, INK)

    # Outer burst ink + vibrant fill + inner hot burst + Ben-Day halftone dots
    for y in range(H):
        for x in range(W):
            dx = (x - cx) / rx
            dy = (y - cy) / ry
            d = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            rb = burst_radius(ang, 1.0)
            if d <= rb * 1.09:
                c.set(x, y, INK)
            if d <= rb * 0.96:
                if d <= rb * 0.62:
                    col = lerp_col((255, 255, 244), c_in, d / max(0.01, rb * 0.62))
                else:
                    col = lerp_col(c_in, c_out, (d - rb * 0.62) / max(0.01, rb * 0.34))
                    # subtle halftone speckles on outer burst
                    if ((x // 4 + y // 4) % 2 == 0) and (x % 4 == 1) and (y % 4 == 1):
                        col = lerp_col(col, (255, 255, 255), 0.25)
                c.set(x, y, col)

    # Render bold italic text into a boolean mask
    n_chars = len(label)
    cell = 3 if n_chars <= 5 else 2
    gap = 4 if n_chars <= 5 else 3
    thicken = 1 if cell == 3 else 1
    glyph_w = 5 * cell
    glyph_h = 7 * cell
    total_w = n_chars * glyph_w + (n_chars - 1) * gap
    # Trim narrow '!' trailing width slightly
    if label.endswith("!"):
        total_w -= cell * 2
    start_x = int((W - total_w) * 0.5) - 1
    start_y = int((H - glyph_h) * 0.5)

    mask = [[False] * W for _ in range(H)]
    rel_y = [[0.0] * W for _ in range(H)]
    for ci, ch in enumerate(label):
        rows = FONT[ch]
        ox = start_x + ci * (glyph_w + gap)
        # Playful comic bounce per letter
        bounce_y = int(round(math.sin(ci * 1.45 + seed) * 1.8))
        for gy, row in enumerate(rows):
            for gx, bit in enumerate(row):
                if bit != "1":
                    continue
                for py in range(cell + thicken):
                    for px in range(cell + thicken):
                        ry_px = gy * cell + py
                        skew = int(round((glyph_h - ry_px) * 0.14))
                        xx = ox + gx * cell + px + skew
                        yy = start_y + bounce_y + ry_px
                        if 0 <= xx < W and 0 <= yy < H:
                            mask[yy][xx] = True
                            rel_y[yy][xx] = min(1.0, ry_px / max(1.0, glyph_h))

    # Thick 3D comic drop shadow for letters
    for y in range(H):
        for x in range(W):
            if mask[y][x]:
                for dy in range(1, 5):
                    for dx in range(1, 5):
                        c.set(x + dx, y + dy, INK)

    # Thick 2px ink outline around letters
    for y in range(H):
        for x in range(W):
            if mask[y][x]:
                for dy in range(-2, 3):
                    for dx in range(-2, 3):
                        if dx * dx + dy * dy <= 5:
                            c.set(x + dx, y + dy, INK)

    # Gradient letter fill + crisp white top rim highlight
    for y in range(H):
        for x in range(W):
            if mask[y][x]:
                t = rel_y[y][x]
                if t < 0.20:
                    col = lerp_col((255, 255, 255), t_top, t / 0.20)
                else:
                    col = lerp_col(t_top, t_bot, (t - 0.20) / 0.80)
                c.set(x, y, col)
    return c


def build_word_pops():
    out_dir = ASSETS / "textures" / "fx"
    out_dir.mkdir(parents=True, exist_ok=True)
    for name, label, c_out, c_in, t_top, t_bot, seed in WORDS:
        img = make_word_pop(label, c_out, c_in, t_top, t_bot, seed)
        img.save(out_dir / f"{name}.png")
    print(f"Generated {len(WORDS)} comic word-pop PNGs in textures/fx/")


def build_wheel_blur():
    W, H = 128, 128
    cx, cy = W * 0.5, H * 0.5
    RED = (232, 42, 48)
    GOLD = (255, 214, 52)
    CREAM = (255, 248, 224)
    BLUE = (72, 168, 255)
    for idx, rot_off in enumerate((0.0, 0.92)):
        c = Canvas(W, H)
        for y in range(H):
            for x in range(W):
                dx = (x + 0.5 - cx) / 56.0
                dy = (y + 0.5 - cy) / 52.0
                r = math.hypot(dx, dy)
                if 0.14 < r < 1.04:
                    ang = math.atan2(dy, dx) + rot_off
                    swirl = math.sin(ang * 4.0 + r * 9.5)
                    swirl2 = math.sin(ang * 6.0 - r * 6.0)
                    rim = max(0.0, 1.0 - abs(r - 0.78) * 3.0)
                    shoe = max(0.0, math.sin(ang * 2.0 + r * 2.8) - 0.10)
                    # Outer crisp black comic ink swirl arcs
                    if r > 0.87 and swirl > 0.05:
                        a = int(235 * max(0.0, min(1.0, (1.04 - r) / 0.17)))
                        c.set(x, y, (20, 18, 24, a))
                    elif 0.50 < r < 0.93 and shoe > 0.30:
                        col = lerp_col(RED, GOLD if swirl2 > 0.35 else CREAM, max(0.0, swirl2 * 0.55))
                        a = int(min(242, (rim * 165 + 115) * min(1.0, shoe * 1.4)))
                        c.set(x, y, (col[0], col[1], col[2], a))
                    elif 0.34 < r < 0.68 and swirl2 > 0.52:
                        col = lerp_col(BLUE, CREAM, 0.35)
                        c.set(x, y, (col[0], col[1], col[2], 175))
                    elif swirl > -0.25:
                        a = int(min(228, rim * 195 + (swirl + 0.25) * 95))
                        col = lerp_col(CREAM, (255, 255, 255), max(0.0, swirl))
                        c.set(x, y, (col[0], col[1], col[2], a))
                    # Thin dark inner speed ring line
                    if 0.66 < r < 0.70 and swirl > 0.55:
                        c.set(x, y, (20, 18, 24, 150))
        c.save(ASSETS / "textures" / "entity" / f"wheel_blur_{idx}.png")
    print("Upgraded 128x128 wheel_blur_0.png and wheel_blur_1.png")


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


def synth_phase(dur, freq_env_fn):
    n = int(SR * dur)
    ph = 0.0
    ph2 = 0.0
    out = []
    for i in range(n):
        t = i / SR
        u = i / max(1, n - 1)
        f1, f2, sample_fn = freq_env_fn(t, u)
        ph += 2.0 * math.pi * f1 / SR
        ph2 += 2.0 * math.pi * f2 / SR
        out.append(sample_fn(ph, ph2, t, u))
    return out


def build_sounds():
    rng = random.Random(2026)

    # 1. wall_splat: punchy wet slap + rubbery downward squelch + suction wobble
    def wall_splat_fn(t, u):
        f1 = 220.0 * math.exp(-t * 14.0) + 68.0 + 34.0 * math.sin(t * 48.0) * (1.0 - u)
        f2 = 520.0 * math.exp(-t * 9.0) + 135.0
        def s(p1, p2, t, u):
            slap = (rng.uniform(-1, 1)) * math.exp(-t * 46.0) * 0.85
            thud = math.sin(p1) * math.exp(-t * 7.5) * 0.72
            squelch = math.sin(p2 + 1.8 * math.sin(p1)) * math.sin(min(1.0, t * 28.0) * math.pi / 2) * ((1.0 - u) ** 1.6) * 0.42
            return (slap + thud + squelch) * 0.92
        return f1, f2, s
    write_ogg("wall_splat", synth_phase(0.42, wall_splat_fn))

    # 2. skid_screech: classic Roadrunner downward-chirping rubber tire screech
    def skid_fn(t, u):
        f1 = 1580.0 - 760.0 * (u ** 0.75) + 115.0 * math.sin(t * 78.0)
        f2 = f1 * 1.498
        def s(p1, p2, t, u):
            env = math.sin(min(1.0, t * 55.0) * math.pi / 2) * ((1.0 - u) ** 0.9)
            grit = rng.uniform(-1, 1) * 0.14
            tone = math.tanh((math.sin(p1) * 0.65 + math.sin(p2) * 0.35) * 2.2) * 0.58
            return env * (tone + grit)
        return f1, f2, s
    write_ogg("skid_screech", synth_phase(0.36, skid_fn))

    # 3. pinwheel_whoosh: fast fluttering cartoon boomerang/pinwheel spin
    def pinwheel_fn(t, u):
        f1 = 310.0 + 190.0 * math.sin(t * 44.0)
        f2 = 690.0 + 260.0 * math.sin(t * 44.0 + 0.8)
        def s(p1, p2, t, u):
            env = math.sin(min(1.0, t * 30.0) * math.pi / 2) * ((1.0 - u) ** 1.1)
            flutter = 0.55 + 0.45 * math.sin(t * 44.0)
            air = rng.uniform(-1, 1) * 0.22 * flutter
            return env * (math.sin(p1) * 0.42 + math.sin(p2) * 0.20 + air) * flutter
        return f1, f2, s
    write_ogg("pinwheel_whoosh", synth_phase(0.55, pinwheel_fn))

    # 4. air_stomp: crisp upward coil zip (0..0.11s) then roaring descending dive whistle
    def stomp_fn(t, u):
        if t < 0.11:
            f1 = 420.0 + (t / 0.11) * 980.0
        else:
            dt = (t - 0.11) / 0.41
            f1 = 1400.0 * math.exp(-dt * 2.15) + 140.0
        f2 = f1 * 2.0
        def s(p1, p2, t, u):
            env = math.sin(min(1.0, t * 60.0) * math.pi / 2) * (1.0 - u * 0.55)
            return env * (math.sin(p1) * 0.62 + math.sin(p2) * 0.18 + rng.uniform(-1, 1) * 0.10)
        return f1, f2, s
    write_ogg("air_stomp", synth_phase(0.52, stomp_fn))

    # 5. Punchier v2 boing (true phase-accumulated elastic jaw-harp spring!)
    def boing_v2(t, u):
        f1 = 135.0 + 360.0 * (1.0 - math.exp(-t * 11.0)) + 105.0 * math.sin(t * 62.0) * ((1.0 - u) ** 0.8)
        f2 = f1 * 2.02
        def s(p1, p2, t, u):
            env = math.sin(min(1.0, t * 90.0) * math.pi / 2) * ((1.0 - u) ** 1.15)
            twang = math.sin(p1 + 0.9 * math.sin(p2)) * 0.72 + math.sin(p2) * 0.28
            return math.tanh(env * twang * 1.45) * 0.92
        return f1, f2, s
    write_ogg("boing", synth_phase(0.56, boing_v2))

    # 6. Punchier v2 mallet_bonk (hollow wooden coconut + deep timpani punch + bright comic ding!)
    def bonk_v2(t, u):
        f1 = 360.0 * math.exp(-t * 18.0) + 105.0
        f2 = 1120.0 * math.exp(-t * 5.0) + 740.0
        def s(p1, p2, t, u):
            crack = rng.uniform(-1, 1) * math.exp(-t * 65.0) * 0.70
            wood = math.sin(p1) * math.exp(-t * 8.5) * 0.85
            bell = math.sin(p2) * math.exp(-t * 9.0) * 0.34
            return math.tanh((crack + wood + bell) * 1.35) * 0.95
        return f1, f2, s
    write_ogg("mallet_bonk", synth_phase(0.45, bonk_v2))

    print("Generated 4 new v2 OGG sounds + upgraded boing.ogg & mallet_bonk.ogg")


def update_json():
    new_sounds = ["wall_splat", "skid_screech", "pinwheel_whoosh", "air_stomp"]
    sp = ASSETS / "sounds.json"
    sounds = json.loads(sp.read_text(encoding="utf-8"))
    for s in new_sounds:
        sounds[s] = {
            "subtitle": f"subtitles.toonphysics.{s}",
            "sounds": [f"toonphysics:{s}"],
        }
    sp.write_text(json.dumps(sounds, indent=2) + "\n", encoding="utf-8")

    lp = ASSETS / "lang" / "en_us.json"
    lang = json.loads(lp.read_text(encoding="utf-8"))
    for s in new_sounds:
        lang[f"subtitles.toonphysics.{s}"] = s.replace("_", " ").title()
    lang["key.toonphysics.mallet"] = "Pull / Stow Giant Mallet"
    lang["key.toonphysics.stretch_hang"] = "Super Boing / Meteor Air-Stomp"
    lang["key.toonphysics.studio_gui"] = "Open Toon Studio (Quick Presets)"
    lang["item.toonphysics.giant_mallet"] = "Hammerspace Giant Mallet"
    lp.write_text(json.dumps(lang, indent=2) + "\n", encoding="utf-8")

    # Sync giant_mallet.json & sounds list inside generate_assets.py so re-running stays consistent
    ga_p = ROOT / "tools" / "generate_assets.py"
    ga = ga_p.read_text(encoding="utf-8")
    if '"wall_splat"' not in ga:
        ga = ga.replace(
            '"tunnel_whoosh", "anvil_clang", "bomb_pow", "gui_click",',
            '"tunnel_whoosh", "anvil_clang", "bomb_pow", "gui_click",\n        "wall_splat", "skid_screech", "pinwheel_whoosh", "air_stomp",',
            1,
        )
        ga_p.write_text(ga, encoding="utf-8")

    # Extend validate_assets.py to verify all 9 textures/fx/*.png
    va_p = ROOT / "tools" / "validate_assets.py"
    va = va_p.read_text(encoding="utf-8")
    if 'textures/fx' not in va:
        snippet = """for fx_name in ("bonk", "pow", "wham", "boing", "splat", "zip", "clang", "boom", "yikes"):
    fx_img = ASSETS / "textures" / "fx" / f"{fx_name}.png"
    if not fx_img.exists():
        errors.append(f"Missing comic word-pop texture/fx: {fx_img.relative_to(ROOT)}")

if not (RES / "toonphysics_logo.png").exists():"""
        va = va.replace('if not (RES / "toonphysics_logo.png").exists():', snippet, 1)
        va_p.write_text(va, encoding="utf-8")

    print("Updated sounds.json, lang/en_us.json, generate_assets.py, and validate_assets.py")


if __name__ == "__main__":
    build_word_pops()
    build_wheel_blur()
    build_sounds()
    update_json()
