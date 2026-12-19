#version 120
uniform sampler2D uDiffuse;
uniform vec2 uTexelSize;
uniform float uExposure;
uniform float uContrast;
uniform float uSaturation;
uniform float uBloom;
uniform float uVignette;
uniform float uFlash;
uniform float uTime;
varying vec2 vTexCoord;

void main() {
    vec3 col = texture2D(uDiffuse, vTexCoord).rgb;
    float luma = dot(col, vec3(0.299, 0.587, 0.114));

    // Amplified night-vision phosphor curve
    float boosted = pow(clamp(luma * (1.8 + uExposure * 0.8 + uFlash * 1.1), 0.0, 1.0), 0.72);
    boosted = clamp((boosted - 0.45) * uContrast + 0.45, 0.0, 1.0);

    // Subtle phosphor grain & scanline
    float noise = fract(sin(dot(vTexCoord * 420.0 + uTime * 3.1, vec2(12.9898, 78.233))) * 43758.5453);
    float scan = 0.96 + 0.04 * sin(vTexCoord.y * 540.0);
    vec3 phosphor = vec3(0.18, 1.05, 0.42) * boosted * scan + (noise - 0.5) * 0.035;

    // Strong circular NVG tube vignette
    vec2 uv = vTexCoord * 2.0 - 1.0;
    float tube = 1.0 - smoothstep(0.68, 1.08, length(uv * vec2(0.92, 1.0)));
    phosphor *= mix(0.22, 1.0, tube);

    gl_FragColor = vec4(clamp(phosphor, 0.0, 1.0), 1.0);
}
