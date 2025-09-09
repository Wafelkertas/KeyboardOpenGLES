package com.shidqi.keyboardopengles

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

class KeyboardDrawable {
    private val numKeys = 24 // Two octaves for demo
    private val vertexBuffer: FloatBuffer
    private val colorBuffer: FloatBuffer
    private val program: Int

    init {
        // Each key = 2 triangles = 6 vertices
        val vertices = FloatArray(numKeys * 12)
        val colors = FloatArray(numKeys * 24)

        for (i in 0 until numKeys) {
            val xStart = -1f + (2f / numKeys) * i
            val xEnd = xStart + (2f / numKeys)
            val top = 1f
            val bottom = -1f

            // 2 triangles per key
            val offset = i * 12
            vertices[offset + 0] = xStart; vertices[offset + 1] = bottom
            vertices[offset + 2] = xEnd;   vertices[offset + 3] = bottom
            vertices[offset + 4] = xStart; vertices[offset + 5] = top

            vertices[offset + 6] = xStart; vertices[offset + 7] = top
            vertices[offset + 8] = xEnd;   vertices[offset + 9] = bottom
            vertices[offset +10] = xEnd;   vertices[offset +11] = top

            // White keys → light gray
            val colorOffset = i * 24
            for (j in 0 until 6) {
                colors[colorOffset + j * 4] = 1f
                colors[colorOffset + j * 4 + 1] = 1f
                colors[colorOffset + j * 4 + 2] = 1f
                colors[colorOffset + j * 4 + 3] = 1f
            }
        }

        vertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(vertices)
                position(0)
            }

        colorBuffer = ByteBuffer.allocateDirect(colors.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(colors)
                position(0)
            }

        program = buildProgram(VERTEX_SHADER, FRAGMENT_SHADER)
    }

    fun resize(width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
    }

    fun draw() {
        GLES20.glUseProgram(program)

        val positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        val colorHandle = GLES20.glGetAttribLocation(program, "aColor")

        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glVertexAttribPointer(positionHandle, 2, GLES20.GL_FLOAT, false, 0, vertexBuffer)

        GLES20.glEnableVertexAttribArray(colorHandle)
        GLES20.glVertexAttribPointer(colorHandle, 4, GLES20.GL_FLOAT, false, 0, colorBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, numKeys * 6)

        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(colorHandle)
    }

    private fun buildProgram(vertexSrc: String, fragmentSrc: String): Int {
        fun loadShader(type: Int, src: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, src)
            GLES20.glCompileShader(shader)
            return shader
        }
        val vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vertexShader)
        GLES20.glAttachShader(program, fragmentShader)
        GLES20.glLinkProgram(program)
        return program
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec2 aPosition;
            attribute vec4 aColor;
            varying vec4 vColor;
            void main() {
                vColor = aColor;
                gl_Position = vec4(aPosition, 0.0, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec4 vColor;
            void main() {
                gl_FragColor = vColor;
            }
        """
    }
}