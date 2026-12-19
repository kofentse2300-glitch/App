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

vec3 acesFilm(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

void main() {
    vec3 col = texture2D(uDiffuse, vTexCoord).rgb;

    // Lightweight 8-tap soft bloom + subtle adaptive sharpening
    vec2 px = uTexelSize;
    vec3 cN = texture2D(uDiffuse, vTexCoord + vec2(0.0, px.y)).rgb;
    vec3 cS = texture2D(uDiffuse, vTexCoord - vec2(0.0, px.y)).rgb;
    vec3 cE = texture2D(uDiffuse, vTexCoord + vec2(px.x, 0.0)).rgb;
    vec3 cW = texture2D(uDiffuse, vTexCoord - vec2(px.x, 0.0)).rgb;
    vec3 sharp = col * 1.24 - (cN + cS + cE + cW) * 0.06;
    col = clamp(mix(col, sharp, 0.65), 0.0, 1.5);

    vec2 r = px * 3.5;
    vec3 bloomSum = (
        texture2D(uDiffuse, vTexCoord + vec2( r.x,  r.y)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2(-r.x,  r.y)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2( r.x, -r.y)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2(-r.x, -r.y)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2( r.x * 1.4, 0.0)).rgb +
        texture2D(uDiffuse, vTexCoord - vec2( r.x * 1.4, 0.0)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2(0.0, r.y * 1.4)).rgb +
        texture2D(uDiffuse, vTexCoord - vec2(0.0, r.y * 1.4)).rgb
    ) * 0.125;
    float bl = dot(bloomSum, vec3(0.2126, 0.7152, 0.0722));
    col += bloomSum * smoothstep(0.58, 1.0, bl) * uBloom * 0.75;

    // Warm golden-hour highlight & cool shadow cinematic balance
    col *= (uExposure + uFlash * 0.36);
    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    col *= mix(vec3(0.90, 0.96, 1.10), vec3(1.10, 1.02, 0.90), smoothstep(0.12, 0.88, luma));

    // Subtle atmospheric horizon lift
    float skyFade = smoothstep(0.52, 1.0, vTexCoord.y) * 0.04;
    col += vec3(0.65, 0.78, 0.95) * skyFade;

    col = acesFilm(col);
    col = clamp((col - 0.5) * uContrast + 0.5, 0.0, 1.0);
    float postLuma = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(vec3(postLuma), col, uSaturation);

    vec2 uv = vTexCoord * 2.0 - 1.0;
    float vig = 1.0 - dot(uv, uv) * uVignette * 0.42;
    col *= clamp(vig, 0.38, 1.0);

    gl_FragColor = vec4(col, 1.0);
}
