package com.example.game.engine

import android.opengl.GLES20
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GlShaderProgram {
    val programId: Int
    val aPosition: Int
    val aNormal: Int
    val uMVP: Int
    val uModel: Int
    val uColor: Int
    val uEmissive: Int
    val uSunDir: Int
    val uAmbient: Int
    val uHeadlightOn: Int
    val uHeadlightPos: Int
    val uHeadlightDir: Int
    val uFogColor: Int
    val uFogDensity: Int

    init {
        val vertexSrc = """
            uniform mat4 uMVP;
            uniform mat4 uModel;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            void main() {
                vec4 worldPos = uModel * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize(mat3(uModel) * aNormal);
                gl_Position = uMVP * vec4(aPosition, 1.0);
            }
        """.trimIndent()

        val fragmentSrc = """
            precision mediump float;
            uniform vec3 uColor;
            uniform float uEmissive;
            uniform vec3 uSunDir;
            uniform float uAmbient;
            uniform float uHeadlightOn;
            uniform vec3 uHeadlightPos;
            uniform vec3 uHeadlightDir;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;

            void main() {
                vec3 norm = normalize(vWorldNormal);
                float diff = max(dot(norm, normalize(uSunDir)), 0.0);
                vec3 lit = uColor * (uAmbient + diff * (0.72 * uAmbient + 0.18));

                if (uHeadlightOn > 0.5) {
                    vec3 toFrag = vWorldPos - uHeadlightPos;
                    float dist = length(toFrag);
                    vec3 dir = toFrag / max(dist, 0.001);
                    float cone = dot(dir, normalize(uHeadlightDir));
                    float spot = smoothstep(0.76, 0.96, cone);
                    float atten = 1.0 / (1.0 + 0.014 * dist + 0.0016 * dist * dist);
                    float beamDiff = max(dot(norm, -dir), 0.25);
                    lit += uColor * vec3(1.0, 0.92, 0.72) * spot * atten * beamDiff * 2.4;
                }

                vec3 finalCol = mix(lit, uColor, clamp(uEmissive, 0.0, 1.0));
                float camDist = length(vWorldPos - uHeadlightPos);
                float fogFactor = clamp(exp(-pow(camDist * uFogDensity, 1.5)), 0.0, 1.0);
                finalCol = mix(uFogColor, finalCol, fogFactor);
                gl_FragColor = vec4(finalCol, 1.0);
            }
        """.trimIndent()

        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        programId = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vs)
            GLES20.glAttachShader(it, fs)
            GLES20.glLinkProgram(it)
        }
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        uMVP = GLES20.glGetUniformLocation(programId, "uMVP")
        uModel = GLES20.glGetUniformLocation(programId, "uModel")
        uColor = GLES20.glGetUniformLocation(programId, "uColor")
        uEmissive = GLES20.glGetUniformLocation(programId, "uEmissive")
        uSunDir = GLES20.glGetUniformLocation(programId, "uSunDir")
        uAmbient = GLES20.glGetUniformLocation(programId, "uAmbient")
        uHeadlightOn = GLES20.glGetUniformLocation(programId, "uHeadlightOn")
        uHeadlightPos = GLES20.glGetUniformLocation(programId, "uHeadlightPos")
        uHeadlightDir = GLES20.glGetUniformLocation(programId, "uHeadlightDir")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(programId, "uFogDensity")
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }
}

class GlMesh(
    vertices: FloatArray, // interleaved x, y, z, nx, ny, nz
    indices: ShortArray
) {
    private val vertexBuffer: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(vertices)
            position(0)
        }
    private val indexBuffer: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
        .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
            put(indices)
            position(0)
        }
    val indexCount: Int = indices.size

    fun draw(program: GlShaderProgram, mvp: FloatArray, model: FloatArray, r: Float, g: Float, b: Float, emissive: Float = 0f) {
        GLES20.glUniformMatrix4fv(program.uMVP, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(program.uModel, 1, false, model, 0)
        GLES20.glUniform3f(program.uColor, r, g, b)
        GLES20.glUniform1f(program.uEmissive, emissive)

        val stride = 6 * 4
        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(program.aPosition)
        GLES20.glVertexAttribPointer(program.aPosition, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)

        vertexBuffer.position(3)
        GLES20.glEnableVertexAttribArray(program.aNormal)
        GLES20.glVertexAttribPointer(program.aNormal, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, indexBuffer)
    }
}

object GlMeshFactory {

