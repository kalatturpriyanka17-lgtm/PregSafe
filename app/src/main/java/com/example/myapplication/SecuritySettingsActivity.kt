package com.example.myapplication

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class SecuritySettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_security_settings)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            finish()
        }

        findViewById<Button>(R.id.btn_update).setOnClickListener {
            val currentPass = findViewById<EditText>(R.id.et_current_password).text.toString().trim()
            val newUsername = findViewById<EditText>(R.id.et_new_username).text.toString().trim()
            val newPass = findViewById<EditText>(R.id.et_new_password).text.toString().trim()
            val confirmPass = findViewById<EditText>(R.id.et_confirm_password).text.toString().trim()

            if (currentPass.isEmpty() || newUsername.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            } else if (newPass != confirmPass) {
                Toast.makeText(this, "New passwords do not match", Toast.LENGTH_SHORT).show()
            } else {
                updateCredentials(currentPass, newUsername, newPass)
            }
        }
    }

    private fun updateCredentials(currentPass: String, newUsername: String, newPass: String) {
        val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""

        if (username.isEmpty()) {
            Toast.makeText(this, "User session expired. Please login again.", Toast.LENGTH_SHORT).show()
            return
        }

        RetrofitClient.apiService.updateCredentials(username, currentPass, newUsername, newPass)
            .enqueue(object : retrofit2.Callback<ApiResponse> {
                override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        if (apiResponse != null && apiResponse.status == "success") {
                            Toast.makeText(this@SecuritySettingsActivity, apiResponse.message, Toast.LENGTH_LONG).show()
                            
                            // Update local username in preferences
                            val editor = sharedPref.edit()
                            editor.putString("username", newUsername)
                            editor.apply()
                            
                            finish()
                        } else {
                            Toast.makeText(this@SecuritySettingsActivity, apiResponse?.message ?: "Update Failed", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(this@SecuritySettingsActivity, "Server Error: ${response.code()}", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                    Toast.makeText(this@SecuritySettingsActivity, "Network Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }
}
