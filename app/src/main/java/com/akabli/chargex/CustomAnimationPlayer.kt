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
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.VideoView
import java.io.File

object CustomAnimationPlayer {
    fun create(context: Context, item: CustomAnimation): View {
        val file = CustomAnimationStore.file(context, item)
        if (item.isVideo) {
            return VideoView(context).apply {
                setVideoPath(file.absolutePath)
                setOnPreparedListener { player -> player.isLooping = true; start() }
            }
        }
        if (Build.VERSION.SDK_INT >= 28) {
            return ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                val source = ImageDecoder.createSource(file)
                val drawable = ImageDecoder.decodeDrawable(source)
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
        val elapsed = (android.os.SystemClock.uptimeMillis() - startTime) % duration
        gif.setTime(elapsed.toInt())
        val scale = minOf(width.toFloat() / gif.width(), height.toFloat() / gif.height())
        val left = (width - gif.width() * scale) / 2f
        val top = (height - gif.height() * scale) / 2f
        canvas.save()
        canvas.translate(left, top)
        canvas.scale(scale, scale)
        gif.draw(canvas, 0f, 0f, paint)
        canvas.restore()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(frame)
        super.onDetachedFromWindow()
    }
}
