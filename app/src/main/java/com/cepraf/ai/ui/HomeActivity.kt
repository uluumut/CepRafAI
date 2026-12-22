package com.cepraf.ai.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cepraf.ai.R
import com.cepraf.ai.adapter.BookAdapter
import com.cepraf.ai.model.Book
import com.cepraf.ai.network.ApiClient
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.util.Locale

class HomeActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private var usdRate: Double? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)
        com.cepraf.ai.utils.CepRafFeatureHook.attachHome(this, { q, fav -> com.cepraf.ai.utils.CepRafFeatureHook.applyBookFilter(this, q, fav) }, { null })

        val rv = findViewById<RecyclerView>(R.id.rvBooks)
        val tvCurrency = findViewById<TextView>(R.id.tvCurrencyInfo)
        rv.layoutManager = LinearLayoutManager(this)

        findViewById<Button>(R.id.btnOpenAi).setOnClickListener {
            startActivity(Intent(this, AiAssistantActivity::class.java))
        }
        findViewById<Button>(R.id.btnOpenCart).setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }
        findViewById<Button>(R.id.btnOpenProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        lifecycleScope.launch {
            usdRate = ApiClient.getUsdRate()
            tvCurrency.text = if (usdRate != null) {
                String.format(Locale.US, "Canlı Kur (API): 1 TRY = %.4f USD", usdRate)
            } else {
                "Canlı Kur: Çevrimdışı mod"
            }
            loadBooks(rv)
        }
    }

    override fun onResume() {
        super.onResume()
        runCatching { com.cepraf.ai.utils.CepRafFeatureHook.refreshOnResume(this) }
        loadBooks(findViewById(R.id.rvBooks))
    }

    private fun loadBooks(rv: RecyclerView) {
        db.collection("books").whereEqualTo("isAvailable", true).get()
            .addOnSuccessListener { snap ->
                val books = snap.documents.mapNotNull { doc ->
                    doc.toObject(Book::class.java)?.apply { id = doc.id }
                }.filter { it.stock > 0 }

                rv.adapter = BookAdapter(books, usdRate) { selected ->
                    val intent = Intent(this, BookDetailActivity::class.java)
                    intent.putExtra("BOOK", selected)
                    startActivity(intent)
                }
            }
    }
}
