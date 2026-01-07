package com.example.myapplication

data class DoctorRequest(
    val doctor_id: String,
    val doctor_name: String,
    val hospital_name: String,
    val specialization: String,
    val experience_years: Int,
    val email: String,
    val username: String,
    val password: String
)
