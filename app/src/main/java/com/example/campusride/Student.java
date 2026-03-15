package com.example.campusride;

public class Student {
    private String name;
    private String regNo;
    private String phone;
    private String paymentStatus; // "Paid" or "Pending"
    private String idStatus; // "ID Uploaded" or "Pending"
    private String role; // "Student" or "Staff"

    public Student(String name, String regNo, String phone, String paymentStatus, String idStatus) {
        this.name = name;
        this.regNo = regNo;
        this.phone = phone;
        this.paymentStatus = paymentStatus;
        this.idStatus = idStatus;
        this.role = "Student"; // Default
    }

    public Student(String name, String regNo, String phone, String paymentStatus, String idStatus, String role) {
        this.name = name;
        this.regNo = regNo;
        this.phone = phone;
        this.paymentStatus = paymentStatus;
        this.idStatus = idStatus;
        this.role = role;
    }

    public String getName() {
        return name;
    }

    public String getRegNo() {
        return regNo;
    }

    public String getPhone() {
        return phone;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public String getIdStatus() {
        return idStatus;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getInitial() {
        if (name != null && !name.isEmpty()) {
            return name.substring(0, 1).toUpperCase();
        }
        return "?";
    }
}