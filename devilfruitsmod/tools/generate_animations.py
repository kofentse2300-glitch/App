#!/usr/bin/env python3
"""
Procedural PlayerAnimator 1.8.0 animation baker for Grand Line: Devil Fruits.
Generates 78 densely sampled (0.05s = 1 tick) animations with custom anticipation,
overshoot, spring, and settle curves so every motion plays silky-smooth in
PlayerAnimator 1.0.1 / 1.0.2-rc1+1.20.
"""
import json
import math
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src" / "main" / "resources" / "assets" / "devilfruitsmod" / "player_animation"
OUT.mkdir(parents=True, exist_ok=True)


# ---------------------------------------------------------------------------
# Easing functions
# ---------------------------------------------------------------------------
def ease_linear(t): return t
def ease_in_quad(t): return t * t
def ease_out_quad(t): return 1 - (1 - t) * (1 - t)
def ease_in_out_sine(t): return 0.5 * (1 - math.cos(math.pi * t))
def ease_in_cubic(t): return t * t * t
def ease_out_cubic(t): return 1 - (1 - t) ** 3
def ease_out_back(t, s=1.45):
    u = t - 1
    return 1 + (s + 1) * (u ** 3) + s * (u ** 2)
def ease_in_back(t, s=1.25):
    return (s + 1) * (t ** 3) - s * (t ** 2)
def ease_out_expo(t):
    return 1.0 if t >= 1.0 else 1.0 - (2.0 ** (-10.0 * t))

EASES = {
    "lin": ease_linear,
    "in": ease_in_cubic,
    "inq": ease_in_quad,
    "out": ease_out_cubic,
    "outq": ease_out_quad,
    "sine": ease_in_out_sine,
    "snap": ease_out_expo,
    "back": ease_out_back,
    "inback": ease_in_back,
}


def r2(v):
    return round(float(v), 2)


def sample_track(keyframes, length):
    """
    keyframes: list of (time, [x, y, z], ease_name_into_next)
    Returns dict mapping "0.00", "0.05", ... -> [x, y, z].
    """
    kfs = sorted(keyframes, key=lambda k: k[0])
    steps = max(1, int(round(length / 0.05)))
    res = {}
    for i in range(steps + 1):
        t = min(length, i * 0.05)
        key = f"{t:.2f}"
        if t <= kfs[0][0]:
            val = kfs[0][1]
        elif t >= kfs[-1][0]:
            val = kfs[-1][1]
        else:
            val = kfs[-1][1]
            for j in range(len(kfs) - 1):
                t0, v0, e_name = kfs[j]
                t1, v1, _ = kfs[j + 1]
                if t0 <= t <= t1:
                    u = 0.0 if t1 == t0 else (t - t0) / (t1 - t0)
                    eu = EASES.get(e_name, ease_in_out_sine)(u)
                    val = [
                        v0[0] + (v1[0] - v0[0]) * eu,
                        v0[1] + (v1[1] - v0[1]) * eu,
                        v0[2] + (v1[2] - v0[2]) * eu,
                    ]
                    break
        res[key] = [r2(val[0]), r2(val[1]), r2(val[2])]
    return res


def sample_fn(length, fn):
    steps = max(1, int(round(length / 0.05)))
    res = {}
    for i in range(steps + 1):
        t = min(length, i * 0.05)
        v = fn(t, t / length if length > 0 else 0.0)
        res[f"{t:.2f}"] = [r2(v[0]), r2(v[1]), r2(v[2])]
    return res


def write_anim(name, length, loop, bones_dict):
    bones_out = {}
    for bone, channels in bones_dict.items():
        ch_out = {}
        for ch_name, data in channels.items():
            if callable(data):
                ch_out[ch_name] = sample_fn(length, data)
            else:
                ch_out[ch_name] = sample_track(data, length)
        bones_out[bone] = ch_out
    payload = {
        "format_version": "1.8.0",
        "animations": {
            name: {
                "loop": loop,
                "animation_length": round(length, 2),
                "bones": bones_out,
            }
        },
    }
    (OUT / f"{name}.json").write_text(json.dumps(payload, separators=(",", ":")))


def pose_seq(name, length, poses, loop=False):
    """
    poses: list of (time, ease_out, {bone: {rot: [x,y,z], pos: [x,y,z]}})
    Automatically merges missing bones to neutral [0,0,0] across poses.
    """
    all_bones = set()
    for _, _, pd in poses:
        all_bones.update(pd.keys())
    bones_out = {}
    for b in sorted(all_bones):
        has_rot = any("rot" in pd.get(b, {}) for _, _, pd in poses)
        has_pos = any("pos" in pd.get(b, {}) for _, _, pd in poses)
        ch = {}
        if has_rot:
            ch["rotation"] = [(t, pd.get(b, {}).get("rot", [0, 0, 0]), e) for t, e, pd in poses]
        if has_pos:
            ch["position"] = [(t, pd.get(b, {}).get("pos", [0, 0, 0]), e) for t, e, pd in poses]
        bones_out[b] = ch
    write_anim(name, length, loop, bones_out)


TAU = math.pi * 2.0


