package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.textfield.TextInputEditText

class PatientQueryReplyFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_patient_query_reply, container, false)

        val etAnswer = view.findViewById<TextInputEditText>(R.id.et_answer)
        val btnReply = view.findViewById<Button>(R.id.btn_send_reply)

        // Back button
        view.findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            (activity as? PatientDashboardActivity)?.onBackPressed()
        }

        btnReply.setOnClickListener {
            val answer = etAnswer.text.toString().trim()

            if (answer.isNotEmpty()) {
                val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
                val patientUsername = sharedPref.getString("username", "") ?: ""
                val doctorUsername = arguments?.getString("doctor_username") ?: ""

                if (patientUsername.isEmpty() || doctorUsername.isEmpty()) {
                    Toast.makeText(requireContext(), "Error: Missing Info", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                RetrofitClient.apiService.sendPatientReply(doctorUsername, patientUsername, answer)
                    .enqueue(object : retrofit2.Callback<ApiResponse> {
                        override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                            if (response.isSuccessful && response.body()?.status == "success") {
                                Toast.makeText(requireContext(), "Reply sent to Doctor!", Toast.LENGTH_LONG).show()
                                (activity as? PatientDashboardActivity)?.onBackPressed()
                            } else {
                                Toast.makeText(requireContext(), "Failed: ${response.body()?.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                        override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                            Toast.makeText(requireContext(), "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                        }
                    })
            } else {
                Toast.makeText(requireContext(), "Please type your answer", Toast.LENGTH_SHORT).show()
            }
        }

        return view
    }
}
