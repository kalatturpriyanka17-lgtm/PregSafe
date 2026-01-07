package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.widget.ImageView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response


class PatientAlertsFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_patient_alerts, container, false)
        
        
        // Setup Header Buttons (Keep existing navigations if needed)
        // Ideally these should be tabs or separate sections, but keeping them for now
        
        // Note: Actual prescription list is shown in PrescriptionListFragment
        
        
        // WAIT: The previous file read of PatientAlertsFragment showed buttons:
        // btn_view_prescription, btn_reply_query, btn_view_diet.
        // To make "Notifications" work, I should probably REPLACE the "View Prescription" button logic
        // with a list OR make clicking "View Prescription" open a list of prescriptions.
        
        // Let's modify the "View Prescription" button to open a NEW Fragment "PrescriptionListFragment"
        // This is safer than breaking the existing layout.
        val recyclerView = view.findViewById<RecyclerView>(R.id.rv_alerts)
        recyclerView.layoutManager = LinearLayoutManager(context)
        
        loadAlerts(recyclerView)
        markAlertsRead()

        return view
    }

    private fun loadAlerts(recyclerView: RecyclerView) {
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""

        if (username.isNotEmpty()) {
            RetrofitClient.apiService.getUnreadPatientAlerts(username).enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    if (response.isSuccessful && response.body()?.status == "success") {
                        val alerts = response.body()?.alerts ?: emptyList()
                        if (alerts.isEmpty()) {
                            Toast.makeText(context, "No alerts found for: $username", Toast.LENGTH_SHORT).show()
                        } else {
                            // Toast.makeText(context, "Found ${alerts.size} alerts", Toast.LENGTH_SHORT).show()
                        }
                        recyclerView.adapter = PatientAlertAdapter(alerts) { alert ->
                            handleAlertClick(alert)
                        }
                    } else {
                         Toast.makeText(context, "Failed to fetch alerts: ${response.message()}", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                     Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                }
            })
        } else {
             Toast.makeText(context, "Error: Unknown User", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleAlertClick(alert: Map<String, Any>) {
        val type = alert["alert_type"]?.toString() ?: ""
        val activity = activity as? PatientDashboardActivity ?: return

        when (type) {
            "prescription" -> {
                activity.loadFragment(PrescriptionListFragment())
            }
            "query" -> {
                val fragment = PatientQueryReplyFragment()
                val bundle = Bundle()
                bundle.putString("doctor_username", alert["doctor_username"]?.toString())
                bundle.putString("message", alert["message"]?.toString())
                fragment.arguments = bundle
                activity.loadFragment(fragment)
            }
            "diet" -> {
                val fragment = DietCareDetailFragment()
                val bundle = Bundle()
                bundle.putString("doctor_username", alert["doctor_username"]?.toString())
                bundle.putString("diet_plan", alert["message"]?.toString())
                fragment.arguments = bundle
                activity.loadFragment(fragment)
            }
        }
    }

    private fun markAlertsRead() {
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""

        if (username.isNotEmpty()) {
            RetrofitClient.apiService.markPatientAlertsRead(username).enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                }
                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                }
            })
        }
    }
}

class PatientAlertAdapter(
    private val alerts: List<Map<String, Any>>,
    private val onClick: (Map<String, Any>) -> Unit
) : RecyclerView.Adapter<PatientAlertAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tv_title)
        val tvMessage: TextView = view.findViewById(R.id.tv_message)
        val tvTime: TextView = view.findViewById(R.id.tv_time)
        val ivIcon: ImageView = view.findViewById(R.id.iv_icon)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        // Reuse a generic card layout for each alert
        // I will create a simple layout for the alert item next
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_patient_alert, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val alert = alerts[position]
        val type = alert["alert_type"]?.toString() ?: ""
        
        holder.tvTitle.text = when(type) {
            "prescription" -> "New Prescription"
            "query" -> "Clinical Query"
            "diet" -> "Diet Plan"
            else -> "New Notification"
        }
        
        holder.tvMessage.text = alert["message"]?.toString()
        holder.tvTime.text = alert["created_at"]?.toString()
        
        val iconRes = when(type) {
            "prescription" -> R.drawable.ic_pulse
            "query", "diet" -> R.drawable.ic_edit
            else -> R.drawable.ic_notifications_bell
        }
        holder.ivIcon.setImageResource(iconRes)
        
        holder.itemView.setOnClickListener { onClick(alert) }
    }

    override fun getItemCount() = alerts.size
}
