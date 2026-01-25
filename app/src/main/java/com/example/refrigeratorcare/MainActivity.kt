package com.example.refrigeratorcare

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 시스템바 여백 설정 (디자인 유지)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // [추가] 제품 등록 버튼 찾기 및 클릭 이벤트 설정
        val btnAddProduct = findViewById<FloatingActionButton>(R.id.btn_add_product)
        btnAddProduct.setOnClickListener {
            // ActivityAdd(등록 화면)로 이동하는 Intent 생성
            val intent = Intent(this, ActivityAdd::class.java)
            startActivity(intent)
        }
    }
}