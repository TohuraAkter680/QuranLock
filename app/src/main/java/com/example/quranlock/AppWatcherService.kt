package com.example.quranlock

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.view.accessibility.AccessibilityEvent
import java.util.Calendar

object LockState {
    @Volatile var unlocked = false
    @Volatile var lastLeftTime = 0L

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

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return

        // nijer app, status bar, keyboard ignore
        if (pkg == packageName || pkg == "com.android.systemui" ||
            pkg.contains("inputmethod") || pkg.contains("keyboard")) return

        val now = System.currentTimeMillis()

        if (pkg in targets) {
            // call cholle lock dekhabe na
            if (inCall()) {
                LockState.lastLeftTime = 0
                return
            }
            if (LockState.unlocked) {
                val left = LockState.lastLeftTime
                if (left != 0L && now - left > graceMs) {
                    LockState.unlocked = false      // 1 min er beshi bairey chhilo
                } else {
                    LockState.lastLeftTime = 0
                    return                          // ekhono unlocked
                }
            }
            LockState.lastLeftTime = 0

            if (!LockState.qulDone(this)) {
                showScreen(LockActivity::class.java)     // tin qul
            } else {
                showScreen(DhikrActivity::class.java)    // 10 bar astagfirullah
            }
        } else {
            // target app theke ber hoyechhe, shomoy mone rakho
            if (LockState.unlocked && LockState.lastLeftTime == 0L) {
                LockState.lastLeftTime = now
            }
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
