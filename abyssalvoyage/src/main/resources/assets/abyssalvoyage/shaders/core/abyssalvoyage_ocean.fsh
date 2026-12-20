#version 150
uniform vec4 ColorModulator;
uniform float AbyssalVoyageTime;
uniform float WindStrength;
uniform float TsunamiAlert;

in vec4 vertexColor;
in vec2 texCoord0;
in float waveDist;

out vec4 fragColor;

void main() {
    float ripple = sin(texCoord0.x * 12.566 + AbyssalVoyageTime * 2.4) * cos(texCoord0.y * 12.566 - AbyssalVoyageTime * 1.9);
    float sheen = clamp(0.06 * WindStrength + 0.08 * ripple, -0.05, 0.25);
    vec3 col = vertexColor.rgb + vec3(sheen * 0.55, sheen * 0.85, sheen * 1.15);
    col = mix(col, col * vec3(0.75, 0.90, 1.15) + vec3(0.08, 0.14, 0.20), TsunamiAlert * 0.35);
    float fade = clamp(1.0 - waveDist / 68.0, 0.0, 1.0);
    fragColor = vec4(col, vertexColor.a * fade) * ColorModulator;
}
