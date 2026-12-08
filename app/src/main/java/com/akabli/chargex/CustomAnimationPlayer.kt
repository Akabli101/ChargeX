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
                setOnPreparedListener { player ->\n                    val enabled = context.getSharedPreferences("chargex", Context.MODE_PRIVATE).getBoolean("sound", true)\n                    val volume = if (enabled) 1f else 0f\n                    player.setVolume(volume, volume)\n                    player.isLooping = true\n                    start()\n                }
            }
        }
        if (Build.VERSION.SDK_INT >= 28) {
            return ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(file))
                setImageDrawable(drawable)
                if (drawable is AnimatedImageDrawable) drawable.start()
            }
        }
        if (item.mimeType == "image/gif") return GifMovieView(context, file)
        return ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageBitmap(BitmapFactory.decodeFile(file.absolutePath))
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
        val gif = movie ?: return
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
