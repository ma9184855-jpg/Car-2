package com.example.game.gl

object EnvironmentMeshFactory {

    /**
     * Multi-lane highway segment with shoulders, curbs, and raised steel guardrails.
     * Length: 120m along Z, surfaceId = 1.0 activates procedural asphalt & lane shader.
     */
    fun buildRoadDeck(length: Float = 260f): Mesh {
        val b = MeshBuilder()
        val asphalt = MatSpec(0.30f, 0.32f, 0.35f, metallic = 0.03f, roughness = 0.66f, surfaceId = 1.0f)
        val railMetal = MatSpec(0.72f, 0.76f, 0.80f, metallic = 0.70f, roughness = 0.32f)
        val curbConcrete = MatSpec(0.68f, 0.68f, 0.66f, metallic = 0.0f, roughness = 0.82f)

        val segments = 34
        val zStart = 30f
        val segLen = length / segments
        val halfW = 10.0f

        for (i in 0 until segments) {
            val z1 = zStart - i * segLen
            val z0 = z1 - segLen
            b.addQuad(
                -halfW, 0f, z1,
                halfW, 0f, z1,
                halfW, 0f, z0,
                -halfW, 0f, z0,
                0f, 1f, 0f,
                asphalt
            )
            // Left & right raised concrete pit-wall curbs
            b.addBox(-10.28f, 0.28f, (z0 + z1) * 0.5f, 0.56f, 0.56f, segLen, curbConcrete)
            b.addBox(10.28f, 0.28f, (z0 + z1) * 0.5f, 0.56f, 0.56f, segLen, curbConcrete)
            // Steel W-beam guardrails / FIA barrier tops
            b.addBox(-10.30f, 0.88f, (z0 + z1) * 0.5f, 0.20f, 0.30f, segLen, railMetal)
            b.addBox(10.30f, 0.88f, (z0 + z1) * 0.5f, 0.20f, 0.30f, segLen, railMetal)
            // Vertical guardrail support posts & subtle reflective marker strips
            val postZ = (z0 + z1) * 0.5f
            val postMat = if (i % 2 == 0) MatSpec(0.94f, 0.18f, 0.14f, metallic = 0.12f, roughness = 0.42f, emissive = 0.16f)
            else MatSpec(0.95f, 0.96f, 0.97f, metallic = 0.12f, roughness = 0.38f, emissive = 0.12f)
            b.addBox(-10.02f, 0.62f, postZ, 0.10f, 0.68f, 0.22f, railMetal)
            b.addBox(10.02f, 0.62f, postZ, 0.10f, 0.68f, 0.22f, railMetal)
            b.addBox(-9.94f, 0.88f, postZ, 0.04f, 0.14f, 0.48f, postMat)
            b.addBox(9.94f, 0.88f, postZ, 0.04f, 0.14f, 0.48f, postMat)
        }
        return b.build()
    }

    /** Wide flanking terrain planes on left & right of highway */
    fun buildTerrainSide(side: Float, length: Float = 260f, isWater: Boolean = false): Mesh {
        val b = MeshBuilder()
        val surfId = if (isWater) 3.0f else 0.0f
        val mat = MatSpec(1f, 1f, 1f, metallic = 0.0f, roughness = if (isWater) 0.14f else 0.90f, surfaceId = surfId)
        val innerX = side * 10.3f
        val outerX = side * 155.0f
        val xMin = minOf(innerX, outerX)
        val xMax = maxOf(innerX, outerX)
        val segments = 24
        val zStart = 30f
        val segLen = length / segments
        val y = if (isWater) -0.55f else -0.08f
        for (i in 0 until segments) {
            val z1 = zStart - i * segLen
            val z0 = z1 - segLen
            b.addQuad(
                xMin, y, z1,
                xMax, y, z1,
                xMax, y, z0,
                xMin, y, z0,
                0f, 1f, 0f,
                mat
            )
        }
        return b.build()
    }

