package com.example.game.gl

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Smooth UV-mapped tapered exhaust plume mesh for the animated GLSL FLAME shader.
 * Layout: aPos(3), aNormal(3), aUv(2: x=angle01, y=along01 from pipe mouth 0 to tip 1)
 */
class FlamePlumeMesh {
    private val vaoId: Int
    private val vboId: Int
    private val iboId: Int
    private val indexCount: Int

    init {
        val radialSegs = 20
        val axialSegs = 12
        val verts = ArrayList<Float>((radialSegs + 1) * (axialSegs + 1) * 8)
        val inds = ArrayList<Int>(radialSegs * axialSegs * 6)

        for (j in 0..axialSegs) {
            val v = j.toFloat() / axialSegs.toFloat() // 0 at exhaust mouth -> 1 at tip
            // Natural pressurized jet silhouette: slight expansion right after nozzle, smooth taper to tip
            val rProfile = when {
                v < 0.16f -> 0.88f + (v / 0.16f) * 0.24f
                else -> {
                    val t = (v - 0.16f) / 0.84f
                    1.12f * (1f - t * t * 0.90f)
                }
            }.coerceAtLeast(0.06f)
            val z = v

            for (i in 0..radialSegs) {
                val u = i.toFloat() / radialSegs.toFloat()
                val ang = u * (PI * 2.0).toFloat()
                val nx = cos(ang)
                val ny = sin(ang)
                verts.add(nx * rProfile)
                verts.add(ny * rProfile)
                verts.add(z)
                verts.add(nx)
                verts.add(ny)
                verts.add(0.18f)
                verts.add(u)
                verts.add(v)
            }
        }

        val strideVerts = radialSegs + 1
        for (j in 0 until axialSegs) {
            for (i in 0 until radialSegs) {
                val a = j * strideVerts + i
                val b = a + 1
                val c = (j + 1) * strideVerts + i
                val d = c + 1
                inds.add(a); inds.add(b); inds.add(d)
                inds.add(a); inds.add(d); inds.add(c)
            }
        }
        indexCount = inds.size

        val vArr = verts.toFloatArray()
        val iArr = inds.toIntArray()
        val vao = IntArray(1)
        val bufs = IntArray(2)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(2, bufs, 0)
        vaoId = vao[0]
        vboId = bufs[0]
        iboId = bufs[1]

        val vBuf = ByteBuffer.allocateDirect(vArr.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(vArr)
        vBuf.position(0)
        val iBuf = ByteBuffer.allocateDirect(iArr.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer().put(iArr)
        iBuf.position(0)

        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vArr.size * 4, vBuf, GLES30.GL_STATIC_DRAW)

        val stride = 8 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)

        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, iArr.size * 4, iBuf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_INT, 0)
    }

    companion object {
        /** Centered [-0.5 .. +0.5] quad for GPU billboarded sparks, smoke puffs, flashes, and soft car shadows */
        fun buildUnitQuadVao(): Int {
            val verts = floatArrayOf(
                -0.5f, -0.5f,
                 0.5f, -0.5f,
                -0.5f,  0.5f,
                 0.5f,  0.5f
            )
            val vao = IntArray(1)
            val vbo = IntArray(1)
            GLES30.glGenVertexArrays(1, vao, 0)
            GLES30.glGenBuffers(1, vbo, 0)
            GLES30.glBindVertexArray(vao[0])
            val fb = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(verts)
            fb.position(0)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo[0])
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, verts.size * 4, fb, GLES30.GL_STATIC_DRAW)
            GLES30.glEnableVertexAttribArray(0)
            GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 8, 0)
            GLES30.glBindVertexArray(0)
            return vao[0]
        }
    }
}
