#version 150

in vec3 Position;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec4 Wind;    // windDirX, windDirZ, amplitude*relief, windStrength
uniform vec4 Phases;  // wave phases (radians, pre-wrapped on the CPU)
uniform vec4 TsA;     // tsunamiActive, dirX, dirZ, along offset
uniform vec4 TsB;     // frontDistance, height, envelope, halfWidth
uniform vec4 Cam;     // camera world xyz, sea level
uniform vec4 Grid;    // snapped grid origin x, z, unused, time seconds

out vec3 vRel;
out vec2 vSlope;
out float vHeight;
out vec2 vWorldXZ;

// Mirrors OceanWeatherEngine.sampleWaveHeight exactly.
void baseWaves(vec2 p, out float h, out vec2 s) {
    vec2 wd = Wind.xy;
    vec2 cd = vec2(-wd.y, wd.x);
    vec2 d2 = wd * 0.7 + cd * 0.71;
    vec2 d4 = vec2(-0.42, 0.91);
    float p1 = dot(p, wd) * 0.145 - Phases.x;
    float p2 = dot(p, d2) * 0.24 - Phases.y;
    float p3 = dot(p, cd) * 0.37 + Phases.z;
    float p4 = dot(p, d4) * 0.52 - Phases.w;
    float a4 = 0.08 * Wind.w;
    h = sin(p1) * 0.62 + 0.16 * sin(2.0 * p1) + sin(p2) * 0.31 + cos(p3) * 0.16 + sin(p4) * a4;
    float dh1 = (0.62 * cos(p1) + 0.32 * cos(2.0 * p1)) * 0.145;
    float dh2 = cos(p2) * 0.31 * 0.24;
    float dh3 = -sin(p3) * 0.16 * 0.37;
    float dh4 = cos(p4) * a4 * 0.52;
    s = (wd * dh1 + d2 * dh2 + cd * dh3 + d4 * dh4) * Wind.z;
    h *= Wind.z;
}

float tsunamiLift(vec2 p) {
    if (TsA.x < 0.5) return 0.0;
    float along = dot(p, TsA.yz) + TsA.w;
    float delta = along - TsB.x;
    float hw = TsB.w;
    if (abs(delta) > hw * 2.2) return 0.0;
    float sigma = delta > 0.0 ? hw * 0.55 : hw * 1.15;
    float g = exp(-(delta * delta) / (2.0 * sigma * sigma));
    float draw = 0.0;
    if (delta > 0.0 && delta < hw * 2.0) {
        float d = (delta - hw * 0.95) / (hw * 0.55);
        draw = -0.22 * TsB.y * exp(-d * d);
    }
    return (TsB.y * g + draw) * TsB.z;
}

void main() {
    vec2 wp = Grid.xy + Position.xz;
    float h;
    vec2 s;
    baseWaves(wp, h, s);
    if (TsA.x > 0.5) {
        float t0 = tsunamiLift(wp);
        float e = 2.0;
        s.x += (tsunamiLift(wp + vec2(e, 0.0)) - t0) / e;
        s.y += (tsunamiLift(wp + vec2(0.0, e)) - t0) / e;
        h += t0;
    }
    vHeight = h;
    vSlope = s;
    vWorldXZ = wp;
    vRel = vec3(wp.x - Cam.x, Cam.w + h - Cam.y, wp.y - Cam.z);
    gl_Position = ProjMat * (ModelViewMat * vec4(Position.x, h, Position.z, 1.0));
}
