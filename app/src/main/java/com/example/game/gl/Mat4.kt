package com.example.game.gl

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object Mat4 {

    fun identity(out: FloatArray) {
        out[0] = 1f; out[1] = 0f; out[2] = 0f; out[3] = 0f
        out[4] = 0f; out[5] = 1f; out[6] = 0f; out[7] = 0f
        out[8] = 0f; out[9] = 0f; out[10] = 1f; out[11] = 0f
        out[12] = 0f; out[13] = 0f; out[14] = 0f; out[15] = 1f
    }

    fun copy(src: FloatArray, dst: FloatArray) {
        System.arraycopy(src, 0, dst, 0, 16)
    }

    fun perspective(out: FloatArray, fovDeg: Float, aspect: Float, near: Float, far: Float) {
        val f = 1f / tan(Math.toRadians((fovDeg * 0.5f).toDouble())).toFloat()
        val nf = 1f / (near - far)
        out[0] = f / aspect; out[1] = 0f; out[2] = 0f; out[3] = 0f
        out[4] = 0f; out[5] = f; out[6] = 0f; out[7] = 0f
        out[8] = 0f; out[9] = 0f; out[10] = (far + near) * nf; out[11] = -1f
        out[12] = 0f; out[13] = 0f; out[14] = (2f * far * near) * nf; out[15] = 0f
    }

    fun lookAt(
        out: FloatArray,
        eyeX: Float, eyeY: Float, eyeZ: Float,
        centerX: Float, centerY: Float, centerZ: Float,
        upX: Float, upY: Float, upZ: Float
    ) {
        var fx = centerX - eyeX
        var fy = centerY - eyeY
        var fz = centerZ - eyeZ
        val rlf = 1f / sqrt(fx * fx + fy * fy + fz * fz).coerceAtLeast(1e-6f)
        fx *= rlf; fy *= rlf; fz *= rlf

        var sx = fy * upZ - fz * upY
        var sy = fz * upX - fx * upZ
        var sz = fx * upY - fy * upX
        val rls = 1f / sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(1e-6f)
        sx *= rls; sy *= rls; sz *= rls

        val ux = sy * fz - sz * fy
        val uy = sz * fx - sx * fz
        val uz = sx * fy - sy * fx

        out[0] = sx; out[1] = ux; out[2] = -fx; out[3] = 0f
        out[4] = sy; out[5] = uy; out[6] = -fy; out[7] = 0f
        out[8] = sz; out[9] = uz; out[10] = -fz; out[11] = 0f
        out[12] = -(sx * eyeX + sy * eyeY + sz * eyeZ)
        out[13] = -(ux * eyeX + uy * eyeY + uz * eyeZ)
        out[14] = (fx * eyeX + fy * eyeY + fz * eyeZ)
        out[15] = 1f
    }

    fun multiply(out: FloatArray, a: FloatArray, b: FloatArray) {
        val a00 = a[0]; val a01 = a[1]; val a02 = a[2]; val a03 = a[3]
        val a10 = a[4]; val a11 = a[5]; val a12 = a[6]; val a13 = a[7]
        val a20 = a[8]; val a21 = a[9]; val a22 = a[10]; val a23 = a[11]
        val a30 = a[12]; val a31 = a[13]; val a32 = a[14]; val a33 = a[15]

        var b0 = b[0]; var b1 = b[1]; var b2 = b[2]; var b3 = b[3]
        out[0] = b0 * a00 + b1 * a10 + b2 * a20 + b3 * a30
        out[1] = b0 * a01 + b1 * a11 + b2 * a21 + b3 * a31
        out[2] = b0 * a02 + b1 * a12 + b2 * a22 + b3 * a32
        out[3] = b0 * a03 + b1 * a13 + b2 * a23 + b3 * a33

        b0 = b[4]; b1 = b[5]; b2 = b[6]; b3 = b[7]
        out[4] = b0 * a00 + b1 * a10 + b2 * a20 + b3 * a30
        out[5] = b0 * a01 + b1 * a11 + b2 * a21 + b3 * a31
        out[6] = b0 * a02 + b1 * a12 + b2 * a22 + b3 * a32
        out[7] = b0 * a03 + b1 * a13 + b2 * a23 + b3 * a33

        b0 = b[8]; b1 = b[9]; b2 = b[10]; b3 = b[11]
        out[8] = b0 * a00 + b1 * a10 + b2 * a20 + b3 * a30
        out[9] = b0 * a01 + b1 * a11 + b2 * a21 + b3 * a31
        out[10] = b0 * a02 + b1 * a12 + b2 * a22 + b3 * a32
        out[11] = b0 * a03 + b1 * a13 + b2 * a23 + b3 * a33

        b0 = b[12]; b1 = b[13]; b2 = b[14]; b3 = b[15]
        out[12] = b0 * a00 + b1 * a10 + b2 * a20 + b3 * a30
        out[13] = b0 * a01 + b1 * a11 + b2 * a21 + b3 * a31
        out[14] = b0 * a02 + b1 * a12 + b2 * a22 + b3 * a32
        out[15] = b0 * a03 + b1 * a13 + b2 * a23 + b3 * a33
    }

    fun setTransform(
        out: FloatArray,
        tx: Float, ty: Float, tz: Float,
        rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f,
        sx: Float = 1f, sy: Float = 1f, sz: Float = 1f
    ) {
        val cx = cos(rotX); val srx = sin(rotX)
        val cy = cos(rotY); val sry = sin(rotY)
        val cz = cos(rotZ); val srz = sin(rotZ)

        // Y * X * Z order (heading, pitch, roll)
        val r00 = cy * cz + sry * srx * srz
        val r01 = cx * srz
        val r02 = -sry * cz + cy * srx * srz

        val r10 = -cy * srz + sry * srx * cz
        val r11 = cx * cz
        val r12 = sry * srz + cy * srx * cz

        val r20 = sry * cx
        val r21 = -srx
        val r22 = cy * cx

        out[0] = r00 * sx; out[1] = r01 * sx; out[2] = r02 * sx; out[3] = 0f
        out[4] = r10 * sy; out[5] = r11 * sy; out[6] = r12 * sy; out[7] = 0f
        out[8] = r20 * sz; out[9] = r21 * sz; out[10] = r22 * sz; out[11] = 0f
        out[12] = tx; out[13] = ty; out[14] = tz; out[15] = 1f
    }

    fun translate(out: FloatArray, tx: Float, ty: Float, tz: Float) {
        out[12] += out[0] * tx + out[4] * ty + out[8] * tz
        out[13] += out[1] * tx + out[5] * ty + out[9] * tz
        out[14] += out[2] * tx + out[6] * ty + out[10] * tz
    }

    fun transformPoint(m: FloatArray, x: Float, y: Float, z: Float, out: FloatArray) {
        out[0] = m[0] * x + m[4] * y + m[8] * z + m[12]
        out[1] = m[1] * x + m[5] * y + m[9] * z + m[13]
        out[2] = m[2] * x + m[6] * y + m[10] * z + m[14]
    }

    fun worldCurveOffsetX(z: Float, curveX: Float): Float {
        val dz = (-z).coerceAtLeast(0f)
        return curveX * dz * dz * 0.00095f
    }

    fun worldCurveOffsetY(z: Float, curveY: Float): Float {
        val dz = (-z).coerceAtLeast(0f)
        return curveY * dz * dz * 0.00042f
    }
}