    /** Tall skyscraper tower with procedural lit window pattern (surfaceId = 2) */
    fun buildSkyscraper(): Mesh {
        val b = MeshBuilder()
        val body = MatSpec(0.88f, 0.90f, 0.96f, metallic = 0.45f, roughness = 0.28f, surfaceId = 2.0f)
        val roof = MatSpec(0.18f, 0.20f, 0.25f, metallic = 0.35f, roughness = 0.5f)
        b.addBox(0f, 0.5f, 0f, 1f, 1f, 1f, body)
        b.addBox(0f, 1.02f, 0f, 0.88f, 0.04f, 0.88f, roof)
        return b.build()
    }

    /** Alpine layered evergreen pine tree */
    fun buildPineTree(): Mesh {
        val b = MeshBuilder()
        val trunk = MatSpec(0.32f, 0.21f, 0.12f, roughness = 0.92f)
        val leafDark = MatSpec(0.10f, 0.28f, 0.16f, roughness = 0.85f)
        val leafLight = MatSpec(0.14f, 0.36f, 0.20f, roughness = 0.82f)
        b.addCylinderY(0f, 0f, 2.6f, 0f, 0.34f, 0.20f, 6, trunk, false)
        b.addCylinderY(0f, 1.8f, 4.4f, 0f, 1.95f, 0.35f, 7, leafDark)
        b.addCylinderY(0f, 3.6f, 6.2f, 0f, 1.55f, 0.25f, 7, leafLight)
        b.addCylinderY(0f, 5.4f, 7.8f, 0f, 1.05f, 0.05f, 7, leafDark)
        return b.build()
    }

    /** Coastal palm tree with fanned fronds */
    fun buildPalmTree(): Mesh {
        val b = MeshBuilder()
        val trunk = MatSpec(0.46f, 0.35f, 0.24f, roughness = 0.92f)
        val frond = MatSpec(0.18f, 0.52f, 0.22f, roughness = 0.72f)
        b.addCylinderY(0f, 0f, 3.2f, 0f, 0.36f, 0.28f, 6, trunk, false)
        b.addCylinderY(0.25f, 3.0f, 6.6f, 0.12f, 0.28f, 0.18f, 6, trunk, false)
        for (i in 0 until 6) {
            val angle = i * (Math.PI * 2.0 / 6.0).toFloat()
            val cx = 0.25f + kotlin.math.cos(angle) * 1.45f
            val cz = 0.12f + kotlin.math.sin(angle) * 1.45f
            val tipX = 0.25f + kotlin.math.cos(angle) * 2.95f
            val tipZ = 0.12f + kotlin.math.sin(angle) * 2.95f
            val px = -kotlin.math.sin(angle) * 0.55f
            val pz = kotlin.math.cos(angle) * 0.55f
            b.addTri(0.25f, 6.6f, 0.12f, cx + px, 6.9f, cz + pz, cx - px, 6.9f, cz - pz, frond)
            b.addTri(cx + px, 6.9f, cz + pz, tipX, 5.8f, tipZ, cx - px, 6.9f, cz - pz, frond)
        }
        return b.build()
    }

    /** Red Rock Canyon saguaro cactus */
    fun buildCactus(): Mesh {
        val b = MeshBuilder()
        val green = MatSpec(0.24f, 0.46f, 0.22f, roughness = 0.88f)
        b.addCylinderY(0f, 0f, 4.6f, 0f, 0.34f, 0.28f, 7, green)
        b.addBox(-0.62f, 2.3f, 0f, 0.82f, 0.36f, 0.36f, green)
        b.addCylinderY(-0.92f, 2.3f, 3.8f, 0f, 0.24f, 0.20f, 6, green)
        b.addBox(0.62f, 2.9f, 0f, 0.80f, 0.34f, 0.34f, green)
        b.addCylinderY(0.90f, 2.9f, 4.2f, 0f, 0.22f, 0.18f, 6, green)
        return b.build()
    }

