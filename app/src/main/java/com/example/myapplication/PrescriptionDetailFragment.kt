package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class PrescriptionDetailFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_prescription, container, false) // Reusing same layout, just hiding inputs

        val medsJson = arguments?.getString("medicines") ?: "[]"
        val doctorName = arguments?.getString("doctor_username") ?: "Doctor"
        val date = arguments?.getString("date") ?: ""

        view.findViewById<TextView>(R.id.tv_patient_name).text = "Prescribed by: $doctorName"
        view.findViewById<TextView>(R.id.tv_patient_id).text = "Date: $date"
        
        // Hide inputs/buttons, we only want to view
        view.findViewById<View>(R.id.btn_add_medicine).visibility = View.GONE
        view.findViewById<View>(R.id.btn_share_patient).visibility = View.GONE

        val medicineContainer = view.findViewById<LinearLayout>(R.id.medicine_list_container)
        
        try {
            val type = object : TypeToken<List<Map<String, String>>>() {}.type
            val medsList: List<Map<String, String>> = Gson().fromJson(medsJson, type)

            medsList.forEach { med ->
                val entryView = inflater.inflate(R.layout.item_medicine_entry, medicineContainer, false)
                
                // Disable editing
                val etName = entryView.findViewById<android.widget.EditText>(R.id.et_medicine_name)
                val etDosage = entryView.findViewById<android.widget.EditText>(R.id.et_dosage)
                val etFreq = entryView.findViewById<android.widget.EditText>(R.id.et_frequency)
                val btnRemove = entryView.findViewById<View>(R.id.btn_remove_medicine)

                etName.setText(med["name"])
                etName.isEnabled = false
                etDosage.setText(med["dosage"])
                etDosage.isEnabled = false
                etFreq.setText(med["frequency"])
                etFreq.isEnabled = false
                
                btnRemove.visibility = View.GONE
                
                medicineContainer.addView(entryView)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        view.findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        return view
    }
}
