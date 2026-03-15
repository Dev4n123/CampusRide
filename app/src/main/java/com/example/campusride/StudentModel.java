package com.example.campusride;

public class StudentModel {

    private String id;
    private String name;
    private String registerNo;
    private String phone;
    private String busNumber;
    private String feeStatus;
    private String idStatus;

    public StudentModel(String id,
                        String name,
                        String registerNo,
                        String phone,
                        String busNumber,
                        String feeStatus,
                        String idStatus) {

        this.id = id;
        this.name = name;
        this.registerNo = registerNo;
        this.phone = phone;
        this.busNumber = busNumber;
        this.feeStatus = feeStatus;
        this.idStatus = idStatus;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getRegisterNo() { return registerNo; }
    public String getPhone() { return phone; }
    public String getBusNumber() { return busNumber; }
    public String getFeeStatus() { return feeStatus; }
    public String getIdStatus() { return idStatus; }
}
