package com.shidqi.keyboardopengles

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent

class KeyboardGLSurfaceView(context: Context) : GLSurfaceView(context) {
    private val renderer: KeyboardRenderer
    private val activeFingers = mutableMapOf<Int, FingerState>()
    private var nextMidiChannel = 1

    override fun onTouchEvent(event: MotionEvent?): Boolean {
        val action = event?.actionMasked ?: 0
        val pointerIndex = event?.actionIndex ?: 0
        val pointerId = event?.getPointerId(pointerIndex) ?: 0

        when (action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val x = event?.getX(pointerIndex) ?: 0f
                val y = event?.getY(pointerIndex) ?: 0f
                handleFingerDown(pointerId, x, y)
            }
            MotionEvent.ACTION_MOVE -> {
                val pointerCount = event?.pointerCount ?: 0
                for (i in 0 until pointerCount) {
                    val id = event?.getPointerId(i) ?: 0
                    val x = event?.getX(i) ?: 0f
                    val y = event?.getY(i) ?: 0f
                    handleFingerMove(id, x, y)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                handleFingerUp(pointerId)
            }
        }
        return true
    }

    private fun handleFingerDown(pointerId: Int, x: Float, y: Float) {
        val note = renderer.getKeyAt(x, y, renderer.surfaceWidth, renderer.surfaceHeight) ?: return
        val midiChannel = nextMidiChannel++
        if (nextMidiChannel > 16) nextMidiChannel = 1

        activeFingers[pointerId] = FingerState(pointerId, note, x, y, x, y, midiChannel)

        renderer.pressKey(note)
        midiSendNoteOn(midiChannel, note)
    }

    private fun handleFingerMove(pointerId: Int, x: Float, y: Float) {
        val finger = activeFingers[pointerId] ?: return
        finger.currentX = x
        finger.currentY = y

        val bendAmount = ((x - finger.startX) / renderer.surfaceWidth) * 8192
        midiSendPitchBend(finger.midiChannel, bendAmount.toInt())

        val verticalDelta = ((finger.startY - y) / height * 127f).toInt()
        midiSendControlChange(finger.midiChannel, 74, verticalDelta.coerceIn(0, 127))
    }

    private fun handleFingerUp(pointerId: Int) {
        val finger = activeFingers.remove(pointerId) ?: return
        renderer.releaseKey(finger.note)
        midiSendNoteOff(finger.midiChannel, finger.note)
    }

    // ---------------- MIDI STUBS ----------------
    private fun midiSendNoteOn(channel: Int, note: Int) {
        println("NoteOn: channel=$channel, note=$note")
    }
    private fun midiSendNoteOff(channel: Int, note: Int) {
        println("NoteOff: channel=$channel, note=$note")
    }
    private fun midiSendPitchBend(channel: Int, value: Int) {
        println("PitchBend: channel=$channel, value=$value")
    }
    private fun midiSendControlChange(channel: Int, controller: Int, value: Int) {
        println("CC: channel=$channel, cc=$controller, value=$value")
    }

    init {
        setEGLContextClientVersion(2)
        renderer = KeyboardRenderer()
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }
}
