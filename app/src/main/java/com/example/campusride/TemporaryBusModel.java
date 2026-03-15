package com.example.campusride;

import java.util.ArrayList;
import java.util.List;

import java.util.List;

import java.util.ArrayList;
import java.util.List;

public class TemporaryBusModel {

    public String id;
    public String busNumber;
    public String route;
    public String driverName;
    public String driverPhone;
    public String busInCharge;

    public String startPoint;
    public String endPoint;

    public String morningStart;
    public String morningEnd;
    public String eveningStart;
    public String eveningEnd;

    public int availableSeats;
    public int totalSeats;

    public boolean isActive = true;

    // ⭐ IMPORTANT FIX
    public List<TempBusStop> stops = new ArrayList<>();

    public TemporaryBusModel() {
        // Safety initialization
        stops = new ArrayList<>();
    }
}
