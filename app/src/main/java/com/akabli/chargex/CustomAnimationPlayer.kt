package com.akabli.chargex

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.ImageDecoder
import android.os.Build
import android.view.View
import android.widget.ImageView
import android.widget.VideoView
import java.io.File

object CustomAnimationPlayer {
    fun create(context: Context, item: CustomAnimation): View {
        val file = CustomAnimationStore.file(context, item)
        if (item.isVideo) {
            return VideoView(context).apply {
                setVideoPath(file.absolutePath)
                setOnPreparedListener { player ->
                    val enabled = context.getSharedPreferences("chargex", Context.MODE_PRIVATE).getBoolean("sound", true)
                    val volume = if (enabled) 1f else 0f
                    player.setVolume(volume, volume)
                    player.isLooping = true
                    start()
                }
            }
        }
        return try {
            if (Build.VERSION.SDK_INT >= 28) {
                ImageView(context).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(file))
                    setImageDrawable(drawable)
                    if (drawable is AnimatedImageDrawable) drawable.start()
                }
            } else if (item.mimeType == "image/gif") {
                GifMovieView(context, file)
            } else {
                ImageView(context).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    setImageBitmap(BitmapFactory.decodeFile(file.absolutePath))
                }
            }
        } catch (_: Exception) {
            android.widget.TextView(context).apply {
                text = "This animation could not be opened."
                setTextColor(Color.WHITE)
                gravity = android.view.Gravity.CENTER
            }
        }
    }

    fun stop(view: View?) {
        when (view) {
            is VideoView -> view.stopPlayback()
            is ImageView -> (view.drawable as? AnimatedImageDrawable)?.stop()
        }
    }
}

private class GifMovieView(context: Context, file: File) : View(context) {
    private val movie = Movie.decodeFile(file.absolutePath)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val startTime = android.os.SystemClock.uptimeMillis()
    private val frame = object : Runnable {
        override fun run() { invalidate(); postDelayed(this, 33) }
    }

    init { setBackgroundColor(Color.TRANSPARENT); post(frame) }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val gif = movie
        if (gif == null || gif.width() <= 0 || gif.height() <= 0) {
            paint.color = Color.WHITE
            paint.textSize = 16f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("Unable to open this GIF", width / 2f, height / 2f, paint)
            return
        }
        val duration = gif.duration().takeIf { it > 0 } ?: 1000
        gif.setTime(((android.os.SystemClock.uptimeMillis() - startTime) % duration).toInt())
        val scale = minOf(width.toFloat() / gif.width(), height.toFloat() / gif.height())
        canvas.save()
        canvas.translate((width - gif.width() * scale) / 2f, (height - gif.height() * scale) / 2f)
        canvas.scale(scale, scale)
        gif.draw(canvas, 0f, 0f, paint)
        canvas.restore()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(frame)
        super.onDetachedFromWindow()
    }
}
