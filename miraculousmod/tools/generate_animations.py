#!/usr/bin/env python3
"""Generates 80 completely distinct, show-accurate, smoothly baked PlayerAnimator 1.0.1+
keyframe JSON animations for all 8 Miraculouses.
Every animation uses dense tick-baked nonlinear easing (anticipation -> impact -> overshoot -> settle)
stored as universal [x, y, z] arrays so PlayerAnimator 1.0.2-rc1+1.20 parses every curve cleanly."""

import hashlib, json, math
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src" / "main" / "resources" / "assets" / "miraculousmod" / "player_animation"
OUT.mkdir(parents=True, exist_ok=True)

BONES = ("body", "torso", "head", "rightArm", "leftArm", "rightLeg", "leftLeg")

def ease_fn(name, t):
    t = max(0.0, min(1.0, t))
    if name == "linear": return t
    if name == "in": return t * t * t
    if name == "out": return 1.0 - (1.0 - t) ** 3
    if name == "inout": return 0.5 * (1.0 - math.cos(math.pi * t))
    if name == "snap": return 1.0 - (1.0 - t) ** 4
    if name == "back":
        c1 = 1.70158
        c3 = c1 + 1.0
        return 1.0 + c3 * (t - 1.0) ** 3 + c1 * (t - 1.0) ** 2
    return 0.5 * (1.0 - math.cos(math.pi * t))

def lerp3(a, b, t):
    return [round(a[i] + (b[i] - a[i]) * t, 2) for i in range(3)]

def bake(name, length, loop, tracks, step=0.05):
    """tracks: dict[bone] -> dict['rot'|'pos'] -> list of (time, [x,y,z], ease_to_here)."""
    bones_out = {}
    times = []
    cur = 0.0
    while cur < length - 1e-6:
        times.append(round(cur, 3))
        cur += step
    times.append(round(length, 3))

    for bone, channels in tracks.items():
        if bone not in BONES:
            raise ValueError(f"Invalid bone {bone} in {name}")
        bobj = {}
        for ch_key, out_key in (("rot", "rotation"), ("pos", "position")):
            if ch_key not in channels:
                continue
            pts = sorted(channels[ch_key], key=lambda p: p[0])
            kf = {}
            for t in times:
                if t <= pts[0][0]:
                    val = list(pts[0][1])
                elif t >= pts[-1][0]:
                    val = list(pts[-1][1])
                else:
                    val = list(pts[0][1])
                    for i in range(len(pts) - 1):
                        t0, v0, _ = pts[i]
                        t1, v1, e = pts[i + 1]
                        if t0 <= t <= t1:
                            u = (t - t0) / max(1e-5, t1 - t0)
                            val = lerp3(v0, v1, ease_fn(e, u))
                            break
                kf[f"{t:.2f}"] = val
            bobj[out_key] = kf
        if bobj:
            bones_out[bone] = bobj

    data = {
        "format_version": "1.8.0",
        "animations": {
            name: {
                "loop": loop,
                "animation_length": round(length, 3),
                "bones": bones_out
            }
        }
    }
    return data

def pose_seq(length, poses, step=0.05):
    """poses: list of (t, ease, dict[bone -> rot or (rot, pos)])."""
    tracks = {b: {"rot": [], "pos": []} for b in BONES}
    has_pos = {b: False for b in BONES}
    for t, e, p in poses:
        for b in BONES:
            if b in p:
                v = p[b]
                if isinstance(v, tuple):
                    tracks[b]["rot"].append((t, v[0], e))
                    tracks[b]["pos"].append((t, v[1], e))
                    has_pos[b] = True
                else:
                    tracks[b]["rot"].append((t, v, e))
            else:
                tracks[b]["rot"].append((t, [0, 0, 0], e))
    clean = {}
    for b in BONES:
        d = {}
        if any(any(abs(c) > 0.01 for c in pt[1]) for pt in tracks[b]["rot"]):
            d["rot"] = tracks[b]["rot"]
        if has_pos[b]:
            d["pos"] = tracks[b]["pos"]
        if d:
            clean[b] = d
    return clean

