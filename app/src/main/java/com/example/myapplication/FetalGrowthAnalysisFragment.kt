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

class FetalGrowthAnalysisFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_fetal_growth_analysis, container, false)

        val progressBar = view.findViewById<ProgressBar>(R.id.progress_bar)

        // Animate progress bar
        val animator = ObjectAnimator.ofInt(progressBar, "progress", 0, 100)
        animator.duration = 3000
        animator.start()

        // Navigate after 3 seconds
        Handler(Looper.getMainLooper()).postDelayed({
            // Get data from arguments
            val gestationalAge = arguments?.getInt("gestational_age") ?: 24
            val fetalWeight = arguments?.getInt("fetal_weight") ?: 600

            // Navigate to result screen
            val fragment = FetalGrowthResultFragment()
            val bundle = Bundle()
            bundle.putInt("gestational_age", gestationalAge)
            bundle.putInt("fetal_weight", fetalWeight)
            fragment.arguments = bundle
            (activity as? PatientDashboardActivity)?.loadFragment(fragment)
        }, 3000)

        return view
    }
}
