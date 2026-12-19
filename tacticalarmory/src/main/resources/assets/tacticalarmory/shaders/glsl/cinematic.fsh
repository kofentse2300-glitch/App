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
    // Subtle optical chromatic edge fringe
    vec2 dir = vTexCoord - 0.5;
    vec2 ca = dir * 0.0014;
    vec3 col = vec3(
        texture2D(uDiffuse, clamp(vTexCoord + ca, 0.0, 1.0)).r,
        texture2D(uDiffuse, vTexCoord).g,
        texture2D(uDiffuse, clamp(vTexCoord - ca, 0.0, 1.0)).b
    );

    // Crisp micro-contrast sharpening
    vec2 px = uTexelSize;
    vec3 sharpBlur = (
        texture2D(uDiffuse, clamp(vTexCoord + vec2( px.x, 0.0), 0.0, 1.0)).rgb +
        texture2D(uDiffuse, clamp(vTexCoord - vec2( px.x, 0.0), 0.0, 1.0)).rgb +
        texture2D(uDiffuse, clamp(vTexCoord + vec2(0.0,  px.y), 0.0, 1.0)).rgb +
        texture2D(uDiffuse, clamp(vTexCoord - vec2(0.0,  px.y), 0.0, 1.0)).rgb
    ) * 0.25;
    col = clamp(col + (col - sharpBlur) * 0.40, 0.0, 1.5);

    // Soft 8-tap selective bloom ONLY on true bright highlights (> 0.78)
    vec2 o = uTexelSize * 2.8;
    vec3 bloom = (
        texture2D(uDiffuse, clamp(vTexCoord + vec2( o.x,  o.y), 0.0, 1.0)).rgb +
        texture2D(uDiffuse, clamp(vTexCoord + vec2(-o.x,  o.y), 0.0, 1.0)).rgb +
        texture2D(uDiffuse, clamp(vTexCoord + vec2( o.x, -o.y), 0.0, 1.0)).rgb +
        texture2D(uDiffuse, clamp(vTexCoord + vec2(-o.x, -o.y), 0.0, 1.0)).rgb +
        texture2D(uDiffuse, clamp(vTexCoord + vec2( o.x * 1.6, 0.0), 0.0, 1.0)).rgb +
        texture2D(uDiffuse, clamp(vTexCoord - vec2( o.x * 1.6, 0.0), 0.0, 1.0)).rgb +
        texture2D(uDiffuse, clamp(vTexCoord + vec2(0.0,  o.y * 1.6), 0.0, 1.0)).rgb +
        texture2D(uDiffuse, clamp(vTexCoord - vec2(0.0,  o.y * 1.6), 0.0, 1.0)).rgb
    ) * 0.125;
    float bl = dot(bloom, vec3(0.2126, 0.7152, 0.0722));
    col += bloom * smoothstep(0.78, 1.12, bl) * (0.14 + uBloom * 0.42);

    float sunsetFactor = clamp(1.0 - abs(uDayTime - 0.50) * 5.0, 0.0, 1.0);
    float nightFactor = clamp(1.0 - uDayTime * 2.5, 0.0, 1.0);
    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    vec3 grade = mix(vec3(0.90, 0.95, 1.09), vec3(1.06, 1.01, 0.94), smoothstep(0.18, 0.84, luma));
    grade = mix(grade, vec3(1.20, 0.93, 0.75), sunsetFactor * 0.52);
    grade = mix(grade, mix(vec3(0.72, 0.85, 1.20), vec3(1.16, 0.95, 0.72), smoothstep(0.60, 0.95, luma)), nightFactor * 0.66);
    grade = mix(grade, vec3(0.84, 0.93, 1.06), uRain * 0.45);
    grade = mix(grade, vec3(0.50, 0.90, 1.08), uUnderWater * 0.65);

    col *= grade * (uExposure + uFlash * 0.25);
    col = acesFilm(col * 1.20);
    col = clamp((col - 0.5) * (uContrast + 0.03 + uRain * 0.08) + 0.5, 0.0, 1.0);
    float pLuma = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(vec3(pLuma), col, uSaturation * (1.0 - uRain * 0.14));

    vec2 gUv = mod(vTexCoord * 128.0 + uTime * 5.7, 64.0);
    float grain = (fract(sin(dot(gUv, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) * 0.010;
    col += grain;

    vec2 uv = vTexCoord * 2.0 - 1.0;
    col *= clamp(1.0 - dot(uv, uv) * uVignette * 0.30, 0.52, 1.0);
    gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
