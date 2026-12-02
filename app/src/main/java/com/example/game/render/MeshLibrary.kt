package com.example.game.render

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MeshData(val vertexBuffer: FloatBuffer, val vertexCount: Int)

/**
 * Pre-allocated direct-buffer 3D meshes with position (x,y,z) + normal (nx,ny,nz).
 * Zero allocations during per-frame rendering for smooth 60 FPS on all Android devices.
 */
class MeshLibrary {

    val box: MeshData = buildBoxMesh()
    val ramp: MeshData = buildRampMesh()
    val cylinder: MeshData = buildCylinderMesh(segments = 12)
    val octahedron: MeshData = buildOctahedronMesh()
    val skyQuad: FloatBuffer = toDirectFloatBuffer(
        floatArrayOf(
            // x, y, topFactor (0 = horizon/bottom, 1 = sky top)
            -1f, -1f, 0f,
             1f, -1f, 0f,
            -1f,  1f, 1f,
            -1f,  1f, 1f,
             1f, -1f, 0f,
             1f,  1f, 1f
        )
    )

    fun bindAndDraw(mesh: MeshData, posHandle: Int, normHandle: Int) {
        val stride = 6 * 4
        mesh.vertexBuffer.position(0)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, stride, mesh.vertexBuffer)
        GLES20.glEnableVertexAttribArray(posHandle)

        mesh.vertexBuffer.position(3)
        GLES20.glVertexAttribPointer(normHandle, 3, GLES20.GL_FLOAT, false, stride, mesh.vertexBuffer)
        GLES20.glEnableVertexAttribArray(normHandle)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun buildBoxMesh(): MeshData {
        val h = 0.5f
        val list = ArrayList<Float>(36 * 6)
        fun quad(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            fun v(x: Float, y: Float, z: Float) {
                list.add(x); list.add(y); list.add(z)
                list.add(nx); list.add(ny); list.add(nz)
            }
            v(x0, y0, z0); v(x1, y1, z1); v(x2, y2, z2)
            v(x0, y0, z0); v(x2, y2, z2); v(x3, y3, z3)
        }
        // Front (+Z)
        quad(-h, -h, h, h, -h, h, h, h, h, -h, h, h, 0f, 0f, 1f)
        // Back (-Z)
        quad(h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h, 0f, 0f, -1f)
        // Left (-X)
        quad(-h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h, -1f, 0f, 0f)
        // Right (+X)
        quad(h, -h, h, h, -h, -h, h, h, -h, h, h, h, 1f, 0f, 0f)
        // Top (+Y)
        quad(-h, h, h, h, h, h, h, h, -h, -h, h, -h, 0f, 1f, 0f)
        // Bottom (-Y)
        quad(-h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h, 0f, -1f, 0f)

        return MeshData(toDirectFloatBuffer(list.toFloatArray()), list.size / 6)
    }

    private fun buildRampMesh(): MeshData {
        // Wedge rising from front (+Z, y=-0.5) up to back (-Z, y=+0.5)
        val h = 0.5f
        val list = ArrayList<Float>(24 * 6)
        fun tri(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            fun v(x: Float, y: Float, z: Float) {
                list.add(x); list.add(y); list.add(z)
                list.add(nx); list.add(ny); list.add(nz)
            }
            v(x0, y0, z0); v(x1, y1, z1); v(x2, y2, z2)
        }
        val invSqrt2 = 0.7071f
        // Sloped top surface
        tri(-h, -h, h, h, -h, h, h, h, -h, 0f, invSqrt2, invSqrt2)
        tri(-h, -h, h, h, h, -h, -h, h, -h, 0f, invSqrt2, invSqrt2)
        // Back vertical wall (-Z)
        tri(h, -h, -h, -h, -h, -h, -h, h, -h, 0f, 0f, -1f)
        tri(h, -h, -h, -h, h, -h, h, h, -h, 0f, 0f, -1f)
        // Bottom
        tri(-h, -h, -h, h, -h, -h, h, -h, h, 0f, -1f, 0f)
        tri(-h, -h, -h, h, -h, h, -h, -h, h, 0f, -1f, 0f)
        // Left & right sides
        tri(-h, -h, -h, -h, -h, h, -h, h, -h, -1f, 0f, 0f)
        tri(h, -h, h, h, -h, -h, h, h, -h, 1f, 0f, 0f)

        return MeshData(toDirectFloatBuffer(list.toFloatArray()), list.size / 6)
    }

