package com.example.refrigeratorcare

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class ActivitySplash : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // 1.5초(1500ms)만 대기하고 바로 등록 화면으로 이동
        Handler(Looper.getMainLooper()).postDelayed({
            // 목적지를 ActivityAdd로 ** 테스트용. 수정 필요함 **
            val intent = Intent(this@ActivitySplash, ActivityAdd::class.java)
            startActivity(intent)

            // 스플래시 종료
            finish()
        }, 1500)
    }
}