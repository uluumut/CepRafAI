package com.cepraf.ai.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.cepraf.ai.R
import com.cepraf.ai.model.CartItem

class CartAdapter(
    private val items: List<CartItem>,
    private val onRemove: (String) -> Unit
) : RecyclerView.Adapter<CartAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val info: TextView = v.findViewById(R.id.tvCartItemInfo)
        val btnRemove: Button = v.findViewById(R.id.btnRemoveCartItem)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_cart, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.info.text = "${item.book.title} (x${item.quantity}) = ${item.book.priceTry * item.quantity} ₺"
        holder.btnRemove.setOnClickListener { onRemove(item.book.id) }
    }

    override fun getItemCount(): Int = items.size
}