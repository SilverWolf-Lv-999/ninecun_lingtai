#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat4 RiftMat;
uniform float RiftAge;
uniform float HasDestination;
uniform float TransitOpacity;
uniform vec3 RiftEye;

out vec3 localPosition;
out vec2 restPosition;
flat out vec3 facetNormal;
flat out float pieceSeed;
flat out float cavity;
out float edgeDistance;
out float viewDistance;
flat out float sidewall;

vec3 rotateAxis(vec3 p, vec3 axis, float angle) {
    return p * cos(angle) + cross(axis, p) * sin(angle) + axis * dot(axis, p) * (1.0 - cos(angle));
}

void main() {
    cavity = step(0.5,Position.z);
    sidewall = UV0.y;
    restPosition = Position.xy;
    edgeDistance = UV0.x;
    pieceSeed = Color.b;
    facetNormal = vec3(0.0, 0.0, 1.0);
    if (TransitOpacity > 0.0) {
        vec4 nearPoint = RiftMat * vec4(Position.xy,-0.75,1.0);
        vec4 farPoint = RiftMat * vec4(Position.xy,0.75,1.0);
        localPosition = farPoint.xyz / farPoint.w - nearPoint.xyz / nearPoint.w;
        viewDistance = 0.0;
        gl_Position = vec4(Position.xy,0.0,1.0);
        return;
    }
    localPosition = vec3(Position.xy, -0.28);
    if (cavity < 0.5) {
        vec2 pivot = (Color.rg - 0.5) * 2.5;
        float radius = length(pivot);
        vec2 radial = pivot / max(radius, 0.001);
        float seed = Color.b * 251.0;
        float turn = fract(seed * 0.618034);
        vec3 axis = normalize(vec3(-radial.y, radial.x, 0.0) + 0.65 * vec3(cos(seed), sin(seed), 0.33));
        float life = min(RiftAge, 10.0 - RiftAge);
        float onset = 0.14 + radius * 0.29 + 0.045 * turn;
        float opening = smoothstep(onset,onset + 0.30 + 0.14 * turn,life);
        float inner = 1.0 - smoothstep(0.47, 0.93, radius);
        float flutter = sin(RiftAge * (2.3 + turn * 1.6) + seed + radius * 2.4);
        float recoil = sin(clamp((life-onset)*5.7,0.0,3.14159));
        float approach = HasDestination * (1.0 - smoothstep(0.18,1.65,length(RiftEye)));
        float angle = opening * (turn < 0.48 ? -1.0 : 1.0) *
                      (0.08 + inner * (0.68 + 1.54 * fract(seed * 0.413)) + flutter * (0.045 + inner * 0.60) + inner * recoil * 0.43);
        vec3 offset = vec3(radial * opening * (0.007 + inner * (0.012 + 0.043 * turn)),
                           opening * inner * (0.08 + 0.30 * turn + 0.09 * flutter + recoil * 0.14));
        offset.xy += radial * approach * opening * max(0.0,0.62 - radius);
        facetNormal = rotateAxis(facetNormal, axis, angle);
        vec3 vertex = vec3(Position.xy - pivot, Position.z) * (1.0 - opening * (0.012 + inner * turn * 0.18));
        vec3 hinge = vec3(radial * (0.023 + 0.06 * turn),0.0);
        vertex *= 1.0 - approach * opening * inner * 0.48;
        localPosition = vec3(pivot, 0.0) + hinge + rotateAxis(vertex-hinge, axis, angle) + offset;
    }
    if (HasDestination > 0.5 && cavity > 0.5) localPosition.z = 0.0;
    vec4 view = ModelViewMat * RiftMat * vec4(localPosition, 1.0);
    viewDistance = length(view.xyz);
    gl_Position = ProjMat * view;
}
