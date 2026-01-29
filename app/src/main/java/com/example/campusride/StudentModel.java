package com.example.campusride;

public class StudentModel {

    private int id;
    private String name;
    private String registerNo;
    private String phone;
    private String busNumber;
    private String paymentStatus;
    private String idStatus;


    public StudentModel(int id, String name, String registerNo,
                        String phone, String busNumber,
                        String paymentStatus, String idStatus) {

        this.id = id;
        this.name = name;
        this.registerNo = registerNo;
        this.phone = phone;
        this.busNumber = busNumber;
        this.paymentStatus = paymentStatus;
        this.idStatus = idStatus;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getRegisterNo() { return registerNo; }
    public String getPhone() { return phone; }
    public String getBusNumber() { return busNumber; }
    public String getPaymentStatus() { return paymentStatus; }
    public String getIdStatus() { return idStatus; }

}
