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
import kotlin.math.max
import kotlin.math.min

/**
 * 2D hanging illusion for the single-layer sprite:
 * the hood/head stays attached to the grab point while the lower body
 * swings independently underneath it. This is an interim rig until
 * dedicated separated body-part artwork is added.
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
    private var bodyAngle = 0f
    private var legAngle = 0f
    private var swingVelocity = 0f
    private var lastMotionX = 0f
    private var lastFrameNanos = 0L
    private var settleAnimator: ValueAnimator? = null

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

    private val physics = object : Runnable {
        override fun run() {
            if (!dragging && (abs(bodyAngle) > 0.25f || abs(swingVelocity) > 0.08f)) {
                val dt = 0.016f
                // Damped pendulum: gravity pulls the body down; damping removes excess swing.
                val acceleration = (-bodyAngle * 0.095f) - (swingVelocity * 0.16f)
                swingVelocity += acceleration * dt * 60f
                bodyAngle += swingVelocity * dt * 60f
                legAngle += ((bodyAngle * 0.42f) - legAngle) * 0.12f
                invalidate()
                handler.postDelayed(this, 16L)
            } else if (!dragging) {
                bodyAngle = 0f
                legAngle = 0f
                swingVelocity = 0f
                invalidate()
            }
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
        if (frames === next.first && frameDelay == next.second && !dragging) return
        dragging = false
        frames = next.first
        frameDelay = next.second
        framePosition = 0
        handler.removeCallbacks(animator)
        handler.postDelayed(animator, frameDelay)
        handler.removeCallbacks(physics)
        handler.post(physics)
        invalidate()
    }

    fun setBeingDragged(value: Boolean) {
        dragging = value
        settleAnimator?.cancel()
        if (value) {
            frames = heldFrames
            framePosition = 0
            handler.removeCallbacks(animator)
            handler.removeCallbacks(physics)
            lastFrameNanos = 0L
        } else {
            frames = idleFrames
            framePosition = 0
            frameDelay = 760L
            handler.removeCallbacks(animator)
            handler.postDelayed(animator, frameDelay)
            handler.removeCallbacks(physics)
            handler.post(physics)
        }
        invalidate()
    }

    /** Feed finger velocity in px/frame; the body trails behind the hood grip. */
    fun setDragMotion(horizontalDelta: Float, verticalDelta: Float) {
        if (!dragging) return
        val impulse = (-horizontalDelta * 0.11f) + (verticalDelta * 0.025f)
        swingVelocity = (swingVelocity + impulse).coerceIn(-7f, 7f)
        bodyAngle = (bodyAngle + impulse * 0.55f).coerceIn(-28f, 28f)
        legAngle = (bodyAngle * 0.48f).coerceIn(-18f, 18f)
        invalidate()
    }

    private fun drawFrame(canvas: Canvas, frame: Int) {
        val fw = sprite.width / 4
        val fh = sprite.height / 4
        val col = frame % 4
        val row = frame / 4
        source.set(col * fw, row * fh, (col + 1) * fw, (row + 1) * fh)

        val scale = min(width.toFloat() / fw, height.toFloat() / fh)
        val dw = (fw * scale).toInt()
        val dh = (fh * scale).toInt()
        val left = (width - dw) / 2
        val top = (height - dh) / 2
        destination.set(left, top, left + dw, top + dh)

        if (!dragging) {
            canvas.drawBitmap(sprite, source, destination, paint)
            return
        }

        val gripX = width * 0.58f
        val gripY = height * 0.29f

        // Rotate the lower silhouette around the hood neckline.
        canvas.save()
        canvas.rotate(bodyAngle, gripX, gripY)
        canvas.drawBitmap(sprite, source, destination, paint)
        canvas.restore()

        // Keep the head and hood visually attached to the finger.
        canvas.save()
        canvas.clipRect(0f, 0f, width.toFloat(), height * 0.47f)
        canvas.drawBitmap(sprite, source, destination, paint)
        canvas.restore()

        // Add a delayed leg follow-through for a dangling, less rigid pose.
        canvas.save()
        canvas.clipRect(0f, height * 0.70f, width.toFloat(), height.toFloat())
        canvas.rotate(legAngle, width * 0.51f, height * 0.73f)
        canvas.drawBitmap(sprite, source, destination, paint)
        canvas.restore()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawFrame(canvas, frames[framePosition % frames.size])
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(animator)
        handler.removeCallbacks(physics)
        settleAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.removeCallbacks(animator)
        if (!dragging) handler.postDelayed(animator, frameDelay)
    }
}
