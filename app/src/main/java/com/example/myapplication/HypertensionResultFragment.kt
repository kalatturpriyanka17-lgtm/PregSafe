package com.example.myapplication

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import android.content.Context
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class HypertensionResultFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_hypertension_result, container, false)

        // UI references
        val cardStatus = view.findViewById<CardView>(R.id.card_status)
        val imgStatus = view.findViewById<ImageView>(R.id.img_status_icon)
        val tvStatusTitle = view.findViewById<TextView>(R.id.tv_status_title)
        val tvStatusSubtitle = view.findViewById<TextView>(R.id.tv_status_subtitle)
        val tvSystolic = view.findViewById<TextView>(R.id.tv_systolic_val)
        val tvDiastolic = view.findViewById<TextView>(R.id.tv_diastolic_val)
        val tvDiet = view.findViewById<TextView>(R.id.tv_diet_recommendation)
        val btnHome = view.findViewById<Button>(R.id.btn_view_report)
        val btnBack = view.findViewById<ImageView>(R.id.btn_back)

        // Get Data (In a real scenario, this would come from arguments or ViewModel)
        // For demonstration purposes based on the user's "Given Code" request, 
        // we will simulate values if not present, but ideally we'd pull these from arguments.
        // Let's default to a "Gestational Hypertension" case to show off the logic if no arg is passed.
        val systolic = arguments?.getInt("systolic") ?: 145
        val diastolic = arguments?.getInt("diastolic") ?: 95

        tvSystolic.text = systolic.toString()
        tvDiastolic.text = diastolic.toString()

        // Classification Logic from Python
        val status: String
        val colorCode: Int
        val subTitle: String
        val dietCare: String
        
        if (systolic < 90 || diastolic < 60) {
            status = "Low"
            colorCode = Color.parseColor("#3498DB") // Blue
            subTitle = "Blood pressure is below normal range"
            dietCare = "DIET CARE: Increase fluid intake and slightly increase salt (under medical advice). Prioritize small, frequent meals with complex carbs."
        } else if (systolic > 140 || diastolic > 90) {
            status = "High"
            colorCode = Color.parseColor("#E74C3C") // Red
            subTitle = "Elevated blood pressure detected"
            dietCare = "DIET CARE: Reduce salt intake (<5g/day). Avoid caffeine and processed foods. Prioritize leafy greens and potassium-rich foods."
        } else {
            status = "Normal"
            colorCode = Color.parseColor("#2ECC71") // Green
            subTitle = "Blood pressure within healthy range"
            dietCare = "DIET CARE: Maintain a balanced diet. Low sodium, high fiber, and regular hydration."
        }

        // Update UI
        tvStatusTitle.text = status
        tvStatusTitle.setTextColor(colorCode)
        tvStatusSubtitle.text = subTitle
        tvStatusSubtitle.setTextColor(colorCode)
        tvDiet.text = dietCare
        
        // Save to backend
        saveRecord(systolic, diastolic, status)
        
        imgStatus.setColorFilter(colorCode)
        cardStatus.setCardBackgroundColor(ColorUtils_lighten(colorCode, 0.9f))

        view.findViewById<Button>(R.id.btn_share_caretaker).setOnClickListener {
            val summary = WhatsAppShareHelper.buildHypertensionSummary(systolic, diastolic, status)
            WhatsAppShareHelper.shareReportToCaretaker(requireContext(), "Hypertension Result", summary)
        }

        btnHome.setOnClickListener {
             // Pass data to Medical Report
             val fragment = HypertensionMedicalReportFragment()
             val bundle = Bundle()
             // Pass all data from this fragment's arguments
             arguments?.let { bundle.putAll(it) }
             fragment.arguments = bundle
             (activity as? PatientDashboardActivity)?.loadFragment(fragment)
        }

        btnBack.setOnClickListener {
             (activity as? PatientDashboardActivity)?.loadFragment(PatientHomeFragment())
        }

        return view
    }

    private fun saveRecord(sys: Int, dia: Int, severity: String) {
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""
        
        if (username.isEmpty()) return

        RetrofitClient.apiService.saveHypertensionRecord(username, sys, dia, 0f, 0f, 0, "")
            .enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    if (response.isSuccessful && response.body()?.status == "success") {
                        Toast.makeText(requireContext(), "Hypertension report saved to history", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(requireContext(), "Failed to save hypertension report", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    Toast.makeText(requireContext(), "Network error while saving hypertension report", Toast.LENGTH_SHORT).show()
                }
            })
    }

    // Helper to lighten color for background (simple implementation)
    private fun ColorUtils_lighten(color: Int, fraction: Float): Int {
        val red = Color.red(color)
        val green = Color.green(color)
        val blue = Color.blue(color)
        
        val newRed = (red + (255 - red) * fraction).toInt()
        val newGreen = (green + (255 - green) * fraction).toInt()
        val newBlue = (blue + (255 - blue) * fraction).toInt()
        
        return Color.rgb(newRed, newGreen, newBlue)
    }
}
