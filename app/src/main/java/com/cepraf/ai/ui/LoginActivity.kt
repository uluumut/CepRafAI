package com.cepraf.ai.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.cepraf.ai.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val btnGoRegister = findViewById<Button>(R.id.btnGoRegister)
        val tvForgot = findViewById<TextView>(R.id.tvForgotPassword)

        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val pass = etPassword.text.toString().trim()
            if (email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "E-posta ve şifre giriniz.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.signInWithEmailAndPassword(email, pass)
                .addOnSuccessListener { res ->
                    val uid = res.user?.uid ?: return@addOnSuccessListener
                    db.collection("users").document(uid).get()
                        .addOnSuccessListener { doc ->
                            val isActive = doc.getBoolean("isActive") ?: true
                            if (!isActive) {
                                Toast.makeText(this, "Hesabınız pasifleştirilmiştir.", Toast.LENGTH_LONG).show()
                                auth.signOut()
                                return@addOnSuccessListener
                            }
                            val role = doc.getString("role") ?: "USER"
                            val target = if (role == "ADMIN") AdminActivity::class.java else HomeActivity::class.java
                            startActivity(Intent(this, target))
                            finish()
                        }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Giriş başarısız: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                }
        }

        tvForgot.setOnClickListener {
            val email = etEmail.text.toString().trim()
            if (email.isEmpty()) {
                Toast.makeText(this, "Şifre sıfırlamak için önce e-postanızı yazın.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            auth.sendPasswordResetEmail(email)
                .addOnSuccessListener { Toast.makeText(this, "Sıfırlama bağlantısı gönderildi.", Toast.LENGTH_SHORT).show() }
                .addOnFailureListener { Toast.makeText(this, "Hata: ${it.localizedMessage}", Toast.LENGTH_SHORT).show() }
        }

        btnGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }
}