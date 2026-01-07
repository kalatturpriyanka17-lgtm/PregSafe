package com.example.myapplication

import android.animation.ObjectAnimator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import androidx.fragment.app.Fragment

class HypertensionAnalysisFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_hypertension_analysis, container, false)

        val progressBar = view.findViewById<ProgressBar>(R.id.progress_bar)

        // Animate Progress Bar from 0 to 100 over 3000ms (3 seconds)
        ObjectAnimator.ofInt(progressBar, "progress", 0, 100).apply {
            duration = 3000
            start()
        }

        // Simulate analysis delay
        Handler(Looper.getMainLooper()).postDelayed({
            // Navigation to Result Screen will happen here
            // For now, we'll navigate back to Home to simulate completion until the result screen is built.
            // In the next step, I will replace this with navigation to HypertensionResultFragment
            
            // Checking if fragment is still attached to avoid crashes
            if (isAdded) {
               // Navigation to Result Screen
               val fragment = HypertensionResultFragment()
               fragment.arguments = arguments // Pass through the same bundle
               (activity as? PatientDashboardActivity)?.loadFragment(fragment)
            }
        }, 3000)

        return view
    }
}
