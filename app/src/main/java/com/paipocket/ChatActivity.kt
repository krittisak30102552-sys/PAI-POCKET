package com.paipocket

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class ChatActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 22)
            setBackgroundColor(0xFFF8F6FC.toInt())
        }
        root.addView(TextView(this).apply {
            text = "PAI • ห้องแชต"
            textSize = 25f
            setTextColor(0xFF33264D.toInt())
        })
        root.addView(TextView(this).apply {
            text = "ตอนนี้เป็นหน้าทดลอง ยังไม่ได้เชื่อม AI หรือระบบความจำ"
            textSize = 15f
            setPadding(0, 14, 0, 20)
        })
        root.addView(TextView(this).apply {
            text = "สวัสดี! เราคือตัวอย่าง PAI POCKET 🐾"
            textSize = 17f
            setPadding(0, 8, 0, 18)
        })
        root.addView(EditText(this).apply {
            hint = "ช่องพิมพ์ (ยังไม่ส่งข้อความ)"
            minLines = 1
            gravity = Gravity.TOP
        })
        setContentView(root)
    }
}
