package com.example.myapplication

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

import androidx.fragment.app.Fragment
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class PatientDashboardActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_patient_dashboard)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.fragment_container)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        setupBottomNavigation()
        checkAndRequestNotificationPermission()
        scheduleMonthlyReminder()

        // Handle navigation from other activities
        val targetFragment = intent.getStringExtra("TARGET_FRAGMENT")
        if (targetFragment != null) {
            handleTargetFragment(targetFragment)
        } else if (savedInstanceState == null) {
            // Load Home Fragment by default
            loadFragment(PatientHomeFragment(), false)
        }
    }

    private fun handleTargetFragment(target: String) {
        when (target) {
            "ANAEMIA_REPORT" -> {
                val fragment = MedicalReportFragment()
                val bundle = Bundle()
                bundle.putFloat("hb_level", 11.5f)
                bundle.putStringArrayList("symptoms", arrayListOf("Fatigue", "Weakness"))
                fragment.arguments = bundle
                loadFragment(fragment, false)
            }
            "HYPERTENSION_REPORT" -> {
                val fragment = HypertensionMedicalReportFragment()
                val bundle = Bundle()
                bundle.putInt("systolic", 145)
                bundle.putInt("diastolic", 95)
                bundle.putStringArrayList("symptoms", arrayListOf("Headache"))
                fragment.arguments = bundle
                loadFragment(fragment, false)
            }
            "FETAL_GROWTH_REPORT" -> {
                val fragment = FetalGrowthMedicalReportFragment()
                val bundle = Bundle()
                bundle.putInt("gestational_age", 24)
                bundle.putInt("fetal_weight", 600)
                fragment.arguments = bundle
                loadFragment(fragment, false)
            }
        }
    }

    private fun setupBottomNavigation() {
        findViewById<android.view.View>(R.id.nav_home).setOnClickListener {
            updateBottomNavUI(R.id.nav_home)
            loadFragment(PatientHomeFragment())
        }
        
        findViewById<android.view.View>(R.id.nav_bp).setOnClickListener {
            updateBottomNavUI(R.id.nav_bp)
            loadFragment(DailyBpInputFragment())
        }
        
        findViewById<android.view.View>(R.id.nav_alerts).setOnClickListener {
            updateBottomNavUI(R.id.nav_alerts)
            loadFragment(PatientAlertsFragment())
        }
        
        findViewById<android.view.View>(R.id.nav_profile).setOnClickListener {
            updateBottomNavUI(R.id.nav_profile)
            loadFragment(PatientProfileFragment())
        }
    }

    private fun updateBottomNavUI(selectedId: Int) {
        val navIds = listOf(R.id.nav_home, R.id.nav_bp, R.id.nav_alerts, R.id.nav_profile)
        val iconIds = listOf(R.id.iv_nav_home, R.id.iv_nav_bp, R.id.iv_nav_alerts, R.id.iv_nav_profile)
        val textIds = listOf(R.id.tv_nav_home, R.id.tv_nav_bp, R.id.tv_nav_alerts, R.id.tv_nav_profile)

        for (i in navIds.indices) {
            val color = if (navIds[i] == selectedId) 0xFFFF4B4B.toInt() else 0xFFAAAAAA.toInt()
            findViewById<android.widget.ImageView>(iconIds[i]).setColorFilter(color)
            findViewById<android.widget.TextView>(textIds[i]).setTextColor(color)
        }
    }

    fun loadFragment(fragment: Fragment, addToBackStack: Boolean = true) {
        val transaction = supportFragmentManager.beginTransaction()
        transaction.replace(R.id.fragment_container, fragment)
        if (addToBackStack) {
            transaction.addToBackStack(null)
        }
        transaction.commit()
    }

    private fun checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        }
    }

    private fun scheduleMonthlyReminder() {
        val workRequest = PeriodicWorkRequestBuilder<AnaemiaReminderWorker>(30, TimeUnit.DAYS)
            .setInitialDelay(30, TimeUnit.DAYS) // First reminder after 30 days
            .build()
            
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "AnaemiaMonthlyReminder",
            ExistingPeriodicWorkPolicy.KEEP, // Keep existing if already scheduled
            workRequest
        )
    }
}
