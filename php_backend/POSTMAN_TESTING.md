# Postman API Testing Guide

## Base URL
`http://192.168.31.130/php_backend/` (Change IP if your computer IP has changed)

---

## 1. Login (POST)
- **URL**: `login.php`
- **Body Type**: `raw/JSON`
- **Body**:
```json
{
    "username": "admin",
    "password": "admin123",
    "role": "admin"
}
```

---

## 2. Add Doctor - ADMIN ONLY (POST)
- **URL**: `add_doctor.php`
- **Body Type**: `raw/JSON`
- **Body**:
```json
{
    "username": "doc_test",
    "password": "password123",
    "email": "doctor@test.com",
    "full_name": "Dr. Alice Brown",
    "doctor_id_code": "D-789",
    "hospital_name": "St. Luke's Hospital",
    "specialist": "Obstetrician",
    "experience_years": 8
}
```

---

## 3. Register Patient (POST)
- **URL**: `register.php`
- **Body Type**: `raw/JSON`
- **Body**:
```json
{
    "username": "patient_test",
    "password": "password123",
    "email": "patient@test.com",
    "role": "patient",
    "full_name": "Jane Doe"
}
```

---

## Summary of Backend Files (XAMPP `htdocs/php_backend`)

1. `config.php`: Database connection settings.
2. `database.sql`: MySQL Schema (Run this in PHPMyAdmin).
3. `login.php`: Handles user authentication.
4. `register.php`: Handles general user registration (Patient/Doctor).
5. `add_doctor.php`: Admin tool to add Doctors with full professional details.
6. `update_credentials.php`: Allows users to update their username and password.
7. `add_patient.php`: Allows Doctors to register patients with clinical details.
8. `forgot_password.php`: Resets user password based on email.
```