def make_all():
    anims = {}

    def add(name, length, loop, poses, step=0.05):
        anims[name] = bake(name, length, loop, pose_seq(length, poses, step), step=step)

    # =========================================================================
    # 1. LADYBUG — Acrobatic ribbon-swinger, crisp earring tap, mask wipe, yo-yo whips
    # =========================================================================
    add("transform_ladybug", 3.2, False, [
        (0.0, "linear", {}),
        # Touch right earring
        (0.4, "inout", {"head": [6, -16, -10], "rightArm": [-118, -32, -18], "leftArm": [14, 0, -28], "torso": [0, -10, -4]}),
        (0.75, "inout", {"head": [4, -18, -12], "rightArm": [-124, -36, -16], "leftArm": [18, 0, -34], "torso": [0, -14, -5]}),
        # Graceful rising spin (suit reveal)
        (1.35, "in", {"body": ([8, 180, 0], [0, 2.5, 0]), "rightArm": [-20, 0, 78], "leftArm": [-20, 0, -78], "rightLeg": [-28, 0, 12], "leftLeg": [18, 0, -12]}),
        (1.9, "out", {"body": ([0, 360, 0], [0, 0, 0]), "rightArm": [-105, 42, -12], "leftArm": [-105, -42, 12], "head": [-8, 0, 0]}),
        # Iconic twin-hand mask wipe across eyes
        (2.35, "snap", {"body": [0, 360, 0], "rightArm": [-100, -58, 36], "leftArm": [-100, 58, -36], "head": [-4, 0, 0], "torso": [-8, 0, 0]}),
        # Heroic hip-pop & raised yo-yo salute
        (2.75, "back", {"body": [0, 345, -4], "torso": [-6, 18, 5], "head": [4, -14, 6], "rightArm": [-142, 10, 28], "leftArm": [24, 34, -42], "rightLeg": [-14, -12, 8], "leftLeg": [12, 10, -6]}),
        (3.2, "inout", {"body": [0, 360, 0]}),
    ], step=0.1)

    add("combo_ladybug_1", 0.45, False, [
        (0.0, "linear", {}),
        (0.12, "in", {"torso": [4, 42, 0], "rightArm": [-58, -52, 48], "leftArm": [-22, 18, -28], "rightLeg": [14, 0, 6]}),
        (0.24, "snap", {"torso": [12, -56, -6], "rightArm": [-78, 56, -18], "leftArm": [28, -20, -42], "rightLeg": [-24, 0, 8], "leftLeg": [18, 0, -8]}),
        (0.45, "out", {}),
    ])
    add("combo_ladybug_2", 0.45, False, [
        (0.0, "linear", {}),
        (0.12, "in", {"body": ([18, -24, 0], [0, -1.8, 0]), "rightArm": [36, 28, 32], "leftArm": [-34, -12, -38]}),
        (0.25, "snap", {"body": ([-18, 38, 6], [0, 2.0, 0]), "rightArm": [-152, -28, 18], "leftArm": [26, 20, -52], "rightLeg": [-38, 0, 10]}),
        (0.45, "out", {}),
    ])
    add("combo_ladybug_3", 0.55, False, [
        (0.0, "linear", {}),
        (0.12, "in", {"body": [10, -40, 0], "rightArm": [-80, 0, 82], "leftArm": [-80, 0, -82]}),
        (0.32, "snap", {"body": [14, 320, 4], "rightArm": [-85, 0, 88], "leftArm": [-85, 0, -88], "rightLeg": [-22, 0, 14], "leftLeg": [22, 0, -14]}),
        (0.55, "out", {"body": [0, 360, 0]}),
    ])
    add("combo_ladybug_4", 0.65, False, [
        (0.0, "linear", {}),
        (0.20, "out", {"body": ([-26, 0, 0], [0, 4.5, 0]), "rightArm": [-168, 12, 16], "leftArm": [-145, -12, -20], "rightLeg": [-42, 0, 10], "leftLeg": [32, 0, -10]}),
        (0.38, "snap", {"body": ([44, 0, 0], [0, -2.5, 0]), "torso": [22, 0, 0], "rightArm": [-24, 24, -12], "leftArm": [36, -18, -46], "rightLeg": [-30, 0, 12], "leftLeg": [28, 0, -12]}),
        (0.65, "inout", {}),
    ])
    add("ability_ladybug_r", 0.55, False, [
        (0.0, "linear", {}),
        (0.14, "snap", {"body": [-16, -24, 0], "rightArm": [-138, 8, 14], "leftArm": [24, 0, -48], "rightLeg": [-34, 0, 8], "leftLeg": [28, 0, -8]}),
        (0.40, "inout", {"body": [28, 0, 0], "rightArm": [-148, 0, 6], "leftArm": [42, 0, -32], "rightLeg": [-48, 0, 6], "leftLeg": [34, 0, -6]}),
        (0.55, "out", {}),
    ])
    add("ability_ladybug_z", 0.6, False, [
        (0.0, "linear", {}),
        (0.18, "snap", {"body": ([8, 22, 0], [0, -1.0, 0]), "rightArm": [-88, -10, 12], "leftArm": [-64, 38, -20], "rightLeg": [-18, 0, 10], "leftLeg": [20, 0, -10]}),
        (0.45, "linear", {"body": ([8, 22, 0], [0, -1.0, 0]), "rightArm": [-92, -10, 26], "leftArm": [-64, 38, -20]}),
        (0.6, "out", {}),
    ])
    add("ability_ladybug_g", 1.1, False, [
        (0.0, "linear", {}),
        (0.25, "out", {"body": ([-12, 0, 0], [0, 3.0, 0]), "rightArm": [-172, 0, 10], "leftArm": [-132, 0, -45], "head": [-24, 0, 0]}),
        (0.55, "inout", {"body": ([-8, 360, 0], [0, 4.0, 0]), "rightArm": [-115, 0, 68], "leftArm": [-115, 0, -68], "head": [-18, 0, 0]}),
        (0.85, "back", {"body": ([6, 360, 0], [0, 0, 0]), "rightArm": [-130, 20, 22], "leftArm": [-130, -20, -22]}),
        (1.1, "out", {"body": [0, 360, 0]}),
    ])
    add("run_ladybug", 0.5, True, [
        (0.0, "linear", {"body": ([22, 4, 2], [0, -0.6, 0]), "rightArm": [38, 0, 18], "leftArm": [-42, 0, -18], "rightLeg": [-46, 0, 4], "leftLeg": [44, 0, -4]}),
        (0.25, "inout", {"body": ([22, -4, -2], [0, 0.8, 0]), "rightArm": [-42, 0, 18], "leftArm": [38, 0, -18], "rightLeg": [44, 0, 4], "leftLeg": [-46, 0, -4]}),
        (0.5, "inout", {"body": ([22, 4, 2], [0, -0.6, 0]), "rightArm": [38, 0, 18], "leftArm": [-42, 0, -18], "rightLeg": [-46, 0, 4], "leftLeg": [44, 0, -4]}),
    ])
    add("air_ladybug", 0.6, True, [
        (0.0, "linear", {"body": [30, 0, 4], "rightArm": [-136, 0, 22], "leftArm": [32, 0, -42], "rightLeg": [-52, 0, 8], "leftLeg": [38, 0, -6]}),
        (0.3, "inout", {"body": [34, 0, -4], "rightArm": [-144, 0, 18], "leftArm": [40, 0, -48], "rightLeg": [-44, 0, 10], "leftLeg": [46, 0, -8]}),
        (0.6, "inout", {"body": [30, 0, 4], "rightArm": [-136, 0, 22], "leftArm": [32, 0, -42], "rightLeg": [-52, 0, 8], "leftLeg": [38, 0, -6]}),
    ])

    # =========================================================================
    # 2. CAT NOIR — Feral prowler, ring flick, claws across face, crouch-pounce, baton vaults
    # =========================================================================
    add("transform_cat", 3.2, False, [
        (0.0, "linear", {}),
        # Raise right fist showing Cat Ring
        (0.45, "snap", {"torso": [6, -24, 0], "rightArm": [-108, 16, 12], "leftArm": [22, 0, -24], "head": [8, 16, -6]}),
        # Slick crossed-arm claw swipe across face
        (1.0, "in", {"rightArm": [-92, 54, -22], "leftArm": [-92, -54, 22], "torso": [12, 0, 0], "head": [12, 0, 0]}),
        (1.45, "snap", {"body": ([16, -180, 0], [0, -1.5, 0]), "rightArm": [-68, -62, 68], "leftArm": [-68, 62, -68]}),
        # Low crouching panther landing spin
        (2.05, "out", {"body": ([34, -360, 0], [0, -3.5, 0]), "rightArm": [-32, 0, 52], "leftArm": [-32, 0, -52], "rightLeg": [-48, 0, 18], "leftLeg": [-28, 0, -18], "head": [-22, 0, 0]}),
        # Back-arched feral grin two-finger swipe
        (2.65, "back", {"body": ([14, -342, 4], [0, -1.2, 0]), "torso": [10, -24, 0], "rightArm": [-122, -18, 34], "leftArm": [-48, 32, -26], "head": [-10, 18, 8]}),
        (3.2, "inout", {"body": [0, -360, 0]}),
    ], step=0.1)

    add("combo_cat_1", 0.38, False, [
        (0.0, "linear", {}),
        (0.10, "in", {"torso": [16, -38, 0], "rightArm": [-42, 52, -32], "leftArm": [-18, -20, -34]}),
        (0.20, "snap", {"torso": [18, 52, 8], "rightArm": [-98, -64, 48], "leftArm": [34, 0, -48], "rightLeg": [-28, 0, 10]}),
        (0.38, "out", {}),
    ])
    add("combo_cat_2", 0.44, False, [
        (0.0, "linear", {}),
        (0.11, "in", {"body": ([18, 0, 0], [0, -1.2, 0]), "rightArm": [-115, 58, -16], "leftArm": [-115, -58, 16]}),
        (0.24, "snap", {"body": ([26, 0, 0], [0, -0.5, 0]), "rightArm": [-28, -58, 72], "leftArm": [-28, 58, -72], "rightLeg": [-32, 0, 14], "leftLeg": [24, 0, -14]}),
        (0.44, "out", {}),
    ])
    add("combo_cat_3", 0.52, False, [
        (0.0, "linear", {}),
        (0.12, "in", {"body": ([48, -30, 18], [0, 1.5, 0]), "rightArm": [-120, 0, 40], "rightLeg": [-78, 0, 42]}),
        (0.30, "snap", {"body": ([52, 330, -16], [0, 2.2, 0]), "rightLeg": [-86, 0, 62], "leftLeg": [18, 0, -18], "leftArm": [30, 0, -68]}),
        (0.52, "out", {"body": [0, 360, 0]}),
    ])
    add("combo_cat_4", 0.62, False, [
        (0.0, "linear", {}),
        (0.18, "out", {"body": ([38, 0, 0], [0, 5.2, 0]), "rightArm": [-158, -18, 42], "leftArm": [-158, 18, -42], "rightLeg": [-58, 0, 12], "leftLeg": [46, 0, -12]}),
        (0.36, "snap", {"body": ([58, 0, 0], [0, -3.6, 0]), "rightArm": [-12, 28, -18], "leftArm": [-12, -28, 18], "rightLeg": [-44, 0, 18], "leftLeg": [36, 0, -18]}),
        (0.62, "inout", {}),
    ])
    add("ability_cat_r", 0.65, False, [
        (0.0, "linear", {}),
        (0.14, "snap", {"body": ([28, 0, 0], [0, -2.0, 0]), "rightArm": [-45, 22, -10], "leftArm": [-45, -22, 10]}),
        (0.36, "out", {"body": ([-180, 0, 0], [0, 6.0, 0]), "rightArm": [-150, 0, 16], "leftArm": [-150, 0, -16], "rightLeg": [-32, 0, 8], "leftLeg": [32, 0, -8]}),
        (0.65, "inout", {"body": ([-360, 0, 0], [0, 0, 0])}),
    ])
    add("ability_cat_z", 0.58, False, [
        (0.0, "linear", {}),
        (0.28, "snap", {"body": ([32, 360, 0], [0, 0.5, 0]), "rightArm": [-92, 0, 74], "leftArm": [-92, 0, -74]}),
        (0.58, "out", {"body": [0, 720, 0]}),
    ])
    add("ability_cat_g", 1.05, False, [
        (0.0, "linear", {}),
        (0.25, "in", {"body": ([12, -28, 0], [0, -1.2, 0]), "rightArm": [-154, 18, 28], "leftArm": [28, 0, -44], "head": [-18, 22, 0]}),
        (0.65, "inout", {"body": ([18, -32, -6], [0, -1.8, 0]), "rightArm": [-116, 4, 22], "leftArm": [32, 20, -48], "head": [-8, 26, -8]}),
        (1.05, "out", {}),
    ])
    add("run_cat", 0.42, True, [
        (0.0, "linear", {"body": ([36, 8, 0], [0, -1.6, 0]), "head": [-24, 0, 0], "rightArm": [54, 0, 26], "leftArm": [-48, 0, -26], "rightLeg": [-56, 0, 8], "leftLeg": [54, 0, -8]}),
        (0.21, "inout", {"body": ([32, -8, 0], [0, 0.4, 0]), "head": [-20, 0, 0], "rightArm": [-48, 0, 26], "leftArm": [54, 0, -26], "rightLeg": [54, 0, 8], "leftLeg": [-56, 0, -8]}),
        (0.42, "inout", {"body": ([36, 8, 0], [0, -1.6, 0]), "head": [-24, 0, 0], "rightArm": [54, 0, 26], "leftArm": [-48, 0, -26], "rightLeg": [-56, 0, 8], "leftLeg": [54, 0, -8]}),
    ])
    add("air_cat", 0.55, True, [
        (0.0, "linear", {"body": [44, 0, 0], "head": [-28, 0, 0], "rightArm": [-44, 0, 48], "leftArm": [-44, 0, -48], "rightLeg": [-64, 0, 16], "leftLeg": [-38, 0, -16]}),
        (0.27, "inout", {"body": [48, 0, 0], "head": [-32, 0, 0], "rightArm": [-36, 0, 56], "leftArm": [-36, 0, -56], "rightLeg": [-56, 0, 20], "leftLeg": [-46, 0, -20]}),
        (0.55, "inout", {"body": [44, 0, 0], "head": [-28, 0, 0], "rightArm": [-44, 0, 48], "leftArm": [-44, 0, -48], "rightLeg": [-64, 0, 16], "leftLeg": [-38, 0, -16]}),
    ])

    # =========================================================================
    # 3. RENA ROUGE (FOX) — Playful acrobat, flute play, agile corkscrew flips, crouch-pounce
    # =========================================================================
    add("transform_fox", 3.2, False, [
        (0.0, "linear", {}),
        # Grasp fox pendant at chest
        (0.45, "inout", {"rightArm": [-74, 42, -16], "leftArm": [-74, -42, 16], "head": [12, 0, -6]}),
        # Playful agile leap-twirl
        (1.15, "out", {"body": ([12, 360, 12], [0, 4.8, 0]), "rightArm": [-132, 0, 56], "leftArm": [28, 0, -62], "rightLeg": [-48, 0, 14], "leftLeg": [38, 0, -14]}),
        # Land playing transverse flute sideways!
        (1.85, "inout", {"body": ([6, 340, 0], [0, 0, 0]), "head": [4, 24, 10], "rightArm": [-96, -24, 42], "leftArm": [-92, 48, -18]}),
        (2.45, "snap", {"body": ([22, 360, 0], [0, -2.4, 0]), "rightArm": [-110, 38, 22], "leftArm": [36, 0, -48], "head": [-14, -14, 10]}),
        (3.2, "inout", {"body": [0, 360, 0]}),
    ], step=0.1)

    add("combo_fox_1", 0.4, False, [
        (0.0, "linear", {}),
        (0.11, "in", {"torso": [8, 32, 0], "rightArm": [-34, 18, 22], "leftArm": [-68, -28, -18]}),
        (0.22, "snap", {"torso": [14, -44, 0], "rightArm": [-92, -6, 6], "leftArm": [28, 0, -44], "rightLeg": [-26, 0, 8]}),
        (0.4, "out", {}),
    ])
    add("combo_fox_2", 0.44, False, [
        (0.0, "linear", {}),
        (0.12, "in", {"body": ([10, 45, -14], [0, 0, 0]), "rightArm": [-84, -40, 52]}),
        (0.26, "snap", {"body": ([14, -135, 14], [0, 0.8, 0]), "rightArm": [-72, 46, -24], "leftArm": [-58, -32, -52]}),
        (0.44, "out", {"body": [0, 0, 0]}),
    ])
    add("combo_fox_3", 0.56, False, [
        (0.0, "linear", {}),
        (0.14, "snap", {"torso": [6, -32, 0], "rightArm": [-96, 22, 14], "leftArm": [-84, -22, -14]}),
        (0.28, "snap", {"torso": [6, 36, 0], "rightArm": [-84, -28, 24], "leftArm": [-98, 28, -24]}),
        (0.42, "snap", {"torso": [10, -42, 0], "rightArm": [-106, 32, 8], "leftArm": [-72, -32, -34]}),
        (0.56, "out", {}),
    ])
    add("combo_fox_4", 0.62, False, [
        (0.0, "linear", {}),
        (0.20, "out", {"body": ([-150, 0, 0], [0, 5.5, 0]), "rightLeg": [-62, 0, 12], "leftLeg": [-62, 0, -12], "rightArm": [-120, 0, 48], "leftArm": [-120, 0, -48]}),
        (0.42, "snap", {"body": ([-360, 0, 0], [0, 0, 0]), "rightArm": [-92, 0, 32], "leftArm": [-92, 0, -32]}),
        (0.62, "inout", {"body": [-360, 0, 0]}),
    ])
    add("ability_fox_r", 0.5, False, [
        (0.0, "linear", {}),
        (0.22, "snap", {"body": ([52, 0, 180], [0, 1.5, 0]), "rightArm": [48, 0, 22], "leftArm": [48, 0, -22]}),
        (0.5, "out", {"body": ([0, 0, 360], [0, 0, 0])}),
    ])
    add("ability_fox_z", 0.8, False, [
        (0.0, "linear", {}),
        (0.20, "inout", {"head": [4, 28, 12], "rightArm": [-98, -28, 46], "leftArm": [-94, 52, -16], "torso": [0, 16, 4]}),
        (0.60, "inout", {"head": [-2, 34, -8], "rightArm": [-104, -32, 42], "leftArm": [-98, 56, -12], "torso": [0, -12, -4]}),
        (0.8, "out", {}),
    ])
    add("ability_fox_g", 1.15, False, [
        (0.0, "linear", {}),
        (0.25, "inout", {"body": ([-6, 0, 0], [0, 2.0, 0]), "head": [-14, 24, 8], "rightArm": [-108, -22, 44], "leftArm": [-104, 48, -14]}),
        (0.65, "out", {"body": ([-10, 360, 0], [0, 4.5, 0]), "rightArm": [-138, 0, 62], "leftArm": [-138, 0, -62]}),
        (0.92, "back", {"body": ([12, 360, 0], [0, 0, 0]), "rightArm": [-86, -18, 22], "leftArm": [24, 0, -48]}),
        (1.15, "out", {"body": [0, 360, 0]}),
    ])
    add("run_fox", 0.44, True, [
        (0.0, "linear", {"body": ([28, 6, 4], [0, -0.5, 0]), "rightArm": [58, 0, 34], "leftArm": [46, 0, -34], "rightLeg": [-52, 0, 6], "leftLeg": [48, 0, -6]}),
        (0.22, "inout", {"body": ([24, -6, -4], [0, 1.4, 0]), "rightArm": [46, 0, 34], "leftArm": [58, 0, -34], "rightLeg": [48, 0, 6], "leftLeg": [-52, 0, -6]}),
        (0.44, "inout", {"body": ([28, 6, 4], [0, -0.5, 0]), "rightArm": [58, 0, 34], "leftArm": [46, 0, -34], "rightLeg": [-52, 0, 6], "leftLeg": [48, 0, -6]}),
    ])
    add("air_fox", 0.6, True, [
        (0.0, "linear", {"body": [14, 0, 0], "rightArm": [-18, 0, 68], "leftArm": [-18, 0, -68], "rightLeg": [-28, 0, 12], "leftLeg": [34, 0, -12]}),
        (0.3, "inout", {"body": [18, 0, 0], "rightArm": [-10, 0, 78], "leftArm": [-10, 0, -78], "rightLeg": [-34, 0, 14], "leftLeg": [28, 0, -14]}),
        (0.6, "inout", {"body": [14, 0, 0], "rightArm": [-18, 0, 68], "leftArm": [-18, 0, -68], "rightLeg": [-28, 0, 12], "leftLeg": [34, 0, -12]}),
    ])

    # =========================================================================
    # 4. CARAPACE (TURTLE) — Heavy grounded vanguard, wrist tap, fist-palm slam, shield stance
    # =========================================================================
    add("transform_turtle", 3.2, False, [
        (0.0, "linear", {}),
        # Wrist-tap bracelet
        (0.45, "snap", {"rightArm": [-82, 48, -12], "leftArm": [-82, -48, 12], "torso": [8, 0, 0]}),
        # Punch fist into palm & stomp down
        (1.05, "snap", {"body": ([12, 0, 0], [0, -1.8, 0]), "rightArm": [-64, 52, 0], "leftArm": [-64, -52, 0], "rightLeg": [-26, 0, 16], "leftLeg": [-26, 0, -16]}),
        # Spinning tucked shell-crouch
        (1.85, "in", {"body": ([28, 360, 0], [0, -2.5, 0]), "rightArm": [-48, 42, -24], "leftArm": [-48, -42, 24]}),
        # Heavy double-fist guard pose + shield pop
        (2.55, "back", {"body": ([14, 342, 0], [0, -1.5, 0]), "rightArm": [-96, -24, 18], "leftArm": [-112, 24, -22], "rightLeg": [-22, 0, 18], "leftLeg": [20, 0, -18]}),
        (3.2, "inout", {"body": [0, 360, 0]}),
    ], step=0.1)

    add("combo_turtle_1", 0.5, False, [
        (0.0, "linear", {}),
        (0.14, "in", {"body": ([10, 28, 0], [0, -1.2, 0]), "rightArm": [-72, -18, 42], "leftArm": [-42, 24, -22]}),
        (0.28, "snap", {"body": ([22, -32, 0], [0, -0.8, 0]), "rightArm": [-92, 34, -18], "leftArm": [22, 0, -42], "rightLeg": [-32, 0, 14]}),
        (0.5, "out", {}),
    ])
    add("combo_turtle_2", 0.55, False, [
        (0.0, "linear", {}),
        (0.16, "in", {"torso": [12, -52, 0], "rightArm": [-84, 58, -12]}),
        (0.32, "snap", {"torso": [16, 62, 6], "rightArm": [-88, -68, 52], "leftArm": [-34, 18, -42]}),
        (0.55, "out", {}),
    ])
    add("combo_turtle_3", 0.58, False, [
        (0.0, "linear", {}),
        (0.14, "in", {"body": ([38, -28, 12], [0, -2.4, 0]), "rightArm": [-88, 42, -22], "leftArm": [-64, -22, -28]}),
        (0.36, "snap", {"body": ([46, 22, -10], [0, -1.6, 0]), "rightArm": [-88, 48, -14], "rightLeg": [-42, 0, 14], "leftLeg": [38, 0, -14]}),
        (0.58, "out", {}),
    ])
    add("combo_turtle_4", 0.72, False, [
        (0.0, "linear", {}),
        (0.24, "out", {"body": ([-20, 0, 0], [0, 4.2, 0]), "rightArm": [-168, 18, 12], "leftArm": [-168, -18, -12], "rightLeg": [-38, 0, 14], "leftLeg": [-38, 0, -14]}),
        (0.44, "snap", {"body": ([52, 0, 0], [0, -4.2, 0]), "rightArm": [-18, 22, -10], "leftArm": [-18, -22, 10], "rightLeg": [-48, 0, 20], "leftLeg": [32, 0, -20]}),
        (0.72, "inout", {}),
    ])
    add("ability_turtle_r", 0.55, False, [
        (0.0, "linear", {}),
        (0.14, "in", {"torso": [8, 62, 0], "rightArm": [-88, -64, 58], "leftArm": [-32, 22, -28]}),
        (0.28, "snap", {"torso": [12, -58, 0], "rightArm": [-90, 58, -16], "leftArm": [36, 0, -52]}),
        (0.55, "out", {}),
    ])
    add("ability_turtle_z", 0.7, False, [
        (0.0, "linear", {}),
        (0.18, "snap", {"body": ([18, 16, 0], [0, -2.4, 0]), "rightArm": [-88, 38, -22], "leftArm": [-88, -38, 22], "rightLeg": [-28, 0, 18], "leftLeg": [22, 0, -18]}),
        (0.55, "linear", {"body": ([18, 16, 0], [0, -2.4, 0]), "rightArm": [-88, 38, -22], "leftArm": [-88, -38, 22]}),
        (0.7, "out", {}),
    ])
    add("ability_turtle_g", 1.15, False, [
        (0.0, "linear", {}),
        (0.24, "in", {"body": ([10, 0, 0], [0, -1.5, 0]), "rightArm": [-92, 48, 0], "leftArm": [-92, -48, 0]}),
        (0.55, "snap", {"body": ([28, 0, 0], [0, -3.5, 0]), "rightArm": [-34, 12, 58], "leftArm": [-34, -12, -58], "rightLeg": [-38, 0, 22], "leftLeg": [-38, 0, -22]}),
        (0.90, "inout", {"body": ([0, 0, 0], [0, 0, 0]), "rightArm": [-115, 0, 72], "leftArm": [-115, 0, -72]}),
        (1.15, "out", {}),
    ])
    add("run_turtle", 0.54, True, [
        (0.0, "linear", {"body": ([18, 10, 2], [0, -1.2, 0]), "rightArm": [-58, 22, 18], "leftArm": [32, 0, -24], "rightLeg": [-38, 0, 10], "leftLeg": [38, 0, -10]}),
        (0.27, "inout", {"body": ([18, -10, -2], [0, -0.4, 0]), "rightArm": [-48, 18, 22], "leftArm": [-32, 0, -24], "rightLeg": [38, 0, 10], "leftLeg": [-38, 0, -10]}),
        (0.54, "inout", {"body": ([18, 10, 2], [0, -1.2, 0]), "rightArm": [-58, 22, 18], "leftArm": [32, 0, -24], "rightLeg": [-38, 0, 10], "leftLeg": [38, 0, -10]}),
    ])
    add("air_turtle", 0.6, True, [
        (0.0, "linear", {"body": [24, 0, 0], "rightArm": [-74, 34, -14], "leftArm": [-74, -34, 14], "rightLeg": [-44, 0, 16], "leftLeg": [-44, 0, -16]}),
        (0.3, "inout", {"body": [28, 0, 0], "rightArm": [-78, 38, -12], "leftArm": [-78, -38, 12], "rightLeg": [-48, 0, 18], "leftLeg": [-48, 0, -18]}),
        (0.6, "inout", {"body": [24, 0, 0], "rightArm": [-74, 34, -14], "leftArm": [-74, -34, 14], "rightLeg": [-44, 0, 16], "leftLeg": [-44, 0, -16]}),
    ])

    # =========================================================================
    # 5. QUEEN BEE — Regal pirouette, comb crown-sweep, aerial hover-strikes, Venom stinger
    # =========================================================================
    add("transform_bee", 3.2, False, [
        (0.0, "linear", {}),
        # Sweep hair-comb gracefully into crown
        (0.5, "inout", {"head": [-10, -12, 8], "rightArm": [-162, -24, 24], "leftArm": [18, 28, -38]}),
        # High balletic pirouette with hovering wings
        (1.35, "in", {"body": ([-6, 540, 0], [0, 3.8, 0]), "rightArm": [-150, 0, 18], "leftArm": [-150, 0, -18], "rightLeg": [-52, 0, 16]}),
        (2.05, "out", {"body": ([0, 720, 0], [0, 2.2, 0]), "rightArm": [-86, -42, 68], "leftArm": [-86, 42, -68]}),
        # Regal stinging-top whip pose
        (2.65, "back", {"body": ([-4, 705, 4], [0, 0, 0]), "torso": [-8, -16, 4], "rightArm": [-112, 16, 36], "leftArm": [26, 38, -44], "head": [-6, 16, -6]}),
        (3.2, "inout", {"body": [0, 720, 0]}),
    ], step=0.1)

    add("combo_bee_1", 0.42, False, [
        (0.0, "linear", {}),
        (0.10, "in", {"torso": [-4, 36, -6], "rightArm": [-128, -38, 48]}),
        (0.22, "snap", {"torso": [12, -48, 6], "rightArm": [-38, 46, -12], "leftArm": [-18, 0, -52]}),
        (0.42, "out", {}),
    ])
    add("combo_bee_2", 0.44, False, [
        (0.0, "linear", {}),
        (0.12, "in", {"torso": [6, -34, 8], "rightArm": [-28, 38, -18]}),
        (0.25, "snap", {"torso": [-8, 44, -8], "rightArm": [-146, -44, 52], "rightLeg": [-28, 0, 12]}),
        (0.44, "out", {}),
    ])
    add("combo_bee_3", 0.55, False, [
        (0.0, "linear", {}),
        (0.25, "snap", {"body": ([-10, 360, 0], [0, 3.8, 0]), "rightArm": [-90, 0, 86], "leftArm": [-120, 0, -52], "rightLeg": [-46, 0, 14]}),
        (0.55, "out", {"body": ([0, 360, 0], [0, 0, 0])}),
    ])
    add("combo_bee_4", 0.62, False, [
        (0.0, "linear", {}),
        (0.20, "out", {"body": ([28, 0, 0], [0, 5.2, 0]), "rightArm": [-174, 0, 8], "leftArm": [-42, 0, -68]}),
        (0.38, "snap", {"body": ([46, 0, 0], [0, -1.8, 0]), "rightArm": [-16, 18, -8], "leftArm": [48, 0, -62]}),
        (0.62, "inout", {}),
    ])
    add("ability_bee_r", 0.5, False, [
        (0.0, "linear", {}),
        (0.18, "snap", {"body": ([58, 0, 0], [0, 2.0, 0]), "rightArm": [-168, 0, 4], "leftArm": [56, 0, -28], "rightLeg": [22, 0, 4], "leftLeg": [38, 0, -4]}),
        (0.5, "out", {}),
    ])
    add("ability_bee_z", 0.65, False, [
        (0.0, "linear", {}),
        (0.25, "snap", {"body": ([-8, 360, 0], [0, 2.5, 0]), "rightArm": [-158, 0, 26], "leftArm": [-86, 0, -62]}),
        (0.65, "out", {"body": [0, 360, 0]}),
    ])
    add("ability_bee_g", 0.95, False, [
        (0.0, "linear", {}),
        (0.22, "in", {"torso": [4, 46, 0], "rightArm": [-134, -22, 42], "leftArm": [-52, 24, -36]}),
        (0.52, "snap", {"body": ([22, -38, 0], [0, 1.0, 0]), "rightArm": [-94, 4, 2], "leftArm": [38, 0, -58], "rightLeg": [-38, 0, 10]}),
        (0.95, "out", {}),
    ])
    add("run_bee", 0.46, True, [
        (0.0, "linear", {"body": ([24, 0, 0], [0, 1.2, 0]), "rightArm": [34, 0, 38], "leftArm": [34, 0, -38], "rightLeg": [-24, 0, 4], "leftLeg": [32, 0, -4]}),
        (0.23, "inout", {"body": ([28, 0, 0], [0, 2.0, 0]), "rightArm": [42, 0, 44], "leftArm": [42, 0, -44], "rightLeg": [-18, 0, 4], "leftLeg": [38, 0, -4]}),
        (0.46, "inout", {"body": ([24, 0, 0], [0, 1.2, 0]), "rightArm": [34, 0, 38], "leftArm": [34, 0, -38], "rightLeg": [-24, 0, 4], "leftLeg": [32, 0, -4]}),
    ])
    add("air_bee", 0.5, True, [
        (0.0, "linear", {"body": ([12, 0, 0], [0, 1.8, 0]), "rightArm": [-24, 0, 52], "leftArm": [-24, 0, -52], "rightLeg": [-34, 0, 6], "leftLeg": [22, 0, -6]}),
        (0.25, "inout", {"body": ([8, 0, 0], [0, 3.0, 0]), "rightArm": [-16, 0, 58], "leftArm": [-16, 0, -58], "rightLeg": [-26, 0, 8], "leftLeg": [28, 0, -8]}),
        (0.5, "inout", {"body": ([12, 0, 0], [0, 1.8, 0]), "rightArm": [-24, 0, 52], "leftArm": [-24, 0, -52], "rightLeg": [-34, 0, 6], "leftLeg": [22, 0, -6]}),
    ])

    # =========================================================================
    # 6. HAWK MOTH (BUTTERFLY) — Imperious aristocrat, brooch clutch, dark-wing spread, rapier fencing
    # =========================================================================
    add("transform_butterfly", 3.2, False, [
        (0.0, "linear", {}),
        # Hand clutches chest brooch
        (0.55, "inout", {"rightArm": [-78, 46, -14], "leftArm": [14, -24, 18], "head": [10, 0, 0]}),
        # Arms sweep dramatically outward in butterfly-wing silhouette while levitating
        (1.45, "in", {"body": ([-8, 0, 0], [0, 4.2, 0]), "rightArm": [-88, -14, 84], "leftArm": [-88, 14, -84], "head": [-22, 0, 0]}),
        (2.15, "out", {"body": ([-12, 0, 0], [0, 5.2, 0]), "rightArm": [-138, 0, 58], "leftArm": [-138, 0, -58], "head": [-28, 0, 0]}),
        # Descend & plant cane imperiously
        (2.75, "snap", {"body": ([0, -18, 0], [0, 0, 0]), "rightArm": [-62, -10, 12], "leftArm": [22, -28, 18], "head": [-4, 18, 0]}),
        (3.2, "inout", {}),
    ], step=0.1)

    add("combo_butterfly_1", 0.46, False, [
        (0.0, "linear", {}),
        (0.14, "in", {"torso": [0, 48, 0], "rightArm": [-74, -42, 48], "leftArm": [24, -26, 22]}),
        (0.26, "snap", {"torso": [8, -46, 0], "rightArm": [-82, 48, -14], "leftArm": [28, -28, 22]}),
        (0.46, "out", {}),
    ])
    add("combo_butterfly_2", 0.44, False, [
        (0.0, "linear", {}),
        (0.11, "in", {"body": ([4, 62, 0], [0, -0.8, 0]), "rightArm": [-86, -18, 12], "leftArm": [-128, 0, -52]}),
        (0.22, "snap", {"body": ([18, 68, 0], [0, -1.6, 0]), "rightArm": [-92, -62, 62], "leftArm": [-142, 0, -68], "rightLeg": [-42, 0, 12], "leftLeg": [38, 0, -12]}),
        (0.44, "out", {}),
    ])
    add("combo_butterfly_3", 0.56, False, [
        (0.0, "linear", {}),
        (0.14, "snap", {"torso": [4, -44, -6], "rightArm": [-126, 44, -22], "leftArm": [-42, 0, -48]}),
        (0.32, "snap", {"torso": [8, 52, 6], "rightArm": [-46, -56, 56], "leftArm": [-64, 0, -58]}),
        (0.56, "out", {}),
    ])
    add("combo_butterfly_4", 0.68, False, [
        (0.0, "linear", {}),
        (0.20, "in", {"body": ([-8, 360, 0], [0, 2.5, 0]), "rightArm": [-168, 0, 14], "leftArm": [-112, 0, -68]}),
        (0.40, "snap", {"body": ([28, 360, 0], [0, -2.0, 0]), "rightArm": [-18, 12, -4], "leftArm": [-88, 0, -82], "head": [-16, 0, 0]}),
        (0.68, "out", {"body": [0, 360, 0]}),
    ])
    add("ability_butterfly_r", 0.58, False, [
        (0.0, "linear", {}),
        (0.22, "out", {"body": ([-18, 0, 0], [0, 3.8, 0]), "rightArm": [-42, 0, 78], "leftArm": [-42, 0, -78], "rightLeg": [18, 0, 6], "leftLeg": [18, 0, -6]}),
        (0.58, "inout", {}),
    ])
    add("ability_butterfly_z", 0.65, False, [
        (0.0, "linear", {}),
        (0.18, "in", {"torso": [0, 38, 0], "rightArm": [-94, 48, -16], "leftArm": [-68, 0, -42]}),
        (0.36, "snap", {"torso": [-4, -48, 0], "rightArm": [-94, -62, 72], "leftArm": [-84, 0, -68]}),
        (0.65, "out", {}),
    ])
    add("ability_butterfly_g", 1.25, False, [
        (0.0, "linear", {}),
        (0.30, "inout", {"rightArm": [-88, 28, -8], "leftArm": [-88, -28, 8], "head": [8, 0, 0]}),
        (0.75, "out", {"body": ([-14, 0, 0], [0, 4.6, 0]), "rightArm": [-108, -28, 78], "leftArm": [-108, 28, -78], "head": [-24, 0, 0]}),
        (1.05, "back", {"body": ([-6, 0, 0], [0, 2.0, 0]), "rightArm": [-124, 0, 28], "leftArm": [-72, 0, -64]}),
        (1.25, "out", {}),
    ])
    add("run_butterfly", 0.7, True, [
        (0.0, "linear", {"body": ([14, 0, 0], [0, 1.4, 0]), "rightArm": [-24, 0, 18], "leftArm": [22, -24, 16], "rightLeg": [16, 0, 2], "leftLeg": [22, 0, -2]}),
        (0.35, "inout", {"body": ([18, 0, 0], [0, 2.4, 0]), "rightArm": [-18, 0, 22], "leftArm": [22, -24, 16], "rightLeg": [22, 0, 2], "leftLeg": [16, 0, -2]}),
        (0.7, "inout", {"body": ([14, 0, 0], [0, 1.4, 0]), "rightArm": [-24, 0, 18], "leftArm": [22, -24, 16], "rightLeg": [16, 0, 2], "leftLeg": [22, 0, -2]}),
    ])
    add("air_butterfly", 0.8, True, [
        (0.0, "linear", {"body": ([-6, 0, 0], [0, 2.0, 0]), "rightArm": [-22, 0, 48], "leftArm": [-22, 0, -48], "rightLeg": [18, 0, 4], "leftLeg": [18, 0, -4]}),
        (0.4, "inout", {"body": ([-10, 0, 0], [0, 3.4, 0]), "rightArm": [-34, 0, 58], "leftArm": [-34, 0, -58], "rightLeg": [12, 0, 6], "leftLeg": [12, 0, -6]}),
        (0.8, "inout", {"body": ([-6, 0, 0], [0, 2.0, 0]), "rightArm": [-22, 0, 48], "leftArm": [-22, 0, -48], "rightLeg": [18, 0, 4], "leftLeg": [18, 0, -4]}),
    ])

    # =========================================================================
    # 7. MAYURA (PEACOCK) — Poised waltz dancer, fan across face, sweeping tail-feather bloom
    # =========================================================================
    add("transform_peacock", 3.2, False, [
        (0.0, "linear", {}),
        # Snap fan open across lower face
        (0.55, "inout", {"rightArm": [-106, 38, -14], "leftArm": [-48, 0, -52], "head": [4, -14, 8]}),
        # Sweeping waltz turn
        (1.35, "inout", {"body": ([-4, -360, 8], [0, 2.2, 0]), "rightArm": [-124, -18, 62], "leftArm": [-64, 24, -68]}),
        # Feathers-bloom regal flourish
        (2.15, "out", {"body": ([-10, -360, -6], [0, 1.5, 0]), "rightArm": [-146, 0, 44], "leftArm": [-146, 0, -44], "head": [-14, 0, -8]}),
        (2.75, "back", {"body": ([2, -346, 4], [0, 0, 0]), "rightArm": [-102, 42, -10], "leftArm": [18, 22, -46], "head": [6, 18, 12]}),
        (3.2, "inout", {"body": [0, -360, 0]}),
    ], step=0.1)

    add("combo_peacock_1", 0.45, False, [
        (0.0, "linear", {}),
        (0.13, "in", {"torso": [-4, -42, 6], "rightArm": [-92, 46, -12], "leftArm": [-58, 0, -48]}),
        (0.25, "snap", {"torso": [4, 48, -6], "rightArm": [-96, -54, 62], "leftArm": [-28, 0, -58]}),
        (0.45, "out", {}),
    ])
    add("combo_peacock_2", 0.5, False, [
        (0.0, "linear", {}),
        (0.14, "in", {"body": ([8, -36, -10], [0, -0.8, 0]), "rightArm": [-46, -42, 48]}),
        (0.30, "snap", {"body": ([12, 324, 10], [0, 1.0, 0]), "rightArm": [-118, 48, -22], "leftArm": [-108, 0, -64]}),
        (0.5, "out", {"body": [0, 360, 0]}),
    ])
    add("combo_peacock_3", 0.54, False, [
        (0.0, "linear", {}),
        (0.14, "snap", {"rightArm": [-112, -24, 42], "torso": [0, -20, 0]}),
        (0.28, "snap", {"rightArm": [-74, 28, -14], "torso": [0, 24, 0]}),
        (0.40, "snap", {"rightArm": [-118, -32, 48], "torso": [0, -24, 0]}),
        (0.54, "out", {}),
    ])
    add("combo_peacock_4", 0.66, False, [
        (0.0, "linear", {}),
        (0.22, "out", {"body": ([-18, 0, 0], [0, 3.2, 0]), "rightArm": [-162, 0, 32], "leftArm": [-162, 0, -32]}),
        (0.40, "snap", {"body": ([28, 0, 0], [0, -1.2, 0]), "rightArm": [-32, 22, -10], "leftArm": [-32, -22, 10]}),
        (0.66, "inout", {}),
    ])
    add("ability_peacock_r", 0.56, False, [
        (0.0, "linear", {}),
        (0.22, "snap", {"body": ([-36, 0, 0], [0, 3.6, 0]), "rightArm": [-96, -34, 52], "leftArm": [-64, 0, -68], "rightLeg": [-38, 0, 10]}),
        (0.56, "out", {}),
    ])
    add("ability_peacock_z", 0.6, False, [
        (0.0, "linear", {}),
        (0.16, "in", {"rightArm": [-102, 52, -18], "leftArm": [-102, -52, 18]}),
        (0.32, "snap", {"rightArm": [-92, -62, 74], "leftArm": [-92, 62, -74], "torso": [-10, 0, 0]}),
        (0.6, "out", {}),
    ])
    add("ability_peacock_g", 1.2, False, [
        (0.0, "linear", {}),
        (0.28, "inout", {"rightArm": [-112, 34, -8], "leftArm": [-104, -36, 12]}),
        (0.68, "out", {"body": ([-12, 180, 0], [0, 3.8, 0]), "rightArm": [-142, 0, 56], "leftArm": [-142, 0, -56]}),
        (1.00, "snap", {"body": ([0, 360, 0], [0, 0, 0]), "rightArm": [-98, -18, 22], "leftArm": [-98, 18, -22]}),
        (1.2, "out", {"body": [0, 360, 0]}),
    ])
    add("run_peacock", 0.56, True, [
        (0.0, "linear", {"body": ([12, -8, 6], [0, 0.4, 0]), "rightArm": [-48, 0, 42], "leftArm": [22, 0, -34], "rightLeg": [-34, 0, 6], "leftLeg": [38, 0, -6]}),
        (0.28, "inout", {"body": ([12, 8, -6], [0, 1.4, 0]), "rightArm": [-38, 0, 48], "leftArm": [-22, 0, -34], "rightLeg": [38, 0, 6], "leftLeg": [-34, 0, -6]}),
        (0.56, "inout", {"body": ([12, -8, 6], [0, 0.4, 0]), "rightArm": [-48, 0, 42], "leftArm": [22, 0, -34], "rightLeg": [-34, 0, 6], "leftLeg": [38, 0, -6]}),
    ])
    add("air_peacock", 0.7, True, [
        (0.0, "linear", {"body": ([-8, 0, 8], [0, 1.2, 0]), "rightArm": [-128, 0, 48], "leftArm": [-34, 0, -58], "rightLeg": [-24, 0, 12], "leftLeg": [32, 0, -8]}),
        (0.35, "inout", {"body": ([-8, 0, -8], [0, 2.2, 0]), "rightArm": [-118, 0, 56], "leftArm": [-44, 0, -64], "rightLeg": [-32, 0, 8], "leftLeg": [24, 0, -12]}),
        (0.7, "inout", {"body": ([-8, 0, 8], [0, 1.2, 0]), "rightArm": [-128, 0, 48], "leftArm": [-34, 0, -58], "rightLeg": [-24, 0, 12], "leftLeg": [32, 0, -8]}),
    ])

    # =========================================================================
    # 8. RYUKO (DRAGON) — Crisp Eastern Jian swordsmanship, martial arts draw, tri-elemental storm
    # =========================================================================
    add("transform_dragon", 3.2, False, [
        (0.0, "linear", {}),
        # Touch dragon choker with two fingers
        (0.45, "snap", {"rightArm": [-84, 38, -10], "leftArm": [-42, 0, -34], "head": [8, 0, 0]}),
        # Martial-arts sword-draw cross stance
        (1.05, "in", {"body": ([14, -46, 0], [0, -1.8, 0]), "rightArm": [-58, 52, -18], "leftArm": [-86, -24, -18]}),
        # Coiled dragon ascending spin
        (1.85, "snap", {"body": ([8, 360, 0], [0, 4.0, 0]), "rightArm": [-156, -22, 34], "leftArm": [-72, 24, -58]}),
        # Low lightning-ready Jian stance
        (2.55, "back", {"body": ([20, 322, 0], [0, -2.6, 0]), "rightArm": [-112, -38, 42], "leftArm": [-94, 42, -12], "rightLeg": [-38, 0, 22], "leftLeg": [28, 0, -22]}),
        (3.2, "inout", {"body": [0, 360, 0]}),
    ], step=0.1)

    add("combo_dragon_1", 0.42, False, [
        (0.0, "linear", {}),
        (0.11, "in", {"torso": [12, 48, 0], "rightArm": [22, -28, 38], "leftArm": [-68, 32, -18]}),
        (0.22, "snap", {"torso": [-10, -54, -8], "rightArm": [-152, 42, -18], "leftArm": [28, 0, -48], "rightLeg": [-28, 0, 12]}),
        (0.42, "out", {}),
    ])
    add("combo_dragon_2", 0.46, False, [
        (0.0, "linear", {}),
        (0.12, "in", {"body": ([10, -42, 0], [0, -1.0, 0]), "rightArm": [-88, 58, -14]}),
        (0.27, "snap", {"body": ([14, 318, 0], [0, -0.4, 0]), "rightArm": [-88, -68, 62], "leftArm": [-48, 22, -52]}),
        (0.46, "out", {"body": [0, 360, 0]}),
    ])
    add("combo_dragon_3", 0.44, False, [
        (0.0, "linear", {}),
        (0.10, "in", {"body": ([18, 52, 0], [0, -2.0, 0]), "rightArm": [-74, -22, 18], "leftArm": [-92, 42, -12]}),
        (0.22, "snap", {"body": ([32, -56, 0], [0, -1.8, 0]), "rightArm": [-94, 48, -6], "leftArm": [48, 0, -56], "rightLeg": [-46, 0, 14], "leftLeg": [42, 0, -14]}),
        (0.44, "out", {}),
    ])
    add("combo_dragon_4", 0.68, False, [
        (0.0, "linear", {}),
        (0.22, "out", {"body": ([-28, 360, 0], [0, 5.8, 0]), "rightArm": [-174, 0, 6], "leftArm": [-162, 0, -18], "rightLeg": [-48, 0, 12], "leftLeg": [38, 0, -12]}),
        (0.42, "snap", {"body": ([54, 360, 0], [0, -3.4, 0]), "rightArm": [-8, 18, -6], "leftArm": [42, 0, -58], "rightLeg": [-42, 0, 18], "leftLeg": [36, 0, -18]}),
        (0.68, "inout", {"body": [0, 360, 0]}),
    ])
    add("ability_dragon_r", 0.56, False, [
        (0.0, "linear", {}),
        (0.18, "snap", {"body": ([48, 0, 0], [0, 2.2, 0]), "rightArm": [48, -28, 42], "leftArm": [-88, 22, -16], "rightLeg": [-32, 0, 10], "leftLeg": [48, 0, -10]}),
        (0.56, "out", {}),
    ])
    add("ability_dragon_z", 0.45, False, [
        (0.0, "linear", {}),
        (0.16, "snap", {"body": ([10, 0, 0], [0, -1.2, 0]), "rightArm": [-134, -18, 28], "leftArm": [-134, 18, -28], "head": [-16, 0, 0]}),
        (0.45, "out", {}),
    ])
    add("ability_dragon_g", 1.25, False, [
        (0.0, "linear", {}),
        (0.25, "out", {"body": ([-12, 0, 0], [0, 4.0, 0]), "rightArm": [-176, 0, 0], "leftArm": [-86, 44, -12], "head": [-28, 0, 0]}),
        (0.70, "in", {"body": ([6, 720, 0], [0, 6.2, 0]), "rightArm": [-92, 0, 88], "leftArm": [-92, 0, -88]}),
        (0.98, "snap", {"body": ([38, 720, 0], [0, -2.5, 0]), "rightArm": [-18, 22, -8], "leftArm": [-18, -22, 8]}),
        (1.25, "out", {"body": [0, 720, 0]}),
    ])
    add("run_dragon", 0.44, True, [
        (0.0, "linear", {"body": ([34, -14, 0], [0, -1.0, 0]), "rightArm": [56, -18, 38], "leftArm": [-52, 24, -18], "rightLeg": [-48, 0, 8], "leftLeg": [48, 0, -8]}),
        (0.22, "inout", {"body": ([34, -10, 0], [0, 0.2, 0]), "rightArm": [62, -22, 42], "leftArm": [-46, 20, -22], "rightLeg": [48, 0, 8], "leftLeg": [-48, 0, -8]}),
        (0.44, "inout", {"body": ([34, -14, 0], [0, -1.0, 0]), "rightArm": [56, -18, 38], "leftArm": [-52, 24, -18], "rightLeg": [-48, 0, 8], "leftLeg": [48, 0, -8]}),
    ])
    add("air_dragon", 0.56, True, [
        (0.0, "linear", {"body": ([28, -22, 0], [0, 0.8, 0]), "rightArm": [-146, -24, 34], "leftArm": [-76, 32, -16], "rightLeg": [-42, 0, 12], "leftLeg": [32, 0, -10]}),
        (0.28, "inout", {"body": ([32, -18, 0], [0, 1.8, 0]), "rightArm": [-152, -20, 38], "leftArm": [-72, 28, -20], "rightLeg": [-36, 0, 14], "leftLeg": [38, 0, -12]}),
        (0.56, "inout", {"body": ([28, -22, 0], [0, 0.8, 0]), "rightArm": [-146, -24, 34], "leftArm": [-76, 32, -16], "rightLeg": [-42, 0, 12], "leftLeg": [32, 0, -10]}),
    ])


    # =========================================================================
    # OVERHAULED 2.4s (48t) HIGH-MOTION 0.05s-BAKED TRANSFORMATION CUTSCENES
    # =========================================================================
    add("transform_ladybug", 2.4, False, [
        (0.00, "linear", {}),
        # Snap tap on right earring with sassy head tilt & coiled knee dip
        (0.28, "snap", {"body": ([8, -18, -8], [0, -2.2, 0]), "head": [8, -22, -14], "rightArm": [-128, -36, -14], "leftArm": [22, 16, -38], "rightLeg": [-16, 0, 10], "leftLeg": [14, 0, -8]}),
        (0.46, "in",   {"body": ([18, -32, -10], [0, -3.5, 0]), "torso": [10, -14, -6], "rightArm": [-134, -40, -12], "leftArm": [30, 18, -44], "rightLeg": [-28, 0, 12], "leftLeg": [22, 0, -10]}),
        # Explosive soaring double-spin suit reveal!
        (0.95, "out",  {"body": ([-18, 340, 12], [0, 9.5, 0]), "torso": [-12, 18, 6], "rightArm": [-28, 0, 98], "leftArm": [-28, 0, -98], "rightLeg": [-58, 0, 16], "leftLeg": [38, 0, -14]}),
        (1.38, "in",   {"body": ([10, 720, -6], [0, 5.2, 0]), "rightArm": [-116, 48, -18], "leftArm": [-116, -48, 18], "rightLeg": [-32, 0, 10], "leftLeg": [24, 0, -10], "head": [-12, 0, 0]}),
        # Iconic twin-hand mask wipe flash across eyes (Beat 3 close-up!)
        (1.68, "snap", {"body": ([4, 720, 0], [0, 0.5, 0]), "torso": [-10, 0, 0], "rightArm": [-106, -64, 42], "leftArm": [-106, 64, -42], "head": [-4, 0, 0], "rightLeg": [-14, 0, 8], "leftLeg": [12, 0, -8]}),
        # Explosive landing squat -> bouncing hip-pop hero salute!
        (1.96, "back", {"body": ([6, 702, -8], [0, -1.6, 0]), "torso": [-10, 24, 8], "head": [4, -18, 10], "rightArm": [-156, 12, 34], "leftArm": [28, 42, -52], "rightLeg": [-28, -14, 14], "leftLeg": [22, 12, -10]}),
        (2.40, "inout", {"body": [0, 720, 0]}),
    ], step=0.05)

    add("transform_cat", 2.4, False, [
        (0.00, "linear", {}),
        # Dramatic punch-out showing the Cat Ring
        (0.30, "snap", {"body": ([12, -28, 6], [0, -2.5, 0]), "torso": [8, -28, 0], "rightArm": [-112, 22, 14], "leftArm": [28, 0, -34], "head": [8, 22, -10], "rightLeg": [-20, 0, 12], "leftLeg": [18, 0, -10]}),
        # Coiled panther spring & twin-claw X-slash across face
        (0.55, "in",   {"body": ([28, 18, 0], [0, -4.5, 0]), "rightArm": [-96, 62, -26], "leftArm": [-96, -62, 26], "rightLeg": [-42, 0, 16], "leftLeg": [28, 0, -14]}),
        (1.02, "out",  {"body": ([22, -360, -14], [0, 8.8, 0]), "rightArm": [-52, -78, 86], "leftArm": [-52, 78, -86], "rightLeg": [-64, 0, 22], "leftLeg": [44, 0, -20]}),
        # Corkscrew slam landing into iconic low feral crouch
        (1.48, "snap", {"body": ([44, -720, 0], [0, -5.2, 0]), "torso": [18, 0, 0], "rightArm": [-28, 0, 62], "leftArm": [-28, 0, -62], "rightLeg": [-62, 0, 22], "leftLeg": [-38, 0, -22], "head": [-28, 0, 0]}),
        # Slick mask-claw wipe & arched feral grin salute
        (1.74, "snap", {"body": ([20, -720, 6], [0, -2.4, 0]), "rightArm": [-112, -52, 34], "leftArm": [-74, 48, -28], "head": [-14, 16, 10]}),
        (2.04, "back", {"body": ([16, -700, 6], [0, -1.5, 0]), "torso": [12, -28, 0], "rightArm": [-134, -22, 42], "leftArm": [-52, 38, -32], "rightLeg": [-28, 0, 14], "leftLeg": [24, 0, -14], "head": [-10, 22, 10]}),
        (2.40, "inout", {"body": [0, -720, 0]}),
    ], step=0.05)

    add("transform_fox", 2.4, False, [
        (0.00, "linear", {}),
        # Touch fox-tail pendant & whip turn
        (0.32, "snap", {"body": ([6, 22, 8], [0, -1.8, 0]), "rightArm": [-108, 36, -24], "leftArm": [-108, -36, 24], "head": [10, 14, -8]}),
        (0.56, "in",   {"body": ([-10, 48, -10], [0, -3.2, 0]), "rightArm": [36, 0, 48], "leftArm": [-36, 0, -48], "rightLeg": [-32, 0, 14], "leftLeg": [26, 0, -12]}),
        # High acrobatic aerial back-twist & pounce spin!
        (1.06, "out",  {"body": ([-36, 360, 18], [0, 10.2, 0]), "rightArm": [-148, 22, 62], "leftArm": [32, -20, -68], "rightLeg": [-68, 0, 18], "leftLeg": [54, 0, -18]}),
        (1.48, "in",   {"body": ([14, 720, -8], [0, 3.8, 0]), "rightArm": [-96, 42, 24], "leftArm": [-96, -42, -24]}),
        # Flute-to-lips mask wipe flourish!
        (1.74, "snap", {"body": ([4, 720, 0], [0, 0.0, 0]), "rightArm": [-104, -56, 38], "leftArm": [-104, 56, -38], "head": [-6, -12, 8]}),
        # Iconic Rena Rouge cheeky fox-pounce landing pose!
        (2.02, "back", {"body": ([22, 698, -6], [0, -2.6, 0]), "torso": [12, 26, 0], "rightArm": [-118, 44, -22], "leftArm": [-112, -32, 34], "rightLeg": [-42, -16, 16], "leftLeg": [32, 14, -14], "head": [-14, -20, 10]}),
        (2.40, "inout", {"body": [0, 720, 0]}),
    ], step=0.05)

    add("transform_turtle", 2.4, False, [
        (0.00, "linear", {}),
        # Slam fist against Turtle Bracelet!
        (0.30, "snap", {"body": ([14, 24, 0], [0, -2.6, 0]), "rightArm": [-92, 54, -22], "leftArm": [-88, -42, 26], "head": [12, -16, 0], "rightLeg": [-22, 0, 14], "leftLeg": [20, 0, -14]}),
        (0.56, "in",   {"body": ([24, -18, 0], [0, -4.0, 0]), "rightArm": [42, 0, 52], "leftArm": [42, 0, -52], "rightLeg": [-38, 0, 18], "leftLeg": [-38, 0, -18]}),
        # Powerful heavy spinning shell-tuck leap!
        (1.06, "out",  {"body": ([180, 180, 0], [0, 8.2, 0]), "rightArm": [-82, 48, 0], "leftArm": [-82, -48, 0], "rightLeg": [-78, 0, 14], "leftLeg": [-78, 0, -14]}),
        (1.48, "snap", {"body": ([360, 360, 0], [0, -4.5, 0]), "rightArm": [-28, -42, 58], "leftArm": [-28, 42, -58], "rightLeg": [-48, 0, 22], "leftLeg": [32, 0, -22], "head": [-20, 0, 0]}),
        # Visor snap & pull shield tight
        (1.74, "snap", {"body": ([360, 360, 0], [0, -1.5, 0]), "rightArm": [-108, -48, 32], "leftArm": [-96, 48, -28], "head": [-4, 0, 0]}),
        # Rock-solid heroic buckler-brace stance!
        (2.04, "back", {"body": ([368, 340, -4], [0, -2.2, 0]), "torso": [8, 28, 0], "rightArm": [-94, 18, 18], "leftArm": [-124, -24, -36], "rightLeg": [-34, -12, 18], "leftLeg": [28, 12, -16], "head": [-6, -22, 4]}),
        (2.40, "inout", {"body": [360, 360, 0]}),
    ], step=0.05)

    add("transform_bee", 2.4, False, [
        (0.00, "linear", {}),
        # Dramatic hair-flip & snap Bee Comb into bun!
        (0.30, "snap", {"body": ([-8, -22, 8], [0, -1.2, 0]), "rightArm": [-158, 16, 18], "leftArm": [26, 28, -46], "head": [-14, -18, -12]}),
        (0.54, "in",   {"body": ([12, -38, -8], [0, -2.8, 0]), "rightArm": [-148, 24, 28], "leftArm": [34, 22, -52]}),
        # Blinding spinning-top pirouette rocket upward!
        (1.02, "out",  {"body": ([0, 540, 12], [0, 10.0, 0]), "rightArm": [-168, 0, 22], "leftArm": [-28, 0, -88], "rightLeg": [-52, 0, 18], "leftLeg": [12, 0, -8]}),
        (1.42, "in",   {"body": ([8, 720, -6], [0, 4.8, 0]), "rightArm": [-92, 0, 92], "leftArm": [-92, 0, -92]}),
        # Royal two-finger mask sweep
        (1.70, "snap", {"body": ([0, 720, 0], [0, 0.4, 0]), "rightArm": [-108, -62, 40], "leftArm": [-108, 62, -40], "head": [-8, 0, 0]}),
        # Haughty royal stinger-point landing pose!
        (2.02, "back", {"body": ([-6, 704, -6], [0, -1.0, 0]), "torso": [-8, 24, 6], "rightArm": [-146, 16, 36], "leftArm": [22, 48, -56], "rightLeg": [-20, -14, 10], "leftLeg": [26, 12, -12], "head": [-6, -18, 8]}),
        (2.40, "inout", {"body": [0, 720, 0]}),
    ], step=0.05)

    add("transform_butterfly", 2.4, False, [
        (0.00, "linear", {}),
        # Press open palm solemnly to Butterfly Brooch
        (0.34, "inout", {"body": ([4, 16, 0], [0, -1.0, 0]), "rightArm": [-96, 48, -22], "leftArm": [18, -12, -26], "head": [12, -10, 0]}),
        # Fling arms wide — sweeping dark-wings levitation rise!
        (0.66, "snap", {"body": ([-12, -18, 0], [0, 2.5, 0]), "rightArm": [-72, -38, 96], "leftArm": [-72, 38, -96], "head": [-18, 0, 0]}),
        (1.18, "inout", {"body": ([-18, 360, 0], [0, 9.6, 0]), "rightArm": [-112, -22, 108], "leftArm": [-112, 22, -108], "rightLeg": [-14, 0, 8], "leftLeg": [14, 0, -8]}),
        # Silver visor shroud swipe
        (1.66, "snap", {"body": ([0, 360, 0], [0, 2.0, 0]), "rightArm": [-114, 58, -18], "leftArm": [-114, -58, 18], "head": [10, 0, 0]}),
        # Imperious cane-raise commanding silhouette!
        (2.02, "back", {"body": ([-6, 344, 0], [0, 0.0, 0]), "torso": [-8, 22, 0], "rightArm": [-162, 12, 24], "leftArm": [26, 22, -48], "rightLeg": [-16, 0, 10], "leftLeg": [18, 0, -10], "head": [-8, -16, 6]}),
        (2.40, "inout", {"body": [0, 360, 0]}),
    ], step=0.05)

    add("transform_peacock", 2.4, False, [
        (0.00, "linear", {}),
        # Graceful swipe across Peacock Brooch with poised tilt
        (0.32, "inout", {"body": ([4, -18, 6], [0, -1.2, 0]), "rightArm": [-98, 42, -20], "leftArm": [-48, -28, -58], "head": [10, 16, 10]}),
        # Balletic sweeping fan-waltz soaring ascent!
        (0.82, "out",  {"body": ([-16, -240, -12], [0, 8.8, 0]), "rightArm": [-142, 0, 74], "leftArm": [-68, 0, -96], "rightLeg": [-46, 0, 18], "leftLeg": [38, 0, -16]}),
        (1.36, "in",   {"body": ([10, -720, 8], [0, 5.2, 0]), "rightArm": [-118, 36, 42], "leftArm": [-118, -36, -42]}),
        # Veil-and-mask sweep behind feathered fan
        (1.70, "snap", {"body": ([0, -720, 0], [0, 0.6, 0]), "rightArm": [-106, -54, 34], "leftArm": [-102, 54, -34], "head": [-6, 12, -8]}),
        # Aristocratic open-fan empress bow pose!
        (2.04, "back", {"body": ([-8, -700, 6], [0, -1.0, 0]), "torso": [-10, -24, -6], "rightArm": [-128, -28, 68], "leftArm": [-92, 42, -74], "rightLeg": [-18, 0, 10], "leftLeg": [28, 0, -14], "head": [-8, 18, -8]}),
        (2.40, "inout", {"body": [0, -720, 0]}),
    ], step=0.05)

    add("transform_dragon", 2.4, False, [
        (0.00, "linear", {}),
        # Razor-sharp salute to Dragon Choker
        (0.26, "snap", {"body": ([10, 26, 0], [0, -2.4, 0]), "rightArm": [-114, 48, -18], "leftArm": [24, 0, -42], "head": [8, -20, 0], "rightLeg": [-24, 0, 12], "leftLeg": [20, 0, -12]}),
        (0.50, "in",   {"body": ([26, 48, -10], [0, -4.0, 0]), "rightArm": [-48, -58, 72], "leftArm": [-48, 58, -72]}),
        # Fierce whirlwind ascending dragon-spin slash!
        (1.00, "out",  {"body": ([-24, -360, 16], [0, 10.0, 0]), "rightArm": [-162, 0, 48], "leftArm": [-68, 0, -92], "rightLeg": [-66, 0, 20], "leftLeg": [46, 0, -18]}),
        (1.42, "snap", {"body": ([18, -720, -12], [0, 4.0, 0]), "rightArm": [-92, 68, -28], "leftArm": [36, -24, -56]}),
        # Twin-finger lightning mask swipe!
        (1.70, "snap", {"body": ([6, -720, 0], [0, 0.0, 0]), "rightArm": [-106, -58, 38], "leftArm": [-106, 58, -38], "head": [-6, 0, 0]}),
        # Iconic low Eastern Jian sword-guard dragon stance!
        (2.02, "back", {"body": ([20, -692, -6], [0, -3.0, 0]), "torso": [12, 34, 0], "rightArm": [-144, -22, 54], "leftArm": [-92, 46, -22], "rightLeg": [-48, -18, 18], "leftLeg": [38, 16, -16], "head": [-14, -28, 6]}),
        (2.40, "inout", {"body": [0, -720, 0]}),
    ], step=0.05)

    # Dynamic hold-R Spider-Man & Top-Zip swing poses!
    add("ability_ladybug_r", 1.25, False, [
        (0.00, "linear", {}),
        (0.12, "snap",  {"body": ([-22, -26, 8], [0, 2.0, 0]), "rightArm": [-168, 6, 12], "leftArm": [32, 0, -58], "rightLeg": [-62, 0, 14], "leftLeg": [38, 0, -10], "head": [-18, 14, -6]}),
        (0.75, "inout", {"body": ([28, -12, -8], [0, 1.0, 0]), "rightArm": [-172, 0, 8], "leftArm": [46, 0, -64], "rightLeg": [-74, 0, 16], "leftLeg": [48, 0, -12], "head": [-22, 8, 4]}),
        (1.25, "out",   {"body": ([18, 0, 0], [0, 0.0, 0]), "rightArm": [-148, 0, 14], "leftArm": [28, 0, -42], "rightLeg": [-44, 0, 10], "leftLeg": [32, 0, -8]}),
    ], step=0.05)

    add("ability_bee_r", 1.15, False, [
        (0.00, "linear", {}),
        (0.10, "snap",  {"body": ([32, 18, -14], [0, 2.0, 0]), "rightArm": [-162, -10, 16], "leftArm": [38, 0, -62], "rightLeg": [-56, 0, 16], "leftLeg": [44, 0, -12], "head": [-20, -12, 8]}),
        (0.70, "inout", {"body": ([42, 8, 10], [0, 1.2, 0]), "rightArm": [-168, -4, 10], "leftArm": [48, 0, -68], "rightLeg": [-64, 0, 18], "leftLeg": [52, 0, -14], "head": [-24, -6, -6]}),
        (1.15, "out",   {"body": ([20, 0, 0], [0, 0.0, 0]), "rightArm": [-142, 0, 16], "leftArm": [30, 0, -42], "rightLeg": [-38, 0, 10], "leftLeg": [30, 0, -8]}),
    ], step=0.05)

    # =========================================================================
    # 8 UNIQUE 360-DEGREE AIR-JUMP FLIP ANIMATIONS (0.05s baked!)
    # =========================================================================
    add("flip_ladybug", 0.50, False, [
        (0.00, "linear", {"body": ([18, 0, 0], [0, 0, 0]), "rightLeg": [-42, 0, 8], "leftLeg": [-36, 0, -8]}),
        (0.14, "in",     {"body": ([128, 0, 6], [0, 4.0, 0]), "rightArm": [-58, 42, 22], "leftArm": [-58, -42, -22], "rightLeg": [-92, 0, 12], "leftLeg": [-86, 0, -12], "head": [28, 0, 0]}),
        (0.32, "linear", {"body": ([278, 0, -4], [0, 3.0, 0]), "rightArm": [-42, 0, 68], "leftArm": [-42, 0, -68], "rightLeg": [-78, 0, 14], "leftLeg": [-64, 0, -14]}),
        (0.50, "out",    {"body": ([360, 0, 0], [0, 0, 0])}),
    ], step=0.05)

    add("flip_cat", 0.50, False, [
        (0.00, "linear", {"body": ([24, -18, 0], [0, 0, 0])}),
        (0.14, "in",     {"body": ([138, 120, 18], [0, 4.5, 0]), "rightArm": [-34, 48, 36], "leftArm": [-34, -48, -36], "rightLeg": [-88, 0, 18], "leftLeg": [-72, 0, -16], "head": [24, 0, 0]}),
        (0.32, "linear", {"body": ([286, 265, -14], [0, 3.0, 0]), "rightArm": [-68, -42, 74], "leftArm": [-68, 42, -74], "rightLeg": [-62, 0, 20], "leftLeg": [-44, 0, -18]}),
        (0.50, "out",    {"body": ([360, 360, 0], [0, 0, 0])}),
    ], step=0.05)

    add("flip_fox", 0.55, False, [
        (0.00, "linear", {"body": ([-22, 0, 0], [0, 0, 0])}),
        (0.16, "in",     {"body": ([-136, 0, 26], [0, 4.8, 0]), "rightArm": [-156, 0, 56], "leftArm": [-156, 0, -56], "rightLeg": [-76, 0, 16], "leftLeg": [-84, 0, -16], "head": [-28, 0, 0]}),
        (0.36, "linear", {"body": ([-288, 0, -18], [0, 3.2, 0]), "rightArm": [-88, 0, 82], "leftArm": [-88, 0, -82], "rightLeg": [-52, 0, 14], "leftLeg": [28, 0, -12]}),
        (0.55, "out",    {"body": ([-360, 0, 0], [0, 0, 0])}),
    ], step=0.05)

    add("flip_turtle", 0.50, False, [
        (0.00, "linear", {"body": ([28, 0, 0], [0, 0, 0])}),
        (0.15, "in",     {"body": ([142, 0, 0], [0, 3.6, 0]), "rightArm": [-88, 62, 0], "leftArm": [-88, -62, 0], "rightLeg": [-106, 0, 10], "leftLeg": [-106, 0, -10], "head": [38, 0, 0]}),
        (0.33, "linear", {"body": ([292, 0, 0], [0, 2.4, 0]), "rightArm": [-82, 54, 0], "leftArm": [-82, -54, 0], "rightLeg": [-92, 0, 12], "leftLeg": [-92, 0, -12]}),
        (0.50, "out",    {"body": ([360, 0, 0], [0, 0, 0])}),
    ], step=0.05)

    add("flip_bee", 0.50, False, [
        (0.00, "linear", {"body": ([14, 0, 18], [0, 0, 0])}),
        (0.14, "in",     {"body": ([-12, 0, 142], [0, 4.2, 0]), "rightArm": [-128, 0, 38], "leftArm": [36, 0, -52], "rightLeg": [-58, 0, 18], "leftLeg": [38, 0, -14]}),
        (0.32, "linear", {"body": ([16, 0, 288], [0, 2.8, 0]), "rightArm": [-142, 0, 26], "leftArm": [42, 0, -48], "rightLeg": [-48, 0, 14], "leftLeg": [44, 0, -14]}),
        (0.50, "out",    {"body": ([0, 0, 360], [0, 0, 0])}),
    ], step=0.05)

    add("flip_butterfly", 0.55, False, [
        (0.00, "linear", {"body": ([-14, 24, 0], [0, 0, 0])}),
        (0.16, "in",     {"body": ([-28, 152, 12], [0, 4.6, 0]), "rightArm": [-148, 0, 48], "leftArm": [-72, 0, -96], "rightLeg": [-32, 0, 14], "leftLeg": [26, 0, -12], "head": [-16, 0, 0]}),
        (0.36, "linear", {"body": ([14, 294, -8], [0, 2.8, 0]), "rightArm": [-122, 0, 62], "leftArm": [-48, 0, -84], "rightLeg": [-24, 0, 10], "leftLeg": [20, 0, -10]}),
        (0.55, "out",    {"body": ([0, 360, 0], [0, 0, 0])}),
    ], step=0.05)

    add("flip_peacock", 0.55, False, [
        (0.00, "linear", {"body": ([-18, -16, 0], [0, 0, 0])}),
        (0.16, "in",     {"body": ([-148, -110, -20], [0, 4.8, 0]), "rightArm": [-96, 0, 96], "leftArm": [-96, 0, -96], "rightLeg": [-68, 0, 22], "leftLeg": [46, 0, -20], "head": [-22, 0, 0]}),
        (0.36, "linear", {"body": ([-292, -60, 14], [0, 3.0, 0]), "rightArm": [-128, 22, 72], "leftArm": [-128, -22, -72], "rightLeg": [-48, 0, 16], "leftLeg": [38, 0, -14]}),
        (0.55, "out",    {"body": ([-360, 0, 0], [0, 0, 0])}),
    ], step=0.05)

    add("flip_dragon", 0.50, False, [
        (0.00, "linear", {"body": ([16, -24, -12], [0, 0, 0])}),
        (0.14, "in",     {"body": ([144, -148, -28], [0, 4.8, 0]), "rightArm": [-152, -24, 62], "leftArm": [-68, 38, -74], "rightLeg": [-84, 0, 28], "leftLeg": [48, 0, -22], "head": [20, 0, 0]}),
        (0.32, "linear", {"body": ([290, -286, 18], [0, 3.0, 0]), "rightArm": [-118, 18, 52], "leftArm": [-84, 42, -32], "rightLeg": [-62, 0, 20], "leftLeg": [42, 0, -16]}),
        (0.50, "out",    {"body": ([360, -360, 0], [0, 0, 0])}),
    ], step=0.05)

    return anims

def main():
    anims = make_all()
    hashes = {}
    for name, data in anims.items():
        # Strip name when hashing so we verify the actual keyframe choreography is 100% unique!
        payload = json.dumps(data["animations"][name], sort_keys=True).encode("utf-8")
        h = hashlib.sha256(payload).hexdigest()
        if h in hashes:
            raise AssertionError(f"Duplicate animation choreography: {name} == {hashes[h]}")
        hashes[h] = name
        (OUT / f"{name}.json").write_text(json.dumps(data, separators=(",", ":")), encoding="utf-8")
    print(f"Generated {len(anims)} strictly unique PlayerAnimator animations in {OUT}")

if __name__ == "__main__":
    main()
