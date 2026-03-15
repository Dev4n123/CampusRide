package com.example.campusride;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class ParentDashboardActivity extends BaseParentActivity {

    // Bus details
    private String busNumber = "";
    private String routeName = "";
    private String requestId = "";
    private String routeId = "";
    private double feePerSixMonths = 0.0;

    private TextView tvWelcomeParent, tvStudentName, tvStudentRegNo;
    private TextView tvBusNumber, tvRouteName, tvStopPoint;
    private LinearLayout btnTrackBus, btnPayFees, btnPaymentHistory;
    private LinearLayout layoutMainContent, layoutNoBusSelected;
    private android.widget.ProgressBar progressBar;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_parent_dashboard);
        setToolbarTitle("Parent Dashboard");
        highlightMenu(navDashboard);

        // userId is inherited from BaseParentActivity
        if (userId == null) {
            Toast.makeText(this, "Session expired", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();

        bindViews();
        setupClickListeners();
        loadParentAndStudentData();
    }

    private void bindViews() {
        tvWelcomeParent = findViewById(R.id.tvWelcomeParent);
        tvStudentName = findViewById(R.id.tvStudentName);
        tvStudentRegNo = findViewById(R.id.tvStudentRegNo);
        tvBusNumber = findViewById(R.id.tvBusNumber);
        tvRouteName = findViewById(R.id.tvRouteName);
        tvStopPoint = findViewById(R.id.tvStopPoint);

        btnTrackBus = findViewById(R.id.btnTrackBus);
        btnPayFees = findViewById(R.id.btnPayFees);
        btnPaymentHistory = findViewById(R.id.btnPaymentHistory);

        layoutMainContent = findViewById(R.id.layoutMainContent);
        layoutNoBusSelected = findViewById(R.id.layoutNoBusSelected);
        progressBar = findViewById(R.id.progressBar);

        layoutInCharge = findViewById(R.id.layoutInCharge);
        tvBusInCharge = findViewById(R.id.tvBusInCharge);
        tvViewInChargeDetails = findViewById(R.id.tvViewInChargeDetails);

        // Hide content until loaded
        layoutMainContent.setVisibility(View.GONE);
        layoutNoBusSelected.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);
    }

    private void setupClickListeners() {
        btnTrackBus.setOnClickListener(v -> {
            if (busNumber.isEmpty() || "--".equals(busNumber)) {
                Toast.makeText(this, "Bus information not available.", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(this, BusTrackingActivity.class);
            intent.putExtra("BUS_NUMBER", busNumber);
            intent.putExtra("ROUTE_NAME", routeName);
            intent.putExtra("USER_ID", studentId);
            startActivity(intent);
        });

        btnPayFees.setOnClickListener(v -> {
            if (requestId.isEmpty()) {
                Toast.makeText(this, "No active bus assigned.", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(this, PaymentActivity.class);
            intent.putExtra("AMOUNT", feePerSixMonths);
            intent.putExtra("STUDENT_ID", studentId);
            intent.putExtra("REQUEST_ID", requestId);
            intent.putExtra("ROUTE_ID", routeId);
            startActivity(intent);
        });

        btnPaymentHistory.setOnClickListener(v -> openActivity(ParentPaymentHistoryActivity.class));

        // ✅ Handle payment history button in the "No Bus" state
        View btnPHNoBus = findViewById(R.id.btnPaymentHistoryNoBus);
        if (btnPHNoBus != null) {
            btnPHNoBus.setOnClickListener(v -> openActivity(ParentPaymentHistoryActivity.class));
        }
    }

    private void loadParentAndStudentData() {
        // Clear previous state
        studentId = null;
        requestId = "";
        busNumber = "";

        db.collection("users").document(userId).get()
                .addOnSuccessListener(parentDoc -> {
                    if (!parentDoc.exists()) {
                        Toast.makeText(this, "Profile not found", Toast.LENGTH_SHORT).show();
                        showNoBusUI();
                        return;
                    }

                    String pName = parentDoc.getString("name");
                    studentId = parentDoc.getString("student_id");

                    if (pName != null)
                        tvWelcomeParent.setText("Welcome, " + pName);

                    // Robust check for linked student
                    if (studentId != null && !studentId.isEmpty() && !studentId.trim().equalsIgnoreCase("null")) {
                        loadStudentDetails(studentId);
                        loadStudentBusDetails(studentId);
                    } else {
                        tvStudentName.setText("No Student Linked");
                        tvStudentRegNo.setText("Register your student first");
                        showNoBusUI();
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Failed to load dashboard data", Toast.LENGTH_SHORT).show();
                });
    }

    private void loadStudentDetails(String sid) {
        if (sid == null || sid.isEmpty() || sid.equals("null"))
            return;

        db.collection("users").document(sid).get()
                .addOnSuccessListener(studentDoc -> {
                    if (studentDoc.exists()) {
                        String sName = studentDoc.getString("username");
                        if (sName == null)
                            sName = studentDoc.getString("name");
                        String sReg = studentDoc.getString("register_no");

                        tvStudentName.setText(sName != null ? sName : "Student Found");
                        tvStudentRegNo.setText(sReg != null ? "Reg: " + sReg : "No Reg No");
                    } else {
                        tvStudentName.setText("Student not found");
                        tvStudentRegNo.setText("Invalid Link");
                    }
                });
    }

    private void loadStudentBusDetails(String sid) {
        db.collection("bus_assignments")
                .whereEqualTo("student_id", sid)
                .whereEqualTo("status", "ACTIVE")
                .limit(1)
                .addSnapshotListener((snap, err) -> {
                    if (err != null) {
                        showNoBusUI();
                        return;
                    }

                    if (snap == null || snap.isEmpty()) {
                        // Check for temporary bus before showing "No Bus"
                        checkTemporaryBus(sid);
                        return;
                    }

                    DocumentSnapshot doc = snap.getDocuments().get(0);
                    populateBusInfo(doc);
                    showMainUI();
                });
    }

    private void checkTemporaryBus(String sid) {
        db.collection("temporary_bus_requests")
                .whereEqualTo("student_id", sid)
                .whereEqualTo("status", "APPROVED")
                .limit(1).get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot doc = snapshot.getDocuments().get(0);
                        populateBusInfo(doc);
                        showMainUI();
                    } else {
                        showNoBusUI();
                    }
                })
                .addOnFailureListener(e -> showNoBusUI());
    }

    private String inChargeId = "";
    private TextView tvBusInCharge, tvViewInChargeDetails;
    private android.view.View layoutInCharge;

    private void populateBusInfo(DocumentSnapshot doc) {
        requestId = doc.getId();
        routeId = doc.getString("route_id");

        // Handle bus number field (could be string or int)
        Object busNumObj = doc.get("bus_number");
        busNumber = busNumObj instanceof Number
                ? String.valueOf(((Number) busNumObj).intValue())
                : String.valueOf(busNumObj);

        // Handle route name (route_name for regular, route_title for temp)
        routeName = doc.getString("route_name");
        if (routeName == null)
            routeName = doc.getString("route_title");

        String stop = doc.getString("selected_stop");
        if (stop == null)
            stop = doc.getString("stop_name");

        tvBusNumber.setText(busNumber != null && !busNumber.equals("null") ? "BUS-" + busNumber : "No Bus");
        tvRouteName.setText(routeName != null ? routeName : "--");
        tvStopPoint.setText(stop != null ? stop : "--");

        Object feeObj = doc.get("fee");
        if (feeObj instanceof Number) {
            feePerSixMonths = ((Number) feeObj).doubleValue();
        }

        // Fetch In-Charge Details
        fetchInChargeDetails(busNumber);
    }

    private void fetchInChargeDetails(String busNum) {
        if (busNum == null || busNum.isEmpty()) return;

        db.collection("bus_incharges")
                .whereEqualTo("bus_number", busNum)
                .limit(1)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        DocumentSnapshot inChargeDoc = queryDocumentSnapshots.getDocuments().get(0);
                        String name = inChargeDoc.getString("name");
                        inChargeId = inChargeDoc.getString("staff_id");

                        if (layoutInCharge != null) layoutInCharge.setVisibility(android.view.View.VISIBLE);
                        if (tvBusInCharge != null) tvBusInCharge.setText(name);

                        if (tvViewInChargeDetails != null) {
                            tvViewInChargeDetails.setOnClickListener(v -> {
                                if (inChargeId != null && !inChargeId.isEmpty()) {
                                    new StaffDetailsBottomSheet(this, inChargeId).show();
                                }
                            });
                        }
                    } else {
                        if (layoutInCharge != null) layoutInCharge.setVisibility(android.view.View.GONE);
                    }
                });
    }

    private void showMainUI() {
        progressBar.setVisibility(View.GONE);
        layoutNoBusSelected.setVisibility(View.GONE);
        layoutMainContent.setVisibility(View.VISIBLE);
    }

    private void showNoBusUI() {
        progressBar.setVisibility(View.GONE);
        layoutMainContent.setVisibility(View.GONE);
        layoutNoBusSelected.setVisibility(View.VISIBLE);
    }
}