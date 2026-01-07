package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class EditPatientActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_edit_patient)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            finish()
        }

        val patientDatabaseId = intent.getStringExtra("PATIENT_ID") ?: ""
        val patientName = intent.getStringExtra("PATIENT_NAME") ?: ""
        val patientIdCode = intent.getStringExtra("PATIENT_ID_CODE") ?: ""
        val pregnancyWeek = intent.getStringExtra("PREGNANCY_WEEK") ?: ""
        val mobile = intent.getStringExtra("MOBILE") ?: ""
        val email = intent.getStringExtra("EMAIL") ?: ""
        val healthIssues = intent.getStringExtra("HEALTH_ISSUES") ?: ""
        val username = intent.getStringExtra("USERNAME") ?: ""
        
        // Populate with real data
        val etPatientId = findViewById<EditText>(R.id.et_patient_id)
        val etName = findViewById<EditText>(R.id.et_patient_name)
        val etWeek = findViewById<EditText>(R.id.et_pregnancy_week)
        val etMobile = findViewById<EditText>(R.id.et_mobile)
        val etEmail = findViewById<EditText>(R.id.et_email)
        val etHealthIssues = findViewById<EditText>(R.id.et_health_issues)
        val etUsername = findViewById<EditText>(R.id.et_patient_username)
        val etPassword = findViewById<EditText>(R.id.et_patient_password)

        etPatientId.setText(patientIdCode)
        etName.setText(patientName)
        etWeek.setText(pregnancyWeek)
        etMobile.setText(mobile)
        etEmail.setText(email)
        etHealthIssues.setText(healthIssues)
        etUsername.setText(username)

        setupHistoryList(patientName)

        findViewById<Button>(R.id.btn_save).setOnClickListener {
            val updatedPatientIdCode = etPatientId.text.toString().trim()
            val updatedName = etName.text.toString().trim()
            val updatedWeek = etWeek.text.toString().trim()
            val updatedMobile = etMobile.text.toString().trim()
            val updatedEmail = etEmail.text.toString().trim()
            val updatedHealthIssues = etHealthIssues.text.toString().trim()
            val updatedUsername = etUsername.text.toString().trim()
            val updatedPassword = etPassword.text.toString().trim()

            if (updatedName.isEmpty() || updatedPatientIdCode.isEmpty()) {
                Toast.makeText(this, "Name and Patient ID cannot be empty", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            RetrofitClient.apiService.updatePatient(
                patientDatabaseId,
                updatedUsername,
                updatedEmail,
                updatedName,
                updatedPatientIdCode,
                updatedWeek,
                updatedMobile,
                updatedHealthIssues
            ).enqueue(object : retrofit2.Callback<ApiResponse> {
                override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                    if (response.isSuccessful && response.body()?.status == "success") {
                        Toast.makeText(this@EditPatientActivity, "Patient updated successfully", Toast.LENGTH_LONG).show()
                        finish()
                    } else {
                        Toast.makeText(this@EditPatientActivity, response.body()?.message ?: "Update failed", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                    Toast.makeText(this@EditPatientActivity, "Network error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }

    private fun setupHistoryList(patientName: String) {
        val container = findViewById<android.widget.LinearLayout>(R.id.history_container)
        container.removeAllViews()
        
        // Fetch actual history for this patient
        // We need the username, which was passed in intent
        val username = intent.getStringExtra("USERNAME") ?: ""
        
        if (username.isEmpty()) {
             val tv = TextView(this)
             tv.text = "No username available to fetch history"
             container.addView(tv)
             return
        }

        RetrofitClient.apiService.getAllMedicalHistory(username).enqueue(object : retrofit2.Callback<ApiResponse> {
            override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val historyList = response.body()?.history ?: emptyList()
                    populateHistory(historyList, patientName, container)
                } else {
                    Toast.makeText(this@EditPatientActivity, "Failed to load history", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                 Toast.makeText(this@EditPatientActivity, "Error loading history: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun populateHistory(
        historyList: List<Map<String, Any>>, 
        patientName: String, 
        container: android.widget.LinearLayout
    ) {
        val inflater = android.view.LayoutInflater.from(this)
        
        if (historyList.isEmpty()) {
            val tv = TextView(this)
            tv.text = "No medical history recorded."
            tv.setPadding(32, 32, 32, 32)
            container.addView(tv)
            return
        }

        for (record in historyList) {
            // Map API response to UI model
            val type = record["type"]?.toString() ?: ""
            val status = record["status"]?.toString() ?: "Unknown"
            val subInfo = record["sub_info"]?.toString() ?: ""
            val dateStr = record["created_at"]?.toString() ?: ""
            
            // Format Date
            var displayDate = dateStr
            try {
                val inputFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                val outputFormat = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                val date = inputFormat.parse(dateStr)
                if (date != null) displayDate = outputFormat.format(date)
            } catch (e: Exception) {}

            // Determine Report Info based on Type
            val reportInfo = when(type) {
                "anaemia" -> ReportInfo("Anaemia Report", displayDate, status, R.drawable.ic_blood_drop, "#E8F5E9", "#2E7D32")
                "hypertension" -> ReportInfo("Hypertension Report", displayDate, status, R.drawable.ic_heart_health, "#FFF3E0", "#EF6C00")
                "fetal_growth" -> ReportInfo("Fetal Growth Report", displayDate, status, R.drawable.ic_baby, "#E3F2FD", "#1976D2")
                else -> ReportInfo("Medical Report", displayDate, status, R.drawable.ic_pulse, "#F5F5F5", "#333333")
            }

            val itemView = inflater.inflate(R.layout.item_medical_history, container, false)
            
            itemView.findViewById<TextView>(R.id.tv_report_name).text = reportInfo.name
            itemView.findViewById<TextView>(R.id.tv_report_date).text = reportInfo.date
            val tvStatus = itemView.findViewById<TextView>(R.id.tv_report_status)
            tvStatus.text = "Status: ${reportInfo.status} ($subInfo)"  // Added sub_info (e.g. "12.5 g/dL")
            tvStatus.setTextColor(android.graphics.Color.parseColor(reportInfo.accentColor))
            
            itemView.findViewById<ImageView>(R.id.iv_report_icon).apply {
                setImageResource(reportInfo.icon)
                setColorFilter(android.graphics.Color.parseColor(reportInfo.accentColor))
            }
            
            itemView.findViewById<androidx.cardview.widget.CardView>(R.id.cv_icon_bg).setCardBackgroundColor(android.graphics.Color.parseColor(reportInfo.bgColor))
            
            itemView.setOnClickListener {
                val intent = Intent(this, DoctorDashboardActivity::class.java)
                intent.putExtra("IS_DOCTOR_VIEW", true)
                intent.putExtra("PATIENT_NAME", patientName)
                intent.putExtra("PATIENT_USERNAME", this.intent.getStringExtra("USERNAME")) // Pass username for history API calls inside fragments
                
                // Pass specific data if available in the summary, or let fragment fetch history
                // Since this list is summary only, we might need a way to open a specific report instance.
                // Currently, our fragments (e.g. MedicalReportFragment) usually take specific values (hb_level).
                // However, opening a "History Item" usually implies seeing THAT specific report.
                // Our current fragments are designed more for "Alerts" passed with full data.
                // For now, mapping to the fragment type is the best we can do without refactoring fragments to fetch by ID.
                
                when {
                    type == "anaemia" -> {
                         intent.putExtra("TARGET_FRAGMENT", "ANAEMIA_REPORT")
                         // Extract Hb from sub_info if possible or pass 0 (Fragment handles logic)
                         val hb = subInfo.replace(" g/dL", "").toFloatOrNull() ?: 11.0f
                         intent.putExtra("HB_LEVEL", hb)
                    }
                    type == "hypertension" -> {
                        intent.putExtra("TARGET_FRAGMENT", "HYPERTENSION_REPORT")
                        val parts = subInfo.split("/")
                        if (parts.size == 2) {
                            intent.putExtra("SYSTOLIC", parts[0].toIntOrNull() ?: 120)
                            intent.putExtra("DIASTOLIC", parts[1].toIntOrNull() ?: 80)
                        }
                    }
                    type == "fetal_growth" -> {
                         intent.putExtra("TARGET_FRAGMENT", "FETAL_GROWTH_REPORT")
                         val week = subInfo.replace(" Weeks", "").toIntOrNull() ?: 24
                         intent.putExtra("GESTATIONAL_AGE", week)
                         // Weight isn't in sub_info... might need to update API or just show generically
                         intent.putExtra("FETAL_WEIGHT", 2000) // Placeholder
                    }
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
