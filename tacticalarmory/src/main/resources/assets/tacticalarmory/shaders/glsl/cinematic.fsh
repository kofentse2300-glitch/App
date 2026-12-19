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
uniform float uDayTime;
uniform float uRain;
uniform float uUnderWater;
varying vec2 vTexCoord;

vec3 acesFilm(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

void main() {
    // Subtle realistic optical edge chromatic aberration
    vec2 dir = vTexCoord - 0.5;
    vec2 ca = dir * 0.0022;
    vec3 col = vec3(
        texture2D(uDiffuse, vTexCoord + ca).r,
        texture2D(uDiffuse, vTexCoord).g,
        texture2D(uDiffuse, vTexCoord - ca).b
    );

    // Crisp micro-contrast sharpening
    vec2 px = uTexelSize;
    vec3 sharpBlur = (
        texture2D(uDiffuse, vTexCoord + vec2( px.x, 0.0)).rgb +
        texture2D(uDiffuse, vTexCoord - vec2( px.x, 0.0)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2(0.0,  px.y)).rgb +
        texture2D(uDiffuse, vTexCoord - vec2(0.0,  px.y)).rgb
    ) * 0.25;
    col = clamp(col + (col - sharpBlur) * 0.42, 0.0, 2.0);

    // Smooth 8-tap golden-hour bloom for sunlight, torches, lava & optics
    vec2 o = uTexelSize * 3.2;
    vec3 bloom = (
        texture2D(uDiffuse, vTexCoord + vec2( o.x,  o.y)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2(-o.x,  o.y)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2( o.x, -o.y)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2(-o.x, -o.y)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2( o.x * 1.6, 0.0)).rgb +
        texture2D(uDiffuse, vTexCoord - vec2( o.x * 1.6, 0.0)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2(0.0,  o.y * 1.6)).rgb +
        texture2D(uDiffuse, vTexCoord - vec2(0.0,  o.y * 1.6)).rgb
    ) * 0.125;
    float bl = dot(bloom, vec3(0.2126, 0.7152, 0.0722));
    col += bloom * smoothstep(0.54, 1.05, bl) * (0.45 + uBloom * 0.75);

    // Time-of-day cinematic color grading
    float sunsetFactor = clamp(1.0 - abs(uDayTime - 0.5) * 3.0, 0.0, 1.0);
    float nightFactor = clamp(1.0 - uDayTime * 2.2, 0.0, 1.0);
    float luma = dot(col, vec3(0.299, 0.587, 0.114));

    vec3 grade = mix(vec3(0.88, 0.95, 1.12), vec3(1.13, 1.03, 0.90), smoothstep(0.12, 0.88, luma));
    grade = mix(grade, vec3(1.26, 0.92, 0.72), sunsetFactor * 0.62);
    grade = mix(grade, mix(vec3(0.72, 0.86, 1.20), vec3(1.18, 0.94, 0.72), smoothstep(0.55, 0.95, luma)), nightFactor * 0.68);
    grade = mix(grade, vec3(0.84, 0.93, 1.05), uRain * 0.48);
    grade = mix(grade, vec3(0.50, 0.90, 1.08), uUnderWater * 0.68);

    // Soft sun-shaft atmospheric horizon scatter
    float horizon = exp(-abs(vTexCoord.y - 0.54) * 4.5);
    vec3 skyGlow = mix(vec3(0.70, 0.84, 1.0), vec3(1.05, 0.64, 0.34), sunsetFactor);
    skyGlow = mix(skyGlow, vec3(0.10, 0.16, 0.30), nightFactor);
    col = mix(col, max(col, skyGlow * (0.50 + luma * 0.55)), horizon * 0.22 * (1.0 - uUnderWater));

    col *= grade * (uExposure + uFlash * 0.38);
    col = acesFilm(col);
    col = clamp((col - 0.5) * (uContrast + 0.04 + uRain * 0.08) + 0.5, 0.0, 1.0);

    float pLuma = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(vec3(pLuma), col, uSaturation * (1.0 - uRain * 0.15));

    // Ultra-subtle film grain for organic photoreal feel
    float grain = (fract(sin(dot(vTexCoord * 512.0 + uTime * 7.3, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) * 0.014;
    col += grain;

    vec2 uv = vTexCoord * 2.0 - 1.0;
    col *= clamp(1.0 - dot(uv, uv) * uVignette * 0.40, 0.38, 1.0);

    gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
