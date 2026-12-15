// Anime Shaders - wind helpers (included by the cutout terrain shaders).
// Vertex positions inside a chunk section are section-local (0..16), so every wave
// below uses spatial frequencies that are whole multiples of 2*PI/16: the pattern is
// seamless across section borders without needing the camera position.
// AnimeWind = (windDirX, windDirZ, strength, timeRadians wrapped at 20*PI)
// Time frequencies are multiples of 0.1 so the wrap at 20*PI is seamless too.

#define ANIME_TAU 6.28318530718

float animeDistInt(float v) {
    return abs(v - floor(v + 0.5));
}

float animeGust(vec2 p, vec4 w) {
    float k = ANIME_TAU / 16.0;
    float t = w.w;
    float sx = w.x >= 0.0 ? 1.0 : -1.0;
    float sz = w.y >= 0.0 ? 1.0 : -1.0;
    float ax = abs(w.x);
    float az = abs(w.y);
    float waveX = sin(p.x * k - sx * t * 1.6 + p.y * k * 2.0);
    float waveZ = sin(p.y * k - sz * t * 1.6 + p.x * k * 2.0);
    float big = (waveX * ax + waveZ * az) / max(ax + az, 0.001);
    float flutter = 0.5 * sin(p.x * k * 4.0 + p.y * k * 3.0 + t * 4.1)
                  + 0.5 * sin(p.x * k * 3.0 - p.y * k * 4.0 - t * 5.3);
    float v = big * 0.7 + flutter * 0.3;
    return 0.55 + 0.45 * v; // 0.1 .. 1.0, always leaning downwind
}

// Cross-shaped plants (grass, flowers, ferns, saplings): only the TOP corners move.
// Quad corner order for these models is top, bottom, bottom, top -> corners 0 and 3.
vec3 animePlantSway(vec3 pos, int corner, vec4 w) {
    if (w.z <= 0.0) return pos;
    if (!(corner == 0 || corner == 3)) return pos;
    // Plants are 45-degree diagonal quads (x and z both fractional) whose top sits on a block edge.
    if (animeDistInt(pos.x) < 0.02 || animeDistInt(pos.z) < 0.02 || animeDistInt(pos.y) > 0.01) return pos;
    float amt = w.z * animeGust(pos.xz, w) * 0.12;
    vec3 o = pos;
    o.xz += w.xy * amt;
    o.y -= amt * 0.35;
    return o;
}

// Leaves: full-block corners are displaced by a smooth function of position, so
// neighbouring leaf blocks always move together (no cracks).
vec3 animeLeafSway(vec3 pos, vec4 w) {
    if (w.z <= 0.0) return pos;
    if (animeDistInt(pos.x) > 0.004 || animeDistInt(pos.y) > 0.004 || animeDistInt(pos.z) > 0.004) return pos;
    float g = animeGust(vec2(pos.x + pos.y, pos.z), w);
    float amt = w.z * g * 0.045;
    vec3 o = pos;
    o.xz += w.xy * amt;
    o.y += (g - 0.55) * 0.03 * w.z;
    return o;
}