    fun createBox(): GlMesh {
        val v = floatArrayOf(
            // Front (+Z)
            -0.5f, -0.5f,  0.5f,  0f,  0f,  1f,
             0.5f, -0.5f,  0.5f,  0f,  0f,  1f,
             0.5f,  0.5f,  0.5f,  0f,  0f,  1f,
            -0.5f,  0.5f,  0.5f,  0f,  0f,  1f,
            // Back (-Z)
             0.5f, -0.5f, -0.5f,  0f,  0f, -1f,
            -0.5f, -0.5f, -0.5f,  0f,  0f, -1f,
            -0.5f,  0.5f, -0.5f,  0f,  0f, -1f,
             0.5f,  0.5f, -0.5f,  0f,  0f, -1f,
            // Left (-X)
            -0.5f, -0.5f, -0.5f, -1f,  0f,  0f,
            -0.5f, -0.5f,  0.5f, -1f,  0f,  0f,
            -0.5f,  0.5f,  0.5f, -1f,  0f,  0f,
            -0.5f,  0.5f, -0.5f, -1f,  0f,  0f,
            // Right (+X)
             0.5f, -0.5f,  0.5f,  1f,  0f,  0f,
             0.5f, -0.5f, -0.5f,  1f,  0f,  0f,
             0.5f,  0.5f, -0.5f,  1f,  0f,  0f,
             0.5f,  0.5f,  0.5f,  1f,  0f,  0f,
            // Top (+Y)
            -0.5f,  0.5f,  0.5f,  0f,  1f,  0f,
             0.5f,  0.5f,  0.5f,  0f,  1f,  0f,
             0.5f,  0.5f, -0.5f,  0f,  1f,  0f,
            -0.5f,  0.5f, -0.5f,  0f,  1f,  0f,
            // Bottom (-Y)
            -0.5f, -0.5f, -0.5f,  0f, -1f,  0f,
             0.5f, -0.5f, -0.5f,  0f, -1f,  0f,
             0.5f, -0.5f,  0.5f,  0f, -1f,  0f,
            -0.5f, -0.5f,  0.5f,  0f, -1f,  0f
        )
        val idx = ShortArray(36)
        for (f in 0 until 6) {
            val base = (f * 4).toShort()
            idx[f * 6 + 0] = base
            idx[f * 6 + 1] = (base + 1).toShort()
            idx[f * 6 + 2] = (base + 2).toShort()
            idx[f * 6 + 3] = base
            idx[f * 6 + 4] = (base + 2).toShort()
            idx[f * 6 + 5] = (base + 3).toShort()
        }
        return GlMesh(v, idx)
    }

