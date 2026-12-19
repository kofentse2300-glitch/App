#version 120
uniform sampler2D uDiffuse;
uniform vec2 uTexelSize;
uniform float uExposure;
uniform float uContrast;
uniform float uSaturation;
uniform float uBloom;
uniform float uVignette;
uniform float uFlash;
varying vec2 vTexCoord;

void main() {
    vec3 col = texture2D(uDiffuse, vTexCoord).rgb;

    // Optimized 4-tap bloom (half cost of 8-tap, smooth mobile performance)
    vec2 o = uTexelSize * 2.8;
    vec3 b = (
        texture2D(uDiffuse, vTexCoord + vec2( o.x,  o.y)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2(-o.x,  o.y)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2( o.x, -o.y)).rgb +
        texture2D(uDiffuse, vTexCoord + vec2(-o.x, -o.y)).rgb
    ) * 0.25;
    float bLuma = dot(b, vec3(0.2126, 0.7152, 0.0722));
    col += b * smoothstep(0.64, 1.0, bLuma) * uBloom * 0.65;

    col *= (uExposure + uFlash * 0.30);
    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    col *= mix(vec3(0.91, 0.96, 1.09), vec3(1.09, 1.02, 0.90), smoothstep(0.12, 0.88, luma));

    col = clamp((col * (2.51 * col + 0.03)) / (col * (2.43 * col + 0.59) + 0.14), 0.0, 1.0);
    col = clamp((col - 0.5) * uContrast + 0.5, 0.0, 1.0);
    float pLuma = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(vec3(pLuma), col, uSaturation);

    vec2 uv = vTexCoord * 2.0 - 1.0;
    col *= clamp(1.0 - dot(uv, uv) * uVignette * 0.38, 0.42, 1.0);

    gl_FragColor = vec4(col, 1.0);
}
