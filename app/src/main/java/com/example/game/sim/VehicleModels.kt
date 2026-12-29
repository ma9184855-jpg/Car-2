package com.example.game.sim

/** Local-space rear exhaust pipe mouth position in vehicle chassis coordinates (+Z = straight backward). */
data class ExhaustOutlet(
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float = 0.075f
)

enum class PlayerCarId(
    val displayName: String,
    val subtitle: String,
    val topSpeedKmh: Float,
    val accelPower: Float,
    val grip: Float,
    val nitroCapacity: Float,
    val unlockCost: Int,
    val hasWing: Boolean,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val swatchHex: Long,
    val exhaustOutlets: List<ExhaustOutlet>
) {
    APEX_GT(
        displayName = "APEX GT",
        subtitle = "Track Supercar",
        topSpeedKmh = 310f,
        accelPower = 1.08f,
        grip = 1.06f,
        nitroCapacity = 1.0f,
        unlockCost = 0,
        hasWing = true,
        colorR = 0.94f, colorG = 0.24f, colorB = 0.14f,
        swatchHex = 0xFFF03D24,
        exhaustOutlets = listOf(
            ExhaustOutlet(-0.44f, 0.36f, 2.29f, 0.075f),
            ExhaustOutlet(0.44f, 0.36f, 2.29f, 0.075f)
        )
    ),
    VANGUARD_EVO(
        displayName = "VANGUARD",
        subtitle = "Street Coupe",
        topSpeedKmh = 320f,
        accelPower = 1.18f,
        grip = 1.04f,
        nitroCapacity = 1.08f,
        unlockCost = 450,
        hasWing = false,
        colorR = 0.95f, colorG = 0.76f, colorB = 0.14f,
        swatchHex = 0xFFF2C224,
        exhaustOutlets = listOf(
            ExhaustOutlet(-0.62f, 0.35f, 2.29f, 0.088f),
            ExhaustOutlet(0.62f, 0.35f, 2.29f, 0.088f)
        )
    ),
    HORIZON_RS(
        displayName = "HORIZON RS",
        subtitle = "Aero Hypercar",
        topSpeedKmh = 338f,
        accelPower = 1.16f,
        grip = 1.15f,
        nitroCapacity = 1.16f,
        unlockCost = 1000,
        hasWing = true,
        colorR = 0.10f, colorG = 0.72f, colorB = 0.96f,
        swatchHex = 0xFF1AB8F5,
        exhaustOutlets = listOf(
            ExhaustOutlet(-0.18f, 0.38f, 2.30f, 0.068f),
            ExhaustOutlet(0.0f, 0.38f, 2.31f, 0.078f),
            ExhaustOutlet(0.18f, 0.38f, 2.30f, 0.068f)
        )
    ),
    TITAN_V12(
        displayName = "TITAN V12",
        subtitle = "Endurance GT",
        topSpeedKmh = 352f,
        accelPower = 1.24f,
        grip = 1.18f,
        nitroCapacity = 1.22f,
        unlockCost = 1800,
        hasWing = true,
        colorR = 0.18f, colorG = 0.86f, colorB = 0.48f,
        swatchHex = 0xFF2EDC7A,
        exhaustOutlets = listOf(
            ExhaustOutlet(-0.60f, 0.35f, 2.30f, 0.064f),
            ExhaustOutlet(-0.42f, 0.35f, 2.30f, 0.064f),
            ExhaustOutlet(0.42f, 0.35f, 2.30f, 0.064f),
            ExhaustOutlet(0.60f, 0.35f, 2.30f, 0.064f)
        )
    ),
    PHANTOM_XR(
        displayName = "PHANTOM XR",
        subtitle = "Apex Prototype",
        topSpeedKmh = 372f,
        accelPower = 1.32f,
        grip = 1.26f,
        nitroCapacity = 1.35f,
        unlockCost = 3000,
        hasWing = true,
        colorR = 0.82f, colorG = 0.86f, colorB = 0.96f,
        swatchHex = 0xFFD1DBF5,
        exhaustOutlets = listOf(
            ExhaustOutlet(-0.56f, 0.42f, 2.31f, 0.068f),
            ExhaustOutlet(-0.34f, 0.42f, 2.31f, 0.068f),
            ExhaustOutlet(0.34f, 0.42f, 2.31f, 0.068f),
            ExhaustOutlet(0.56f, 0.42f, 2.31f, 0.068f)
        )
    )
}

