package com.example.myapplication

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.TextView
import androidx.fragment.app.Fragment
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ProfileFragment : Fragment() {

    private lateinit var pickImageLauncher: ActivityResultLauncher<String>
    private lateinit var profileImageView: ImageView
    private lateinit var tvProfileName: TextView
    private lateinit var tvProfileSpecialty: TextView
    private lateinit var tvProfileHospital: TextView
    private lateinit var tvProfileEmail: TextView
    private lateinit var tvProfileExperience: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)

        // Initialize views
        profileImageView = view.findViewById(R.id.iv_profile_photo)
        tvProfileName = view.findViewById(R.id.tv_profile_name)
        tvProfileSpecialty = view.findViewById(R.id.tv_profile_specialty)
        tvProfileHospital = view.findViewById(R.id.tv_profile_hospital)
        tvProfileEmail = view.findViewById(R.id.tv_profile_email)
        tvProfileExperience = view.findViewById(R.id.tv_profile_experience)

        // Load profile data from server
        loadProfileData()

        // Initialize the image picker launcher
        pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let {
                // profileImageView.setImageURI(it) // Will be updated by Glide after upload
                uploadImage(it)
            }
        }

        view.findViewById<View>(R.id.profile_photo_container).setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        view.findViewById<View>(R.id.btn_patient_history).setOnClickListener {
            val intent = Intent(requireContext(), PatientHistoryActivity::class.java)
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
        // Reload profile data when fragment resumes
        loadProfileData()
    }

    private fun loadProfileData() {
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""

        if (username.isEmpty()) {
            // If no username, show cached data
            displayCachedData()
            return
        }

        // Fetch fresh data from server
        RetrofitClient.apiService.getDoctorProfile(username).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val doctor = response.body()?.doctor
                    if (doctor != null) {
                        // Update SharedPreferences with fresh data
                        val editor = sharedPref.edit()
                        editor.putString("full_name", doctor["full_name"]?.toString() ?: "N/A")
                        editor.putString("email", doctor["email"]?.toString() ?: "N/A")
                        editor.putString("specialist", doctor["specialist"]?.toString() ?: "N/A")
                        editor.putString("experience", doctor["experience_years"]?.toString() ?: "0")
                        editor.putString("hospital", doctor["hospital_name"]?.toString() ?: "N/A")
                        editor.apply()

                        // Display the updated data
                        displayDoctorData(doctor)
                    }
                } else {
                    // If API fails, show cached data
                    displayCachedData()
                }
            }

            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                // If network fails, show cached data
                displayCachedData()
                Toast.makeText(requireContext(), "Using cached profile data", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun displayDoctorData(doctor: Map<String, Any>) {
        tvProfileName.text = doctor["full_name"]?.toString() ?: "N/A"
        tvProfileSpecialty.text = doctor["specialist"]?.toString() ?: "N/A"
        tvProfileHospital.text = doctor["hospital_name"]?.toString() ?: "N/A"
        tvProfileEmail.text = doctor["email"]?.toString() ?: "N/A"
        val years = doctor["experience_years"]?.toString() ?: "0"
        tvProfileExperience.text = "$years Years"

        // Load Profile Image
        val profileImage = doctor["profile_image"]?.toString()
        if (!profileImage.isNullOrEmpty()) {
            val imageUrl = RetrofitClient.BASE_URL + "uploads/profile_pics/" + profileImage
            com.bumptech.glide.Glide.with(this)
                .load(imageUrl)
                .placeholder(R.drawable.ic_doctor_profile_placeholder)
                .error(R.drawable.ic_doctor_profile_placeholder)
                .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                .into(profileImageView)
        }
    }

    private fun displayCachedData() {
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        tvProfileName.text = sharedPref.getString("full_name", "N/A")
        tvProfileSpecialty.text = sharedPref.getString("specialist", "N/A")
        tvProfileHospital.text = sharedPref.getString("hospital", "N/A")
        tvProfileEmail.text = sharedPref.getString("email", "N/A")
        val years = sharedPref.getString("experience", "0")
        tvProfileExperience.text = "$years Years"
        
        // Cached Image
        val profileImage = sharedPref.getString("profile_image", "")
        if (!profileImage.isNullOrEmpty()) {
             val imageUrl = RetrofitClient.BASE_URL + "uploads/profile_pics/" + profileImage
             com.bumptech.glide.Glide.with(this)
                .load(imageUrl)
                .placeholder(R.drawable.ic_doctor_profile_placeholder)
                .into(profileImageView)
        }
    }

    private fun uploadImage(uri: Uri) {
        val file = uriToFile(uri) ?: return
        val requestFile = okhttp3.RequestBody.create("image/*".tookhttp3MediaTypeOrNull(), file)
        val body = okhttp3.MultipartBody.Part.createFormData("profile_image", file.name, requestFile)
        
        val sharedPref = requireContext().getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "") ?: ""
        val usernameBody = okhttp3.RequestBody.create("text/plain".tookhttp3MediaTypeOrNull(), username)

        RetrofitClient.apiService.uploadProfileImage(body, usernameBody).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    Toast.makeText(requireContext(), "Profile photo updated", Toast.LENGTH_SHORT).show()
                    val newImage = response.body()?.image_url // The file name
                    if (!newImage.isNullOrEmpty()) {
                         val editor = sharedPref.edit()
                         editor.putString("profile_image", newImage)
                         editor.apply()
                         // Reload to show change
                         loadProfileData()
                    }
                } else {
                    Toast.makeText(requireContext(), "Upload failed: ${response.body()?.message}", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                Toast.makeText(requireContext(), "Upload error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun uriToFile(uri: Uri): java.io.File? {
        val contentResolver = requireContext().contentResolver
        val tempFile = java.io.File.createTempFile("temp_image", ".jpg", requireContext().cacheDir)
        try {
            val inputStream = contentResolver.openInputStream(uri) ?: return null
            val outputStream = java.io.FileOutputStream(tempFile)
            inputStream.copyTo(outputStream)
            inputStream.close()
            outputStream.close()
            return tempFile
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    private fun String.tookhttp3MediaTypeOrNull(): okhttp3.MediaType? {
        return okhttp3.MediaType.parse(this)
    }
}