def build_locomotion():
    # 1. luffy_idle (relaxed confident wide stance, gentle breath)
    write_anim("luffy_idle", 2.4, True, {
        "body": {"position": lambda t, u: [0, math.sin(u * TAU) * 0.25, 0]},
        "torso": {"rotation": lambda t, u: [2.0 + math.sin(u * TAU) * 1.6, -4.0, math.sin(u * TAU) * 0.8]},
        "head": {"rotation": lambda t, u: [-2.0 + math.sin(u * TAU - 0.5) * 1.5, 4.0, math.cos(u * TAU) * 1.0]},
        "rightArm": {"rotation": lambda t, u: [4.0 + math.sin(u * TAU) * 2.2, 0, 8.5 + math.sin(u * TAU) * 1.8]},
        "leftArm": {"rotation": lambda t, u: [6.0 - math.sin(u * TAU) * 2.0, 0, -9.5 - math.sin(u * TAU) * 1.8]},
        "rightLeg": {"rotation": lambda t, u: [0, 6.0, 3.8]},
        "leftLeg": {"rotation": lambda t, u: [0, -6.0, -3.8]},
    })

    # 2. luffy_hat_idle — ICONIC STRAW HAT HOLD! Right hand grips front brim, left hand on hip, head tilted down
    write_anim("luffy_hat_idle", 2.6, True, {
        "body": {"position": lambda t, u: [0, math.sin(u * TAU) * 0.22, 0]},
        "torso": {"rotation": lambda t, u: [4.5 + math.sin(u * TAU) * 1.4, -12.0, -1.8 + math.sin(u * TAU) * 0.6]},
        "head": {"rotation": lambda t, u: [19.5 + math.sin(u * TAU - 0.4) * 1.8, 9.0, 4.0]},
        "rightArm": {"rotation": lambda t, u: [-148.0 + math.sin(u * TAU) * 1.8, 22.0, -18.0 + math.cos(u * TAU) * 1.0]},
        "leftArm": {"rotation": lambda t, u: [14.0 + math.sin(u * TAU) * 1.2, -24.0, -28.0 - math.sin(u * TAU) * 1.0]},
        "rightLeg": {"rotation": lambda t, u: [-4.0, 10.0, 5.0]},
        "leftLeg": {"rotation": lambda t, u: [5.0, -10.0, -5.0]},
    })

    # 3. luffy_walk — carefree buoyant swagger
    write_anim("luffy_walk", 0.90, True, {
        "body": {"position": lambda t, u: [0, abs(math.sin(u * TAU)) * 1.15 - 0.2, 0]},
        "torso": {"rotation": lambda t, u: [6.0, math.sin(u * TAU) * 8.5, math.sin(u * TAU) * 3.5]},
        "head": {"rotation": lambda t, u: [-4.0 + math.sin(u * TAU * 2) * 1.5, -math.sin(u * TAU) * 4.5, 0]},
        "rightArm": {"rotation": lambda t, u: [math.sin(u * TAU) * 36.0 + 4.0, 0, 14.0 + abs(math.cos(u * TAU)) * 4.0]},
        "leftArm": {"rotation": lambda t, u: [-math.sin(u * TAU) * 36.0 + 4.0, 0, -14.0 - abs(math.cos(u * TAU)) * 4.0]},
        "rightLeg": {"rotation": lambda t, u: [-math.sin(u * TAU) * 34.0, 4.0, 2.5]},
        "leftLeg": {"rotation": lambda t, u: [math.sin(u * TAU) * 34.0, -4.0, -2.5]},
    })

    # 4. luffy_run — eager iconic Luffy forward sprint, bold lean, wide energetic pumping arms
    write_anim("luffy_run", 0.55, True, {
        "body": {"position": lambda t, u: [0, abs(math.sin(u * TAU)) * 2.1 - 1.2, 0],
                 "rotation": lambda t, u: [22.0, 0, math.sin(u * TAU) * 3.0]},
        "torso": {"rotation": lambda t, u: [6.0, math.sin(u * TAU) * 14.0, 0]},
        "head": {"rotation": lambda t, u: [-20.0, -math.sin(u * TAU) * 6.0, 0]},
        "rightArm": {"rotation": lambda t, u: [math.sin(u * TAU) * 68.0 - 12.0, -10.0, 22.0]},
        "leftArm": {"rotation": lambda t, u: [-math.sin(u * TAU) * 68.0 - 12.0, 10.0, -22.0]},
        "rightLeg": {"rotation": lambda t, u: [-math.sin(u * TAU) * 62.0 - 4.0, 0, 3.0]},
        "leftLeg": {"rotation": lambda t, u: [math.sin(u * TAU) * 62.0 - 4.0, 0, -3.0]},
    })

    # 5. luffy_jump — joyful tucked-knee leap, arms flung wide
    write_anim("luffy_jump", 0.80, True, {
        "body": {"rotation": lambda t, u: [10.0 + math.sin(u * TAU) * 2.0, 0, 0]},
        "head": {"rotation": lambda t, u: [-14.0, 0, 0]},
        "rightArm": {"rotation": lambda t, u: [-108.0 + math.sin(u * TAU) * 6.0, 12.0, 42.0]},
        "leftArm": {"rotation": lambda t, u: [-96.0 - math.sin(u * TAU) * 6.0, -12.0, -44.0]},
        "rightLeg": {"rotation": lambda t, u: [-54.0, 6.0, 8.0]},
        "leftLeg": {"rotation": lambda t, u: [36.0, -6.0, -6.0]},
    })

    # 6. luffy_fall — breezy open-armed drop
    write_anim("luffy_fall", 0.70, True, {
        "body": {"rotation": lambda t, u: [-12.0 + math.sin(u * TAU) * 3.0, 0, 0]},
        "head": {"rotation": lambda t, u: [16.0, 0, 0]},
        "rightArm": {"rotation": lambda t, u: [-132.0 + math.sin(u * TAU) * 10.0, 0, 56.0]},
        "leftArm": {"rotation": lambda t, u: [-132.0 - math.sin(u * TAU) * 10.0, 0, -56.0]},
        "rightLeg": {"rotation": lambda t, u: [-22.0 + math.sin(u * TAU) * 6.0, 4.0, 10.0]},
        "leftLeg": {"rotation": lambda t, u: [28.0 - math.sin(u * TAU) * 6.0, -4.0, -10.0]},
    })

    # 7-8. Gear 2 locomotion (low coiled steaming stance + razor sprint)
    write_anim("gear2_idle", 1.2, True, {
        "body": {"position": lambda t, u: [0, -2.4 + math.sin(u * TAU) * 0.45, 0],
                 "rotation": lambda t, u: [14.0, -8.0, 0]},
        "torso": {"rotation": lambda t, u: [8.0, -10.0, 0]},
        "head": {"rotation": lambda t, u: [-18.0, 14.0, 0]},
        "rightArm": {"rotation": lambda t, u: [28.0 + math.sin(u * TAU) * 3.0, 0, 20.0]},
        "leftArm": {"rotation": lambda t, u: [-48.0 - math.sin(u * TAU) * 3.0, -14.0, -18.0]},
        "rightLeg": {"rotation": lambda t, u: [-24.0, 14.0, 8.0]},
        "leftLeg": {"rotation": lambda t, u: [26.0, -14.0, -8.0]},
    })
    write_anim("gear2_run", 0.40, True, {
        "body": {"position": lambda t, u: [0, abs(math.sin(u * TAU)) * 1.4 - 2.6, 0],
                 "rotation": lambda t, u: [38.0, 0, math.sin(u * TAU) * 2.5]},
        "head": {"rotation": lambda t, u: [-34.0, 0, 0]},
        "rightArm": {"rotation": lambda t, u: [58.0 + math.sin(u * TAU) * 18.0, 0, 28.0]},
        "leftArm": {"rotation": lambda t, u: [58.0 - math.sin(u * TAU) * 18.0, 0, -28.0]},
        "rightLeg": {"rotation": lambda t, u: [-math.sin(u * TAU) * 76.0, 0, 2.0]},
        "leftLeg": {"rotation": lambda t, u: [math.sin(u * TAU) * 76.0, 0, -2.0]},
    })

    # 9-11. Gear 4 Bounce-Man (iconic rhythmic continuous bouncing hop!)
    write_anim("gear4_bounce_idle", 0.65, True, {
        "body": {"position": lambda t, u: [0, max(0.0, math.sin(u * TAU)) * 4.8 - 1.0, 0],
                 "rotation": lambda t, u: [8.0 - math.sin(u * TAU) * 6.0, 0, 0]},
        "torso": {"rotation": lambda t, u: [6.0, 0, math.sin(u * TAU) * 3.0]},
        "head": {"rotation": lambda t, u: [-8.0, 0, 0]},
        "rightArm": {"rotation": lambda t, u: [-24.0 + math.sin(u * TAU) * 14.0, 0, 42.0]},
        "leftArm": {"rotation": lambda t, u: [-24.0 + math.sin(u * TAU) * 14.0, 0, -42.0]},
        "rightLeg": {"rotation": lambda t, u: [-28.0 * max(0.0, math.sin(u * TAU)), 12.0, 14.0]},
        "leftLeg": {"rotation": lambda t, u: [-28.0 * max(0.0, math.sin(u * TAU)), -12.0, -14.0]},
    })
    write_anim("gear4_bounce_run", 0.55, True, {
        "body": {"position": lambda t, u: [0, max(0.0, math.sin(u * TAU)) * 6.2 - 1.2, 0],
                 "rotation": lambda t, u: [24.0, 0, math.sin(u * TAU) * 4.0]},
        "head": {"rotation": lambda t, u: [-20.0, 0, 0]},
        "rightArm": {"rotation": lambda t, u: [-14.0 + math.cos(u * TAU) * 32.0, 0, 46.0]},
        "leftArm": {"rotation": lambda t, u: [-14.0 - math.cos(u * TAU) * 32.0, 0, -46.0]},
        "rightLeg": {"rotation": lambda t, u: [-math.sin(u * TAU) * 48.0 - 10.0, 10.0, 12.0]},
        "leftLeg": {"rotation": lambda t, u: [math.sin(u * TAU) * 48.0 - 10.0, -10.0, -12.0]},
    })
    write_anim("gear4_bounce_jump", 0.60, True, {
        "body": {"rotation": lambda t, u: [18.0 + math.sin(u * TAU) * 4.0, 0, 0]},
        "head": {"rotation": lambda t, u: [-16.0, 0, 0]},
        "rightArm": {"rotation": lambda t, u: [18.0, 0, 52.0]},
        "leftArm": {"rotation": lambda t, u: [18.0, 0, -52.0]},
        "rightLeg": {"rotation": lambda t, u: [42.0 + math.sin(u * TAU * 2) * 16.0, 10.0, 14.0]},
        "leftLeg": {"rotation": lambda t, u: [42.0 - math.sin(u * TAU * 2) * 16.0, -10.0, -14.0]},
    })

    # 12-13. Gear 4 Snake-Man (feral sleek viper stalk & blazing dash)
    write_anim("gear4_snake_idle", 1.1, True, {
        "body": {"position": lambda t, u: [0, -2.0 + math.sin(u * TAU) * 0.5, 0],
                 "rotation": lambda t, u: [18.0, -12.0, 0]},
        "torso": {"rotation": lambda t, u: [8.0, -12.0, math.sin(u * TAU) * 2.0]},
        "head": {"rotation": lambda t, u: [-22.0, 20.0, 0]},
        "rightArm": {"rotation": lambda t, u: [-58.0 + math.sin(u * TAU) * 4.0, -22.0, 30.0]},
        "leftArm": {"rotation": lambda t, u: [-36.0 - math.sin(u * TAU) * 4.0, 18.0, -34.0]},
        "rightLeg": {"rotation": lambda t, u: [-26.0, 14.0, 8.0]},
        "leftLeg": {"rotation": lambda t, u: [28.0, -14.0, -8.0]},
    })
    write_anim("gear4_snake_run", 0.35, True, {
        "body": {"position": lambda t, u: [0, abs(math.sin(u * TAU)) * 1.5 - 2.4, 0],
                 "rotation": lambda t, u: [42.0, 0, math.sin(u * TAU) * 3.0]},
        "head": {"rotation": lambda t, u: [-38.0, 0, 0]},
        "rightArm": {"rotation": lambda t, u: [68.0, 0, 32.0]},
        "leftArm": {"rotation": lambda t, u: [68.0, 0, -32.0]},
        "rightLeg": {"rotation": lambda t, u: [-math.sin(u * TAU) * 82.0, 0, 2.0]},
        "leftLeg": {"rotation": lambda t, u: [math.sin(u * TAU) * 82.0, 0, -2.0]},
    })

    # 14-16. Gear 5 Nika (joyful buoyant floating carefree freedom!)
    write_anim("gear5_idle", 1.8, True, {
        "body": {"position": lambda t, u: [0, 2.6 + math.sin(u * TAU) * 2.0, 0],
                 "rotation": lambda t, u: [-4.0 + math.sin(u * TAU) * 4.0, math.sin(u * TAU) * 8.0, math.cos(u * TAU) * 4.5]},
        "torso": {"rotation": lambda t, u: [0, math.cos(u * TAU) * 10.0, 0]},
        "head": {"rotation": lambda t, u: [-8.0 + math.sin(u * TAU * 2) * 3.5, -math.sin(u * TAU) * 8.0, math.sin(u * TAU) * 8.0]},
        "rightArm": {"rotation": lambda t, u: [-32.0 + math.sin(u * TAU) * 24.0, 12.0, 38.0 + math.cos(u * TAU) * 12.0]},
        "leftArm": {"rotation": lambda t, u: [-32.0 - math.sin(u * TAU) * 24.0, -12.0, -38.0 - math.cos(u * TAU) * 12.0]},
        "rightLeg": {"rotation": lambda t, u: [-18.0 + math.sin(u * TAU) * 14.0, 8.0, 10.0]},
        "leftLeg": {"rotation": lambda t, u: [14.0 - math.sin(u * TAU) * 14.0, -8.0, -10.0]},
    })
    write_anim("gear5_run", 0.45, True, {
        "body": {"position": lambda t, u: [0, 2.2 + abs(math.sin(u * TAU)) * 3.0, 0],
                 "rotation": lambda t, u: [26.0, 0, math.sin(u * TAU) * 7.0]},
        "torso": {"rotation": lambda t, u: [4.0, math.sin(u * TAU) * 18.0, 0]},
        "head": {"rotation": lambda t, u: [-24.0, 0, math.sin(u * TAU) * 10.0]},
        "rightArm": {"rotation": lambda t, u: [math.sin(u * TAU) * 84.0 - 28.0, 0, 48.0]},
        "leftArm": {"rotation": lambda t, u: [-math.sin(u * TAU) * 84.0 - 28.0, 0, -48.0]},
        "rightLeg": {"rotation": lambda t, u: [-math.sin(u * TAU) * 88.0, 0, 8.0]},
        "leftLeg": {"rotation": lambda t, u: [math.sin(u * TAU) * 88.0, 0, -8.0]},
    })
    write_anim("gear5_jump", 0.70, True, {
        "body": {"position": lambda t, u: [0, 3.0, 0],
                 "rotation": lambda t, u: [-10.0 + math.sin(u * TAU) * 12.0, math.sin(u * TAU) * 16.0, math.cos(u * TAU) * 8.0]},
        "head": {"rotation": lambda t, u: [-18.0, 0, 10.0]},
        "rightArm": {"rotation": lambda t, u: [-142.0, 0, 52.0]},
        "leftArm": {"rotation": lambda t, u: [-64.0, 0, -68.0]},
        "rightLeg": {"rotation": lambda t, u: [-68.0, 12.0, 18.0]},
        "leftLeg": {"rotation": lambda t, u: [48.0, -12.0, -14.0]},
    })


