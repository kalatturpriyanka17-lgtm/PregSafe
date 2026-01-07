package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class SymptomCheckActivity : AppCompatActivity() {

    private val selectedSymptoms = mutableSetOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_symptom_check)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            finish()
        }

        setupSymptomCards()

        findViewById<Button>(R.id.btn_check_status).setOnClickListener {
            if (selectedSymptoms.isEmpty()) {
                Toast.makeText(this, "Please select at least one symptom or 'None'", Toast.LENGTH_SHORT).show()
            } else {
                val hbLevel = intent.getFloatExtra("hb_level", 0f)
                val intent = Intent(this, AnaemiaAnalysisActivity::class.java)
                intent.putExtra("hb_level", hbLevel)
                startActivity(intent)
            }
        }
    }

    private fun setupSymptomCards() {
        val symptomIds = listOf(
            R.id.card_fatigue, R.id.card_pale_skin, R.id.card_irregular_heart,
            R.id.card_shortness_breath, R.id.card_dizziness, R.id.card_chest_pain,
            R.id.card_cold_hands, R.id.card_headaches
        )

        symptomIds.forEach { id ->
            val card = findViewById<MaterialCardView>(id)
            card.setOnClickListener {
                toggleSymptom(card, id)
            }
        }
    }

    private fun toggleSymptom(card: MaterialCardView, id: Int) {
        if (selectedSymptoms.contains(id)) {
            selectedSymptoms.remove(id)
            card.setCardBackgroundColor(ContextCompat.getColor(this, android.R.color.white))
            card.strokeColor = ContextCompat.getColor(this, android.R.color.transparent)
            card.strokeWidth = 0
        } else {
            selectedSymptoms.add(id)
            card.setCardBackgroundColor(0xFFFFF0F0.toInt()) // Light red tint for selected
            card.strokeColor = ContextCompat.getColor(this, R.color.primary_red) // Use a red color
            card.strokeWidth = 2
        }
    }
}
