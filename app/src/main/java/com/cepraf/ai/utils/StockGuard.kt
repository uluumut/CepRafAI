package com.cepraf.ai.utils

import android.view.View
import android.widget.TextView

object StockGuard {
    fun bindBadge(badge: TextView?, stock: Int) {
        badge ?: return
        when {
            stock <= 0 -> { badge.visibility = View.VISIBLE; badge.text = "Tükendi" }
            stock <= 5 -> { badge.visibility = View.VISIBLE; badge.text = "Son $stock adet" }
            else -> badge.visibility = View.GONE
        }
    }
    fun canAdd(availableStock: Int, currentQtyInCart: Int): Pair<Boolean, String> = when {
        availableStock <= 0 -> false to "Bu kitap stokta kalmadı."
        currentQtyInCart + 1 > availableStock -> false to "Stok sınırına ulaşıldı (En fazla $availableStock adet)."
        else -> true to "Sepete eklendi."
    }
}
