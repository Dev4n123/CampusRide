package com.example.campusride;

public class AdminChangeRequestModel {
    public String docId;
    public String studentId;
    public String studentName;
    public String studentRegNo;

    // Current bus info
    public String currentRoute; // route ID
    public String currentRouteName; // bus number e.g. "1"
    public String currentBusNumber; // fetched from routes doc
    public String currentRouteFull; // fetched from routes doc (route_name)
    public String currentStop; // fetched from bus_requests
    public String currentDriver; // fetched from routes doc

    // Requested bus info
    public String requestedRoute; // route ID
    public String requestedRouteName; // e.g. "Mavelikkara"
    public String requestedRouteFull; // ✅ ADDED - full route name from routes doc
    public String requestedBusNumber; // e.g. "2"
    public String requestedStop; // e.g. "Store Jn"
    public String requestedDriver; // fetched from routes doc

    public String reason;
    public String status;
    public String adminRemark;
    public String submittedDate;
    public String reviewedDate;
}