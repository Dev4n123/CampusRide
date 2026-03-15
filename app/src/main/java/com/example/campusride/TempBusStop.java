package com.example.campusride;

public class TempBusStop {

    public String stopName;
    public String morningTime;
    public String eveningTime;

    public int stopOrder;    // for sorting stops in correct sequence

    public int dailyFee;     // calculated from semesterFee
    public int weeklyFee;    // calculated from semesterFee
    public int monthlyFee;   // calculated from semesterFee
    public int semesterFee;  // loaded from Firestore

    public TempBusStop() {}
}