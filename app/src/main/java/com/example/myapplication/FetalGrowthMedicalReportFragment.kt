package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.content.ContentValues
import android.provider.MediaStore
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FetalGrowthMedicalReportFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_fetal_growth_medical_report, container, false)

        val gestationalAge = arguments?.getInt("gestational_age") ?: 24
        val fetalWeight = arguments?.getInt("fetal_weight") ?: 600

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
                ContextCompat.checkSelfPermission(requireContext(), android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.WRITE_EXTERNAL_STORAGE), 1002)
            } else {
                view.findViewById<View>(R.id.report_document_container)?.let { 
                    downloadReport(it)
                }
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
                val pName = arguments?.getString("patient_name") ?: "Unknown"
                val pId = arguments?.getString("patient_id") ?: ""
                val pUser = arguments?.getString("patient_username") ?: ""
                
                bundle.putString("patient_name", pName)
                bundle.putString("patient_id", pId)
                bundle.putString("patient_username", pUser)
                fragment.arguments = bundle
                (activity as? DoctorDashboardActivity)?.loadFragment(fragment)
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
        } else {
            doctorContainer?.visibility = View.GONE
            shareContainer?.visibility = View.VISIBLE

            view.findViewById<View>(R.id.btn_share_doctor).setOnClickListener {
                shareReportWithDoctor(fetalWeight, gestationalAge)
            }

            view.findViewById<View>(R.id.btn_share_caretaker).setOnClickListener {
                // Get classification for the report
                val classification = classifyFetalGrowth(fetalWeight, gestationalAge)
                
                // Build report summary
                val summary = WhatsAppShareHelper.buildFetalGrowthSummary(
                    gestationalAge,
                    fetalWeight,
                    classification
                )
                
                // Share to caretaker via WhatsApp
                WhatsAppShareHelper.shareReportToCaretaker(
                    requireContext(),
                    "Fetal Growth Report",
                    summary
                )
                
                Toast.makeText(requireContext(), "Opening WhatsApp to share with caretaker...", Toast.LENGTH_SHORT).show()
            }
        }

        updateUI(view, gestationalAge, fetalWeight)
        setupPatientInfo(view, isDoctorView, arguments)

        return view
    }

    private fun updateUI(view: View, gestationalAge: Int, fetalWeight: Int) {
        val tvDate = view.findViewById<TextView>(R.id.tv_date)
        val tvFetalWeight = view.findViewById<TextView>(R.id.tv_fetal_weight)
        val tvGestationalAge = view.findViewById<TextView>(R.id.tv_gestational_age)
        val tvClassificationTitle = view.findViewById<TextView>(R.id.tv_classification_title)
        val tvClassificationDesc = view.findViewById<TextView>(R.id.tv_classification_desc)
        val diagnosisBox = view.findViewById<View>(R.id.diagnosis_box)
        val growthChart = view.findViewById<FetalGrowthChartView>(R.id.growth_chart)
        val tvDietCare = view.findViewById<TextView>(R.id.tv_diet_care)

        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        tvDate.text = sdf.format(Date())

        tvFetalWeight.text = fetalWeight.toString()
        tvGestationalAge.text = "at $gestationalAge weeks"

        // Classification Logic
        val classification = classifyFetalGrowth(fetalWeight, gestationalAge)

        // Set chart data
        growthChart.setData(gestationalAge, fetalWeight)

        // Update UI based on classification
        val colorCode: Int
        val bgTint: Int
        val description: String
        val dietText: String

        when (classification) {
            "Normal" -> {
                colorCode = 0xFF2ECC71.toInt()
                bgTint = 0xFFE8F5E9.toInt()
                description = "Fetal growth is within normal range. Continue regular prenatal care and maintain a balanced diet."
                dietText = "DIET CARE: Balanced nutrition. Maintain standard prenatal vitamins, protein intake (lean meats, fish, eggs), and moderate exercise. Include fruits, vegetables, and whole grains."
            }
            "IUGR" -> {
                colorCode = 0xFFF39C12.toInt()
                bgTint = 0xFFFFF3E0.toInt()
                description = "Intrauterine Growth Restriction detected. Fetal weight is below expected range. Increased monitoring and nutritional support recommended."
                dietText = "DIET CARE: High calorie & protein intake. Increase intake of dairy products, eggs, nuts, lentils, and lean meats. Ensure adequate rest and frequent medical monitoring. Consider protein supplements if advised by doctor."
            }
            "LGA" -> {
                colorCode = 0xFFE74C3C.toInt()
                bgTint = 0xFFFFEBEE.toInt()
                description = "Large for Gestational Age detected. Fetal weight is above expected range. Glucose monitoring and dietary management recommended."
                dietText = "DIET CARE: Glucose monitoring required. Manage carbohydrate intake, avoid sugary foods and refined carbs. Prioritize high-fiber vegetables, lean protein, and complex carbohydrates. Monitor blood sugar levels regularly."
            }
            else -> {
                colorCode = 0xFF95A5A6.toInt()
                bgTint = 0xFFECEFF1.toInt()
                description = "Classification unavailable."
                dietText = "Please consult your healthcare provider."
            }
        }

        tvClassificationTitle.text = "Classification: $classification"
        tvClassificationTitle.setTextColor(colorCode)
        tvClassificationDesc.text = description
        tvClassificationDesc.setTextColor(colorCode)
        diagnosisBox.background.setTint(bgTint)
        tvDietCare.text = dietText
    }

    private fun shareReportWithDoctor(weight: Int, ga: Int) {
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""
        
        if (username.isEmpty()) return
        
        val severity = classifyFetalGrowth(weight, ga)
        
        Toast.makeText(requireContext(), "Sharing with Doctor...", Toast.LENGTH_SHORT).show()
        
        RetrofitClient.apiService.shareFetalGrowthReport(username, weight, ga, severity)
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

    private fun classifyFetalGrowth(efw: Int, ga: Int): String {
        val p10Val = getPercentileValue(ga.toFloat(), FetalGrowthChartView.P10)
        val p90Val = getPercentileValue(ga.toFloat(), FetalGrowthChartView.P90)
        
        return when {
            efw < p10Val -> "IUGR"
            efw > p90Val -> "LGA"
            else -> "Normal"
        }
    }

    private fun getPercentileValue(ga: Float, pArray: FloatArray): Float {
        val weeks = FetalGrowthChartView.WEEKS
        if (ga <= weeks.first()) return pArray.first()
        if (ga >= weeks.last()) return pArray.last()
        
        for (i in 0 until weeks.size - 1) {
            if (ga >= weeks[i] && ga <= weeks[i+1]) {
                val t = (ga - weeks[i]) / (weeks[i+1] - weeks[i])
                return pArray[i] + t * (pArray[i+1] - pArray[i])
            }
        }
        return pArray.first()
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

                    val fileName = "Fetal_Growth_Report_${System.currentTimeMillis()}.pdf"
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
