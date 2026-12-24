
package com.jarvis.assistant

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.pm.PackageManager
import android.Manifest
import android.net.Uri
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.speech.tts.TextToSpeech
import android.widget.*
import android.graphics.Color
import android.view.Gravity
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private var recognizer: SpeechRecognizer? = null
    private lateinit var status: TextView
    private lateinit var answer: TextView
    private lateinit var mic: Button

    private var languageCode = "bn-IN"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER
        layout.setPadding(25, 35, 25, 35)
        layout.setBackgroundColor(Color.rgb(5, 15, 30))

        val heading = TextView(this)
        heading.text = "J.A.R.V.I.S"
        heading.textSize = 35f
        heading.setTextColor(Color.CYAN)
        heading.gravity = Gravity.CENTER

        status = TextView(this)
        status.textSize = 16f
        status.setTextColor(Color.WHITE)
        status.gravity = Gravity.CENTER
        status.text = "JARVIS Ready"

        answer = TextView(this)
        answer.textSize = 19f
        answer.setTextColor(Color.WHITE)
        answer.gravity = Gravity.CENTER
        answer.text = "Hello! I am JARVIS."
        answer.setPadding(10, 35, 10, 35)

        mic = Button(this)
        mic.text = "🎙 TALK TO JARVIS"
        mic.setOnClickListener { startListening() }

        val stop = Button(this)
        stop.text = "STOP"
        stop.setOnClickListener {
            recognizer?.cancel()
            tts.stop()
            status.text = "Stopped"
        }

        layout.addView(heading)
        layout.addView(status)
        layout.addView(answer)
        layout.addView(mic)
        layout.addView(stop)

        setContentView(layout)
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            tts.language = Locale("bn", "IN")
            speak("নমস্কার! আমি জার্ভিস।")
        }
    }

    private fun speak(message: String) {
        answer.text = message
        tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "JARVIS")
    }

    private fun internetAvailable(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE)
                as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network)
                ?: return false

        return capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET
        ) && capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_VALIDATED
        )
    }

    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO), 101
            )
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            speak("ভয়েস সার্ভিস পাওয়া যাচ্ছে না।")
            return
        }

        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)

        recognizer?.setRecognitionListener(object : RecognitionListener {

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
                status.text = "Try Again"
                speak("আবার বলো, আমি শুনতে পাইনি।")
            }

            override fun onResults(results: Bundle?) {
                val words = results?.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION
                )
                val command = words?.firstOrNull() ?: ""
                answer.text = "You: $command"
                handleCommand(command)
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageCode
        )
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)

        recognizer?.startListening(intent)
    }

    private fun openApp(packageName: String, name: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) {
            startActivity(launch)
            speak("$name খুলছি")
        } else {
            speak("$name পাওয়া যায়নি")
        }
    }

    private fun handleCommand(original: String) {
        val cmd = original.lowercase(Locale.ROOT).trim()
        status.text = "JARVIS Active"

        when {
            cmd.contains("whatsapp") ||
            cmd.contains("হোয়াটসঅ্যাপ") ||
            cmd.contains("হোয়াটসঅ্যাপ") ||
            cmd.contains("व्हाट्सएप") ->
                openApp("com.whatsapp", "WhatsApp")

            cmd.contains("youtube") ||
            cmd.contains("ইউটিউব") ||
            cmd.contains("यूट्यूब") ->
                openApp("com.google.android.youtube", "YouTube")

            cmd.contains("chrome") ||
            cmd.contains("ক্রোম") ->
                openApp("com.android.chrome", "Chrome")

            cmd.contains("camera") ||
            cmd.contains("ক্যামেরা") ->
                startActivity(Intent("android.media.action.IMAGE_CAPTURE"))

            cmd.contains("settings") ||
            cmd.contains("সেটিংস") ->
                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))

            cmd.contains("time") ||
            cmd.contains("সময়") ||
            cmd.contains("সময়") ||
            cmd.contains("কয়টা") ||
            cmd.contains("কয়টা") ||
            cmd.contains("बजे") ||
            cmd.contains("समय") -> {
                val time = SimpleDateFormat(
                    "hh:mm a", Locale.getDefault()
                ).format(Date())
                speak("এখন সময় $time")
            }

            cmd.contains("internet") ||
            cmd.contains("ইন্টারনেট") ||
            cmd.contains("नेट") -> {
                if (internetAvailable()) {
                    speak("ইন্টারনেট চালু আছে।")
                } else {
                    speak("আমি কিছু দেখতে পারছি না। ইন্টারনেটটা একটু অন করে দাও না।")
                }
            }

            cmd.contains("hello") ||
            cmd.contains("হ্যালো") ||
            cmd.contains("नमस्ते") ->
                speak("হ্যালো! আমি JARVIS। কী সাহায্য করতে পারি?")

            cmd.contains("stop") ||
            cmd.contains("বন্ধ") -> {
                tts.stop()
                status.text = "Stopped"
            }

            else -> {
                if (!internetAvailable()) {
                    speak("আমি কিছু দেখতে পারছি না। ইন্টারনেটটা একটু অন করে দাও না।")
                } else {
                    speak("ইন্টারনেট চালু আছে, কিন্তু AI Brain এখনো সংযুক্ত করা হয়নি।")
                }
            }
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts.stop()
        tts.shutdown()
        super.onDestroy()
    }
}
