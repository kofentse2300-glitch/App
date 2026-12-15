#version 150

uniform sampler2D DiffuseSampler;

uniform float Glow;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

void main() {
    vec3 c = texture(DiffuseSampler, texCoord).rgb;
    vec3 sum = vec3(0.0);
    float total = 0.0;
    for (int i = -3; i <= 3; i++) {
        for (int j = -3; j <= 3; j++) {
            float wgt = 1.0 / (1.0 + float(i * i + j * j));
            vec3 s = texture(DiffuseSampler, texCoord + oneTexel * vec2(float(i), float(j)) * 3.0).rgb;
            float bright = max(max(s.r, s.g), s.b);
            sum += s * smoothstep(0.55, 1.0, bright) * wgt;
            total += wgt;
        }
    }
    vec3 bloom = sum / total * Glow;
    vec3 outc = c + bloom;
    outc = mix(outc, outc * vec3(1.06, 0.98, 1.08), 0.5);
    fragColor = vec4(outc, 1.0);
}