    private fun buildCylinderMesh(segments: Int): MeshData {
        // Unit cylinder oriented along Z axis (radius 0.5, length 1.0) — great for coins & wheels!
        val r = 0.5f
        val hz = 0.5f
        val list = ArrayList<Float>(segments * 12 * 6)
        fun v(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float) {
            list.add(x); list.add(y); list.add(z)
            list.add(nx); list.add(ny); list.add(nz)
        }
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            // Front cap (+Z)
            v(0f, 0f, hz, 0f, 0f, 1f)
            v(c0 * r, s0 * r, hz, 0f, 0f, 1f)
            v(c1 * r, s1 * r, hz, 0f, 0f, 1f)
            // Back cap (-Z)
            v(0f, 0f, -hz, 0f, 0f, -1f)
            v(c1 * r, s1 * r, -hz, 0f, 0f, -1f)
            v(c0 * r, s0 * r, -hz, 0f, 0f, -1f)
            // Side quad
            v(c0 * r, s0 * r, hz, c0, s0, 0f)
            v(c0 * r, s0 * r, -hz, c0, s0, 0f)
            v(c1 * r, s1 * r, -hz, c1, s1, 0f)

            v(c0 * r, s0 * r, hz, c0, s0, 0f)
            v(c1 * r, s1 * r, -hz, c1, s1, 0f)
            v(c1 * r, s1 * r, hz, c1, s1, 0f)
        }
        return MeshData(toDirectFloatBuffer(list.toFloatArray()), list.size / 6)
    }

    private fun buildOctahedronMesh(): MeshData {
        val pts = arrayOf(
            floatArrayOf(0f, 0.55f, 0f),   // 0 top
            floatArrayOf(0f, -0.55f, 0f),  // 1 bottom
            floatArrayOf(0.5f, 0f, 0f),    // 2 right
            floatArrayOf(-0.5f, 0f, 0f),   // 3 left
            floatArrayOf(0f, 0f, 0.5f),    // 4 front
            floatArrayOf(0f, 0f, -0.5f)    // 5 back
        )
        val faces = arrayOf(
            intArrayOf(0, 4, 2), intArrayOf(0, 2, 5), intArrayOf(0, 5, 3), intArrayOf(0, 3, 4),
            intArrayOf(1, 2, 4), intArrayOf(1, 5, 2), intArrayOf(1, 3, 5), intArrayOf(1, 4, 3)
        )
        val list = ArrayList<Float>(faces.size * 3 * 6)
        for (f in faces) {
            val p0 = pts[f[0]]; val p1 = pts[f[1]]; val p2 = pts[f[2]]
            val ux = p1[0] - p0[0]; val uy = p1[1] - p0[1]; val uz = p1[2] - p0[2]
            val vx = p2[0] - p0[0]; val vy = p2[1] - p0[1]; val vz = p2[2] - p0[2]
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
            nx /= len; ny /= len; nz /= len
            for (p in arrayOf(p0, p1, p2)) {
                list.add(p[0]); list.add(p[1]); list.add(p[2])
                list.add(nx); list.add(ny); list.add(nz)
            }
        }
        return MeshData(toDirectFloatBuffer(list.toFloatArray()), list.size / 6)
    }

    private fun toDirectFloatBuffer(data: FloatArray): FloatBuffer {
        return ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }
    }
}