    fun createCylinder(segments: Int = 12, axisX: Boolean = false): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        for (i in 0..segments) {
            val ang = (i.toFloat() / segments) * 2f * PI.toFloat()
            val c = cos(ang) * 0.5f
            val s = sin(ang) * 0.5f
            val nc = cos(ang)
            val ns = sin(ang)
            if (axisX) {
                verts.addAll(listOf(-0.5f, c, s, 0f, nc, ns))
                verts.addAll(listOf( 0.5f, c, s, 0f, nc, ns))
            } else {
                verts.addAll(listOf(c, -0.5f, s, nc, 0f, ns))
                verts.addAll(listOf(c,  0.5f, s, nc, 0f, ns))
            }
        }
        for (i in 0 until segments) {
            val b = (i * 2).toShort()
            inds.addAll(listOf(b, (b + 1).toShort(), (b + 2).toShort()))
            inds.addAll(listOf((b + 1).toShort(), (b + 3).toShort(), (b + 2).toShort()))
        }
        // Caps
        val capCenterStart = (verts.size / 6).toShort()
        if (axisX) {
            verts.addAll(listOf(-0.5f, 0f, 0f, -1f, 0f, 0f))
            verts.addAll(listOf( 0.5f, 0f, 0f,  1f, 0f, 0f))
        } else {
            verts.addAll(listOf(0f, -0.5f, 0f, 0f, -1f, 0f))
            verts.addAll(listOf(0f,  0.5f, 0f, 0f,  1f, 0f))
        }
        val ringStart = (verts.size / 6).toShort()
        for (i in 0..segments) {
            val ang = (i.toFloat() / segments) * 2f * PI.toFloat()
            val c = cos(ang) * 0.5f
            val s = sin(ang) * 0.5f
            if (axisX) {
                verts.addAll(listOf(-0.5f, c, s, -1f, 0f, 0f))
                verts.addAll(listOf( 0.5f, c, s,  1f, 0f, 0f))
            } else {
                verts.addAll(listOf(c, -0.5f, s, 0f, -1f, 0f))
                verts.addAll(listOf(c,  0.5f, s, 0f,  1f, 0f))
            }
        }
        for (i in 0 until segments) {
            val r = (ringStart + i * 2).toShort()
            inds.addAll(listOf(capCenterStart, r, (r + 2).toShort()))
            inds.addAll(listOf((capCenterStart + 1).toShort(), (r + 1).toShort(), (r + 3).toShort()))
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    fun createCone(segments: Int = 10): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        verts.addAll(listOf(0f, 0.5f, 0f, 0f, 1f, 0f))
        for (i in 0..segments) {
            val ang = (i.toFloat() / segments) * 2f * PI.toFloat()
            val c = cos(ang) * 0.5f
            val s = sin(ang) * 0.5f
            verts.addAll(listOf(c, -0.5f, s, cos(ang) * 0.8f, 0.45f, sin(ang) * 0.8f))
        }
        for (i in 1..segments) {
            inds.addAll(listOf(0.toShort(), i.toShort(), (i + 1).toShort()))
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    fun buildRibbonMesh(
        samples: List<TrackSample>,
        leftWidth: Float,
        rightWidth: Float,
        yOffset: Float,
        filter: (TrackSample) -> Boolean = { true }
    ): GlMesh? {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        var vertBase: Int
        for (i in 0 until samples.size - 1) {
            val a = samples[i]
            val b = samples[i + 1]
            if (!filter(a) && !filter(b)) continue
            vertBase = verts.size / 6
            if (vertBase > 60000) break

            verts.addAll(listOf(a.cx + a.nx * leftWidth, a.cy + yOffset, a.cz + a.nz * leftWidth, 0f, 1f, 0f))
            verts.addAll(listOf(a.cx + a.nx * rightWidth, a.cy + yOffset, a.cz + a.nz * rightWidth, 0f, 1f, 0f))
            verts.addAll(listOf(b.cx + b.nx * leftWidth, b.cy + yOffset, b.cz + b.nz * leftWidth, 0f, 1f, 0f))
            verts.addAll(listOf(b.cx + b.nx * rightWidth, b.cy + yOffset, b.cz + b.nz * rightWidth, 0f, 1f, 0f))

            val v0 = vertBase.toShort()
            inds.addAll(listOf(v0, (v0 + 1).toShort(), (v0 + 2).toShort()))
            inds.addAll(listOf((v0 + 1).toShort(), (v0 + 3).toShort(), (v0 + 2).toShort()))
        }
        if (inds.isEmpty()) return null
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    fun buildDashedCenterLine(samples: List<TrackSample>, yOffset: Float = 0.03f): GlMesh? {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        for (i in 0 until samples.size - 1 step 2) {
            val a = samples[i]
            val b = samples[i + 1]
            if (a.isBridge || a.isWaterFord) continue
            val vb = (verts.size / 6)
            if (vb > 60000) break
            val hw = 0.14f
            verts.addAll(listOf(a.cx - a.nx * hw, a.cy + yOffset, a.cz - a.nz * hw, 0f, 1f, 0f))
            verts.addAll(listOf(a.cx + a.nx * hw, a.cy + yOffset, a.cz + a.nz * hw, 0f, 1f, 0f))
            verts.addAll(listOf(b.cx - b.nx * hw, b.cy + yOffset, b.cz - b.nz * hw, 0f, 1f, 0f))
            verts.addAll(listOf(b.cx + b.nx * hw, b.cy + yOffset, b.cz + b.nz * hw, 0f, 1f, 0f))
            val v0 = vb.toShort()
            inds.addAll(listOf(v0, (v0 + 1).toShort(), (v0 + 2).toShort()))
            inds.addAll(listOf((v0 + 1).toShort(), (v0 + 3).toShort(), (v0 + 2).toShort()))
        }
        if (inds.isEmpty()) return null
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    fun buildSideBankMesh(samples: List<TrackSample>, innerOffset: Float, outerOffset: Float, outerYDelta: Float): GlMesh? {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        for (i in 0 until samples.size - 1) {
            val a = samples[i]
            val b = samples[i + 1]
            if (a.isBridge && b.isBridge) continue
            val vb = (verts.size / 6)
            if (vb > 60000) break
            val ny = if (outerYDelta > 0f) 0.5f else 0.85f
            val sideSign = if (outerOffset > 0f) -0.45f else 0.45f
            verts.addAll(listOf(a.cx + a.nx * innerOffset, a.cy - 0.05f, a.cz + a.nz * innerOffset, a.nx * sideSign, ny, a.nz * sideSign))
            verts.addAll(listOf(a.cx + a.nx * outerOffset, a.cy + outerYDelta, a.cz + a.nz * outerOffset, a.nx * sideSign, ny, a.nz * sideSign))
            verts.addAll(listOf(b.cx + b.nx * innerOffset, b.cy - 0.05f, b.cz + b.nz * innerOffset, b.nx * sideSign, ny, b.nz * sideSign))
            verts.addAll(listOf(b.cx + b.nx * outerOffset, b.cy + outerYDelta, b.cz + b.nz * outerOffset, b.nx * sideSign, ny, b.nz * sideSign))
            val v0 = vb.toShort()
            inds.addAll(listOf(v0, (v0 + 1).toShort(), (v0 + 2).toShort()))
            inds.addAll(listOf((v0 + 1).toShort(), (v0 + 3).toShort(), (v0 + 2).toShort()))
        }
        if (inds.isEmpty()) return null
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }
}

fun setMvpFromModel(mvpOut: FloatArray, vp: FloatArray, model: FloatArray) {
    Matrix.multiplyMM(mvpOut, 0, vp, 0, model, 0)
}
