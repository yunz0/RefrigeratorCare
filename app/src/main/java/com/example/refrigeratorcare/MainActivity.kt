package com.example.refrigeratorcare

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.refrigeratorcare.data.ProductDBHelper

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: ProductAdapter
    private lateinit var dbHelper: ProductDBHelper

    private val productList = mutableListOf<Product>()
    private val filteredList = mutableListOf<Product>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = ProductDBHelper(this)

        val recyclerView = findViewById<RecyclerView>(R.id.recycler_product)
        val edtSearch = findViewById<EditText>(R.id.edt_search)
        val btnAddProduct = findViewById<android.view.View>(R.id.btn_add_product)

        adapter = ProductAdapter(filteredList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        loadProducts()

        // 검색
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

        // 추가 화면
        btnAddProduct.setOnClickListener {
            startActivity(Intent(this, ActivityAdd::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadProducts()
    }

    private fun loadProducts() {
        productList.clear()
        productList.addAll(dbHelper.getAllProducts())

        filteredList.clear()
        filteredList.addAll(productList)

        adapter.updateList(filteredList)
    }
}
