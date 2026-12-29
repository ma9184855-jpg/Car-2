package com.example.game.sim

import android.content.Context
import com.example.game.world.BiomeId

data class UpgradeStats(
    val engine: Int = 0,
    val accel: Int = 0,
    val handling: Int = 0,
    val nitro: Int = 0
) {
    fun speedMultiplier(): Float = 1f + engine * 0.045f
    fun accelMultiplier(): Float = 1f + accel * 0.06f
    fun gripMultiplier(): Float = 1f + handling * 0.055f
    fun nitroMultiplier(): Float = 1f + nitro * 0.10f

    companion object {
        const val MAX_LEVEL = 5
        private val costs = intArrayOf(150, 300, 500, 800, 1200)
        fun costForNext(currentLevel: Int): Int =
            if (currentLevel >= MAX_LEVEL) 0 else costs[currentLevel.coerceIn(0, MAX_LEVEL - 1)]
    }
}

enum class UpgradeType(val label: String) {
    ENGINE("ENGINE"),
    ACCEL("TURBO"),
    HANDLING("TIRES"),
    NITRO("NITRO")
}

data class RaceLevel(
    val id: Int,
    val title: String,
    val biome: BiomeId,
    val distanceMeters: Float,
    val rivalCount: Int,
    val rivalSpeedMs: Float,
    val twoWayTraffic: Boolean,
    val coinReward: Int,
    val laps: Int = 2,
    val circuitId: Int = 0
)

object RaceLevels {
    val all: List<RaceLevel> = listOf(
        // Easy (Levels 1-3)
        RaceLevel(1, "Pacific Dawn", BiomeId.COASTAL_PACIFIC, 2100f, 11, 50f, false, 300, laps = 2, circuitId = 0),
        RaceLevel(2, "Bayview Sprint", BiomeId.COASTAL_PACIFIC, 2100f, 11, 52f, false, 380, laps = 2, circuitId = 0),
        RaceLevel(3, "Midnight Grid", BiomeId.NEON_METROPOLIS, 2300f, 11, 55f, false, 460, laps = 2, circuitId = 1),
        // Normal (Levels 4-6)
        RaceLevel(4, "Neon Overdrive", BiomeId.NEON_METROPOLIS, 3450f, 11, 58f, false, 580, laps = 3, circuitId = 1),
        RaceLevel(5, "Mesa Run", BiomeId.RED_ROCK_CANYON, 2440f, 11, 60f, false, 680, laps = 2, circuitId = 2),
        RaceLevel(6, "Canyon Duel", BiomeId.RED_ROCK_CANYON, 3660f, 11, 62f, false, 780, laps = 3, circuitId = 2),
        // Hard (Levels 7-10)
        RaceLevel(7, "Frostline Pass", BiomeId.ALPINE_PASS, 2560f, 11, 64f, false, 900, laps = 2, circuitId = 3),
        RaceLevel(8, "Glacier Apex", BiomeId.ALPINE_PASS, 3840f, 11, 66f, false, 1020, laps = 3, circuitId = 3),
        RaceLevel(9, "Golden Hour", BiomeId.SUNSET_EXPRESSWAY, 2800f, 11, 68f, false, 1160, laps = 2, circuitId = 4),
        RaceLevel(10, "Sunset Charge", BiomeId.SUNSET_EXPRESSWAY, 4200f, 11, 70f, false, 1300, laps = 3, circuitId = 4),
        // Very Hard (Levels 11-15)
        RaceLevel(11, "Pacific Tempest", BiomeId.COASTAL_PACIFIC, 3150f, 11, 71f, false, 1450, laps = 3, circuitId = 0),
        RaceLevel(12, "Skyline Rush", BiomeId.NEON_METROPOLIS, 3450f, 11, 72f, false, 1600, laps = 3, circuitId = 1),
        RaceLevel(13, "Redline Gorge", BiomeId.RED_ROCK_CANYON, 3660f, 11, 73f, false, 1750, laps = 3, circuitId = 2),
        RaceLevel(14, "Summit Pursuit", BiomeId.ALPINE_PASS, 3840f, 11, 74f, false, 1900, laps = 3, circuitId = 3),
        RaceLevel(15, "Horizon Clash", BiomeId.SUNSET_EXPRESSWAY, 4200f, 11, 75f, false, 2080, laps = 3, circuitId = 4),
        // Expert (Levels 16-20)
        RaceLevel(16, "Coastal Masters", BiomeId.COASTAL_PACIFIC, 4200f, 11, 76f, false, 2250, laps = 4, circuitId = 0),
        RaceLevel(17, "Metro Circuit", BiomeId.NEON_METROPOLIS, 4600f, 11, 77f, false, 2420, laps = 4, circuitId = 1),
        RaceLevel(18, "Canyon Apex", BiomeId.RED_ROCK_CANYON, 4880f, 11, 78f, false, 2600, laps = 4, circuitId = 2),
        RaceLevel(19, "Alpine Endurance", BiomeId.ALPINE_PASS, 5120f, 11, 79f, false, 2800, laps = 4, circuitId = 3),
        RaceLevel(20, "Twilight GP", BiomeId.SUNSET_EXPRESSWAY, 5600f, 11, 80f, false, 3050, laps = 4, circuitId = 4),
        // Professional (Levels 21-25)
        RaceLevel(21, "Pacific Pro GP", BiomeId.COASTAL_PACIFIC, 4200f, 11, 81f, false, 3300, laps = 4, circuitId = 0),
        RaceLevel(22, "Night Pro Series", BiomeId.NEON_METROPOLIS, 4600f, 11, 82f, false, 3550, laps = 4, circuitId = 1),
        RaceLevel(23, "Desert Pro Cup", BiomeId.RED_ROCK_CANYON, 4880f, 11, 83f, false, 3850, laps = 4, circuitId = 2),
        RaceLevel(24, "Glacier Pro Open", BiomeId.ALPINE_PASS, 5120f, 11, 84f, false, 4150, laps = 4, circuitId = 3),
        RaceLevel(25, "World Championship", BiomeId.SUNSET_EXPRESSWAY, 5600f, 11, 86f, false, 5000, laps = 4, circuitId = 4)
    )

