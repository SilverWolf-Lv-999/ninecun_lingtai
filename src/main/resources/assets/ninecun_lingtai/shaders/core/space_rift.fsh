#version 150

in vec3 localPosition;
in vec2 restPosition;
flat in vec3 facetNormal;
flat in float pieceSeed;
flat in float cavity;
flat in float sidewall;
in float edgeDistance;
in float viewDistance;
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform sampler2D Sampler3;
uniform sampler2D Sampler4;
uniform vec4 TransitPlane;
uniform vec3 TransitCenter;
uniform vec3 SourceDelta;
uniform vec3 SourceSky;
uniform vec3 SourceLight;
uniform vec3 DestinationLight;
uniform float ClientGamma;
uniform vec2 FacetLight;
uniform float HasDestination;
uniform mat4 TerrainBasis;
uniform vec3 TerrainOrigin;
uniform vec3 TerrainSky;
uniform vec3 RiftEye;
uniform vec3 RiftUp;
uniform vec3 RiftSun;
uniform vec3 LocalSky;
uniform float RiftAge;
uniform float TransitOpacity;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
out vec4 fragColor;

vec2 unpackUV(vec4 value) {
    vec4 bytes = round(value * 255.0);
    return (bytes.rb + 256.0 * bytes.ga) / 65535.0;
}

vec3 illumination(ivec2 levels,vec3 environment) {
    if (environment.z > 0.5) return texelFetch(Sampler4,levels,0).rgb;
    vec2 value = vec2(levels) / 15.0;
    vec2 light = mix(value / (4.0-3.0*value),vec2(1.0),environment.x);
    float b = light.x * 1.5;
    float g = b * ((b*0.6+0.4)*0.6+0.4);
    float blue = b * (b*b*0.6+0.4);
    vec3 rgb = clamp(vec3(b,g,blue) + light.y * environment.y * vec3(0.97,0.97,1.0),0.0,1.0);
    rgb = mix(rgb,vec3(0.75),0.04);
    return mix(rgb,1.0-pow(1.0-rgb,vec3(4)),clamp(ClientGamma,0.0,1.0));
}

vec3 destination(sampler2D volume,vec3 origin,vec3 ray,vec3 skyColor,vec3 environment) {
    ivec3 cell = ivec3(floor(origin));
    ivec3 stepDir = ivec3(sign(ray));
    vec3 stride = 1.0 / max(abs(ray),vec3(0.00001));
    vec3 next = mix(fract(origin),1.0-fract(origin),step(vec3(0),ray)) * stride;
    vec3 sky = skyColor * (0.91 + 0.09 * max(ray.y,0.0));
    float travel = 0.0;
    ivec2 roomLight = ivec2(0);
    int face = 1;
    for (int i = 0; i < 88; i++) {
        if (any(lessThan(cell,ivec3(0))) || any(greaterThanEqual(cell,ivec3(32,24,32)))) break;
        vec2 voxel = texelFetch(volume,ivec2(cell.x,cell.y + 24 * cell.z),0).rg;
        int packedLight = int(round(voxel.g * 255.0));
        ivec2 levels = ivec2(packedLight & 15,packedLight >> 4);
        if (i == 0) roomLight = levels;
        int material = int(round(voxel.r * 255.0));
        if (material != 0) {
            ivec2 entry = ivec2(face * 3,768 + material);
            vec2 uv0 = unpackUV(texelFetch(volume,entry,0));
            vec2 uv1 = unpackUV(texelFetch(volume,entry+ivec2(1,0),0));
            vec3 tint = texelFetch(volume,entry+ivec2(2,0),0).rgb;
            vec3 hit = origin + ray * travel;
            vec2 tile = face < 2 ? hit.xz : face < 4 ? vec2(hit.x,-hit.y) : vec2(hit.z,-hit.y);
            if (face == 2 || face == 5) tile.x = -tile.x;
            vec2 atlasSize = vec2(textureSize(Sampler0,0));
            vec2 lo = round(uv0 * atlasSize), hi = round(uv1 * atlasSize);
            ivec2 pixel = ivec2(lo + floor(fract(tile) * max(hi-lo,vec2(1))));
            vec4 surface = texelFetch(Sampler0,pixel,0);
            float light = face == 1 ? 1.0 : face == 0 ? 0.56 : face < 4 ? 0.82 : 0.69;
            if (surface.a > 0.4) return mix(surface.rgb*tint*light*illumination(max(roomLight,levels),environment),
                    sky,0.11 * smoothstep(7.0,22.0,travel));
        }
        roomLight = levels;
        if (next.x < next.y && next.x < next.z) {
            travel = next.x; next.x += stride.x; cell.x += stepDir.x; face = stepDir.x > 0 ? 4 : 5;
        } else if (next.y < next.z) {
            travel = next.y; next.y += stride.y; cell.y += stepDir.y; face = stepDir.y > 0 ? 0 : 1;
        } else {
            travel = next.z; next.z += stride.z; cell.z += stepDir.z; face = stepDir.z > 0 ? 2 : 3;
        }
    }
    return sky;
}

vec3 energy(vec3 wall) {
    vec3 p = wall * 6.0;
    p += 0.55 * sin(p.yzx * 1.7 + vec3(RiftAge * 0.25,0.5,-0.6));
    float fold = sin(p.x + p.z * 0.7) + 0.46 * sin(p.y * 2.7 - p.z) + 0.15 * sin(dot(p,vec3(3.1,2.7,4.2)));
    float vein = exp(-abs(fold) * 18.0);
    float halo = exp(-abs(fold) * 2.6);
    vec2 uv = 0.5 + wall.xy * 0.39 + 0.035 * sin(wall.yx * 4.0 + RiftAge * 0.28);
    vec3 filaments = texture(Sampler2,uv).rgb;
    return filaments * vec3(1.25,0.94,1.10) + halo * vec3(0.11,0.014,0.20) + vein * vec3(0.25,0.12,0.33);
}

