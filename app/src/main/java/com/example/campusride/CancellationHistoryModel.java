package com.example.campusride;

import java.util.Date;

public class CancellationHistoryModel {

    // existing fields:
    public String docId;
    public String studentId;
    public String studentName;
    public String studentEmail;
    public String routeId;
    public String routeName;
    public String busNumber;
    public String status;
    public String adminRemark;
    public java.util.Date requestedAt;
    public String requestId;
    public java.util.Date reviewedAt;

    // ✅ ADD THIS
    public String assignmentId;
}