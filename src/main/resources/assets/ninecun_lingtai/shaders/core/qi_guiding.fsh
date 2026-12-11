#version 150

uniform float Time;
uniform int Effect;
in vec4 vertexColor;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 p = texCoord * 2.0 - 1.0;
    float light;
    if (Effect == 0) {
        float radius = length(p);
        float core = exp(-radius * radius * 45.0);
        float rays = exp(-abs(p.x * p.y) * 100.0) * exp(-radius * 4.0);
        light = core + rays * 0.6 + exp(-radius * radius * 6.0) * 0.22;
    } else {
        float core = exp(-p.y * p.y * 5.0);
        float flow = 0.9 + 0.1 * sin(texCoord.x * 6.0 - Time * 2.0);
        light = (core + exp(-p.y * p.y * 2.0) * 0.15) * flow;
    }
    float alpha = clamp(light * vertexColor.a, 0.0, 1.0);
    if (alpha < 0.003) discard;
    fragColor = vec4(mix(vertexColor.rgb, vec3(1.0), clamp(light - 0.65, 0.0, 0.5)), alpha);
}
