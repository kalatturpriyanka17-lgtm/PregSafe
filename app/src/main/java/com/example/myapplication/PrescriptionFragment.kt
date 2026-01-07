package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment

class PrescriptionFragment : Fragment() {

    private lateinit var medicineContainer: LinearLayout
    private var patientName: String? = null
    private var patientId: String? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_prescription, container, false)

        patientName = arguments?.getString("patient_name")
        patientId = arguments?.getString("patient_id")

        view.findViewById<TextView>(R.id.tv_patient_name).text = patientName
        view.findViewById<TextView>(R.id.tv_patient_id).text = "ID: $patientId"

        medicineContainer = view.findViewById(R.id.medicine_list_container)

        view.findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<Button>(R.id.btn_add_medicine).setOnClickListener {
            addMedicineEntry()
        }

        view.findViewById<Button>(R.id.btn_share_patient).setOnClickListener {
            sharePrescription()
        }

        // Add initial medicine entry
        addMedicineEntry()

        return view
    }

    private fun addMedicineEntry() {
        val inflater = LayoutInflater.from(requireContext())
        val entryView = inflater.inflate(R.layout.item_medicine_entry, medicineContainer, false)
        
        entryView.findViewById<View>(R.id.btn_remove_medicine).setOnClickListener {
            medicineContainer.removeView(entryView)
        }
        
        medicineContainer.addView(entryView)
    }

    private fun sharePrescription() {
        var isValid = true
        val medsList = mutableListOf<Map<String, String>>()

        for (i in 0 until medicineContainer.childCount) {
            val child = medicineContainer.getChildAt(i)
            val name = child.findViewById<EditText>(R.id.et_medicine_name).text.toString()
            val dosage = child.findViewById<EditText>(R.id.et_dosage).text.toString()
            val freq = child.findViewById<EditText>(R.id.et_frequency).text.toString()

            if (name.isBlank() || dosage.isBlank() || freq.isBlank()) {
                isValid = false
                break
            }
            medsList.add(mapOf("name" to name, "dosage" to dosage, "frequency" to freq))
        }

        if (isValid && medsList.isNotEmpty()) {
            val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
            val doctorUsername = sharedPref.getString("username", "") ?: ""
            val patientUsername = arguments?.getString("patient_username") ?: ""

            if (doctorUsername.isEmpty() || patientUsername.isEmpty()) {
                Toast.makeText(requireContext(), "Error: Missing Doctor or Patient Info", Toast.LENGTH_SHORT).show()
                return
            }

            val gson = com.google.gson.Gson()
            val medicinesJson = gson.toJson(medsList)

            RetrofitClient.apiService.savePrescription(doctorUsername, patientUsername, medicinesJson).enqueue(object : retrofit2.Callback<ApiResponse> {
                override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                    if (response.isSuccessful && response.body()?.status == "success") {
                        Toast.makeText(context, "Prescription Sent Successfully!", Toast.LENGTH_LONG).show()
                        parentFragmentManager.popBackStack()
                    } else {
                        Toast.makeText(context, response.body()?.message ?: "Failed to send", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                    Toast.makeText(context, "Network Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })

        } else {
            Toast.makeText(requireContext(), "Please fill in all medicine details", Toast.LENGTH_SHORT).show()
        }
    }
}