def build_transformations():
    # 1. Gear 2 — iconic deep squat, right fist slams ground, blood pump x2, snap up!
    pose_seq("transform_gear2", 1.70, [
        (0.00, "in", {}),
        (0.25, "out", {
            "body": {"pos": [0, -6.2, 0], "rot": [30, 0, 0]},
            "head": {"rot": [18, 0, 0]},
            "rightArm": {"rot": [-42, 0, 12]},
            "leftArm": {"rot": [-58, 12, -26]},
            "rightLeg": {"rot": [-46, 26, 24]},
            "leftLeg": {"rot": [-46, -26, -24]},
        }),
        # Blood pump 1 (dip deeper!)
        (0.55, "in", {
            "body": {"pos": [0, -8.0, 0], "rot": [38, 0, 0]},
            "head": {"rot": [26, 0, 0]},
            "rightArm": {"rot": [-28, 0, 8]},
            "leftArm": {"rot": [-62, 14, -30]},
            "rightLeg": {"rot": [-56, 30, 28]},
            "leftLeg": {"rot": [-56, -30, -28]},
        }),
        (0.75, "sine", {
            "body": {"pos": [0, -6.4, 0], "rot": [28, 0, 0]},
            "head": {"rot": [12, 0, 0]},
            "rightArm": {"rot": [-40, 0, 12]},
            "leftArm": {"rot": [-56, 12, -26]},
            "rightLeg": {"rot": [-46, 26, 24]},
            "leftLeg": {"rot": [-46, -26, -24]},
        }),
        # Blood pump 2 (steam burst!)
        (1.00, "snap", {
            "body": {"pos": [0, -7.8, 0], "rot": [36, 0, 0]},
            "head": {"rot": [-16, 0, 0]},
            "rightArm": {"rot": [-26, 0, 10]},
            "leftArm": {"rot": [-60, 14, -32]},
            "rightLeg": {"rot": [-54, 28, 28]},
            "leftLeg": {"rot": [-54, -28, -28]},
        }),
        # Sharp low predator rise
        (1.35, "out", {
            "body": {"pos": [0, -1.8, 0], "rot": [14, -8, 0]},
            "head": {"rot": [-18, 12, 0]},
            "rightArm": {"rot": [34, 0, 26]},
            "leftArm": {"rot": [-52, -16, -20]},
            "rightLeg": {"rot": [-24, 14, 10]},
            "leftLeg": {"rot": [24, -14, -10]},
        }),
        (1.70, "sine", {
            "body": {"pos": [0, -2.0, 0], "rot": [14, -8, 0]},
            "head": {"rot": [-16, 10, 0]},
            "rightArm": {"rot": [28, 0, 20]},
            "leftArm": {"rot": [-48, -14, -18]},
            "rightLeg": {"rot": [-22, 12, 8]},
            "leftLeg": {"rot": [22, -12, -8]},
        }),
    ])

    # 2. Gear 3 — thumb to mouth, blow air into bone, whip colossal arm down!
    pose_seq("transform_gear3", 1.60, [
        (0.00, "sine", {}),
        (0.30, "sine", {
            "torso": {"rot": [-8, -18, 0]},
            "head": {"rot": [-10, 12, -6]},
            "rightArm": {"rot": [-118, 34, -28]},
            "leftArm": {"rot": [18, 0, -20]},
            "rightLeg": {"rot": [-10, 8, 8]},
            "leftLeg": {"rot": [10, -8, -8]},
        }),
        # Deep inhale & blow!
        (0.85, "in", {
            "body": {"pos": [0, -1.2, 0]},
            "torso": {"rot": [-22, -26, 6]},
            "head": {"rot": [-24, 18, -8]},
            "rightArm": {"rot": [-124, 38, -24]},
            "leftArm": {"rot": [34, 0, -34]},
            "rightLeg": {"rot": [-18, 12, 12]},
            "leftLeg": {"rot": [18, -12, -12]},
        }),
        # Heavy swing down!
        (1.18, "snap", {
            "body": {"pos": [0, -2.8, 0], "rot": [16, 18, 0]},
            "torso": {"rot": [14, 24, -8]},
            "head": {"rot": [-12, -20, 0]},
            "rightArm": {"rot": [-12, 0, 56]},
            "leftArm": {"rot": [-28, 0, -38]},
            "rightLeg": {"rot": [-26, 16, 14]},
            "leftLeg": {"rot": [26, -16, -14]},
        }),
        (1.60, "out", {}),
    ])

    # 3. Gear 4 Bounce-Man — bite forearm, inflate chest & arms, explosive wide bounce!
    pose_seq("transform_gear4_bounce", 2.10, [
        (0.00, "sine", {}),
        (0.35, "sine", {
            "torso": {"rot": [12, 10, 0]},
            "head": {"rot": [24, -14, 8]},
            "rightArm": {"rot": [-102, 42, -32]},
            "leftArm": {"rot": [-68, -24, 16]},
        }),
        # Pump massive air!
        (0.95, "in", {
            "body": {"pos": [0, -2.6, 0]},
            "torso": {"rot": [-16, 0, 0]},
            "head": {"rot": [-20, 0, 0]},
            "rightArm": {"rot": [-116, 36, -26]},
            "leftArm": {"rot": [-44, 0, -38]},
            "rightLeg": {"rot": [-24, 16, 16]},
            "leftLeg": {"rot": [-24, -16, -16]},
        }),
        # EXPLOSIVE CHEST EXPANSION & AIR HOP!
        (1.32, "snap", {
            "body": {"pos": [0, 5.2, 0], "rot": [-14, 0, 0]},
            "torso": {"rot": [-18, 0, 0]},
            "head": {"rot": [-24, 0, 0]},
            "rightArm": {"rot": [24, 0, 74]},
            "leftArm": {"rot": [24, 0, -74]},
            "rightLeg": {"rot": [-32, 18, 18]},
            "leftLeg": {"rot": [-32, -18, -18]},
        }),
        # Bounce land!
        (1.68, "back", {
            "body": {"pos": [0, -1.6, 0], "rot": [12, 0, 0]},
            "head": {"rot": [-10, 0, 0]},
            "rightArm": {"rot": [-20, 0, 44]},
            "leftArm": {"rot": [-20, 0, -44]},
            "rightLeg": {"rot": [-18, 14, 16]},
            "leftLeg": {"rot": [-18, -14, -16]},
        }),
        (2.10, "sine", {
            "body": {"pos": [0, 2.0, 0], "rot": [6, 0, 0]},
            "rightArm": {"rot": [-24, 0, 42]},
            "leftArm": {"rot": [-24, 0, -42]},
        }),
    ])

    # 4. Gear 4 Snake-Man — crisp wrist bite, tight coiled crouch, lethal stare!
    pose_seq("transform_gear4_snake", 2.00, [
        (0.00, "sine", {}),
        (0.35, "sine", {
            "body": {"pos": [0, -3.2, 0], "rot": [18, -16, 0]},
            "head": {"rot": [20, 12, -8]},
            "rightArm": {"rot": [-104, 38, -28]},
            "leftArm": {"rot": [32, 0, -24]},
            "rightLeg": {"rot": [-28, 16, 12]},
            "leftLeg": {"rot": [26, -16, -12]},
        }),
        (0.95, "in", {
            "body": {"pos": [0, -5.0, 0], "rot": [28, -20, 0]},
            "head": {"rot": [26, 18, 0]},
            "rightArm": {"rot": [-96, 44, -30]},
            "leftArm": {"rot": [-62, -18, 22]},
            "rightLeg": {"rot": [-40, 20, 16]},
            "leftLeg": {"rot": [38, -20, -16]},
        }),
        # Whip elbows taut & snap glare!
        (1.30, "snap", {
            "body": {"pos": [0, -1.8, 0], "rot": [16, -12, 0]},
            "torso": {"rot": [10, -14, 0]},
            "head": {"rot": [-24, 22, 0]},
            "rightArm": {"rot": [48, 0, 56]},
            "leftArm": {"rot": [48, 0, -56]},
            "rightLeg": {"rot": [-24, 14, 10]},
            "leftLeg": {"rot": [26, -14, -10]},
        }),
        (1.68, "back", {
            "body": {"pos": [0, -2.0, 0], "rot": [18, -12, 0]},
            "head": {"rot": [-22, 20, 0]},
            "rightArm": {"rot": [-58, -22, 30]},
            "leftArm": {"rot": [-36, 18, -34]},
        }),
        (2.00, "sine", {
            "body": {"pos": [0, -2.0, 0], "rot": [18, -12, 0]},
            "head": {"rot": [-22, 20, 0]},
            "rightArm": {"rot": [-58, -22, 30]},
            "leftArm": {"rot": [-36, 18, -34]},
        }),
    ])

    # 5. Gear 5 — Drums of Liberation! Kneel & cover brow -> 2 drum pulses -> joyous erupting laugh into float!
    pose_seq("transform_gear5", 2.60, [
        (0.00, "sine", {}),
        # Kneel bowed, hand slowly covering eyes/face
        (0.45, "sine", {
            "body": {"pos": [0, -7.2, 0], "rot": [34, 0, 0]},
            "head": {"rot": [36, 0, 0]},
            "rightArm": {"rot": [-128, 28, -24]},
            "leftArm": {"rot": [-24, 0, -26]},
            "rightLeg": {"rot": [-58, 12, 12]},
            "leftLeg": {"rot": [48, -12, -12]},
        }),
        # Drumbeat 1!
        (0.85, "sine", {
            "body": {"pos": [0, -6.2, 0], "rot": [28, 0, -4]},
            "head": {"rot": [30, 0, -6]},
            "rightArm": {"rot": [-134, 30, -20]},
            "leftArm": {"rot": [-18, 0, -32]},
            "rightLeg": {"rot": [-52, 12, 12]},
            "leftLeg": {"rot": [44, -12, -12]},
        }),
        # Drumbeat 2! (rising grin)
        (1.25, "in", {
            "body": {"pos": [0, -3.5, 0], "rot": [12, 0, 4]},
            "head": {"rot": [10, 0, 6]},
            "rightArm": {"rot": [-138, 22, -14]},
            "leftArm": {"rot": [16, 0, -36]},
            "rightLeg": {"rot": [-28, 10, 10]},
            "leftLeg": {"rot": [24, -10, -10]},
        }),
        # AWAKENING — joyous laugh flung open to the sky!
        (1.62, "snap", {
            "body": {"pos": [0, 8.5, 0], "rot": [-22, 0, 0]},
            "torso": {"rot": [-20, 0, 0]},
            "head": {"rot": [-42, 0, 8]},
            "rightArm": {"rot": [-156, 0, 68]},
            "leftArm": {"rot": [-156, 0, -68]},
            "rightLeg": {"rot": [-54, 14, 20]},
            "leftLeg": {"rot": [46, -14, -18]},
        }),
        # Joyful buoyant settle spin!
        (2.15, "out", {
            "body": {"pos": [0, 4.5, 0], "rot": [-8, 12, 5]},
            "head": {"rot": [-16, -10, 10]},
            "rightArm": {"rot": [-120, 16, 48]},
            "leftArm": {"rot": [-48, -12, -56]},
            "rightLeg": {"rot": [-32, 10, 14]},
            "leftLeg": {"rot": [24, -10, -10]},
        }),
        (2.60, "sine", {
            "body": {"pos": [0, 2.6, 0], "rot": [-4, 0, 0]},
            "head": {"rot": [-8, 0, 6]},
            "rightArm": {"rot": [-32, 12, 38]},
            "leftArm": {"rot": [-32, -12, -38]},
        }),
    ])

    # 6. transform_revert
    pose_seq("transform_revert", 0.45, [
        (0.00, "out", {"body": {"pos": [0, -1.5, 0]}, "rightArm": {"rot": [-10, 0, 26]}, "leftArm": {"rot": [-10, 0, -26]}}),
        (0.20, "sine", {"torso": {"rot": [6, 0, 0]}, "head": {"rot": [8, 0, 0]}}),
        (0.45, "out", {}),
    ])


