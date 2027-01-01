package com.paipocket

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import kotlin.math.abs

class PetOverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var petView: PetCharacterView? = null
    private lateinit var params: WindowManager.LayoutParams

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val pet = PetCharacterView(this).apply {
            contentDescription = "PAI POCKET character. Tap to chat, drag to lift by hoodie."
            isClickable = true
        }

        params = WindowManager.LayoutParams(
            dp(120),
            dp(130),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(16)
            y = dp(150)
        }

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false
        var grabOffsetX = 0f
        var grabOffsetY = 0f
        var lastRawX = 0f
        var lastRawY = 0f

        pet.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    moved = false

                    // Keep the upper-back/hood point attached to the finger without jumping.
                    val gripX = params.x + pet.width * 0.58f
                    val gripY = params.y + pet.height * 0.43f
                    grabOffsetX = event.rawX - gripX
                    grabOffsetY = event.rawY - gripY
                    pet.setBeingDragged(false)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) {
                        moved = true
                        pet.setBeingDragged(true)
                        val horizontalSpeed = event.rawX - lastRawX
                        val verticalSpeed = event.rawY - lastRawY
                        pet.setDragMotion(horizontalSpeed, verticalSpeed)
                    }

                    val gripX = event.rawX - grabOffsetX
                    val gripY = event.rawY - grabOffsetY
                    params.x = (gripX - pet.width * 0.58f).toInt().coerceIn(
                        0,
                        (resources.displayMetrics.widthPixels - params.width).coerceAtLeast(0)
                    )
                    params.y = (gripY - pet.height * 0.43f).toInt().coerceAtLeast(0)
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    runCatching { windowManager.updateViewLayout(pet, params) }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    pet.setBeingDragged(false)
                    if (event.action == MotionEvent.ACTION_UP && !moved) {
                        val intent = Intent(this, ChatActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        startActivity(intent)
                    }
                    true
                }
                else -> false
            }
        }

        petView = pet
        windowManager.addView(pet, params)
    }

    override fun onDestroy() {
        petView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        petView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
