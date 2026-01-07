package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class HomeFragment : Fragment() {
    
    private lateinit var tvDoctorName: TextView
    
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_home, container, false)

        // Initialize views
        tvDoctorName = view.findViewById(R.id.tv_doctor_name)

        // Load fresh doctor data from server
        loadDoctorData()

        checkNewReports(view, inflater)

        return view
    }
    
    override fun onResume() {
        super.onResume()
        // Reload doctor data when fragment resumes
        loadDoctorData()
    }
    
    private fun loadDoctorData() {
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""

        if (username.isEmpty()) {
            // If no username, show cached data
            displayCachedData()
            return
        }

        // Fetch fresh data from server
        RetrofitClient.apiService.getDoctorProfile(username).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val doctor = response.body()?.doctor
                    if (doctor != null) {
                        // Update SharedPreferences with fresh data
                        val editor = sharedPref.edit()
                        editor.putString("full_name", doctor["full_name"]?.toString() ?: "N/A")
                        editor.putString("email", doctor["email"]?.toString() ?: "N/A")
                        editor.putString("specialist", doctor["specialist"]?.toString() ?: "N/A")
                        editor.putString("experience", doctor["experience_years"]?.toString() ?: "0")
                        editor.putString("hospital", doctor["hospital_name"]?.toString() ?: "N/A")
                        editor.apply()

                        // Display the updated data
                        displayDoctorData(doctor)
                    }
                } else {
                    // If API fails, show cached data
                    displayCachedData()
                }
            }

            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                // If network fails, show cached data
                displayCachedData()
            }
        })
    }

    private fun displayDoctorData(doctor: Map<String, Any>) {
        tvDoctorName.text = doctor["full_name"]?.toString() ?: "Dr. K Priyanka"
    }

    private fun displayCachedData() {
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        tvDoctorName.text = sharedPref.getString("full_name", "Dr. K Priyanka")
    }
    
    private fun checkNewReports(view: View, inflater: LayoutInflater) {
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: return
        val role = sharedPref.getString("role", "") ?: ""

        // Debug Toast

        // Only fetch alerts if logged in as a doctor
        if (role == "doctor" || role == "admin") { // Allow admin to see alerts too for debugging
            val rvAnaemia = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rv_anaemia_alerts)
            val rvHypertension = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rv_hypertension_alerts)
            val rvFetalGrowth = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rv_fetal_growth)
            
            rvAnaemia.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(context)
            rvHypertension.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(context)
            rvFetalGrowth.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(context)

            RetrofitClient.apiService.getDoctorAlerts(username).enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    if (response.isSuccessful && response.body()?.status == "success") {
                        val allAlerts = response.body()?.alerts ?: emptyList()
                        
                        if (allAlerts.isNotEmpty()) {
                            val anaemiaAlerts = allAlerts.filter { it["alert_type"]?.toString()?.contains("Anaemia") == true }
                            val hypertensionAlerts = allAlerts.filter { it["alert_type"]?.toString()?.contains("Hypertension") == true }
                            val fetalGrowthAlerts = allAlerts.filter { it["alert_type"]?.toString()?.contains("Fetal Growth") == true }
                            val replyAlerts = allAlerts.filter { it["alert_type"]?.toString() == "query_reply" }

                            // Setup Anaemia Alerts
                            rvAnaemia.adapter = DoctorAlertAdapter(anaemiaAlerts + replyAlerts) { alertData ->
                                openAlertReport(alertData)
                            }

                            // Setup Hypertension Alerts
                            rvHypertension.adapter = DoctorAlertAdapter(hypertensionAlerts) { alertData ->
                                openAlertReport(alertData)
                            }

                            // Setup Fetal Growth Alerts
                            rvFetalGrowth.adapter = DoctorAlertAdapter(fetalGrowthAlerts) { alertData ->
                                openAlertReport(alertData)
                            }
                            
                            // Update Summary Count - show ONLY UNREAD reports
                            val unreadAnaemia = anaemiaAlerts.filter { (it["is_read"] as? Number)?.toInt() ?: 0 == 0 }.size
                            val unreadHypertension = hypertensionAlerts.filter { (it["is_read"] as? Number)?.toInt() ?: 0 == 0 }.size
                            val unreadFetalGrowth = fetalGrowthAlerts.filter { (it["is_read"] as? Number)?.toInt() ?: 0 == 0 }.size
                            val unreadReplies = replyAlerts.filter { (it["is_read"] as? Number)?.toInt() ?: 0 == 0 }.size
                            
                            val totalUnread = unreadAnaemia + unreadHypertension + unreadFetalGrowth + unreadReplies
                            view.findViewById<TextView>(R.id.tv_reports_count)?.text = totalUnread.toString()
                        }
                    }
                }
                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    // Fail silently
                }
            })
        }
    }

    private fun openAlertReport(alertData: Map<String, Any>) {
        val alertType = alertData["alert_type"]?.toString()?.trim() ?: ""
        
        // DEBUG: Show exactly what type was clicked
        Toast.makeText(context, "Clicked Alert Type: '$alertType'", Toast.LENGTH_LONG).show()

        // Mark as read immediately on click
        val alertId = (alertData["id"] as? Number)?.toInt() ?: -1
        if (alertId != -1) {
            RetrofitClient.apiService.markAlertRead(alertId).enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {}
                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {}
            })
        }

        val bundle = Bundle()
        bundle.putInt("alert_id", alertId) // Pass ID for closing/deleting later
        bundle.putString("patient_name", alertData["patient_name"]?.toString())
        bundle.putString("patient_id", alertData["patient_id"]?.toString())
        bundle.putString("patient_username", alertData["patient_username"]?.toString())
        bundle.putBoolean("is_doctor_view", true)

        val fragment: Fragment = if (alertType.equals("query_reply", ignoreCase = true)) {
            val frag = PatientReplyDetailFragment()
            bundle.putString("message", alertData["alert_message"]?.toString())
            bundle.putString("timestamp", alertData["timestamp"]?.toString())
            bundle.putString("patient_username", alertData["patient_username"]?.toString())
            frag.arguments = bundle
            frag
        } else if (alertType.contains("Hypertension")) {
            val frag = HypertensionMedicalReportFragment()
            bundle.putInt("systolic", (alertData["systolic"] as? Number)?.toInt() ?: 0)
            bundle.putInt("diastolic", (alertData["diastolic"] as? Number)?.toInt() ?: 0)
            frag.arguments = bundle
            frag
        } else if (alertType.contains("Fetal Growth")) {
            val frag = FetalGrowthMedicalReportFragment()
            bundle.putInt("fetal_weight", (alertData["fetal_weight"] as? Number)?.toInt() ?: 0)
            val weekVal = (alertData["pregnancy_week"] as? Number)?.toInt() 
                ?: alertData["pregnancy_week"]?.toString()?.toDoubleOrNull()?.toInt() 
                ?: 0
            bundle.putInt("gestational_age", weekVal)
            frag.arguments = bundle
            frag
        } else {
            Toast.makeText(context, "Defaulting to Medical Report. Type: $alertType", Toast.LENGTH_SHORT).show()
            val frag = MedicalReportFragment()
            bundle.putFloat("hb_level", (alertData["hb_level"] as? Number)?.toFloat() ?: 0f)
            bundle.putFloat("red_pixel", (alertData["red_pixel"] as? Number)?.toFloat() ?: 0f)
            bundle.putFloat("green_pixel", (alertData["green_pixel"] as? Number)?.toFloat() ?: 0f)
            bundle.putFloat("blue_pixel", (alertData["blue_pixel"] as? Number)?.toFloat() ?: 0f)
            frag.arguments = bundle
            frag
        }
        
        (activity as? DoctorDashboardActivity)?.loadDetailFragment(fragment)
    }
}
