package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.card.MaterialCardView

class SymptomCheckFragment : Fragment() {

    private val selectedSymptomNames = mutableSetOf<String>()
    private var hbLevel: Float = 0f

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_symptom_check, container, false)
        
        hbLevel = arguments?.getFloat("hb_level", 0f) ?: 0f

        view.findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            (activity as? PatientDashboardActivity)?.onBackPressed()
        }

        setupSymptomCards(view)

        view.findViewById<Button>(R.id.btn_check_status).setOnClickListener {
            val red = arguments?.getFloat("red_pixel", 0f) ?: 0f
            val green = arguments?.getFloat("green_pixel", 0f) ?: 0f
            val blue = arguments?.getFloat("blue_pixel", 0f) ?: 0f
            
            val fragment = AnaemiaAnalysisFragment()
            val bundle = Bundle()
            bundle.putFloat("hb_level", hbLevel)
            bundle.putFloat("red_pixel", red)
            bundle.putFloat("green_pixel", green)
            bundle.putFloat("blue_pixel", blue)
            bundle.putStringArrayList("symptoms", ArrayList(selectedSymptomNames.toList()))
            fragment.arguments = bundle
            (activity as? PatientDashboardActivity)?.loadFragment(fragment)
        }

        return view
    }

    private fun setupSymptomCards(view: View) {
        val symptoms = mapOf(
            R.id.card_fatigue to "Fatigue or weakness",
            R.id.card_pale_skin to "Pale or yellowish skin",
            R.id.card_irregular_heart to "Irregular heartbeats",
            R.id.card_shortness_breath to "Shortness of breath",
            R.id.card_dizziness to "Dizziness or lightheadedness",
            R.id.card_chest_pain to "Chest pain",
            R.id.card_cold_hands to "Cold hands and feet",
            R.id.card_headaches to "Headaches"
        )

        symptoms.forEach { (id, name) ->
            val card = view.findViewById<MaterialCardView>(id)
            card.setOnClickListener {
                toggleSymptom(card, name)
            }
        }
    }

    private fun toggleSymptom(card: MaterialCardView, name: String) {
        if (selectedSymptomNames.contains(name)) {
            selectedSymptomNames.remove(name)
            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), android.R.color.white))
            card.strokeColor = ContextCompat.getColor(requireContext(), android.R.color.transparent)
            card.strokeWidth = 0
        } else {
            selectedSymptomNames.add(name)
            card.setCardBackgroundColor(0xFFFFF0F0.toInt()) // Light red tint for selected
            card.strokeColor = ContextCompat.getColor(requireContext(), R.color.primary_red)
            card.strokeWidth = 2
        }
    }
}
