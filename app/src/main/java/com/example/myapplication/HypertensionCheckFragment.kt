package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment

class HypertensionCheckFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_hypertension_check, container, false)

        val etSystolic = view.findViewById<EditText>(R.id.et_systolic)
        val etDiastolic = view.findViewById<EditText>(R.id.et_diastolic)
        val etBloodSugar = view.findViewById<EditText>(R.id.et_blood_sugar)
        val etBodyTemp = view.findViewById<EditText>(R.id.et_body_temp)
        val etHeartRate = view.findViewById<EditText>(R.id.et_heart_rate)
        val btnNext = view.findViewById<Button>(R.id.btn_next_step)

        view.findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        btnNext.setOnClickListener {
            val systolic = etSystolic.text.toString()
            val diastolic = etDiastolic.text.toString()
            val sugar = etBloodSugar.text.toString()
            val temp = etBodyTemp.text.toString()
            val rate = etHeartRate.text.toString()

            if (systolic.isNotEmpty() && diastolic.isNotEmpty() && sugar.isNotEmpty() && temp.isNotEmpty() && rate.isNotEmpty()) {
                val sysVal = systolic.toIntOrNull() ?: 0
                val diaVal = diastolic.toIntOrNull() ?: 0
                val sugarVal = sugar.toDoubleOrNull() ?: 0.0
                val tempVal = temp.toDoubleOrNull() ?: 0.0
                val rateVal = rate.toIntOrNull() ?: 0

                when {
                    sysVal !in 70..250 -> {
                        etSystolic.error = "Valid Range: 70-250"
                        Toast.makeText(requireContext(), "Systolic BP out of range (70-250)", Toast.LENGTH_SHORT).show()
                    }
                    diaVal !in 40..150 -> {
                        etDiastolic.error = "Valid Range: 40-150"
                        Toast.makeText(requireContext(), "Diastolic BP out of range (40-150)", Toast.LENGTH_SHORT).show()
                    }
                    sysVal <= diaVal -> {
                         etSystolic.error = "Systolic must be > Diastolic"
                         Toast.makeText(requireContext(), "Systolic BP must be greater than Diastolic BP", Toast.LENGTH_SHORT).show()
                    }
                    sugarVal !in 50.0..500.0 -> {
                        etBloodSugar.error = "Valid Range: 50-500"
                        Toast.makeText(requireContext(), "Blood Sugar out of range (50-500)", Toast.LENGTH_SHORT).show()
                    }
                    tempVal !in 95.0..108.0 -> {
                        etBodyTemp.error = "Valid Range: 95-108"
                        Toast.makeText(requireContext(), "Body Temp out of range (95-108)", Toast.LENGTH_SHORT).show()
                    }
                    rateVal !in 40..200 -> {
                        etHeartRate.error = "Valid Range: 40-200"
                        Toast.makeText(requireContext(), "Heart Rate out of range (40-200)", Toast.LENGTH_SHORT).show()
                    }
                    else -> {
                        // All valid
                        val bundle = Bundle()
                        bundle.putInt("systolic", sysVal)
                        bundle.putInt("diastolic", diaVal)
                        bundle.putFloat("blood_sugar", sugarVal.toFloat())
                        bundle.putFloat("body_temp", tempVal.toFloat())
                        bundle.putInt("heart_rate", rateVal)

                        val fragment = HypertensionSymptomsFragment()
                        fragment.arguments = bundle
                        (activity as? PatientDashboardActivity)?.loadFragment(fragment)
                    }
                }
            } else {
                Toast.makeText(requireContext(), "Please enter all details", Toast.LENGTH_SHORT).show()
            }
        }

        return view
    }
}
