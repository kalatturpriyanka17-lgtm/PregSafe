package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class PatientHomeFragment : Fragment() {
    private lateinit var tvPatientName: TextView
    private lateinit var tvHealthTitle: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_patient_home, container, false)

        // Initialize views
        tvPatientName = view.findViewById(R.id.tv_patient_name)
        tvHealthTitle = view.findViewById(R.id.tv_health_title)

        // Load fresh data from server
        loadPatientData()
        loadHealthStatus()

        view.findViewById<View>(R.id.card_anaemia).setOnClickListener {
            (activity as? PatientDashboardActivity)?.loadFragment(AnaemiaCheckFragment())
        }

        view.findViewById<View>(R.id.card_hypertension).setOnClickListener {
            (activity as? PatientDashboardActivity)?.loadFragment(HypertensionCheckFragment())
        }

        view.findViewById<View>(R.id.card_fetal_growth)?.setOnClickListener {
            (activity as? PatientDashboardActivity)?.loadFragment(FetalGrowthCheckFragment())
        }

        val btnNotifications = view.findViewById<View>(R.id.btn_notifications)
        btnNotifications.setOnClickListener {
            (activity as? PatientDashboardActivity)?.loadFragment(PatientAlertsFragment())
        }

        checkNewAlerts(view)

        return view
    }

    override fun onResume() {
        super.onResume()
        loadPatientData()
        loadHealthStatus()
        view?.let { checkNewAlerts(it) }
    }

    private fun loadPatientData() {
        val sharedPref = requireActivity().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""

        if (username.isEmpty()) return

        // Fetch fresh data from backend
        RetrofitClient.apiService.getPatientProfile(username).enqueue(object : retrofit2.Callback<ApiResponse> {
            override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val patient = response.body()?.patient
                    patient?.let {
                        val fullName = it["full_name"]?.toString() ?: "Guest"
                        
                        // Update SharedPreferences
                        val editor = sharedPref.edit()
                        editor.putString("full_name", fullName)
                        editor.putString("email", it["email"]?.toString() ?: "N/A")
                        editor.putString("patient_id_code", it["patient_id_code"]?.toString() ?: "N/A")
                        editor.putString("pregnancy_week", it["pregnancy_week"]?.toString() ?: "0")
                        editor.putString("mobile_number", it["mobile_number"]?.toString() ?: "N/A")
                        editor.putString("health_issues", it["health_issues"]?.toString() ?: "")
                        editor.apply()

                        updateUI(fullName)
                    }
                } else {
                    // Fallback to SharedPreferences
                    val cachedName = sharedPref.getString("full_name", "Guest") ?: "Guest"
                    updateUI(cachedName)
                }
            }

            override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                // Fallback to SharedPreferences
                val cachedName = sharedPref.getString("full_name", "Guest") ?: "Guest"
                updateUI(cachedName)
            }
        })
    }

    private fun updateUI(patientName: String) {
        // Extract first name
        val firstName = patientName.split(" ").firstOrNull() ?: patientName
        
        tvPatientName.text = "Good Morning, $patientName"
        tvHealthTitle.text = "$firstName's Health"
    }

    private fun loadHealthStatus() {
        val sharedPref = requireActivity().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""
        if (username.isEmpty()) return

        // 1. Anaemia
        RetrofitClient.apiService.getAnaemiaHistory(username).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                val history = response.body()?.anaemia_history
                if (!history.isNullOrEmpty()) {
                    val latest = history.first()
                    val severity = latest["severity"]?.toString() ?: "Normal"
                    val hb = (latest["hb_level"] as? Number)?.toFloat() ?: 0f
                    val date = latest["created_at"]?.toString() ?: ""
                    
                    updateHealthRow(R.id.tv_anaemia_status, R.id.tv_anaemia_last_checked, severity, date)
                    updateQuickCheck(R.id.status_a, R.id.last_a, severity, "Last: ${hb} g/dL")
                }
            }
            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {}
        })

        // 2. Hypertension
        RetrofitClient.apiService.getHypertensionHistory(username).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                val history = response.body()?.history // Hypertension history uses "history" field in ApiResponse
                if (!history.isNullOrEmpty()) {
                    val latest = history.first()
                    val severity = latest["severity"]?.toString() ?: "Normal"
                    val sys = (latest["systolic"] as? Number)?.toInt() ?: 0
                    val dia = (latest["diastolic"] as? Number)?.toInt() ?: 0
                    val date = latest["created_at"]?.toString() ?: ""
                    
                    updateHealthRow(R.id.tv_hypertension_status, R.id.tv_hypertension_last_checked, severity, date)
                    updateQuickCheck(R.id.status_h, R.id.last_h, severity, "Last: $sys/$dia")
                }
            }
            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {}
        })

        // 3. Fetal Growth
        RetrofitClient.apiService.getFetalGrowthHistory(username).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                val history = response.body()?.history
                if (!history.isNullOrEmpty()) {
                    val latest = history.first()
                    val severity = latest["severity"]?.toString() ?: "Normal"
                    val ga = (latest["gestational_age"] as? Number)?.toInt() ?: 0
                    val date = latest["created_at"]?.toString() ?: ""
                    
                    updateHealthRow(R.id.tv_fetal_growth_status, R.id.tv_fetal_growth_last_checked, severity, date)
                    updateQuickCheck(R.id.status_f, R.id.last_f, severity, "Last: $ga Weeks")
                }
            }
            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {}
        })
    }

    private fun updateHealthRow(statusId: Int, dateId: Int, severity: String, dateStr: String) {
        val view = view ?: return
        val tvStatus = view.findViewById<TextView>(statusId)
        val tvDate = view.findViewById<TextView>(dateId)
        
        tvStatus.text = severity
        tvDate.text = getRelativeTime(dateStr)
        
        // Update color
        when {
            severity.contains("Normal", true) -> {
                tvStatus.setTextColor(0xFF27AE60.toInt())
                tvStatus.setBackgroundResource(R.drawable.bg_status_normal)
            }
            severity.contains("Mild", true) || severity.contains("Elevated", true) || 
            severity.contains("IUGR", true) || severity.contains("Gestational", true) || 
            severity.contains("Chronic", true) -> {
                tvStatus.setTextColor(0xFFF2994A.toInt())
                tvStatus.setBackgroundResource(R.drawable.bg_status_mild)
            }
            else -> {
                tvStatus.setTextColor(0xFFEB5757.toInt())
                tvStatus.setBackgroundResource(R.drawable.bg_status_severe)
            }
        }
    }

    private fun updateQuickCheck(statusId: Int, lastValId: Int, severity: String, lastVal: String) {
        val view = view ?: return
        val tvStatus = view.findViewById<TextView>(statusId)
        val tvLast = view.findViewById<TextView>(lastValId)
        
        tvStatus.text = severity
        tvLast.text = lastVal
        
        when {
            severity.contains("Normal", true) -> {
                tvStatus.setTextColor(0xFF27AE60.toInt())
            }
            severity.contains("Mild", true) || severity.contains("Elevated", true) || 
            severity.contains("IUGR", true) || severity.contains("Gestational", true) || 
            severity.contains("Chronic", true) -> {
                tvStatus.setTextColor(0xFFF2994A.toInt())
            }
            else -> {
                tvStatus.setTextColor(0xFFEB5757.toInt())
            }
        }
    }

    private fun checkNewAlerts(view: View) {
        val sharedPref = requireActivity().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""
        if (username.isEmpty()) return

        val badge = view.findViewById<View>(R.id.notification_badge)

        RetrofitClient.apiService.getUnreadPatientAlerts(username).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val unreadCount = response.body()?.unread_count ?: 0
                    if (unreadCount > 0) {
                        badge.visibility = View.VISIBLE
                    } else {
                        badge.visibility = View.GONE
                    }
                }
            }
            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {}
        })
    }

    private fun getRelativeTime(dateStr: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val date = sdf.parse(dateStr) ?: return dateStr
            val now = Date()
            val diff = now.time - date.time
            
            val days = TimeUnit.MILLISECONDS.toDays(diff)
            when {
                days == 0L -> "Today"
                days == 1L -> "Yesterday"
                days < 7L -> "$days days ago"
                else -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(date)
            }
        } catch (e: Exception) {
            dateStr
        }
    }
}
