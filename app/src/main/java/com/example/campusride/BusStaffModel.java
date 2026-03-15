package com.example.campusride;

import com.google.firebase.firestore.DocumentSnapshot;

public class BusStaffModel {
    public String staffId;
    public String staffName;
    public String department;
    public String contactNo;
    public String busNumber;
    public String routeName;
    public String sector;
    public String profileUrl;
    public DocumentSnapshot staffDoc;

    public BusStaffModel() {}
}
