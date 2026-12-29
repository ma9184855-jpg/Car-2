package com.example.game.world

data class BiomePalette(
    val id: BiomeId,
    val skyZenith: FloatArray,
    val skyMid: FloatArray,
    val skyHorizon: FloatArray,
    val sunDir: FloatArray,
    val sunColor: FloatArray,
    val groundAmbient: FloatArray,
    val fogColor: FloatArray,
    val fogDensity: Float,
    val terrainLeft: FloatArray,
    val terrainRight: FloatArray,
    val rockColor: FloatArray,
    val buildingTint: FloatArray,
    val leftIsWater: Boolean,
    val headlightStrength: Float,
    val starIntensity: Float
)

enum class BiomeId(val label: String, val accentHex: Long) {
    COASTAL_PACIFIC("Coastal", 0xFF28C2FF),
    NEON_METROPOLIS("Metropolis", 0xFF00E5FF),
    RED_ROCK_CANYON("Canyon", 0xFFFF7A3D),
    ALPINE_PASS("Alpine", 0xFF9AE6B4),
    SUNSET_EXPRESSWAY("Sunset", 0xFFFFB038)
}

object BiomePresets {

    val all: List<BiomePalette> = listOf(
        // 1. Coastal Pacific — rich aqua-teal sky melting into warm golden sunrise horizon, emerald coastal water & sunlit olive-green hills
        BiomePalette(
            id = BiomeId.COASTAL_PACIFIC,
            skyZenith = floatArrayOf(0.05f, 0.40f, 0.66f),
            skyMid = floatArrayOf(0.16f, 0.60f, 0.76f),
            skyHorizon = floatArrayOf(0.78f, 0.85f, 0.72f),
            sunDir = floatArrayOf(0.40f, 0.56f, -0.72f),
            sunColor = floatArrayOf(1.0f, 0.90f, 0.70f),
            groundAmbient = floatArrayOf(0.36f, 0.42f, 0.46f),
            fogColor = floatArrayOf(0.60f, 0.74f, 0.70f),
            fogDensity = 0.0024f,
            terrainLeft = floatArrayOf(0.04f, 0.46f, 0.62f),
            terrainRight = floatArrayOf(0.28f, 0.40f, 0.12f),
            rockColor = floatArrayOf(0.34f, 0.38f, 0.18f),
            buildingTint = floatArrayOf(0.74f, 0.80f, 0.84f),
            leftIsWater = true,
            headlightStrength = 0.10f,
            starIntensity = 0.0f
        ),
        // 2. Neon Metropolis — sleek teal-indigo dusk city, crisp skyscraper windows & bright reflections
        BiomePalette(
            id = BiomeId.NEON_METROPOLIS,
            skyZenith = floatArrayOf(0.04f, 0.18f, 0.30f),
            skyMid = floatArrayOf(0.10f, 0.34f, 0.48f),
            skyHorizon = floatArrayOf(0.34f, 0.62f, 0.68f),
            sunDir = floatArrayOf(-0.42f, 0.58f, -0.68f),
            sunColor = floatArrayOf(0.86f, 0.98f, 1.0f),
            groundAmbient = floatArrayOf(0.34f, 0.42f, 0.50f),
            fogColor = floatArrayOf(0.18f, 0.32f, 0.42f),
            fogDensity = 0.0042f,
            terrainLeft = floatArrayOf(0.18f, 0.24f, 0.30f),
            terrainRight = floatArrayOf(0.18f, 0.24f, 0.30f),
            rockColor = floatArrayOf(0.26f, 0.34f, 0.44f),
            buildingTint = floatArrayOf(0.32f, 0.46f, 0.58f),
            leftIsWater = false,
            headlightStrength = 0.90f,
            starIntensity = 0.68f
        ),
        // 3. Red Rock Canyon — bright teal sky into warm lemon-amber desert glow
        BiomePalette(
            id = BiomeId.RED_ROCK_CANYON,
            skyZenith = floatArrayOf(0.06f, 0.42f, 0.64f),
            skyMid = floatArrayOf(0.24f, 0.64f, 0.74f),
            skyHorizon = floatArrayOf(0.84f, 0.76f, 0.56f),
            sunDir = floatArrayOf(-0.40f, 0.58f, -0.70f),
            sunColor = floatArrayOf(1.0f, 0.88f, 0.66f),
            groundAmbient = floatArrayOf(0.40f, 0.36f, 0.30f),
            fogColor = floatArrayOf(0.76f, 0.68f, 0.54f),
            fogDensity = 0.0026f,
            terrainLeft = floatArrayOf(0.64f, 0.46f, 0.26f),
            terrainRight = floatArrayOf(0.58f, 0.42f, 0.22f),
            rockColor = floatArrayOf(0.56f, 0.32f, 0.16f),
            buildingTint = floatArrayOf(0.64f, 0.50f, 0.34f),
            leftIsWater = false,
            headlightStrength = 0.12f,
            starIntensity = 0.0f
        ),
        // 4. Alpine Pine Pass — signature vibrant teal-to-gold sunrise hills with crisp olive-green rolling meadows
        BiomePalette(
            id = BiomeId.ALPINE_PASS,
            skyZenith = floatArrayOf(0.05f, 0.42f, 0.64f),
            skyMid = floatArrayOf(0.20f, 0.64f, 0.72f),
            skyHorizon = floatArrayOf(0.80f, 0.82f, 0.64f),
            sunDir = floatArrayOf(0.36f, 0.56f, -0.74f),
            sunColor = floatArrayOf(1.0f, 0.90f, 0.70f),
            groundAmbient = floatArrayOf(0.36f, 0.42f, 0.38f),
            fogColor = floatArrayOf(0.66f, 0.74f, 0.60f),
            fogDensity = 0.0024f,
            terrainLeft = floatArrayOf(0.26f, 0.40f, 0.10f),
            terrainRight = floatArrayOf(0.30f, 0.44f, 0.12f),
            rockColor = floatArrayOf(0.42f, 0.46f, 0.18f),
            buildingTint = floatArrayOf(0.52f, 0.60f, 0.64f),
            leftIsWater = false,
            headlightStrength = 0.12f,
            starIntensity = 0.0f
        ),
        // 5. Amber Sunset Expressway — bright golden hour glow & clear reflective asphalt
        BiomePalette(
            id = BiomeId.SUNSET_EXPRESSWAY,
            skyZenith = floatArrayOf(0.26f, 0.28f, 0.58f),
            skyMid = floatArrayOf(0.76f, 0.46f, 0.48f),
            skyHorizon = floatArrayOf(1.0f, 0.68f, 0.36f),
            sunDir = floatArrayOf(0.52f, 0.46f, 0.72f),
            sunColor = floatArrayOf(1.0f, 0.86f, 0.62f),
            groundAmbient = floatArrayOf(0.46f, 0.36f, 0.38f),
            fogColor = floatArrayOf(0.95f, 0.66f, 0.44f),
            fogDensity = 0.0042f,
            terrainLeft = floatArrayOf(0.32f, 0.20f, 0.24f),
            terrainRight = floatArrayOf(0.30f, 0.22f, 0.24f),
            rockColor = floatArrayOf(0.44f, 0.24f, 0.24f),
            buildingTint = floatArrayOf(0.36f, 0.28f, 0.38f),
            leftIsWater = false,
            headlightStrength = 0.72f,
            starIntensity = 0.22f
        )
    )

