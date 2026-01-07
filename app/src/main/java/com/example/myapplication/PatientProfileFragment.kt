package com.example.myapplication

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

class PatientProfileFragment : Fragment() {

    private lateinit var pickImageLauncher: ActivityResultLauncher<String>
    private lateinit var profileImageView: ImageView
    private lateinit var uploadProgressBar: ProgressBar

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_patient_profile, container, false)

        profileImageView = view.findViewById(R.id.iv_profile_photo)
        uploadProgressBar = view.findViewById(R.id.pb_profile_upload)
        
        // Load cached image immediately if available
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val cachedImage = sharedPref.getString("profile_image", "") ?: ""
        if (cachedImage.isNotEmpty() && cachedImage != "null") {
            val imageUrl = RetrofitClient.BASE_URL + "uploads/profile_pics/$cachedImage"
            Glide.with(this)
                .load(imageUrl)
                .placeholder(R.drawable.ic_doctor_profile_placeholder)
                .error(R.drawable.ic_doctor_profile_placeholder)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(profileImageView)
        }

        // Initialize the image picker launcher
        pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let {
                uploadImageToServer(it)
            }
        }

        view.findViewById<View>(R.id.profile_photo_container).setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        // Load patient data
        loadPatientData(view)
        
        // Setup Caretaker Section
        setupCaretakerSection(view)

        view.findViewById<View>(R.id.btn_medical_history).setOnClickListener {
            val intent = Intent(requireContext(), MedicalHistoryActivity::class.java)
            startActivity(intent)
        }

        view.findViewById<View>(R.id.btn_security_settings).setOnClickListener {
            val intent = Intent(requireContext(), SecuritySettingsActivity::class.java)
            startActivity(intent)
        }

        view.findViewById<Button>(R.id.btn_logout).setOnClickListener {
            val intent = Intent(requireContext(), LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            requireActivity().finish()
        }

        return view
    }

    override fun onResume() {
        super.onResume()
        // Refresh UI when returning to fragment (e.g. from AddCaretakerActivity)
        view?.let { updateCaretakerUI(it) }
    }

    private fun setupCaretakerSection(view: View) {
        val btnAdd = view.findViewById<View>(R.id.btn_add_caretaker)
        val btnEdit = view.findViewById<View>(R.id.btn_edit_caretaker)

        btnAdd.setOnClickListener {
            val intent = Intent(requireContext(), AddCaretakerActivity::class.java)
            startActivity(intent)
        }

        btnEdit.setOnClickListener {
            val intent = Intent(requireContext(), AddCaretakerActivity::class.java)
            startActivity(intent)
        }

        updateCaretakerUI(view)
    }

    private fun updateCaretakerUI(view: View) {
        val layoutAdd = view.findViewById<View>(R.id.layout_add_caretaker) ?: return
        val layoutDetails = view.findViewById<View>(R.id.layout_caretaker_details) ?: return
        val btnEdit = view.findViewById<View>(R.id.btn_edit_caretaker) ?: return

        if (CaretakerDataManager.hasCaretaker(requireContext())) {
            layoutAdd.visibility = View.GONE
            layoutDetails.visibility = View.VISIBLE
            btnEdit.visibility = View.VISIBLE
            
            view.findViewById<TextView>(R.id.tv_caretaker_name).text = CaretakerDataManager.getCaretakerName(requireContext())
            view.findViewById<TextView>(R.id.tv_caretaker_relation).text = CaretakerDataManager.getCaretakerRelation(requireContext())
            view.findViewById<TextView>(R.id.tv_caretaker_mobile).text = CaretakerDataManager.getCaretakerPhone(requireContext())
        } else {
            layoutAdd.visibility = View.VISIBLE
            layoutDetails.visibility = View.GONE
            btnEdit.visibility = View.GONE
        }
    }

    private fun loadPatientData(view: View) {
        val sharedPref = requireActivity().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""

        if (username.isEmpty()) {
            Toast.makeText(requireContext(), "Session expired. Please login again.", Toast.LENGTH_SHORT).show()
            return
        }

        // Fetch patient data from backend
        RetrofitClient.apiService.getPatientProfile(username).enqueue(object : retrofit2.Callback<ApiResponse> {
            override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val patient = response.body()?.patient
                    patient?.let {
                        // Update SharedPreferences with fresh data
                        val editor = sharedPref.edit()
                        editor.putString("full_name", it["full_name"]?.toString() ?: "N/A")
                        editor.putString("email", it["email"]?.toString() ?: "N/A")
                        editor.putString("patient_id_code", it["patient_id_code"]?.toString() ?: "N/A")
                        editor.putString("pregnancy_week", it["pregnancy_week"]?.toString() ?: "0")
                        editor.putString("mobile_number", it["mobile_number"]?.toString() ?: "N/A")
                        editor.putString("health_issues", it["health_issues"]?.toString() ?: "")
                        
                        // Sync Caretaker Data to Local Cache (Defensively)
                        val cName = it["caretaker_name"]?.toString() ?: ""
                        val cRelation = it["caretaker_relationship"]?.toString() ?: ""
                        val cMobile = it["caretaker_mobile"]?.toString() ?: ""
                        
                        // Only update local cache if we got actual data from server
                        // This prevents local data from "disappearing" if sync response is empty
                        if (cName.isNotEmpty()) {
                            CaretakerDataManager.saveCaretaker(requireContext(), cName, cRelation, cMobile)
                        } 
                        
                        editor.apply()
                        
                        // Refresh UI from local cache (which now has the best available data)
                        updateCaretakerUI(view)

                        view.findViewById<TextView>(R.id.tv_patient_id).text = "#${it["patient_id_code"] ?: "N/A"}"
                        view.findViewById<TextView>(R.id.tv_patient_name).text = it["full_name"]?.toString() ?: "N/A"
                        
                        val week = it["pregnancy_week"]?.toString() ?: "0"
                        view.findViewById<TextView>(R.id.tv_pregnancy_week).text = "$week Weeks"
                        
                        view.findViewById<TextView>(R.id.tv_mobile).text = it["mobile_number"]?.toString() ?: "N/A"
                        view.findViewById<TextView>(R.id.tv_email).text = it["email"]?.toString() ?: "N/A"
                        view.findViewById<TextView>(R.id.tv_health_issues).text = it["health_issues"]?.toString() ?: "No health issues recorded"

                        // Load Profile Image
                        val profileImage = it["profile_image"]?.toString() ?: ""
                        if (profileImage.isNotEmpty() && profileImage != "null") {
                            // Update SharedPreferences for caching
                            sharedPref.edit().putString("profile_image", profileImage).apply()
                            
                            val imageUrl = RetrofitClient.BASE_URL + "uploads/profile_pics/$profileImage"
                            Glide.with(this@PatientProfileFragment)
                                .load(imageUrl)
                                .placeholder(R.drawable.ic_doctor_profile_placeholder)
                                .error(R.drawable.ic_doctor_profile_placeholder)
                                .diskCacheStrategy(DiskCacheStrategy.ALL)
                                .into(profileImageView)
                        }
                    }
                } else {
                    Toast.makeText(requireContext(), "Failed to load profile data", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                Toast.makeText(requireContext(), "Network error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun uploadImageToServer(uri: Uri) {
        val sharedPref = requireActivity().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""

        if (username.isEmpty()) return

        val file = getFileFromUri(uri)
        if (file == null) {
            Toast.makeText(requireContext(), "Failed to process image", Toast.LENGTH_SHORT).show()
            return
        }

        val requestFile = RequestBody.create(MediaType.parse("image/*"), file)
        val body = MultipartBody.Part.createFormData("profile_image", file.name, requestFile)
        val usernameBody = RequestBody.create(MediaType.parse("text/plain"), username)

        uploadProgressBar.visibility = View.VISIBLE
        Toast.makeText(requireContext(), "Uploading photo...", Toast.LENGTH_SHORT).show()

        RetrofitClient.apiService.uploadProfileImage(body, usernameBody).enqueue(object : retrofit2.Callback<ApiResponse> {
            override fun onResponse(call: retrofit2.Call<ApiResponse>, response: retrofit2.Response<ApiResponse>) {
                uploadProgressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.status == "success") {
                    Toast.makeText(requireContext(), "Profile photo updated", Toast.LENGTH_SHORT).show()
                    val newImage = response.body()?.image_url ?: ""
                    if (newImage.isNotEmpty()) {
                        // Update cache immediately
                        val sharedPref = requireContext().getSharedPreferences("UserSession", Context.MODE_PRIVATE)
                        sharedPref.edit().putString("profile_image", newImage).apply()
                        
                        val imageUrl = RetrofitClient.BASE_URL + "uploads/profile_pics/$newImage"
                        Glide.with(this@PatientProfileFragment)
                            .load(imageUrl)
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .into(profileImageView)
                    }
                } else {
                    val msg = response.body()?.message ?: "Upload failed"
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: retrofit2.Call<ApiResponse>, t: Throwable) {
                uploadProgressBar.visibility = View.GONE
                Toast.makeText(requireContext(), "Network error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun getFileFromUri(uri: Uri): File? {
        val currentContext = context ?: return null
        try {
            val inputStream: InputStream? = currentContext.contentResolver.openInputStream(uri)
            val file = File(currentContext.cacheDir, "profile_upload.jpg")
            val outputStream = FileOutputStream(file)
            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            return file
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
}
