package com.example.myapplication

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

class MedicalReportFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_medical_report, container, false)
 
        val hbLevel = arguments?.getFloat("hb_level", 0f) ?: 0f
        val redPixel = arguments?.getFloat("red_pixel", 0f) ?: 0f
        val greenPixel = arguments?.getFloat("green_pixel", 0f) ?: 0f
        val bluePixel = arguments?.getFloat("blue_pixel", 0f) ?: 0f
        val symptoms = arguments?.getStringArrayList("symptoms") ?: arrayListOf()
 
        view.findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            // Check if we are in a specific activity context if needed, or just standard back
            activity?.onBackPressed()
        }
 
        view.findViewById<ImageView>(R.id.btn_download).setOnClickListener {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && 
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 1002)
            } else {
                downloadReport(view.findViewById(R.id.report_document_container))
            }
        }

        val isDoctorView = arguments?.getBoolean("is_doctor_view", false) ?: false
        val shareContainer = view.findViewById<View>(R.id.share_container)
        val doctorContainer = view.findViewById<View>(R.id.doctor_actions_container)

        if (isDoctorView) {
            doctorContainer?.visibility = View.VISIBLE
            shareContainer?.visibility = View.GONE
            
            view.findViewById<View>(R.id.btn_prescribe).setOnClickListener {
                val fragment = PrescriptionFragment()
                val bundle = Bundle()
                
                val sharedPref = requireActivity().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)

                // Use the data currently displayed/passed to this fragment
                val currentName = arguments?.getString("patient_name") ?: sharedPref.getString("full_name", "")
                val currentId = arguments?.getString("patient_id") ?: sharedPref.getString("patient_id_code", "")
                val currentUsername = arguments?.getString("patient_username") ?: ""
                
                bundle.putString("patient_name", currentName)
                bundle.putString("patient_id", currentId)
                bundle.putString("patient_username", currentUsername)
                fragment.arguments = bundle
                
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack(null)
                    .commit()
            }
            view.findViewById<View>(R.id.btn_clinical_query).setOnClickListener {
                val fragment = ClinicalQueryFragment()
                val bundle = Bundle()
                bundle.putString("patient_username", arguments?.getString("patient_username"))
                fragment.arguments = bundle
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack(null)
                    .commit()
            }
            view.findViewById<View>(R.id.btn_suggest_diet).setOnClickListener {
                val fragment = DietCareInputFragment()
                val bundle = Bundle()
                bundle.putString("patient_username", arguments?.getString("patient_username"))
                bundle.putString("patient_name", arguments?.getString("patient_name"))
                bundle.putString("patient_id", arguments?.getString("patient_id"))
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
                             parentFragmentManager.popBackStack()
                             Toast.makeText(context, "Report removed from dashboard", Toast.LENGTH_SHORT).show()
                         }
                         override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                             parentFragmentManager.popBackStack() // Close anyway
                         }
                    })
                } else {
                    parentFragmentManager.popBackStack()
                }
            }
        } else {
            doctorContainer?.visibility = View.GONE
            shareContainer?.visibility = View.VISIBLE
            
            view.findViewById<View>(R.id.btn_share_doctor).setOnClickListener { 
                shareReport(hbLevel)
            }
            view.findViewById<View>(R.id.btn_share_caretaker).setOnClickListener { 
                // Get classification for the report
                val classification = getSeverityLabel(hbLevel)
                
                // Build report summary
                val summary = WhatsAppShareHelper.buildAnaemiaSummary(
                    hbLevel,
                    classification
                )
                
                // Share to caretaker via WhatsApp
                WhatsAppShareHelper.shareReportToCaretaker(
                    requireContext(),
                    "Anaemia Report",
                    summary
                )
                
                Toast.makeText(requireContext(), "Opening WhatsApp to share with caretaker...", Toast.LENGTH_SHORT).show()
                
                // Show severe alert if needed
                if (classification == "Severe High") {
                    NotificationHelper(requireContext()).showSevereAlert()
                }
            }
        }

        updateUI(view, hbLevel, redPixel, greenPixel, bluePixel, symptoms, isDoctorView)

        return view
    }
 
    private fun updateUI(view: View, hb: Float, red: Float, green: Float, blue: Float, symptoms: ArrayList<String>, isDoctorView: Boolean) {
        val tvDate = view.findViewById<TextView>(R.id.tv_date)
        val tvHbVal = view.findViewById<TextView>(R.id.tv_hb_val)
        val tvRedVal = view.findViewById<TextView>(R.id.tv_red_val)
        val tvGreenVal = view.findViewById<TextView>(R.id.tv_green_val)
        val tvBlueVal = view.findViewById<TextView>(R.id.tv_blue_val)
        val tvTitle = view.findViewById<TextView>(R.id.tv_diagnosis_title)
        val tvDesc = view.findViewById<TextView>(R.id.tv_diagnosis_desc)
        val diagnosisBox = view.findViewById<View>(R.id.diagnosis_box)
        val symptomsContainer = view.findViewById<LinearLayout>(R.id.symptoms_container)
        val pieChart = view.findViewById<PieChartView>(R.id.pie_chart)
        val trendChart = view.findViewById<TrendBarChartView>(R.id.trend_chart)
        val tvDietCare = view.findViewById<TextView>(R.id.tv_diet_care)
        val tvPatientName = view.findViewById<TextView>(R.id.tv_patient_name)
        val tvPatientId = view.findViewById<TextView>(R.id.tv_patient_id)

        val sharedPref = requireActivity().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""
        
        // Check arguments first (for Doctor View), then fallback to session (for Patient View)
        val argName = arguments?.getString("patient_name")
        val argId = arguments?.getString("patient_id")
        
        val fullName = argName ?: sharedPref.getString("full_name", "Sarah Johnson")
        val patientId = argId ?: sharedPref.getString("patient_id_code", "#PS-88291")

        tvPatientName?.text = fullName
        tvPatientId?.text = "ID: $patientId"

        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        tvDate.text = sdf.format(Date())

        tvHbVal.text = String.format("%.1f g/dL", hb)
        tvRedVal?.text = String.format("%.2f %%", red)
        tvGreenVal?.text = String.format("%.2f %%", green)
        tvBlueVal?.text = String.format("%.2f %%", blue)
        
        // Render Symptoms
        symptomsContainer.removeAllViews()
        if (symptoms.isEmpty()) {
            val tv = TextView(requireContext())
            tv.text = "None reported"
            tv.textSize = 10f
            tv.setTextColor(0xFF999999.toInt())
            symptomsContainer.addView(tv)
        } else {
            symptoms.forEach { symptom ->
                val tv = TextView(requireContext())
                tv.text = "• $symptom"
                tv.textSize = 10f
                tv.setTextColor(0xFF666666.toInt())
                tv.setPadding(0, 4, 0, 4)
                symptomsContainer.addView(tv)
            }
        }

        val severity = getSeverityLabel(hb)
        
        // Detailed Diet Care from Python Script
        val dietCareDict = mapOf(
            "Normal" to "DIET CARE: Balanced diet.\nMaintain iron intake with leafy greens (spinach, kale), beans, eggs, and lean meat.\nEnsure regular hydration and adequate sleep.",
            "Mild" to "DIET CARE: Increase iron-rich foods.\nConsume more lentils, pumpkin seeds, beetroot, and tofu.\nAdd Vitamin C sources like oranges, guava, and bell peppers to improve iron absorption.",
            "Moderate" to "DIET CARE: High iron and folate intake required.\nFocus on chickpeas, avocado, fortified cereals, and poultry.\nConsider taking iron supplements after consulting a doctor to boost Hb levels.",
            "Severe" to "DIET CARE: URGENT MEDICAL SUPERVISION.\nImmediately include high-protein foods like liver, seafood, eggs, and dairy.\nMedical intervention like iron injections or transfusion may be necessary."
        )
        tvDietCare.text = dietCareDict[severity]

        // Fetch Real History for Charts
        val historyUsername = arguments?.getString("patient_username") ?: username
        
        if (historyUsername.isNotEmpty()) {
            RetrofitClient.apiService.getAnaemiaHistory(historyUsername).enqueue(object : retrofit2.Callback<ApiResponse> {
                override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                    if (response.isSuccessful && response.body()?.status == "success") {
                        val history = response.body()?.anaemia_history ?: emptyList()
                        setupCharts(history, trendChart, pieChart)
                    }
                }
                override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {}
            })
        }

        // Diagnosis Styling (Professional)
        when (severity) {
            "Normal" -> {
                tvTitle.text = "Diagnosis: Normal"
                tvDesc.text = "Hemoglobin levels are within the healthy range. Continue maintain healthy diet."
                diagnosisBox.setBackgroundColor(0xFFF5FFF5.toInt())
                tvTitle.setTextColor(0xFF27AE60.toInt())
                tvDesc.setTextColor(0xFF27AE60.toInt())
                tvHbVal.setTextColor(0xFF27AE60.toInt())
            }
            "Mild" -> {
                tvTitle.text = "Diagnosis: Mild Anaemia"
                tvDesc.text = "Slight iron deficiency detected. Recommend dietary adjustments and follow-up."
                diagnosisBox.setBackgroundColor(0xFFFFF9F2.toInt())
                tvTitle.setTextColor(0xFFF2994A.toInt())
                tvDesc.setTextColor(0xFFF2994A.toInt())
                tvHbVal.setTextColor(0xFFF2994A.toInt())
            }
            "Moderate" -> {
                tvTitle.text = "Diagnosis: Moderate Anaemia"
                tvDesc.text = "Significant iron deficiency. Professional medical consultation is highly recommended."
                diagnosisBox.setBackgroundColor(0xFFFFF9F2.toInt())
                tvTitle.setTextColor(0xFFE67E22.toInt())
                tvDesc.setTextColor(0xFFE67E22.toInt())
                tvHbVal.setTextColor(0xFFE67E22.toInt())
            }
            "Severe" -> {
                tvTitle.text = "Diagnosis: Severe High Anaemia"
                tvDesc.text = "Extremely low hemoglobin levels. Immediate medical attention or hospitalization required."
                diagnosisBox.setBackgroundColor(0xFFFFF5F5.toInt())
                tvTitle.setTextColor(0xFFCC3333.toInt())
                tvDesc.setTextColor(0xFFCC3333.toInt())
                tvHbVal.setTextColor(0xFFCC3333.toInt())
                
                // Severe Alert Notification removed to prevent duplicates when viewing history
                // Alerts are now handled only upon initial test result (AnaemiaResultFragment) or background checks
            }
        }
    }

    private fun setupCharts(history: List<Map<String, Any>>, trendChart: TrendBarChartView, pieChart: PieChartView) {
        // Trend Chart (All records)
        val trendData = history.reversed().map {
            val dateStr = it["created_at"]?.toString() ?: ""
            val label = try {
                val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(dateStr)
                SimpleDateFormat("MMM dd", Locale.getDefault()).format(date!!)
            } catch (e: Exception) { "Test" }
            
            TrendBarChartView.HbData(
                label,
                (it["hb_level"] as? Number)?.toFloat() ?: 0f,
                it["severity"]?.toString() ?: "Normal"
            )
        }
        trendChart.setData(trendData)

        // Pie Chart (Overall distribution)
        val distribution = history.groupingBy { it["severity"]?.toString() ?: "Normal" }
            .eachCount()
            .mapValues { it.value.toFloat() }
        pieChart.setData(distribution)
    }

    private fun getSeverityLabel(hb: Float): String {
        return when {
            hb >= 11.0 -> "Normal"
            hb >= 10.0 -> "Mild"
            hb >= 7.0 -> "Moderate"
            else -> "Severe"
        }
    }
 
    private fun shareReport(hb: Float) {
        val sharedPref = requireActivity().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: return
        val week = sharedPref.getString("pregnancy_week", "28") ?: "28" // Default to 28 if missing
        val severity = getSeverityLabel(hb)

        // Pixel values are passed to this fragment, but we need to access them here. 
        // Best way is to store them in class properties or read from arguments again if possible.
        // Assuming arguments are accessible:
        val red = arguments?.getFloat("red_pixel", 0f) ?: 0f
        val green = arguments?.getFloat("green_pixel", 0f) ?: 0f
        val blue = arguments?.getFloat("blue_pixel", 0f) ?: 0f

        RetrofitClient.apiService.shareReport(username, hb, severity, week, red, green, blue).enqueue(object : retrofit2.Callback<ApiResponse> {
            override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    Toast.makeText(context, response.body()?.message, Toast.LENGTH_SHORT).show()
                } else {
                    val errorMsg = response.body()?.message ?: "Server Error: ${response.code()}"
                    Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                }
            }
            override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                Toast.makeText(context, "Network Error: ${t.message}", Toast.LENGTH_LONG).show()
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

                    val fileName = "PregSafe_Report_${System.currentTimeMillis()}.pdf"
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
