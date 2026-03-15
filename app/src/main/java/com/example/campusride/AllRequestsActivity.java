package com.example.campusride;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AllRequestsActivity extends BaseAdminActivity {

    TextView tvTotalCount, tvPendingCount, tvApprovedCount, tvRejectedCount;
    Spinner spinnerFilter, spinnerCategoryFilter;
    RecyclerView recyclerView;
    ProgressBar progressBar;
    TextView tvEmpty;

    FirebaseFirestore db;
    AllRequestsAdapter adapter;

    List<AllRequestModel> allList = new ArrayList<>();
    List<AllRequestModel> filteredList = new ArrayList<>();

    int totalCount = 0;
    int pendingCount = 0;
    int approvedCount = 0;
    int rejectedCount = 0;

    String currentStatusFilter = "ALL";
    String currentCategoryFilter = "ALL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_all_requests);
        setToolbarTitle("All Requests");
        highlightMenu(navAllRequests);

        db = FirebaseFirestore.getInstance();

        tvTotalCount = findViewById(R.id.tvTotalCount);
        tvPendingCount = findViewById(R.id.tvPendingCount);
        tvApprovedCount = findViewById(R.id.tvApprovedCount);
        tvRejectedCount = findViewById(R.id.tvRejectedCount);
        spinnerFilter = findViewById(R.id.spinnerFilter);
        spinnerCategoryFilter = findViewById(R.id.spinnerCategoryFilter);
        recyclerView = findViewById(R.id.recyclerView);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setNestedScrollingEnabled(false);
        adapter = new AllRequestsAdapter(this, filteredList);
        recyclerView.setAdapter(adapter);

        loadAllRequests();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAllRequests();
    }

    private void loadAllRequests() {
        showLoading(true);

        db.collection("bus_requests")
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (snapshot.isEmpty()) {
                        showLoading(false);
                        updateCounts();
                        applyFilter();
                        return;
                    }

                    final int[] fetched = { 0 };
                    int total = snapshot.size();
                    List<AllRequestModel> tempList = new ArrayList<>();
                    Set<String> seenRequestIds = new HashSet<>();

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {

                        if (seenRequestIds.contains(doc.getId())) {
                            fetched[0]++;
                            if (fetched[0] == total)
                                finalizeList(tempList);
                            continue;
                        }
                        seenRequestIds.add(doc.getId());

                        AllRequestModel m = new AllRequestModel();
                        m.requestId = doc.getId();
                        m.studentId = doc.getString("student_id");
                        m.routeName = doc.getString("route_name");
                        m.routeDetails = doc.getString("route_details");
                        m.busNumber = doc.getString("bus_number");
                        m.sector = doc.getString("sector");
                        m.selectedStop = doc.getString("selected_stop");
                        m.timing = doc.getString("timing");
                        m.idCardUrl = doc.getString("id_card_url");
                        m.status = doc.getString("status");
                        m.routePath = doc.getString("route_path");
                        m.morningPickup = doc.getString("morning_pickup");
                        m.eveningDrop = doc.getString("evening_drop");
                        m.paymentStatus = doc.getString("payment_status");
                        if (m.paymentStatus == null || m.paymentStatus.isEmpty())
                            m.paymentStatus = "PENDING";

                        Object feeObj = doc.get("fee_per_six_months");
                        if (feeObj instanceof Number)
                            m.fee = ((Number) feeObj).doubleValue();

                        Object tsObj = doc.get("timestamp");
                        if (tsObj instanceof com.google.firebase.Timestamp)
                            m.timestamp = ((com.google.firebase.Timestamp) tsObj).toDate().getTime();

                        if (m.studentId != null && !m.studentId.isEmpty()) {
                            db.collection("users").document(m.studentId).get()
                                    .addOnSuccessListener(userDoc -> {
                                        if (userDoc.exists()) {
                                            m.studentName = userDoc.getString("username");
                                            if (m.studentName == null)
                                                m.studentName = userDoc.getString("name");
                                            m.studentRegNo = userDoc.getString("register_no");
                                            m.studentPhone = userDoc.getString("contact_no");
                                            m.studentEmail = userDoc.getString("email");
                                            m.studentAddress = userDoc.getString("address");
                                            m.role = userDoc.getString("role"); // Fetch role
                                            m.parentName = userDoc.getString("emergency_contact_name");
                                            m.parentPhone = userDoc.getString("emergency_contact");
                                        }
                                        if (m.studentName != null && !m.studentName.isEmpty())
                                            tempList.add(m);
                                        fetched[0]++;
                                        if (fetched[0] == total)
                                            finalizeList(tempList);
                                    })
                                    .addOnFailureListener(e -> {
                                        fetched[0]++;
                                        if (fetched[0] == total)
                                            finalizeList(tempList);
                                    });
                        } else {
                            fetched[0]++;
                            if (fetched[0] == total)
                                finalizeList(tempList);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void finalizeList(List<AllRequestModel> tempList) {
        allList.clear();
        allList.addAll(tempList);

        pendingCount = 0;
        approvedCount = 0;
        rejectedCount = 0;
        for (AllRequestModel m : allList) {
            if ("PENDING".equalsIgnoreCase(m.status))
                pendingCount++;
            else if ("APPROVED".equalsIgnoreCase(m.status))
                approvedCount++;
            else if ("REJECTED".equalsIgnoreCase(m.status))
                rejectedCount++;
        }

        showLoading(false);
        updateCounts();
        setupSpinners();
        applyFilter();
    }

    private void updateCounts() {
        totalCount = allList.size();
        tvTotalCount.setText(String.valueOf(totalCount));
        tvPendingCount.setText(String.valueOf(pendingCount));
        tvApprovedCount.setText(String.valueOf(approvedCount));
        tvRejectedCount.setText(String.valueOf(rejectedCount));
    }

    private void setupSpinners() {
        // Status Spinner
        List<String> statusOptions = new ArrayList<>();
        statusOptions.add("All Requests (" + totalCount + ")");
        statusOptions.add("Pending (" + pendingCount + ")");
        statusOptions.add("Approved (" + approvedCount + ")");
        statusOptions.add("Rejected (" + rejectedCount + ")");

        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                statusOptions);
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilter.setAdapter(statusAdapter);

        // Category Spinner
        List<String> categoryOptions = new ArrayList<>();
        categoryOptions.add("All Categories");
        categoryOptions.add("Students");
        categoryOptions.add("Staff");

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                categoryOptions);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategoryFilter.setAdapter(categoryAdapter);

        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (parent.getId() == R.id.spinnerFilter) {
                    switch (pos) {
                        case 0:
                            currentStatusFilter = "ALL";
                            break;
                        case 1:
                            currentStatusFilter = "PENDING";
                            break;
                        case 2:
                            currentStatusFilter = "APPROVED";
                            break;
                        case 3:
                            currentStatusFilter = "REJECTED";
                            break;
                    }
                } else if (parent.getId() == R.id.spinnerCategoryFilter) {
                    switch (pos) {
                        case 0:
                            currentCategoryFilter = "ALL";
                            break;
                        case 1:
                            currentCategoryFilter = "Student";
                            break;
                        case 2:
                            currentCategoryFilter = "Staff";
                            break;
                    }
                }
                applyFilter();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };

        spinnerFilter.setOnItemSelectedListener(filterListener);
        spinnerCategoryFilter.setOnItemSelectedListener(filterListener);
    }

    private void applyFilter() {
        filteredList.clear();
        for (AllRequestModel m : allList) {
            boolean matchesStatus = "ALL".equals(currentStatusFilter) || currentStatusFilter.equalsIgnoreCase(m.status);
            boolean matchesCategory = "ALL".equals(currentCategoryFilter)
                    || currentCategoryFilter.equalsIgnoreCase(m.role);

            if (matchesStatus && matchesCategory) {
                filteredList.add(m);
            }
        }
        tvEmpty.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(show ? View.GONE : View.VISIBLE);
    }
}