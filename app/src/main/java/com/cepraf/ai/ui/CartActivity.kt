package com.cepraf.ai.ui

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cepraf.ai.R
import com.cepraf.ai.adapter.CartAdapter
import com.cepraf.ai.model.Order
import com.cepraf.ai.utils.CartManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class CartActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        val rv = findViewById<RecyclerView>(R.id.rvCart)
        val tvTotal = findViewById<TextView>(R.id.tvCartTotal)
        rv.layoutManager = LinearLayoutManager(this)

        fun refresh() {
            rv.adapter = CartAdapter(CartManager.items) { id ->
                CartManager.removeBook(id)
                refresh()
            }
            tvTotal.text = "Toplam Tutar: ${CartManager.getTotalTry()} ₺"
        }
        refresh()

        findViewById<Button>(R.id.btnPlaceOrder).setOnClickListener {
            if (CartManager.items.isEmpty()) {
                Toast.makeText(this, "Sepetiniz boş.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val user = auth.currentUser ?: return@setOnClickListener
            val order = Order(
                userId = user.uid,
                userEmail = user.email ?: "",
                itemsSummary = CartManager.getSummaryText(),
                totalTry = CartManager.getTotalTry(),
                status = "Beklemede"
            )
            db.collection("orders").add(order)
                .addOnSuccessListener {
                    CartManager.clear()
                    Toast.makeText(this, "Siparişiniz alındı!", Toast.LENGTH_LONG).show()
                    finish()
                }
        }
    }
}