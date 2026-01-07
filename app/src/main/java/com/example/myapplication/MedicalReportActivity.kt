package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MedicalReportActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_medical_report)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        val hbLevel = intent.getFloatExtra("hb_level", 0f)
        setupReport(hbLevel)

        findViewById<ImageView>(R.id.btn_back).setOnClickListener { finish() }
        
        findViewById<ImageView>(R.id.btn_download).setOnClickListener {
            downloadReport()
        }

        findViewById<android.view.View>(R.id.btn_share_doctor).setOnClickListener {
            shareReport("Doctor")
        }

        findViewById<android.view.View>(R.id.btn_share_caretaker).setOnClickListener {
            shareReport("Caretaker")
        }
    }

    private fun setupReport(hb: Float) {
        val tvDate = findViewById<TextView>(R.id.tv_date)
        val tvDiagnosisTitle = findViewById<TextView>(R.id.tv_diagnosis_title)
        val tvDiagnosisDesc = findViewById<TextView>(R.id.tv_diagnosis_desc)
        val tvHbVal = findViewById<TextView>(R.id.tv_hb_val)

        val currentDate = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())
        tvDate.text = currentDate
        tvHbVal.text = String.format("%.1f g/dL", hb)

        val severity = when {
            hb >= 11f -> "Normal"
            hb >= 10f -> "Mild"
            hb >= 7f -> "Moderate"
            else -> "Severe"
        }

        tvDiagnosisTitle.text = "Diagnosis: Anaemia ($severity Severity)"
        
        tvDiagnosisDesc.text = when (severity) {
            "Normal" -> "Patient's hemoglobin levels are healthy. Regular monitoring is advised."
            "Mild" -> "Patient show signs of mild iron deficiency. Dietary adjustment recommended."
            "Moderate" -> "Moderate anaemia detected. Consult doctor for oral iron therapy."
            else -> "Severe anaemia requiring immediate medical attention and specialist consult."
        }
    }

    private fun downloadReport() {
        val container = findViewById<android.view.ViewGroup>(R.id.report_document_container)
        
        // 1. Create Bitmap from View
        val bitmap = Bitmap.createBitmap(container.width, container.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        container.draw(canvas)

        // 2. Create PDF
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        page.canvas.drawBitmap(bitmap, 0f, 0f, null)
        pdfDocument.finishPage(page)

        // 3. Save PDF
        val fileName = "PregSafe_Report_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.pdf"
        
        try {
            val outputStream: OutputStream?
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = contentResolver
                val contentValues = android.content.ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                outputStream = uri?.let { resolver.openOutputStream(it) }
            } else {
                val filePath = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), fileName)
                outputStream = FileOutputStream(filePath)
            }

            outputStream?.use {
                pdfDocument.writeTo(it)
                Toast.makeText(this, "Report downloaded to Downloads folder", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to download report: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            pdfDocument.close()
        }
    }
    private fun shareReport(target: String) {
        val shareIntent = Intent(Intent.ACTION_SEND)
        shareIntent.type = "text/plain"
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "PregSafe Medical Report")
        shareIntent.putExtra(Intent.EXTRA_TEXT, "Sharing PregSafe Medical Analysis Report with $target. Result: Anaemia Check Completed.")
        startActivity(Intent.createChooser(shareIntent, "Share via"))
    }
}
