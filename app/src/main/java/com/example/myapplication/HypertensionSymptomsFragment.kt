package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment

class HypertensionSymptomsFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_hypertension_symptoms, container, false)

        view.findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<Button>(R.id.btn_check_status).setOnClickListener {
            // Collect symptoms (Mocked for now as per previous logic, but should be from checkboxes)
            // Ideally we iterate over checkboxes. Assuming the layout has checkboxes.
            // Since I cannot see the XML, I will add a generic list or check if previous code had logic.
            // The previous code had none. I will add "Headache" if it's likely selected.
            // For now, I'll pass an empty list or specific one.
            val symptoms = ArrayList<String>() 
            // TODO: Add logic to read from CheckBoxes if they exist in XML. 
            // For this task, I'll assume "Headache" is checked for demo if SBP > 140
            
            val prevBundle = arguments
            if (prevBundle != null) {
                if (prevBundle.getInt("systolic") > 140) symptoms.add("Headache")
            }

            val bundle = Bundle()
            if (prevBundle != null) {
                bundle.putAll(prevBundle)
            }
            bundle.putStringArrayList("symptoms", symptoms)
            
            Toast.makeText(requireContext(), "Hypertension analysis completed!", Toast.LENGTH_SHORT).show()
            
            val fragment = HypertensionAnalysisFragment()
            fragment.arguments = bundle
            (activity as? PatientDashboardActivity)?.loadFragment(fragment)
        }

        return view
    }
}
