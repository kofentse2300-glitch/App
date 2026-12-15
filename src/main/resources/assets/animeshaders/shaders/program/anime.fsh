#version 150

// Anime Shaders - post process: cel bands, ink outlines, bloom, colour grade,
// wind streaks, drifting petals, vignette.

uniform sampler2D DiffuseSampler;
uniform sampler2D DiffuseDepthSampler;

uniform vec2 OutSize;
uniform float WindTime;   // seconds
uniform float WindX;      // screen-space wind direction (x right, y up)
uniform float WindY;
uniform float WindPower;  // 0..~2
uniform float Far;
uniform float Outline;
uniform float CelBands;
uniform float Saturation;
uniform float Glow;
uniform float Streaks;
uniform float Petals;
uniform float Posterize;
uniform float Paint;

in vec2 texCoord;
out vec4 fragColor;

float luma(vec3 c) { return dot(c, vec3(0.299, 0.587, 0.114)); }

float linDepth(float d) {
    float n = 0.05;
    float z = d * 2.0 - 1.0;
    return 2.0 * n * Far / (Far + n - z * (Far - n));
}

float hash11(float p) {
    p = fract(p * 0.1031);
    p *= p + 33.33;
    p *= p + p;
    return fract(p);
}

float hash21(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float depthAt(vec2 uv) { return linDepth(texture(DiffuseDepthSampler, uv).r); }

// Long thin tapered "wind lines" streaming along the wind direction.
float windStreaks(vec2 p, vec2 dir) {
    vec2 perp = vec2(-dir.y, dir.x);
    float u = dot(p, dir);
    float v = dot(p, perp);
    float acc = 0.0;
    for (int layer = 0; layer < 3; layer++) {
        float fl = float(layer);
        float vv = v + 0.014 * sin(u * 7.0 + WindTime * 2.0 + fl * 2.1);
        float lane = vv * (16.0 + fl * 9.0) + fl * 17.3;
        float id = floor(lane);
        float lf = fract(lane) - 0.5;
        float h = hash11(id + fl * 31.7);
        float speed = (0.45 + 0.4 * h + 0.25 * fl) * (0.6 + WindPower);
        float len = 0.25 + 0.5 * hash11(id * 1.7 + 3.1);
        float period = 1.7 + 2.0 * hash11(id * 2.3 + 7.7);
        float ph = (u - WindTime * speed) / period + h;
        float pos = fract(ph);
        float pass = floor(ph);
        float present = step(0.64, hash11(id * 7.13 + pass * 3.77 + fl));
        float s = pos * period / len;
        float body = smoothstep(0.0, 0.18, s) * (1.0 - smoothstep(0.5, 1.0, s)) * step(s, 1.0);
        float thick = 0.05 + 0.05 * hash11(id * 5.1);
        float line = 1.0 - smoothstep(0.0, thick, abs(lf));
        acc += present * body * line;
    }
    return clamp(acc, 0.0, 1.0);
}

// Pink petals tumbling along with the wind. Returns rgb in xyz, coverage in w.
vec4 windPetals(vec2 p, vec2 dir) {
    vec4 outc = vec4(0.0);
    for (int layer = 0; layer < 2; layer++) {
        float fl = float(layer);
        vec2 q = p * (7.0 + fl * 5.0);
        vec2 drift = dir * (1.1 + 0.6 * fl) * (0.6 + WindPower) + vec2(0.0, -0.22);
        q -= drift * WindTime;
        vec2 cell = floor(q);
        vec2 f = fract(q) - 0.5;
        float h = hash21(cell + fl * 13.1);
        if (h > 0.3) continue;
        vec2 off = (vec2(hash21(cell + 1.7), hash21(cell + 8.3)) - 0.5) * 0.5;
        vec2 d = f - off;
        float ang = hash21(cell + 4.4) * 6.2831 + WindTime * (1.0 + h * 6.0);
        mat2 r = mat2(cos(ang), -sin(ang), sin(ang), cos(ang));
        d = r * d;
        d.y *= 1.0 + 0.7 * sin(WindTime * 3.0 + h * 40.0);
        float shape = 1.0 - smoothstep(0.07, 0.1, length(d * vec2(1.0, 2.4)));
        vec3 col = mix(vec3(1.0, 0.70, 0.82), vec3(1.0, 0.92, 0.95), hash21(cell + 2.2));
        float a = shape * (0.85 - 0.25 * fl);
        outc.rgb = mix(outc.rgb, col, a);
        outc.a = max(outc.a, a);
    }
    return outc;
}

void main() {
    vec2 uv = texCoord;
    vec2 px = 1.0 / OutSize;
    float res = max(1.0, OutSize.y / 720.0);

    vec3 centre = texture(DiffuseSampler, uv).rgb;
    float d0 = texture(DiffuseDepthSampler, uv).r;
    bool sky = d0 >= 0.99999;

    // ---- painted look: smooth away pixel noise, then flatten colours into a few tones ----
    vec2 b = px * res * 1.2;
    vec3 blur = (centre * 2.0
               + texture(DiffuseSampler, uv + vec2( b.x,  b.y)).rgb
               + texture(DiffuseSampler, uv + vec2(-b.x,  b.y)).rgb
               + texture(DiffuseSampler, uv + vec2( b.x, -b.y)).rgb
               + texture(DiffuseSampler, uv + vec2(-b.x, -b.y)).rgb) / 6.0;
    vec3 c = mix(centre, blur, 0.5 * Paint);
    vec3 fc = c * Posterize;
    vec3 pq = (floor(fc) + smoothstep(0.3, 0.7, fract(fc))) / Posterize;
    c = mix(c, pq, sky ? Paint * 0.4 : Paint);

    // ---- cel shading: strong, soft-edged brightness bands ----
    float l = luma(c);
    float f = l * CelBands;
    float stepped = (floor(f) + smoothstep(0.38, 0.62, fract(f))) / CelBands;
    float k = (stepped + 0.03) / (l + 0.03);
    c *= mix(1.0, k, sky ? 0.25 : 0.8);

    // ---- colour grade: vivid, warm highlights, cool shadows ----
    float l2 = luma(c);
    c = mix(vec3(l2), c, Saturation * (sky ? 1.12 : 1.0));
    c *= mix(vec3(0.86, 0.92, 1.12), vec3(1.07, 1.02, 0.93), smoothstep(0.15, 0.75, l2));
    c = pow(max(c, vec3(0.0)), vec3(0.94));

    // ---- bloom: one ring of taps, bright parts only ----
    vec3 g = vec3(0.0);
    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.785398;
        g += max(texture(DiffuseSampler, uv + vec2(cos(a), sin(a)) * px * 7.0 * res).rgb - 0.75, 0.0);
    }
    c += g * (Glow * 0.3);

    // ---- ink outlines: only real silhouettes (nearer surface in front of a farther one) ----
    if (Outline > 0.0) {
        float dC = linDepth(d0);
        vec2 o = px * res;
        float dL = depthAt(uv - vec2(o.x, 0.0));
        float dR = depthAt(uv + vec2(o.x, 0.0));
        float dU = depthAt(uv + vec2(0.0, o.y));
        float dD = depthAt(uv - vec2(0.0, o.y));
        float scale = max(dC, 1.0);
        float jump = (max(max(dL, dR), max(dU, dD)) - dC) / scale;
        float lap = (abs(dL + dR - 2.0 * dC) + abs(dU + dD - 2.0 * dC)) / scale;
        float edge = smoothstep(0.10, 0.28, min(jump, lap));
        edge *= 1.0 - smoothstep(24.0, 70.0, dC);   // blocks: no ink on distant terrain
        c = mix(c, vec3(0.13, 0.08, 0.14), clamp(edge * Outline, 0.0, 1.0) * 0.8);
    }

    // ---- wind overlays ----
    vec2 aspect = vec2(OutSize.x / OutSize.y, 1.0);
    vec2 p = (uv - 0.5) * aspect;
    vec2 wdir = normalize(vec2(WindX, WindY) + vec2(1e-4));
    float lit = 0.35 + 0.65 * smoothstep(0.05, 0.5, l);

    if (Streaks > 0.0) {
        float s = windStreaks(p, wdir);
        c = mix(c, vec3(0.96, 1.0, 1.0), s * 0.5 * Streaks * clamp(WindPower, 0.0, 1.0) * lit);
    }
    if (Petals > 0.0) {
        vec4 pt = windPetals(p, wdir);
        c = mix(c, pt.rgb, pt.a * 0.9 * Petals * lit);
    }

    // ---- vignette ----
    float vig = smoothstep(1.15, 0.35, length(p * vec2(0.9, 1.0)));
    c *= mix(0.86, 1.0, vig);

    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
