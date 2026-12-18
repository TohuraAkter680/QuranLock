package com.example.quranlock

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.media.AudioManager
import android.view.accessibility.AccessibilityEvent

object LockState {
    @Volatile var unlocked = false
    @Volatile var lastLeftTime = 0L
}

class AppWatcherService : AccessibilityService() {

    private val targets = setOf(
        "com.facebook.orca",          // Messenger
        "com.facebook.katana",        // Facebook
        "com.instagram.android",      // Instagram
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
            showLock()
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

    private fun showLock() {
        val i = Intent(this, LockActivity::class.java)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        startActivity(i)
    }

    override fun onInterrupt() {}
}
