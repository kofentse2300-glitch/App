#version 150

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform vec4 Grid;   // .w = time seconds
uniform vec4 Sun;    // xyz = direction to the sun, w = daylight 0..1
uniform vec4 Sky;    // rgb = sky colour, w = rain/storm 0..1
uniform vec4 Tint;   // foam intensity, brightness, tsunami alert, unused

uniform vec4 Hull;     // nearest ship: centre x, z, cos, sin
uniform vec4 HullSize; // half width, half length (0 = no ship), unused

in vec3 vRel;
in vec2 vSlope;
in float vHeight;
in vec2 vWorldXZ;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float vnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x),
               mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

void main() {
    if (HullSize.x > 0.0) {
        vec2 d = vWorldXZ - Hull.xy;
        vec2 local = vec2(d.x * Hull.z - d.y * Hull.w, d.x * Hull.w + d.y * Hull.z);
        if (abs(local.x) < HullSize.x && abs(local.y) < HullSize.y) discard;
    }
    float dist = max(length(vRel), 0.001);
    vec3 V = -vRel / dist;
    bool under = vRel.y > 0.0;

    vec3 N = normalize(vec3(-vSlope.x, 1.0, -vSlope.y));
    vec2 uv = vWorldXZ * 0.35 + vec2(Grid.w * 0.07, Grid.w * 0.05);
    float n1 = vnoise(uv) - 0.5;
    float n2 = vnoise(uv * 2.3 + 7.0) - 0.5;
    N = normalize(N + vec3(n1, 0.0, n2) * 0.16);
    if (under) N = -N;

    float ndv = clamp(dot(N, V), 0.0, 1.0);
    float fres = 0.03 + 0.97 * pow(1.0 - ndv, 5.0);
    vec3 R = reflect(-V, N);
    vec3 skyCol = mix(FogColor.rgb, Sky.rgb, clamp(R.y * 1.4, 0.0, 1.0));

    float day = Sun.w;
    vec3 deep = vec3(0.015, 0.09, 0.19);
    vec3 shallow = vec3(0.05, 0.30, 0.42);
    float depthMix = clamp(0.35 + vHeight * 0.10 + ndv * 0.35, 0.0, 1.0);
    vec3 water = mix(deep, shallow, depthMix) * (0.30 + 0.70 * day) * Tint.y;
    vec3 col = mix(water, skyCol, fres);

    float glint = pow(max(dot(R, normalize(Sun.xyz)), 0.0), 220.0) * day * (1.0 - Sky.w) * 2.2;
    col += vec3(1.0, 0.93, 0.78) * glint;

    float crest = smoothstep(0.35, 1.1, length(vSlope)) * 0.8 + smoothstep(1.6, 3.2, vHeight) * 0.5;
    float foam = clamp(crest * (0.55 + vnoise(vWorldXZ * 0.9 + Grid.w * 0.4)) * Tint.x, 0.0, 1.0);
    col = mix(col, vec3(0.92, 0.97, 1.0) * (0.45 + 0.55 * day), foam);

    float alpha = clamp(mix(0.80, 0.97, fres) + foam * 0.2, 0.0, 1.0);
    if (under) {
        col = mix(col, vec3(0.02, 0.18, 0.24) * (0.4 + 0.6 * day), 0.55);
        alpha = 0.55;
    }
    col = mix(col, col * vec3(1.08, 0.88, 0.88), Tint.z * 0.35);

    float fade = clamp((FogEnd - dist) / max(FogEnd - FogStart, 0.001), 0.0, 1.0);
    col = mix(FogColor.rgb, col, fade);
    fragColor = vec4(col, alpha) * ColorModulator;
}
