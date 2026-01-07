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
import kotlin.random.Random
import android.content.Context

class FetalGrowthResultFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_fetal_growth_result, container, false)

        val gestationalAge = arguments?.getInt("gestational_age") ?: 24
        val fetalWeight = arguments?.getInt("fetal_weight") ?: 600

        view.findViewById<View>(R.id.btn_back).setOnClickListener {
            (activity as? PatientDashboardActivity)?.loadFragment(PatientHomeFragment())
        }

        view.findViewById<View>(R.id.btn_share_caretaker).setOnClickListener {
            val classification = classifyFetalGrowth(fetalWeight, gestationalAge)
            val summary = WhatsAppShareHelper.buildFetalGrowthSummary(gestationalAge, fetalWeight, classification)
            WhatsAppShareHelper.shareReportToCaretaker(requireContext(), "Fetal Growth Result", summary)
        }

        view.findViewById<View>(R.id.btn_view_report).setOnClickListener {
            val fragment = FetalGrowthMedicalReportFragment()
            val bundle = Bundle()
            bundle.putInt("gestational_age", gestationalAge)
            bundle.putInt("fetal_weight", fetalWeight)
            fragment.arguments = bundle
            (activity as? PatientDashboardActivity)?.loadFragment(fragment)
        }

        updateUI(view, gestationalAge, fetalWeight)
        saveResult(gestationalAge, fetalWeight)

        return view
    }

    private fun saveResult(ga: Int, weight: Int) {
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""
        
        if (username.isEmpty()) return

        val severity = classifyFetalGrowth(weight, ga)

        RetrofitClient.apiService.saveFetalGrowthRecord(username, ga, weight, severity)
            .enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    if (response.isSuccessful && response.body()?.status == "success") {
                        Toast.makeText(requireContext(), "Fetal growth report saved to history", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(requireContext(), "Failed to save fetal growth report", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    Toast.makeText(requireContext(), "Network error while saving fetal growth report", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun updateUI(view: View, gestationalAge: Int, fetalWeight: Int) {
        val tvFetalWeight = view.findViewById<TextView>(R.id.tv_fetal_weight)
        val tvGestationalAge = view.findViewById<TextView>(R.id.tv_gestational_age)
        val tvClassificationTitle = view.findViewById<TextView>(R.id.tv_classification_title)
        val tvClassificationDesc = view.findViewById<TextView>(R.id.tv_classification_desc)
        val diagnosisBox = view.findViewById<View>(R.id.diagnosis_box)
        val tvDietCare = view.findViewById<TextView>(R.id.tv_diet_care)

        tvFetalWeight.text = "${fetalWeight}g"
        tvGestationalAge.text = "at $gestationalAge weeks"

        // Classification Logic from Python
        val currentClassification = classifyFetalGrowth(fetalWeight, gestationalAge)

        // Update UI based on classification
        val colorCode: Int
        val bgTint: Int
        val description: String
        val dietText: String

        when (currentClassification) {
            "Normal" -> {
                colorCode = 0xFF2ECC71.toInt() // Green
                bgTint = 0xFFE8F5E9.toInt() // Light Green
                description = "Fetal growth is within normal range. Continue regular prenatal care and maintain a balanced diet."
                dietText = "DIET CARE: Balanced nutrition. Maintain standard prenatal vitamins, protein intake (lean meats, fish, eggs), and moderate exercise. Include fruits, vegetables, and whole grains."
            }
            "IUGR" -> {
                colorCode = 0xFFF39C12.toInt() // Orange
                bgTint = 0xFFFFF3E0.toInt() // Light Orange
                description = "Intrauterine Growth Restriction detected. Fetal weight is below expected range. Increased monitoring and nutritional support recommended."
                dietText = "DIET CARE: High calorie & protein intake. Increase intake of dairy products, eggs, nuts, lentils, and lean meats. Ensure adequate rest and frequent medical monitoring. Consider protein supplements if advised by doctor."
            }
            "LGA" -> {
                colorCode = 0xFFE74C3C.toInt() // Red
                bgTint = 0xFFFFEBEE.toInt() // Light Red
                description = "Large for Gestational Age detected. Fetal weight is above expected range. Glucose monitoring and dietary management recommended."
                dietText = "DIET CARE: Glucose monitoring required. Manage carbohydrate intake, avoid sugary foods and refined carbs. Prioritize high-fiber vegetables, lean protein, and complex carbohydrates. Monitor blood sugar levels regularly."
            }
            else -> {
                colorCode = 0xFF95A5A6.toInt()
                bgTint = 0xFFECEFF1.toInt()
                description = "Classification unavailable."
                dietText = "Please consult your healthcare provider."
            }
        }

        tvClassificationTitle.text = "Classification: $currentClassification"
        tvClassificationTitle.setTextColor(colorCode)
        tvClassificationDesc.text = description
        tvClassificationDesc.setTextColor(colorCode)
        diagnosisBox.background.setTint(bgTint)
        tvDietCare.text = dietText
    }

    // Python Classification Logic
    private fun classifyFetalGrowth(efw: Int, ga: Int): String {
        return when {
            efw < (ga * 90) -> "IUGR"
            efw > (ga * 120) -> "LGA"
            else -> "Normal"
        }
    }
}
