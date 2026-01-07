package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment

class PatientReplyDetailFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_patient_reply_detail, container, false)

        // Get arguments
        val message = arguments?.getString("message") ?: "No message content."
        val patientName = arguments?.getString("patient_name") ?: "Unknown Patient"
        val patientId = arguments?.getString("patient_id") ?: ""
        val patientUsername = arguments?.getString("patient_username") ?: ""
        val timestamp = arguments?.getString("timestamp") ?: "Just now"

        // Setup Views
        view.findViewById<TextView>(R.id.tv_patient_name).text = patientName
        view.findViewById<TextView>(R.id.tv_patient_id).text = if (patientId.isNotEmpty()) "ID: $patientId" else ""
        view.findViewById<TextView>(R.id.tv_reply_message).text = message
        view.findViewById<TextView>(R.id.tv_reply_time).text = "Received: $timestamp"

        // Back Button
        view.findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        // Reply Back Button -> Opens Clinical Query Fragment to send a new message
        view.findViewById<Button>(R.id.btn_reply_back).setOnClickListener {
            val fragment = ClinicalQueryFragment()
            val bundle = Bundle()
            bundle.putString("patient_username", patientUsername)
            bundle.putString("patient_name", patientName) // Pass name if helpful
            fragment.arguments = bundle
            
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit()
        }

        return view
    }
}
