package com.cepraf.ai.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.cepraf.ai.R
import com.cepraf.ai.model.Book
import com.cepraf.ai.model.Order
import com.cepraf.ai.model.UserProfile
import com.cepraf.ai.network.ApiClient
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class AdminActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private var editingBookId: String? = null
    private var existingImageUrl: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin)

        val etTitle = findViewById<EditText>(R.id.etAdminTitle)
        val etAuthor = findViewById<EditText>(R.id.etAdminAuthor)
        val etPrice = findViewById<EditText>(R.id.etAdminPrice)
        val etStock = findViewById<EditText>(R.id.etAdminStock)
        val etDesc = findViewById<EditText>(R.id.etAdminDesc)

        findViewById<Button>(R.id.btnAdminProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        findViewById<Button>(R.id.btnPickPhoto).setOnClickListener {
            val input = EditText(this).apply {
                hint = "https://...jpg veya png görsel linki"
                setText(existingImageUrl)
            }
            AlertDialog.Builder(this)
                .setTitle("Kitap Kapak Görseli URL")
                .setView(input)
                .setPositiveButton("Kaydet") { _, _ ->
                    existingImageUrl = input.text.toString().trim()
                    Toast.makeText(this, "Görsel URL'si ayarlandı.", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("İptal", null)
                .show()
        }

        findViewById<Button>(R.id.btnGenerateAiDesc).setOnClickListener {
            val title = etTitle.text.toString().trim()
            val author = etAuthor.text.toString().trim()
            if (title.isEmpty()) {
                Toast.makeText(this, "Önce kitap adını yazın.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            etDesc.setText("AI açıklama oluşturuyor...")
            lifecycleScope.launch {
                val prompt = "$title ($author) kitabı için e-ticaret sayfasında kullanılacak 2 cümlelik Türkçe tanıtım açıklaması yaz."
                etDesc.setText(ApiClient.askGemini(prompt))
            }
        }

        findViewById<Button>(R.id.btnSaveBook).setOnClickListener {
            val title = etTitle.text.toString().trim()
            val author = etAuthor.text.toString().trim()
            val price = etPrice.text.toString().toDoubleOrNull() ?: 0.0
            val stock = etStock.text.toString().toIntOrNull() ?: 0
            val desc = etDesc.text.toString().trim()

            if (title.isEmpty() || price <= 0) {
                Toast.makeText(this, "Kitap adı ve geçerli fiyat girin.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val bookMap = hashMapOf<String, Any>(
                "title" to title,
                "author" to author,
                "priceTry" to price,
                "stock" to stock,
                "description" to desc,
                "imageUrl" to existingImageUrl,
                "isAvailable" to (stock > 0)
            )

            val targetId = editingBookId
            if (targetId != null) {
                db.collection("books").document(targetId).update(bookMap)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Ürün güncellendi.", Toast.LENGTH_SHORT).show()
                        clearForm(etTitle, etAuthor, etPrice, etStock, etDesc)
                        loadAllAdminData()
                    }
            } else {
                db.collection("books").add(bookMap)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Ürün eklendi.", Toast.LENGTH_SHORT).show()
                        clearForm(etTitle, etAuthor, etPrice, etStock, etDesc)
                        loadAllAdminData()
                    }
            }
        }

        loadAllAdminData()
    }

    private fun clearForm(vararg edits: EditText) {
        edits.forEach { it.setText("") }
        editingBookId = null
        existingImageUrl = ""
    }

    private fun loadAllAdminData() {
        val llBooks = findViewById<LinearLayout>(R.id.llAdminBooks)
        val llOrders = findViewById<LinearLayout>(R.id.llAdminOrders)
        val llUsers = findViewById<LinearLayout>(R.id.llAdminUsers)

        db.collection("books").get().addOnSuccessListener { snap ->
            llBooks.removeAllViews()
            for (doc in snap.documents) {
                val b = doc.toObject(Book::class.java)?.apply { id = doc.id } ?: continue
                val tv = TextView(this).apply {
                    text = "• ${b.title} | ${b.priceTry}₺ | Stok:${b.stock} | Satışta:${b.isAvailable}"
                    setPadding(8, 12, 8, 12)
                    setOnClickListener {
                        val options = arrayOf(
                            "Formda Düzenle",
                            "Satış Durumunu Değiştir",
                            "Fotoğraf URL'sini Sil",
                            "Ürünü Sil"
                        )
                        AlertDialog.Builder(this@AdminActivity)
                            .setTitle(b.title)
                            .setItems(options) { _, which ->
                                when (which) {
                                    0 -> {
                                        editingBookId = b.id
                                        existingImageUrl = b.imageUrl
                                        findViewById<EditText>(R.id.etAdminTitle).setText(b.title)
                                        findViewById<EditText>(R.id.etAdminAuthor).setText(b.author)
                                        findViewById<EditText>(R.id.etAdminPrice).setText(b.priceTry.toString())
                                        findViewById<EditText>(R.id.etAdminStock).setText(b.stock.toString())
                                        findViewById<EditText>(R.id.etAdminDesc).setText(b.description)
                                    }
                                    1 -> db.collection("books").document(b.id)
                                        .update("isAvailable", !b.isAvailable)
                                        .addOnSuccessListener { loadAllAdminData() }
                                    2 -> db.collection("books").document(b.id)
                                        .update("imageUrl", "")
                                        .addOnSuccessListener { loadAllAdminData() }
                                    3 -> db.collection("books").document(b.id)
                                        .delete()
                                        .addOnSuccessListener { loadAllAdminData() }
                                }
                            }.show()
                    }
                }
                llBooks.addView(tv)
            }
        }

        db.collection("orders").get().addOnSuccessListener { snap ->
            llOrders.removeAllViews()
            for (doc in snap.documents) {
                val o = doc.toObject(Order::class.java)?.apply { id = doc.id } ?: continue
                val tv = TextView(this).apply {
                    text = "• ${o.userEmail}: ${o.itemsSummary} (${o.totalTry}₺) -> [${o.status}]"
                    setPadding(8, 12, 8, 12)
                    setOnClickListener {
                        db.collection("orders").document(o.id).update("status", "Onaylandı")
                            .addOnSuccessListener {
                                Toast.makeText(this@AdminActivity, "Sipariş onaylandı.", Toast.LENGTH_SHORT).show()
                                loadAllAdminData()
                            }
                    }
                }
                llOrders.addView(tv)
            }
        }

        db.collection("users").get().addOnSuccessListener { snap ->
            llUsers.removeAllViews()
            for (doc in snap.documents) {
                val u = doc.toObject(UserProfile::class.java) ?: continue
                val tv = TextView(this).apply {
                    text = "• ${u.fullName} (${u.email}) | Rol:${u.role} | Aktif:${u.isActive}"
                    setPadding(8, 12, 8, 12)
                    setOnClickListener {
                        val opts = arrayOf(
                            "Hesabı Dondur / Aktifleştir",
                            "Rolü Değiştir (ADMIN/USER)",
                            "Kullanıcı Kaydını Sil"
                        )
                        AlertDialog.Builder(this@AdminActivity)
                            .setTitle(u.fullName)
                            .setItems(opts) { _, which ->
                                when (which) {
                                    0 -> db.collection("users").document(u.uid)
                                        .update("isActive", !u.isActive)
                                        .addOnSuccessListener { loadAllAdminData() }
                                    1 -> db.collection("users").document(u.uid)
                                        .update("role", if (u.role == "ADMIN") "USER" else "ADMIN")
                                        .addOnSuccessListener { loadAllAdminData() }
                                    2 -> db.collection("users").document(u.uid)
                                        .delete()
                                        .addOnSuccessListener { loadAllAdminData() }
                                }
                            }.show()
                    }
                }
                llUsers.addView(tv)
            }
        }
    }
}