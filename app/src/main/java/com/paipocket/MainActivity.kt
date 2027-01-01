package com.paipocket

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(0xFFF4F0FF.toInt())
        }
        root.addView(TextView(this).apply {
            text = "PAI POCKET"
            textSize = 30f
            setTextColor(0xFF33264D.toInt())
        })
        root.addView(TextView(this).apply {
            text = "Tiny companion • early preview"
            textSize = 15f
            setPadding(0, 8, 0, 28)
        })
        status = TextView(this).apply {
            textSize = 14f
            setPadding(0, 0, 0, 18)
        }
        root.addView(status)
        root.addView(Button(this).apply {
            text = "เปิดสิทธิ์แสดงทับแอปอื่น"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            }
        })
        root.addView(Button(this).apply {
            text = "เรียก PAI ออกมาบนหน้าจอ"
            setOnClickListener { startPet() }
        })
        root.addView(Button(this).apply {
            text = "เปิดห้องแชตทดลอง"
            setOnClickListener { startActivity(Intent(this@MainActivity, ChatActivity::class.java)) }
        })
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        status.text = if (Settings.canDrawOverlays(this)) {
            "สถานะ: อนุญาตแสดงตัวละครลอยหน้าจอแล้ว"
        } else {
            "สถานะ: ยังไม่ได้อนุญาต Overlay"
        }
    }

    private fun startPet() {
        if (!Settings.canDrawOverlays(this)) {
            status.text = "กรุณาเปิดสิทธิ์ Overlay ก่อน"
            return
        }
        startService(Intent(this, PetOverlayService::class.java))
        status.text = "เรียก PAI แล้ว • แตะตัวละครเพื่อเปิดแชต"
    }
}
