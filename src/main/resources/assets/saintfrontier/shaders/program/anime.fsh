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

    // Sobel edge detection on brightness: ink outlines
    float tl = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2(-1.0, -1.0)).rgb);
    float t  = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2( 0.0, -1.0)).rgb);
    float tr = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2( 1.0, -1.0)).rgb);
    float l  = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2(-1.0,  0.0)).rgb);
    float r  = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2( 1.0,  0.0)).rgb);
    float bl = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2(-1.0,  1.0)).rgb);
    float b  = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2( 0.0,  1.0)).rgb);
    float br = luma(texture(DiffuseSampler, texCoord + oneTexel * vec2( 1.0,  1.0)).rgb);
    float gx = -tl - 2.0 * l - bl + tr + 2.0 * r + br;
    float gy = -tl - 2.0 * t - tr + bl + 2.0 * b + br;
    float edge = smoothstep(0.35, 0.8, length(vec2(gx, gy)) * EdgeStrength);

    // cel shading: posterise the brightness but keep the hue
    float y = luma(c);
    float q = floor(y * Levels + 0.5) / Levels;
    vec3 cel = c * (q / max(y, 0.001));
    cel = mix(cel, c, 0.35);

    // vivid anime colour
    float g = luma(cel);
    cel = mix(vec3(g), cel, Saturation);
    cel *= vec3(1.04, 1.01, 0.97);

    vec3 ink = vec3(0.07, 0.05, 0.12);
    fragColor = vec4(mix(cel, ink, edge * 0.85), 1.0);
}
