package com.example.game.gl

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer

/**
 * Interleaved vertex layout:
 * pos(3) + normal(3) + color(3) + mat(4: metallic, roughness, emissive, surfaceId) = 13 floats
 */
class Mesh(
    vertices: FloatArray,
    indices: IntArray
) {
    private val vaoId: Int
    private val vboId: Int
    private val iboId: Int
    val indexCount: Int = indices.size

    init {
        val vao = IntArray(1)
        val bufs = IntArray(2)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(2, bufs, 0)
        vaoId = vao[0]
        vboId = bufs[0]
        iboId = bufs[1]

        val vBuf: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertices)
        vBuf.position(0)

        val iBuf: IntBuffer = ByteBuffer.allocateDirect(indices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asIntBuffer()
            .put(indices)
        iBuf.position(0)

        GLES30.glBindVertexArray(vaoId)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, GLES30.GL_STATIC_DRAW)

        val stride = FLOATS_PER_VERTEX * 4
        // aPos
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        // aNormal
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        // aColor
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 3, GLES30.GL_FLOAT, false, stride, 6 * 4)
        // aMat
        GLES30.glEnableVertexAttribArray(3)
        GLES30.glVertexAttribPointer(3, 4, GLES30.GL_FLOAT, false, stride, 9 * 4)

        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 4, iBuf, GLES30.GL_STATIC_DRAW)

        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_INT, 0)
    }

    fun release() {
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
        GLES30.glDeleteBuffers(2, intArrayOf(vboId, iboId), 0)
    }

    companion object {
        const val FLOATS_PER_VERTEX = 13

        fun unbind() {
            GLES30.glBindVertexArray(0)
        }
    }
}

data class MatSpec(
    val r: Float,
    val g: Float,
    val b: Float,
    val metallic: Float = 0.0f,
    val roughness: Float = 0.55f,
    val emissive: Float = 0.0f,
    val surfaceId: Float = 0.0f
)

class MeshBuilder {
    private val verts = FloatArrayList(1024)
    private val inds = IntArrayList(1536)

    fun vertexCount(): Int = verts.size / Mesh.FLOATS_PER_VERTEX

    fun addVertex(
        px: Float, py: Float, pz: Float,
        nx: Float, ny: Float, nz: Float,
        mat: MatSpec
    ): Int {
        val idx = vertexCount()
        verts.add(px); verts.add(py); verts.add(pz)
        verts.add(nx); verts.add(ny); verts.add(nz)
        verts.add(mat.r); verts.add(mat.g); verts.add(mat.b)
        verts.add(mat.metallic); verts.add(mat.roughness); verts.add(mat.emissive); verts.add(mat.surfaceId)
        return idx
    }

