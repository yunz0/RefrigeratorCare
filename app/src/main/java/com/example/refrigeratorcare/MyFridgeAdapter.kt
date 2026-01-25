package com.example.refrigeratorcare

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.refrigeratorcare.model.MyFridgeItem

class MyFridgeAdapter(
    private var itemList: List<MyFridgeItem>
) : RecyclerView.Adapter<MyFridgeAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tv_name)
        val tvDDay: TextView = view.findViewById(R.id.tv_d_day)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_my_fridge, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = itemList[position]

        holder.tvName.text =
            "제품명:${item.name}\n메모:${item.memo}"

        holder.tvDDay.text = "D-${item.dDay}"
    }

    override fun getItemCount(): Int = itemList.size

    fun updateList(newList: List<MyFridgeItem>) {
        itemList = newList
        notifyDataSetChanged()
    }
}
