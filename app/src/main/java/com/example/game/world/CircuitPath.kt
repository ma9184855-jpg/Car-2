package com.example.game.world

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

data class TrackPoint(
    val x: Float,
    val y: Float,
    val tx: Float,
    val ty: Float,
    val curvature: Float,
    val slope: Float
)

/**
 * Closed-loop racing circuit path — SINGLE source of truth for:
 * 1. 3D curved road geometry bending (curveX, curveY)
 * 2. AI braking zones, apex racing line & corner speed targeting
 * 3. Sequential checkpoints (CP1 -> CP2 -> CP3 -> Start/Finish)
 * 4. Real-time Compose minimap outline, player arrow & rival markers
 */
class CircuitDefinition(
    val id: Int,
    val name: String,
    val lapLengthMeters: Float,
    val controlPoints: List<Pair<Float, Float>>, // Normalized around [0..1] x [0..1]
    val checkpointFractions: FloatArray = floatArrayOf(0.25f, 0.50f, 0.75f)
) {
    val samples: List<TrackPoint>
    val normalizedPolyline: List<Pair<Float, Float>>

    init {
        val rawCount = 128
        val rawPts = ArrayList<Pair<Float, Float>>(rawCount)
        val n = controlPoints.size
        for (i in 0 until rawCount) {
            val f = (i.toFloat() / rawCount.toFloat()) * n
            val seg = f.toInt() % n
            val t = f - f.toInt()
            val p0 = controlPoints[(seg - 1 + n) % n]
            val p1 = controlPoints[seg]
            val p2 = controlPoints[(seg + 1) % n]
            val p3 = controlPoints[(seg + 2) % n]
            rawPts.add(catmullRom(p0, p1, p2, p3, t))
        }

        // Compute tangents, signed curvature (for 3D road bending + AI racing line), and gentle elevation slope
        val built = ArrayList<TrackPoint>(rawCount)
        for (i in 0 until rawCount) {
            val prev = rawPts[(i - 2 + rawCount) % rawCount]
            val cur = rawPts[i]
            val next = rawPts[(i + 2) % rawCount]
            val dx = next.first - prev.first
            val dy = next.second - prev.second
            val len = hypot(dx, dy).coerceAtLeast(1e-5f)
            val tx = dx / len
            val ty = dy / len

            val v1x = cur.first - prev.first
            val v1y = cur.second - prev.second
            val v2x = next.first - cur.first
            val v2y = next.second - cur.second
            val a1 = atan2(v1y, v1x)
            val a2 = atan2(v2y, v2x)
            var dAng = a2 - a1
            while (dAng > PI) dAng -= (PI * 2.0).toFloat()
            while (dAng < -PI) dAng += (PI * 2.0).toFloat()
            val curv = (dAng * 6.5f).coerceIn(-1.45f, 1.45f)
            val slope = (kotlin.math.sin(i.toFloat() / rawCount * (PI * 4.0)).toFloat()) * 0.28f

            built.add(TrackPoint(cur.first, cur.second, tx, ty, curv, slope))
        }
        samples = built
        normalizedPolyline = built.map { it.x to it.y }
    }

    fun sampleAtProgress(progress01: Float): TrackPoint {
        val wrapped = ((progress01 % 1f) + 1f) % 1f
        val idx = (wrapped * samples.size).toInt().coerceIn(0, samples.lastIndex)
        return samples[idx]
    }

    fun curvatureAt(lapDistMeters: Float): Float {
        val p = lapDistMeters / lapLengthMeters.coerceAtLeast(1f)
        return sampleAtProgress(p).curvature
    }

    fun slopeAt(lapDistMeters: Float): Float {
        val p = lapDistMeters / lapLengthMeters.coerceAtLeast(1f)
        return sampleAtProgress(p).slope
    }

    /** Looks ahead slightly so AI rivals & road curbs warn of approaching corners. */
    fun lookAheadCornerIntensity(lapDistMeters: Float, aheadMeters: Float = 85f): Float {
        val c1 = abs(curvatureAt(lapDistMeters))
        val c2 = abs(curvatureAt(lapDistMeters + aheadMeters * 0.5f))
        val c3 = abs(curvatureAt(lapDistMeters + aheadMeters))
        return maxOf(c1, c2, c3).coerceIn(0f, 1.4f)
    }

    /** Smooth ideal racing line X inside track bounds (-6.8 .. +6.8): sweeps wide->apex->wide. */
    fun idealRacingLineX(lapDistMeters: Float): Float {
        val c = curvatureAt(lapDistMeters + 18f)
        return (c * 4.2f).coerceIn(-5.6f, 5.6f)
    }

    private fun catmullRom(
        p0: Pair<Float, Float>,
        p1: Pair<Float, Float>,
        p2: Pair<Float, Float>,
        p3: Pair<Float, Float>,
        t: Float
    ): Pair<Float, Float> {
        val t2 = t * t
        val t3 = t2 * t
        val x = 0.5f * (
            (2f * p1.first) +
                (-p0.first + p2.first) * t +
                (2f * p0.first - 5f * p1.first + 4f * p2.first - p3.first) * t2 +
                (-p0.first + 3f * p1.first - 3f * p2.first + p3.first) * t3
            )
        val y = 0.5f * (
            (2f * p1.second) +
                (-p0.second + p2.second) * t +
                (2f * p0.second - 5f * p1.second + 4f * p2.second - p3.second) * t2 +
                (-p0.second + 3f * p1.second - 3f * p2.second + p3.second) * t3
            )
        return x.coerceIn(0.08f, 0.92f) to y.coerceIn(0.08f, 0.92f)
    }
}

