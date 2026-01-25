package com.example.refrigeratorcare.ui.myfridge

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.refrigeratorcare.Product
import com.example.refrigeratorcare.R
import com.example.refrigeratorcare.util.DateUtils


class MyFridgeAdapter(
    private var itemList: List<Product>
) : RecyclerView.Adapter<MyFridgeAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tv_name)
        val tvDDay: TextView = view.findViewById(R.id.tv_d_day)
        val tvExpiryDate: TextView = view.findViewById(R.id.tv_expiry_date)
        val tvNum: TextView = view.findViewById(R.id.tv_num)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_product, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = itemList[position]

        holder.tvName.text = item.name
        holder.tvExpiryDate.text = item.expiryDate
        holder.tvNum.text = item.quantity.toString()
        holder.tvDDay.text = DateUtils.calculateDday(item.expiryDate)

    }

    override fun getItemCount(): Int = itemList.size

    fun updateList(newList: List<Product>) {
        itemList = newList
        notifyDataSetChanged()
    }
}
