#version 120

uniform sampler2D uDiffuse;
uniform vec2 uTexelSize;
uniform float uExposure;
uniform float uContrast;
uniform float uSaturation;
uniform float uBloom;
uniform float uVignette;
uniform float uFlash;
uniform float uDayTime;
uniform float uRain;
uniform float uUnderWater;

varying vec2 vTexCoord;

vec3 acesFilm(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

void main() {
    // 1. Crisp micro-detail sharpening (4 tiny cross taps — clean blocks, crisp guns, high Zalith FPS)
    vec3 center = texture2D(uDiffuse, vTexCoord).rgb;
    vec2 px = uTexelSize * 0.85;
    vec3 avg = (
        texture2D(uDiffuse, clamp(vTexCoord + vec2( px.x, 0.0), 0.0, 1.0)).rgb +
        texture2D(uDiffuse, clamp(vTexCoord - vec2( px.x, 0.0), 0.0, 1.0)).rgb +
        texture2D(uDiffuse, clamp(vTexCoord + vec2(0.0,  px.y), 0.0, 1.0)).rgb +
        texture2D(uDiffuse, clamp(vTexCoord - vec2(0.0,  px.y), 0.0, 1.0)).rgb
    ) * 0.25;
    vec3 col = clamp(center + (center - avg) * 0.34, 0.0, 1.5);

    // 2. Selective soft bloom ONLY on true super-brights (torches, lava, sun glare, muzzle flash)
    // Threshold > 0.82 prevents blowing out the blue daytime sky into white!
    float bLuma = dot(avg, vec3(0.2126, 0.7152, 0.0722));
    col += avg * smoothstep(0.82, 1.15, bLuma) * max(0.08, uBloom * 0.38);

    // 3. Natural time-of-day cinematic color science (noon / golden hour / moonlit night / rain / water)
    float sunsetFactor = clamp(1.0 - abs(uDayTime - 0.50) * 5.0, 0.0, 1.0);
    float nightFactor = clamp(1.0 - uDayTime * 2.5, 0.0, 1.0);
    float luma = dot(col, vec3(0.299, 0.587, 0.114));

    // Subtle cool shadows + crisp warm sunlit highlights (keeps blue sky richly blue!)
    vec3 noonGrade = mix(vec3(0.92, 0.96, 1.07), vec3(1.04, 1.01, 0.96), smoothstep(0.18, 0.82, luma));
    vec3 grade = mix(noonGrade, vec3(1.16, 0.94, 0.78), sunsetFactor * 0.45);
    grade = mix(grade, mix(vec3(0.76, 0.86, 1.16), vec3(1.12, 0.96, 0.76), smoothstep(0.62, 0.95, luma)), nightFactor * 0.62);
    grade = mix(grade, vec3(0.88, 0.94, 1.05), uRain * 0.42);
    grade = mix(grade, vec3(0.54, 0.90, 1.08), uUnderWater * 0.62);

    // 4. Exposure + subtle muzzle-flash bounce + balanced ACES filmic curve
    col *= grade * (uExposure + uFlash * 0.22);
    col = acesFilm(col * 1.18);

    // 5. Crisp natural contrast & vibrant foliage/sky saturation
    col = clamp((col - 0.5) * (uContrast + uRain * 0.06) + 0.5, 0.0, 1.0);
    float pLuma = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(vec3(pLuma), col, uSaturation * (1.0 - uRain * 0.16));

    // 6. Subtle optical lens vignette
    vec2 uv = vTexCoord * 2.0 - 1.0;
    col *= clamp(1.0 - dot(uv, uv) * uVignette * 0.26, 0.58, 1.0);
    gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
