package com.example.campusride;

import java.util.ArrayList;
import java.util.List;

public class StudentRouteModel {

    public String requestId;
    public String busNumber;
    public String routeName;
    public String startPoint;
    public String endPoint;
    public String sector;
    public String timing;
    public String busInCharge;

    public int totalSeats;
    public int availableSeats;

    public int minSemesterFee;
    public int maxSemesterFee;

    public String firstStop;
    public String lastStop;
    public String stopsPreview;
    public int    stopCount;

    public List<String> stops = new ArrayList<>();

    // ✅ Set to true if student already has a PENDING request
    // Used by adapter to disable the Select Bus button
    public boolean hasPendingRequest = false;

    public String getFeeText() {
        if (minSemesterFee == 0 && maxSemesterFee == 0) return "Fee not set";
        if (minSemesterFee == maxSemesterFee)            return "₹" + minSemesterFee;
        return "₹" + minSemesterFee + " – ₹" + maxSemesterFee;
    }
}