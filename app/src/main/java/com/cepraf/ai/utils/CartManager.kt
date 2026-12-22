package com.cepraf.ai.utils

import com.cepraf.ai.model.Book
import com.cepraf.ai.model.CartItem

object CartManager {
    val items = mutableListOf<CartItem>()

    fun addBook(book: Book) {
        val existing = items.find { it.book.id == book.id }
        if (existing != null) {
            existing.quantity += 1
        } else {
            items.add(CartItem(book, 1))
        }
    }

    fun removeBook(bookId: String) {
        items.removeAll { it.book.id == bookId }
    }

    fun getTotalTry(): Double = items.sumOf { it.book.priceTry * it.quantity }

    fun getSummaryText(): String =
        items.joinToString(", ") { "${it.book.title} (x${it.quantity})" }

    fun clear() = items.clear()
}