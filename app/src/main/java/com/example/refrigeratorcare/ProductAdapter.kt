package com.example.refrigeratorcare

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.refrigeratorcare.util.DateUtils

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
        val context = holder.itemView.context

        holder.tvDDay.setTextColor(DateUtils.getDdayColor(context, product.expiryDate))

        // 텍스트와 색상을 DateUtils 하나로 해결
        holder.tvDDay.text = DateUtils.calculateDday(product.expiryDate)
        holder.tvDDay.setTextColor(DateUtils.getDdayColor(context, product.expiryDate))

        holder.tvName.text = product.name
        holder.tvExpiryDate.text = "${product.expiryDate} 까지"
        holder.tvNum.text = "/ ${product.quantity}개"

        holder.itemView.setOnClickListener {
            val intent = Intent(it.context, ActivityDetail::class.java)
            intent.putExtra("product_id", product.id)
            it.context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = productList.size

    fun updateList(newList: List<Product>) {
        productList = newList
        notifyDataSetChanged()
    }
}
