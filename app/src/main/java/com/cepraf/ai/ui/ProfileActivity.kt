package com.cepraf.ai.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.cepraf.ai.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)
        com.cepraf.ai.utils.CepRafFeatureHook.attachProfile(this)

        val user = auth.currentUser ?: return
        val etName = findViewById<EditText>(R.id.etProfileName)
        val etEmail = findViewById<EditText>(R.id.etProfileEmail)

        db.collection("users").document(user.uid).get().addOnSuccessListener { doc ->
            etName.setText(doc.getString("fullName") ?: "")
            etEmail.setText(doc.getString("email") ?: user.email)
        }

        findViewById<Button>(R.id.btnUpdateProfile).setOnClickListener {
            val newName = etName.text.toString().trim()
            val newEmail = etEmail.text.toString().trim()

            db.collection("users").document(user.uid)
                .update(mapOf("fullName" to newName, "email" to newEmail))
                .addOnSuccessListener {
                    if (newEmail.isNotEmpty() && newEmail != user.email) {
                        @Suppress("DEPRECATION")
                        user.updateEmail(newEmail)
                    }
                    Toast.makeText(this, "Profil güncellendi.", Toast.LENGTH_SHORT).show()
                }
        }

        findViewById<Button>(R.id.btnResetPassProfile).setOnClickListener {
            val email = user.email ?: return@setOnClickListener
            auth.sendPasswordResetEmail(email).addOnSuccessListener {
                Toast.makeText(this, "Şifre sıfırlama maili gönderildi.", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnDeactivateAccount).setOnClickListener {
            db.collection("users").document(user.uid).update("isActive", false)
                .addOnSuccessListener {
                    Toast.makeText(this, "Hesabınız pasifleştirildi.", Toast.LENGTH_SHORT).show()
                    auth.signOut()
                    startActivity(Intent(this, LoginActivity::class.java))
                    finishAffinity()
                }
        }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finishAffinity()
        }
    }
}