def build_combos():
    # Helper for crisp punch/kick combo beats (0.35-0.45s so they chain fluidly at 0.30s cooldown!)
    def punch(name, length, side, wind_y, hit_y, arm_wind, arm_hit, body_pos_y=0.0, lean=16.0):
        a = "rightArm" if side == "R" else "leftArm"
        o = "leftArm" if side == "R" else "rightArm"
        pose_seq(name, length, [
            (0.00, "in", {}),
            (length * 0.22, "snap", {
                "body": {"pos": [0, body_pos_y * 0.4, 0]},
                "torso": {"rot": [-6, wind_y, 0]},
                a: {"rot": arm_wind},
                o: {"rot": [-42, 0, -24 if side == "R" else 24]},
            }),
            (length * 0.48, "back", {
                "body": {"pos": [0, body_pos_y, 0], "rot": [lean, hit_y * 0.35, 0]},
                "torso": {"rot": [10, hit_y, 0]},
                "head": {"rot": [-lean * 0.7, -hit_y * 0.4, 0]},
                a: {"rot": arm_hit},
                o: {"rot": [48, 0, -34 if side == "R" else 34]},
                "rightLeg": {"rot": [-28 if side == "R" else 24, 0, 6]},
                "leftLeg": {"rot": [24 if side == "R" else -28, 0, -6]},
            }),
            (length, "out", {}),
        ])

    def kick(name, length, side, wind_rot, hit_rot, spin_y=0.0, hop=1.8):
        lg = "rightLeg" if side == "R" else "leftLeg"
        ol = "leftLeg" if side == "R" else "rightLeg"
        pose_seq(name, length, [
            (0.00, "in", {}),
            (length * 0.22, "snap", {
                "body": {"pos": [0, hop * 0.5, 0], "rot": [6, -spin_y * 0.4, 0]},
                lg: {"rot": wind_rot},
                "rightArm": {"rot": [-24, 0, 44]},
                "leftArm": {"rot": [-24, 0, -44]},
            }),
            (length * 0.50, "back", {
                "body": {"pos": [0, hop, 0], "rot": [-18, spin_y, 14 if side == "R" else -14]},
                "torso": {"rot": [-12, spin_y * 0.5, 0]},
                "head": {"rot": [12, -spin_y * 0.5, 0]},
                lg: {"rot": hit_rot},
                ol: {"rot": [18, 0, 0]},
                "rightArm": {"rot": [-62, 0, 58]},
                "leftArm": {"rot": [-62, 0, -58]},
            }),
            (length, "out", {}),
        ])

    # BASE (4)
    punch("combo_base_1", 0.35, "R", -32, 34, [42, 0, 26], [-92, 6, 8], -0.4, 14)
    punch("combo_base_2", 0.35, "L", 34, -38, [-78, -68, -46], [-88, 36, -12], -0.4, 16)
    kick("combo_base_3", 0.40, "R", [34, 0, 18], [-86, -42, 36], -48, 2.0)
    pose_seq("combo_base_4", 0.45, [
        (0.00, "in", {}),
        (0.14, "snap", {"body": {"pos": [0, 2.8, 0], "rot": [-16, 0, 0]}, "rightArm": {"rot": [-162, 0, 24]}, "leftArm": {"rot": [-162, 0, -24]}}),
        (0.28, "back", {"body": {"pos": [0, -2.2, 0], "rot": [34, 0, 0]}, "head": {"rot": [-22, 0, 0]}, "rightArm": {"rot": [-52, 12, -8]}, "leftArm": {"rot": [-52, -12, 8]}}),
        (0.45, "out", {}),
    ])

    # GEAR 2 (4) — blazing rapid low strikes
    punch("combo_g2_1", 0.30, "R", -40, 44, [56, 0, 18], [-94, 0, 4], -2.0, 28)
    punch("combo_g2_2", 0.30, "L", 52, -56, [-86, -80, -32], [-90, 48, -18], -2.2, 26)
    kick("combo_g2_3", 0.35, "L", [48, 0, -10], [-108, 0, -14], 24, 3.4)
    pose_seq("combo_g2_4", 0.40, [
        (0.00, "snap", {"body": {"pos": [0, -2.8, 0], "rot": [36, -18, 0]}, "rightArm": {"rot": [64, 0, 32]}, "leftArm": {"rot": [64, 0, -32]}}),
        (0.20, "back", {"body": {"pos": [0, -1.6, 0], "rot": [32, 0, 0]}, "head": {"rot": [-28, 0, 0]}, "rightArm": {"rot": [-96, 8, -10]}, "leftArm": {"rot": [-96, -8, 10]}}),
        (0.40, "out", {}),
    ])

    # GEAR 3 (4) — heavy colossal swings
    punch("combo_g3_1", 0.45, "R", -58, 56, [-20, -48, 72], [-86, 44, 14], -1.8, 22)
    punch("combo_g3_2", 0.45, "L", 58, -56, [-80, 34, 24], [-86, -68, -58], -1.8, 22)
    punch("combo_g3_3", 0.45, "R", -38, 42, [34, 0, 24], [-146, 18, 16], 3.2, -16)
    pose_seq("combo_g3_4", 0.50, [
        (0.00, "in", {}),
        (0.18, "snap", {"body": {"pos": [0, 3.6, 0], "rot": [-22, -24, 0]}, "rightArm": {"rot": [-168, 0, 34]}, "leftArm": {"rot": [26, 0, -44]}}),
        (0.32, "back", {"body": {"pos": [0, -4.0, 0], "rot": [40, 26, 0]}, "head": {"rot": [-26, -20, 0]}, "rightArm": {"rot": [-36, 18, 8]}, "leftArm": {"rot": [48, 0, -42]}}),
        (0.50, "out", {}),
    ])

    # GEAR 4 BOUNCE-MAN (4) — spring-loaded cannon hits
    punch("combo_b4_1", 0.35, "R", -30, 38, [32, 0, 56], [-92, 0, 26], 2.4, 20)
    punch("combo_b4_2", 0.35, "L", 34, -44, [24, 0, -56], [-128, 22, -24], 3.2, -6)
    kick("combo_b4_3", 0.40, "R", [28, 0, 28], [-92, -60, 52], -72, 4.8)
    pose_seq("combo_b4_4", 0.45, [
        (0.00, "in", {"body": {"pos": [0, 2.0, 0]}, "rightArm": {"rot": [48, 0, 62]}, "leftArm": {"rot": [48, 0, -62]}}),
        (0.24, "back", {"body": {"pos": [0, 3.6, 0], "rot": [28, 0, 0]}, "rightArm": {"rot": [-96, 12, 18]}, "leftArm": {"rot": [-96, -12, -18]}}),
        (0.45, "out", {}),
    ])

    # GEAR 4 SNAKE-MAN (4) — razor angled ricochet strikes
    punch("combo_s4_1", 0.30, "R", -42, 48, [52, 0, 38], [-94, 24, 18], -1.4, 26)
    punch("combo_s4_2", 0.30, "L", 46, -52, [52, 0, -38], [-94, -24, -18], -1.4, 26)
    pose_seq("combo_s4_3", 0.35, [
        (0.00, "snap", {"rightArm": {"rot": [-88, -32, 48]}, "leftArm": {"rot": [-88, 32, -48]}}),
        (0.18, "back", {"body": {"rot": [24, 0, 0]}, "rightArm": {"rot": [-92, 34, -16]}, "leftArm": {"rot": [-92, -34, 16]}}),
        (0.35, "out", {}),
    ])
    punch("combo_s4_4", 0.40, "R", -68, 68, [64, 0, 44], [-96, -12, 6], 1.2, 30)

    # GEAR 5 NIKA (4) — joyful acrobatic cartoon-elastic hits!
    punch("combo_g5_1", 0.35, "R", -54, 58, [-42, -72, 64], [-92, 42, -8], 3.2, 18)
    kick("combo_g5_2", 0.35, "L", [-36, 0, -24], [-118, 48, -42], 95, 5.2)
    pose_seq("combo_g5_3", 0.40, [
        (0.00, "snap", {"body": {"pos": [0, 4.0, 0], "rot": [-20, 0, -18]}, "rightArm": {"rot": [-120, 0, 62]}, "leftArm": {"rot": [-120, 0, -62]}}),
        (0.20, "back", {"body": {"pos": [0, 5.6, 0], "rot": [-34, 180, 14]}, "rightLeg": {"rot": [-106, 0, 26]}, "leftLeg": {"rot": [48, 0, -20]}}),
        (0.40, "out", {}),
    ])
    pose_seq("combo_g5_4", 0.45, [
        (0.00, "in", {"body": {"pos": [0, -1.0, 0], "rot": [26, 0, 0]}, "rightArm": {"rot": [38, 0, 34]}, "leftArm": {"rot": [38, 0, -34]}}),
        (0.22, "back", {"body": {"pos": [0, 7.2, 0], "rot": [-22, 0, 0]}, "head": {"rot": [-28, 0, 8]}, "rightArm": {"rot": [-156, 14, 24]}, "leftArm": {"rot": [-156, -14, -24]}}),
        (0.45, "out", {}),
    ])