    fun byId(id: BiomeId): BiomePalette = all.first { it.id == id }
}

/** Mutable blended biome state to eliminate allocations during rendering */
class BlendedBiome {
    val skyZenith = FloatArray(3)
    val skyMid = FloatArray(3)
    val skyHorizon = FloatArray(3)
    val sunDir = FloatArray(3)
    val sunColor = FloatArray(3)
    val groundAmbient = FloatArray(3)
    val fogColor = FloatArray(3)
    val terrainLeft = FloatArray(3)
    val terrainRight = FloatArray(3)
    val rockColor = FloatArray(3)
    val buildingTint = FloatArray(3)
    var fogDensity = 0.0055f
    var headlightStrength = 0.2f
    var starIntensity = 0.0f
    var activeBiome: BiomeId = BiomeId.COASTAL_PACIFIC
    var blendFactor = 0f

    fun blend(a: BiomePalette, b: BiomePalette, tRaw: Float) {
        val t = tRaw.coerceIn(0f, 1f)
        blendFactor = t
        activeBiome = if (t < 0.5f) a.id else b.id
        lerp3(a.skyZenith, b.skyZenith, t, skyZenith)
        lerp3(a.skyMid, b.skyMid, t, skyMid)
        lerp3(a.skyHorizon, b.skyHorizon, t, skyHorizon)
        lerp3(a.sunDir, b.sunDir, t, sunDir)
        lerp3(a.sunColor, b.sunColor, t, sunColor)
        lerp3(a.groundAmbient, b.groundAmbient, t, groundAmbient)
        lerp3(a.fogColor, b.fogColor, t, fogColor)
        lerp3(a.terrainLeft, b.terrainLeft, t, terrainLeft)
        lerp3(a.terrainRight, b.terrainRight, t, terrainRight)
        lerp3(a.rockColor, b.rockColor, t, rockColor)
        lerp3(a.buildingTint, b.buildingTint, t, buildingTint)
        fogDensity = a.fogDensity + (b.fogDensity - a.fogDensity) * t
        headlightStrength = a.headlightStrength + (b.headlightStrength - a.headlightStrength) * t
        starIntensity = a.starIntensity + (b.starIntensity - a.starIntensity) * t
    }

    private fun lerp3(a: FloatArray, b: FloatArray, t: Float, out: FloatArray) {
        out[0] = a[0] + (b[0] - a[0]) * t
        out[1] = a[1] + (b[1] - a[1]) * t
        out[2] = a[2] + (b[2] - a[2]) * t
    }
}
