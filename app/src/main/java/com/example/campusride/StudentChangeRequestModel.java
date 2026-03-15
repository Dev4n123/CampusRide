package com.example.campusride;

public class StudentChangeRequestModel {
    public String docId;

    // Current bus
    public String currentRouteId;
    public String currentBusNumber;
    public String currentRouteName;
    public String currentDriver;
    public String currentContact;

    // Requested bus
    public String requestedRouteId;
    public String requestedBusNumber;
    public String requestedRouteName;
    public String requestedStop;
    public String requestedDriver;
    public String requestedContact;
    public String morningTime;
    public String eveningTime;

    // Request details
    public String reason;
    public String status;
    public String adminRemark;
    public String submittedDate;
}