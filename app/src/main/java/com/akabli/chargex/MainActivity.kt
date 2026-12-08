package com.akabli.chargex

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("chargex", MODE_PRIVATE) }
    private val names = listOf("Dancing Potato", "Happy Frog", "Angry Battery", "Sleepy Cat", "Neon Core")
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermission()
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(Color.rgb(8, 13, 30))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val title = TextView(this).apply {
            text = "ChargeX"; textSize = 32f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }
        content.addView(title)
        content.addView(label("Your charging screen, your style."))
        status = label("Ready • Offline mode")
        content.addView(status)
        content.addView(section("PLAY MODE"))
        val mode = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Favorite", "Random"))
            setSelection(if (prefs.getString("mode", "Favorite") == "Random") 1 else 0)
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                    prefs.edit().putString("mode", if (position == 1) "Random" else "Favorite").apply()
                }
            }
        }
        content.addView(mode)
        content.addView(section("CHOOSE YOUR FAVORITE"))
        val favorite = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, names)
            setSelection(names.indexOf(prefs.getString("favorite", names[0])).coerceAtLeast(0))
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                    prefs.edit().putString("favorite", names[position]).apply()
                }
            }
        }
        content.addView(favorite)
        content.addView(section("SOUND & PREVIEW"))
        val sound = Switch(this).apply {
            text = "Sound effects"; setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("sound", true)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("sound", checked).apply() }
        }
        content.addView(sound)
        content.addView(actionButton("Preview charging screen") {
            startActivity(Intent(this, ChargingActivity::class.java).putExtra("preview", true))
        })
        content.addView(actionButton("Allow lock-screen charging display") {
            if (Build.VERSION.SDK_INT >= 34) {
                val nm = getSystemService(NotificationManager::class.java)
                if (!nm.canUseFullScreenIntent()) startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).setData(android.net.Uri.parse("package:$packageName")))
                else status.text = "Full-screen access is enabled"
            } else status.text = "Full-screen access is managed by Android"
        })
        content.addView(label("ChargeX works offline. Android may require notification and full-screen access to show animations over the lock screen."))
        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
    }

    private fun label(textValue: String) = TextView(this).apply {
        text = textValue; textSize = 15f; setTextColor(Color.LTGRAY); setPadding(0, 10, 0, 10)
    }
    private fun section(value: String) = TextView(this).apply {
        text = value; textSize = 13f; typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.rgb(73, 205, 255)); setPadding(0, 24, 0, 8)
    }
    private fun actionButton(value: String, action: () -> Unit) = Button(this).apply {
        text = value; setOnClickListener { action() }
    }
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
    }
}
