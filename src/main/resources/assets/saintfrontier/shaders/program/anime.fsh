#version 150

uniform sampler2D DiffuseSampler;

uniform float Levels;
uniform float EdgeStrength;
uniform float Saturation;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

float luma(vec3 c) {
    return dot(c, vec3(0.299, 0.587, 0.114));
}

void main() {
    vec3 c = texture(DiffuseSampler, texCoord).rgb;
    vec3 cu = texture(DiffuseSampler, texCoord + oneTexel * vec2(0.0, -1.0)).rgb;
    vec3 cd = texture(DiffuseSampler, texCoord + oneTexel * vec2(0.0, 1.0)).rgb;
    vec3 cl = texture(DiffuseSampler, texCoord + oneTexel * vec2(-1.0, 0.0)).rgb;
    vec3 cr = texture(DiffuseSampler, texCoord + oneTexel * vec2(1.0, 0.0)).rgb;

    // smoothed brightness: soft cel bands without texture grain
    float L = (luma(c) * 4.0 + luma(cu) + luma(cd) + luma(cl) + luma(cr)) / 8.0;
    float x = L * Levels;
    float f = floor(x);
    float q = (f + smoothstep(0.3, 0.7, fract(x))) / Levels;
    float shade = clamp(q / max(L, 0.02), 0.7, 1.45);
    vec3 cel = c * mix(1.0, shade, 0.55);

    // vibrance: dull colours get boosted most
    float g = luma(cel);
    float sat = max(cel.r, max(cel.g, cel.b)) - min(cel.r, min(cel.g, cel.b));
    cel = mix(vec3(g), cel, 1.0 + Saturation * (1.0 - sat));
    cel = pow(clamp(cel, 0.0, 1.0), vec3(0.9)) * 1.07;
    cel *= vec3(1.03, 1.0, 0.97);

    // thin ink lines only on strong silhouettes
    float tl = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2(-1.0, -1.0)).rgb);
    float tr = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2(1.0, -1.0)).rgb);
    float bl = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2(-1.0, 1.0)).rgb);
    float br = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2(1.0, 1.0)).rgb);
    float gx = -tl - 2.0 * luma(cl) - bl + tr + 2.0 * luma(cr) + br;
    float gy = -tl - 2.0 * luma(cu) - tr + bl + 2.0 * luma(cd) + br;
    float edge = smoothstep(0.75, 1.4, length(vec2(gx, gy)) * EdgeStrength);

    vec3 ink = cel * 0.3;
    fragColor = vec4(mix(cel, ink, edge * 0.7), 1.0);
}
