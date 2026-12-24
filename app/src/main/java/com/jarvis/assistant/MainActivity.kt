
package com.jarvis.assistant

import android.app.Activity
import android.os.Bundle
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.speech.tts.TextToSpeech
import android.widget.*
import android.graphics.Color
import android.view.Gravity
import android.net.Uri
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private var speechRecognizer: SpeechRecognizer? = null
    private lateinit var status: TextView
    private lateinit var answer: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER
        layout.setPadding(30, 40, 30, 40)
        layout.setBackgroundColor(Color.rgb(8, 18, 35))

        val heading = TextView(this)
        heading.text = "J.A.R.V.I.S"
        heading.textSize = 34f
        heading.setTextColor(Color.CYAN)
        heading.gravity = Gravity.CENTER

        status = TextView(this)
        status.text = "Your AI Assistant is Ready"
        status.textSize = 16f
        status.setTextColor(Color.WHITE)
        status.gravity = Gravity.CENTER

        answer = TextView(this)
        answer.text = "Hello! I am JARVIS."
        answer.textSize = 19f
        answer.setTextColor(Color.WHITE)
        answer.gravity = Gravity.CENTER
        answer.setPadding(10, 35, 10, 35)

        val micButton = Button(this)
        micButton.text = "🎙 TALK TO JARVIS"
        micButton.textSize = 18f

        micButton.setOnClickListener {
            startListening()
        }

        val stopButton = Button(this)
        stopButton.text = "STOP VOICE"
        stopButton.setOnClickListener {
            speechRecognizer?.cancel()
            tts.stop()
            status.text = "Stopped"
        }

        layout.addView(heading)
        layout.addView(status)
        layout.addView(answer)
        layout.addView(micButton)
        layout.addView(stopButton)

        setContentView(layout)
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            tts.language = Locale("bn", "IN")
        }
    }

    private fun speak(message: String) {
        answer.text = message
        tts.speak(
            message,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "JARVIS_REPLY"
        )
    }

    private fun startListening() {

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                101
            )
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            speak("Speech recognition is not available.")
            return
        }

        speechRecognizer?.destroy()

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)

        speechRecognizer?.setRecognitionListener(
            object : RecognitionListener {

                override fun onReadyForSpeech(params: Bundle?) {
                    status.text = "Listening..."
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {}

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    status.text = "Processing..."
                }

                override fun onError(error: Int) {
                    status.text = "Try again"
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION
                    )

                    val command = matches?.firstOrNull() ?: ""
                    answer.text = "You: $command"
                    handleCommand(command.lowercase())
                }

                override fun onPartialResults(partialResults: Bundle?) {}

                override fun onEvent(eventType: Int, params: Bundle?) {}
            }
        )

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-IN")
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)

        speechRecognizer?.startListening(intent)
    }

    private fun handleCommand(command: String) {

        status.text = "JARVIS Active"

        when {
            command.contains("hello") ||
            command.contains("হ্যালো") ||
            command.contains("नमस्ते") -> {
                speak("Hello! How can I help you?")
            }

            command.contains("time") ||
            command.contains("সময়") ||
            command.contains("समय") -> {
                val time = java.text.SimpleDateFormat(
                    "hh:mm a",
                    Locale.getDefault()
                ).format(java.util.Date())

                speak("এখন সময় $time")
            }

            command.contains("open whatsapp") ||
            command.contains("হোয়াটসঅ্যাপ") ||
            command.contains("व्हाट्सएप") -> {
                val launch = packageManager.getLaunchIntentForPackage(
                    "com.whatsapp"
                )

                if (launch != null) {
                    startActivity(launch)
                    speak("Opening WhatsApp")
                } else {
                    speak("WhatsApp is not installed")
                }
            }

            command.contains("call") ||
            command.contains("কল") -> {
                val number = command
                    .replace("call", "")
                    .replace("কল", "")
                    .trim()

                if (number.isNotEmpty()) {
                    val dial = Intent(
                        Intent.ACTION_DIAL,
                        Uri.parse("tel:$number")
                    )
                    startActivity(dial)
                    speak("Opening phone dialer")
                } else {
                    speak("Please say the phone number")
                }
            }

            command.contains("stop") ||
            command.contains("বন্ধ") -> {
                tts.stop()
                status.text = "Stopped"
            }

            else -> {
                speak("আমি কমান্ডটি বুঝতে পারিনি। আবার বলো।")
            }
        }
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        tts.stop()
        tts.shutdown()
        super.onDestroy()
    }
}
