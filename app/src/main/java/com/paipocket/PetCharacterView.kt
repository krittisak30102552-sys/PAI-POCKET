package com.paipocket

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.View
import kotlin.math.abs

/**
 * Sprite renderer with a hoodie-back grip point.
 * When lifted, the grip stays near the finger while the body hangs and swings below it.
 */
class PetCharacterView(context: Context) : View(context) {
    private val sprite: Bitmap = context.assets.open("pai_sprite_sheet_small.png").use {
        BitmapFactory.decodeStream(it)
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val source = Rect()
    private val destination = Rect()
    private val handler = Handler(Looper.getMainLooper())

    private val idleFrames = intArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 2)
    private val walkFrames = intArrayOf(4, 5, 6, 7)
    private val runFrames = intArrayOf(8, 9, 10, 11)
    private val sitFrames = intArrayOf(12)
    private val sleepFrames = intArrayOf(13)
    private val happyFrames = intArrayOf(14, 15)
    private val heldFrames = intArrayOf(0)

    private var frames = idleFrames
    private var framePosition = 0
    private var frameDelay = 760L
    private var dragging = false
    private var dragTilt = 0f
    private var tiltAnimator: ValueAnimator? = null

    private val animator = object : Runnable {
        override fun run() {
            if (!isAttachedToWindow) return
            if (frames.size > 1) {
                framePosition = (framePosition + 1) % frames.size
                invalidate()
            }
            handler.postDelayed(this, frameDelay)
        }
    }

    init {
        setLayerType(View.LAYER_TYPE_HARDWARE, null)
        handler.postDelayed(animator, frameDelay)
    }

    fun setAnimation(name: String) {
        val next = when (name) {
            "walk" -> walkFrames to 190L
            "run" -> runFrames to 130L
            "sit" -> sitFrames to 900L
            "sleep" -> sleepFrames to 1100L
            "happy" -> happyFrames to 360L
            else -> idleFrames to 760L
        }
        if (frames === next.first && frameDelay == next.second) return
        dragging = false
        frames = next.first
        frameDelay = next.second
        framePosition = 0
        handler.removeCallbacks(animator)
        handler.postDelayed(animator, frameDelay)
        invalidate()
    }

    fun setBeingDragged(value: Boolean) {
        dragging = value
        tiltAnimator?.cancel()
        if (value) {
            frames = heldFrames
            framePosition = 0
            handler.removeCallbacks(animator)
        } else {
            frames = idleFrames
            framePosition = 0
            frameDelay = 760L
            handler.removeCallbacks(animator)
            handler.postDelayed(animator, frameDelay)
            animateTiltToRest()
        }
        invalidate()
    }

    fun setDragTilt(degrees: Float) {
        if (!dragging) return
        tiltAnimator?.cancel()
        dragTilt = degrees.coerceIn(-18f, 18f)
        invalidate()
    }

    private fun animateTiltToRest() {
        val start = dragTilt
        if (abs(start) < 0.5f) {
            dragTilt = 0f
            invalidate()
            return
        }
        tiltAnimator = ValueAnimator.ofFloat(start, 0f).apply {
            duration = 360L
            addUpdateListener {
                dragTilt = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val frame = frames[framePosition % frames.size]
        val frameWidth = sprite.width / 4
        val frameHeight = sprite.height / 4
        val column = frame % 4
        val row = frame / 4

        source.set(
            column * frameWidth,
            row * frameHeight,
            (column + 1) * frameWidth,
            (row + 1) * frameHeight
        )

        val scale = minOf(width.toFloat() / frameWidth, height.toFloat() / frameHeight)
        val drawWidth = (frameWidth * scale).toInt()
        val drawHeight = (frameHeight * scale).toInt()
        val left = (width - drawWidth) / 2
        val top = (height - drawHeight) / 2
        destination.set(left, top, left + drawWidth, top + drawHeight)

        // Grip point is at the rear neckline of the hoodie; the rest of the body hangs below.
        val hoodGripX = width * 0.58f
        val hoodGripY = height * 0.29f
        canvas.save()
        canvas.rotate(dragTilt, hoodGripX, hoodGripY)
        if (dragging) {
            // A tiny downward body-settle makes the lifted pose feel suspended from the hood.
            canvas.translate(0f, height * 0.012f)
        }
        canvas.drawBitmap(sprite, source, destination, paint)
        canvas.restore()
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(animator)
        tiltAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.removeCallbacks(animator)
        if (!dragging) handler.postDelayed(animator, frameDelay)
    }
}