    fun byId(id: Int): RaceLevel = all.firstOrNull { it.id == id } ?: all.first()

    fun defaultDifficultyForLevel(levelId: Int): DifficultyLevel = DifficultyLevel.forLevel(levelId)
}

data class LevelProgress(
    val stars: Int = 0,
    val bestTimeSec: Float = 0f,
    val bestPosition: Int = 12,
    val bestLapSec: Float = 0f
)

class ProgressStore(context: Context) {
    private val prefs = context.getSharedPreferences("infinite_drive_prefs", Context.MODE_PRIVATE)

    var coins: Int = 600
    var unlockedCars: MutableSet<PlayerCarId> = mutableSetOf(PlayerCarId.APEX_GT)
    var selectedCar: PlayerCarId = PlayerCarId.APEX_GT
    val upgrades: MutableMap<PlayerCarId, UpgradeStats> = mutableMapOf()
    var unlockedLevelId: Int = 1
    val levelResults: MutableMap<Int, LevelProgress> = mutableMapOf()

    var bestEndlessScore: Long = 0L
    var bestEndlessDistKm: Float = 0f
    var lockedBiome: BiomeId? = null
    var twoWayEndless: Boolean = false
    var controlScheme: ControlScheme = ControlScheme.BUTTONS
    var graphicsTier: GraphicsTier = GraphicsTier.AUTO
    var difficulty: DifficultyLevel = DifficultyLevel.NORMAL
    var autoDifficulty: Boolean = true
    var manualTransmission: Boolean = false
    var steeringAssist: Boolean = false
    var audioMuted: Boolean = false
    var audioVolume: Float = 0.85f
    var musicMuted: Boolean = false
    var musicVolume: Float = 0.45f

    init {
        load()
    }

    fun getUpgrades(car: PlayerCarId): UpgradeStats = upgrades[car] ?: UpgradeStats()

