package com.cepraf.ai.utils

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AccountOrderHelper {
    private val db by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }
    fun loadUserOrders(uid: String, onResult: (List<String>) -> Unit) {
        db.collection("orders").whereEqualTo("userId", uid).get()
            .addOnSuccessListener { snap ->
                val fmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr"))
                onResult(snap.documents.map { d ->
                    val st = d.getString("status") ?: "Beklemede"
                    val tot = d.getDouble("totalTry") ?: 0.0
                    val sum = d.getString("itemsSummary") ?: "Sipariş"
                    val ts = d.getLong("timestamp") ?: 0L
                    "[$st] ${if (ts > 0L) fmt.format(Date(ts)) else "-"} — %.2f ₺ | $sum".format(tot)
                })
            }.addOnFailureListener { onResult(emptyList()) }
    }
    fun updateProfile(uid: String, fullName: String, newEmail: String, onDone: (Boolean, String) -> Unit) {
        val u = auth.currentUser
        db.collection("users").document(uid).set(mapOf("fullName" to fullName.trim(), "email" to newEmail.trim()), SetOptions.merge())
            .addOnSuccessListener {
                if (u != null && newEmail.isNotBlank() && newEmail != u.email) {
                    u.verifyBeforeUpdateEmail(newEmail.trim())
                        .addOnSuccessListener { onDone(true, "Güncellendi; doğrulama maili gönderildi.") }
                        .addOnFailureListener { e -> onDone(true, "Kaydedildi: ${e.message}") }
                } else onDone(true, "Profil güncellendi.")
            }.addOnFailureListener { e -> onDone(false, e.message ?: "Hata") }
    }
    fun sendPasswordReset(email: String, onDone: (Boolean, String) -> Unit) {
        auth.sendPasswordResetEmail(email.trim())
            .addOnSuccessListener { onDone(true, "Şifre sıfırlama maili gönderildi.") }
            .addOnFailureListener { e -> onDone(false, e.message ?: "Hata") }
    }
    fun deactivateAccount(uid: String, onDone: (Boolean, String) -> Unit) {
        db.collection("users").document(uid).set(mapOf("isActive" to false), SetOptions.merge())
            .addOnSuccessListener { auth.signOut(); onDone(true, "Hesap pasifleştirildi.") }
            .addOnFailureListener { e -> onDone(false, e.message ?: "Hata") }
    }
}