    /** Desert mesa rock or alpine mountain peak (reusable tinted block/pyramid) */
    fun buildRockFormation(): Mesh {
        val b = MeshBuilder()
        val rock = MatSpec(1f, 1f, 1f, roughness = 0.92f)
        b.addTaperedBox(0f, 0f, 0.65f, 0f, 1.0f, 1.0f, 0.72f, 0.72f, 0f, rock)
        b.addTaperedBox(0f, 0.65f, 1.0f, 0f, 0.70f, 0.70f, 0.36f, 0.36f, 0f, rock)
        return b.build()
    }

    /** Tall glowing highway streetlamp spanning toward the lane */
    fun buildStreetLampPair(): Mesh {
        val b = MeshBuilder()
        val pole = MatSpec(0.32f, 0.36f, 0.42f, metallic = 0.78f, roughness = 0.38f)
        val lamp = MatSpec(1.0f, 0.90f, 0.70f, metallic = 0.1f, roughness = 0.15f, emissive = 1.65f)
        // Left pole
        b.addBox(-10.1f, 4.2f, 0f, 0.24f, 8.4f, 0.24f, pole)
        b.addBox(-8.6f, 8.3f, 0f, 3.1f, 0.18f, 0.20f, pole)
        b.addBox(-7.4f, 8.15f, 0f, 0.95f, 0.14f, 0.42f, lamp)
        // Right pole
        b.addBox(10.1f, 4.2f, 0f, 0.24f, 8.4f, 0.24f, pole)
        b.addBox(8.6f, 8.3f, 0f, 3.1f, 0.18f, 0.20f, pole)
        b.addBox(7.4f, 8.15f, 0f, 0.95f, 0.14f, 0.42f, lamp)
        return b.build()
    }

    /** Sleek open steel overhead racing bridge with glowing guide chevrons (never blocks horizon!) */
    fun buildOverheadGantry(): Mesh {
        val b = MeshBuilder()
        val steel = MatSpec(0.34f, 0.38f, 0.44f, metallic = 0.76f, roughness = 0.34f)
        val accent = MatSpec(0.10f, 0.86f, 0.96f, metallic = 0.15f, roughness = 0.18f, emissive = 1.15f)
        val marker = MatSpec(1.0f, 0.68f, 0.14f, metallic = 0.10f, roughness = 0.20f, emissive = 0.95f)
        b.addBox(-10.5f, 4.9f, 0f, 0.48f, 9.8f, 0.48f, steel)
        b.addBox(10.5f, 4.9f, 0f, 0.48f, 9.8f, 0.48f, steel)
        b.addBox(0f, 9.55f, 0f, 21.6f, 0.42f, 0.46f, steel)
        b.addBox(0f, 9.30f, 0.24f, 18.8f, 0.12f, 0.12f, accent)
        // Compact racing lane guide beacons instead of a solid sky-blocking sign
        b.addBox(-5.6f, 9.55f, 0.28f, 1.4f, 0.22f, 0.12f, marker)
        b.addBox(0f, 9.55f, 0.28f, 1.8f, 0.22f, 0.12f, accent)
        b.addBox(5.6f, 9.55f, 0.28f, 1.4f, 0.22f, 0.12f, marker)
        return b.build()
    }

