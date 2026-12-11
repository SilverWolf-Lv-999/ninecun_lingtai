#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
in vec4 vertexColor;
in vec2 texCoord;
in float lighting;
out vec4 fragColor;

void main() {
    vec4 skin = texture(Sampler0, texCoord);
    if (skin.a < 0.1) discard;
    fragColor = vec4(skin.rgb * lighting, skin.a) * vertexColor * ColorModulator;
}
