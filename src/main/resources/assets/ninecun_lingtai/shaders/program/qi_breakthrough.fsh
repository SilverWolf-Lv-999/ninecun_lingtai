#version 150

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform vec2 InSize;
uniform mat4 InverseViewProjection;
uniform mat4 ViewRotation;
uniform float Distortion;
uniform vec4 Origin0;
uniform vec4 Origin1;
uniform vec4 Origin2;
uniform vec4 Origin3;
uniform vec3 RootColor0;
uniform vec3 RootColor1;
uniform vec3 RootColor2;
uniform vec3 RootColor3;
in vec2 texCoord;
out vec4 fragColor;

float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    vec4 n = vec4(dot(i, vec3(1, 57, 113))) + vec4(0, 1, 57, 58);
    vec4 a = fract(sin(n) * 43758.5453);
    vec4 b = fract(sin(n + 113.0) * 43758.5453);
    vec4 c = mix(a, b, f.z);
    return mix(mix(c.x, c.y, f.x), mix(c.z, c.w, f.x), f.y);
}

void burst(vec4 origin, vec3 tint, vec3 ray, float sceneDistance,
           inout vec2 refraction, inout vec3 radiance, inout float transmission) {
    float age = origin.w;
    if (age < 0.0 || age >= 3.0) return;
    vec3 eye = -origin.xyz;
    vec2 aspect = vec2(InSize.y / InSize.x, 1.0);
    if (age < 1.1) {
        vec3 delta = eye - vec3(0, 0.75, 0);
        float radius = max(0.01, age * 8.0);
        float b = dot(delta, ray);
        float discriminant = b * b - dot(delta, delta) + radius * radius;
        if (discriminant > 0.0) {
            float root = sqrt(discriminant);
            float distance = -b - root;
            if (distance < 0.0) distance = -b + root;
            if (distance > 0.0 && distance < sceneDistance) {
                vec3 normal = normalize(delta + ray * distance);
                float rim = pow(1.0 - abs(dot(normal, ray)), 3.0);
                float ripple = sin(root * 22.0 - age * 14.0);
                float variation = 0.6 + 0.4 * noise(normal * 13.0 + age * 4.0);
                refraction += (ViewRotation * vec4(normal, 0)).xy * aspect * Distortion
                    * (0.12 + rim) * ripple * variation * pow(1.0 - age / 1.1, 1.4);
            }
        }
    }
    vec3 reciprocal = 1.0 / (sign(ray) * max(abs(ray), vec3(0.00001)) + vec3(0.0000001));
    vec3 first = (vec3(-1.25, 1.48, -1.25) - eye) * reciprocal;
    vec3 second = (vec3(1.25, 3.05, 1.25) - eye) * reciprocal;
    vec3 entry = min(first, second), exit = max(first, second);
    float nearDistance = max(0.0, max(entry.x, max(entry.y, entry.z)));
    float farDistance = min(sceneDistance, min(exit.x, min(exit.y, exit.z)));
    if (farDistance <= nearDistance) return;
    float fade = smoothstep(0.0, 0.25, age) * (1.0 - smoothstep(2.4, 3.0, age));
    float stepLength = (farDistance - nearDistance) / 72.0;
    for (int i = 0; i < 72; i++) {
        vec3 p = eye + ray * (nearDistance + (float(i) + 0.5) * stepLength);
        float h = clamp((p.y - 1.5) / 1.5, 0.0, 1.0);
        vec2 drift = vec2(sin(h * 5.0 - age * 2.0), cos(h * 4.0 - age * 2.4)) * (1.0 - h) * 0.025;
        vec2 radial = p.xz - drift;
        float angle = atan(radial.y, radial.x);
        float twist = angle * 3.0 - h * 18.0 + age * 6.0;
        float detail = noise(vec3(cos(angle) * 5.0, sin(angle) * 5.0, h * 12.0 - age * 2.5));
        float radius = 0.045 + 1.06 * pow(h, 3.8);
        radius += sin(twist) * (0.008 + h * 0.014) + (detail - 0.5) * 0.025 * h;
        float width = 0.014 + h * 0.026;
        float shell = exp(-pow((length(radial) - radius) / width, 2.0));
        float envelope = smoothstep(0.0, 0.06, h) * (1.0 - smoothstep(0.94, 1.0, h));
        float streak = pow(0.5 + 0.5 * sin(twist + detail * 1.8), 9.0);
        float density = shell * envelope * (0.7 + detail * 0.6 + streak * 0.9);
        float opacity = (1.0 - exp(-density * stepLength * 17.0)) * fade;
        if (opacity < 0.0002) continue;
        vec3 normal = normalize(vec3(radial.x / max(length(radial), 0.001),
            -2.685 * pow(h, 2.8), radial.y / max(length(radial), 0.001)));
        float fresnel = pow(1.0 - abs(dot(normal, ray)), 2.5);
        vec3 light = normalize(vec3(-0.5, 0.8, 0.7));
        float specular = pow(abs(dot(normal, normalize(light - ray))), 30.0);
        vec3 surface = mix(tint * 0.25, mix(tint, vec3(1), 0.5), 0.25 + fresnel * 0.5);
        surface += mix(tint, vec3(1), 0.85) * (specular * 1.5 + streak * 0.32);
        radiance += transmission * opacity * surface;
        refraction += (ViewRotation * vec4(normal, 0)).xy * aspect * opacity * transmission * 0.009;
        transmission *= 1.0 - opacity * 0.68;
    }
}

void main() {
    vec2 ndc = texCoord * 2.0 - 1.0;
    vec4 farPoint = InverseViewProjection * vec4(ndc, 1, 1);
    vec3 ray = normalize(farPoint.xyz / farPoint.w);
    float depth = texture(DepthSampler, texCoord).r;
    vec4 scene = InverseViewProjection * vec4(ndc, depth * 2.0 - 1.0, 1);
    float sceneDistance = depth >= 0.999999 ? 10000.0 : length(scene.xyz / scene.w);
    vec2 refraction = vec2(0);
    vec3 radiance = vec3(0);
    float transmission = 1.0;
    burst(Origin0, RootColor0, ray, sceneDistance, refraction, radiance, transmission);
    burst(Origin1, RootColor1, ray, sceneDistance, refraction, radiance, transmission);
    burst(Origin2, RootColor2, ray, sceneDistance, refraction, radiance, transmission);
    burst(Origin3, RootColor3, ray, sceneDistance, refraction, radiance, transmission);
    vec4 background = texture(DiffuseSampler, clamp(texCoord + refraction, vec2(0.001), vec2(0.999)));
    fragColor = vec4(background.rgb * transmission + radiance, 1.0);
}
