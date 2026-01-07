package com.example.myapplication

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class NotificationHelper(private val context: Context) {

    companion object {
        private const val CHANNEL_ID = "emergency_alerts"
        private const val CHANNEL_NAME = "Emergency Alerts"
        private const val CHANNEL_DESC = "Notifications for severe health conditions"
        private const val NOTIFICATION_ID = 101
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
                enableLights(true)
                lightColor = 0xFFFF0000.toInt() // Red
                enableVibration(true)
            }
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun showSevereAlert() {
        // Intent to open the app when notification is clicked
        val intent = Intent(context, PatientDashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pulse) // Using existing pulse icon
            .setContentTitle("RED ALERT: Severe Anaemia")
            .setContentText("Extremely low Hb levels detected. Please see a doctor immediately!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setColor(0xFFFF0000.toInt()) // Red color
            .setVibrate(longArrayOf(0, 500, 200, 500))

        with(NotificationManagerCompat.from(context)) {
            // Check for permission in a real app, but for this demo proceed
            notify(NOTIFICATION_ID, builder.build())
        }
    }

    fun showMonthlyReminder() {
        val intent = Intent(context, PatientDashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pulse)
            .setContentTitle("Anaemia Status Check")
            .setContentText("It's time to monitor your anaemia status. Keep your health in check!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setColor(0xFFFF4B4B.toInt()) // PregSafe Pink/Red

        with(NotificationManagerCompat.from(context)) {
            notify(102, builder.build())
        }
    }

    fun showSharedReportNotification(patientName: String, patientId: String, alertData: Map<String, String>? = null) {
        val intent = Intent(context, DoctorDashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            
            if (alertData != null) {
                putExtra("alert_type", alertData["alert_type"])
                putExtra("alert_message", alertData["alert_message"])
                putExtra("patient_username", alertData["patient_username"])
                putExtra("timestamp", alertData["timestamp"])
                putExtra("patient_name", patientName)
                putExtra("patient_id", patientId)
                
                // Helper for activity routing
                if (alertData["alert_type"] == "query_reply") {
                     putExtra("TARGET_FRAGMENT", "PATIENT_REPLY")
                }
            }
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context, System.currentTimeMillis().toInt(), intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (alertData != null && alertData["alert_type"] == "query_reply") "Patient Replied" else "Medical Report Shared"
        val text = if (alertData != null && alertData["alert_type"] == "query_reply") "Patient $patientName has replied to your query." else "Patient $patientName ($patientId) has shared a medical report."

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pulse)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setColor(0xFFFBC02D.toInt()) // Yellow tint

        with(NotificationManagerCompat.from(context)) {
             // Unique ID based on time to allow multiple notifications
            notify(System.currentTimeMillis().toInt(), builder.build())
        }
    }
}
