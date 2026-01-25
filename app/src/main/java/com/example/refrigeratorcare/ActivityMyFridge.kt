package com.example.refrigeratorcare.ui.myfridge

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.refrigeratorcare.MyFridgeAdapter
import com.example.refrigeratorcare.R
import com.example.refrigeratorcare.model.MyFridgeItem

class ActivityMyFridge : AppCompatActivity() {

    private lateinit var adapter: MyFridgeAdapter
    private val fridgeList = mutableListOf<MyFridgeItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_fridge)

        findViewById<View>(R.id.btn_back).setOnClickListener {
            finish()
        }


        val recyclerView = findViewById<RecyclerView>(R.id.recycler_my_fridge)

        adapter = MyFridgeAdapter(fridgeList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter


        adapter.updateList(fridgeList)
    }
}
