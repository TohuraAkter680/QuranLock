package com.example.quranlock

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class LockActivity : Activity() {

    // ===== SETTING =====
    // Ekta line er shobdo gulor koto % mile gele tick porbe (0.2 = 20%)
    private val matchRatio = 0.2f
    // Duto shobdo koto kachakachi hole "mile geche" dhora hobe (0 theke 1)
    private val wordSimilarity = 0.6f
    // ===================

    private val surahs = listOf(
        "সূরা ইখলাস" to listOf(
            "قُلْ هُوَ اللَّهُ أَحَدٌ",
            "اللَّهُ الصَّمَدُ",
            "لَمْ يَلِدْ وَلَمْ يُولَدْ",
            "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ"
        ),
        "সূরা ফালাক" to listOf(
            "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ",
            "مِن شَرِّ مَا خَلَقَ",
            "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ",
            "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ",
            "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ"
        ),
        "সূরা নাস" to listOf(
            "قُلْ أَعُوذُ بِرَبِّ النَّاسِ",
            "مَلِكِ النَّاسِ",
            "إِلَٰهِ النَّاسِ",
            "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ",
            "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ",
            "مِنَ الْجِنَّةِ وَالنَّاسِ"
        )
    )

    // Common shobdo, ja prai shob line e ashe, oigulo gona hobe na
    private val stopWords = setOf("قل", "من", "ومن", "في", "ما", "شر", "اذا")

    private val allLines: List<String> = surahs.flatMap { it.second }
    private val refWords: List<List<String>> = allLines.map { line ->
        val all = normalize(line).split(" ").filter { it.isNotEmpty() }
        val key = all.filter { it !in stopWords }
        if (key.isEmpty()) all else key
    }
    private val ticked = BooleanArray(allLines.size)
    private val lineViews = ArrayList<TextView>()

    private lateinit var tvStatus: TextView
    private var recognizer: SpeechRecognizer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var committed = ""
    private var done = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setBackgroundColor(Color.parseColor("#0F2A1D"))
        box.setPadding(40, 80, 40, 60)

        val title = TextView(this)
        title.text = "তিন কুল পড়ুন"
        title.textSize = 28f
        title.setTextColor(Color.WHITE)
        box.addView(title)

        tvStatus = TextView(this)
        tvStatus.text = "শুনছি..."
        tvStatus.textSize = 15f
        tvStatus.setTextColor(Color.parseColor("#A5D6A7"))
        tvStatus.setPadding(0, 16, 0, 16)
        box.addView(tvStatus)

        for ((name, lines) in surahs) {
            val h = TextView(this)
            h.text = name
            h.textSize = 20f
            h.setTextColor(Color.parseColor("#FFD54F"))
            h.setPadding(0, 32, 0, 8)
            box.addView(h)
            for (line in lines) {
                val tv = TextView(this)
                tv.textSize = 22f
                tv.setTextColor(Color.WHITE)
                tv.setPadding(0, 8, 0, 8)
                box.addView(tv)
                lineViews.add(tv)
            }
        }
        refreshViews()

        scroll.addView(box)
        setContentView(scroll)
    }

    override fun onStart() {
        super.onStart()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            tvStatus.text = "আগে Quran Lock app খুলে Mic permission দিন"
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            tvStatus.text = "Speech recognition নেই (Google app লাগবে)"
            return
        }
        startListening()
    }

    override fun onStop() {
        super.onStop()
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        recognizer = null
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

    private fun startListening() {
        if (done) return
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(listener)
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        recognizer?.startListening(i)
    }

    private val listener = object : RecognitionListener {
        override fun onPartialResults(partialResults: Bundle?) {
            val t = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull() ?: return
            check(committed + " " + t)
        }

        override fun onResults(results: Bundle?) {
            val t = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull() ?: ""
            committed = limitWords(committed + " " + t, 250)
            check(committed)
            handler.postDelayed({ startListening() }, 200)
        }

        override fun onError(error: Int) {
            if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                tvStatus.text = "Mic permission nei"
                return
            }
            handler.postDelayed({ startListening() }, 500)
        }

        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun check(spokenRaw: String) {
        if (done) return
        val spoken = normalize(spokenRaw).split(" ").filter { it.isNotEmpty() }
        val used = BooleanArray(spoken.size)

        for (idx in refWords.indices) {
            val words = refWords[idx]
            var matched = 0
            for (w in words) {
                var best = -1
                var bestSim = 0f
                for (j in spoken.indices) {
                    if (used[j]) continue
                    val s = similarity(w, spoken[j])
                    if (s >= wordSimilarity && s > bestSim) {
                        best = j
                        bestSim = s
                    }
                }
                if (best >= 0) {
                    used[best] = true
                    matched++
                }
            }
            if (words.isNotEmpty() && matched.toFloat() / words.size >= matchRatio) {
                ticked[idx] = true     // ekbar tick porle thakbe
            }
        }

        refreshViews()
        val count = ticked.count { it }
        tvStatus.text = "Mile geche: $count/${ticked.size}\nShunechi: " +
                spokenRaw.takeLast(60)

        if (count == ticked.size) {
            done = true
            LockState.markQulDone(this)
            LockState.unlocked = true
            LockState.lastLeftTime = 0
            finish()
        }
    }

    private fun refreshViews() {
        for (i in lineViews.indices) {
            lineViews[i].text = (if (ticked[i]) "✅  " else "⬜  ") + allLines[i]
        }
    }

    private fun limitWords(s: String, max: Int): String {
        val w = s.trim().split(" ").filter { it.isNotEmpty() }
        return if (w.size <= max) w.joinToString(" ") else w.takeLast(max).joinToString(" ")
    }

    // harakat soriye, alif/ya/ta marbuta ek rokom kore dei
    private fun normalize(s: String): String {
        return s.replace(Regex("[\\u064B-\\u0652\\u0670\\u0640\\u06D6-\\u06ED]"), "")
            .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا')
            .replace('ى', 'ي').replace('ئ', 'ي').replace('ؤ', 'و')
            .replace('ة', 'ه')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun similarity(a: String, b: String): Float {
        if (a.isEmpty() || b.isEmpty()) return 0f
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
            }
        }
        return 1f - d[a.length][b.length].toFloat() / maxOf(a.length, b.length)
    }
}
