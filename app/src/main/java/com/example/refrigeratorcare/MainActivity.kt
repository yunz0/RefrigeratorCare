package com.example.refrigeratorcare

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.core.widget.addTextChangedListener
import com.example.refrigeratorcare.ui.myfridge.ActivityMyFridge
import com.example.refrigeratorcare.ui.mypage.ActivityMyPage

class MainActivity : AppCompatActivity() {

    // 상태 변수
    private var isSearchMode = false

    // RecyclerView 관련
    private lateinit var adapter: ProductAdapter
    private val productList = mutableListOf<Product>()
    private val filteredList = mutableListOf<Product>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // View 연결
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        val edtSearch = findViewById<EditText>(R.id.edt_search)
        val btnBack = findViewById<View>(R.id.btn_back)

        val btnHome = findViewById<View>(R.id.btn_home) //하단 홈 버튼
        val btnAdd = findViewById<View>(R.id.btn_add) //추가하기 버튼
        val btnMyFridge = findViewById<View>(R.id.btn_my_fridge) // 내 냉장고 버튼
        val btnMyPage = findViewById<View>(R.id.btn_my_page) // 마이페이지 버튼

        // RecyclerView 설정
        adapter = ProductAdapter(filteredList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // 초기 상태: 검색 아님
        btnBack.visibility = View.GONE

        // 검색창 클릭 → 검색 모드 진입
        edtSearch.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus && !isSearchMode) {
                enterSearchMode(btnBack)
            }
        }

        // 검색 로직
        edtSearch.addTextChangedListener { text ->
            val keyword = text.toString()

            filteredList.clear()
            if (keyword.isEmpty()) {
                filteredList.addAll(productList)
            } else {
                filteredList.addAll(
                    productList.filter {
                        it.name.contains(keyword, ignoreCase = true)
                    }
                )
            }
            adapter.updateList(filteredList)
        }

        // 상단 뒤로가기 버튼
        btnBack.setOnClickListener {
            if (isSearchMode) {
                exitSearchMode(edtSearch, btnBack)
            } else {
                finish()
            }
        }

        // 하단 탭 이동
        btnHome.setOnClickListener {
            // 이미 홈 → 아무 것도 안 함
        }

        btnAdd.setOnClickListener {
            startActivity(Intent(this, ActivityAdd::class.java))
        }

        btnMyFridge.setOnClickListener {
            startActivity(Intent(this, ActivityMyFridge::class.java))
        }

        btnMyPage.setOnClickListener {
            startActivity(Intent(this, ActivityMyPage::class.java))
        }
    }

    // 검색 모드 진입
    private fun enterSearchMode(btnBack: View) {
        isSearchMode = true
        btnBack.visibility = View.VISIBLE
    }

    // 검색 모드 종료
    private fun exitSearchMode(edtSearch: EditText, btnBack: View) {
        isSearchMode = false

        edtSearch.setText("")
        edtSearch.clearFocus()

        btnBack.visibility = View.GONE

        filteredList.clear()
        filteredList.addAll(productList)
        adapter.updateList(filteredList)
    }

    // 물리제스처 뒤로가기 처리
    override fun onBackPressed() {
        if (isSearchMode) {
            val edtSearch = findViewById<EditText>(R.id.edt_search)
            val btnBack = findViewById<View>(R.id.btn_back)
            exitSearchMode(edtSearch, btnBack)
        } else {
            super.onBackPressed()
        }
    }
}