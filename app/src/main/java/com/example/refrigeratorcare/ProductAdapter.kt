package com.example.refrigeratorcare

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

// 불필요한 외부 private 함수/변수 선언들은 모두 제거했습니다.

class ProductAdapter(
    private var productList: List<Product>
) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    inner class ProductViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDDay: TextView = view.findViewById(R.id.tv_d_day)
        val tvName: TextView = view.findViewById(R.id.tv_name)
        val tvExpiryDate: TextView = view.findViewById(R.id.tv_expiry_date)
        val tvNum: TextView = view.findViewById(R.id.tv_num)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_product, parent, false)
        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = productList[position]

        // D-Day 표시 TODO 음수/양수에 따른 처리 로직 추가하기
        holder.tvDDay.text = if (product.dDay >= 0) "D-${product.dDay}" else "D+${Math.abs(product.dDay)}"
        holder.tvName.text = product.name
        holder.tvExpiryDate.text = product.expiryDate
        holder.tvNum.text = "${product.quantity}개"

        // 아이템 클릭 시 상세 화면으로 이동
        holder.itemView.setOnClickListener {
            val context = it.context
            val intent = Intent(context, ActivityDetail::class.java)
            intent.putExtra("product", product)
            context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = productList.size

    fun updateList(newList: List<Product>) {
        productList = newList
        notifyDataSetChanged()
    }
}