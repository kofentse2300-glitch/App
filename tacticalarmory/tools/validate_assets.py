import json, os, sys

errors = []
root = "src/main/resources"
required = [
    "META-INF/mods.toml",
    "pack.mcmeta",
    "tacticalarmory.mixins.json",
    "tacticalarmory_logo.png",
    "assets/tacticalarmory/lang/en_us.json",
    "assets/tacticalarmory/textures/entity/dent_crater.png",
    "assets/tacticalarmory/shaders/glsl/tactical_post.vsh",
    "assets/tacticalarmory/shaders/glsl/zalith_ultra.fsh",
    "assets/tacticalarmory/shaders/glsl/cinematic.fsh",
    "assets/tacticalarmory/shaders/glsl/tactical_night.fsh",
]
for rel in required:
    p = os.path.join(root, rel)
    if not os.path.isfile(p):
        errors.append(f"Missing required asset: {p}")

for dirpath, _, filenames in os.walk(root):
    for fn in filenames:
        full = os.path.join(dirpath, fn)
        if fn.endswith(".json"):
            try:
                with open(full, "r", encoding="utf-8") as f:
                    json.load(f)
            except Exception as e:
                errors.append(f"Invalid JSON {full}: {e}")
        elif fn.endswith(".png"):
            with open(full, "rb") as f:
                sig = f.read(8)
            if sig != b"\x89PNG\r\n\x1a\n":
                errors.append(f"Invalid PNG signature {full}")
        elif fn.endswith((".vsh", ".fsh")):
            with open(full, "r", encoding="utf-8") as f:
                src = f.read()
            if "#version 120" not in src:
                errors.append(f"Shader {full} must declare #version 120 for Zalith compatibility")
            if "main()" not in src:
                errors.append(f"Shader {full} missing main()")

# STRICT SERVER SAFETY CHECK: no top-level client imports in common/server packages!
java_root = "src/main/java/com/tacticalarmory"
for dirpath, _, filenames in os.walk(java_root):
    rel_dir = os.path.relpath(dirpath, java_root).replace("\\", "/")
    if rel_dir.startswith("client") or rel_dir.startswith("mixin"):
        continue
    for fn in filenames:
        if not fn.endswith(".java"):
            continue
        full = os.path.join(dirpath, fn)
        with open(full, "r", encoding="utf-8") as f:
            for lineno, line in enumerate(f, 1):
                if line.startswith("import com.tacticalarmory.client.") or line.startswith("import net.minecraft.client."):
                    errors.append(f"SERVER CRASH RISK: top-level client import in {full}:{lineno}: {line.strip()}")

with open(os.path.join(root, "tacticalarmory.mixins.json"), "r", encoding="utf-8") as f:
    mix = json.load(f)
pkg = mix["package"].replace(".", "/")
for section in ("mixins", "client", "server"):
    for cls in mix.get(section, []):
        java_path = os.path.join("src/main/java", pkg, cls.replace(".", "/") + ".java")
        if not os.path.isfile(java_path):
            errors.append(f"Mixin class missing: {java_path}")

if errors:
    for e in errors:
        print("ERROR:", e)
    sys.exit(1)
print("OK: All JSON, PNG, shader GLSL, mixin refs, and STRICT server-side safety checks validated.")
