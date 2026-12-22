package com.cepraf.ai.ui

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.cepraf.ai.R
import com.cepraf.ai.network.ApiClient
import kotlinx.coroutines.launch

class AiAssistantActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ai_assistant)

        val etPrompt = findViewById<EditText>(R.id.etAiPrompt)
        val btnAsk = findViewById<Button>(R.id.btnAskAi)
        val tvResponse = findViewById<TextView>(R.id.tvAiResponse)

        btnAsk.setOnClickListener {
            val q = etPrompt.text.toString().trim()
            if (q.isEmpty()) return@setOnClickListener

            tvResponse.text = "Yapay zeka düşünüyor..."
            btnAsk.isEnabled = false

            lifecycleScope.launch {
                val prompt = "Sen CepRaf AI adlı bir kitap uygulamasının asistanısın. Türkçe ve kısa madde işaretleriyle yanıt ver: $q"
                val answer = ApiClient.askGemini(prompt)
                tvResponse.text = answer
                btnAsk.isEnabled = true
            }
        }
    }
}