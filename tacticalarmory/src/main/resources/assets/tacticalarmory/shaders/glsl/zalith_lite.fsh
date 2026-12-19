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

vec3 acesToneMap(vec3 x) {
    float a = 2.51;
    float b = 0.03;
    float c = 2.43;
    float d = 0.59;
    float e = 0.14;
    return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
}

void main() {
    vec3 col = texture2D(uDiffuse, vTexCoord).rgb;

    // Fast 4-tap diagonal bloom optimized for Zalith Launcher mobile GPUs
    vec2 o = uTexelSize * 2.5;
    vec3 b0 = texture2D(uDiffuse, vTexCoord + vec2( o.x,  o.y)).rgb;
    vec3 b1 = texture2D(uDiffuse, vTexCoord + vec2(-o.x,  o.y)).rgb;
    vec3 b2 = texture2D(uDiffuse, vTexCoord + vec2( o.x, -o.y)).rgb;
    vec3 b3 = texture2D(uDiffuse, vTexCoord + vec2(-o.x, -o.y)).rgb;
    vec3 blur = (b0 + b1 + b2 + b3) * 0.25;
    float bLuma = dot(blur, vec3(0.2126, 0.7152, 0.0722));
    float bloomMask = smoothstep(0.68, 1.05, bLuma);
    col += blur * bloomMask * uBloom * 0.55;

    // Dynamic muzzle flash exposure boost
    col *= (uExposure + uFlash * 0.28);

    // Subtle warm sun / cool shadow split grading
    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    vec3 shadows = vec3(0.95, 0.99, 1.06);
    vec3 highlights = vec3(1.06, 1.01, 0.94);
    col *= mix(shadows, highlights, smoothstep(0.15, 0.85, luma));

    // Filmic tone curve + crisp contrast
    col = acesToneMap(col);
    col = clamp((col - 0.5) * uContrast + 0.5, 0.0, 1.0);

    // Saturation
    float postLuma = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(vec3(postLuma), col, uSaturation);

    // Soft lens vignette
    vec2 uv = vTexCoord * 2.0 - 1.0;
    float vig = 1.0 - dot(uv * vec2(0.85, 0.95), uv * vec2(0.85, 0.95)) * uVignette * 0.35;
    col *= clamp(vig, 0.45, 1.0);

    gl_FragColor = vec4(col, 1.0);
}