    /** Checkered overhead racing finish line arch with glowing beacons */
    fun buildFinishArch(): Mesh {
        val b = MeshBuilder()
        val steel = MatSpec(0.24f, 0.28f, 0.34f, metallic = 0.78f, roughness = 0.32f)
        val whiteSq = MatSpec(0.96f, 0.96f, 0.96f, metallic = 0.08f, roughness = 0.42f, emissive = 0.38f)
        val blackSq = MatSpec(0.06f, 0.07f, 0.09f, metallic = 0.1f, roughness = 0.65f)
        val beacon = MatSpec(1.0f, 0.68f, 0.10f, metallic = 0.1f, roughness = 0.15f, emissive = 1.9f)
        val cyanStrip = MatSpec(0.05f, 0.92f, 1.0f, metallic = 0.1f, roughness = 0.12f, emissive = 1.6f)

        // Pillars matched to wider 10.0m racing deck
        b.addBox(-10.7f, 4.5f, 0f, 0.95f, 9.0f, 0.95f, steel)
        b.addBox(10.7f, 4.5f, 0f, 0.95f, 9.0f, 0.95f, steel)
        b.addBox(-10.7f, 9.15f, 0f, 1.15f, 0.55f, 1.15f, beacon)
        b.addBox(10.7f, 9.15f, 0f, 1.15f, 0.55f, 1.15f, beacon)
        // Crossbar
        b.addBox(0f, 8.2f, 0f, 22.4f, 1.8f, 0.85f, steel)
        b.addBox(0f, 7.22f, 0.45f, 20.6f, 0.16f, 0.18f, cyanStrip)
        // Checkered tiles along face
        val cols = 14
        val tileW = 20.2f / cols
        for (c in 0 until cols) {
            val x = -10.1f + tileW * (c + 0.5f)
            val mTop = if (c % 2 == 0) whiteSq else blackSq
            val mBot = if (c % 2 == 0) blackSq else whiteSq
            b.addBox(x, 8.55f, 0.46f, tileW, 0.62f, 0.14f, mTop)
            b.addBox(x, 7.92f, 0.46f, tileW, 0.62f, 0.14f, mBot)
        }
        // Checkered paint strip directly on asphalt road surface
        val laneCols = 18
        val rw = 16.4f / laneCols
        for (c in 0 until laneCols) {
            val x = -8.2f + rw * (c + 0.5f)
            b.addBox(x, 0.025f, -0.5f, rw, 0.02f, 0.9f, if (c % 2 == 0) whiteSq else blackSq)
            b.addBox(x, 0.025f, 0.5f, rw, 0.02f, 0.9f, if (c % 2 == 0) blackSq else whiteSq)
        }
        return b.build()
    }

    /** Painted staggered 2x6 FIA starting grid boxes directly on asphalt (12 total racers, player at P12 row 0). */
    fun buildStartingGrid(): Mesh {
        val b = MeshBuilder()
        val lineMat = MatSpec(0.95f, 0.96f, 0.96f, metallic = 0.0f, roughness = 0.60f, emissive = 0.14f)
        val redAccent = MatSpec(0.94f, 0.16f, 0.14f, metallic = 0.0f, roughness = 0.55f, emissive = 0.16f)
        // Staggered 2x6 rows matching GameEngine 12-car grid: P1 (-3.1, -88m) .. P12 player (+3.1, 0m)
        for (idx in 0 until 12) {
            val cx = if (idx % 2 == 0) -3.1f else 3.1f
            val cz = -((11 - idx) * 8.0f)
            // Front braking bar + left/right bracket ticks
            b.addBox(cx, 0.022f, cz - 2.35f, 2.6f, 0.015f, 0.22f, lineMat)
            b.addBox(cx - 1.24f, 0.022f, cz - 1.1f, 0.18f, 0.015f, 2.5f, lineMat)
            b.addBox(cx + 1.24f, 0.022f, cz - 1.1f, 0.18f, 0.015f, 2.5f, lineMat)
            // Small red grid position stripe
            b.addBox(cx, 0.024f, cz - 2.02f, 1.4f, 0.015f, 0.14f, redAccent)
        }
        // Crisp painted checkered start/finish line right ahead of P1 (-92.0m)
        val whiteSq = MatSpec(0.96f, 0.97f, 0.98f, metallic = 0.02f, roughness = 0.48f, emissive = 0.08f)
        val blackSq = MatSpec(0.08f, 0.09f, 0.11f, metallic = 0.04f, roughness = 0.65f)
        val laneCols = 18
        val rw = 16.4f / laneCols
        for (c in 0 until laneCols) {
            val x = -8.2f + rw * (c + 0.5f)
            b.addBox(x, 0.026f, -92.5f, rw, 0.018f, 0.85f, if (c % 2 == 0) whiteSq else blackSq)
            b.addBox(x, 0.026f, -91.65f, rw, 0.018f, 0.85f, if (c % 2 == 0) blackSq else whiteSq)
        }
        return b.build()
    }

