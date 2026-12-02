#version 150
in vec3 Position;
in vec4 Color;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
out vec3 volumePoint;
void main() {
    volumePoint = Color.rgb * vec3(2.0, 1.0, 2.0) - vec3(1.0, 0.0, 1.0);
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}
