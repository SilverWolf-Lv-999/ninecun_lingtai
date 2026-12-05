#version 150

uniform sampler2D Sampler0;
uniform int Mode;
uniform int Phase;
uniform float Time;
uniform float Progress;
uniform vec2 ScreenSize;
uniform vec4 PageBounds;
uniform vec4 InkBounds;
in vec2 uv;
out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), u.x),
               mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), u.x), u.y);
}

float fbm(vec2 p) {
    float n = 0.0;
    float weight = 0.5;
    for (int i = 0; i < 4; i++) {
        n += noise(p) * weight;
        p = mat2(1.6, 1.2, -1.2, 1.6) * p + 13.7;
        weight *= 0.5;
    }
    return n;
}

void main() {
    vec2 q = (uv - InkBounds.xy) / InkBounds.zw - 0.5;
    float grain = noise(uv * ScreenSize * 2.0);
    float wetness = fbm(q * 8.0 + vec2(Time * 0.008, 0.0));
    vec3 ink = vec3(0.018, 0.022, 0.023) + wetness * 0.018 + grain * 0.005;
    if (Mode == 0) {
        fragColor = vec4(ink, 1.0);
        return;
    }

    float angle = atan(q.y, q.x);
    float distancePool = pow(pow(abs(q.x), 3.0) + pow(abs(q.y), 3.0), 0.333333);
    float ragged = (fbm(q * 17.0) - 0.46) * 0.12 + (fbm(q * 87.0) - 0.46) * 0.035;
    float lobes = sin(angle * 7.0 + 0.8) * 0.013 + sin(angle * 11.0 - 1.3) * 0.009;
    float field = 0.612 + ragged + lobes - distancePool;
    float pool = smoothstep(-0.012, 0.008, field);
    float bleed = smoothstep(-0.032, 0.003, field) * 0.28;
    float coverage = max(pool, bleed);
    for (int i = 0; i < 22; i++) {
        float seed = float(i);
        float a = seed * 2.399963 + 0.7;
        vec2 direction = vec2(cos(a), sin(a));
        float edgeRadius = 0.612 / pow(pow(abs(direction.x), 3.0) + pow(abs(direction.y), 3.0), 0.333333);
        vec2 center = direction * (edgeRadius + 0.025 + hash(vec2(seed, 3.0)) * 0.055);
        float radius = 0.003 + pow(hash(vec2(seed, 7.0)), 2.0) * 0.015;
        float drop = 1.0 - smoothstep(radius, radius + 0.002, length((q - center) * vec2(1.0, 1.2)));
        coverage = max(coverage, drop * 0.85);
    }

    vec4 scene = texture(Sampler0, vec2(uv.x, 1.0 - uv.y));
    if (Phase == 1 || Phase == 3) {
        float progress = Phase == 3 ? 1.0 - Progress : Progress;
        float spread = mix(-0.10, 0.90, progress);
        float bloom = smoothstep(-0.018, 0.018, spread - length(q) + ragged);
        coverage *= bloom;
        scene.rgb = mix(ink, scene.rgb, smoothstep(0.28, 0.86, progress));
        if (progress <= 0.0) {
            coverage = 0.0;
        }
    }

    if (Phase == 2 && Progress > 0.0 && Progress < 1.0) {
        vec2 origin = (PageBounds.xy + PageBounds.zw * 0.5 - InkBounds.xy) / InkBounds.zw - 0.5;
        vec2 splashQ = q - origin;
        float splashAngle = atan(splashQ.y, splashQ.x);
        float burst = pow(max(0.0, sin(Progress * 3.14159265)), 4.0);
        float spokes = pow(0.5 + 0.5 * sin(splashAngle * 13.0 + noise(vec2(splashAngle * 7.0, 2.0)) * 4.0), 7.0);
        float radius = burst * 0.72 + sin(Progress * 3.14159265) * spokes * 0.25;
        float splashField = radius - length(splashQ) + (fbm(splashQ * 42.0) - 0.5) * 0.055;
        float body = smoothstep(-0.014, 0.009, splashField) * smoothstep(0.0, 0.08, burst);
        float splash = body * coverage;
        float fade = smoothstep(0.02, 0.14, Progress) * (1.0 - smoothstep(0.65, 1.0, Progress));
        for (int i = 0; i < 28; i++) {
            float seed = float(i);
            float a = seed * 2.399963 + 0.4;
            vec2 direction = vec2(cos(a), sin(a));
            float age = max(0.0, Progress - hash(vec2(seed, 5.0)) * 0.12);
            float travel = age * (0.85 + hash(vec2(seed, 8.0)) * 1.45);
            vec2 center = direction * travel + vec2(0.0, age * age * 0.20);
            vec2 delta = splashQ - center;
            float along = dot(delta, direction);
            float across = dot(delta, vec2(-direction.y, direction.x));
            float size = (0.005 + hash(vec2(seed, 12.0)) * 0.012) * fade;
            float distanceDrop = length(vec2(along / (1.0 + age * 3.0), across));
            float drop = (1.0 - smoothstep(size, size + 0.002, distanceDrop)) * fade;
            float perimeter = 1.0 - smoothstep(0.69, 0.82, distancePool);
            splash = max(splash, drop * perimeter);
        }
        vec3 whiteInk = vec3(0.95, 0.965, 0.94) - grain * 0.018;
        scene.rgb = mix(scene.rgb, whiteInk, splash);
        coverage = max(coverage, splash);
    }
    fragColor = vec4(scene.rgb, scene.a * coverage);
}
