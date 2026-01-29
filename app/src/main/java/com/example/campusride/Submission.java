package com.example.campusride;

import java.util.List;

public class Submission {

    public int requestId;
    public String busNumber;
    public String routeName;
    public String sector;
    public String startPoint;
    public String endPoint;
    public String inchargeName;
    public String inchargeContact;

    // ✅ MISSING FIELD (THIS FIXES YOUR ERROR)
    public String status;

    // Stops with time & fee
    public List<String> stops;
}