    /** Sleek cantilevered F1 5-light race start countdown gantry positioned above the starting grid */
    fun buildStartLightBridge(): Mesh {
        val b = MeshBuilder()
        val pole = MatSpec(0.20f, 0.24f, 0.29f, metallic = 0.78f, roughness = 0.34f)
        val housing = MatSpec(0.06f, 0.07f, 0.09f, metallic = 0.35f, roughness = 0.48f)
        val bezel = MatSpec(0.28f, 0.32f, 0.38f, metallic = 0.72f, roughness = 0.28f)
        // Right-side steel mast & overhead cantilever boom
        b.addBox(10.6f, 3.65f, 0f, 0.36f, 7.3f, 0.36f, pole)
        b.addBox(10.6f, 0.35f, 0f, 0.88f, 0.70f, 0.88f, pole)
        b.addBox(3.4f, 6.85f, 0f, 14.8f, 0.24f, 0.24f, pole)
        // Angled knee brace near mast
        b.addTaperedBox(9.2f, 5.45f, 6.85f, 0f, 0.24f, 0.22f, 2.6f, 0.22f, 0f, pole)
        // Hanging truss drop & 5 distinct F1 signal pods centered above the starting grid
        b.addBox(-0.2f, 6.28f, 0f, 6.8f, 0.14f, 0.16f, bezel)
        for (i in 0 until 5) {
            val px = -2.6f + i * 1.3f
            b.addBox(px, 6.56f, 0f, 0.10f, 0.56f, 0.10f, pole)
            b.addBox(px, 5.72f, 0f, 0.62f, 1.18f, 0.44f, housing)
            // Twin dark circular lens bezels facing +Z toward waiting cars
            b.addCylinderZ(px, 5.98f, 0.20f, 0.26f, 0.20f, 0.18f, 12, bezel, capEnd = true)
            b.addCylinderZ(px, 5.46f, 0.20f, 0.26f, 0.20f, 0.18f, 12, bezel, capEnd = true)
        }
        return b.build()
    }

    /** Round glowing signal bulb disc (drawn tinted red/green/dim on the 5-light start gantry) */
    fun buildSignalLamp(): Mesh {
        val b = MeshBuilder()
        val bulb = MatSpec(1f, 1f, 1f, metallic = 0.05f, roughness = 0.12f, emissive = 1.0f)
        b.addCylinderZ(0f, 0f, 0f, 0.06f, 0.17f, 0.16f, 14, bulb, capEnd = true)
        return b.build()
    }

    /** Sleek glowing sector checkpoint arch (CP1 / CP2 / CP3) */
    fun buildCheckpointArch(): Mesh {
        val b = MeshBuilder()
        val steel = MatSpec(0.22f, 0.26f, 0.34f, metallic = 0.72f, roughness = 0.34f)
        val cyan = MatSpec(0.08f, 0.88f, 1.0f, metallic = 0.1f, roughness = 0.14f, emissive = 1.65f)
        val lineWhite = MatSpec(0.92f, 0.96f, 1.0f, metallic = 0.05f, roughness = 0.45f, emissive = 0.32f)
        b.addBox(-10.7f, 4.2f, 0f, 0.55f, 8.4f, 0.55f, steel)
        b.addBox(10.7f, 4.2f, 0f, 0.55f, 8.4f, 0.55f, steel)
        b.addBox(0f, 8.2f, 0f, 22.0f, 0.65f, 0.55f, steel)
        b.addBox(0f, 7.82f, 0.30f, 19.6f, 0.18f, 0.12f, cyan)
        // Painted road sector timing strip
        b.addBox(0f, 0.024f, 0f, 16.4f, 0.016f, 0.48f, lineWhite)
        b.addBox(0f, 0.026f, 0f, 16.4f, 0.016f, 0.14f, cyan)
        return b.build()
    }

