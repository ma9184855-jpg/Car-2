package com.example.game.world

import kotlin.random.Random

enum class PropKind {
    TREE_OR_TOWER,
    ROCK_OR_MESA,
    LAMP_PAIR,
    GANTRY
}

class WorldProp(
    var kind: PropKind,
    var x: Float,
    var z: Float,
    var scaleX: Float,
    var scaleY: Float,
    var scaleZ: Float,
    var rotY: Float,
    var variant: Int
)

/** Zero-allocation pooled roadside props recycler */
class WorldPropsManager {
    val props = ArrayList<WorldProp>(72)
    private val rng = Random(4207)

    init {
        populateInitial()
    }

    private fun populateInitial() {
        props.clear()
        // Streetlamp pairs spaced every 32m
        var z = 12f
        while (z > -250f) {
            props.add(WorldProp(PropKind.LAMP_PAIR, 0f, z, 1f, 1f, 1f, 0f, 0))
            z -= 32f
        }
        // Overhead steel highway gantries every 92m
        z = -24f
        while (z > -260f) {
            props.add(WorldProp(PropKind.GANTRY, 0f, z, 1f, 1f, 1f, 0f, 0))
            z -= 92f
        }
        // Side trees / skyscrapers (close band)
        z = 8f
        while (z > -250f) {
            props.add(createSideProp(-1f, z, far = false))
            props.add(createSideProp(1f, z - 6f, far = false))
            z -= 18f
        }
        // Distant mesas / peaks / skyline towers
        z = 0f
        while (z > -250f) {
            props.add(createSideProp(-1f, z, far = true))
            props.add(createSideProp(1f, z - 12f, far = true))
            z -= 32f
        }
    }

    private fun createSideProp(side: Float, z: Float, far: Boolean): WorldProp {
        return if (!far) {
            val x = side * (13.2f + rng.nextFloat() * 14f)
            val s = 0.85f + rng.nextFloat() * 0.55f
            val h = 14f + rng.nextFloat() * 32f // used when city skyscraper renders
            WorldProp(PropKind.TREE_OR_TOWER, x, z, s, h, s, rng.nextFloat() * 6.28f, rng.nextInt(3))
        } else {
            val x = side * (38f + rng.nextFloat() * 44f)
            val sx = 12f + rng.nextFloat() * 22f
            val sy = 14f + rng.nextFloat() * 34f
            WorldProp(PropKind.ROCK_OR_MESA, x, z, sx, sy, sx * (0.75f + rng.nextFloat() * 0.5f), rng.nextFloat() * 3.14f, rng.nextInt(2))
        }
    }

    fun update(deltaZ: Float) {
        val recycleFront = 22f
        for (i in props.indices) {
            val p = props[i]
            p.z += deltaZ
            if (p.z > recycleFront) {
                p.z -= when (p.kind) {
                    PropKind.LAMP_PAIR -> 256f
                    PropKind.GANTRY -> 276f
                    PropKind.TREE_OR_TOWER -> 252f
                    PropKind.ROCK_OR_MESA -> 256f
                }
                if (p.kind == PropKind.TREE_OR_TOWER) {
                    val side = if (p.x < 0f) -1f else 1f
                    p.x = side * (13.2f + rng.nextFloat() * 14f)
                    p.scaleX = 0.85f + rng.nextFloat() * 0.55f
                    p.scaleY = 14f + rng.nextFloat() * 32f
                    p.scaleZ = p.scaleX
                    p.rotY = rng.nextFloat() * 6.28f
                } else if (p.kind == PropKind.ROCK_OR_MESA) {
                    val side = if (p.x < 0f) -1f else 1f
                    p.x = side * (38f + rng.nextFloat() * 44f)
                    p.scaleX = 12f + rng.nextFloat() * 22f
                    p.scaleY = 14f + rng.nextFloat() * 34f
                    p.scaleZ = p.scaleX * (0.75f + rng.nextFloat() * 0.5f)
                }
            }
        }
    }
}
