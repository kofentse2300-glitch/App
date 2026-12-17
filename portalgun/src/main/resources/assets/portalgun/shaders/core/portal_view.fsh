#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;

in vec4 vClipPos;
in vec4 vRimColor;
in vec2 vLocalUv;

out vec4 fragColor;

void main() {
    float invW = 1.0 / max(vClipPos.w, 0.0001);
    vec2 screenUv = vClipPos.xy * invW * 0.5 + 0.5;
    // Slight feather right at the outer 7% of the oval into the glowing energy rim;
    // the inner 93% is 100% crystal-clear unmodified view of the other side!
    float radial = length(vLocalUv);
    if (radial > 1.0) {
        discard;
    }
    vec4 sceneColor = texture(Sampler0, clamp(screenUv, vec2(0.001), vec2(0.999)));
    float rimMix = smoothstep(0.91, 1.0, radial) * 0.72;
    vec3 outRgb = mix(sceneColor.rgb, vRimColor.rgb, rimMix) * ColorModulator.rgb;
    float alpha = (1.0 - smoothstep(0.98, 1.0, radial)) * vRimColor.a * ColorModulator.a;
    fragColor = vec4(outRgb, alpha);
}
