package com.example.myapplication

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class EditDoctorActivity : AppCompatActivity() {
    private lateinit var etDoctorId: EditText
    private lateinit var etName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etUsername: EditText
    private lateinit var etHospital: EditText
    private lateinit var etSpecialist: EditText
    private lateinit var etExperience: EditText
    private lateinit var btnUpdate: Button

    private var doctorDatabaseId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_doctor)

        // Initialize views
        etDoctorId = findViewById(R.id.et_doctor_id)
        etName = findViewById(R.id.et_name)
        etEmail = findViewById(R.id.et_email)
        etUsername = findViewById(R.id.et_username)
        etHospital = findViewById(R.id.et_hospital)
        etSpecialist = findViewById(R.id.et_specialist)
        etExperience = findViewById(R.id.et_experience)
        btnUpdate = findViewById(R.id.btn_update)

        findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            finish()
        }

        // Get doctor details from intent
        doctorDatabaseId = intent.getStringExtra("doctor_database_id") ?: ""
        val doctorIdCode = intent.getStringExtra("doctor_id_code") ?: ""
        val fullName = intent.getStringExtra("full_name") ?: ""
        val email = intent.getStringExtra("email") ?: ""
        val username = intent.getStringExtra("username") ?: ""
        val hospital = intent.getStringExtra("hospital_name") ?: ""
        val specialist = intent.getStringExtra("specialist") ?: ""
        val experience = intent.getStringExtra("experience_years") ?: ""

        // Populate fields
        etDoctorId.setText(doctorIdCode)
        etName.setText(fullName)
        etEmail.setText(email)
        etUsername.setText(username)
        etHospital.setText(hospital)
        etSpecialist.setText(specialist)
        etExperience.setText(experience)

        btnUpdate.setOnClickListener {
            updateDoctor()
        }
    }

    private fun updateDoctor() {
        val doctorIdCode = etDoctorId.text.toString().trim()
        val fullName = etName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val username = etUsername.text.toString().trim()
        val hospital = etHospital.text.toString().trim()
        val specialist = etSpecialist.text.toString().trim()
        val experience = etExperience.text.toString().trim()

        if (doctorIdCode.isEmpty() || fullName.isEmpty() || email.isEmpty() || 
            username.isEmpty() || hospital.isEmpty() || specialist.isEmpty() || experience.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        // Call API to update doctor
        RetrofitClient.apiService.updateDoctor(
            doctorDatabaseId,
            username,
            email,
            fullName,
            doctorIdCode,
            hospital,
            specialist,
            experience
        ).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful) {
                    val apiResponse = response.body()
                    if (apiResponse?.status == "success") {
                        Toast.makeText(
                            this@EditDoctorActivity,
                            "Doctor updated successfully",
                            Toast.LENGTH_SHORT
                        ).show()
                        setResult(RESULT_OK)
                        finish()
                    } else {
                        Toast.makeText(
                            this@EditDoctorActivity,
                            apiResponse?.message ?: "Update failed",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    Toast.makeText(
                        this@EditDoctorActivity,
                        "Server error: ${response.code()}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                Toast.makeText(
                    this@EditDoctorActivity,
                    "Network error: ${t.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
    }
}
