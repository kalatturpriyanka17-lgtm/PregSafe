package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MedicalHistoryActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_medical_history)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            finish()
        }

        setupHistoryList()
    }

    private fun setupHistoryList() {
        val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""

        if (username.isEmpty()) {
            Toast.makeText(this, "Session error: Username not found", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(this, "Loading history for $username...", Toast.LENGTH_SHORT).show()

        RetrofitClient.apiService.getAllMedicalHistory(username).enqueue(object : retrofit2.Callback<ApiResponse> {
            override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val history = response.body()?.history ?: emptyList()
                    populateHistoryList(history)
                } else {
                    findViewById<TextView>(R.id.subtitle).text = "No medical history found"
                }
            }

            override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                // Ignore failure/show empty
            }
        })
    }

    private fun populateHistoryList(history: List<Map<String, Any>>) {
        val container = findViewById<LinearLayout>(R.id.history_container)
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)

        if (history.isEmpty()) {
            findViewById<TextView>(R.id.subtitle).text = "No medical history recorded yet"
            return
        }

        for (record in history) {
            val type = record["type"]?.toString() ?: "anaemia"
            val status = record["status"]?.toString() ?: "Normal"
            val subInfo = record["sub_info"]?.toString() ?: ""
            val rawDate = record["created_at"]?.toString() ?: ""
            
            // Format date: "2024-10-24 14:30:00" -> "Oct 24, 2024"
            val formattedDate = try {
                val inputFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                val date = inputFormat.parse(rawDate)
                val outputFormat = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                outputFormat.format(date!!)
            } catch (e: Exception) { 
                // Try just date format
                try {
                    val inputFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    val date = inputFormat.parse(rawDate)
                    val outputFormat = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                    outputFormat.format(date!!)
                } catch (e2: Exception) {
                    rawDate 
                }
            }

            val itemView = inflater.inflate(R.layout.item_medical_history, container, false)
            
            val reportName = when(type) {
                "anaemia" -> "Anaemia Report"
                "hypertension" -> "Hypertension Report"
                "fetal_growth" -> "Fetal Growth Report"
                else -> "Medical Report"
            }

            val icon = when(type) {
                "anaemia" -> R.drawable.ic_blood_drop
                "hypertension" -> R.drawable.ic_heart_health
                "fetal_growth" -> R.drawable.ic_baby
                else -> R.drawable.ic_history
            }

            val bgColor = when(type) {
                "anaemia" -> "#E8F5E9" // Default green-ish for normal or yellow for mild
                "hypertension" -> "#FFF3E0" // Orange-ish
                "fetal_growth" -> "#E3F2FD" // Blue-ish
                else -> "#F5F7FA"
            }

            val accentColor = when {
                status.contains("Normal", true) -> "#2E7D32"
                status.contains("Mild", true) || status.contains("Gestational", true) || status.contains("Elevated", true) -> "#EF6C00"
                else -> "#C62828" // Severe
            }

            itemView.findViewById<TextView>(R.id.tv_report_name).text = reportName
            itemView.findViewById<TextView>(R.id.tv_report_date).text = formattedDate
            val tvStatus = itemView.findViewById<TextView>(R.id.tv_report_status)
            tvStatus.text = "Status: $status ($subInfo)"
            tvStatus.setTextColor(android.graphics.Color.parseColor(accentColor))
            
            itemView.findViewById<ImageView>(R.id.iv_report_icon).apply {
                setImageResource(icon)
                setColorFilter(android.graphics.Color.parseColor(accentColor))
            }
            
            itemView.findViewById<CardView>(R.id.cv_icon_bg).setCardBackgroundColor(android.graphics.Color.parseColor(bgColor))
            
            itemView.setOnClickListener {
                val intent = Intent(this, PatientDashboardActivity::class.java)
                when(type) {
                    "anaemia" -> intent.putExtra("TARGET_FRAGMENT", "ANAEMIA_REPORT")
                    "hypertension" -> intent.putExtra("TARGET_FRAGMENT", "HYPERTENSION_REPORT")
                    "fetal_growth" -> intent.putExtra("TARGET_FRAGMENT", "FETAL_GROWTH_REPORT")
                }
                startActivity(intent)
            }
            
            container.addView(itemView)
        }
    }

    data class ReportInfo(
        val name: String,
        val date: String,
        val status: String,
        val icon: Int,
        val bgColor: String,
        val accentColor: String
    )
}
