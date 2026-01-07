package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val spinner: Spinner = findViewById(R.id.role_spinner)
        val roles = arrayOf("Admin", "Patient", "Doctor")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, roles)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter

        findViewById<android.widget.TextView>(R.id.tv_forgot_password).setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        findViewById<Button>(R.id.btn_login).setOnClickListener {
            val username = findViewById<EditText>(R.id.et_username).text.toString().trim()
            val password = findViewById<EditText>(R.id.et_password).text.toString().trim()
            val selectedRole = spinner.selectedItem.toString().lowercase()

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter all details", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Call API for Login
            RetrofitClient.apiService.login(username, password, selectedRole).enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        if (apiResponse != null && apiResponse.status == "success") {
                            Toast.makeText(this@LoginActivity, apiResponse.message, Toast.LENGTH_SHORT).show()
                            
                            // Save User details in SharedPreferences
                            val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
                            val editor = sharedPref.edit()
                            apiResponse.user?.let { user ->
                                editor.putString("user_id", user["id"]?.toString())
                                editor.putString("full_name", user["full_name"]?.toString())
                                editor.putString("email", user["email"]?.toString())
                                editor.putString("specialist", user["specialist"]?.toString())
                                editor.putString("experience", user["experience_years"]?.toString())
                                editor.putString("hospital", user["hospital_name"]?.toString())
                                editor.putString("role", user["role"]?.toString())
                                editor.putString("username", user["username"]?.toString())
                                editor.putString("patient_id_code", user["patient_id_code"]?.toString())
                                editor.putString("pregnancy_week", user["pregnancy_week"]?.toString())
                                editor.putString("profile_image", user["profile_image"]?.toString())
                                editor.apply()
                            }

                            // Get FCM Token and Update Server
                            com.google.firebase.messaging.FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                                if (!task.isSuccessful) {
                                    return@addOnCompleteListener
                                }
                                val token = task.result
                                val userRole = apiResponse.user?.get("role")?.toString() ?: selectedRole
                                val usernameRaw = apiResponse.user?.get("username")?.toString() ?: ""
                                
                                val finalUsername = if (usernameRaw.isNotEmpty()) usernameRaw else username

                                if (finalUsername.isNotEmpty()) {
                                    RetrofitClient.apiService.updateFcmToken(finalUsername, token).enqueue(object : Callback<ApiResponse> {
                                         override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                                             // Token synced silently
                                         }
                                         override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                                             // Ignore failure silently
                                         }
                                    })
                                }
                            }

                            val intent = when (selectedRole) {
                                "admin" -> Intent(this@LoginActivity, AdminDashboardActivity::class.java)
                                "doctor" -> Intent(this@LoginActivity, DoctorDashboardActivity::class.java)
                                "patient" -> Intent(this@LoginActivity, PatientDashboardActivity::class.java)
                                else -> Intent(this@LoginActivity, MainActivity::class.java)
                            }
                            startActivity(intent)
                            finish()
                        } else {
                            Toast.makeText(this@LoginActivity, apiResponse?.message ?: "Login Failed", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(this@LoginActivity, "Server Error: ${response.code()}", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    Toast.makeText(this@LoginActivity, "Network Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}