    /** Tiered trackside spectator grandstand placed flanking the start/finish straight in RACE mode */
    fun buildTracksideGrandstand(): Mesh {
        val b = MeshBuilder()
        val concrete = MatSpec(0.68f, 0.70f, 0.74f, metallic = 0.05f, roughness = 0.80f)
        val seatBlue = MatSpec(0.14f, 0.38f, 0.76f, metallic = 0.08f, roughness = 0.65f)
        val seatRed = MatSpec(0.84f, 0.18f, 0.16f, metallic = 0.08f, roughness = 0.65f)
        val roof = MatSpec(0.90f, 0.92f, 0.96f, metallic = 0.25f, roughness = 0.35f)
        val steel = MatSpec(0.28f, 0.32f, 0.38f, metallic = 0.72f, roughness = 0.40f)
        // Stepped seating tiers facing track (-X local faces right-side stand inward toward track)
        for (tier in 0 until 4) {
            val h = 1.4f + tier * 1.15f
            val xOff = tier * 1.8f
            b.addBox(xOff, h * 0.5f, 0f, 1.8f, h, 28f, concrete)
            b.addBox(xOff, h + 0.14f, 0f, 1.4f, 0.28f, 27f, if (tier % 2 == 0) seatBlue else seatRed)
        }
        // Rear canopy columns & cantilever roof
        b.addBox(6.8f, 5.2f, -12f, 0.45f, 10.4f, 0.45f, steel)
        b.addBox(6.8f, 5.2f, 0f, 0.45f, 10.4f, 0.45f, steel)
        b.addBox(6.8f, 5.2f, 12f, 0.45f, 10.4f, 0.45f, steel)
        b.addBox(3.4f, 10.5f, 0f, 9.6f, 0.45f, 30f, roof)
        return b.build()
    }

    /** Unit cube used for particles, exhaust flames, and contact shadows */
    fun buildUnitBox(): Mesh {
        val b = MeshBuilder()
        b.addBox(0f, 0f, 0f, 1f, 1f, 1f, MatSpec(1f, 1f, 1f, metallic = 0f, roughness = 0.5f))
        return b.build()
    }

    /** Fullscreen NDC quad for the atmospheric sky dome */
    fun buildSkyQuad(): IntArray {
        val verts = floatArrayOf(
            -1f, -1f,
            1f, -1f,
            -1f, 1f,
            1f, 1f
        )
        val vao = IntArray(1)
        val vbo = IntArray(1)
        android.opengl.GLES30.glGenVertexArrays(1, vao, 0)
        android.opengl.GLES30.glGenBuffers(1, vbo, 0)
        android.opengl.GLES30.glBindVertexArray(vao[0])
        val fb = java.nio.ByteBuffer.allocateDirect(verts.size * 4)
            .order(java.nio.ByteOrder.nativeOrder())
            .asFloatBuffer().put(verts)
        fb.position(0)
        android.opengl.GLES30.glBindBuffer(android.opengl.GLES30.GL_ARRAY_BUFFER, vbo[0])
        android.opengl.GLES30.glBufferData(android.opengl.GLES30.GL_ARRAY_BUFFER, verts.size * 4, fb, android.opengl.GLES30.GL_STATIC_DRAW)
        android.opengl.GLES30.glEnableVertexAttribArray(0)
        android.opengl.GLES30.glVertexAttribPointer(0, 2, android.opengl.GLES30.GL_FLOAT, false, 8, 0)
        android.opengl.GLES30.glBindVertexArray(0)
        return intArrayOf(vao[0], vbo[0])
    }
}
