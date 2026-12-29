package com.example.game.gl

import android.opengl.GLES30
import android.util.Log

class ShaderProgram(vertexSource: String, fragmentSource: String) {

    val programId: Int

    init {
        val vert = compileShader(GLES30.GL_VERTEX_SHADER, vertexSource)
        val frag = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSource)
        programId = GLES30.glCreateProgram()
        GLES30.glAttachShader(programId, vert)
        GLES30.glAttachShader(programId, frag)
        GLES30.glLinkProgram(programId)
        val status = IntArray(1)
        GLES30.glGetProgramiv(programId, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            val info = GLES30.glGetProgramInfoLog(programId)
            GLES30.glDeleteProgram(programId)
            GLES30.glDeleteShader(vert)
            GLES30.glDeleteShader(frag)
            throw RuntimeException("Shader link failed: $info")
        }
        GLES30.glDeleteShader(vert)
        GLES30.glDeleteShader(frag)
    }

    fun use() {
        GLES30.glUseProgram(programId)
    }

    fun uniformLocation(name: String): Int = GLES30.glGetUniformLocation(programId, name)

    fun release() {
        GLES30.glDeleteProgram(programId)
    }

    private fun compileShader(type: Int, src: String): Int {
        val id = GLES30.glCreateShader(type)
        GLES30.glShaderSource(id, src)
        GLES30.glCompileShader(id)
        val status = IntArray(1)
        GLES30.glGetShaderiv(id, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val info = GLES30.glGetShaderInfoLog(id)
            Log.e("ShaderProgram", "Compile failed ($type): $info")
            GLES30.glDeleteShader(id)
            throw RuntimeException("Shader compile failed: $info")
        }
        return id
    }

    companion object {
        const val MAIN_VERTEX = """#version 300 es
precision highp float;

layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec3 aColor;
layout(location = 3) in vec4 aMat; // x=metallic, y=roughness, z=emissive, w=surfaceId

uniform mat4 uModel;
uniform mat4 uViewProj;
uniform float uCurveX;
uniform float uCurveY;
uniform float uNoCurve;

out vec3 vWorldPos;
out vec3 vNormal;
out vec3 vColor;
out vec4 vMat;
out vec3 vLocalPos;

void main() {
    vec4 wp = uModel * vec4(aPos, 1.0);
    vLocalPos = aPos;
    vWorldPos = wp.xyz;

    float curveMask = 1.0 - uNoCurve;
    float dz = max(0.0, -wp.z);
    wp.x += uCurveX * dz * dz * 0.00095 * curveMask;
    wp.y += uCurveY * dz * dz * 0.00042 * curveMask;

    vNormal = normalize(mat3(uModel) * aNormal);
    vColor = aColor;
    vMat = aMat;

    gl_Position = uViewProj * wp;
}
"""

        const val MAIN_FRAGMENT = """#version 300 es
precision highp float;

in vec3 vWorldPos;
in vec3 vNormal;
in vec3 vColor;
in vec4 vMat; // x=metallic, y=roughness, z=emissive, w=surfaceId
in vec3 vLocalPos;

uniform vec3 uCamPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uSkyZenith;
uniform vec3 uSkyHorizon;
uniform vec3 uGroundAmbient;
uniform vec3 uFogColor;
uniform float uFogDensity;
uniform float uRoadScrollZ;
uniform float uHeadlightStrength;
uniform vec3 uPlayerPos;
uniform float uQuality; // 0=Low, 1=Med, 2=High, 3=Ultra
uniform vec3 uTintColor;
uniform float uTintAmount;
uniform float uTintPaintOnly;
uniform float uBrakeGlow;
uniform float uEmissiveBoost;
uniform float uTime;
uniform float uIsRaceMode;
uniform float uCornerAlert;

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

vec3 toLinear(vec3 c) {
    return pow(max(c, vec3(0.0001)), vec3(2.2));
}

vec3 acesFilm(vec3 x) {
    const float a = 2.51;
    const float b = 0.03;
    const float c = 2.43;
    const float d = 0.59;
    const float e = 0.14;
    return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
}

void main() {
    vec3 N = normalize(vNormal);
    vec3 V = normalize(uCamPos - vWorldPos);
    vec3 L = normalize(uSunDir);

    float metallic = clamp(vMat.x, 0.0, 1.0);
    float roughness = clamp(vMat.y, 0.06, 1.0);
    float emissive = vMat.z;
    float surfId = vMat.w;
    float isClearcoatPaint = step(4.5, surfId) * step(surfId, 5.5);
    float effectiveTint = uTintAmount * mix(1.0, isClearcoatPaint, uTintPaintOnly);
    vec3 baseSrgb = mix(vColor, uTintColor, effectiveTint);

    // Procedural surface detail (sharp at all distances, zero texture memory)
    if (surfId > 0.5 && surfId < 1.5) {
        // FIA circuit asphalt / highway deck with subtle rubber racing line, lane markings & red/white curbs
        float wz = vWorldPos.z - uRoadScrollZ;
        float wx = vWorldPos.x;

        if (uQuality >= 1.0) {
            float grain = (hash21(floor(vec2(wx * 5.2, wz * 3.4))) - 0.5) * 0.036;
            float micro = (uQuality >= 2.0) ? (hash21(floor(vec2(wx * 14.0, wz * 9.0))) - 0.5) * 0.015 : 0.0;
            // Subtle darker tire-rubber racing groove (safe squared term, never negative pow!)
            float gTerm = abs(wx) - 2.6;
            float groove = exp(-(gTerm * gTerm) * 0.22) * 0.038;
            baseSrgb = clamp(baseSrgb + vec3(grain + micro - groove), vec3(0.06), vec3(1.0));
            roughness = clamp(roughness + grain * 1.3 - groove * 1.6, 0.34, 0.92);
        }

        if (uIsRaceMode > 0.5) {
            // Track outer white boundary lines at +-8.15m
            float trackEdge = smoothstep(0.16, 0.06, abs(abs(wx) - 8.15));
            baseSrgb = mix(baseSrgb, vec3(0.95, 0.96, 0.94), trackEdge * 0.95);

            // FIA red-and-white racing curbs along shoulders (x = 8.4 .. 9.35m)
            float onCurb = step(8.28, abs(wx)) * step(abs(wx), 9.45);
            float curbSeg = step(0.5, fract(wz * 0.22));
            vec3 curbColor = mix(vec3(0.94, 0.95, 0.93), vec3(0.92, 0.14, 0.12), curbSeg);
            float curbFade = mix(0.92, 1.0, uCornerAlert);
            baseSrgb = mix(baseSrgb, curbColor, onCurb * curbFade);

            // Subtle crisp dashed sector/lane reference lines at +-2.75m
            float dash = step(0.58, fract(wz * 0.085));
            float innerLine = smoothstep(0.08, 0.03, abs(abs(wx) - 2.75)) * dash;
            baseSrgb = mix(baseSrgb, vec3(0.86, 0.89, 0.92), innerLine * 0.38);

            // Subtle worn runoff strip between curb and barrier + guardrail contact Ambient Occlusion
            float runoff = smoothstep(9.4, 9.55, abs(wx));
            baseSrgb = mix(baseSrgb, vec3(0.24, 0.26, 0.29), runoff * 0.85);
            float barrierAo = 1.0 - smoothstep(9.15, 10.05, abs(wx)) * 0.36;
            baseSrgb *= barrierAo;
        } else {
            // Highway outer white lines at +-7.18m
            float outerLine = smoothstep(0.14, 0.06, abs(abs(wx) - 7.18));
            baseSrgb = mix(baseSrgb, vec3(0.92, 0.93, 0.90), outerLine * 0.92);

            // Shoulder rumble tint outside 7.5
            float shoulder = smoothstep(7.35, 7.65, abs(wx));
            float rumble = smoothstep(0.5, 0.7, sin(wz * 2.5)) * smoothstep(0.32, 0.05, abs(abs(wx) - 7.55));
            baseSrgb = mix(baseSrgb, baseSrgb * 0.82, shoulder * 0.55);
            baseSrgb = mix(baseSrgb, vec3(0.88, 0.54, 0.14), rumble * 0.62);

            // Inner lane dashes at x = -3.6, +3.6
            float dash = step(0.42, fract(wz * 0.095));
            float innerDash = smoothstep(0.11, 0.05, abs(abs(wx) - 3.6)) * dash;
            baseSrgb = mix(baseSrgb, vec3(0.88, 0.90, 0.88), innerDash * 0.88);

            // Center divider double amber line at x = 0
            float centerDouble = smoothstep(0.10, 0.04, abs(abs(wx) - 0.16));
            baseSrgb = mix(baseSrgb, vec3(0.96, 0.72, 0.18), centerDouble * 0.95);
        }
    } else if (surfId > 1.5 && surfId < 2.5) {
        // Skyscraper procedural glowing window grid
        vec2 winUv = vec2(vLocalPos.x + vLocalPos.z, vLocalPos.y);
        float cellX = fract(winUv.x * 0.52);
        float cellY = fract(winUv.y * 0.38);
        vec2 id = floor(vec2(winUv.x * 0.52, winUv.y * 0.38));
        float isWin = step(0.22, cellX) * step(cellX, 0.78) * step(0.24, cellY) * step(cellY, 0.76);
        float sideMask = step(abs(N.y), 0.5);
        float lit = step(0.42, hash21(id + vec2(3.1, 7.7)));
        vec3 warmWin = mix(vec3(1.0, 0.82, 0.48), vec3(0.32, 0.88, 1.0), step(0.55, hash21(id * 1.7)));
        float winPower = isWin * sideMask * lit * (0.45 + 0.9 * uHeadlightStrength);
        baseSrgb = mix(baseSrgb, warmWin, isWin * sideMask * lit * 0.85);
        emissive = max(emissive, winPower * 1.25);
    } else if (surfId > 2.5 && surfId < 3.5) {
        // Dynamic ocean / shimmering water surface
        float wz = vWorldPos.z - uRoadScrollZ * 0.6;
        float wave = sin(vWorldPos.x * 0.35 + uTime * 1.6) * cos(wz * 0.22 + uTime * 1.1);
        N = normalize(vec3(wave * 0.14, 1.0, cos(wz * 0.3 - uTime) * 0.12));
        baseSrgb += vec3(0.04, 0.09, 0.12) * wave;
        roughness = 0.14;
    } else if (surfId > 3.5 && surfId < 4.5) {
        // Brake / taillight reactive material
        emissive = max(emissive, uBrakeGlow);
        baseSrgb = mix(baseSrgb, vec3(1.0, 0.14, 0.10), clamp(uBrakeGlow * 0.65, 0.0, 1.0));
    }

    vec3 baseColor = toLinear(baseSrgb);
    vec3 sunColLin = toLinear(uSunColor);
    vec3 skyZenLin = toLinear(uSkyZenith);
    vec3 skyHorLin = toLinear(uSkyHorizon);
    vec3 groundLin = toLinear(uGroundAmbient);
    vec3 fogLin = toLinear(uFogColor);

    // Three-point automotive lighting: rich warm sun key + cool sky fill + grounded hemisphere ambient
    float hemi = N.y * 0.5 + 0.5;
    vec3 ambientColor = mix(groundLin, mix(skyHorLin, skyZenLin, 0.55), hemi);

    float ndl = max(dot(N, L), 0.0);
    vec3 Lfill = normalize(vec3(-L.x * 0.65, 0.54, 0.78));
    float ndFill = max(dot(N, Lfill), 0.0);
    vec3 fillLight = mix(skyHorLin, vec3(0.68, 0.90, 1.0), 0.42) * ndFill * 0.48;

    // Preserve rich vibrant pigment under automotive clearcoat instead of crushing diffuse with metallic!
    float diffuseKeep = mix(1.0 - metallic * 0.56, 0.94, isClearcoatPaint);
    vec3 totalIrradiance = sunColLin * ndl * 1.20 + fillLight + ambientColor * 0.78;
    vec3 diffuse = baseColor * diffuseKeep * totalIrradiance;

    // Specular (GGX-inspired lobe)
    vec3 H = normalize(L + V);
    float ndh = clamp(dot(N, H), 0.0001, 1.0);
    float ndv = clamp(dot(N, V), 0.0, 1.0);
    float specRough = mix(roughness, 0.16, isClearcoatPaint * 0.65);
    float shininess = mix(180.0, 8.0, specRough * specRough);
    float specPower = pow(ndh, shininess) * mix(2.1, 0.14, specRough);
    vec3 f0 = mix(vec3(0.045), baseColor, metallic * (1.0 - isClearcoatPaint * 0.5));
    float fresnel = pow(max(1.0 - ndv, 0.0001), 4.0);
    vec3 specColor = mix(f0, vec3(1.0), fresnel * (1.0 - specRough * 0.65));
    vec3 specular = specColor * sunColLin * specPower * (0.35 + 0.65 * ndl);

    // Secondary soft clearcoat fill sheen so curved hoods & rear bumpers catch studio/sky highlights
    vec3 H2 = normalize(Lfill + V);
    float ndh2 = clamp(dot(N, H2), 0.0001, 1.0);
    float coatSpec = pow(ndh2, 46.0) * isClearcoatPaint * 0.28;
    specular += mix(skyHorLin, vec3(1.0), 0.55) * coatSpec;

    // Sky reflection sheen on clearcoat cars and sunlit/damp asphalt
    vec3 R = reflect(-V, N);
    float skyReflFactor = clamp(R.y * 0.55 + 0.45, 0.0, 1.0);
    vec3 envRefl = mix(skyHorLin * 0.72, skyZenLin, skyReflFactor);
    float isRoadSurf = step(0.5, surfId) * step(surfId, 1.5);
    float reflBase = mix((1.0 - roughness) * mix(0.18, 0.68, metallic), 0.62, isClearcoatPaint);
    reflBase = mix(reflBase, 0.14, isRoadSurf * step(1.0, uQuality));
    float reflStrength = reflBase * (0.16 + 0.84 * fresnel);
    if (isRoadSurf > 0.5 && uQuality >= 1.0) {
        // Controlled grazing Fresnel road sheen reflecting sky & golden sun shimmer
        float roadSheen = pow(max(1.0 - ndv, 0.0001), 4.2);
        float sunTrack = pow(max(dot(R, L), 0.0001), 34.0);
        reflStrength = max(reflStrength, roadSheen * 0.15);
        envRefl += sunColLin * sunTrack * 0.34 * (0.30 + 0.70 * roadSheen);
    }
    if (uQuality < 1.0) {
        reflStrength *= 0.42;
    }

    // Headlight pools projected onto track/asphalt ahead
    vec3 headlightAdd = vec3(0.0);
    if (uHeadlightStrength > 0.05 && uQuality >= 1.0 && surfId > 0.5 && surfId < 1.5) {
        vec2 rel = vWorldPos.xz - uPlayerPos.xz;
        float forwardDist = -rel.y;
        if (forwardDist > 1.5 && forwardDist < 54.0) {
            float coneWidth = 1.6 + forwardDist * 0.16;
            float lTerm = (rel.x + 0.68) / coneWidth;
            float rTerm = (rel.x - 0.68) / coneWidth;
            float leftBeam = exp(-(lTerm * lTerm) * 1.4);
            float rightBeam = exp(-(rTerm * rTerm) * 1.4);
            float distFade = (1.0 - forwardDist / 54.0);
            distFade *= distFade;
            headlightAdd = vec3(1.0, 0.94, 0.78) * (leftBeam + rightBeam) * distFade * uHeadlightStrength * 0.75;
        }
    }

    // Subtle crimson taillight ground reflection bounce behind player car on asphalt
    vec3 tailBounceAdd = vec3(0.0);
    if (uQuality >= 1.0 && surfId > 0.5 && surfId < 1.5) {
        vec2 relBack = vWorldPos.xz - uPlayerPos.xz;
        if (relBack.y > 1.2 && relBack.y < 8.5) {
            float tx = relBack.x / 1.45;
            float tz = (relBack.y - 2.6) / 3.2;
            float glowPool = exp(-(tx * tx * 1.1 + tz * tz * 0.85));
            tailBounceAdd = vec3(1.0, 0.14, 0.10) * glowPool * (0.16 + 0.26 * uHeadlightStrength);
        }
    }

    vec3 color = diffuse + specular + envRefl * reflStrength + headlightAdd + tailBounceAdd;
    color += baseColor * (emissive + uEmissiveBoost);

    // Subtle crisp edge rim highlight on glossy vehicles so silhouettes pop cleanly even at night
    if (isClearcoatPaint > 0.5) {
        float rim = pow(max(1.0 - ndv, 0.0001), 3.0) * smoothstep(-0.2, 0.8, N.y + 0.25);
        color += mix(skyHorLin, vec3(0.95, 0.98, 1.0), 0.5) * rim * 0.28;
    }

    // Soft exponential-squared atmospheric fog with subtle Mie forward sun scattering
    vec3 viewDirToFrag = normalize(vWorldPos - uCamPos);
    float sunAlign = max(dot(viewDirToFrag, L), 0.0001);
    float mieScatter = pow(sunAlign, 8.0) * 0.20;
    vec3 scatterFog = mix(fogLin, sunColLin * 0.96, mieScatter);

    float dist = length(vWorldPos - uCamPos);
    float fTerm = max(dist * uFogDensity, 0.0);
    float fogFactor = clamp(1.0 - exp(-(fTerm * fTerm)), 0.0, 1.0);
    color = mix(color, scatterFog, fogFactor);

    // Balanced daylight cinematic exposure + ACES filmic tone map + linear -> sRGB gamma encoding
    color = acesFilm(color * 0.98);
    color = pow(max(color, vec3(0.0001)), vec3(1.0 / 2.2));

    fragColor = vec4(color, 1.0);
}
"""

        const val SKY_VERTEX = """#version 300 es
precision highp float;

layout(location = 0) in vec2 aPos;
out vec2 vUv;

void main() {
    vUv = aPos * 0.5 + 0.5;
    gl_Position = vec4(aPos, 0.9999, 1.0);
}
"""

        const val SKY_FRAGMENT = """#version 300 es
precision highp float;

in vec2 vUv;

uniform vec3 uSkyZenith;
uniform vec3 uSkyMid;
uniform vec3 uSkyHorizon;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform float uStarIntensity;
uniform float uTime;
uniform float uAspect;
uniform float uPitchOffset;

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(234.34, 435.345));
    p += dot(p, p + 34.23);
    return fract(p.x * p.y);
}

void main() {
    float h = clamp(vUv.y + uPitchOffset, 0.0, 1.0);
    vec3 sky = mix(uSkyHorizon, uSkyMid, smoothstep(0.0, 0.34, h));
    sky = mix(sky, uSkyZenith, smoothstep(0.28, 0.88, h));

    // Controlled sunrise horizon glow band & soft sun disc higher above horizon so lane stays crystal clear
    vec2 dir = vec2((vUv.x - 0.5) * uAspect, vUv.y - 0.36 + uPitchOffset * 0.4);
    vec2 sunPos = vec2(uSunDir.x * 0.46 * uAspect, clamp(uSunDir.y * 0.58, 0.14, 0.48));
    float d = length(dir - sunPos);
    float halo = exp(-d * 4.8) * 0.22;
    float wideBand = exp(-abs(vUv.y - 0.38 + uPitchOffset * 0.25) * 8.5) * (1.0 - uStarIntensity * 0.85) * 0.08;
    float disc = smoothstep(0.044, 0.024, d) * 0.48;
    // Soft diagonal atmospheric sun god-ray shafts radiating outward
    vec2 rayDelta = dir - sunPos;
    float rayAng = atan(rayDelta.y, rayDelta.x);
    float rayWave = 0.5 + 0.5 * sin(rayAng * 9.0 + uTime * 0.08);
    float rayWave2 = 0.5 + 0.5 * cos(rayAng * 15.0 - uTime * 0.05);
    float shafts = (rayWave * 0.6 + rayWave2 * 0.4) * exp(-d * 3.2) * smoothstep(0.03, 0.14, d) * (1.0 - uStarIntensity * 0.92) * 0.055;
    sky = clamp(sky + uSunColor * (halo + wideBand + disc + shafts), vec3(0.0), vec3(1.0));

    // Crisp airy stylized horizontal cloud streaks glowing in warm sunlight
    float cloudBand = smoothstep(0.18, 0.38, h) * (1.0 - smoothstep(0.45, 0.74, h));
    float c1 = sin((vUv.x * 8.2 + uTime * 0.012)) * sin((vUv.y * 19.0));
    float c2 = sin((vUv.x * 15.0 - uTime * 0.008) + 1.5) * cos((vUv.y * 28.0));
    float cloud = smoothstep(0.24, 0.82, c1 * 0.55 + c2 * 0.45) * cloudBand * (1.0 - uStarIntensity * 0.75);
    sky = mix(sky, mix(uSkyHorizon, vec3(0.98, 0.96, 0.88), 0.45), cloud * 0.28);

    // Starfield in night metropolis biome
    if (uStarIntensity > 0.05 && h > 0.18) {
        vec2 starGrid = floor(vec2(vUv.x * 120.0 * uAspect, vUv.y * 85.0));
        float rnd = hash21(starGrid);
        if (rnd > 0.992) {
            float twinkle = 0.65 + 0.35 * sin(uTime * 3.0 + rnd * 120.0);
            float starMask = smoothstep(0.18, 0.48, h) * twinkle * uStarIntensity;
            sky += vec3(0.88, 0.94, 1.0) * starMask * 0.95;
        }
    }

    fragColor = vec4(sky, 1.0);
}
"""

        /**
         * Animated volumetric combustion exhaust flame shader (zero cubes, smooth tapered jet).
         * Vertex layout: aPos(3), aNormal(3), aUv(2: x=angle01, y=along01 from pipe mouth 0 to tip 1)
         */
        const val FLAME_VERTEX = """#version 300 es
precision highp float;

layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUv;

uniform mat4 uModel;
uniform mat4 uViewProj;
uniform float uTime;
uniform float uSeed;
uniform float uBurst;
uniform float uCurveX;
uniform float uCurveY;

out vec2 vUv;
out vec3 vNormalW;
out vec3 vWorldPos;
out float vNoise;

void main() {
    float along = aUv.y;
    float ang = aUv.x * 6.2831853;

    // Fast organic turbulence scrolling backward along the flame plume
    float flow1 = sin(along * 12.0 - uTime * 46.0 + uSeed * 5.7 + ang * 2.0);
    float flow2 = cos(along * 21.0 - uTime * 68.0 - uSeed * 3.1 - ang * 3.0);
    float turb = (flow1 * 0.6 + flow2 * 0.4);

    vec3 pos = aPos;
    float radialFlutter = 1.0 + turb * 0.22 * smoothstep(0.05, 0.85, along) * (0.9 + 0.35 * uBurst);
    pos.x *= radialFlutter;
    pos.y *= radialFlutter;
    // Slight flickering length extension near the outer tip
    pos.z += (turb * 0.14 * along + sin(uTime * 55.0 + uSeed * 9.3) * 0.08 * along) * (1.0 + uBurst * 0.5);

    vec4 wp = uModel * vec4(pos, 1.0);
    float dz = max(0.0, -wp.z);
    wp.x += uCurveX * dz * dz * 0.00095;
    wp.y += uCurveY * dz * dz * 0.00042;

    vUv = aUv;
    vNormalW = normalize(mat3(uModel) * aNormal);
    vWorldPos = wp.xyz;
    vNoise = turb * 0.5 + 0.5;
    gl_Position = uViewProj * wp;
}
"""

        const val FLAME_FRAGMENT = """#version 300 es
precision highp float;

in vec2 vUv;
in vec3 vNormalW;
in vec3 vWorldPos;
in float vNoise;

uniform vec3 uCamPos;
uniform float uTime;
uniform float uSeed;
uniform float uIntensity;
uniform float uHeatGlow;
uniform float uIsCore; // 1.0 = inner incandescent blue-white core, 0.0 = outer fiery orange-yellow plume

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 34.12);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

void main() {
    float along = vUv.y;
    float ang = vUv.x;

    // Scrolling multi-octave flame flicker
    float n1 = noise(vec2(ang * 6.0 + uSeed, along * 5.2 - uTime * 22.0));
    float n2 = noise(vec2(ang * 12.0 - uSeed * 1.7, along * 11.5 - uTime * 34.0));
    float flameTex = n1 * 0.65 + n2 * 0.35;

    // Soft silhouette edge fade using view-angle Fresnel so cylinder has zero hard edges
    vec3 V = normalize(uCamPos - vWorldPos);
    vec3 N = normalize(vNormalW);
    float ndv = abs(dot(N, V));
    float edgeSoft = pow(clamp(ndv, 0.0001, 1.0), mix(1.35, 0.9, uIsCore));

    // Irregular flickering length dissolve near tail
    float cutoff = mix(0.95, 0.72, flameTex * 0.65 + vNoise * 0.35);
    float lenAlpha = smoothstep(0.0, 0.08, along) * (1.0 - smoothstep(cutoff * 0.55, cutoff, along));
    // Hot glow right at the exhaust lip
    float nozzleHot = exp(-along * 7.5) * max(uIntensity, uHeatGlow * 0.85);

    vec3 col;
    float alpha;
    if (uIsCore > 0.5) {
        // Electric white-hot nozzle core transitioning into piercing cyan-cobalt plasma jet
        vec3 whiteHot = vec3(1.0, 1.0, 1.0);
        vec3 cyanBlue = vec3(0.10, 0.78, 1.0);
        vec3 deepBlue = vec3(0.04, 0.38, 1.0);
        col = mix(whiteHot, cyanBlue, smoothstep(0.02, 0.36, along));
        col = mix(col, deepBlue, smoothstep(0.36, 0.92, along));
        alpha = (lenAlpha * edgeSoft * uIntensity * 1.0) + nozzleHot * 0.62;
    } else {
        // Luminous outer blue-violet rim fading into fiery amber-orange flicker tips
        vec3 brightCyan = vec3(0.24, 0.72, 1.0);
        vec3 hotGold = vec3(1.0, 0.86, 0.34);
        vec3 brightOrange = vec3(1.0, 0.42, 0.08);
        col = mix(brightCyan, hotGold, smoothstep(0.05, 0.38, along + (flameTex - 0.5) * 0.22));
        col = mix(col, brightOrange, smoothstep(0.38, 0.94, along));
        alpha = (lenAlpha * edgeSoft * (0.72 + 0.48 * flameTex) * uIntensity) + nozzleHot * 0.45;
    }

    alpha = clamp(alpha, 0.0, 1.0);
    if (alpha < 0.01) discard;
    fragColor = vec4(col * (1.55 + nozzleHot * 0.95), alpha);
}
"""

        /**
         * Soft GPU billboarded particle & contact-shadow shader (zero primitive cubes!).
         * uKind: 0 = spark needle streak, 1 = soft radial smoke/dust puff, 2 = impact flash glow,
         *        3 = soft oval vehicle ground shadow, 4 = soft circular exhaust ember
         */
        const val PARTICLE_VERTEX = """#version 300 es
precision highp float;

layout(location = 0) in vec2 aQuadPos; // [-0.5 .. +0.5]

uniform mat4 uViewProj;
uniform vec3 uCenter;
uniform vec3 uRight;
uniform vec3 uUp;
uniform vec2 uSize;
uniform float uCurveX;
uniform float uCurveY;

out vec2 vUv;

void main() {
    vUv = aQuadPos + 0.5;
    vec3 wp = uCenter + uRight * (aQuadPos.x * uSize.x) + uUp * (aQuadPos.y * uSize.y);
    float dz = max(0.0, -wp.z);
    wp.x += uCurveX * dz * dz * 0.00095;
    wp.y += uCurveY * dz * dz * 0.00042;
    gl_Position = uViewProj * vec4(wp, 1.0);
}
"""

        const val PARTICLE_FRAGMENT = """#version 300 es
precision highp float;

in vec2 vUv;

uniform vec3 uColor;
uniform float uAlpha;
uniform float uKind;

out vec4 fragColor;

void main() {
    vec2 p = vUv - 0.5;
    float a = 0.0;
    vec3 col = uColor;

    if (uKind < 0.5) {
        // 0: Velocity-aligned glowing spark streak (bright white-gold core tapering cleanly to needle ends)
        float dx = abs(p.x) * 2.0; // along streak length
        float dy = abs(p.y) * 2.0; // thickness
        float lengthFade = pow(max(1.0 - dx, 0.0001), 1.4);
        float widthFade = exp(-dy * dy * 14.0);
        float core = exp(-dy * dy * 38.0) * (1.0 - dx * 0.7);
        col = mix(uColor, vec3(1.0, 0.99, 0.92), clamp(core * 0.9, 0.0, 1.0));
        a = lengthFade * widthFade * uAlpha;
    } else if (uKind < 1.5) {
        // 1: Soft multi-lobe radial smoke / dust puff
        float r = length(p) * 2.0;
        float puff = smoothstep(1.0, 0.12, r);
        puff = puff * puff;
        // Subtle inner highlight puff variation
        float inner = smoothstep(0.65, 0.0, length(p - vec2(-0.08, 0.10)) * 2.0);
        col = uColor * (0.85 + 0.25 * inner);
        a = puff * uAlpha;
    } else if (uKind < 2.5) {
        // 2: Bright radiant impact flash orb
        float r = length(p) * 2.0;
        float halo = exp(-r * r * 5.2);
        float core = exp(-r * r * 18.0);
        col = mix(uColor, vec3(1.0, 1.0, 0.95), core);
        a = clamp(halo * uAlpha, 0.0, 1.0);
    } else if (uKind < 3.5) {
        // 3: Soft elliptical vehicle contact shadow on asphalt
        vec2 ep = vec2(p.x * 2.0, p.y * 2.0);
        float r = length(ep);
        a = smoothstep(1.0, 0.35, r) * uAlpha;
        col = vec3(0.01, 0.015, 0.025);
    } else {
        // 4: Tiny soft glowing round ember
        float r = length(p) * 2.0;
        a = exp(-r * r * 6.0) * uAlpha;
        col = mix(uColor, vec3(1.0, 0.98, 0.92), smoothstep(0.5, 0.0, r));
    }

    if (a < 0.01) discard;
    fragColor = vec4(col, a);
}
"""
    }
}
