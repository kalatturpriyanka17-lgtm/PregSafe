package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.Toast
import androidx.fragment.app.Fragment

class FetalGrowthCheckFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_fetal_growth_check, container, false)

        val etGestationalAge = view.findViewById<EditText>(R.id.et_gestational_age)
        val etFetalWeight = view.findViewById<EditText>(R.id.et_fetal_weight)
        val btnAnalyze = view.findViewById<Button>(R.id.btn_analyze)
        val btnBack = view.findViewById<ImageView>(R.id.btn_back)

        btnBack.setOnClickListener {
            (activity as? PatientDashboardActivity)?.onBackPressed()
        }

        btnAnalyze.setOnClickListener {
            val gestationalAgeStr = etGestationalAge.text.toString()
            val fetalWeightStr = etFetalWeight.text.toString()

            // Validation
            if (gestationalAgeStr.isEmpty() || fetalWeightStr.isEmpty()) {
                Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val gestationalAge = gestationalAgeStr.toIntOrNull()
            val fetalWeight = fetalWeightStr.toIntOrNull()

            if (gestationalAge == null || fetalWeight == null) {
                Toast.makeText(requireContext(), "Please enter valid numbers", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Range validation
            if (gestationalAge !in 1..42) {
                Toast.makeText(requireContext(), "Gestational age must be between 1-42 weeks", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (fetalWeight !in 100..5000) {
                Toast.makeText(requireContext(), "Fetal weight must be between 100-5000 grams", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Navigate to analysis screen
            val fragment = FetalGrowthAnalysisFragment()
            val bundle = Bundle()
            bundle.putInt("gestational_age", gestationalAge)
            bundle.putInt("fetal_weight", fetalWeight)
            fragment.arguments = bundle
            (activity as? PatientDashboardActivity)?.loadFragment(fragment)
        }

        return view
    }
}