void main() {
    if (TransitOpacity > 0.0) {
        vec3 ray = normalize(localPosition);
        vec3 delta = TerrainOrigin - TransitCenter;
        float along = dot(ray,TransitPlane.xyz) * TransitPlane.w;
        float side = dot(delta,TransitPlane.xyz) * TransitPlane.w;
        float t = -side / (abs(along) < 0.00001 ? 0.00001 : along);
        bool seesSource = along > 0.0 && (side >= 0.0 || (t > 0.0 && length(delta+ray*t) < 1.46));
        vec3 rgb = seesSource
                ? destination(Sampler3,TerrainOrigin+SourceDelta+ray*max(0.0,t),ray,SourceSky,SourceLight)
                : destination(Sampler1,TerrainOrigin,ray,TerrainSky,DestinationLight);
        fragColor = vec4(rgb,TransitOpacity);
        return;
    }
    float age = min(RiftAge,10.0 - RiftAge);
    if (age <= 0.03) discard;
    float radius = length(restPosition);
    float spread = smoothstep(0.035,0.48,age) * 1.18;
    float aa = max(fwidth(radius),0.0006);
    float alpha = 1.0 - smoothstep(spread - 0.045,spread + aa,radius);
    if (alpha <= 0.01) discard;
    vec3 view = normalize(RiftEye - localPosition);
    vec3 color;
    float opening = smoothstep(0.19,0.88,age);
    if (cavity > 0.5) {
        float angle = atan(restPosition.y,restPosition.x);
        float aperture = opening * (0.69 + 0.047*sin(angle*7.0+1.0) + 0.035*cos(angle*11.0));
        if (radius >= aperture) discard;
        vec3 ray = -view;
        vec3 mouth = vec3(localPosition.xy / 0.81,0.0);
        float proj = dot(ray,mouth);
        vec3 wall = normalize(mouth + ray * (-proj + sqrt(max(0.0,proj*proj + 1.0-dot(mouth,mouth)))));
        color = energy(wall);
        if (HasDestination > 0.5) {
            float nearGate = 1.0 - smoothstep(0.15,1.75,length(RiftEye));
            float rim = smoothstep(aperture-0.25,aperture,radius);
            float pulse = sin(RiftAge*2.95 + wall.x*5.2 - wall.y*2.7);
            float depth = smoothstep(0.13,0.61,color.b + 0.15*pulse);
            float veil = mix(0.26 + 0.65*depth,0.0,nearGate);
            vec3 origin = TerrainOrigin + mat3(TerrainBasis) * vec3(localPosition.xy,0);
            vec3 land = destination(Sampler1,origin,normalize(mat3(TerrainBasis)*ray),TerrainSky,DestinationLight);
            color = mix(land,color,max(veil,rim * (0.94-0.28*nearGate)));
            color += vec3(1.0,0.39,0.81) * depth * depth * (0.42+0.25*pulse) * (1.0-nearGate);
        }
        alpha *= 1.0 - smoothstep(aperture-aa,aperture,radius);
    } else {
        vec3 n = sidewall > 0.5 ? normalize(cross(dFdx(localPosition),dFdy(localPosition))) : normalize(facetNormal);
        n = faceforward(n,-view,n);
        vec3 refl = reflect(-view,n);
        float h = dot(refl,RiftUp);
        float fresnel = pow(1.0 - max(dot(view,n),0.0),3.0);
        float horizon = smoothstep(-0.22,0.12,h);
        vec3 sky = mix(vec3(0.54,0.56,0.60),LocalSky * 0.64 + 0.25,0.58);
        color = mix(vec3(0.033,0.025,0.06),sky * (0.74 + 0.38*pieceSeed),horizon);
        color += vec3(0.35,0.37,0.40) * exp(-abs(h-0.095)*13.0);
        color += vec3(1.0,0.94,0.89) * pow(max(dot(refl,RiftSun),0.0),105.0);
        color += vec3(0.13,0.055,0.23) * fresnel;
        vec3 localLight = texelFetch(Sampler4,ivec2(FacetLight),0).rgb;
        color *= localLight;
        vec2 glintUV = 0.5 + refl.xy * 0.27 + localPosition.xy * 0.13;
        vec3 glow = texture(Sampler2,glintUV + 0.018*sin(RiftAge*1.8+refl.yx*3.7)).rgb;
        float inner = 1.0 - smoothstep(0.52,0.94,radius);
        color += glow * vec3(1.18,0.72,1.00) * inner * (0.71 + fresnel * 0.58);
        float glint = pow(max(0.0,dot(refl,normalize(vec3(-0.22,-0.48,0.85)))),19.0);
        color += vec3(1.42,1.03,1.34) * inner * glint;
        float bevel = 1.0 - smoothstep(0.0,max(fwidth(edgeDistance)*1.1,0.0045),edgeDistance);
        if (sidewall > 0.5) color = mix(color,vec3(0.20,0.13,0.31),0.46) + 0.12*fresnel;
        else color = mix(color,localLight * vec3(0.61,0.65,0.74) * (0.6+0.4*pieceSeed),bevel*0.61);
        float outer = smoothstep(0.65,0.98,radius);
        alpha *= mix(0.055 + 0.57 * bevel,1.0 - outer*(0.26+0.37*pieceSeed),smoothstep(0.16,0.54,age));
    }
    if (alpha < 0.012) discard;
    float fog = smoothstep(FogStart,max(FogStart+0.001,FogEnd),viewDistance);
    fragColor = vec4(mix(color,FogColor.rgb,fog*FogColor.a),alpha);
}
