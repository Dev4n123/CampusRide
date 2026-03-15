package com.example.campusride;

public class BusStudentModel {
    public String studentId;
    public String studentName;
    public String registerNo;
    public String contactNo;
    public String busNumber;
    public String routeName;
    public String sector;
    public String status;

    public BusStudentModel() {}

    public BusStudentModel(String studentId, String studentName, String registerNo,
                           String contactNo, String busNumber, String routeName,
                           String sector, String status) {
        this.studentId   = studentId;
        this.studentName = studentName;
        this.registerNo  = registerNo;
        this.contactNo   = contactNo;
        this.busNumber   = busNumber;
        this.routeName   = routeName;
        this.sector      = sector;
        this.status      = status;
    }
}