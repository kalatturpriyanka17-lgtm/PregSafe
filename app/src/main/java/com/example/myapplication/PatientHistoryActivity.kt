package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class PatientHistoryActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_patient_history)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            finish()
        }

        setupPatientList()
    }

    override fun onResume() {
        super.onResume()
        setupPatientList()
    }

    private fun setupPatientList() {
        val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
        val doctorUsername = sharedPref.getString("username", "") ?: ""

        if (doctorUsername.isEmpty()) {
            Toast.makeText(this, "Session expired, please login again", Toast.LENGTH_SHORT).show()
            return
        }

        RetrofitClient.apiService.getDoctorPatients(doctorUsername).enqueue(object : retrofit2.Callback<ApiResponse> {
            override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val patients = response.body()?.patients ?: emptyList()
                    populatePatientList(patients)
                } else {
                    Toast.makeText(this@PatientHistoryActivity, "Failed to load patients", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                Toast.makeText(this@PatientHistoryActivity, "Network error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun populatePatientList(patients: List<Map<String, Any>>) {
        val container = findViewById<LinearLayout>(R.id.patient_list_container)
        container.removeAllViews()

        val inflater = LayoutInflater.from(this)
        for (patient in patients) {
            val itemView = inflater.inflate(R.layout.item_patient_history, container, false)
            val patientName = patient["full_name"]?.toString() ?: "N/A"
            itemView.findViewById<TextView>(R.id.tv_patient_name).text = patientName
            
            itemView.setOnClickListener {
                val intent = Intent(this, EditPatientActivity::class.java)
                intent.putExtra("PATIENT_ID", patient["id"]?.toString() ?: "")
                intent.putExtra("PATIENT_NAME", patientName)
                intent.putExtra("PATIENT_ID_CODE", patient["patient_id_code"]?.toString() ?: "")
                intent.putExtra("PREGNANCY_WEEK", patient["pregnancy_week"]?.toString() ?: "")
                intent.putExtra("MOBILE", patient["mobile_number"]?.toString() ?: "")
                intent.putExtra("EMAIL", patient["email"]?.toString() ?: "")
                intent.putExtra("HEALTH_ISSUES", patient["health_issues"]?.toString() ?: "")
                intent.putExtra("USERNAME", patient["username"]?.toString() ?: "")
                startActivity(intent)
            }
            
            container.addView(itemView)
        }
        
        if (patients.isEmpty()) {
            val noDataText = TextView(this)
            noDataText.text = "No patients added yet"
            noDataText.textAlignment = TextView.TEXT_ALIGNMENT_CENTER
            noDataText.setPadding(0, 50, 0, 0)
            container.addView(noDataText)
        }
    }
}
