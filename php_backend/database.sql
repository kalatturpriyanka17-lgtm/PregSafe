CREATE DATABASE IF NOT EXISTS pregsafe_db;
USE pregsafe_db;

CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100) NOT NULL,
    role ENUM('admin', 'doctor', 'patient') NOT NULL,
    full_name VARCHAR(100),
    doctor_id_code VARCHAR(50),
    hospital_name VARCHAR(100),
    specialist VARCHAR(100),
    experience_years INT,
    patient_id_code VARCHAR(50),
    pregnancy_week INT,
    mobile_number VARCHAR(15),
    health_issues TEXT,
    added_by VARCHAR(50), -- Username of the doctor who added this patient
    fcm_token TEXT DEFAULT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS hypertension_records (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    systolic INT NOT NULL,
    diastolic INT NOT NULL,
    blood_sugar FLOAT,
    body_temp FLOAT,
    heart_rate INT,
    severity VARCHAR(50) NOT NULL,
    symptoms TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS doctor_alerts (
    id INT AUTO_INCREMENT PRIMARY KEY,
    doctor_username VARCHAR(50) NOT NULL,
    patient_username VARCHAR(50) NOT NULL,
    patient_name VARCHAR(100) NOT NULL,
    patient_id VARCHAR(50) NOT NULL,
    alert_type VARCHAR(50) NOT NULL,
    alert_message TEXT,
    severity VARCHAR(20),
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_read BOOLEAN DEFAULT FALSE
);

-- PRE-REGISTERED ADMIN ACCOUNT
-- Username: admin
-- Password: admin123 (In production, this should be hashed)
INSERT INTO users (username, password, email, role, full_name) 
VALUES ('admin', 'admin123', 'kalatturpriyanka17@gmail.com', 'admin', 'System Administrator')
ON DUPLICATE KEY UPDATE email='kalatturpriyanka17@gmail.com';

CREATE TABLE IF NOT EXISTS anaemia_history (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    red_pixel FLOAT NOT NULL,
    green_pixel FLOAT NOT NULL,
    blue_pixel FLOAT NOT NULL,
    hb_level FLOAT NOT NULL,
    severity VARCHAR(20) NOT NULL,
    symptoms TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX (username)
);
