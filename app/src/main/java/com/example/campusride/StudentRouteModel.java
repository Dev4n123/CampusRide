package com.example.campusride;

public class StudentRouteModel {

    public int requestId;

    public String busNumber;     // ✅ shown instead of route number
    public String routeName;
    public String startPoint;
    public String endPoint;

    public int totalSeats;       // e.g., 40
    public int availableSeats;   // dynamic
    public String timing;
    public String fee;
}