    fun addQuad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        nx: Float, ny: Float, nz: Float,
        mat: MatSpec
    ) {
        val i0 = addVertex(ax, ay, az, nx, ny, nz, mat)
        val i1 = addVertex(bx, by, bz, nx, ny, nz, mat)
        val i2 = addVertex(cx, cy, cz, nx, ny, nz, mat)
        val i3 = addVertex(dx, dy, dz, nx, ny, nz, mat)
        inds.add(i0); inds.add(i1); inds.add(i2)
        inds.add(i0); inds.add(i2); inds.add(i3)
    }

    fun addTri(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        mat: MatSpec
    ) {
        val ux = bx - ax; val uy = by - ay; val uz = bz - az
        val vx = cx - ax; val vy = cy - ay; val vz = cz - az
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-6f)
        nx /= len; ny /= len; nz /= len
        val i0 = addVertex(ax, ay, az, nx, ny, nz, mat)
        val i1 = addVertex(bx, by, bz, nx, ny, nz, mat)
        val i2 = addVertex(cx, cy, cz, nx, ny, nz, mat)
        inds.add(i0); inds.add(i1); inds.add(i2)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, mat: MatSpec) {
        val x0 = cx - sx * 0.5f; val x1 = cx + sx * 0.5f
        val y0 = cy - sy * 0.5f; val y1 = cy + sy * 0.5f
        val z0 = cz - sz * 0.5f; val z1 = cz + sz * 0.5f
        // Front (+Z)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, mat)
        // Back (-Z)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, mat)
        // Right (+X)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, mat)
        // Left (-X)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, mat)
        // Top (+Y)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, mat)
        // Bottom (-Y)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, mat)
    }

    fun addTaperedBox(
        cx: Float, y0: Float, y1: Float, cz: Float,
        bx: Float, bz: Float,
        tx: Float, tz: Float,
        tzShift: Float = 0f,
        mat: MatSpec
    ) {
        val bx0 = cx - bx * 0.5f; val bx1 = cx + bx * 0.5f
        val bz0 = cz - bz * 0.5f; val bz1 = cz + bz * 0.5f
        val tx0 = cx - tx * 0.5f; val tx1 = cx + tx * 0.5f
        val tz0 = cz + tzShift - tz * 0.5f; val tz1 = cz + tzShift + tz * 0.5f

        addAutoQuad(bx0, y0, bz1, bx1, y0, bz1, tx1, y1, tz1, tx0, y1, tz1, mat)
        addAutoQuad(bx1, y0, bz0, bx0, y0, bz0, tx0, y1, tz0, tx1, y1, tz0, mat)
        addAutoQuad(bx1, y0, bz1, bx1, y0, bz0, tx1, y1, tz0, tx1, y1, tz1, mat)
        addAutoQuad(bx0, y0, bz0, bx0, y0, bz1, tx0, y1, tz1, tx0, y1, tz0, mat)
        addQuad(tx0, y1, tz1, tx1, y1, tz1, tx1, y1, tz0, tx0, y1, tz0, 0f, 1f, 0f, mat)
        addQuad(bx0, y0, bz0, bx1, y0, bz0, bx1, y0, bz1, bx0, y0, bz1, 0f, -1f, 0f, mat)
    }

    fun addAutoQuad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        mat: MatSpec
    ) {
        val ux = bx - ax; val uy = by - ay; val uz = bz - az
        val vx = cx - ax; val vy = cy - ay; val vz = cz - az
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-6f)
        nx /= len; ny /= len; nz /= len
        addQuad(ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz, nx, ny, nz, mat)
    }

    fun addCylinderX(
        cx: Float, cy: Float, cz: Float,
        radius: Float, width: Float, segments: Int,
        matSide: MatSpec, matCap: MatSpec = matSide
    ) {
        val x0 = cx - width * 0.5f
        val x1 = cx + width * 0.5f
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val y0 = cy + kotlin.math.cos(a0) * radius
            val z0 = cz + kotlin.math.sin(a0) * radius
            val y1 = cy + kotlin.math.cos(a1) * radius
            val z1 = cz + kotlin.math.sin(a1) * radius
            addQuad(
                x0, y0, z0, x1, y0, z0, x1, y1, z1, x0, y1, z1,
                0f, kotlin.math.cos((a0 + a1) * 0.5f), kotlin.math.sin((a0 + a1) * 0.5f),
                matSide
            )
            addTri(x1, cy, cz, x1, y0, z0, x1, y1, z1, matCap)
            addTri(x0, cy, cz, x0, y1, z1, x0, y0, z0, matCap)
        }
    }

    fun addCylinderY(
        cx: Float, y0: Float, y1: Float, cz: Float,
        rBottom: Float, rTop: Float, segments: Int,
        mat: MatSpec, capTop: Boolean = true
    ) {
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = kotlin.math.cos(a0); val s0 = kotlin.math.sin(a0)
            val c1 = kotlin.math.cos(a1); val s1 = kotlin.math.sin(a1)
            addAutoQuad(
                cx + c0 * rBottom, y0, cz + s0 * rBottom,
                cx + c1 * rBottom, y0, cz + s1 * rBottom,
                cx + c1 * rTop, y1, cz + s1 * rTop,
                cx + c0 * rTop, y1, cz + s0 * rTop,
                mat
            )
            if (capTop && rTop > 0.001f) {
                addTri(cx, y1, cz, cx + c1 * rTop, y1, cz + s1 * rTop, cx + c0 * rTop, y1, cz + s0 * rTop, mat)
            }
        }
    }

    /** Horizontal cylinder/cone oriented along +Z (backward exhaust pipes & nitro flame cones). */
    fun addCylinderZ(
        cx: Float, cy: Float, z0: Float, z1: Float,
        rStart: Float, rEnd: Float, segments: Int,
        mat: MatSpec, capEnd: Boolean = false
    ) {
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = kotlin.math.cos(a0); val s0 = kotlin.math.sin(a0)
            val c1 = kotlin.math.cos(a1); val s1 = kotlin.math.sin(a1)
            addAutoQuad(
                cx + c0 * rStart, cy + s0 * rStart, z0,
                cx + c1 * rStart, cy + s1 * rStart, z0,
                cx + c1 * rEnd, cy + s1 * rEnd, z1,
                cx + c0 * rEnd, cy + s0 * rEnd, z1,
                mat
            )
            if (capEnd && rEnd > 0.001f) {
                addTri(cx, cy, z1, cx + c0 * rEnd, cy + s0 * rEnd, z1, cx + c1 * rEnd, cy + s1 * rEnd, z1, mat)
            }
        }
    }

    fun build(): Mesh = Mesh(verts.toArray(), inds.toArray())
}

private class FloatArrayList(initialCap: Int) {
    private var data = FloatArray(initialCap)
    var size = 0; private set

    fun add(v: Float) {
        if (size == data.size) data = data.copyOf(data.size * 2)
        data[size++] = v
    }

    fun toArray(): FloatArray = data.copyOf(size)
}

private class IntArrayList(initialCap: Int) {
    private var data = IntArray(initialCap)
    var size = 0; private set

    fun add(v: Int) {
        if (size == data.size) data = data.copyOf(data.size * 2)
        data[size++] = v
    }

    fun toArray(): IntArray = data.copyOf(size)
}
