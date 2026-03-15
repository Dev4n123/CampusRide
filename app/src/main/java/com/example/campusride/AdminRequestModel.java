package com.example.campusride;

import com.google.firebase.firestore.DocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AdminRequestModel {

    // ── Core IDs ────────────────────────────────────────
    public String requestId;
    public String studentId;
    public String routeId;
    public String role; // "Student" or "Staff"

    // ── Student / User Personal Info ────────────────────────────
    public String studentName;
    public String studentRegNo;
    public String studentPhone;
    public String studentEmail;
    public String studentDept;
    public String studentCourse;
    public String studentYear;
    public String studentAddress;
    public String studentPhotoUrl;

    // ── Parent / Guardian Info ───────────────────────────
    public String parentName;
    public String parentPhone;

    // ── Route Info ──────────────────────────────────────
    public String routeName;
    public String routeDetails;
    public String routePath;
    public String busNumber;
    public String sector;
    public String selectedStop;
    public String timing;
    public String morningPickup;
    public String eveningDrop;

    // ── Service Duration & Reason ────────────────────────
    public long startDate;       // timestamp
    public long endDate;         // timestamp
    public String reason;

    // ── Fee & Payment ────────────────────────────────────
    public double fee;
    public String paymentStatus;

    // ── ID Card & Status ─────────────────────────────────
    public String idCardUrl;
    public String status;
    public long   timestamp;

    // ── Empty constructor (required for Firestore) ───────
    public AdminRequestModel() {}

    // ── Build from Firestore DocumentSnapshot ────────────
    // ✅ Updated to match current Firestore field naming conventions
    public static AdminRequestModel fromDocument(DocumentSnapshot doc) {
        AdminRequestModel m = new AdminRequestModel();

        m.requestId      = doc.getId();
        m.studentId      = str(doc, "student_id");
        m.routeId        = str(doc, "route_id");
        m.role           = str(doc, "role");

        // Route info
        m.routeName      = str(doc, "route_name");
        m.routeDetails   = str(doc, "route_details");
        m.routePath      = str(doc, "route_path");
        m.busNumber      = str(doc, "bus_number");
        m.sector         = str(doc, "sector");
        m.selectedStop   = str(doc, "selected_stop");
        m.timing         = str(doc, "timing");
        m.morningPickup  = str(doc, "morning_pickup");
        m.eveningDrop    = str(doc, "evening_drop");

        // ✅ Service Duration & Reason
        Long startDateTs = doc.getLong("start_date_ms");
        if (startDateTs == null) startDateTs = doc.getLong("start_date");
        m.startDate = startDateTs != null ? startDateTs : 0;

        Long endDateTs = doc.getLong("end_date_ms");
        if (endDateTs == null) endDateTs = doc.getLong("end_date");
        m.endDate = endDateTs != null ? endDateTs : 0;

        m.reason = str(doc, "reason");

        // Fee & payment
        Object feeObj = doc.get("fee_per_six_months");
        if (feeObj == null) feeObj = doc.get("fee");
        
        if (feeObj instanceof Number)
            m.fee = ((Number) feeObj).doubleValue();

        m.paymentStatus  = str(doc, "payment_status");
        if (m.paymentStatus.isEmpty()) m.paymentStatus = str(doc, "paymentStatus");

        // ID card & status
        m.idCardUrl      = str(doc, "id_card_url");
        if (m.idCardUrl.isEmpty()) m.idCardUrl = str(doc, "id_card");
        
        m.status         = str(doc, "status");

        Object tsObj = doc.get("timestamp");
        if (tsObj instanceof com.google.firebase.Timestamp)
            m.timestamp = ((com.google.firebase.Timestamp) tsObj).toDate().getTime();
        else if (tsObj instanceof Long)
            m.timestamp = (Long) tsObj;

        return m;
    }

    // ✅ Helper to format dates for display
    public String getFormattedStartDate() {
        if (startDate == 0) return "-";
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        return sdf.format(new Date(startDate));
    }

    public String getFormattedEndDate() {
        if (endDate == 0) return "-";
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        return sdf.format(new Date(endDate));
    }

    public String getServiceDuration() {
        if (startDate == 0 || endDate == 0) return "-";
        long days = (endDate - startDate) / (1000 * 60 * 60 * 24) + 1;
        return days + " days (" + getFormattedStartDate() + " - " + getFormattedEndDate() + ")";
    }

    private static String str(DocumentSnapshot doc, String key) {
        String val = doc.getString(key);
        return val != null ? val : "";
    }
}