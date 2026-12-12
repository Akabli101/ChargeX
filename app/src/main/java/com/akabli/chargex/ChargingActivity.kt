package com.akabli.chargex

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.VideoView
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
    private var art: ChargeArt? = null
    private var customPlayer: View? = null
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

        val builtIns = listOf("Dancing Potato", "Happy Frog", "Angry Battery", "Sleepy Cat", "Neon Core", "Neon Reactor", "Energy Flow")
        val customItems = CustomAnimationStore.all(this)
        val options = builtIns + customItems.map { "custom:" + it.id }
        val chosen = if (prefs.getString("mode", "Favorite") == "Random") {
            options.random()
        } else {
            prefs.getString("favorite", builtIns[0]) ?: builtIns[0]
        }
        val selectedCustom = if (chosen.startsWith("custom:")) {
            customItems.firstOrNull { it.id == chosen.removePrefix("custom:") }
        } else null

        if (selectedCustom != null) {
            customPlayer = CustomAnimationPlayer.create(this, selectedCustom)
            root.addView(customPlayer, LinearLayout.LayoutParams(-1, 0, 1f))
        } else {
            val character = if (chosen in builtIns) chosen else builtIns[0]
            art = ChargeArt(this, character)
            root.addView(art, LinearLayout.LayoutParams(-1, 0, 1f))
        }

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
            setPadding(0, 8, 0, 8)
        })
        root.addView(TextView(this).apply {
            text = "TAP TO CLOSE"
            textSize = 11f
            setTextColor(Color.rgb(116, 165, 210))
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 18)
            setOnClickListener { finish() }
        })
        customPlayer?.setOnClickListener { finish() }

        root.setOnClickListener { finish() }
        setContentView(root)

        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
        update.run()
    }

    override fun onDestroy() {
        handler.removeCallbacks(update)
        CustomAnimationPlayer.stop(customPlayer)
        customPlayer = null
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

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        super.onDetachedFromWindow()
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
            "Energy Flow" -> {
                // Streams of tiny neon particles rise from the bottom like energy
                // being pulled into the phone. Positions are deterministic so the
                // animation stays smooth without allocating particle objects.
                val colors = intArrayOf(
                    Color.rgb(0, 225, 255),
                    Color.rgb(64, 150, 255),
                    Color.rgb(170, 85, 255),
                    Color.rgb(90, 255, 210)
                )
                val travel = height.toFloat() + 100f
                for (i in 0 until 34) {
                    val lane = i % 9
                    val baseX = width * (0.12f + lane * 0.095f)
                    val drift = kotlin.math.sin(phase * 0.7f + i * 1.71f) * (8f + (i % 4) * 3f)
                    val speed = 0.55f + (i % 5) * 0.13f
                    val offset = (i * 0.137f) % 1f
                    val progress = ((phase * speed * 0.055f + offset) % 1f)
                    val y = height - progress * travel
                    val x = baseX + drift
                    val color = colors[i % colors.size]
                    val radius = 2.5f + (i % 3) * 1.2f

                    // Soft glow behind each energy orb.
                    paint.style = Paint.Style.FILL
                    paint.color = Color.argb(38, Color.red(color), Color.green(color), Color.blue(color))
                    canvas.drawCircle(x, y, radius * 3.8f, paint)
                    paint.color = color
                    canvas.drawCircle(x, y, radius, paint)

                    // A short luminous trail, alternating between streaks and bars.
                    paint.color = Color.argb(105, Color.red(color), Color.green(color), Color.blue(color))
                    paint.strokeWidth = if (i % 3 == 0) 3.5f else 1.8f
                    if (i % 3 == 0) {
                        canvas.drawLine(x, y + 8f, x, y + 25f + (i % 4) * 5f, paint)
                    } else {
                        canvas.drawLine(x - 5f, y + 7f, x + 5f, y + 7f, paint)
                    }
                }

                // A subtle upward energy column in the center.
                val centerX = cx
                paint.color = Color.argb(24, 0, 205, 255)
                paint.strokeWidth = width * 0.22f
                canvas.drawLine(centerX, height * 0.88f, centerX, height * 0.18f, paint)
                paint.color = Color.argb(90, 0, 210, 255)
                paint.strokeWidth = 2f
                val pulseY = height - ((phase * 34f) % (height.toFloat() + 80f))
                canvas.drawLine(centerX, pulseY, centerX, pulseY - 42f, paint)

                // Bright charging point at the bottom of the stream.
                paint.color = Color.argb(45, 0, 220, 255)
                canvas.drawCircle(cx, height * 0.88f, 42f + kotlin.math.sin(phase * 2f) * 5f, paint)
                paint.color = Color.rgb(0, 220, 255)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.5f
                canvas.drawCircle(cx, height * 0.88f, 25f + kotlin.math.sin(phase * 2f) * 3f, paint)
                paint.style = Paint.Style.FILL
                paint.textSize = 30f
                canvas.drawText("⚡", cx, height * 0.88f + 11f, paint)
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


class GifAnimationView(context: Context, private val uri: Uri) : View(context) {
    private val movie: Movie? = try {
        context.contentResolver.openInputStream(uri)?.use { Movie.decodeStream(it) }
    } catch (_: Exception) { null }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val frame = object : Runnable {
        override fun run() {
            invalidate()
            postDelayed(this, 33)
        }
    }

    init { post(frame) }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val gif = movie
        if (gif == null || gif.width() <= 0 || gif.height() <= 0) {
            paint.color = Color.WHITE
            paint.textSize = 18f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("Unable to open this GIF", width / 2f, height / 2f, paint)
            return
        }
        val scale = minOf(width.toFloat() / gif.width(), height.toFloat() / gif.height())
        val left = (width - gif.width() * scale) / 2f
        val top = (height - gif.height() * scale) / 2f
        canvas.save()
        canvas.translate(left, top)
        canvas.scale(scale, scale)
        val duration = gif.duration().takeIf { it > 0 } ?: 1000
        gif.setTime((android.os.SystemClock.uptimeMillis() % duration).toInt())
        gif.draw(canvas, 0f, 0f, paint)
        canvas.restore()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(frame)
        super.onDetachedFromWindow()
    }
}
