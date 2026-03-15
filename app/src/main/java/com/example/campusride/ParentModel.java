package com.example.campusride;

public class ParentModel {
    private String id;
    private String username;
    private String email;
    private String phone;
    private String address;
    private String studentRegNo;
    private String studentId;

    // Additional fields for Parent Control
    private String studentName;
    private String busNumber;
    private String sector;
    private String stopName;
    private String year;
    private String paymentStatus; // "PAID" or "PENDING"
    private String course;

    public ParentModel(String id, String username, String email, String phone, String address, String studentRegNo,
            String studentId) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.studentRegNo = studentRegNo;
        this.studentId = studentId;
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddress() {
        return address;
    }

    public String getStudentRegNo() {
        return studentRegNo;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getBusNumber() {
        return busNumber;
    }

    public void setBusNumber(String busNumber) {
        this.busNumber = busNumber;
    }

    public String getSector() {
        return sector;
    }

    public void setSector(String sector) {
        this.sector = sector;
    }

    public String getStopName() {
        return stopName;
    }

    public void setStopName(String stopName) {
        this.stopName = stopName;
    }

    public String getYear() {
        return year;
    }

    public void setYear(String year) {
        this.year = year;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getCourse() {
        return course;
    }

    public void setCourse(String course) {
        this.course = course;
    }
}
