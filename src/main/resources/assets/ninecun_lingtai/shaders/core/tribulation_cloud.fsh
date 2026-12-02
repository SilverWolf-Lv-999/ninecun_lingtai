#version 150
uniform sampler2D Sampler0;
uniform vec3 CloudEye;
uniform vec3 FlashSource;
uniform float CloudProgress;
uniform float CloudTime;
uniform float SkyLight;
in vec3 volumePoint;
out vec4 fragColor;

mat2 turn(float a) {
    return mat2(cos(a), sin(a), -sin(a), cos(a));
}

// Positive values are inside a bank. Twist the large scale structure only;
// fine billows retain their round cross section as the arms wind inward.
float field(vec3 p, float gather) {
    float r = length(p.xz);
    vec2 xy = turn(0.06*CloudTime) * p.xz;
    vec2 spiral = turn(3.6*(1.0-r)*gather) * xy;
    float mass = texture(Sampler0, spiral*0.92+vec2(0.27,0.48)).r;
    float lobes = texture(Sampler0, xy*1.85 + 0.18*spiral + vec2(0.11*p.y,0.017*CloudTime)).r;
    float ripple = texture(Sampler0, xy*4.3 + vec2(p.y*0.18,0.31)).r;
    float angle = atan(xy.y,xy.x) - 1.85*log(max(r,0.055))*gather;
    float arm = 0.5 + 0.5*cos(2.0*angle + 1.45*mass);
    float middle = 0.52 + 0.12*(1.0-arm) + 0.13*(1.0-smoothstep(0.1,0.32,r));
    float thickness = 0.012+0.24*mass+0.24*lobes+0.066*ripple+0.20*arm*gather;
    float outer = (0.78+0.24*(mass-0.45)+0.11*(lobes-0.45)-r)*1.6;
    float inner = (r - (0.105 + 0.78*(1.0-gather)) + 0.075*(mass-0.45)
                    + 0.05*(p.y-0.5))*1.65;
    float rim = smoothstep(-0.015,0.22,min(outer,inner));
    return min(thickness*rim-abs(p.y-middle), min(outer,inner));
}

void main() {
    vec3 rd = normalize(volumePoint-CloudEye);
    vec3 inv = 1.0/(sign(rd+vec3(1e-7))*max(abs(rd),vec3(1e-5)));
    vec3 a=(vec3(-1,0,-1)-CloudEye)*inv, b=(vec3(1,1,1)-CloudEye)*inv;
    vec3 nearT=min(a,b), farT=max(a,b);
    float begin=max(0.0,max(max(nearT.x,nearT.y),nearT.z));
    float end=min(min(farT.x,farT.y),farT.z);
    if (end<=begin) discard;
    float gather = smoothstep(0.0,1.0,CloudProgress);
    float stepSize = (end-begin)/32.0;
    float t = begin;
    float depth = 0.0;
    float surface = -1.0;
    float previous = field(CloudEye+rd*begin,gather);
    for (int i=0;i<32;++i) {
        t += stepSize;
        float d = field(CloudEye+rd*t,gather);
        if (d > 0.0) {
            if (surface < 0.0) {
                surface = mix(t-stepSize,t,clamp(-previous/max(0.00001,d-previous),0.0,1.0));
            }
            depth += min(1.0,d*23.0)*stepSize;
        }
        if (depth > 0.26) break;
        previous = d;
    }
    if (surface < 0.0) discard;
    vec3 p = CloudEye+rd*surface;
    float eps = 0.012;
    vec3 gradient = vec3(field(p+vec3(eps,0,0),gather)-field(p-vec3(eps,0,0),gather),
                         field(p+vec3(0,eps,0),gather)-field(p-vec3(0,eps,0),gather),
                         field(p+vec3(0,0,eps),gather)-field(p-vec3(0,0,eps),gather));
    vec3 normal = -normalize(gradient*vec3(1,2.4,1)+vec3(0.00001));
    vec2 xy = turn(0.06*CloudTime)*p.xz;
    vec2 uv = xy*1.32 + 0.16*turn(3.6*(1.0-length(xy))*gather)*xy;
    float broad = texture(Sampler0,uv+vec2(0.27,0.48)).r;
    float grain = texture(Sampler0,1.85*xy+vec2(0.11*p.y,0.017*CloudTime)).r;
    float angle = atan(xy.y,xy.x) - 1.85*log(max(length(xy),0.055))*gather;
    float arm = 0.5+0.5*cos(2.0*angle+1.45*broad);
    float sun = clamp(0.48+0.52*dot(normal,normalize(vec3(-0.72,-0.46,0.5))),0.0,1.0);
    float relief = clamp(0.43*grain + 0.29*broad + 0.27*arm + 0.28*sun,0.0,1.0);
    vec3 color=mix(vec3(0.047,0.057,0.077),vec3(0.76,0.79,0.82),smoothstep(0.29,0.93,relief));
    color *= mix(0.48,1.0,SkyLight);
    vec2 off = p.xz-FlashSource.xy;
    color += vec3(0.49,0.69,1.0)*exp(-dot(off,off)*22.0)*FlashSource.z*(0.6+grain);
    float fade = smoothstep(0.0,0.46,CloudProgress);
    float alpha = (1.0-exp(-depth*(7.0+13.0*gather)))*fade;
    if (alpha<0.006) discard;
    fragColor = vec4(color,alpha);
}
