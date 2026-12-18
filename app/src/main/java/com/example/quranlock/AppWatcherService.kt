package com.example.quranlock

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import java.util.Calendar

object LockState {
    // target app shesh kobe screen e dekha gechhe
    @Volatile var lastSeen = 0L

    // ager file gulor jonno rakha, ar kaje lage na
    @Volatile var lastLeftTime = 0L

    @Volatile
    var unlocked: Boolean = false
        set(value) {
            field = value
            if (value) lastSeen = System.currentTimeMillis()
        }

    private const val PREFS = "quranlock"
    private const val KEY_QUL_SLOT = "qulSlot"

    // 08:00 theke 21:59 = sokal slot (M)
    // 22:00 theke porer din 07:59 = rat slot (N)
    fun currentSlot(): String {
        val c = Calendar.getInstance()
        val h = c.get(Calendar.HOUR_OF_DAY)
        if (h < 8) c.add(Calendar.DAY_OF_YEAR, -1)
        val day = "${c.get(Calendar.YEAR)}-${c.get(Calendar.DAY_OF_YEAR)}"
        return if (h in 8..21) day + "M" else day + "N"
    }

    fun qulDone(ctx: Context): Boolean {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return p.getString(KEY_QUL_SLOT, "") == currentSlot()
    }

    fun markQulDone(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_QUL_SLOT, currentSlot()).apply()
    }
}

class AppWatcherService : AccessibilityService() {

    private val targets = setOf(
        "com.facebook.orca",          // Messenger
        "com.facebook.mlite",         // Messenger Lite
        "com.facebook.katana",        // Facebook
        "com.facebook.lite",          // Facebook Lite
        "com.instagram.android",      // Instagram
        "com.instagram.lite",         // Instagram Lite
        "com.google.android.youtube"  // YouTube
    )
    private val graceMs = 60_000L     // 1 minute

    private val handler = Handler(Looper.getMainLooper())
    private var lastShown = 0L
    private var pendingQul = false

    // protita second e dekhe kon app screen e ache
    private val tick = object : Runnable {
        override fun run() {
            try {
                if (LockState.unlocked && inCall()) {
                    LockState.lastSeen = System.currentTimeMillis()
                }
                syncQul()
                val root = rootInActiveWindow
                val pkg = root?.packageName?.toString()
                root?.recycle()
                evaluate(pkg)
            } catch (e: Exception) {
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        handler.removeCallbacks(tick)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        syncQul()
        evaluate(event.packageName?.toString())
    }

    // Tin Qul shesh hole mone rakho (ei slot er jonno)
    private fun syncQul() {
        if (LockState.unlocked && pendingQul) {
            LockState.markQulDone(this)
            pendingQul = false
        }
    }

    private fun evaluate(pkg: String?) {
        if (pkg == null) return
        if (pkg == packageName) return                      // nijer screen
        if (pkg.contains("inputmethod") || pkg.contains("keyboard")) return
        if (pkg !in targets) return

        val now = System.currentTimeMillis()

        // call cholle lock dekhabe na
        if (inCall()) {
            if (LockState.unlocked) LockState.lastSeen = now
            return
        }

        // screen off thakle kichu korbo na
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isInteractive) return

        // 1 minute er beshi target app er baire chhilo
        if (LockState.unlocked && now - LockState.lastSeen > graceMs) {
            LockState.unlocked = false
        }

        if (LockState.unlocked) {
            LockState.lastSeen = now
            return
        }

        if (now - lastShown < 3000) return
        lastShown = now

        if (!LockState.qulDone(this)) {
            pendingQul = true
            showScreen(LockActivity::class.java)       // tin qul
        } else {
            pendingQul = false
            showScreen(DhikrActivity::class.java)      // 10 bar astagfirullah
        }
    }

    private fun inCall(): Boolean {
        val am = getSystemService(AUDIO_SERVICE) as AudioManager
        return am.mode == AudioManager.MODE_IN_COMMUNICATION ||
               am.mode == AudioManager.MODE_IN_CALL
    }

    private fun showScreen(cls: Class<*>) {
        val i = Intent(this, cls)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        startActivity(i)
    }

    override fun onInterrupt() {}
}
