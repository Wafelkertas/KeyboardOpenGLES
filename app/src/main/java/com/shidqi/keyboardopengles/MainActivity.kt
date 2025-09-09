package com.shidqi.keyboardopengles

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private lateinit var glView: KeyboardGLSurfaceView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize the OpenGL ES Keyboard View
        glView = KeyboardGLSurfaceView(this)

        // Set the GLSurfaceView as the content view
        setContentView(glView)
    }

    override fun onPause() {
        super.onPause()
        // Pause rendering when activity is not visible
        glView.onPause()
    }

    override fun onResume() {
        super.onResume()
        // Resume rendering when activity becomes visible again
        glView.onResume()
    }
}