def build_abilities():
    def stretch_punch(name, length, side="R", wind=0.22, hold=0.58, lean=20, hop=0.0, twist=46):
        a = "rightArm" if side == "R" else "leftArm"
        o = "leftArm" if side == "R" else "rightArm"
        pose_seq(name, length, [
            (0.00, "in", {}),
            (length * wind, "snap", {
                "body": {"pos": [0, hop * 0.4, 0], "rot": [-8, -twist * 0.5, 0]},
                "torso": {"rot": [-8, -twist, 0]},
                a: {"rot": [82, 0, 38 if side == "R" else -38]},
                o: {"rot": [-54, 0, -26 if side == "R" else 26]},
            }),
            (length * (wind + 0.14), "back", {
                "body": {"pos": [0, hop, 0], "rot": [lean, twist * 0.3, 0]},
                "torso": {"rot": [12, twist, 0]},
                "head": {"rot": [-lean * 0.7, -twist * 0.5, 0]},
                a: {"rot": [-92, 0, 6 if side == "R" else -6]},
                o: {"rot": [62, 0, -38 if side == "R" else 38]},
                "rightLeg": {"rot": [-34, 12, 8]},
                "leftLeg": {"rot": [34, -12, -8]},
            }),
            (length * hold, "out", {
                "body": {"pos": [0, hop, 0], "rot": [lean, twist * 0.3, 0]},
                "torso": {"rot": [12, twist, 0]},
                "head": {"rot": [-lean * 0.7, -twist * 0.5, 0]},
                a: {"rot": [-92, 0, 6 if side == "R" else -6]},
                o: {"rot": [62, 0, -38 if side == "R" else 38]},
            }),
            (length, "out", {}),
        ])

    def twin_bazooka(name, length, wind=0.28, hold=0.62, lean=28, hop=0.0):
        pose_seq(name, length, [
            (0.00, "in", {}),
            (length * wind, "snap", {
                "body": {"pos": [0, hop * 0.3, 0], "rot": [-14, 0, 0]},
                "torso": {"rot": [-14, 0, 0]},
                "rightArm": {"rot": [88, 0, 32]},
                "leftArm": {"rot": [88, 0, -32]},
                "rightLeg": {"rot": [-22, 10, 10]},
                "leftLeg": {"rot": [22, -10, -10]},
            }),
            (length * (wind + 0.14), "back", {
                "body": {"pos": [0, hop, 0], "rot": [lean, 0, 0]},
                "torso": {"rot": [16, 0, 0]},
                "head": {"rot": [-lean * 0.75, 0, 0]},
                "rightArm": {"rot": [-92, 10, -10]},
                "leftArm": {"rot": [-92, -10, 10]},
                "rightLeg": {"rot": [-38, 12, 10]},
                "leftLeg": {"rot": [38, -12, -10]},
            }),
            (length * hold, "out", {
                "body": {"pos": [0, hop, 0], "rot": [lean, 0, 0]},
                "torso": {"rot": [16, 0, 0]},
                "head": {"rot": [-lean * 0.75, 0, 0]},
                "rightArm": {"rot": [-92, 10, -10]},
                "leftArm": {"rot": [-92, -10, 10]},
            }),
            (length, "out", {}),
        ])

    def gatling(name, length, freq=18.0, lean=24.0, wide=14.0):
        write_anim(name, length, False, {
            "body": {"rotation": lambda t, u: [lean * math.sin(min(1.0, u * 5) * math.pi * 0.5) * (1 - max(0.0, (u - 0.8) * 5)), 0, 0]},
            "torso": {"rotation": lambda t, u: [8, math.sin(u * TAU * freq * length * 0.5) * 26.0, 0]},
            "head": {"rotation": lambda t, u: [-lean * 0.65, 0, 0]},
            "rightArm": {"rotation": lambda t, u: [-88.0 + math.sin(u * TAU * freq * length) * 24.0, math.cos(u * TAU * freq * length) * 18.0, wide + math.sin(u * TAU * freq * length) * 10.0]},
            "leftArm": {"rotation": lambda t, u: [-88.0 - math.sin(u * TAU * freq * length) * 24.0, -math.cos(u * TAU * freq * length) * 18.0, -wide - math.sin(u * TAU * freq * length) * 10.0]},
            "rightLeg": {"rotation": lambda t, u: [-28.0, 12.0, 10.0]},
            "leftLeg": {"rotation": lambda t, u: [28.0, -12.0, -10.0]},
        })

    # --- BASE (5) ---
    stretch_punch("ability_pistol", 0.55, "R", 0.22, 0.60, 20, 0.0, 48)
    twin_bazooka("ability_bazooka", 0.65, 0.28, 0.62, 28, 0.0)
    gatling("ability_gatling", 0.75, 16.0, 22.0, 14.0)
    # Rifle (winding twist then violent counter-spin drill!)
    pose_seq("ability_rifle", 0.70, [
        (0.00, "in", {}),
        (0.24, "snap", {"torso": {"rot": [-10, -78, 0]}, "rightArm": {"rot": [72, 0, 62]}, "leftArm": {"rot": [-52, 22, -18]}}),
        (0.42, "back", {"body": {"rot": [26, 28, 0]}, "torso": {"rot": [16, 76, 0]}, "head": {"rot": [-20, -68, 0]}, "rightArm": {"rot": [-94, 0, 4]}, "leftArm": {"rot": [74, 0, -48]}}),
        (0.70, "out", {}),
    ])
    # Rocket (twin grab stretch -> flying forward cannonball!)
    pose_seq("ability_rocket", 0.75, [
        (0.00, "snap", {"rightArm": {"rot": [-102, 12, 22]}, "leftArm": {"rot": [-102, -12, -22]}}),
        (0.30, "sine", {"body": {"pos": [0, 3.0, 0], "rot": [68, 0, 0]}, "head": {"rot": [-56, 0, 0]}, "rightArm": {"rot": [-154, 0, 16]}, "leftArm": {"rot": [-154, 0, -16]}, "rightLeg": {"rot": [36, 0, 6]}, "leftLeg": {"rot": [36, 0, -6]}}),
        (0.75, "out", {}),
    ])

    # --- GEAR 2 (5) ---
    stretch_punch("ability_jet_pistol", 0.40, "R", 0.14, 0.56, 32, -1.6, 54)
    twin_bazooka("ability_jet_bazooka", 0.55, 0.20, 0.58, 36, -1.6)
    gatling("ability_jet_gatling", 0.70, 24.0, 30.0, 18.0)
    pose_seq("ability_jet_rocket", 0.65, [
        (0.00, "snap", {"body": {"rot": [24, 0, 0]}, "rightArm": {"rot": [-98, 0, 14]}, "leftArm": {"rot": [-98, 0, -14]}}),
        (0.24, "sine", {"body": {"pos": [0, 3.4, 0], "rot": [78, 0, 0]}, "head": {"rot": [-62, 0, 0]}, "rightArm": {"rot": [-168, 0, 10]}, "leftArm": {"rot": [-168, 0, -10]}, "rightLeg": {"rot": [44, 0, 4]}, "leftLeg": {"rot": [44, 0, -4]}}),
        (0.65, "out", {}),
    ])
    # Red Hawk — dramatic long flaming pull-back then explosive forward thrust!
    pose_seq("ability_red_hawk", 0.90, [
        (0.00, "in", {}),
        (0.34, "snap", {"body": {"pos": [0, -3.2, 0], "rot": [18, -32, 0]}, "torso": {"rot": [-6, -64, 0]}, "head": {"rot": [-16, 62, 0]}, "rightArm": {"rot": [88, 0, 42]}, "leftArm": {"rot": [-74, -18, -22]}, "rightLeg": {"rot": [-36, 18, 12]}, "leftLeg": {"rot": [38, -18, -12]}}),
        (0.50, "back", {"body": {"pos": [0, 1.0, 0], "rot": [38, 22, 0]}, "torso": {"rot": [18, 56, 0]}, "head": {"rot": [-30, -52, 0]}, "rightArm": {"rot": [-96, 0, 4]}, "leftArm": {"rot": [78, 0, -46]}}),
        (0.68, "out", {"body": {"pos": [0, 1.0, 0], "rot": [36, 20, 0]}, "torso": {"rot": [16, 52, 0]}, "rightArm": {"rot": [-96, 0, 4]}, "leftArm": {"rot": [74, 0, -42]}}),
        (0.90, "out", {}),
    ])

    # --- GEAR 3 (5) ---
    stretch_punch("ability_elephant_gun", 0.80, "R", 0.28, 0.64, 24, 1.2, 56)
    gatling("ability_elephant_gatling", 0.95, 11.0, 20.0, 28.0)
    # Giant Battle Axe — soar up raising colossal leg skyward, pause, CRASH down!
    pose_seq("ability_giant_axe", 1.05, [
        (0.00, "in", {}),
        (0.32, "sine", {"body": {"pos": [0, 7.5, 0], "rot": [-28, 0, 0]}, "head": {"rot": [22, 0, 0]}, "rightLeg": {"rot": [-138, 0, 16]}, "leftLeg": {"rot": [48, 0, -10]}, "rightArm": {"rot": [-42, 0, 62]}, "leftArm": {"rot": [-42, 0, -62]}}),
        (0.52, "snap", {"body": {"pos": [0, 8.2, 0], "rot": [-32, 0, 0]}, "head": {"rot": [28, 0, 0]}, "rightLeg": {"rot": [-148, 0, 18]}, "leftLeg": {"rot": [52, 0, -12]}, "rightArm": {"rot": [-52, 0, 68]}, "leftArm": {"rot": [-52, 0, -68]}}),
        (0.68, "back", {"body": {"pos": [0, -4.2, 0], "rot": [44, 0, 0]}, "head": {"rot": [-28, 0, 0]}, "rightLeg": {"rot": [-14, 0, 10]}, "leftLeg": {"rot": [44, 0, -14]}, "rightArm": {"rot": [58, 0, 52]}, "leftArm": {"rot": [58, 0, -52]}}),
        (1.05, "out", {}),
    ])
    twin_bazooka("ability_grizzly_magnum", 0.90, 0.32, 0.68, 32, 1.0)
    # Red Roc — leap & slam giant blazing Haki fist straight downward-forward!
    pose_seq("ability_red_roc", 1.05, [
        (0.00, "in", {}),
        (0.38, "snap", {"body": {"pos": [0, 8.0, 0], "rot": [-24, -26, 0]}, "torso": {"rot": [-18, -36, 0]}, "rightArm": {"rot": [-172, 0, 38]}, "leftArm": {"rot": [-62, 0, -48]}, "rightLeg": {"rot": [-46, 0, 14]}, "leftLeg": {"rot": [42, 0, -14]}}),
        (0.58, "back", {"body": {"pos": [0, -3.5, 0], "rot": [52, 24, 0]}, "torso": {"rot": [24, 42, 0]}, "head": {"rot": [-36, -34, 0]}, "rightArm": {"rot": [-54, 12, 6]}, "leftArm": {"rot": [72, 0, -48]}}),
        (0.80, "out", {"body": {"pos": [0, -2.8, 0], "rot": [46, 20, 0]}, "rightArm": {"rot": [-56, 10, 6]}}),
        (1.05, "out", {}),
    ])

    # --- GEAR 4 BOUNCE-MAN (6) ---
    stretch_punch("ability_kong_gun", 0.70, "R", 0.28, 0.62, 24, 2.8, 48)
    # King Kong Gun — float high, inflate monumental fist overhead, colossal dive slam!
    pose_seq("ability_king_kong_gun", 1.25, [
        (0.00, "sine", {}),
        (0.45, "sine", {"body": {"pos": [0, 9.0, 0], "rot": [-20, -28, 0]}, "torso": {"rot": [-18, -40, 0]}, "rightArm": {"rot": [-168, 0, 48]}, "leftArm": {"rot": [-112, 28, -20]}, "rightLeg": {"rot": [36, 12, 16]}, "leftLeg": {"rot": [36, -12, -16]}}),
        (0.72, "snap", {"body": {"pos": [0, 10.5, 0], "rot": [-26, -34, 0]}, "rightArm": {"rot": [-174, 0, 52]}, "leftArm": {"rot": [34, 0, -58]}}),
        (0.90, "back", {"body": {"pos": [0, -1.0, 0], "rot": [56, 28, 0]}, "torso": {"rot": [26, 46, 0]}, "head": {"rot": [-38, -32, 0]}, "rightArm": {"rot": [-62, 0, 8]}, "leftArm": {"rot": [78, 0, -52]}}),
        (1.25, "out", {}),
    ])
    gatling("ability_kong_gatling", 0.85, 13.0, 22.0, 32.0)
    twin_bazooka("ability_leo_bazooka", 0.80, 0.30, 0.66, 30, 2.4)
    stretch_punch("ability_culverin", 0.85, "R", 0.20, 0.72, 18, 2.2, 52)
    # Rhino Schneider — twin-leg airborne charging dropkick!
    pose_seq("ability_rhino_schneider", 0.80, [
        (0.00, "in", {}),
        (0.20, "snap", {"body": {"pos": [0, 5.0, 0], "rot": [-34, 0, 0]}, "rightLeg": {"rot": [58, 0, 12]}, "leftLeg": {"rot": [58, 0, -12]}, "rightArm": {"rot": [-54, 0, 58]}, "leftArm": {"rot": [-54, 0, -58]}}),
        (0.38, "back", {"body": {"pos": [0, 5.8, 0], "rot": [-68, 0, 0]}, "head": {"rot": [54, 0, 0]}, "rightLeg": {"rot": [-88, 0, 6]}, "leftLeg": {"rot": [-88, 0, -6]}, "rightArm": {"rot": [-128, 0, 48]}, "leftArm": {"rot": [-128, 0, -48]}}),
        (0.62, "out", {"body": {"pos": [0, 4.8, 0], "rot": [-64, 0, 0]}, "rightLeg": {"rot": [-86, 0, 6]}, "leftLeg": {"rot": [-86, 0, -6]}}),
        (0.80, "out", {}),
    ])

    # --- GEAR 4 SNAKE-MAN (5) ---
    stretch_punch("ability_jet_kong_gun", 0.45, "R", 0.16, 0.58, 30, 0.6, 56)
    stretch_punch("ability_jet_culverin", 0.75, "R", 0.14, 0.72, 24, 0.4, 60)
    twin_bazooka("ability_jet_leo_bazooka", 0.65, 0.20, 0.60, 36, 0.8)
    gatling("ability_jet_organ", 0.90, 26.0, 26.0, 42.0)
    pose_seq("ability_jet_king_kong_gun", 1.05, [
        (0.00, "snap", {"body": {"pos": [0, 8.0, 0], "rot": [-22, -32, 0]}, "rightArm": {"rot": [-172, 0, 48]}, "leftArm": {"rot": [38, 0, -56]}}),
        (0.45, "snap", {"body": {"pos": [0, 9.2, 0], "rot": [-28, -38, 0]}, "rightArm": {"rot": [-176, 0, 52]}}),
        (0.68, "back", {"body": {"pos": [0, 0.0, 0], "rot": [58, 32, 0]}, "head": {"rot": [-40, -34, 0]}, "rightArm": {"rot": [-64, 0, 6]}, "leftArm": {"rot": [82, 0, -50]}}),
        (1.05, "out", {}),
    ])

    # --- GEAR 5 NIKA (6) ---
    # Dawn Whip — joyful full 360-deg spinning giant rubber leg sweep!
    write_anim("ability_dawn_whip", 0.70, False, {
        "body": {
            "position": lambda t, u: [0, 4.5 + math.sin(u * math.pi) * 2.5, 0],
            "rotation": lambda t, u: [-18.0 * math.sin(u * math.pi), ease_out_cubic(u) * 360.0, 22.0 * math.sin(u * math.pi)],
        },
        "rightLeg": {"rotation": lambda t, u: [-88.0 * math.sin(min(1.0, u * 1.4) * math.pi), 0, 42.0]},
        "leftLeg": {"rotation": lambda t, u: [28.0, 0, -14.0]},
        "rightArm": {"rotation": lambda t, u: [-118.0, 0, 68.0]},
        "leftArm": {"rotation": lambda t, u: [-118.0, 0, -68.0]},
    })
    # Dawn Rocket — slingshot lean-back then blazing joyful white comet torpedo!
    pose_seq("ability_dawn_rocket", 0.80, [
        (0.00, "in", {}),
        (0.24, "snap", {"body": {"pos": [0, 3.0, 0], "rot": [44, 0, 0]}, "rightArm": {"rot": [96, 0, 34]}, "leftArm": {"rot": [96, 0, -34]}, "head": {"rot": [-34, 0, 0]}}),
        (0.42, "sine", {"body": {"pos": [0, 4.5, 0], "rot": [82, 0, 0]}, "head": {"rot": [-66, 0, 0]}, "rightArm": {"rot": [-168, 0, 12]}, "leftArm": {"rot": [72, 0, -24]}, "rightLeg": {"rot": [44, 0, 8]}, "leftLeg": {"rot": [44, 0, -8]}}),
        (0.80, "out", {}),
    ])
    # Star Gun — violent corkscrew 360 spin into massive star-popping right hook!
    write_anim("ability_star_gun", 0.85, False, {
        "body": {
            "position": lambda t, u: [0, 4.0 * math.sin(u * math.pi), 0],
            "rotation": lambda t, u: [24.0 * math.sin(u * math.pi), -ease_in_out_sine(min(1.0, u / 0.58)) * 360.0, 0],
        },
        "torso": {"rotation": lambda t, u: [14.0 * math.sin(u * math.pi), 48.0 * math.sin(u * math.pi), 0]},
        "rightArm": {"rotation": lambda t, u: [-96.0 if u > 0.35 else -48.0, 28.0 if u > 0.45 else -52.0, 42.0 if u < 0.45 else 12.0]},
        "leftArm": {"rotation": lambda t, u: [58.0, 0, -54.0]},
    })
    # Gigant — playful chest-puff inflate into towering giant stance!
    pose_seq("ability_gigant", 0.90, [
        (0.00, "in", {"body": {"pos": [0, -2.0, 0]}, "rightArm": {"rot": [-112, 32, -26]}, "leftArm": {"rot": [-112, -32, 26]}}),
        (0.45, "snap", {"body": {"pos": [0, 8.0, 0], "rot": [-18, 0, 0]}, "head": {"rot": [-28, 0, 6]}, "rightArm": {"rot": [-148, 0, 72]}, "leftArm": {"rot": [-148, 0, -72]}, "rightLeg": {"rot": [-24, 16, 18]}, "leftLeg": {"rot": [-24, -16, -18]}}),
        (0.90, "out", {}),
    ])
    # Lightning Grab — leap up, snatch sky bolt with both hands, hurl like a javelin!
    pose_seq("ability_lightning_grab", 1.05, [
        (0.00, "in", {}),
        (0.28, "sine", {"body": {"pos": [0, 9.5, 0], "rot": [-16, 0, 0]}, "head": {"rot": [-52, 0, 0]}, "rightArm": {"rot": [-174, 0, 12]}, "leftArm": {"rot": [-144, 0, -28]}}),
        (0.56, "snap", {"body": {"pos": [0, 10.5, 0], "rot": [-12, -48, 0]}, "head": {"rot": [18, 44, 0]}, "rightArm": {"rot": [-112, -52, 68]}, "leftArm": {"rot": [-82, 24, -18]}}),
        (0.76, "back", {"body": {"pos": [0, 4.0, 0], "rot": [48, 38, 0]}, "head": {"rot": [-28, -32, 0]}, "rightArm": {"rot": [-58, 22, -14]}, "leftArm": {"rot": [68, 0, -48]}}),
        (1.05, "out", {}),
    ])
    # Bajrang Gun — epic sky float holding world-shattering fist overhead, then earth-splitting slam!
    pose_seq("ability_bajrang_gun", 1.50, [
        (0.00, "sine", {}),
        (0.45, "sine", {"body": {"pos": [0, 12.0, 0], "rot": [-24, -26, 0]}, "torso": {"rot": [-20, -34, 0]}, "head": {"rot": [-32, 24, 6]}, "rightArm": {"rot": [-176, 0, 34]}, "leftArm": {"rot": [-128, 0, -56]}, "rightLeg": {"rot": [-38, 12, 18]}, "leftLeg": {"rot": [42, -12, -16]}}),
        (0.92, "snap", {"body": {"pos": [0, 14.0, 0], "rot": [-28, -32, 0]}, "torso": {"rot": [-22, -40, 0]}, "head": {"rot": [-38, 28, 8]}, "rightArm": {"rot": [-178, 0, 38]}, "leftArm": {"rot": [-134, 0, -64]}}),
        (1.14, "back", {"body": {"pos": [0, 1.5, 0], "rot": [62, 30, 0]}, "torso": {"rot": [28, 48, 0]}, "head": {"rot": [-42, -36, 0]}, "rightArm": {"rot": [-54, 0, 6]}, "leftArm": {"rot": [82, 0, -54]}}),
        (1.50, "out", {}),
    ])


def main():
    build_locomotion()
    build_transformations()
    build_combos()
    build_abilities()
    count = len(list(OUT.glob("*.json")))
    print(f"Generated {count} PlayerAnimator 1.8.0 animations in {OUT}")


if __name__ == "__main__":
    main()
