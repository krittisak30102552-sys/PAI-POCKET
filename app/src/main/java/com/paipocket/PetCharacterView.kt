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
import kotlin.math.abs
import kotlin.math.min

/**
 * Lightweight segmented 2D rig using overlapping crops from each sprite frame.
 * The hood/head stays at the grab point; torso and legs swing below it.
 */
class PetCharacterView(context: Context) : View(context) {
    private val sprite: Bitmap = context.assets.open("pai_sprite_sheet_small.png").use {
        BitmapFactory.decodeStream(it)
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val source = Rect()
    private val destination = Rect()
    private val handler = Handler(Looper.getMainLooper())

    // The 4x4 sheet is the artwork source. Frames are selected, never redrawn.
    private val idleFrames = intArrayOf(0, 1, 2, 3)
    private val walkFrames = intArrayOf(4, 5, 6, 7)
    // The sheet has no separate running cycle; use the walk cycle at a faster rate.
    private val runFrames = intArrayOf(4, 5, 6, 7)
    private val sitFrames = intArrayOf(12)
    private val sleepFrames = intArrayOf(13)
    private val happyFrames = intArrayOf(14, 15)
    private val heldFrames = intArrayOf(0)

    private var frames = idleFrames
    private var framePosition = 0
    private var frameDelay = 760L
    private var dragging = false
    private var torsoAngle = 0f
    private var legAngle = 0f
    private var angularVelocity = 0f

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
            if (dragging) return
            val acceleration = -torsoAngle * 0.10f - angularVelocity * 0.20f
            angularVelocity += acceleration
            torsoAngle += angularVelocity
            legAngle += (torsoAngle * 0.55f - legAngle) * 0.16f
            if (abs(torsoAngle) > 0.18f || abs(angularVelocity) > 0.12f) {
                invalidate()
                handler.postDelayed(this, 16L)
            } else {
                torsoAngle = 0f
                legAngle = 0f
                angularVelocity = 0f
                invalidate()
            }
        }
    }

    init {
        setLayerType(View.LAYER_TYPE_HARDWARE, null)
        handler.postDelayed(animator, frameDelay)
    }

    fun setAnimation(name: String) {
        if (dragging) return
        val next = when (name) {
            "walk" -> walkFrames to 190L
            "run" -> runFrames to 105L
            "sit" -> sitFrames to 900L
            "sleep" -> sleepFrames to 1100L
            "happy" -> happyFrames to 360L
            else -> idleFrames to 760L
        }
        if (frames === next.first && frameDelay == next.second) return
        frames = next.first
        frameDelay = next.second
        framePosition = 0
        handler.removeCallbacks(animator)
        handler.postDelayed(animator, frameDelay)
        invalidate()
    }

    fun setBeingDragged(value: Boolean) {
        dragging = value
        handler.removeCallbacks(physics)
        if (value) {
            frames = heldFrames
            framePosition = 0
            handler.removeCallbacks(animator)
            // Start with a slight relaxed hang rather than a rigid upright pose.
            torsoAngle = if (abs(torsoAngle) < 1f) 3f else torsoAngle
        } else {
            frames = idleFrames
            framePosition = 0
            frameDelay = 760L
            handler.removeCallbacks(animator)
            handler.postDelayed(animator, frameDelay)
            handler.post(physics)
        }
        invalidate()
    }

    /** Finger velocity adds swing to the body hanging below the hoodie grip. */
    fun setDragMotion(horizontalDelta: Float, verticalDelta: Float) {
        if (!dragging) return
        val impulse = (-horizontalDelta * 0.075f) + (verticalDelta * 0.018f)
        angularVelocity = (angularVelocity + impulse).coerceIn(-5.5f, 5.5f)
        torsoAngle = (torsoAngle + impulse * 0.65f).coerceIn(-24f, 24f)
        legAngle = (torsoAngle * 0.62f).coerceIn(-17f, 17f)
        invalidate()
    }

    private fun drawCrop(
        canvas: Canvas,
        frameLeft: Int,
        frameTop: Int,
        frameWidth: Int,
        frameHeight: Int,
        scale: Float,
        destLeft: Float,
        destTop: Float,
        cropTop: Int,
        cropBottom: Int
    ) {
        source.set(
            frameLeft,
            frameTop + cropTop,
            frameLeft + frameWidth,
            frameTop + cropBottom
        )
        destination.set(
            destLeft.toInt(),
            (destTop + cropTop * scale).toInt(),
            (destLeft + frameWidth * scale).toInt(),
            (destTop + cropBottom * scale).toInt()
        )
        canvas.drawBitmap(sprite, source, destination, paint)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val frame = frames[framePosition % frames.size]
        val fw = sprite.width / 4
        val fh = sprite.height / 4
        val frameLeft = (frame % 4) * fw
        val frameTop = (frame / 4) * fh
        val scale = min(width.toFloat() / fw, height.toFloat() / fh)
        val drawLeft = (width - fw * scale) / 2f
        val drawTop = (height - fh * scale) / 2f

        if (!dragging) {
            source.set(frameLeft, frameTop, frameLeft + fw, frameTop + fh)
            destination.set(
                drawLeft.toInt(), drawTop.toInt(),
                (drawLeft + fw * scale).toInt(), (drawTop + fh * scale).toInt()
            )
            canvas.drawBitmap(sprite, source, destination, paint)
            return
        }

        // Approximate cut lines with overlap to avoid visible gaps between body parts.
        val neckX = drawLeft + fw * scale * 0.58f
        val neckY = drawTop + fh * scale * 0.43f
        val hipX = drawLeft + fw * scale * 0.51f
        val hipY = drawTop + fh * scale * 0.76f

        // Legs: rotate around the hip with a little extra follow-through.
        canvas.save()
        canvas.rotate(torsoAngle + legAngle, hipX, hipY)
        drawCrop(canvas, frameLeft, frameTop, fw, fh, scale, drawLeft, drawTop, 88, fh)
        canvas.restore()

        // Torso and arms: hang from the rear neckline of the hoodie.
        canvas.save()
        canvas.rotate(torsoAngle, neckX, neckY)
        drawCrop(canvas, frameLeft, frameTop, fw, fh, scale, drawLeft, drawTop, 43, 101)
        canvas.restore()

        // Head and hood stay attached to the finger at the grab point.
        drawCrop(canvas, frameLeft, frameTop, fw, fh, scale, drawLeft, drawTop, 0, 49)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(animator)
        handler.removeCallbacks(physics)
        super.onDetachedFromWindow()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.removeCallbacks(animator)
        if (!dragging) handler.postDelayed(animator, frameDelay)
    }
}
