package com.jarvis.assistant

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.content.Intent
import android.content.pm.PackageManager
import android.Manifest
import android.net.Uri
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.speech.tts.TextToSpeech
import android.widget.*
import android.graphics.Color
import android.view.Gravity
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private var recognizer: SpeechRecognizer? = null

    private lateinit var status: TextView
    private lateinit var answer: TextView
    private lateinit var mic: Button

    private val handler = Handler(Looper.getMainLooper())

    private var stage = "idle"
    private var phoneNumber = ""
    private var messageText = ""
    private var ready = false
    private var isListening = false

    private val prefs by lazy {
        getSharedPreferences("jarvis_settings", MODE_PRIVATE)
    }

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
        mic.setOnClickListener {
            if (ready) startListening()
        }

        val stop = Button(this)
        stop.text = "STOP"
        stop.setOnClickListener {
            stage = "idle"
            isListening = false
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
            val languageResult = tts.setLanguage(Locale("bn", "IN"))

            ready = languageResult != TextToSpeech.LANG_MISSING_DATA &&
                    languageResult != TextToSpeech.LANG_NOT_SUPPORTED

            if (ready) {
                speak("নমস্কার! আমি জার্ভিস। কী করতে হবে বলো।")
            } else {
                status.text = "Text to speech language unavailable"
            }
        }
    }

    private fun speak(text: String, listenAfter: Boolean = true) {
        answer.text = text
        status.text = "JARVIS Speaking"

        tts.setOnUtteranceProgressListener(
            object : android.speech.tts.UtteranceProgressListener() {

                override fun onStart(id: String?) {}

                override fun onDone(id: String?) {
                    if (listenAfter) {
                        handler.postDelayed({
                            if (!isFinishing && stage != "idle") {
                                startListening()
                            }
                        }, 500)
                    } else {
                        status.text = "JARVIS Ready"
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    status.text = "Speech error"
                }
            }
        )

        tts.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "JARVIS_${System.currentTimeMillis()}"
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
            speak("ভয়েস সার্ভিস পাওয়া যাচ্ছে না।", false)
            return
        }

        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)

        recognizer?.setRecognitionListener(object : RecognitionListener {

            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                status.text = "Listening..."
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                isListening = false
                status.text = "Processing..."
            }

            override fun onError(error: Int) {
                isListening = false
                status.text = "Try again"
                handler.postDelayed({
                    if (stage != "idle") {
                        speak("আবার বলো, আমি শুনছি।")
                    }
                }, 300)
            }

            override fun onResults(results: Bundle?) {
                isListening = false

                val words = results?.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION
                )

                val command = words?.firstOrNull()?.trim() ?: ""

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

        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE,
            "bn-IN"
        )

        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,
            "bn-IN"
        )

        intent.putExtra(
            RecognizerIntent.EXTRA_PARTIAL_RESULTS,
            false
        )

        recognizer?.startListening(intent)
    }

    private fun handleCommand(original: String) {

        val cmd = original.lowercase(Locale.ROOT).trim()

        when (stage) {

            "recipient" -> {
                val digits = cmd.filter { it.isDigit() }

                if (digits.length < 10) {
                    speak("দশ সংখ্যার ফোন নম্বরটা আবার বলো।")
                    return
                }

                phoneNumber = digits.takeLast(10)
                stage = "message"

                speak("ঠিক আছে। এবার কী মেসেজ পাঠাব?")
                return
            }

            "message" -> {
                messageText = original.trim()

                if (messageText.isBlank()) {
                    speak("মেসেজটা আবার বলো।")
                    return
                }

                stage = "confirm"

                speak(
                    "তুমি এই মেসেজটি পাঠাতে চাও: $messageText । " +
                    "পাঠাতে চাইলে বলো, হ্যাঁ পাঠাও।"
                )
                return
            }

            "confirm" -> {

                val yes =
                    cmd.contains("হ্যাঁ") ||
                    cmd.contains("পাঠাও") ||
                    cmd.contains("পাঠান") ||
                    cmd.contains("yes") ||
                    cmd.contains("send")

                val no =
                    cmd.contains("না") ||
                    cmd.contains("cancel") ||
                    cmd.contains("বাদ")

                if (no) {
                    stage = "idle"
                    speak("ঠিক আছে, মেসেজ পাঠানো বাতিল করলাম।")
                    return
                }

                if (!yes) {
                    speak("পাঠাতে হলে হ্যাঁ পাঠাও বলো, না হলে না বলো।")
                    return
                }

                sendWhatsAppMessage()
                return
            }
        }

        when {
            cmd.contains("whatsapp") ||
            cmd.contains("হোয়াটসঅ্যাপ") ||
            cmd.contains("হোয়াটসঅ্যাপ") ||
            cmd.contains("व्हाट्सएप") -> {

                stage = "recipient"
                speak("কাকে মেসেজ পাঠাবে? তার দশ সংখ্যার ফোন নম্বর বলো।")
            }

            cmd.contains("youtube") ||
            cmd.contains("ইউটিউব") -> {
                openApp("com.google.android.youtube", "YouTube")
            }

            cmd.contains("chrome") ||
            cmd.contains("ক্রোম") -> {
                openApp("com.android.chrome", "Chrome")
            }

            cmd.contains("camera") ||
            cmd.contains("ক্যামেরা") -> {
                startActivity(
                    Intent("android.media.action.IMAGE_CAPTURE")
                )
                speak("ক্যামেরা খুলছি।", false)
            }

            cmd.contains("settings") ||
            cmd.contains("সেটিংস") -> {
                startActivity(
                    Intent(android.provider.Settings.ACTION_SETTINGS)
                )
                speak("সেটিংস খুলছি।", false)
            }

            cmd.contains("hello") ||
            cmd.contains("হ্যালো") -> {
                stage = "idle"
                speak("হ্যালো! বলো, কী সাহায্য করতে পারি?")
            }

            cmd.contains("stop") ||
            cmd.contains("বন্ধ") -> {
                stage = "idle"
                tts.stop()
                status.text = "Stopped"
            }

            else -> {
                stage = "idle"
                speak(
                    "এই কমান্ডটি এখনো আমার মধ্যে যোগ করা হয়নি।",
                    false
                )
            }
        }
    }

    private fun sendWhatsAppMessage() {

        val fullNumber = "91$phoneNumber"

        // Arm the accessibility service only after spoken confirmation.
        prefs.edit()
            .putBoolean("send_armed", true)
            .apply()

        stage = "idle"

        val url = "https://wa.me/$fullNumber?text=${Uri.encode(messageText)}"

        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)

            speak(
                "WhatsApp খুলছি। মেসেজ পাঠানোর চেষ্টা করছি।",
                false
            )

        } catch (e: Exception) {
            prefs.edit()
                .putBoolean("send_armed", false)
                .apply()

            speak("WhatsApp খুলতে পারলাম না।")
        }
    }

    private fun openApp(packageName: String, name: String) {

        val launch = packageManager.getLaunchIntentForPackage(packageName)

        if (launch != null) {
            stage = "idle"
            startActivity(launch)
            speak("$name খুলছি।", false)
        } else {
            speak("$name পাওয়া যায়নি।")
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        tts.stop()
        tts.shutdown()
        super.onDestroy()
    }
}
