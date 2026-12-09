package com.akabli.chargex

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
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

class ChargingActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var percent: TextView
    private lateinit var art: ChargeArt
    private var toneGenerator: ToneGenerator? = null

    private val update = object : Runnable {
        override fun run() {
            val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
            percent.text = "$level%"
            handler.postDelayed(this, 2000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(5, 9, 25))
            setPadding(24, 24, 24, 24)
        }

        val prefs = getSharedPreferences("chargex", MODE_PRIVATE)
        if (prefs.getBoolean("sound", true)) {
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        }

        val chosen = if (prefs.getString("mode", "Favorite") == "Random") {
            listOf("Dancing Potato", "Happy Frog", "Angry Battery", "Sleepy Cat", "Neon Core", "Neon Reactor").random()
        } else {
            prefs.getString("favorite", "Dancing Potato")!!
        }

        art = ChargeArt(this, chosen)
        root.addView(art, LinearLayout.LayoutParams(-1, 0, 1f))

        percent = TextView(this).apply {
            text = "--%"
            textSize = 54f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        root.addView(percent)

        root.addView(TextView(this).apply {
            text = "⚡ CHARGING"
            textSize = 18f
            setTextColor(Color.rgb(73, 205, 255))
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 28)
        })

        root.setOnClickListener { finish() }
        setContentView(root)

        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
        update.run()
    }

    override fun onDestroy() {
        handler.removeCallbacks(update)
        toneGenerator?.release()
        toneGenerator = null
        super.onDestroy()
    }
}

class ChargeArt(context: Context, private val character: String) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var phase = 0f
    private val tick = object : Runnable {
        override fun run() {
            phase += 0.12f
            invalidate()
            postDelayed(this, 40)
        }
    }

    init {
        post(tick)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val bob = kotlin.math.sin(phase.toDouble()).toFloat() * 18f

        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 34f
        paint.color = Color.WHITE
        canvas.drawText(character, cx, cy - 130f, paint)

        when (character) {
            "Dancing Potato" -> {
                paint.textSize = 150f
                canvas.drawText("🥔", cx, cy + bob, paint)
            }
            "Happy Frog" -> {
                paint.textSize = 150f
                canvas.drawText("🐸", cx, cy + bob, paint)
            }
            "Angry Battery" -> {
                paint.textSize = 150f
                canvas.drawText("🔋", cx, cy + bob, paint)
            }
            "Sleepy Cat" -> {
                paint.textSize = 150f
                canvas.drawText("😺", cx, cy + bob, paint)
            }
            "Neon Reactor" -> {
                val reactorY = cy + bob
                val pulse = 1f + (kotlin.math.sin(phase * 2.0).toFloat() * 0.07f)
                val rotation = phase * 35f

                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 5f
                paint.color = Color.argb(90, 0, 217, 255)
                canvas.drawCircle(cx, reactorY, 126f * pulse, paint)
                paint.color = Color.rgb(0, 217, 255)
                paint.strokeWidth = 3f
                canvas.save()
                canvas.rotate(rotation, cx, reactorY)
                canvas.drawCircle(cx, reactorY, 108f, paint)
                canvas.drawLine(cx - 145f, reactorY, cx - 112f, reactorY, paint)
                canvas.drawLine(cx + 112f, reactorY, cx + 145f, reactorY, paint)
                canvas.drawLine(cx, reactorY - 145f, cx, reactorY - 112f, paint)
                canvas.drawLine(cx, reactorY + 112f, cx, reactorY + 145f, paint)
                canvas.restore()

                paint.style = Paint.Style.FILL
                for (i in 0 until 8) {
                    val angle = phase * 1.4f + i * (Math.PI.toFloat() / 4f)
                    val radius = if (i % 2 == 0) 132f else 91f
                    val px = cx + kotlin.math.cos(angle) * radius
                    val py = reactorY + kotlin.math.sin(angle) * radius
                    paint.color = if (i % 2 == 0) Color.rgb(0, 217, 255) else Color.rgb(125, 92, 255)
                    canvas.drawCircle(px, py, if (i % 2 == 0) 7f else 5f, paint)
                }

                paint.color = Color.rgb(19, 48, 91)
                canvas.drawCircle(cx, reactorY, 69f * pulse, paint)
                paint.color = Color.rgb(0, 217, 255)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f
                canvas.drawCircle(cx, reactorY, 68f * pulse, paint)
                paint.style = Paint.Style.FILL
                paint.textSize = 76f
                canvas.drawText("⚡", cx, reactorY + 27f, paint)
            }
            else -> {
                paint.color = Color.rgb(40, 210, 255)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 10f
                canvas.drawCircle(cx, cy + bob, 95f, paint)
                paint.style = Paint.Style.FILL
                paint.textSize = 90f
                canvas.drawText("⚡", cx, cy + bob + 30f, paint)
            }
        }

        paint.color = Color.rgb(55, 190, 255)
        paint.textSize = 20f
        canvas.drawText("TAP TO CLOSE", cx, height - 40f, paint)
    }
}
