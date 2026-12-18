package com.example.quranlock

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val t = TextView(this)
        t.text = "Quran Lock chalu ache"
        t.textSize = 22f
        t.setPadding(48, 96, 48, 48)
        setContentView(t)
    }
}
