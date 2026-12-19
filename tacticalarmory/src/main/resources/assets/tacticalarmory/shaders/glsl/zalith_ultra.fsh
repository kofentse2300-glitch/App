#version 120
uniform sampler2D uDiffuse;
uniform float uExposure;
uniform float uContrast;
uniform float uSaturation;
uniform float uVignette;
uniform float uFlash;
varying vec2 vTexCoord;

void main() {
    // ZERO extra taps: single texture fetch for maximum FPS on Zalith Launcher!
    vec3 col = texture2D(uDiffuse, vTexCoord).rgb * (uExposure + uFlash * 0.25);

    // Warm sun / cool shadow split grade
    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    col *= mix(vec3(0.94, 0.98, 1.06), vec3(1.07, 1.02, 0.93), smoothstep(0.14, 0.86, luma));

    // Fast ACES filmic tone map
    col = clamp((col * (2.51 * col + 0.03)) / (col * (2.43 * col + 0.59) + 0.14), 0.0, 1.0);
    col = clamp((col - 0.5) * uContrast + 0.5, 0.0, 1.0);

    float pLuma = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(vec3(pLuma), col, uSaturation);

    vec2 uv = vTexCoord * 2.0 - 1.0;
    col *= clamp(1.0 - dot(uv, uv) * uVignette * 0.30, 0.48, 1.0);

    gl_FragColor = vec4(col, 1.0);
}
