package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class PrescriptionListFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Reuse a generic list layout or create one? 
        // I'll assume R.layout.fragment_list_generic exists or use code implementation
        // But for safety, I'll use fragment_home (it usually has layout) or create a simple view programmatically
        // To be safe, let's create a new layout file too, or use an existing one that has a Recycler.
        // I will use `fragment_doctor_notifications` layout as a proxy if it exists, or `fragment_home`.
        // Better: Create `fragment_prescription_list.xml` next step.
        val view = inflater.inflate(R.layout.fragment_prescription_list, container, false)
        
        val recyclerView = view.findViewById<RecyclerView>(R.id.rv_prescription_list)
        recyclerView.layoutManager = LinearLayoutManager(context)
        
        loadPrescriptions(recyclerView)

        return view
    }

    private fun loadPrescriptions(recyclerView: RecyclerView, ) {
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""

        if (username.isNotEmpty()) {
            RetrofitClient.apiService.getPrescriptions(username).enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    if (response.isSuccessful && response.body()?.status == "success") {
                        val prescriptions = response.body()?.prescriptions ?: emptyList()
                        recyclerView.adapter = PrescriptionAdapter(prescriptions) { pres ->
                             val fragment = PrescriptionDetailFragment()
                             val bundle = Bundle()
                             bundle.putString("medicines", pres["medicines"]?.toString())
                             bundle.putString("doctor_username", pres["doctor_username"]?.toString())
                             bundle.putString("date", pres["timestamp"]?.toString())
                             fragment.arguments = bundle
                             (activity as? PatientDashboardActivity)?.loadFragment(fragment)
                        }
                    } else {
                         Toast.makeText(context, "No prescriptions found", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    Toast.makeText(context, "Failed to load: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}

class PrescriptionAdapter(
    private val list: List<Map<String, Any>>,
    private val onClick: (Map<String, Any>) -> Unit
) : RecyclerView.Adapter<PrescriptionAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(android.R.id.text1)
        val tvSubtitle: TextView = view.findViewById(android.R.id.text2)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        holder.tvTitle.text = "Prescription from ${item["doctor_username"]}"
        holder.tvSubtitle.text = item["timestamp"]?.toString()
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount() = list.size
}