enum class TrafficType(
    val halfWidth: Float,
    val halfLength: Float,
    val wheelX: Float,
    val wheelZFront: Float,
    val wheelZRear: Float,
    val baseSpeedMs: Float
) {
    SEDAN(0.95f, 2.22f, 0.90f, -1.32f, 1.32f, 25f),
    COUPE(0.98f, 2.25f, 0.92f, -1.32f, 1.30f, 30f),
    SUV(1.02f, 2.34f, 0.96f, -1.42f, 1.42f, 23f),
    BOX_TRUCK(1.18f, 3.46f, 1.06f, -2.18f, 2.15f, 18f),
    CRUISER(0.95f, 2.22f, 0.90f, -1.32f, 1.32f, 28f)
}

enum class GraphicsTier(
    val label: String,
    val qualityLevel: Float,
    val renderScale: Float,
    val maxTraffic: Int,
    val propStep: Int,
    val drawDistance: Float,
    val maxParticles: Int
) {
    AUTO("AUTO", 2f, 0.92f, 20, 1, 225f, 54),
    LOW("LOW", 0f, 0.65f, 10, 2, 145f, 18),
    MEDIUM("MED", 1f, 0.80f, 15, 2, 185f, 34),
    HIGH("HIGH", 2f, 0.95f, 20, 1, 225f, 56),
    ULTRA("ULTRA", 3f, 1.0f, 26, 1, 255f, 76)
}

enum class ControlScheme(val label: String) {
    BUTTONS("BUTTONS"),
    WHEEL("WHEEL"),
    TILT("TILT")
}

enum class CameraMode(val label: String) {
    CHASE("CHASE"),
    COCKPIT("COCKPIT"),
    LOW("BUMPER"),
    HOOD("HOOD"),
    FAR("FAR")
}

enum class DifficultyLevel(
    val label: String,
    val aiSpeedMult: Float,
    val aiAggression: Float,
    val coinMult: Float,
    val nitroRegenMult: Float,
    val accentHex: Long
) {
    EASY("EASY", aiSpeedMult = 0.80f, aiAggression = 0.35f, coinMult = 0.80f, nitroRegenMult = 1.45f, accentHex = 0xFF39E88A),
    NORMAL("NORMAL", aiSpeedMult = 1.00f, aiAggression = 0.72f, coinMult = 1.00f, nitroRegenMult = 1.00f, accentHex = 0xFF42F5E6),
    HARD("HARD", aiSpeedMult = 1.14f, aiAggression = 1.00f, coinMult = 1.45f, nitroRegenMult = 0.78f, accentHex = 0xFFFF4D5A)
}

enum class GameMode {
    RACE,
    ENDLESS
}

enum class GamePhase {
    MAIN_MENU,
    GARAGE,
    LEVELS,
    SETTINGS,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    RACE_RESULTS,
    WRECKED
}

object TrafficColors {
    val palette: Array<FloatArray> = arrayOf(
        floatArrayOf(0.86f, 0.88f, 0.92f),
        floatArrayOf(0.18f, 0.22f, 0.29f),
        floatArrayOf(0.76f, 0.14f, 0.18f),
        floatArrayOf(0.14f, 0.40f, 0.78f),
        floatArrayOf(0.62f, 0.66f, 0.70f),
        floatArrayOf(0.16f, 0.56f, 0.42f),
        floatArrayOf(0.88f, 0.58f, 0.14f),
        floatArrayOf(0.32f, 0.22f, 0.48f)
    )

    // 11 vivid distinct motorsport supercar liveries (11 AI rivals + Player = full 12-car grid!)
    val rivalPalette: Array<FloatArray> = arrayOf(
        floatArrayOf(0.06f, 0.86f, 0.28f), // 1: Emerald Green
        floatArrayOf(1.00f, 0.80f, 0.06f), // 2: Canary Yellow
        floatArrayOf(0.04f, 0.70f, 1.00f), // 3: Electric Cyan
        floatArrayOf(1.00f, 0.36f, 0.06f), // 4: Sunset Orange
        floatArrayOf(0.92f, 0.12f, 0.56f), // 5: Hot Magenta
        floatArrayOf(0.94f, 0.96f, 0.99f), // 6: Pearl White
        floatArrayOf(0.16f, 0.32f, 0.98f), // 7: Royal Cobalt
        floatArrayOf(0.64f, 0.96f, 0.10f), // 8: Volt Lime
        floatArrayOf(0.58f, 0.22f, 0.98f), // 9: Violet Pearl
        floatArrayOf(0.96f, 0.18f, 0.22f), // 10: Corsa Red
        floatArrayOf(0.66f, 0.74f, 0.84f)  // 11: Titanium Silver
    )
}
