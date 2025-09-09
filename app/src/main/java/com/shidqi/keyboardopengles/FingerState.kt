package com.shidqi.keyboardopengles

data class FingerState(
    val pointerId: Int,
    val note: Int,
    val startX: Float,
    val startY: Float,
    var currentX: Float,
    var currentY: Float,
    val midiChannel: Int
)

val activeFingers = mutableMapOf<Int, FingerState>()
var nextMidiChannel = 2 // MIDI channel 1 = global, start from 2