    fun load() {
        coins = prefs.getInt("coins", 600).coerceAtLeast(0)
        val carsStr = prefs.getString("unlocked_cars", PlayerCarId.APEX_GT.name) ?: PlayerCarId.APEX_GT.name
        unlockedCars = carsStr.split(",")
            .mapNotNull { name -> PlayerCarId.entries.firstOrNull { it.name == name } }
            .toMutableSet()
        if (unlockedCars.isEmpty()) unlockedCars.add(PlayerCarId.APEX_GT)

        val selName = prefs.getString("car", PlayerCarId.APEX_GT.name)
        selectedCar = PlayerCarId.entries.firstOrNull { it.name == selName && unlockedCars.contains(it) }
            ?: PlayerCarId.APEX_GT

        PlayerCarId.entries.forEach { car ->
            val raw = prefs.getString("upg_${car.name}", "0,0,0,0") ?: "0,0,0,0"
            val parts = raw.split(",").mapNotNull { it.toIntOrNull() }
            upgrades[car] = UpgradeStats(
                engine = parts.getOrElse(0) { 0 }.coerceIn(0, UpgradeStats.MAX_LEVEL),
                accel = parts.getOrElse(1) { 0 }.coerceIn(0, UpgradeStats.MAX_LEVEL),
                handling = parts.getOrElse(2) { 0 }.coerceIn(0, UpgradeStats.MAX_LEVEL),
                nitro = parts.getOrElse(3) { 0 }.coerceIn(0, UpgradeStats.MAX_LEVEL)
            )
        }

        unlockedLevelId = prefs.getInt("unlocked_level", 1).coerceIn(1, RaceLevels.all.size)
        levelResults.clear()
        RaceLevels.all.forEach { lvl ->
            val stars = prefs.getInt("lvl_stars_${lvl.id}", 0)
            val bestTime = prefs.getFloat("lvl_time_${lvl.id}", 0f)
            val bestPos = prefs.getInt("lvl_pos_${lvl.id}", 12)
            val bestLap = prefs.getFloat("lvl_bestlap_${lvl.id}", 0f)
            if (stars > 0 || bestTime > 0f) {
                levelResults[lvl.id] = LevelProgress(stars, bestTime, bestPos, bestLap)
            }
        }

        bestEndlessScore = prefs.getLong("best_score", 0L)
        bestEndlessDistKm = prefs.getFloat("best_dist", 0f)
        twoWayEndless = prefs.getBoolean("two_way", false)
        autoDifficulty = prefs.getBoolean("auto_difficulty", true)
        manualTransmission = prefs.getBoolean("manual_transmission", false)
        steeringAssist = prefs.getBoolean("steering_assist", false)
        audioMuted = prefs.getBoolean("muted", false)
        audioVolume = prefs.getFloat("volume", 0.85f).coerceIn(0f, 1f)
        musicMuted = prefs.getBoolean("music_muted", false)
        musicVolume = prefs.getFloat("music_volume", 0.45f).coerceIn(0f, 1f)

        val biomeName = prefs.getString("biome", null)
        lockedBiome = BiomeId.entries.firstOrNull { it.name == biomeName }
        val ctrlName = prefs.getString("ctrl", null)
        controlScheme = ControlScheme.entries.firstOrNull { it.name == ctrlName } ?: ControlScheme.BUTTONS
        val gfxName = prefs.getString("gfx", null)
        graphicsTier = GraphicsTier.entries.firstOrNull { it.name == gfxName } ?: GraphicsTier.AUTO
        val diffName = prefs.getString("difficulty", null)
        difficulty = DifficultyLevel.entries.firstOrNull { it.name == diffName } ?: DifficultyLevel.NORMAL
    }

    fun save() {
        val e = prefs.edit()
        e.putInt("coins", coins)
        e.putString("unlocked_cars", unlockedCars.joinToString(",") { it.name })
        e.putString("car", selectedCar.name)
        PlayerCarId.entries.forEach { car ->
            val u = getUpgrades(car)
            e.putString("upg_${car.name}", "${u.engine},${u.accel},${u.handling},${u.nitro}")
        }
        e.putInt("unlocked_level", unlockedLevelId)
        levelResults.forEach { (id, prog) ->
            e.putInt("lvl_stars_$id", prog.stars)
            e.putFloat("lvl_time_$id", prog.bestTimeSec)
            e.putInt("lvl_pos_$id", prog.bestPosition)
            e.putFloat("lvl_bestlap_$id", prog.bestLapSec)
        }
        e.putLong("best_score", bestEndlessScore)
        e.putFloat("best_dist", bestEndlessDistKm)
        e.putBoolean("two_way", twoWayEndless)
        e.putBoolean("auto_difficulty", autoDifficulty)
        e.putBoolean("manual_transmission", manualTransmission)
        e.putBoolean("steering_assist", steeringAssist)
        e.putBoolean("muted", audioMuted)
        e.putFloat("volume", audioVolume)
        e.putBoolean("music_muted", musicMuted)
        e.putFloat("music_volume", musicVolume)
        e.putString("biome", lockedBiome?.name ?: "")
        e.putString("ctrl", controlScheme.name)
        e.putString("gfx", graphicsTier.name)
        e.putString("difficulty", difficulty.name)
        e.apply()
    }

    fun resetProgress() {
        prefs.edit().clear().apply()
        load()
    }
}
