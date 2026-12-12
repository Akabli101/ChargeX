package com.akabli.chargex

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.provider.Settings
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.BatteryManager
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("chargex", MODE_PRIVATE) }
    private val names = listOf("Dancing Potato", "Happy Frog", "Angry Battery", "Sleepy Cat", "Neon Core", "Neon Reactor", "Energy Flow")
    private lateinit var customList: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.rgb(7, 11, 25))
            isFillViewport = true
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(28))
        }

        val brandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val bolt = TextView(this).apply {
            text = "⚡"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(24, 116, 220), 18)
            layoutParams = LinearLayout.LayoutParams(dp(54), dp(54))
        }
        val brandText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, 0, 0)
            addView(TextView(this@MainActivity).apply {
                text = "ChargeX"
                textSize = 29f
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                setTextColor(Color.WHITE)
            })
            addView(TextView(this@MainActivity).apply {
                text = "MAKE EVERY CHARGE AN EVENT"
                textSize = 10f
                letterSpacing = 0.12f
                setTextColor(Color.rgb(116, 165, 210))
            })
        }
        brandRow.addView(bolt)
        brandRow.addView(brandText)
        root.addView(brandRow)
        root.addView(space(22))

        val statusCard = card()
        statusCard.orientation = LinearLayout.HORIZONTAL
        statusCard.gravity = Gravity.CENTER_VERTICAL
        val statusDot = TextView(this).apply {
            text = "●"
            textSize = 15f
            setTextColor(Color.rgb(61, 226, 165))
        }
        val statusText = TextView(this).apply {
            text = "READY  •  OFFLINE MODE"
            textSize = 12f
            letterSpacing = 0.08f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(205, 222, 245))
            setPadding(dp(10), 0, 0, 0)
        }
        statusCard.addView(statusDot)
        statusCard.addView(statusText)
        root.addView(statusCard)
        root.addView(space(18))

        root.addView(sectionTitle("AUTOMATIC CHARGING", "Let ChargeX react when power is connected or disconnected"))
        val chargingCard = card()
        val automatic = Switch(this).apply {
            text = "Enable automatic charging detection"
            textSize = 15f
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("automatic_detection", false)
            setPadding(0, dp(4), 0, dp(4))
            setOnCheckedChangeListener { _, enabled ->
                prefs.edit().putBoolean("automatic_detection", enabled).apply()
                if (enabled) {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
                    } else {
                        triggerIfAlreadyCharging()
                        Toast.makeText(this@MainActivity, "Automatic charging detection enabled", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this@MainActivity, "Automatic charging detection disabled", Toast.LENGTH_SHORT).show()
                }
            }
        }
        chargingCard.addView(automatic)
        chargingCard.addView(TextView(this).apply {
            text = "ChargeX listens for Android's power-connected and power-disconnected events. No location, microphone, or contacts permission is needed."
            textSize = 12f
            setTextColor(Color.rgb(137, 158, 190))
            setPadding(0, dp(4), 0, dp(10))
        })
        chargingCard.addView(Button(this).apply {
            text = "ALLOW FULL-SCREEN CHARGING ALERTS"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= 34) {
                    val allowed = getSystemService(android.app.NotificationManager::class.java).canUseFullScreenIntent()
                    if (allowed) {
                        Toast.makeText(this@MainActivity, "Full-screen alerts are already allowed", Toast.LENGTH_SHORT).show()
                    } else {
                        try {
                            startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).setData(Uri.parse("package:$packageName")))
                        } catch (_: Exception) {
                            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.parse("package:$packageName")))
                        }
                    }
                } else {
                    Toast.makeText(this@MainActivity, "Full-screen alert access is managed by notification settings on this Android version", Toast.LENGTH_LONG).show()
                    openNotificationSettings()
                }
            }
        })
        chargingCard.addView(Button(this).apply {
            text = "OPEN NOTIFICATION SETTINGS"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setOnClickListener { openNotificationSettings() }
        })
        chargingCard.addView(Button(this).apply {
            text = "OPEN APP / BATTERY SETTINGS"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.parse("package:$packageName")))
            }
        })
        root.addView(chargingCard)
        root.addView(space(18))

        root.addView(sectionTitle("PLAY MODE", "Choose how ChargeX picks your animation"))
        val modeCard = card()
        val mode = Spinner(this).apply {
            adapter = darkSpinnerAdapter(listOf("Favorite animation", "Random animation"))
            setSelection(if (prefs.getString("mode", "Favorite") == "Random") 1 else 0)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: AdapterView<*>?) {}
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    prefs.edit().putString("mode", if (position == 1) "Random" else "Favorite").apply()
                }
            }
        }
        modeCard.addView(mode)
        root.addView(modeCard)
        root.addView(space(18))

        root.addView(sectionTitle("YOUR FAVORITE", "Your go-to character when Favorite mode is active"))
        val favoriteCard = card()
        var favoriteSpinnerReady = false
        val favorite = Spinner(this).apply {
            adapter = darkSpinnerAdapter(names)
            setSelection(names.indexOf(prefs.getString("favorite", names[0])).coerceAtLeast(0))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: AdapterView<*>?) {}
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    if (!favoriteSpinnerReady) { favoriteSpinnerReady = true; return }
                    prefs.edit().putString("favorite", names[position]).apply()
                }
            }
        }
        favoriteCard.addView(favorite)
        root.addView(favoriteCard)
        root.addView(space(18))

        root.addView(sectionTitle("MY ANIMATIONS", "Add your own GIFs and short MP4 videos"))
        val customCard = card()
        customCard.addView(Button(this).apply {
            text = "＋  ADD FROM PHONE"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(24, 116, 220))
            setOnClickListener {
                val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/gif", "video/mp4"))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                }
                startActivityForResult(pick, 210)
            }
        })
        customList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        customCard.addView(customList)
        root.addView(customCard)
        refreshCustomList()
        root.addView(space(18))

        root.addView(sectionTitle("SOUND EFFECTS", "Add a little chaos to every charging session"))
        val soundCard = card()
        val sound = Switch(this).apply {
            text = "Enable sound effects"
            textSize = 15f
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("sound", true)
            setPadding(0, dp(4), 0, dp(4))
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("sound", checked).apply() }
        }
        soundCard.addView(sound)
        root.addView(soundCard)
        root.addView(space(24))

        val preview = Button(this).apply {
            text = "▶   PREVIEW CHARGING SCREEN"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(22, 111, 231), Color.rgb(34, 190, 235))
            ).apply { cornerRadius = dp(18).toFloat() }
            setPadding(dp(16), dp(17), dp(16), dp(17))
            setOnClickListener {
                startActivity(Intent(this@MainActivity, ChargingActivity::class.java).putExtra("preview", true))
            }
        }
        root.addView(preview, LinearLayout.LayoutParams(-1, dp(58)))
        root.addView(space(12))

        val info = TextView(this).apply {
            text = "Automatic detection runs in the background when enabled. Android 13+ needs notification access; Android 14+ also needs full-screen alert access above. If detection is delayed on your Infinix, open App / Battery Settings and allow background activity or unrestricted battery use."
            textSize = 12f
            setLineSpacing(dp(3).toFloat(), 1f)
            setTextColor(Color.rgb(137, 158, 190))
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        root.addView(info)
        scroll.addView(root)
        setContentView(scroll)
    }


    @Deprecated("Legacy file picker callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 210 || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val mime = contentResolver.getType(uri) ?: ""
        if (mime != "image/gif" && mime != "video/mp4") {
            Toast.makeText(this, "Choose a GIF or MP4 video.", Toast.LENGTH_LONG).show()
            return
        }
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val items = prefs.getStringSet("custom_animations", emptySet())?.toMutableSet() ?: mutableSetOf()
            items.add(uri.toString())
            prefs.edit().putStringSet("custom_animations", items).putString("favorite", "custom:$uri").putString("mode", "Favorite").apply()
            refreshCustomList()
            Toast.makeText(this, "Animation added!", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Couldn't save this file. Try another.", Toast.LENGTH_LONG).show()
        }
    }

    private fun refreshCustomList() {
        if (!::customList.isInitialized) return
        customList.removeAllViews()
        val items = prefs.getStringSet("custom_animations", emptySet())?.toList().orEmpty()
        if (items.isEmpty()) {
            customList.addView(TextView(this).apply {
                text = "No custom animations yet."
                setTextColor(Color.LTGRAY)
                setPadding(0, dp(10), 0, dp(4))
            })
            return
        }
        items.forEach { value ->
            val uri = Uri.parse(value)
            val label = uri.lastPathSegment?.substringAfterLast("/")?.takeLast(25) ?: "My animation"
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            row.addView(Button(this).apply {
                text = "▶  $label"
                isAllCaps = false
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener {
                    prefs.edit().putString("favorite", "custom:$value").putString("mode", "Favorite").apply()
                    Toast.makeText(this@MainActivity, "Selected for Favorite mode", Toast.LENGTH_SHORT).show()
                }
            }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(Button(this).apply {
                text = "✕"
                setTextColor(Color.rgb(255, 120, 120))
                setOnClickListener {
                    val updated = prefs.getStringSet("custom_animations", emptySet())?.toMutableSet() ?: mutableSetOf()
                    updated.remove(value)
                    prefs.edit().putStringSet("custom_animations", updated).apply()
                    if (prefs.getString("favorite", "") == "custom:$value") prefs.edit().putString("favorite", names[0]).apply()
                    try { contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
                    refreshCustomList()
                }
            })
            customList.addView(row)
        }
    }


    private fun darkSpinnerAdapter(items: List<String>): ArrayAdapter<String> {
        return object : ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, items) {
            init { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

            override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                return (convertView as? TextView ?: TextView(this@MainActivity)).apply {
                    text = items[position]
                    textSize = 16f
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(10), dp(10), dp(10), dp(10))
                    setBackgroundColor(Color.rgb(17, 26, 47))
                }
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                return (convertView as? TextView ?: TextView(this@MainActivity)).apply {
                    text = items[position]
                    textSize = 16f
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(16), dp(14), dp(16), dp(14))
                    setBackgroundColor(Color.rgb(17, 26, 47))
                }
            }
        }
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(13), dp(16), dp(13))
        background = rounded(Color.rgb(17, 26, 47), 18)
    }

    private fun sectionTitle(title: String, subtitle: String): View {
        val block = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        block.addView(TextView(this).apply {
            text = title
            textSize = 12f
            letterSpacing = 0.12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(83, 190, 255))
        })
        block.addView(TextView(this).apply {
            text = subtitle
            textSize = 12f
            setTextColor(Color.rgb(132, 151, 180))
            setPadding(0, dp(4), 0, dp(9))
        })
        return block
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun openNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= 26) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.parse("package:$packageName"))
        }
        startActivity(intent)
    }

    private fun triggerIfAlreadyCharging() {
        val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val plugged = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val alreadyCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL || plugged != 0
        if (alreadyCharging) {
            ChargingReceiver().onReceive(this, Intent(Intent.ACTION_POWER_CONNECTED))
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED &&
            prefs.getBoolean("automatic_detection", false)
        ) {
            triggerIfAlreadyCharging()
        }
    }
}