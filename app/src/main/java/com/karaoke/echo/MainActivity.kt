
package com.karaoke.echo

import android.app.Activity
import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.AudioManager
import android.widget.*
import kotlin.concurrent.thread
import kotlin.math.roundToInt

class MainActivity : Activity() {

    private var recorder: AudioRecord? = null
    private var player: AudioTrack? = null
    @Volatile private var running = false
    @Volatile private var echoLevel = 0.45f

    private lateinit var status: TextView
    private lateinit var startButton: Button
    private lateinit var stopButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
        slider.progress = 45
        layout.addView(slider)

        slider.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    echoLevel = progress / 100f
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            }
        )

        status = TextView(this)
        status.text = "Ready"
        layout.addView(status)

        startButton = Button(this)
        startButton.text = "START MICROPHONE"
        layout.addView(startButton)

        stopButton = Button(this)
        stopButton.text = "STOP"
        stopButton.isEnabled = false
        layout.addView(stopButton)

        startButton.setOnClickListener {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
                startEcho()
            } else {
                requestPermissions(
                    arrayOf(Manifest.permission.RECORD_AUDIO), 100
                )
            }
        }

        stopButton.setOnClickListener {
            stopEcho()
        }

        setContentView(layout)
    }

    private fun startEcho() {
        if (running) return

        val sampleRate = 44100
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        if (minBuffer <= 0) {
            status.text = "Audio device unavailable"
            return
        }

        try {
            val bufferSize = minBuffer * 2

            recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )

            player = AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
                AudioTrack.MODE_STREAM
            )

            if (recorder?.state != AudioRecord.STATE_INITIALIZED ||
                player?.state != AudioTrack.STATE_INITIALIZED) {
                stopEcho()
                status.text = "Audio initialization failed"
                return
            }

            val delay = sampleRate / 4
            val delayBuffer = ShortArray(delay)
            var delayPosition = 0

            running = true
            recorder?.startRecording()
            player?.play()

            startButton.isEnabled = false
            stopButton.isEnabled = true
            status.text = "Microphone ON 🎤"

            thread {
                val input = ShortArray(512)
                val output = ShortArray(512)

                while (running) {
                    val count = recorder?.read(input, 0, input.size) ?: -1

                    if (count > 0) {
                        for (i in 0 until count) {
                            val original = input[i].toInt()
                            val delayed = delayBuffer[delayPosition].toInt()
                            val echo = echoLevel

                            val mixed = (
                                original + delayed * echo
                            ).roundToInt().coerceIn(-32768, 32767)

                            output[i] = mixed.toShort()

                            delayBuffer[delayPosition] = (
                                original + delayed * 0.35f
                            ).roundToInt().coerceIn(-32768, 32767).toShort()

                            delayPosition++
                            if (delayPosition >= delay) delayPosition = 0
                        }

                        player?.write(output, 0, count)
                    }
                }
            }

        } catch (e: Exception) {
            stopEcho()
            runOnUiThread {
                status.text = "Audio error: ${e.message}"
            }
        }
    }

    private fun stopEcho() {
        running = false

        try {
            recorder?.stop()
        } catch (_: Exception) {}

        try {
            player?.pause()
            player?.flush()
            player?.stop()
        } catch (_: Exception) {}

        recorder?.release()
        player?.release()

        recorder = null
        player = null

        if (::status.isInitialized) {
            status.text = "Stopped"
            startButton.isEnabled = true
            stopButton.isEnabled = false
        }
    }

    override fun onDestroy() {
        stopEcho()
        super.onDestroy()
    }
}
