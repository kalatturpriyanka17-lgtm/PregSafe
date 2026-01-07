package com.example.myapplication

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

class HypertensionMedicalReportFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_hypertension_medical_report, container, false)

        val systolic = arguments?.getInt("systolic") ?: 120
        val diastolic = arguments?.getInt("diastolic") ?: 80
        val symptoms = arguments?.getStringArrayList("symptoms") ?: arrayListOf()

        // Check if this is doctor view
        val isDoctorView = arguments?.getBoolean("is_doctor_view", false) ?: false

        view.findViewById<View>(R.id.btn_back).setOnClickListener {
            if (isDoctorView) {
                // Navigate back to doctor's home
                (activity as? DoctorDashboardActivity)?.loadFragment(HomeFragment())
            } else {
                // Patient view - go back
                activity?.onBackPressed()
            }
        }

        view.findViewById<View>(R.id.btn_download).setOnClickListener {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && 
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 1002)
            } else {
                downloadReport(view.findViewById(R.id.report_document_container))
            }
        }

        val shareContainer = view.findViewById<View>(R.id.share_container)
        val doctorContainer = view.findViewById<View>(R.id.doctor_actions_container)

        if (isDoctorView) {
            doctorContainer?.visibility = View.VISIBLE
            shareContainer?.visibility = View.GONE
            
            view.findViewById<View>(R.id.btn_prescribe).setOnClickListener {
                val fragment = PrescriptionFragment()
                val bundle = Bundle()
                // Use actual patient data if passed
                val pName = arguments?.getString("patient_name") ?: "Unknown"
                val pId = arguments?.getString("patient_id") ?: "Unknown"
                val pUser = arguments?.getString("patient_username") ?: ""
                
                bundle.putString("patient_name", pName)
                bundle.putString("patient_id", pId)
                bundle.putString("patient_username", pUser)
                fragment.arguments = bundle
                
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack(null)
                    .commit()
            }

            view.findViewById<View>(R.id.btn_close_report).setOnClickListener {
                val alertId = arguments?.getInt("alert_id", -1) ?: -1
                
                if (alertId != -1) {
                    RetrofitClient.apiService.deleteDoctorAlert(alertId).enqueue(object : retrofit2.Callback<ApiResponse> {
                         override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                             // Removed from server, now close view
                             (activity as? DoctorDashboardActivity)?.loadFragment(HomeFragment())
                             Toast.makeText(context, "Report removed from dashboard", Toast.LENGTH_SHORT).show()
                         }
                         override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                             (activity as? DoctorDashboardActivity)?.loadFragment(HomeFragment()) // Close anyway
                         }
                    })
                } else {
                    (activity as? DoctorDashboardActivity)?.loadFragment(HomeFragment())
                }
            }
            
            view.findViewById<View>(R.id.btn_clinical_query).setOnClickListener {
                val fragment = ClinicalQueryFragment()
                val bundle = Bundle()
                bundle.putString("patient_username", arguments?.getString("patient_username"))
                fragment.arguments = bundle
                (activity as? DoctorDashboardActivity)?.loadFragment(fragment)
            }

            view.findViewById<View>(R.id.btn_suggest_diet).setOnClickListener {
                val fragment = DietCareInputFragment()
                val bundle = Bundle()
                bundle.putString("patient_username", arguments?.getString("patient_username"))
                fragment.arguments = bundle
                (activity as? DoctorDashboardActivity)?.loadFragment(fragment)
            }
            
        } else {
            doctorContainer?.visibility = View.GONE
            shareContainer?.visibility = View.VISIBLE
            
            view.findViewById<View>(R.id.btn_share_doctor).setOnClickListener {
                shareReportWithDoctor(systolic, diastolic)
            }
            
            view.findViewById<View>(R.id.btn_share_caretaker).setOnClickListener {
                val classification = classify(systolic, diastolic)
                val summary = WhatsAppShareHelper.buildHypertensionSummary(systolic, diastolic, classification)
                WhatsAppShareHelper.shareReportToCaretaker(requireContext(), "Hypertension Report", summary)
            }
        }

        setupPatientInfo(view, isDoctorView, arguments)
        
        // Always update UI immediately to show data
        updateUI(view, systolic, diastolic, symptoms)
        
        // For patient view, also save the record and refresh history after save
        if (!isDoctorView) {
            // SAVE RECORD TO SERVER (Only if patient view and new data)
            saveHypertensionRecord(systolic, diastolic, arguments) {
                // After save completes, refresh the charts with updated history
                android.util.Log.d("HypertensionReport", "Record saved, refreshing charts...")
                val pieChart = view.findViewById<PieChartView>(R.id.pie_chart)
                val trendChart = view.findViewById<BpTrendBarChartView>(R.id.trend_chart)
                val currentStatus = classify(systolic, diastolic)
                
                val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
                val username = sharedPref.getString("username", "") ?: ""
                
                if (username.isNotEmpty()) {
                    fetchAndDisplayHistory(username, trendChart, pieChart, systolic, diastolic, currentStatus)
                }
            }
        }

        return view
    }

    private fun saveHypertensionRecord(
        sys: Int, 
        dia: Int, 
        args: Bundle?,
        onSaved: (() -> Unit)? = null
    ) {
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""
        
        if (username.isNotEmpty()) {
            val sugar = args?.getFloat("blood_sugar", 0f) ?: 0f
            val temp = args?.getFloat("body_temp", 0f) ?: 0f
            val rate = args?.getInt("heart_rate", 0) ?: 0
            val symptomsList = args?.getStringArrayList("symptoms") ?: arrayListOf()
            val symptomsStr = symptomsList.joinToString(", ")
            
            android.util.Log.d("HypertensionReport", "Saving record for user: $username")
            
            RetrofitClient.apiService.saveHypertensionRecord(username, sys, dia, sugar, temp, rate, symptomsStr)
                .enqueue(object : retrofit2.Callback<ApiResponse> {
                    override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                        if (response.isSuccessful && response.body()?.status == "success") {
                            android.util.Log.d("HypertensionReport", "Record saved successfully")
                            Toast.makeText(context, "Record Saved", Toast.LENGTH_SHORT).show()
                            // Trigger callback to refresh history
                            onSaved?.invoke()
                        } else {
                            android.util.Log.w("HypertensionReport", "Save failed: ${response.code()}")
                        }
                    }
                    override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                        android.util.Log.e("HypertensionReport", "Save error: ${t.message}")
                        Toast.makeText(context, "Failed to save record", Toast.LENGTH_SHORT).show()
                    }
                })
        }
    }

    private fun updateUI(view: View, systolic: Int, diastolic: Int, symptoms: ArrayList<String>) {
        android.util.Log.d("HypertensionReport", "=== updateUI called with SBP: $systolic, DBP: $diastolic ===")
        
        val tvDate = view.findViewById<TextView>(R.id.tv_date)
        val tvSbpVal = view.findViewById<TextView>(R.id.tv_sbp_val)
        val tvDbpVal = view.findViewById<TextView>(R.id.tv_dbp_val)
        val tvTitle = view.findViewById<TextView>(R.id.tv_diagnosis_title)
        val tvDesc = view.findViewById<TextView>(R.id.tv_diagnosis_desc)
        val diagnosisBox = view.findViewById<View>(R.id.diagnosis_box)
        val symptomsContainer = view.findViewById<LinearLayout>(R.id.symptoms_container)
        val pieChart = view.findViewById<PieChartView>(R.id.pie_chart)
        val trendChart = view.findViewById<BpTrendBarChartView>(R.id.trend_chart)
        val tvDietCare = view.findViewById<TextView>(R.id.tv_diet_care)

        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        tvDate.text = sdf.format(Date())
        
        // Update Chart Title to reflect full history
        // (Assuming there is a TextView for title, let's look for it dynamically or just trust the XML Update I will do next)
        // Actually, I should update the XML for the title separately.


        tvSbpVal.text = systolic.toString()
        tvDbpVal.text = diastolic.toString()

        // Symptoms
        symptomsContainer.removeAllViews()
        if (symptoms.isEmpty()) {
            val tv = TextView(requireContext())
            tv.text = "None reported"
            tv.textSize = 12f
            tv.setTextColor(0xFF999999.toInt())
            symptomsContainer.addView(tv)
        } else {
             symptoms.forEach { symptom ->
                val tv = TextView(requireContext())
                tv.text = "• $symptom"
                tv.textSize = 12f
                tv.setTextColor(0xFF666666.toInt())
                tv.setPadding(0, 4, 0, 4)
                symptomsContainer.addView(tv)
            }
        }
        
        // Show Current Result UI immediately
        val currentStatus = classify(systolic, diastolic)
        updateStatusBox(currentStatus, tvTitle, tvDesc, diagnosisBox, tvDietCare)

        // Determine which username to use for fetching history
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val sessionUsername = sharedPref.getString("username", "") ?: ""
        
        // For doctor view, use patient_username from arguments; for patient view, use session username
        val historyUsername = arguments?.getString("patient_username") ?: sessionUsername
        
        android.util.Log.d("HypertensionReport", "Fetching history for username: $historyUsername")
        
        // Show current reading immediately as fallback
        val currentPieData = mapOf(currentStatus to 1f)
        pieChart.setData(currentPieData)
        val currentTrendData = listOf(BpTrendBarChartView.BpData("Today", systolic.toFloat(), diastolic.toFloat(), currentStatus))
        trendChart.setData(currentTrendData)
        
        // Fetch history from database
        if (historyUsername.isNotEmpty()) {
            fetchAndDisplayHistory(historyUsername, trendChart, pieChart, systolic, diastolic, currentStatus)
        } else {
            android.util.Log.w("HypertensionReport", "No username available, using current reading only")
        }
    }
    
    private fun fetchAndDisplayHistory(
        username: String,
        trendChart: BpTrendBarChartView,
        pieChart: PieChartView,
        systolic: Int,
        diastolic: Int,
        currentStatus: String
    ) {
        android.util.Log.d("HypertensionReport", "=== Fetching history for username: '$username' ===")
        
        RetrofitClient.apiService.getHypertensionHistory(username).enqueue(object : retrofit2.Callback<ApiResponse> {
            override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                android.util.Log.d("HypertensionReport", "API Response Code: ${response.code()}")
                android.util.Log.d("HypertensionReport", "API Response Success: ${response.isSuccessful}")
                
                if (response.isSuccessful && response.body()?.status == "success") {
                    val historyList = response.body()?.history ?: emptyList()
                    android.util.Log.d("HypertensionReport", "API returned ${historyList.size} history records")
                    android.util.Log.d("HypertensionReport", "History data: $historyList")
                    
                    if (historyList.isNotEmpty()) {
                        processHistoryData(historyList, trendChart, pieChart, systolic, diastolic, currentStatus)
                    } else {
                        android.util.Log.d("HypertensionReport", "Empty history from API, keeping current reading")
                        // Keep the current reading we already set
                    }
                } else {
                    val body = response.body()
                    android.util.Log.w("HypertensionReport", "API error - Status: ${body?.status}, Message: ${body?.message}, Code: ${response.code()}")
                    // Keep the current reading we already set
                }
            }
            override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                android.util.Log.e("HypertensionReport", "API failure: ${t.message}")
                t.printStackTrace()
                // Keep the current reading we already set
            }
        })
    }
    
    private fun processHistoryData(
        history: List<Map<String, Any>>, 
        chart: BpTrendBarChartView, 
        pie: PieChartView,
        currentSys: Int,
        currentDia: Int,
        currentStatus: String
    ) {
        android.util.Log.d("HypertensionReport", "========================================")
        android.util.Log.d("HypertensionReport", "processHistoryData CALLED")
        
        // Limit to last 7 records for the 7-day trend report
        val limitedHistory = history.takeLast(7)
        android.util.Log.d("HypertensionReport", "Processing history: ${limitedHistory.size} records (limited from ${history.size})")
        android.util.Log.d("HypertensionReport", "========================================")
        
        // Trend Chart (Show ALL history records from API)
        val chartData = history.map { record ->
            val sys = (record["systolic"] as? Number)?.toFloat() ?: 0f
            val dia = (record["diastolic"] as? Number)?.toFloat() ?: 0f
            val sev = record["severity"]?.toString() ?: "Normal"
            val dateStr = record["created_at"]?.toString() ?: ""
            
            android.util.Log.d("HypertensionReport", "Record: sys=$sys, dia=$dia, sev=$sev, date=$dateStr")
            
            var label = "Date"
            try {
                // Using exact format from Anaemia Report for parsing/formatting
                val inputFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                val outputFormat = SimpleDateFormat("MMM dd", Locale.getDefault())
                val date = inputFormat.parse(dateStr)
                if (date != null) label = outputFormat.format(date)
            } catch (e: Exception) { 
                android.util.Log.e("HypertensionReport", "Date parse error: ${e.message}")
            }
            
            BpTrendBarChartView.BpData(label, sys, dia, sev)
        }
        
        // If history is empty in DB, manually add current (Fallback)
        if (chartData.isEmpty()) {
            android.util.Log.d("HypertensionReport", "No history, using current reading only")
            val singleData = listOf(BpTrendBarChartView.BpData("Today", currentSys.toFloat(), currentDia.toFloat(), currentStatus))
            chart.setData(singleData)
            
            // Pie for Single
            val pieData = mapOf(currentStatus to 1f)
            pie.setData(pieData)
        } else {
            android.util.Log.d("HypertensionReport", "Setting chart data with ${chartData.size} records")
            chart.setData(chartData)
            
            // Auto-scroll to the end (newest records)
            view?.findViewById<HorizontalScrollView>(R.id.scroll_trend)?.post {
                view?.findViewById<HorizontalScrollView>(R.id.scroll_trend)?.fullScroll(View.FOCUS_RIGHT)
            }
             
            // Pie Chart (Group by Severity count) - Last 7 records
            val pieData = limitedHistory.groupingBy { record ->
                val sys = (record["systolic"] as? Number)?.toFloat() ?: 120f
                val dia = (record["diastolic"] as? Number)?.toFloat() ?: 80f
                classify(sys.toInt(), dia.toInt()) 
            }.eachCount()
            .mapValues { it.value.toFloat() }
            
            android.util.Log.d("HypertensionReport", "Pie data (history): $pieData")
            pie.setData(pieData)

            // Weekly Summary Calculation (Last 7 records)
            calculateWeeklySummary(limitedHistory, currentSys, currentDia)
        }
    }

    private fun calculateWeeklySummary(history: List<Map<String, Any>>, currentSys: Int, currentDia: Int) {
        val allSys = history.map { (it["systolic"] as? Number)?.toFloat() ?: 120f }
        val allDia = history.map { (it["diastolic"] as? Number)?.toFloat() ?: 80f }
        
        if (allSys.isEmpty()) return

        val avgSys = allSys.average().toInt()
        val avgDia = allDia.average().toInt()
        val overallStatus = classify(avgSys, avgDia)
        
        // Trend: Start vs End
        val startSys = allSys.first()
        val endSys = allSys.last()
        val diff = endSys - startSys
        val trend = when {
            diff < 0 -> "Improving"
            diff > 0 -> "Increasing"
            else -> "Stable"
        }

        view?.let { root ->
            root.findViewById<TextView>(R.id.tv_avg_bp)?.text = "$avgSys/$avgDia"
            root.findViewById<TextView>(R.id.tv_overall_status)?.text = overallStatus
            root.findViewById<TextView>(R.id.tv_trend)?.text = trend
            
            // Color coding for status and trend
            val statusColor = when(overallStatus) {
                "High" -> 0xFFE74C3C.toInt()
                "Low" -> 0xFF3498DB.toInt()
                else -> 0xFF2ECC71.toInt()
            }
            root.findViewById<TextView>(R.id.tv_overall_status)?.setTextColor(statusColor)
            
            val trendColor = when(trend) {
                "Improving" -> 0xFF2ECC71.toInt()
                "Increasing" -> 0xFFE74C3C.toInt()
                else -> 0xFF999999.toInt()
            }
            root.findViewById<TextView>(R.id.tv_trend)?.setTextColor(trendColor)
        }
    }

    private fun updateStatusBox(severity: String, tvTitle: TextView, tvDesc: TextView, box: View, tvDiet: TextView) {
        val colorCode: Int
        val bgTint: Int
        val description: String
        val dietText: String

        when (severity) {
            "Low" -> {
                colorCode = 0xFF3498DB.toInt() // Blue
                bgTint = 0xFFE3F2FD.toInt() // Light Blue
                description = "Blood pressure is below the normal range. Follow the recommended diet and consult a doctor."
                dietText = "DIET CARE: Increase fluid intake and slightly increase salt (under medical advice). Prioritize small, frequent meals with complex carbs."
            }
            "High" -> {
                colorCode = 0xFFE74C3C.toInt() // Red
                bgTint = 0xFFFFEBEE.toInt() // Light Red
                description = "Elevated blood pressure detected. Immediate lifestyle and dietary changes are required."
                dietText = "DIET CARE: Reduce salt intake (<5g/day). Avoid caffeine and processed foods. Prioritize leafy greens and potassium-rich foods."
            }
            else -> { // Normal
                colorCode = 0xFF2ECC71.toInt() // Green
                bgTint = 0xFFE8F5E9.toInt() // Light Green
                description = "Blood pressure is within the healthy range. Maintain your current healthy habits."
                dietText = "DIET CARE: Maintain a balanced diet. Low sodium, high fiber, and regular hydration."
            }
        }
        
        tvTitle.text = "Diagnosis: $severity"
        tvTitle.setTextColor(colorCode)
        tvDesc.text = description
        tvDesc.setTextColor(colorCode)
        box.background.setTint(bgTint)
        tvDiet.text = dietText
    }

    // Python Logic Rule-Based Classification
    private fun classify(sbp: Int, dbp: Int): String {
        return if (sbp < 90 || dbp < 60) {
            "Low"
        } else if (sbp > 140 || dbp > 90) {
            "High"
        } else {
            "Normal"
        }
    }


    private fun setupPatientInfo(view: View, isDoctorView: Boolean, args: Bundle?) {
        val tvName = view.findViewById<TextView>(R.id.tv_patient_name)
        val tvId = view.findViewById<TextView>(R.id.tv_patient_id)
        
        if (isDoctorView) {
            val name = args?.getString("patient_name") ?: "Unknown"
            val id = args?.getString("patient_id") ?: ""
            
            tvName.text = name
            tvId.text = if (id.isNotEmpty()) "ID: $id" else ""
        } else {
            val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
            val name = sharedPref.getString("full_name", "") ?: ""
            val username = sharedPref.getString("username", "Patient") ?: "Patient"
            val idCode = sharedPref.getString("patient_id_code", "") ?: ""
            
            tvName.text = if (name.isNotEmpty()) name else username
            tvId.text = if (idCode.isNotEmpty()) "ID: #$idCode" else ""
        }
    }

    private fun shareReportWithDoctor(systolic: Int, diastolic: Int) {
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""
        
        if (username.isEmpty()) return
        
        val severity = classify(systolic, diastolic)
        
        Toast.makeText(requireContext(), "Sharing with Doctor...", Toast.LENGTH_SHORT).show()
        
        RetrofitClient.apiService.shareHypertensionReport(username, systolic, diastolic, severity)
            .enqueue(object : retrofit2.Callback<ApiResponse> {
                override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                    if (response.isSuccessful && response.body()?.status == "success") {
                        Toast.makeText(requireContext(), "Report shared with your Doctor", Toast.LENGTH_SHORT).show()
                    } else {
                        val msg = response.body()?.message ?: "Failed to share"
                        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                    Toast.makeText(requireContext(), "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun downloadReport(container: View) {
        try {
            // UI drawing must happen on the main thread
            val bitmap = Bitmap.createBitmap(container.width, container.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            container.draw(canvas)

            Toast.makeText(requireContext(), "Generating PDF...", Toast.LENGTH_SHORT).show()

            // Move PDF generation and file saving to a background thread
            Thread {
                try {
                    val pdfDocument = PdfDocument()
                    val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
                    val page = pdfDocument.startPage(pageInfo)
                    page.canvas.drawBitmap(bitmap, 0f, 0f, null)
                    pdfDocument.finishPage(page)

                    val fileName = "Hypertension_Report_${System.currentTimeMillis()}.pdf"
                    var outputStream: OutputStream? = null

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val contentValues = ContentValues().apply {
                            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                        }
                        val uri = requireContext().contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                        if (uri != null) {
                            outputStream = requireContext().contentResolver.openOutputStream(uri)
                        }
                    } else {
                        val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), fileName)
                        outputStream = FileOutputStream(file)
                    }

                    outputStream?.use {
                        pdfDocument.writeTo(it)
                        activity?.runOnUiThread {
                            Toast.makeText(requireContext(), "Report downloaded to Downloads folder", Toast.LENGTH_LONG).show()
                        }
                    }
                    pdfDocument.close()
                } catch (e: Exception) {
                    e.printStackTrace()
                    activity?.runOnUiThread {
                        Toast.makeText(requireContext(), "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }.start()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1002) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                view?.findViewById<View>(R.id.report_document_container)?.let {
                    downloadReport(it)
                }
            } else {
                Toast.makeText(requireContext(), "Permission denied. Cannot download report.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
