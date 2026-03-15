package com.example.campusride;

public class ApprovalRequestModel {

    public String routeName;
    public String routeDetails;
    public String busNumber;        // ✅ new
    public String sector;           // ✅ new
    public String selectedStop;     // ✅ new
    public String timing;           // ✅ new
    public String status;
    public String requestId;
    public String adminRemark;
    public String requestType;
    public String previousBusRoute;
    public String reviewedBy;
    public long   timestamp;
    public long   reviewedTimestamp;

    public ApprovalRequestModel() {}
}