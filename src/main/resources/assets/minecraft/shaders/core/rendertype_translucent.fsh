#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform vec4 AnimeWind; // z > 0 enables the anime water, w = time (radians, wraps at 20*PI)

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in vec4 normal;
in vec3 localPos;

out vec4 fragColor;

void main() {
    vec4 tex = texture(Sampler0, texCoord0);
    vec4 color = tex * vertexColor * ColorModulator;

    // water is the blue-dominant translucent surface
    float water = smoothstep(1.2, 1.7, color.b / (color.r + 0.02));
    if (water > 0.0 && AnimeWind.z > 0.0) {
        float tl = dot(tex.rgb, vec3(0.299, 0.587, 0.114));
        float v = smoothstep(0.28, 0.72, tl) * 3.0;
        float q = clamp((floor(v) + smoothstep(0.4, 0.6, fract(v))) / 3.0, 0.0, 1.0); // 3 flat tones
        float lightB = clamp(dot(vertexColor.rgb, vec3(0.299, 0.587, 0.114)) * 2.4, 0.18, 1.0);
        vec3 toon = mix(vec3(0.07, 0.38, 0.86), vec3(0.30, 0.80, 1.0), q) * lightB;

        // drawn-on wave lines that ripple along the surface
        float k = 6.28318530718 / 16.0;
        float t = AnimeWind.w;
        float warp = sin(localPos.z * k * 2.0 + t * 1.2) * 1.1 + sin(localPos.x * k * 3.0 - t * 0.8) * 0.6;
        float ln = sin(localPos.x * k * 3.0 + localPos.z * k + warp + t * 1.6);
        float lines = smoothstep(0.86, 0.9, ln) * (1.0 - smoothstep(0.93, 0.98, ln));
        toon = mix(toon, vec3(0.95, 1.0, 1.0) * lightB, lines * 0.85);

        color.rgb = mix(color.rgb, toon, water * 0.92);
        color.a = mix(color.a, max(color.a, 0.8), water);
    }
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
