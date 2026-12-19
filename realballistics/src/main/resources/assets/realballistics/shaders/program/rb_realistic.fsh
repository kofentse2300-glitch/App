#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 InSize;

uniform float Exposure;
uniform float Contrast;
uniform float Saturation;
uniform float BloomStrength;
uniform float FogStrength;
uniform float SunWarmth;
uniform float NightCool;
uniform float RainMood;
uniform float Vignette;
uniform float Sharpness;
uniform float MuzzleFlash;
uniform float LowHealth;
uniform float TimeOfDay;
uniform float QualityLevel;

in vec2 texCoord;
out vec4 fragColor;

vec3 acesToneMap(vec3 x) {
    const float a = 2.51;
    const float b = 0.03;
    const float c = 2.43;
    const float d = 0.59;
    const float e = 0.14;
    return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
}

void main() {
    vec2 px = 1.0 / max(InSize, vec2(1.0));
    vec3 col = texture(DiffuseSampler, texCoord).rgb;

    // 4-tap lightweight unsharp / bloom combined pass (zero loop overhead for mobile GPUs!)
    if (QualityLevel > 0.5 || Sharpness > 0.01) {
        vec3 n = texture(DiffuseSampler, texCoord + vec2(0.0, px.y)).rgb;
        vec3 s = texture(DiffuseSampler, texCoord - vec2(0.0, px.y)).rgb;
        vec3 e = texture(DiffuseSampler, texCoord + vec2(px.x, 0.0)).rgb;
        vec3 w = texture(DiffuseSampler, texCoord - vec2(px.x, 0.0)).rgb;
        vec3 avg = (n + s + e + w) * 0.25;

        // Crisp detail sharpening
        col = max(vec3(0.0), col + (col - avg) * Sharpness * 0.75);

        // Single-pass cheap highlight bloom (wider tap on balanced/cinematic)
        if (BloomStrength > 0.01 && QualityLevel > 0.5) {
            vec2 bOff = px * (QualityLevel > 1.5 ? 3.5 : 2.5);
            vec3 b1 = texture(DiffuseSampler, texCoord + vec2(bOff.x, bOff.y)).rgb;
            vec3 b2 = texture(DiffuseSampler, texCoord + vec2(-bOff.x, bOff.y)).rgb;
            vec3 b3 = texture(DiffuseSampler, texCoord + vec2(bOff.x, -bOff.y)).rgb;
            vec3 b4 = texture(DiffuseSampler, texCoord + vec2(-bOff.x, -bOff.y)).rgb;
            vec3 bloomSum = (b1 + b2 + b3 + b4) * 0.25;
            float lumaB = dot(bloomSum, vec3(0.299, 0.587, 0.114));
            float mask = smoothstep(0.62, 1.05, lumaB);
            col += bloomSum * mask * BloomStrength * 0.75;
        }
    }

    // Time-of-day dynamic lighting mood
    // TimeOfDay: 0.0=sunrise, 0.25=noon, 0.5=sunset, 0.75=midnight
    float dayFactor = smoothstep(-0.08, 0.25, sin(TimeOfDay * 6.2831853));
    float goldenFactor = pow(max(0.0, 1.0 - abs(sin(TimeOfDay * 6.2831853)) * 2.1), 1.6);
    float nightFactor = clamp(1.0 - dayFactor, 0.0, 1.0);

    // Subtle atmospheric horizon warmth / cool veil (top-half sky glow)
    if (FogStrength > 0.01) {
        float horizonMask = smoothstep(0.05, 0.62, 1.0 - abs(texCoord.y - 0.54) * 2.0);
        vec3 warmHaze = vec3(1.0, 0.78, 0.54) * (0.14 + goldenFactor * 0.28);
        vec3 coolHaze = vec3(0.22, 0.34, 0.56) * nightFactor * 0.22;
        vec3 haze = mix(coolHaze, warmHaze, dayFactor) * FogStrength * horizonMask * (1.0 - RainMood * 0.45);
        col += haze * 0.35;
    }

    // Dynamic muzzle flash ambient burst on firing
    if (MuzzleFlash > 0.005) {
        vec2 fDist = texCoord - vec2(0.58, 0.44);
        float glow = exp(-dot(fDist, fDist) * 4.5) * MuzzleFlash;
        col += vec3(1.0, 0.76, 0.36) * glow * 0.65;
    }

    // Color grading: warm sunlight highlights, cool moonlit shadows, storm desaturation
    vec3 warmTint = mix(vec3(1.0), vec3(1.0 + SunWarmth * 0.14, 1.0 + SunWarmth * 0.05, 1.0 - SunWarmth * 0.09), dayFactor * (0.35 + goldenFactor * 0.65));
    vec3 coolTint = mix(vec3(1.0), vec3(1.0 - NightCool * 0.10, 1.0 - NightCool * 0.02, 1.0 + NightCool * 0.16), nightFactor);
    col *= warmTint * coolTint;

    if (RainMood > 0.01) {
        float rl = dot(col, vec3(0.299, 0.587, 0.114));
        col = mix(col, vec3(rl * 0.90, rl * 0.95, rl * 1.04), RainMood * 0.28);
    }

    // Exposure + ACES Filmic Tonemapping
    col = acesToneMap(max(vec3(0.0), col * Exposure));

    // Contrast around mid-grey
    col = clamp((col - 0.5) * Contrast + 0.5, 0.0, 1.0);

    // Saturation
    float luma = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = clamp(mix(vec3(luma), col, Saturation), 0.0, 1.0);

    // Subtle cinematic vignette + low-health crimson heartbeat edge
    vec2 vigUv = texCoord * (1.0 - texCoord.yx);
    float vig = pow(clamp(vigUv.x * vigUv.y * 16.0, 0.0, 1.0), Vignette * 0.85);
    col *= mix(1.0, vig, 0.65);

    if (LowHealth > 0.01) {
        float edge = clamp(1.0 - vig, 0.0, 1.0);
        col = mix(col, vec3(0.68, 0.05, 0.04), edge * LowHealth * 0.78);
    }

    fragColor = vec4(col, 1.0);
}
