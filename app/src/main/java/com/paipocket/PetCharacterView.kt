package com.paipocket

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View

/**
 * Lightweight, Canvas-drawn PAI character.
 * Uses vector-like shapes so the overlay needs no large bitmap assets.
 */
class PetCharacterView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private fun color(value: String): Int = Color.parseColor(value)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sx = width / 120f
        val sy = height / 150f
        canvas.save()
        canvas.scale(sx, sy)

        // Soft ground shadow
        paint.color = color("#300D0A16")
        canvas.drawOval(25f, 135f, 98f, 147f, paint)

        // Legs and black shorts
        paint.color = color("#17151D")
        canvas.drawRoundRect(42f, 111f, 78f, 132f, 8f, 8f, paint)
        paint.color = color("#E8C6B8")
        canvas.drawRoundRect(44f, 127f, 55f, 143f, 5f, 5f, paint)
        canvas.drawRoundRect(65f, 127f, 76f, 143f, 5f, 5f, paint)
        paint.color = color("#17151D")
        canvas.drawRoundRect(40f, 138f, 57f, 145f, 4f, 4f, paint)
        canvas.drawRoundRect(63f, 138f, 80f, 145f, 4f, 4f, paint)

        // Oversized winter hoodie
        paint.color = color("#17161D")
        val hoodie = Path().apply {
            moveTo(43f, 72f)
            cubicTo(30f, 75f, 27f, 89f, 29f, 111f)
            quadraticTo(30f, 120f, 40f, 121f)
            lineTo(80f, 121f)
            quadraticTo(91f, 119f, 91f, 109f)
            cubicTo(92f, 88f, 86f, 75f, 76f, 72f)
            close()
        }
        canvas.drawPath(hoodie, paint)

        // Hoodie sleeves
        paint.color = color("#22202A")
        canvas.drawRoundRect(25f, 80f, 42f, 115f, 8f, 8f, paint)
        canvas.drawRoundRect(78f, 80f, 95f, 115f, 8f, 8f, paint)
        paint.color = color("#E8C6B8")
        canvas.drawRoundRect(27f, 108f, 40f, 119f, 5f, 5f, paint)
        canvas.drawRoundRect(80f, 108f, 93f, 119f, 5f, 5f, paint)

        // Hood and collar
        paint.color = color("#302D39")
        canvas.drawArc(39f, 66f, 81f, 101f, 180f, 180f, true, paint)
        paint.color = color("#111016")
        canvas.drawRoundRect(48f, 72f, 72f, 91f, 9f, 9f, paint)

        // Small purple paw emblem
        paint.color = color("#B69AEF")
        canvas.drawCircle(60f, 103f, 4f, paint)
        canvas.drawCircle(54f, 98f, 2.2f, paint)
        canvas.drawCircle(59f, 96f, 2.2f, paint)
        canvas.drawCircle(64f, 97f, 2.2f, paint)
        canvas.drawCircle(68f, 100f, 2f, paint)

        // Neck
        paint.color = color("#E8C6B8")
        canvas.drawRoundRect(52f, 64f, 68f, 79f, 6f, 6f, paint)

        // Face
        paint.color = color("#F1D2C4")
        canvas.drawOval(30f, 20f, 90f, 83f, paint)

        // Ears
        paint.color = color("#E8C6B8")
        canvas.drawOval(25f, 45f, 38f, 63f, paint)
        canvas.drawOval(82f, 45f, 95f, 63f, paint)
        paint.color = color("#D99FA9")
        canvas.drawOval(29f, 50f, 35f, 59f, paint)
        canvas.drawOval(85f, 50f, 91f, 59f, paint)

        // Wolfcut hair silhouette and layered side locks
        paint.color = color("#17151C")
        val hair = Path().apply {
            moveTo(31f, 49f)
            lineTo(27f, 28f)
            quadraticTo(29f, 8f, 50f, 9f)
            quadraticTo(75f, 2f, 89f, 23f)
            lineTo(91f, 51f)
            lineTo(83f, 43f)
            lineTo(81f, 66f)
            lineTo(73f, 55f)
            lineTo(68f, 67f)
            lineTo(59f, 54f)
            lineTo(49f, 66f)
            lineTo(43f, 53f)
            lineTo(35f, 65f)
            close()
        }
        canvas.drawPath(hair, paint)

        // Face fringe, leaving eyes visible
        paint.color = color("#211E28")
        val fringe = Path().apply {
            moveTo(31f, 39f)
            quadraticTo(38f, 19f, 54f, 22f)
            quadraticTo(66f, 12f, 82f, 29f)
            lineTo(76f, 42f)
            lineTo(65f, 36f)
            lineTo(57f, 45f)
            lineTo(49f, 37f)
            lineTo(39f, 45f)
            close()
        }
        canvas.drawPath(fringe, paint)

        // Purple hair clip
        paint.color = color("#B69AEF")
        canvas.drawRoundRect(72f, 28f, 84f, 32f, 2f, 2f, paint)
        canvas.drawRoundRect(75f, 33f, 83f, 36f, 2f, 2f, paint)

        // Eyes
        paint.color = color("#75618F")
        canvas.drawOval(41f, 48f, 51f, 60f, paint)
        canvas.drawOval(68f, 48f, 78f, 60f, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(47f, 51f, 2.1f, paint)
        canvas.drawCircle(74f, 51f, 2.1f, paint)

        // Brows and small mouth
        paint.color = color("#302632")
        paint.strokeWidth = 2f
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(41f, 44f, 51f, 43f, paint)
        canvas.drawLine(68f, 43f, 78f, 44f, paint)
        canvas.drawLine(57f, 68f, 63f, 68f, paint)

        // Soft cheek blush
        paint.color = color("#E9AAB4")
        paint.alpha = 105
        canvas.drawOval(34f, 62f, 46f, 68f, paint)
        canvas.drawOval(74f, 62f, 86f, 68f, paint)
        paint.alpha = 255

        canvas.restore()
    }
}
