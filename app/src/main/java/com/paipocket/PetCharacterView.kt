package com.paipocket

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.View
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/**
 * Normal states use the existing sprite sheet. Held state is a 60-pose procedural
 * animation: the hood grip stays fixed while the hoodie, arms and legs lag behind.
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

    private var frames = idleFrames
    private var framePosition = 0
    private var frameDelay = 760L
    private var dragging = false
    private var torsoAngle = 0f
    private var angularVelocity = 0f
    private var heldFrame = 0

    private val animator = object : Runnable {
        override fun run() {
            if (!isAttachedToWindow) return
            if (dragging) {
                heldFrame = (heldFrame + 1) % 60
                invalidate()
                handler.postDelayed(this, 33L)
            } else {
                if (frames.size > 1) {
                    framePosition = (framePosition + 1) % frames.size
                    invalidate()
                }
                handler.postDelayed(this, frameDelay)
            }
        }
    }

    private val physics = object : Runnable {
        override fun run() {
            if (dragging) return
            val acceleration = -torsoAngle * 0.10f - angularVelocity * 0.20f
            angularVelocity += acceleration
            torsoAngle += angularVelocity
            if (abs(torsoAngle) > 0.18f || abs(angularVelocity) > 0.12f) {
                invalidate()
                handler.postDelayed(this, 16L)
            } else {
                torsoAngle = 0f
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
            "run" -> runFrames to 130L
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
        handler.removeCallbacks(animator)
        if (value) {
            heldFrame = 0
            handler.postDelayed(animator, 33L)
        } else {
            framePosition = 0
            frames = idleFrames
            frameDelay = 760L
            handler.postDelayed(animator, frameDelay)
            handler.post(physics)
        }
        invalidate()
    }

    /** Finger movement adds momentum to the hanging body. */
    fun setDragMotion(horizontalDelta: Float, verticalDelta: Float) {
        if (!dragging) return
        val impulse = (-horizontalDelta * 0.075f) + (verticalDelta * 0.018f)
        angularVelocity = (angularVelocity + impulse).coerceIn(-5.5f, 5.5f)
        torsoAngle = (torsoAngle + impulse * 0.65f).coerceIn(-24f, 24f)
        invalidate()
    }

    private fun drawHeldCharacter(canvas: Canvas) {
        val sx = width / 120f
        val sy = height / 130f
        val phase = heldFrame * (Math.PI * 2.0 / 60.0)
        val naturalSwing = sin(phase).toFloat() * 7.5f
        val angle = (torsoAngle + naturalSwing).coerceIn(-32f, 32f)
        val follow = sin(phase - 0.55).toFloat()

        canvas.save()
        canvas.scale(sx, sy)

        // The grip is the back neckline of the hood and never moves within the view.
        val gripX = 70f
        val gripY = 47f

        // Loose arms and legs follow the body with a delayed pendulum motion.
        canvas.save()
        canvas.rotate(angle * 0.78f, gripX, gripY + 32f)

        paint.color = Color.rgb(28, 27, 35)
        paint.strokeWidth = 8f
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(49f, 69f, 39f + follow * 5f, 91f + follow * 3f, paint)
        canvas.drawLine(88f, 68f, 99f - follow * 5f, 89f - follow * 2f, paint)

        // Oversized hoodie body.
        val hoodie = Path().apply {
            moveTo(51f, 43f)
            quadTo(69f, 36f, 88f, 46f)
            lineTo(94f, 84f)
            quadTo(72f, 94f, 47f, 83f)
            close()
        }
        paint.color = Color.rgb(30, 29, 38)
        canvas.drawPath(hoodie, paint)
        paint.color = Color.rgb(63, 58, 82)
        paint.strokeWidth = 2f
        canvas.drawLine(70f, 53f, 70f, 84f, paint)
        canvas.drawCircle(66f, 58f, 1.5f, paint)
        canvas.drawCircle(74f, 58f, 1.5f, paint)

        // Shorts and dangling legs.
        paint.color = Color.rgb(22, 22, 29)
        canvas.drawRoundRect(RectF(49f, 78f, 91f, 96f), 6f, 6f, paint)
        paint.color = Color.rgb(224, 190, 174)
        paint.strokeWidth = 9f
        canvas.drawLine(58f, 91f, 54f + follow * 4f, 116f, paint)
        canvas.drawLine(81f, 91f, 86f - follow * 4f, 115f, paint)
        paint.color = Color.rgb(35, 33, 43)
        canvas.drawRoundRect(RectF(45f + follow * 4f, 111f, 61f + follow * 4f, 120f), 4f, 4f, paint)
        canvas.drawRoundRect(RectF(79f - follow * 4f, 110f, 96f - follow * 4f, 119f), 4f, 4f, paint)
        canvas.restore()

        // Head and hood remain close to the fixed grab point.
        paint.color = Color.rgb(27, 26, 35)
        canvas.drawOval(RectF(42f, 8f, 91f, 60f), paint)
        paint.color = Color.rgb(224, 190, 174)
        canvas.drawOval(RectF(48f, 15f, 86f, 56f), paint)

        // Short dark wolfcut hair and side locks.
        paint.color = Color.rgb(39, 35, 43)
        val hair = Path().apply {
            moveTo(47f, 34f)
            quadTo(43f, 7f, 65f, 8f)
            quadTo(91f, 5f, 89f, 31f)
            lineTo(83f, 25f)
            lineTo(79f, 37f)
            lineTo(73f, 27f)
            lineTo(65f, 35f)
            lineTo(57f, 27f)
            lineTo(53f, 42f)
            close()
        }
        canvas.drawPath(hair, paint)
        canvas.drawOval(RectF(44f, 31f, 54f, 53f), paint)
        canvas.drawOval(RectF(81f, 30f, 90f, 51f), paint)

        // Eyes, small mouth and purple hair clip.
        paint.color = Color.rgb(91, 91, 125)
        canvas.drawOval(RectF(57f, 36f, 63f, 43f), paint)
        canvas.drawOval(RectF(72f, 36f, 78f, 43f), paint)
        paint.color = Color.rgb(48, 39, 51)
        canvas.drawCircle(60f, 39f, 2f, paint)
        canvas.drawCircle(75f, 39f, 2f, paint)
        paint.color = Color.rgb(126, 100, 190)
        canvas.drawRoundRect(RectF(77f, 16f, 87f, 20f), 2f, 2f, paint)
        paint.color = Color.rgb(130, 76, 88)
        paint.strokeWidth = 1.5f
        canvas.drawLine(66f, 48f, 70f, 48f, paint)

        // Hood collar wraps around the back neckline where the finger holds.
        paint.color = Color.rgb(48, 45, 58)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 7f
        canvas.drawArc(RectF(45f, 34f, 91f, 64f), 5f, 170f, false, paint)
        paint.style = Paint.Style.FILL

        canvas.restore()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (dragging) {
            drawHeldCharacter(canvas)
            return
        }

        val frame = frames[framePosition % frames.size]
        val fw = sprite.width / 4
        val fh = sprite.height / 4
        val frameLeft = (frame % 4) * fw
        val frameTop = (frame / 4) * fh
        val scale = min(width.toFloat() / fw, height.toFloat() / fh)
        val drawLeft = (width - fw * scale) / 2f
        val drawTop = (height - fh * scale) / 2f
        source.set(frameLeft, frameTop, frameLeft + fw, frameTop + fh)
        destination.set(
            drawLeft.toInt(), drawTop.toInt(),
            (drawLeft + fw * scale).toInt(), (drawTop + fh * scale).toInt()
        )
        canvas.drawBitmap(sprite, source, destination, paint)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(animator)
        handler.removeCallbacks(physics)
        super.onDetachedFromWindow()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.removeCallbacks(animator)
        handler.postDelayed(animator, if (dragging) 33L else frameDelay)
    }
}
