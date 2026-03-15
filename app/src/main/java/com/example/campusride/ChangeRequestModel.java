package com.example.campusride;

public class ChangeRequestModel {

    public String requestId;
    public String currentRoute;
    public String requestedRoute;
    public String reason;
    public String status; // "PENDING", "APPROVED", "REJECTED"
    public String remarks;
    public long submittedTimestamp;

    public ChangeRequestModel() {
        // Default constructor required for Firestore
    }
}