package com.example.quranlock

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
package com.example.quranlock

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(48, 96, 48, 48)

        val b1 = Button(this)
        b1.text = "1) Mic permission din"
        b1.setOnClickListener {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        }

        val b2 = Button(this)
        b2.text = "2) Accessibility chalu korun"
        b2.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        val b3 = Button(this)
        b3.text = "3) Battery restriction bondho korun"
        b3.setOnClickListener {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }

        layout.addView(b1)
        layout.addView(b2)
        layout.addView(b3)
        setContentView(layout)
    }
}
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
