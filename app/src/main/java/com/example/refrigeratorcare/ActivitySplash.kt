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

        // 상단바 숨기기 (스플래시는 전체 화면이 예쁘니까요!)
        supportActionBar?.hide()

        // 1.5초(1500ms) 대기 후 이동
        Handler(Looper.getMainLooper()).postDelayed({
            // 1. context를 이 클래스(this@ActivitySplash)로 수정
            // 2. 목적지를 MainActivity로 수정
            val intent = Intent(this@ActivitySplash, MainActivity::class.java)
            startActivity(intent)

            // 스플래시 액티비티를 스택에서 제거 (뒤로가기 방지)
            finish()
        }, 1500)
    }
}