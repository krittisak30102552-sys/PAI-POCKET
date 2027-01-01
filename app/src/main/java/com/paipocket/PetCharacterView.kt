package com.paipocket

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.View

/**
 * Sprite-sheet character renderer.
 * Sheet layout: 4 columns x 4 rows, each frame 128x138.
 */
class PetCharacterView(context: Context) : View(context) {
    private val sprite: Bitmap = context.assets.open("pai_sprite_sheet_small.png").use {
        BitmapFactory.decodeStream(it)
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val source = Rect()
    private val destination = Rect()
    private val handler = Handler(Looper.getMainLooper())

    private val idleFrames = intArrayOf(0, 1, 0, 2, 0, 3)
    private val walkFrames = intArrayOf(4, 5, 6, 7)
    private val runFrames = intArrayOf(8, 9, 10, 11)
    private val sitFrames = intArrayOf(12)
    private val sleepFrames = intArrayOf(13)
    private val happyFrames = intArrayOf(14, 15)

    private var frames = idleFrames
    private var framePosition = 0
    private var frameDelay = 420L

    private val animator = object : Runnable {
        override fun run() {
            if (!isAttachedToWindow) return
            framePosition = (framePosition + 1) % frames.size
            invalidate()
            handler.postDelayed(this, frameDelay)
        }
    }

    init {
        setLayerType(View.LAYER_TYPE_HARDWARE, null)
        handler.postDelayed(animator, frameDelay)
    }

    fun setAnimation(name: String) {
        val next = when (name) {
            "walk" -> walkFrames to 170L
            "run" -> runFrames to 115L
            "sit" -> sitFrames to 700L
            "sleep" -> sleepFrames to 900L
            "happy" -> happyFrames to 260L
            else -> idleFrames to 420L
        }
        if (frames === next.first && frameDelay == next.second) return
        frames = next.first
        frameDelay = next.second
        framePosition = 0
        handler.removeCallbacks(animator)
        handler.postDelayed(animator, frameDelay)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val frame = frames[framePosition % frames.size]
        val column = frame % 4
        val row = frame / 4
        val frameWidth = sprite.width / 4
        val frameHeight = sprite.height / 4

        source.set(
            column * frameWidth,
            row * frameHeight,
            (column + 1) * frameWidth,
            (row + 1) * frameHeight
        )

        // Preserve the character proportions and leave a little breathing room.
        val scale = minOf(width.toFloat() / frameWidth, height.toFloat() / frameHeight)
        val drawWidth = (frameWidth * scale).toInt()
        val drawHeight = (frameHeight * scale).toInt()
        val left = (width - drawWidth) / 2
        val top = (height - drawHeight) / 2
        destination.set(left, top, left + drawWidth, top + drawHeight)
        canvas.drawBitmap(sprite, source, destination, paint)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(animator)
        super.onDetachedFromWindow()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.removeCallbacks(animator)
        handler.postDelayed(animator, frameDelay)
    }
}
