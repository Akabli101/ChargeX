package com.akabli.chargex

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("chargex", MODE_PRIVATE) }
    private val builtIns = listOf("Dancing Potato", "Happy Frog", "Angry Battery", "Sleepy Cat", "Neon Core")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermission()
    }

    override fun onResume() {
        super.onResume()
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
            text = "⚡"; textSize = 27f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); background = rounded(Color.rgb(24, 116, 220), 18)
            layoutParams = LinearLayout.LayoutParams(dp(54), dp(54))
        }
        val brandText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, 0, 0)
            addView(TextView(this@MainActivity).apply {
                text = "ChargeX"; textSize = 29f
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                setTextColor(Color.WHITE)
            })
            addView(TextView(this@MainActivity).apply {
                text = "MAKE EVERY CHARGE AN EVENT"; textSize = 10f
                letterSpacing = 0.12f; setTextColor(Color.rgb(116, 165, 210))
            })
        }
        brandRow.addView(bolt); brandRow.addView(brandText)
        root.addView(brandRow); root.addView(space(22))

        val statusCard = card().apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            addView(TextView(this@MainActivity).apply {
                text = "●"; textSize = 15f; setTextColor(Color.rgb(61, 226, 165))
            })
            addView(TextView(this@MainActivity).apply {
                text = "READY  •  OFFLINE MODE"; textSize = 12f
                letterSpacing = 0.08f; typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(205, 222, 245)); setPadding(dp(10), 0, 0, 0)
            })
        }
        root.addView(statusCard); root.addView(space(18))

        root.addView(sectionTitle("PLAY MODE", "Choose how ChargeX picks your animation"))
        val modeCard = card()
        val mode = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("Favorite animation", "Random animation"))
            setSelection(if (prefs.getString("mode", "Favorite") == "Random") 1 else 0)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: AdapterView<*>?) {}
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    prefs.edit().putString("mode", if (position == 1) "Random" else "Favorite").apply()
                }
            }
        }
        modeCard.addView(mode); root.addView(modeCard); root.addView(space(18))

        root.addView(sectionTitle("YOUR FAVORITE", "Built-in and imported animations can be your favorite"))
        val customItems = CustomAnimationStore.all(this)
        val values = builtIns + customItems.map { "custom:" + it.id }
        val labels = builtIns + customItems.map { it.name + "  ·  MY ANIMATION" }
        val favoriteCard = card()
        val favorite = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, labels)
            val saved = prefs.getString("favorite", builtIns[0])
            setSelection(values.indexOf(saved).coerceAtLeast(0))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: AdapterView<*>?) {}
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    if (position in values.indices) prefs.edit().putString("favorite", values[position]).apply()
                }
            }
        }
        favoriteCard.addView(favorite); root.addView(favoriteCard); root.addView(space(18))

        root.addView(sectionTitle("MY ANIMATIONS", "Import GIFs, animated WebP files, and MP4 clips"))
        val libraryCard = card()
        libraryCard.addView(TextView(this).apply {
            text = customItems.size.toString() + " imported animation" + if (customItems.size == 1) "" else "s"
            textSize = 13f; setTextColor(Color.rgb(190, 211, 238))
            setPadding(0, 0, 0, dp(10))
        })
        libraryCard.addView(Button(this).apply {
            text = "＋   OPEN MY ANIMATIONS"
            isAllCaps = false; setTextColor(Color.WHITE)
            background = rounded(Color.rgb(24, 116, 220), 14)
            setOnClickListener { startActivity(Intent(this@MainActivity, MyAnimationsActivity::class.java)) }
        }, LinearLayout.LayoutParams(-1, dp(48)))
        root.addView(libraryCard); root.addView(space(18))

        root.addView(sectionTitle("SOUND EFFECTS", "Add a little chaos to every charging session"))
        val soundCard = card()
        soundCard.addView(Switch(this).apply {
            text = "Enable sound effects"; textSize = 15f; setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("sound", true)
            setPadding(0, dp(4), 0, dp(4))
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("sound", checked).apply() }
        })
        root.addView(soundCard); root.addView(space(24))

        val preview = Button(this).apply {
            text = "▶   PREVIEW CHARGING SCREEN"; textSize = 13f
            typeface = Typeface.DEFAULT_BOLD; isAllCaps = false; setTextColor(Color.WHITE)
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(22, 111, 231), Color.rgb(34, 190, 235)))
                .apply { cornerRadius = dp(18).toFloat() }
            setPadding(dp(16), dp(17), dp(16), dp(17))
            setOnClickListener {
                startActivity(Intent(this@MainActivity, ChargingActivity::class.java).putExtra("preview", true))
            }
        }
        root.addView(preview, LinearLayout.LayoutParams(-1, dp(58)))
        root.addView(space(12))
        root.addView(TextView(this).apply {
            text = "When your charger connects, ChargeX posts a notification. Tap it to open your animation. Automatic full-screen launch is being tested separately."
            textSize = 12f; setLineSpacing(dp(3).toFloat(), 1f)
            setTextColor(Color.rgb(137, 158, 190)); gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
        })
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(13), dp(16), dp(13))
        background = rounded(Color.rgb(17, 26, 47), 18)
    }

    private fun sectionTitle(title: String, subtitle: String): View {
        val block = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        block.addView(TextView(this).apply {
            text = title; textSize = 12f; letterSpacing = 0.12f
            typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.rgb(83, 190, 255))
        })
        block.addView(TextView(this).apply {
            text = subtitle; textSize = 12f; setTextColor(Color.rgb(132, 151, 180))
            setPadding(0, dp(4), 0, dp(9))
        })
        return block
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
    }
}
