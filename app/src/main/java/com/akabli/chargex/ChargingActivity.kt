package com.akabli.chargex

import android.app.Activity
import android.content.Context
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.random.Random

class ChargingActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var percent: TextView
    private var art: ChargeArt? = null
    private var customPlayer: View? = null
    private val update = object : Runnable {
        override fun run() {
            val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
            percent.text = "$"+"level%"
            handler.postDelayed(this, 2000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(5, 9, 25))
            setPadding(24, 24, 24, 24)
        }
        val prefs = getSharedPreferences("chargex", MODE_PRIVATE)
        val builtIns = listOf("Dancing Potato", "Happy Frog", "Angry Battery", "Sleepy Cat", "Neon Core")
        val customItems = CustomAnimationStore.all(this)
        val options = builtIns + customItems.map { "custom:" + it.id }
        val selected = if (prefs.getString("mode", "Favorite") == "Random") {
            options.random()
        } else {
            prefs.getString("favorite", builtIns[0]) ?: builtIns[0]
        }
        val custom = if (selected.startsWith("custom:")) {
            customItems.firstOrNull { it.id == selected.removePrefix("custom:") }
        } else null

        if (custom != null) {
            customPlayer = CustomAnimationPlayer.create(this, custom)
            root.addView(customPlayer, LinearLayout.LayoutParams(-1, 0, 1f))
        } else {
            val character = if (selected in builtIns) selected else builtIns[0]
            art = ChargeArt(this, character)
            root.addView(art, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        percent = TextView(this).apply {
            text = "--%"; textSize = 54f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
        }
        root.addView(percent)
        root.addView(TextView(this).apply {
            text = "⚡ CHARGING"; textSize = 18f
            setTextColor(Color.rgb(73, 205, 255)); gravity = Gravity.CENTER
            setPadding(0, 8, 0, 28)
        })
        root.setOnClickListener { finish() }
        setContentView(root)
        update.run()
    }

    override fun onDestroy() {
        handler.removeCallbacks(update)
        CustomAnimationPlayer.stop(customPlayer)
        customPlayer = null
        super.onDestroy()
    }
}

class ChargeArt(context: Context, private val character: String) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var phase = 0f
    private val tick = object : Runnable {
        override fun run() { phase += 0.12f; invalidate(); postDelayed(this, 40) }
    }
    init { post(tick) }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f; val cy = height / 2f
        val bob = kotlin.math.sin(phase.toDouble()).toFloat() * 18f
        paint.textAlign = Paint.Align.CENTER; paint.textSize = 34f; paint.color = Color.WHITE
        canvas.drawText(character, cx, cy - 130f, paint)
        when (character) {
            "Dancing Potato" -> { paint.textSize = 150f; canvas.drawText("🥔", cx, cy + bob, paint) }
            "Happy Frog" -> { paint.textSize = 150f; canvas.drawText("🐸", cx, cy + bob, paint) }
            "Angry Battery" -> { paint.textSize = 150f; canvas.drawText("🔋", cx, cy + bob, paint) }
            "Sleepy Cat" -> { paint.textSize = 150f; canvas.drawText("😺", cx, cy + bob, paint) }
            else -> {
                paint.color = Color.rgb(40, 210, 255); paint.style = Paint.Style.STROKE; paint.strokeWidth = 10f
                canvas.drawCircle(cx, cy + bob, 95f, paint); paint.style = Paint.Style.FILL
                paint.textSize = 90f; canvas.drawText("⚡", cx, cy + bob + 30f, paint)
            }
        }
        paint.color = Color.rgb(55, 190, 255); paint.textSize = 20f
        canvas.drawText("TAP TO CLOSE", cx, height - 40f, paint)
    }
}
