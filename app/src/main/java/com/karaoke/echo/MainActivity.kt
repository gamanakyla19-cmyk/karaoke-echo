package com.karaoke.echo

import android.app.Activity
import android.os.Bundle
import android.widget.*
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.AudioFormat
import kotlin.concurrent.thread

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
if (android.os.Build.VERSION.SDK_INT >= 23) {
    requestPermissions(
        arrayOf(android.Manifest.permission.RECORD_AUDIO),
        100
    )
}

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(30, 40, 30, 40)

        val title = TextView(this)
        title.text = "🎤 Karaoke Echo"
        title.textSize = 28f
        layout.addView(title)

        val label = TextView(this)
        label.text = "Adjust Echo"
        layout.addView(label)

        val slider = SeekBar(this)
        slider.max = 100
        slider.progress = 50
        layout.addView(slider)

        val status = TextView(this)
        status.text = "Ready"
        layout.addView(status)

        val button = Button(this)
        button.text = "Start Microphone"
        layout.addView(button)

        button.setOnClickListener {
            status.text = "Microphone feature setup in progress"
        }

        setContentView(layout)
    }
}