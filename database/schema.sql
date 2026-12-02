CREATE DATABASE IF NOT EXISTS smart_emergency;
USE smart_emergency;

CREATE TABLE IF NOT EXISTS users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(150) NOT NULL UNIQUE,
  password_hash VARCHAR(300) NOT NULL,
  role ENUM('ADMIN','USER') NOT NULL DEFAULT 'USER',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS hospitals (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(150) NOT NULL,
  address VARCHAR(255) NOT NULL,
  phone VARCHAR(30),
  emergency_beds INT NOT NULL DEFAULT 0,
  status ENUM('AVAILABLE','BUSY','UNAVAILABLE') NOT NULL DEFAULT 'AVAILABLE'
);

CREATE TABLE IF NOT EXISTS ambulances (
  id INT AUTO_INCREMENT PRIMARY KEY,
  vehicle_number VARCHAR(30) NOT NULL UNIQUE,
  driver_name VARCHAR(100) NOT NULL,
  phone VARCHAR(30),
  location VARCHAR(180) NOT NULL,
  status ENUM('AVAILABLE','ON_CALL','MAINTENANCE') NOT NULL DEFAULT 'AVAILABLE'
);

CREATE TABLE IF NOT EXISTS blood_donors (
  id INT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(100) NOT NULL,
  blood_group ENUM('A+','A-','B+','B-','AB+','AB-','O+','O-') NOT NULL,
  phone VARCHAR(30) NOT NULL,
  location VARCHAR(180) NOT NULL,
  available BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS emergency_requests (
  id INT AUTO_INCREMENT PRIMARY KEY,
  requester_id INT NOT NULL,
  patient_name VARCHAR(100) NOT NULL,
  emergency_type VARCHAR(80) NOT NULL,
  blood_group VARCHAR(5),
  location VARCHAR(255) NOT NULL,
  details TEXT,
  priority ENUM('LOW','MEDIUM','HIGH','CRITICAL') NOT NULL DEFAULT 'MEDIUM',
  status ENUM('PENDING','ACCEPTED','IN_PROGRESS','COMPLETED','CANCELLED') NOT NULL DEFAULT 'PENDING',
  assigned_ambulance_id INT NULL,
  assigned_hospital_id INT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_request_user FOREIGN KEY (requester_id) REFERENCES users(id),
  CONSTRAINT fk_request_ambulance FOREIGN KEY (assigned_ambulance_id) REFERENCES ambulances(id) ON DELETE SET NULL,
  CONSTRAINT fk_request_hospital FOREIGN KEY (assigned_hospital_id) REFERENCES hospitals(id) ON DELETE SET NULL
);

-- Demo resources. Replace these with verified local information before real use.
INSERT IGNORE INTO hospitals (id,name,address,phone,emergency_beds,status) VALUES
(1,'City General Hospital','Demo Road, Chennai','044-00000000',8,'AVAILABLE'),
(2,'Community Care Hospital','Sample Street, Chennai','044-00000001',3,'BUSY');
INSERT IGNORE INTO ambulances (id,vehicle_number,driver_name,phone,location,status) VALUES
(1,'TN-DEMO-1001','Demo Driver','9000000001','Central Chennai','AVAILABLE'),
(2,'TN-DEMO-1002','Demo Driver 2','9000000002','South Chennai','ON_CALL');
INSERT IGNORE INTO blood_donors (id,full_name,blood_group,phone,location,available) VALUES
(1,'Demo Donor A','O+','9000000011','Central Chennai',TRUE),
(2,'Demo Donor B','A+','9000000012','North Chennai',TRUE);