object CircuitLibrary {
    val all: List<CircuitDefinition> = listOf(
        // 0: Coastal Grand Prix — fast sweeping oval-chicane
        CircuitDefinition(
            id = 0,
            name = "Pacific GP",
            lapLengthMeters = 1050f,
            controlPoints = listOf(
                0.24f to 0.78f,
                0.68f to 0.78f,
                0.86f to 0.58f,
                0.78f to 0.28f,
                0.56f to 0.22f,
                0.42f to 0.36f,
                0.22f to 0.26f,
                0.14f to 0.54f
            )
        ),
        // 1: Neon Metropolis Ring — crisp 90-degree city blocks + long main straight
        CircuitDefinition(
            id = 1,
            name = "Metro Ring",
            lapLengthMeters = 1150f,
            controlPoints = listOf(
                0.20f to 0.80f,
                0.76f to 0.80f,
                0.84f to 0.56f,
                0.70f to 0.44f,
                0.82f to 0.24f,
                0.38f to 0.18f,
                0.18f to 0.34f,
                0.26f to 0.56f
            )
        ),
        // 2: Red Rock Hairpins — dramatic canyon switchbacks
        CircuitDefinition(
            id = 2,
            name = "Mesa Loop",
            lapLengthMeters = 1220f,
            controlPoints = listOf(
                0.22f to 0.80f,
                0.66f to 0.78f,
                0.86f to 0.64f,
                0.64f to 0.46f,
                0.84f to 0.24f,
                0.48f to 0.16f,
                0.30f to 0.34f,
                0.16f to 0.24f,
                0.14f to 0.58f
            )
        ),
        // 3: Alpine S-Curves — flowing mountain Esses
        CircuitDefinition(
            id = 3,
            name = "Frostline",
            lapLengthMeters = 1280f,
            controlPoints = listOf(
                0.24f to 0.80f,
                0.72f to 0.76f,
                0.84f to 0.48f,
                0.64f to 0.30f,
                0.48f to 0.48f,
                0.34f to 0.22f,
                0.16f to 0.38f,
                0.18f to 0.62f
            )
        ),
        // 4: Sunset Speedway — high-speed endurance ribbon
        CircuitDefinition(
            id = 4,
            name = "Horizon GP",
            lapLengthMeters = 1400f,
            controlPoints = listOf(
                0.22f to 0.78f,
                0.74f to 0.78f,
                0.88f to 0.50f,
                0.74f to 0.22f,
                0.48f to 0.26f,
                0.32f to 0.18f,
                0.14f to 0.34f,
                0.26f to 0.54f,
                0.14f to 0.68f
            )
        )
    )

    fun byId(id: Int): CircuitDefinition = all[id.coerceIn(0, all.lastIndex)]
}
