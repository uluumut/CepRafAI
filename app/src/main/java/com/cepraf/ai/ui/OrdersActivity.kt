package com.cepraf.ai.ui

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OrdersActivity : AppCompatActivity() {

    private data class OrderRow(
        val id: String,
        val status: String,
        val totalTry: Double,
        val summary: String,
        val dateStr: String,
        val rawDump: String
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F4F6FA"))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#112240"))
            setPadding(dp(18), dp(42), dp(18), dp(18))
        }
        header.addView(TextView(this).apply {
            text = "Siparişlerim"
            setTextColor(Color.WHITE)
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
        })
        header.addView(TextView(this).apply {
            text = "Siparişe dokunarak içindeki kitapları görüntüleyin"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 12.5f
            setPadding(0, dp(4), 0, 0)
        })
        root.addView(header)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            setPadding(dp(14), dp(14), dp(14), dp(24))
        }
        val listContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(listContainer)
        root.addView(scroll)

        val progress = ProgressBar(this).apply { setPadding(0, dp(32), 0, dp(32)) }
        listContainer.addView(progress)
        setContentView(root)

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid.isNullOrBlank()) {
            listContainer.removeAllViews()
            listContainer.addView(emptyCard("Siparişleri görmek için giriş yapın.", density))
            return
        }

        FirebaseFirestore.getInstance()
            .collection("orders")
            .whereEqualTo("userId", uid)
            .get()
            .addOnSuccessListener { snap ->
                listContainer.removeAllViews()
                val fmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("tr"))
                val rows = snap.documents.map { doc ->
                    val status = doc.getString("status") ?: "Beklemede"
                    val total = doc.getDouble("totalTry") ?: 0.0
                    val summary = doc.getString("itemsSummary") ?: "Kitap siparişi"
                    val ts = doc.getLong("timestamp") ?: 0L
                    val dateStr = if (ts > 0L) fmt.format(Date(ts)) else "-"
                    val itemsField = doc.get("items")
                    val lines = mutableListOf<String>()
                    lines.add("Sipariş No: " + doc.id)
                    lines.add("Durum: " + status)
                    lines.add("Tarih: " + dateStr)
                    lines.add("Toplam: " + String.format(Locale.US, "%.2f", total) + " ₺")
                    lines.add("Özet: " + summary)
                    if (itemsField is List<*>) {
                        lines.add("")
                        lines.add("Sipariş İçindeki Kitaplar:")
                        itemsField.forEachIndexed { idx, item ->
                            if (item is Map<*, *>) {
                                val title = item["title"] ?: item["name"] ?: "Kitap"
                                val qty = item["qty"] ?: item["quantity"] ?: 1
                                val price = item["priceTry"] ?: item["price"] ?: ""
                                val pricePart = if (price.toString().isNotBlank()) " - " + price + " ₺" else ""
                                lines.add((idx + 1).toString() + ". " + title + " (x" + qty + ")" + pricePart)
                            } else {
                                lines.add((idx + 1).toString() + ". " + item)
                            }
                        }
                    }
                    OrderRow(doc.id, status, total, summary, dateStr, lines.joinToString("\n"))
                }
                if (rows.isEmpty()) {
                    listContainer.addView(emptyCard("Henüz kayıtlı siparişiniz bulunmuyor.", density))
                } else {
                    rows.forEach { listContainer.addView(orderCard(it, density)) }
                }
            }
            .addOnFailureListener { e ->
                listContainer.removeAllViews()
                listContainer.addView(emptyCard("Siparişler yüklenemedi: " + e.message, density))
            }
    }

    private fun orderCard(row: OrderRow, density: Float): View {
        fun dp(v: Int) = (v * density).toInt()
        val bg = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(Color.WHITE)
            setStroke(dp(1), Color.parseColor("#E2E8F0"))
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = bg
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }

            val topRow = LinearLayout(this@OrdersActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val isOk = row.status.contains("Onay", true)
            val badgeBg = GradientDrawable().apply {
                cornerRadius = dp(999).toFloat()
                setColor(if (isOk) Color.parseColor("#DCFCE7") else Color.parseColor("#FEF3C7"))
            }
            topRow.addView(TextView(this@OrdersActivity).apply {
                text = row.status
                textSize = 11.5f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (isOk) Color.parseColor("#166534") else Color.parseColor("#92400E"))
                background = badgeBg
                setPadding(dp(10), dp(4), dp(10), dp(4))
            })
            topRow.addView(TextView(this@OrdersActivity).apply {
                text = row.dateStr
                textSize = 12f
                setTextColor(Color.parseColor("#64748B"))
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(topRow)

            addView(TextView(this@OrdersActivity).apply {
                text = row.summary
                textSize = 14.5f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.parseColor("#0F172A"))
                setPadding(0, dp(10), 0, dp(6))
            })

            val bottomRow = LinearLayout(this@OrdersActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            bottomRow.addView(TextView(this@OrdersActivity).apply {
                text = String.format(Locale.US, "%.2f", row.totalTry) + " ₺"
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.parseColor("#E07A22"))
            })
            bottomRow.addView(TextView(this@OrdersActivity).apply {
                text = "Detayı Gör ->"
                textSize = 12.5f
                setTextColor(Color.parseColor("#1D3557"))
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(bottomRow)

            setOnClickListener {
                AlertDialog.Builder(this@OrdersActivity)
                    .setTitle("Sipariş Detayı")
                    .setMessage(row.rawDump)
                    .setPositiveButton("Kapat", null)
                    .show()
            }
        }
    }

    private fun emptyCard(message: String, density: Float): View = TextView(this).apply {
        fun dp(v: Int) = (v * density).toInt()
        text = message
        setTextColor(Color.parseColor("#475569"))
        textSize = 14f
        setPadding(dp(18), dp(24), dp(18), dp(24))
    }
}
