#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec4 vClipPos;
out vec4 vRimColor;
out vec2 vLocalUv;

void main() {
    vClipPos = ProjMat * ModelViewMat * vec4(Position, 1.0);
    gl_Position = vClipPos;
    vRimColor = Color;
    vLocalUv = UV0;
}
