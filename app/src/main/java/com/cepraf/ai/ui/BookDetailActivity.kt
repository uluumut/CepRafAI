package com.cepraf.ai.ui

import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.cepraf.ai.R
import com.cepraf.ai.model.Book
import com.cepraf.ai.utils.CartManager

class BookDetailActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val _bookObj = if (android.os.Build.VERSION.SDK_INT >= 33) {
            intent.getSerializableExtra("BOOK", java.io.Serializable::class.java)
                ?: intent.getParcelableExtra("BOOK", android.os.Parcelable::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("BOOK") ?: intent.getParcelableExtra("BOOK")
        }
        val _favTitle = _bookObj?.let { obj ->
            runCatching { obj.javaClass.getMethod("getTitle").invoke(obj)?.toString() }.getOrNull()
                ?: runCatching { val f = obj.javaClass.getDeclaredField("title"); f.isAccessible = true; f.get(obj)?.toString() }.getOrNull()
        } ?: intent.getStringExtra("title") ?: "Kitap"
        val _favId = _bookObj?.let { obj ->
            runCatching { obj.javaClass.getMethod("getId").invoke(obj)?.toString() }.getOrNull()
                ?: runCatching { val f = obj.javaClass.getDeclaredField("id"); f.isAccessible = true; f.get(obj)?.toString() }.getOrNull()
        } ?: _favTitle
        setContentView(R.layout.activity_book_detail)
        runCatching { com.cepraf.ai.utils.CepRafFeatureHook.attachDetailFavoriteButton(this, _favId, _favTitle) }

        @Suppress("DEPRECATION")
        val book = intent.getSerializableExtra("BOOK") as? Book ?: return

        findViewById<TextView>(R.id.tvDetailTitle).text = book.title
        findViewById<TextView>(R.id.tvDetailAuthor).text = "Yazar: ${book.author}"
        findViewById<TextView>(R.id.tvDetailPrice).text = "Fiyat: ${book.priceTry} ₺ (Stok: ${book.stock})"
        findViewById<TextView>(R.id.tvDetailDesc).text = book.description

        val iv = findViewById<ImageView>(R.id.ivDetailCover)
        if (book.imageUrl.isNotEmpty()) {
            Glide.with(this).load(book.imageUrl).into(iv)
        }

        findViewById<Button>(R.id.btnAddToCart).setOnClickListener {
            CartManager.addBook(book)
            Toast.makeText(this, "${book.title} sepete eklendi!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}