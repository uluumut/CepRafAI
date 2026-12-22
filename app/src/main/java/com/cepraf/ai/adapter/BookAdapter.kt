package com.cepraf.ai.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.cepraf.ai.R
import com.cepraf.ai.model.Book
import java.util.Locale

class BookAdapter(
    private var list: List<Book>,
    private val usdRate: Double?,
    private val onClick: (Book) -> Unit
) : RecyclerView.Adapter<BookAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val iv: ImageView = v.findViewById(R.id.ivBookCover)
        val title: TextView = v.findViewById(R.id.tvBookTitle)
        val author: TextView = v.findViewById(R.id.tvBookAuthor)
        val price: TextView = v.findViewById(R.id.tvBookPrice)
        val stock: TextView = v.findViewById(R.id.tvBookStock)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_book, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        runCatching { val b = list[position]; val id = (b.id ?: b.title).toString(); holder.itemView.setOnLongClickListener { com.cepraf.ai.utils.CepRafFeatureHook.toggleFavoriteBook(it, id, b.title.toString()); true } }
        runCatching { val b = list[position]; val v = holder.itemView.findViewById<android.widget.TextView>(com.cepraf.ai.R.id.tvBookStock); com.cepraf.ai.utils.StockGuard.bindBadge(v, b.stock) }
        val b = list[position]
        holder.title.text = b.title
        holder.author.text = b.author
        val usdText = if (usdRate != null) {
            String.format(Locale.US, " (~$%.2f)", b.priceTry * usdRate)
        } else ""
        holder.price.text = "${b.priceTry} ₺$usdText"
        holder.stock.text = "Stok: ${b.stock}"

        if (b.imageUrl.isNotEmpty()) {
            Glide.with(holder.itemView.context).load(b.imageUrl).into(holder.iv)
        } else {
            holder.iv.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        holder.itemView.setOnClickListener { onClick(b) }
    }

    private val allBooks: List<Book> = list.toList()

    fun applyCeprafFilter(query: String, onlyFavorites: Boolean, matchers: Set<String>): Int {
        val q = query.trim().lowercase()
        val source = if (allBooks.isNotEmpty()) allBooks else list
        val filtered = source.filter { b ->
            val blob = "${b.id.orEmpty()} ${b.title.orEmpty()} ${b.author.orEmpty()}".lowercase()
            val okQ = q.isEmpty() || blob.contains(q)
            val okF = !onlyFavorites || (matchers.isNotEmpty() && matchers.any { m -> blob.contains(m) })
            okQ && okF
        }
        list = filtered
        notifyDataSetChanged()
        return filtered.size
    }

    override fun getItemCount(): Int = list.size
}