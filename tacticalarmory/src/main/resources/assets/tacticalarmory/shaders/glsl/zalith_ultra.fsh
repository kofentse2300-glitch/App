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
    // 1. Crisp micro-detail sharpening (4 tiny cross taps — massive visual clarity on blocks & guns!)
    vec3 center = texture2D(uDiffuse, vTexCoord).rgb;
    vec2 px = uTexelSize * 0.9;
    vec3 avg = (
        texture2D(uDiffuse, vTexCoord + vec2( px.x, 0.0)).rgb +
        texture2D(uDiffuse, vTexCoord - vec2( px.x, 0.0)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2(0.0,  px.y)).rgb +
        texture2D(uDiffuse, vTexCoord - vec2(0.0,  px.y)).rgb
    ) * 0.25;
    vec3 col = clamp(center + (center - avg) * 0.38, 0.0, 2.0);

    // 2. Soft physical bloom on bright sunlight, sky, torches & muzzle flashes
    float bLuma = dot(avg, vec3(0.2126, 0.7152, 0.0722));
    col += avg * smoothstep(0.60, 1.08, bLuma) * max(0.22, uBloom * 0.70);

    // 3. Real Minecraft time-of-day atmospheric color science!
    // uDayTime: 1.0 = bright noon, 0.5 = golden dawn/dusk, 0.0 = cool moonlit night
    float sunsetFactor = clamp(1.0 - abs(uDayTime - 0.5) * 3.0, 0.0, 1.0);
    float nightFactor = clamp(1.0 - uDayTime * 2.2, 0.0, 1.0);

    vec3 noonShadow = vec3(0.90, 0.97, 1.10);
    vec3 noonHigh   = vec3(1.10, 1.03, 0.92);
    vec3 sunsetTint = vec3(1.22, 0.94, 0.76);
    vec3 nightTint  = vec3(0.76, 0.88, 1.18);

    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    vec3 grade = mix(noonShadow, noonHigh, smoothstep(0.14, 0.86, luma));
    grade = mix(grade, sunsetTint, sunsetFactor * 0.55);
    grade = mix(grade, mix(nightTint, vec3(1.12, 0.96, 0.78), smoothstep(0.55, 0.95, luma)), nightFactor * 0.65);

    // Rain desaturation + deep moody overcast contrast
    grade = mix(grade, vec3(0.88, 0.95, 1.04), uRain * 0.45);
    // Underwater teal caustic tint
    grade = mix(grade, vec3(0.55, 0.92, 1.08), uUnderWater * 0.65);

    // 4. Aerial horizon atmospheric haze for natural landscape depth
    float horizon = exp(-abs(vTexCoord.y - 0.52) * 5.2);
    vec3 hazeCol = mix(vec3(0.62, 0.78, 0.96), vec3(0.98, 0.62, 0.36), sunsetFactor);
    hazeCol = mix(hazeCol, vec3(0.12, 0.18, 0.32), nightFactor);
    col = mix(col, max(col, hazeCol * (0.45 + luma * 0.55)), horizon * 0.14 * (1.0 - uUnderWater));

    // 5. Dynamic exposure + muzzle flash light bounce + ACES filmic tone mapping
    col *= grade * (uExposure + uFlash * 0.32);
    col = acesFilm(col);
    col = clamp((col - 0.5) * (uContrast + uRain * 0.08) + 0.5, 0.0, 1.0);

    // 6. Natural vibrance / saturation balance
    float pLuma = dot(col, vec3(0.2126, 0.7152, 0.0722));
    float sat = uSaturation * (1.0 - uRain * 0.18);
    col = mix(vec3(pLuma), col, sat);

    // 7. Subtle optical lens vignette
    vec2 uv = vTexCoord * 2.0 - 1.0;
    col *= clamp(1.0 - dot(uv, uv) * uVignette * 0.34, 0.45, 1.0);

    gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
