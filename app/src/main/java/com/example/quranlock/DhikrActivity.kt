package com.example.quranlock

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.media.AudioAttributes
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class DhikrActivity : Activity(), TextToSpeech.OnInitListener {

    private val total = 10
    private var count = 0
    private var errors = 0
    private var done = false
    private var tts: TextToSpeech? = null
    private var spokenText = "أستغفر الله"
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var tvCount: TextView
    private lateinit var tvInfo: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.gravity = Gravity.CENTER
        box.setBackgroundColor(Color.parseColor("#0F2A1D"))
        box.setPadding(40, 40, 40, 40)

        val tvText = TextView(this)
        tvText.text = "أَسْتَغْفِرُ اللَّهَ"
        tvText.textSize = 40f
        tvText.setTextColor(Color.WHITE)
        tvText.gravity = Gravity.CENTER
        box.addView(tvText)

        tvCount = TextView(this)
        tvCount.text = "0 / $total"
        tvCount.textSize = 48f
        tvCount.setTextColor(Color.parseColor("#FFD54F"))
        tvCount.gravity = Gravity.CENTER
        tvCount.setPadding(0, 48, 0, 24)
        box.addView(tvCount)

        tvInfo = TextView(this)
        tvInfo.text = "শুনুন..."
        tvInfo.textSize = 15f
        tvInfo.setTextColor(Color.parseColor("#A5D6A7"))
        tvInfo.gravity = Gravity.CENTER
        box.addView(tvInfo)

        setContentView(box)
    }

    override fun onStart() {
        super.onStart()
        if (tts == null) {
            count = 0
            errors = 0
            tvCount.text = "0 / $total"
            tts = TextToSpeech(this, this)
        }
    }

    override fun onInit(status: Int) {
        val t = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            tvInfo.text = "Text-to-Speech chalu hoyni (Google Text-to-speech app lagbe)"
            return
        }
        t.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        val r = t.setLanguage(Locale("ar"))
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            t.setLanguage(Locale.US)
            spokenText = "Astaghfirullah"
            tvInfo.text = "Arabic voice nei, English e bolche"
        }
        t.setSpeechRate(0.85f)

        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}

            override fun onDone(utteranceId: String?) {
                runOnUiThread {
                    count++
                    tvCount.text = "$count / $total"
                    if (count >= total) {
                        finishOk()
                    } else {
                        handler.postDelayed({ speakOnce() }, 400)
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                runOnUiThread {
                    errors++
                    if (errors <= 3) {
                        handler.postDelayed({ speakOnce() }, 800)
                    } else {
                        tvInfo.text = "Voice bajchhe na. Media volume ba Text-to-speech check korun"
                    }
                }
            }
        })

        speakOnce()
    }

    private fun speakOnce() {
        if (done) return
        tts?.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null, "dhikr$count")
    }

    private fun finishOk() {
        done = true
        LockState.unlocked = true
        LockState.lastLeftTime = 0
        finish()
    }

    override fun onStop() {
        super.onStop()
        handler.removeCallbacksAndMessages(null)
        tts?.stop()
        tts?.shutdown()
        tts = null
        if (!done) goHome()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        goHome()
    }

    private fun goHome() {
        val i = Intent(Intent.ACTION_MAIN)
        i.addCategory(Intent.CATEGORY_HOME)
        i.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(i)
        finish()
    }
}
