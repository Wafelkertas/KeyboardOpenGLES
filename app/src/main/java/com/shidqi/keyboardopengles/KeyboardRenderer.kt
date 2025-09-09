package com.shidqi.keyboardopengles

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class KeyboardRenderer : GLSurfaceView.Renderer {

    private var program = 0
    private var positionHandle = 0
    private var colorHandle = 0

    private lateinit var vertexBuffer: FloatBuffer
    private lateinit var colorBuffer: FloatBuffer
    private var projectionMatrixHandle: Int = 0


    private var vertexCount = 0
    var surfaceWidth = 0
    var surfaceHeight = 0

    data class KeyInfo(
        val note: Int,
        val isBlack: Boolean,
        val vertexStart: Int,
        val vertexCount: Int,
        val bounds: RectF
    )

    private val keys = mutableListOf<KeyInfo>()
    private val keyColors = mutableListOf<Float>() // RGBA for each vertex

    override fun onSurfaceCreated(unused: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 1f)

        val vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, vertexShaderCode)
        val fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentShaderCode)

        program = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vertexShader)
            GLES20.glAttachShader(it, fragmentShader)
            GLES20.glLinkProgram(it)
        }


        projectionMatrixHandle = GLES20.glGetUniformLocation(program, "uProjectionMatrix")
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        colorHandle = GLES20.glGetAttribLocation(program, "aColor")

        Log.d("KeyboardRenderer", "OpenGL ES Version: ${GLES20.glGetString(GLES20.GL_VERSION)}")
    }

    override fun onSurfaceChanged(unused: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)

        // Update projection matrix to flip Y axis correctly
        val ratio: Float = width.toFloat() / height.toFloat()
        val projectionMatrix = FloatArray(16)
        Matrix.orthoM(projectionMatrix, 0, -1f, 1f, -1f / ratio, 1f / ratio, -1f, 1f)
        GLES20.glUniformMatrix4fv(projectionMatrixHandle, 1, false, projectionMatrix, 0)

        setupKeyboardVertices()
        surfaceWidth = width
        surfaceHeight = height
    }

    override fun onDrawFrame(unused: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        GLES20.glUseProgram(program)

        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glVertexAttribPointer(positionHandle, 2, GLES20.GL_FLOAT, false, 0, vertexBuffer)

        GLES20.glEnableVertexAttribArray(colorHandle)
        GLES20.glVertexAttribPointer(colorHandle, 4, GLES20.GL_FLOAT, false, 0, colorBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(colorHandle)
    }

    /** Build keyboard geometry + MIDI mapping (48–71) */
    private fun setupKeyboardVertices() {
        keys.clear()
        keyColors.clear()

        val whiteNotes = listOf(48, 50, 52, 53, 55, 57, 59, 60, 62, 64, 65, 67, 69, 71)
        val blackNotes = mapOf(
            49 to 0, 51 to 1, 54 to 3, 56 to 4, 58 to 5,
            61 to 7, 63 to 8, 66 to 10, 68 to 11, 70 to 12
        )

        val whiteCount = whiteNotes.size
        val keyWidth = 2f / whiteCount
        val whiteHeight = 1.6f
        val blackHeight = whiteHeight * 0.6f
        val blackWidth = keyWidth * 0.6f

        val vertices = mutableListOf<Float>()
        fun addRect(x0: Float, y0: Float, x1: Float, y1: Float, color: FloatArray, note: Int, isBlack: Boolean) {
            val start = vertices.size / 2
            vertices.addAll(listOf(
                x0, y0, x1, y0, x1, y1,
                x0, y0, x1, y1, x0, y1
            ))
            repeat(6) { keyColors.addAll(color.toList()) }
            val end = vertices.size / 2
            keys.add(KeyInfo(note, isBlack, start, end - start, RectF(x0, y0, x1, y1)))
        }

        val yBottom = -1f
        val yTopWhite = yBottom + whiteHeight
        val yTopBlack = yBottom + blackHeight

        // white keys
        for ((i, note) in whiteNotes.withIndex()) {
            val x0 = -1f + i * keyWidth
            val x1 = x0 + keyWidth
            addRect(x0, yBottom, x1, yTopWhite, floatArrayOf(1f, 1f, 1f, 1f), note, false)
        }

        // black keys
        for ((note, pos) in blackNotes) {
            val x0 = -1f + (pos + 1) * keyWidth - (blackWidth / 2f)
            val x1 = x0 + blackWidth
            addRect(x0, yBottom, x1, yTopBlack, floatArrayOf(0f, 0f, 0f, 1f), note, true)
        }

        vertexCount = vertices.size / 2

        vertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().put(vertices.toFloatArray())
        vertexBuffer.position(0)

        colorBuffer = ByteBuffer.allocateDirect(keyColors.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().put(keyColors.toFloatArray())
        colorBuffer.position(0)
    }

    /** Hit test: returns MIDI note or null */
    fun getKeyAt(x: Float, y: Float, width: Int, height: Int): Int? {
        val ndcX = (x / width) * 2f - 1f
        val ndcY = (height - y) / height * 2f - 1f

        // check black keys first
        keys.filter { it.isBlack }.forEach {
            if (it.bounds.contains(ndcX, ndcY)) return it.note
        }
        keys.filter { !it.isBlack }.forEach {
            if (it.bounds.contains(ndcX, ndcY)) return it.note
        }
        return null
    }

    /** Highlight pressed */
    fun pressKey(note: Int) {
        val key = keys.find { it.note == note } ?: return
        val color = if (key.isBlack) floatArrayOf(0.3f, 0.3f, 0.3f, 1f) else floatArrayOf(0.3f, 0.6f, 1f, 1f)
        recolorKey(key, color)
    }

    /** Release key to base color */
    fun releaseKey(note: Int) {
        val key = keys.find { it.note == note } ?: return
        val baseColor = if (key.isBlack) floatArrayOf(0f, 0f, 0f, 1f) else floatArrayOf(1f, 1f, 1f, 1f)
        recolorKey(key, baseColor)
    }

    private fun recolorKey(key: KeyInfo, color: FloatArray) {
        val offset = key.vertexStart * 4
        for (i in 0 until key.vertexCount) {
            for (j in 0 until 4) {
                keyColors[offset + i * 4 + j] = color[j]
            }
        }
        colorBuffer.position(0)
        colorBuffer.put(keyColors.toFloatArray())
        colorBuffer.position(0)
    }

    private fun loadShader(type: Int, shaderCode: String): Int {
        return GLES20.glCreateShader(type).also { shader ->
            GLES20.glShaderSource(shader, shaderCode)
            GLES20.glCompileShader(shader)
            val compiled = IntArray(1)
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
            if (compiled[0] == 0) {
                Log.e("KeyboardRenderer", "Shader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
                GLES20.glDeleteShader(shader)
            }
        }
    }

    companion object {
        private const val vertexShaderCode = """
            attribute vec2 aPosition;
            attribute vec4 aColor;
            uniform mat4 uProjectionMatrix;
            varying vec4 vColor;
            void main() {
                gl_Position = vec4(aPosition, 0.0, 1.0);
                vColor = aColor;
            }
        """

        private const val fragmentShaderCode = """
            precision mediump float;
            varying vec4 vColor;
            void main() {
                gl_FragColor = vColor;
            }
        """
    }
}

/** Rectangle helper */
data class RectF(val left: Float, val bottom: Float, val right: Float, val top: Float) {
    fun contains(x: Float, y: Float): Boolean =
        x in left..right && y in bottom..top
}
