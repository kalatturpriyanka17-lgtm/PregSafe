package com.example.myapplication

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object WhatsAppShareHelper {
    
    fun shareReportToCaretaker(
        context: Context,
        reportType: String,
        reportSummary: String,
        caretakerPhone: String = "" // Remove default mock
    ) {
        val phone = if (caretakerPhone.isEmpty()) {
            CaretakerDataManager.getCaretakerPhone(context)
        } else {
            caretakerPhone
        }

        if (phone.isEmpty()) {
            Toast.makeText(context, "No caretaker added. Please add caretaker details in your profile first.", Toast.LENGTH_LONG).show()
            return
        }

        // Format phone number for WhatsApp
        val formattedPhone = formatPhoneNumber(phone)
        
        // Create report message
        val message = buildReportMessage(reportType, reportSummary)
        
        try {
            // Try to open WhatsApp with specific contact
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse("https://api.whatsapp.com/send?phone=$formattedPhone&text=${Uri.encode(message)}")
            intent.setPackage("com.whatsapp")
            context.startActivity(intent)
        } catch (e: Exception) {
            // If WhatsApp is not installed, try WhatsApp Business
            try {
                val intent = Intent(Intent.ACTION_VIEW)
                intent.data = Uri.parse("https://api.whatsapp.com/send?phone=$formattedPhone&text=${Uri.encode(message)}")
                intent.setPackage("com.whatsapp.w4b")
                context.startActivity(intent)
            } catch (e2: Exception) {
                // If neither is installed, open in browser
                try {
                    val intent = Intent(Intent.ACTION_VIEW)
                    intent.data = Uri.parse("https://api.whatsapp.com/send?phone=$formattedPhone&text=${Uri.encode(message)}")
                    context.startActivity(intent)
                } catch (e3: Exception) {
                    Toast.makeText(context, "WhatsApp not installed. Please install WhatsApp to share reports.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    
    /**
     * Format phone number for WhatsApp API
     * Removes spaces, dashes, and ensures it starts with country code
     */
    private fun formatPhoneNumber(phone: String): String {
        var formatted = phone.replace(" ", "").replace("-", "").replace("(", "").replace(")", "")
        
        // If number starts with 0, replace with country code (assuming India +91)
        if (formatted.startsWith("0")) {
            formatted = "91" + formatted.substring(1)
        }
        
        // If number doesn't start with +, add it
        if (!formatted.startsWith("+")) {
            formatted = "+$formatted"
        }
        
        return formatted
    }
    
    /**
     * Build formatted message for medical report
     */
    private fun buildReportMessage(reportType: String, summary: String): String {
        return """
🏥 *PregSafe Health Monitor*
📋 *Medical Report Alert*

*Report Type:* $reportType
*Date:* ${getCurrentDate()}

$summary

_This is an automated medical report from PregSafe Health Monitor app. Please review the details and consult with the doctor if needed._

💚 Stay healthy!
        """.trimIndent()
    }
    
    /**
     * Get current date in readable format
     */
    private fun getCurrentDate(): String {
        val sdf = java.text.SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", java.util.Locale.getDefault())
        return sdf.format(java.util.Date())
    }
    
    /**
     * Build Anaemia report summary
     */
    fun buildAnaemiaSummary(hbLevel: Float, classification: String): String {
        return """
*📊 Anaemia Report Summary*

*Hemoglobin Level:* $hbLevel g/dL
*Classification:* $classification

${getAnaemiaDescription(classification)}

*Recommendation:* ${getAnaemiaRecommendation(classification)}
        """.trimIndent()
    }
    
    /**
     * Build Hypertension report summary
     */
    fun buildHypertensionSummary(systolic: Int, diastolic: Int, classification: String): String {
        return """
*📊 Hypertension Report Summary*

*Blood Pressure:* $systolic/$diastolic mmHg
*Classification:* $classification

${getHypertensionDescription(classification)}

*Recommendation:* ${getHypertensionRecommendation(classification)}
        """.trimIndent()
    }
    
    /**
     * Build Fetal Growth report summary
     */
    fun buildFetalGrowthSummary(gestationalAge: Int, fetalWeight: Int, classification: String): String {
        return """
*📊 Fetal Growth Report Summary*

*Gestational Age:* $gestationalAge weeks
*Estimated Fetal Weight:* $fetalWeight grams
*Classification:* $classification

${getFetalGrowthDescription(classification)}

*Recommendation:* ${getFetalGrowthRecommendation(classification)}
        """.trimIndent()
    }
    
    // Helper methods for descriptions
    private fun getAnaemiaDescription(classification: String): String {
        return when (classification) {
            "Normal" -> "Hemoglobin levels are within the healthy range."
            "Mild" -> "Mild anaemia detected. Monitoring recommended."
            "Moderate" -> "Moderate anaemia detected. Medical attention advised."
            "Severe" -> "⚠️ Severe anaemia detected. Immediate medical attention required!"
            else -> "Please consult with your doctor."
        }
    }
    
    private fun getAnaemiaRecommendation(classification: String): String {
        return when (classification) {
            "Normal" -> "Maintain a balanced diet rich in iron."
            "Mild" -> "Increase iron-rich foods and consider supplements."
            "Moderate" -> "Consult doctor for iron supplementation."
            "Severe" -> "⚠️ Urgent doctor consultation required!"
            else -> "Consult your healthcare provider."
        }
    }
    
    private fun getHypertensionDescription(classification: String): String {
        return when (classification) {
            "Normal" -> "Blood pressure is within the healthy range."
            "High" -> "Elevated blood pressure detected. Monitoring needed."
            "Low" -> "Blood pressure is below the normal range."
            else -> "Please consult with your doctor."
        }
    }
    
    private fun getHypertensionRecommendation(classification: String): String {
        return when (classification) {
            "Normal" -> "Maintain healthy lifestyle and regular monitoring."
            "High" -> "Immediate medical consultation and low-salt diet advised."
            "Low" -> "Increase fluid intake and consult your healthcare provider."
            else -> "Consult your healthcare provider."
        }
    }
    
    private fun getFetalGrowthDescription(classification: String): String {
        return when (classification) {
            "Normal" -> "Fetal growth is progressing normally."
            "IUGR" -> "Intrauterine Growth Restriction detected. Monitoring needed."
            "LGA" -> "Large for Gestational Age. Monitoring recommended."
            else -> "Please consult with your doctor."
        }
    }
    
    private fun getFetalGrowthRecommendation(classification: String): String {
        return when (classification) {
            "Normal" -> "Continue regular prenatal checkups."
            "IUGR" -> "Frequent monitoring and nutritional support advised."
            "LGA" -> "Monitor for gestational diabetes and follow doctor's advice."
            else -> "Consult your healthcare provider."
        }
    }
}
