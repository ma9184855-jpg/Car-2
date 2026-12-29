package com.example.game.gl

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object VehicleMeshFactory {

    // Materials tuned for vivid clearcoat automotive paint (surfaceId = 5.0), deep contrast trim, glass & glowing lights
    private val paintBody = MatSpec(0.96f, 0.16f, 0.10f, metallic = 0.28f, roughness = 0.16f, surfaceId = 5.0f)
    private val darkTrim = MatSpec(0.10f, 0.11f, 0.14f, metallic = 0.20f, roughness = 0.62f)
    private val grilleMesh = MatSpec(0.06f, 0.07f, 0.09f, metallic = 0.35f, roughness = 0.72f)
    private val carbonTrim = MatSpec(0.15f, 0.17f, 0.20f, metallic = 0.38f, roughness = 0.36f)
    private val glassMat = MatSpec(0.14f, 0.22f, 0.32f, metallic = 0.88f, roughness = 0.06f)
    private val engineBayGlass = MatSpec(0.18f, 0.25f, 0.34f, metallic = 0.78f, roughness = 0.08f)
    private val engineCore = MatSpec(0.45f, 0.14f, 0.12f, metallic = 0.65f, roughness = 0.32f)
    private val headlightMat = MatSpec(1.0f, 0.98f, 0.90f, metallic = 0.1f, roughness = 0.08f, emissive = 2.4f)
    private val taillightMat = MatSpec(1.0f, 0.14f, 0.08f, metallic = 0.1f, roughness = 0.10f, emissive = 0.95f, surfaceId = 4.0f)
    private val taillightHaloCore = MatSpec(1.0f, 0.72f, 0.64f, metallic = 0.0f, roughness = 0.15f, emissive = 0.85f, surfaceId = 4.0f)
    private val rainLightMat = MatSpec(1.0f, 0.12f, 0.10f, metallic = 0.1f, roughness = 0.15f, emissive = 1.6f, surfaceId = 4.0f)
    private val plateMat = MatSpec(0.92f, 0.96f, 0.99f, metallic = 0.18f, roughness = 0.28f, emissive = 0.22f)
    private val plateDarkBorder = MatSpec(0.12f, 0.15f, 0.20f, metallic = 0.4f, roughness = 0.45f)
    private val amberAccent = MatSpec(1.0f, 0.64f, 0.12f, metallic = 0.1f, roughness = 0.2f, emissive = 0.95f)
    private val chromeMat = MatSpec(0.92f, 0.94f, 0.98f, metallic = 0.94f, roughness = 0.12f)
    private val tireMat = MatSpec(0.08f, 0.08f, 0.10f, metallic = 0.0f, roughness = 0.86f)
    private val rimMat = MatSpec(0.84f, 0.88f, 0.94f, metallic = 0.90f, roughness = 0.18f)
    private val caliperRed = MatSpec(0.94f, 0.16f, 0.12f, metallic = 0.25f, roughness = 0.28f)
    private val brakeDiscMat = MatSpec(0.56f, 0.58f, 0.62f, metallic = 0.85f, roughness = 0.30f)
    private val cargoBoxMat = MatSpec(0.92f, 0.94f, 0.96f, metallic = 0.08f, roughness = 0.55f)
    private val policeBlue = MatSpec(0.10f, 0.54f, 1.0f, metallic = 0.1f, roughness = 0.14f, emissive = 1.9f)
    private val policeRed = MatSpec(1.0f, 0.12f, 0.16f, metallic = 0.1f, roughness = 0.14f, emissive = 1.9f)

    fun buildWheel(): Mesh {
        val b = MeshBuilder()
        // Low-profile wide racing tire
        b.addCylinderX(0f, 0f, 0f, 0.37f, 0.32f, 18, tireMat, darkTrim)
        // Metallic brake disc & bright red caliper visible behind spokes
        b.addCylinderX(0f, 0f, 0f, 0.23f, 0.28f, 12, brakeDiscMat, brakeDiscMat)
        b.addBox(0.10f, 0.04f, -0.17f, 0.16f, 0.14f, 0.08f, caliperRed)
        b.addBox(-0.10f, 0.04f, -0.17f, 0.16f, 0.14f, 0.08f, caliperRed)
        // Deep-dish 5-twin-spoke alloy rim
        b.addCylinderX(0f, 0f, 0f, 0.27f, 0.335f, 16, chromeMat, darkTrim)
        for (i in 0 until 5) {
            val a = i * (PI * 2.0 / 5.0).toFloat()
            val cy = cos(a) * 0.14f
            val cz = sin(a) * 0.14f
            b.addBox(0f, cy, cz, 0.345f, 0.045f, 0.22f, rimMat)
        }
        // Center lock nut
        b.addCylinderX(0f, 0f, 0f, 0.068f, 0.36f, 10, carbonTrim, caliperRed)
        return b.build()
    }

    /**
     * Sculpted exotic hypercar (wide rear haunches, sloped louvered glass engine bay,
     * twin circular halo LED taillights, honeycomb rear vents, F1 center rain-light,
     * sculpted carbon diffuser with 4 vertical aero fins, mirrors on stalks, real exhaust barrels).
     */
    fun buildSportsCar(
        withWing: Boolean = true,
        paint: MatSpec = paintBody,
        exhaustOutlets: List<com.example.game.sim.ExhaustOutlet> = listOf(
            com.example.game.sim.ExhaustOutlet(-0.52f, 0.35f, 2.28f, 0.072f),
            com.example.game.sim.ExhaustOutlet(0.52f, 0.35f, 2.28f, 0.072f)
        )
    ): Mesh {
        val b = MeshBuilder()

        // Lower carbon underbody pan & side aero skirts
        b.addBox(0f, 0.26f, 0f, 2.04f, 0.12f, 4.44f, carbonTrim)
        b.addBox(0f, 0.22f, -2.28f, 2.02f, 0.06f, 0.26f, carbonTrim) // front splitter
        b.addBox(-1.04f, 0.29f, 0f, 0.14f, 0.14f, 2.86f, carbonTrim)
        b.addBox(1.04f, 0.29f, 0f, 0.14f, 0.14f, 2.86f, carbonTrim)

        // Core sculpted lower body shell (hourglass taper)
        b.addTaperedBox(0f, 0.31f, 0.72f, 0.0f, 2.06f, 4.38f, 1.94f, 4.18f, 0.04f, paint)
        // Aggressive front hood wedge tapering downward into splitter
        b.addTaperedBox(0f, 0.44f, 0.78f, -1.42f, 1.88f, 1.66f, 1.62f, 1.18f, 0.20f, paint)
        // Front hood air duct crease
        b.addBox(0f, 0.75f, -1.34f, 0.56f, 0.06f, 0.46f, grilleMesh)

        // Sculpted muscular front fenders
        b.addTaperedBox(-0.88f, 0.38f, 0.80f, -1.24f, 0.42f, 1.38f, 0.34f, 1.12f, 0.06f, paint)
        b.addTaperedBox(0.88f, 0.38f, 0.80f, -1.24f, 0.42f, 1.38f, 0.34f, 1.12f, 0.06f, paint)

        // Sculpted WIDE rear haunches / muscular hip shoulders (signature hypercar look!)
        b.addTaperedBox(-0.84f, 0.36f, 0.90f, 1.32f, 0.56f, 1.72f, 0.46f, 1.36f, 0.08f, paint)
        b.addTaperedBox(0.84f, 0.36f, 0.90f, 1.32f, 0.56f, 1.72f, 0.46f, 1.36f, 0.08f, paint)
        // Rounded upper fender shoulders sloping smoothly into tail
        b.addTaperedBox(-0.74f, 0.84f, 0.98f, 1.24f, 0.52f, 1.36f, 0.38f, 0.94f, -0.06f, paint)
        b.addTaperedBox(0.74f, 0.84f, 0.98f, 1.24f, 0.52f, 1.36f, 0.38f, 0.94f, -0.06f, paint)
        // Side aero scoop intakes carved cleanly behind doors
        b.addBox(-0.98f, 0.62f, 0.62f, 0.16f, 0.28f, 0.72f, grilleMesh)
        b.addBox(0.98f, 0.62f, 0.62f, 0.16f, 0.28f, 0.72f, grilleMesh)

        // Sleek teardrop cockpit canopy glass
        b.addTaperedBox(0f, 0.76f, 1.20f, -0.04f, 1.56f, 1.98f, 1.16f, 1.08f, 0.06f, glassMat)
        // Painted roof arch cap
        b.addTaperedBox(0f, 1.18f, 1.26f, 0.04f, 1.18f, 1.06f, 1.04f, 0.86f, 0.02f, paint)

        // Sloped transparent rear glass engine cover with visible red V12 valve covers & side vents!
        b.addTaperedBox(0f, 0.84f, 1.16f, 1.10f, 1.14f, 1.28f, 0.88f, 0.66f, -0.18f, engineBayGlass)
        b.addBox(-0.18f, 0.89f, 1.02f, 0.18f, 0.12f, 0.64f, engineCore)
        b.addBox(0.18f, 0.89f, 1.02f, 0.18f, 0.12f, 0.64f, engineCore)
        // Curved rear flying buttresses flanking engine cover
        b.addTaperedBox(-0.56f, 0.86f, 1.18f, 0.94f, 0.24f, 1.22f, 0.16f, 0.76f, -0.16f, paint)
        b.addTaperedBox(0.56f, 0.86f, 1.18f, 0.94f, 0.24f, 1.22f, 0.16f, 0.76f, -0.16f, paint)
        // Dark triangular cooling vents flanking the rear glass
        b.addBox(-0.46f, 0.90f, 1.48f, 0.24f, 0.08f, 0.34f, grilleMesh)
        b.addBox(0.46f, 0.90f, 1.48f, 0.24f, 0.08f, 0.34f, grilleMesh)

        // Aerodynamic wing mirrors on thin angled stalks
        b.addBox(-0.98f, 0.83f, -0.56f, 0.22f, 0.05f, 0.08f, carbonTrim)
        b.addBox(-1.12f, 0.87f, -0.56f, 0.20f, 0.10f, 0.14f, paint)
        b.addBox(0.98f, 0.83f, -0.56f, 0.22f, 0.05f, 0.08f, carbonTrim)
        b.addBox(1.12f, 0.87f, -0.56f, 0.20f, 0.10f, 0.14f, paint)

        // Front aggressive intake grille & LED blade headlights
        b.addBox(0f, 0.42f, -2.18f, 1.38f, 0.24f, 0.12f, grilleMesh)
        b.addBox(-0.72f, 0.62f, -2.12f, 0.42f, 0.11f, 0.16f, headlightMat)
        b.addBox(0.72f, 0.62f, -2.12f, 0.42f, 0.11f, 0.16f, headlightMat)

        // ===== SIGNATURE HYPERCAR REAR END (high-contrast clarity from chase camera!) =====
        // Upper painted sculpted rear deck brow spanning wide across taillights
        b.addBox(0f, 0.86f, 2.08f, 1.92f, 0.13f, 0.24f, paint)
        // Recessed full-width dark honeycomb vent fascia
        b.addBox(0f, 0.64f, 2.08f, 1.88f, 0.34f, 0.20f, grilleMesh)
        // Subtle vertical center aero rib below/above plate + low F1 rain light
        b.addTaperedBox(0f, 0.28f, 0.42f, 2.13f, 0.16f, 0.12f, 0.14f, 0.12f, 0f, carbonTrim)
        b.addBox(0f, 0.30f, 2.24f, 0.11f, 0.11f, 0.04f, rainLightMat) // glowing vertical F1 rain light!

        // Muscular circular LED halo supercar taillights (left & right outer corners!)
        addRoundTaillight(b, -0.78f, 0.74f, 2.18f)
        addRoundTaillight(b, 0.78f, 0.74f, 2.18f)
        // Subtle crisp LED brake bridge slit flanking outer vents
        b.addBox(-0.46f, 0.81f, 2.19f, 0.44f, 0.045f, 0.04f, taillightMat)
        b.addBox(0.46f, 0.81f, 2.19f, 0.44f, 0.045f, 0.04f, taillightMat)

        // Crisp high-contrast rear license plate bar centered cleanly above diffuser
        b.addBox(0f, 0.56f, 2.22f, 0.74f, 0.18f, 0.05f, plateDarkBorder)
        b.addBox(0f, 0.56f, 2.25f, 0.66f, 0.13f, 0.03f, plateMat)

        // Aggressive carbon-fiber rear diffuser with 4 vertical aero fins
        b.addBox(0f, 0.31f, 2.12f, 1.82f, 0.20f, 0.22f, carbonTrim)
        val finXs = floatArrayOf(-0.82f, -0.34f, 0.34f, 0.82f)
        for (fx in finXs) {
            b.addBox(fx, 0.32f, 2.20f, 0.045f, 0.24f, 0.22f, darkTrim)
        }

        // True horizontal backward-pointing chrome exhaust pipes matched to exact ExhaustOutlet positions
        val innerSoot = MatSpec(0.03f, 0.03f, 0.04f, metallic = 0.2f, roughness = 0.85f)
        for (o in exhaustOutlets) {
            b.addCylinderZ(o.x, o.y, o.z - 0.18f, o.z + 0.03f, o.radius, o.radius * 1.12f, 14, chromeMat, capEnd = false)
            b.addCylinderZ(o.x, o.y, o.z - 0.05f, o.z + 0.015f, o.radius * 0.76f, o.radius * 0.76f, 12, innerSoot, capEnd = true)
        }

        // Optional sleek low-profile GT rear wing
        if (withWing) {
            b.addBox(-0.54f, 0.99f, 1.98f, 0.05f, 0.28f, 0.18f, carbonTrim)
            b.addBox(0.54f, 0.99f, 1.98f, 0.05f, 0.28f, 0.18f, carbonTrim)
            b.addBox(0f, 1.13f, 2.02f, 1.96f, 0.042f, 0.28f, paint)
            b.addBox(-0.98f, 1.13f, 2.02f, 0.04f, 0.16f, 0.32f, carbonTrim)
            b.addBox(0.98f, 1.13f, 2.02f, 0.04f, 0.16f, 0.32f, carbonTrim)
        }
        return b.build()
    }

    private fun addRoundTaillight(b: MeshBuilder, cx: Float, cy: Float, z: Float) {
        // Dark chrome bezel housing
        b.addCylinderZ(cx, cy, z - 0.05f, z + 0.02f, 0.155f, 0.155f, 14, chromeMat, capEnd = false)
        // Vivid glowing red outer ring
        b.addCylinderZ(cx, cy, z - 0.02f, z + 0.03f, 0.135f, 0.135f, 14, taillightMat, capEnd = true)
        // Inner bright halo core
        b.addCylinderZ(cx, cy, z + 0.01f, z + 0.036f, 0.068f, 0.068f, 12, taillightHaloCore, capEnd = true)
    }

    /** Modern sculpted sedan / sports saloon with crisp lights, mirrors & license plate */
    fun buildSedan(paint: MatSpec = paintBody, police: Boolean = false): Mesh {
        val b = MeshBuilder()
        b.addBox(0f, 0.30f, 0f, 1.90f, 0.16f, 4.38f, darkTrim)
        b.addTaperedBox(0f, 0.36f, 0.90f, 0f, 1.92f, 4.40f, 1.82f, 4.16f, 0.04f, paint)
        // Wheel arch flares
        b.addBox(-0.92f, 0.56f, -1.30f, 0.14f, 0.36f, 0.96f, paint)
        b.addBox(0.92f, 0.56f, -1.30f, 0.14f, 0.36f, 0.96f, paint)
        b.addBox(-0.92f, 0.56f, 1.30f, 0.14f, 0.36f, 0.96f, paint)
        b.addBox(0.92f, 0.56f, 1.30f, 0.14f, 0.36f, 0.96f, paint)
        // Greenhouse glass + painted roof
        b.addTaperedBox(0f, 0.88f, 1.44f, 0.14f, 1.68f, 2.38f, 1.36f, 1.56f, 0.04f, glassMat)
        b.addTaperedBox(0f, 1.42f, 1.50f, 0.18f, 1.36f, 1.54f, 1.24f, 1.36f, 0f, paint)
        // Side mirrors
        b.addBox(-0.98f, 0.92f, -0.58f, 0.22f, 0.10f, 0.14f, paint)
        b.addBox(0.98f, 0.92f, -0.58f, 0.22f, 0.10f, 0.14f, paint)
        // Front grille & crisp dual headlights
        b.addBox(0f, 0.54f, -2.16f, 1.12f, 0.24f, 0.10f, grilleMesh)
        b.addBox(-0.66f, 0.66f, -2.13f, 0.36f, 0.13f, 0.12f, headlightMat)
        b.addBox(0.66f, 0.66f, -2.13f, 0.36f, 0.13f, 0.12f, headlightMat)
        // Crisp rear fascia, taillights, plate & dual chrome tips
        b.addBox(-0.62f, 0.78f, 2.15f, 0.48f, 0.12f, 0.12f, taillightMat)
        b.addBox(0.62f, 0.78f, 2.15f, 0.48f, 0.12f, 0.12f, taillightMat)
        b.addBox(0f, 0.58f, 2.18f, 0.52f, 0.14f, 0.05f, plateMat)
        b.addBox(0f, 0.36f, 2.17f, 1.78f, 0.18f, 0.12f, carbonTrim)
        b.addCylinderZ(-0.56f, 0.34f, 2.12f, 2.24f, 0.055f, 0.055f, 10, chromeMat, capEnd = false)
        b.addCylinderZ(0.56f, 0.34f, 2.12f, 2.24f, 0.055f, 0.055f, 10, chromeMat, capEnd = false)
        if (police) {
            b.addBox(-0.34f, 1.56f, 0.16f, 0.56f, 0.12f, 0.26f, policeRed)
            b.addBox(0.34f, 1.56f, 0.16f, 0.56f, 0.12f, 0.26f, policeBlue)
        }
        return b.build()
    }

    /** Tall sleek performance SUV (inspired by Urus / Cayenne silhouette) */
    fun buildSuv(paint: MatSpec = paintBody): Mesh {
        val b = MeshBuilder()
        b.addBox(0f, 0.38f, 0f, 2.04f, 0.22f, 4.66f, darkTrim)
        b.addTaperedBox(0f, 0.46f, 1.10f, 0f, 2.04f, 4.64f, 1.94f, 4.42f, 0f, paint)
        b.addTaperedBox(0f, 1.08f, 1.76f, 0.34f, 1.84f, 3.02f, 1.62f, 2.48f, 0.08f, glassMat)
        b.addTaperedBox(0f, 1.74f, 1.84f, 0.42f, 1.64f, 2.48f, 1.52f, 2.26f, 0f, paint)
        b.addBox(-0.74f, 1.88f, 0.44f, 0.07f, 0.08f, 2.18f, chromeMat)
        b.addBox(0.74f, 1.88f, 0.44f, 0.07f, 0.08f, 2.18f, chromeMat)
        b.addBox(-1.04f, 1.14f, -0.58f, 0.22f, 0.12f, 0.16f, paint)
        b.addBox(1.04f, 1.14f, -0.58f, 0.22f, 0.12f, 0.16f, paint)
        b.addBox(0f, 0.72f, -2.28f, 1.24f, 0.32f, 0.12f, grilleMesh)
        b.addBox(-0.72f, 0.88f, -2.26f, 0.38f, 0.16f, 0.12f, headlightMat)
        b.addBox(0.72f, 0.88f, -2.26f, 0.38f, 0.16f, 0.12f, headlightMat)
        b.addBox(-0.72f, 1.00f, 2.28f, 0.46f, 0.15f, 0.12f, taillightMat)
        b.addBox(0.72f, 1.00f, 2.28f, 0.46f, 0.15f, 0.12f, taillightMat)
        b.addBox(0f, 0.78f, 2.30f, 0.54f, 0.14f, 0.05f, plateMat)
        b.addBox(0f, 0.46f, 2.28f, 1.88f, 0.20f, 0.14f, carbonTrim)
        return b.build()
    }

    /** Crisp highway box truck */
    fun buildBoxTruck(cabPaint: MatSpec = paintBody): Mesh {
        val b = MeshBuilder()
        b.addBox(0f, 0.46f, 0.10f, 2.18f, 0.28f, 6.80f, darkTrim)
        b.addBox(0f, 1.24f, -2.25f, 2.16f, 1.50f, 1.92f, cabPaint)
        b.addBox(0f, 1.62f, -2.55f, 1.96f, 0.62f, 1.44f, glassMat)
        b.addBox(0f, 2.12f, -2.18f, 1.90f, 0.30f, 1.56f, cabPaint)
        b.addBox(0f, 2.02f, 1.10f, 2.34f, 2.75f, 4.72f, cargoBoxMat)
        b.addBox(-1.18f, 0.88f, 1.10f, 0.04f, 0.10f, 4.55f, amberAccent)
        b.addBox(1.18f, 0.88f, 1.10f, 0.04f, 0.10f, 4.55f, amberAccent)
        b.addBox(-0.78f, 0.86f, -3.22f, 0.38f, 0.22f, 0.10f, headlightMat)
        b.addBox(0.78f, 0.86f, -3.22f, 0.38f, 0.22f, 0.10f, headlightMat)
        b.addBox(-0.88f, 0.82f, 3.48f, 0.42f, 0.18f, 0.10f, taillightMat)
        b.addBox(0.88f, 0.82f, 3.48f, 0.42f, 0.18f, 0.10f, taillightMat)
        return b.build()
    }
}
