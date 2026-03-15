package com.example.campusride;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ChangeRequestsActivity extends BaseAdminActivity {

    LinearLayout tabChangeRequests, tabHistory;
    LinearLayout contentChangeRequests, contentHistory;
    ImageView iconChangeRequests, iconHistory;
    TextView textChangeRequests, textHistory;
    View indicatorChangeRequests, indicatorHistory;

    EditText etSearchPending;
    ImageView btnClearSearchPending;
    RecyclerView recyclerPending;
    ProgressBar progressPending;
    TextView tvEmptyPending, tvPendingCountChip;
    ChangeRequestAdapter pendingAdapter;
    List<AdminChangeRequestModel> pendingList = new ArrayList<>();
    List<AdminChangeRequestModel> pendingFiltered = new ArrayList<>();

    EditText etSearchHistory;
    ImageView btnClearSearchHistory;
    RecyclerView recyclerHistory;
    ProgressBar progressHistory;
    TextView tvEmptyHistory;
    LinearLayout layoutFilterDropdown, layoutFilterChips;
    ImageView ivFilterArrow;
    TextView chipAll, chipApproved, chipRejected;
    ChangeRequestAdapter historyAdapter;
    List<AdminChangeRequestModel> historyList = new ArrayList<>();
    List<AdminChangeRequestModel> historyFiltered = new ArrayList<>();

    boolean showingHistory = false;
    boolean filterPanelOpen = false;
    String currentFilter = "ALL";

    FirebaseFirestore db;
    SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_change_requests);
        setToolbarTitle("Change Requests");
        highlightMenu(navChangeRequests);

        db = FirebaseFirestore.getInstance();
        bindViews();
        setupTabs();
        setupSearch();
        setupFilterChips();
        loadPendingRequests();
        loadHistory();
    }

    // ══════════════════════════════════════════════════════════════════
    // BIND VIEWS
    // ══════════════════════════════════════════════════════════════════
    private void bindViews() {
        tabChangeRequests = findViewById(R.id.tabChangeRequests);
        tabHistory = findViewById(R.id.tabHistory);
        contentChangeRequests = findViewById(R.id.contentChangeRequests);
        contentHistory = findViewById(R.id.contentHistory);
        iconChangeRequests = findViewById(R.id.iconChangeRequests);
        iconHistory = findViewById(R.id.iconHistory);
        textChangeRequests = findViewById(R.id.textChangeRequests);
        textHistory = findViewById(R.id.textHistory);
        indicatorChangeRequests = findViewById(R.id.indicatorChangeRequests);
        indicatorHistory = findViewById(R.id.indicatorHistory);

        etSearchPending = findViewById(R.id.etSearchPending);
        btnClearSearchPending = findViewById(R.id.btnClearSearchPending);
        recyclerPending = findViewById(R.id.recyclerPending);
        progressPending = findViewById(R.id.progressPending);
        tvEmptyPending = findViewById(R.id.tvEmptyPending);
        tvPendingCountChip = findViewById(R.id.tvPendingCountChip);

        etSearchHistory = findViewById(R.id.etSearchHistory);
        btnClearSearchHistory = findViewById(R.id.btnClearSearchHistory);
        recyclerHistory = findViewById(R.id.recyclerHistory);
        progressHistory = findViewById(R.id.progressHistory);
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory);
        layoutFilterDropdown = findViewById(R.id.layoutFilterDropdown);
        layoutFilterChips = findViewById(R.id.layoutFilterChips);
        ivFilterArrow = findViewById(R.id.ivFilterArrow);
        chipAll = findViewById(R.id.chipAll);
        chipApproved = findViewById(R.id.chipApproved);
        chipRejected = findViewById(R.id.chipRejected);

        recyclerPending.setLayoutManager(new LinearLayoutManager(this));
        pendingAdapter = new ChangeRequestAdapter(
                pendingFiltered, true, this::onApprove, this::onReject);
        recyclerPending.setAdapter(pendingAdapter);

        recyclerHistory.setLayoutManager(new LinearLayoutManager(this));
        historyAdapter = new ChangeRequestAdapter(
                historyFiltered, false, null, null);
        recyclerHistory.setAdapter(historyAdapter);
    }

    // ══════════════════════════════════════════════════════════════════
    // TABS
    // ══════════════════════════════════════════════════════════════════
    private void setupTabs() {
        tabChangeRequests.setOnClickListener(v -> switchTab(false));
        tabHistory.setOnClickListener(v -> switchTab(true));
    }

    private void switchTab(boolean history) {
        showingHistory = history;
        int activeColor = 0xFF1976D2;
        int inactiveColor = 0xFFAAAAAA;

        iconChangeRequests.setColorFilter(history ? inactiveColor : activeColor);
        textChangeRequests.setTextColor(history ? inactiveColor : activeColor);
        textChangeRequests.setTypeface(null, history
                ? android.graphics.Typeface.NORMAL
                : android.graphics.Typeface.BOLD);
        indicatorChangeRequests.setBackgroundColor(
                history ? 0x00000000 : activeColor);

        iconHistory.setColorFilter(history ? activeColor : inactiveColor);
        textHistory.setTextColor(history ? activeColor : inactiveColor);
        textHistory.setTypeface(null, history
                ? android.graphics.Typeface.BOLD
                : android.graphics.Typeface.NORMAL);
        indicatorHistory.setBackgroundColor(history ? activeColor : 0x00000000);

        contentChangeRequests.setVisibility(history ? View.GONE : View.VISIBLE);
        contentHistory.setVisibility(history ? View.VISIBLE : View.GONE);
    }

    // ══════════════════════════════════════════════════════════════════
    // SEARCH
    // ══════════════════════════════════════════════════════════════════
    private void setupSearch() {
        etSearchPending.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
                btnClearSearchPending.setVisibility(
                        s.length() > 0 ? View.VISIBLE : View.GONE);
                filterPending(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        btnClearSearchPending.setOnClickListener(v -> etSearchPending.setText(""));

        etSearchHistory.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
                btnClearSearchHistory.setVisibility(
                        s.length() > 0 ? View.VISIBLE : View.GONE);
                filterHistory();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        btnClearSearchHistory.setOnClickListener(v -> etSearchHistory.setText(""));
    }

    private void filterPending(String query) {
        pendingFiltered.clear();
        String q = query.toLowerCase().trim();
        for (AdminChangeRequestModel m : pendingList) {
            if (q.isEmpty()
                    || contains(m.studentName, q)
                    || contains(m.currentRouteName, q)
                    || contains(m.requestedRouteName, q)
                    || contains(m.requestedStop, q)
                    || contains(m.studentRegNo, q)) {
                pendingFiltered.add(m);
            }
        }
        pendingAdapter.notifyDataSetChanged();
        tvEmptyPending.setVisibility(
                pendingFiltered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void filterHistory() {
        String query = etSearchHistory.getText()
                .toString().toLowerCase().trim();
        historyFiltered.clear();
        for (AdminChangeRequestModel m : historyList) {
            boolean statusMatch = currentFilter.equals("ALL")
                    || (m.status != null
                            && m.status.equalsIgnoreCase(currentFilter));
            boolean searchMatch = query.isEmpty()
                    || contains(m.studentName, query)
                    || contains(m.currentRouteName, query)
                    || contains(m.requestedRouteName, query)
                    || contains(m.requestedStop, query)
                    || contains(m.studentRegNo, query);
            if (statusMatch && searchMatch)
                historyFiltered.add(m);
        }
        historyAdapter.notifyDataSetChanged();
        tvEmptyHistory.setVisibility(
                historyFiltered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private boolean contains(String field, String query) {
        return field != null && field.toLowerCase().contains(query);
    }

    // ══════════════════════════════════════════════════════════════════
    // FILTER CHIPS
    // ══════════════════════════════════════════════════════════════════
    private void setupFilterChips() {
        layoutFilterDropdown.setOnClickListener(v -> {
            filterPanelOpen = !filterPanelOpen;
            layoutFilterChips.setVisibility(
                    filterPanelOpen ? View.VISIBLE : View.GONE);
            ivFilterArrow.setRotation(filterPanelOpen ? 180f : 0f);
        });
        chipAll.setOnClickListener(v -> selectFilter("ALL"));
        chipApproved.setOnClickListener(v -> selectFilter("APPROVED"));
        chipRejected.setOnClickListener(v -> selectFilter("REJECTED"));
    }

    private void selectFilter(String filter) {
        currentFilter = filter;

        chipAll.setBackgroundResource(R.drawable.chip_unselected_bg);
        chipAll.setTextColor(Color.parseColor("#1976D2"));
        chipApproved.setBackgroundResource(R.drawable.chip_unselected_bg);
        chipApproved.setTextColor(Color.parseColor("#4CAF50"));
        chipRejected.setBackgroundResource(R.drawable.chip_unselected_bg);
        chipRejected.setTextColor(Color.parseColor("#F44336"));

        switch (filter) {
            case "ALL":
                chipAll.setBackgroundResource(R.drawable.tab_selected_bg);
                chipAll.setTextColor(Color.WHITE);
                break;
            case "APPROVED":
                chipApproved.setBackgroundResource(R.drawable.tab_selected_bg);
                chipApproved.setTextColor(Color.WHITE);
                break;
            case "REJECTED":
                chipRejected.setBackgroundResource(R.drawable.tab_selected_bg);
                chipRejected.setTextColor(Color.WHITE);
                break;
        }
        filterHistory();
    }

    // ══════════════════════════════════════════════════════════════════
    // LOAD PENDING
    // ══════════════════════════════════════════════════════════════════
    private void loadPendingRequests() {
        progressPending.setVisibility(View.VISIBLE);
        db.collection("change_requests")
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(snap -> {
                    progressPending.setVisibility(View.GONE);
                    pendingList.clear();
                    tvPendingCountChip.setText(String.valueOf(snap.size()));

                    if (snap.isEmpty()) {
                        pendingFiltered.clear();
                        pendingAdapter.notifyDataSetChanged();
                        tvEmptyPending.setVisibility(View.VISIBLE);
                        return;
                    }

                    int total = snap.size();
                    final int[] done = { 0 };

                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        AdminChangeRequestModel m = buildModel(doc);
                        pendingList.add(m);
                        enrichWithData(m, total, done, true);
                    }
                })
                .addOnFailureListener(e -> {
                    progressPending.setVisibility(View.GONE);
                    Toast.makeText(this, "Failed: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // LOAD HISTORY
    // ══════════════════════════════════════════════════════════════════
    private void loadHistory() {
        progressHistory.setVisibility(View.VISIBLE);
        db.collection("change_requests")
                .whereIn("status", Arrays.asList("APPROVED", "REJECTED"))
                .get()
                .addOnSuccessListener(snap -> {
                    progressHistory.setVisibility(View.GONE);
                    historyList.clear();

                    if (snap.isEmpty()) {
                        historyFiltered.clear();
                        historyAdapter.notifyDataSetChanged();
                        tvEmptyHistory.setVisibility(View.VISIBLE);
                        return;
                    }

                    int total = snap.size();
                    final int[] done = { 0 };

                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        AdminChangeRequestModel m = buildModel(doc);
                        historyList.add(m);
                        enrichWithData(m, total, done, false);
                    }
                })
                .addOnFailureListener(e -> {
                    progressHistory.setVisibility(View.GONE);
                    Toast.makeText(this, "Failed: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // ENRICH WITH DATA
    // ══════════════════════════════════════════════════════════════════
    private void enrichWithData(AdminChangeRequestModel m,
            int total, int[] done,
            boolean isPending) {
        final int[] subDone = { 0 };
        final int subTotal = 3; // student + current route + requested route

        Runnable checkDone = () -> {
            subDone[0]++;
            if (subDone[0] == subTotal) {
                done[0]++;
                if (done[0] == total) {
                    runOnUiThread(() -> {
                        if (isPending)
                            refreshPending();
                        else
                            refreshHistory();
                    });
                }
            }
        };

        // 1. Student info
        if (m.studentId != null && !m.studentId.isEmpty()) {
            db.collection("users").document(m.studentId).get()
                    .addOnSuccessListener(userDoc -> {
                        if (userDoc.exists()) {
                            m.studentName = userDoc.getString("username");
                            m.studentRegNo = userDoc.getString("register_no");
                        }
                        checkDone.run();
                    })
                    .addOnFailureListener(e -> checkDone.run());
        } else {
            checkDone.run();
        }

        // 2. Current route — query by route ID
        if (m.currentRoute != null && !m.currentRoute.isEmpty()) {
            db.collection("routes")
                    .document(m.currentRoute)
                    .get()
                    .addOnSuccessListener(routeDoc -> {
                        if (routeDoc.exists()) {
                            m.currentBusNumber = getStringField(routeDoc, "bus_number");
                            m.currentRouteFull = routeDoc.getString("route_name");
                            String dName = routeDoc.getString("driver_name");
                            if (dName == null || dName.isEmpty())
                                dName = routeDoc.getString("incharge_name");
                            m.currentDriver = dName;
                        }

                        // Also fetch current stop from bus_assignments
                        db.collection("bus_assignments")
                                .whereEqualTo("student_id", m.studentId)
                                .whereEqualTo("status", "ACTIVE")
                                .limit(1).get()
                                .addOnSuccessListener(snap -> {
                                    if (!snap.isEmpty()) {
                                        m.currentStop = snap.getDocuments()
                                                .get(0).getString("selected_stop");
                                    }
                                    checkDone.run();
                                }).addOnFailureListener(e -> checkDone.run());
                    })
                    .addOnFailureListener(e -> checkDone.run());
        } else {
            checkDone.run();
        }

        // 3. Requested route — query by route ID
        if (m.requestedRoute != null && !m.requestedRoute.isEmpty()) {
            db.collection("routes")
                    .document(m.requestedRoute)
                    .get()
                    .addOnSuccessListener(routeDoc -> {
                        if (routeDoc.exists()) {
                            String dName = routeDoc.getString("driver_name");
                            if (dName == null || dName.isEmpty())
                                dName = routeDoc.getString("incharge_name");
                            m.requestedDriver = dName;
                            m.requestedRouteFull = routeDoc.getString("route_name");
                        }
                        checkDone.run();
                    })
                    .addOnFailureListener(e -> checkDone.run());
        } else {
            checkDone.run();
        }
    }

    private String getStringField(DocumentSnapshot doc, String field) {
        Object obj = doc.get(field);
        if (obj instanceof Number) {
            return String.valueOf(((Number) obj).intValue());
        }
        return obj != null ? String.valueOf(obj) : null;
    }

    private void refreshPending() {
        filterPending(etSearchPending.getText().toString());
        tvPendingCountChip.setText(String.valueOf(pendingList.size()));
    }

    private void refreshHistory() {
        filterHistory();
    }

    // ══════════════════════════════════════════════════════════════════
    // APPROVE
    // ══════════════════════════════════════════════════════════════════
    private void onApprove(AdminChangeRequestModel m) {
        db.collection("change_requests").document(m.docId)
                .update("status", "APPROVED", "reviewed_at", Timestamp.now())
                .addOnSuccessListener(v -> {

                    // ✅ STEP 2: Update bus_assignments with new bus info
                    db.collection("bus_assignments")
                            .whereEqualTo("student_id", m.studentId)
                            .whereEqualTo("status", "ACTIVE")
                            .limit(1)
                            .get()
                            .addOnSuccessListener(snap -> {
                                if (snap.isEmpty()) {
                                    Toast.makeText(this,
                                            "Approved but assignment not found",
                                            Toast.LENGTH_SHORT).show();
                                    return;
                                }

                                String assignmentDocId = snap.getDocuments()
                                        .get(0).getId();

                                // ✅ STEP 3: Get new route details from routes collection
                                db.collection("routes")
                                        .document(m.requestedRoute)
                                        .get()
                                        .addOnSuccessListener(routeDoc -> {

                                            String newRouteName = routeDoc.getString("route_name");
                                            String newBusNumber = routeDoc.getString("bus_number");
                                            Object feeObj = routeDoc.get("fee_per_six_months");
                                            double fee = feeObj instanceof Number
                                                    ? ((Number) feeObj).doubleValue()
                                                    : 0;

                                            // ✅ STEP 4: Update bus_assignments
                                            Map<String, Object> updates = new HashMap<>();
                                            updates.put("bus_number", newBusNumber);
                                            updates.put("route_id", m.requestedRoute);
                                            updates.put("route_name", newRouteName);
                                            updates.put("selected_stop", m.requestedStop);
                                            if (fee > 0)
                                                updates.put("fee", fee);

                                            db.collection("bus_assignments")
                                                    .document(assignmentDocId)
                                                    .update(updates)
                                                    .addOnSuccessListener(u -> {
                                                        Toast.makeText(this,
                                                                "✅ Approved & bus updated",
                                                                Toast.LENGTH_SHORT).show();
                                                        pendingList.remove(m);
                                                        historyList.add(0, m);
                                                        m.status = "APPROVED";
                                                        refreshPending();
                                                        refreshHistory();
                                                    })
                                                    .addOnFailureListener(e -> Toast.makeText(this,
                                                            "Approved but failed to update assignment: "
                                                                    + e.getMessage(),
                                                            Toast.LENGTH_LONG).show());
                                        })
                                        .addOnFailureListener(e -> Toast.makeText(this,
                                                "Approved but failed to load route: "
                                                        + e.getMessage(),
                                                Toast.LENGTH_LONG).show());
                            })
                            .addOnFailureListener(e -> Toast.makeText(this, "Failed: " + e.getMessage(),
                                    Toast.LENGTH_SHORT).show());
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
    }

    private void updateStudentBusAssignment(AdminChangeRequestModel m) {
        // Find student's active bus_assignment
        db.collection("bus_assignments")
                .whereEqualTo("student_id", m.studentId)
                .whereEqualTo("status", "ACTIVE")
                .limit(1)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        String assignmentId = snapshot.getDocuments().get(0).getId();

                        // ✅ Fetch requested route doc to get fee + full details
                        db.collection("routes")
                                .whereEqualTo("bus_number", m.requestedBusNumber)
                                .limit(1)
                                .get()
                                .addOnSuccessListener(routeSnap -> {

                                    // Build update map with all fields
                                    // StudentCurrentBusActivity needs
                                    Map<String, Object> updates = new HashMap<>();
                                    updates.put("route_id", m.requestedBusNumber);
                                    updates.put("bus_number", m.requestedBusNumber);
                                    updates.put("route_name", m.requestedRouteName);
                                    updates.put("selected_stop", m.requestedStop);
                                    updates.put("changed_at", Timestamp.now());

                                    // ✅ Copy extra fields from route doc
                                    if (!routeSnap.isEmpty()) {
                                        DocumentSnapshot routeDoc = routeSnap.getDocuments().get(0);
                                        String sector = routeDoc.getString("sector");
                                        String dName = routeDoc.getString("driver_name");
                                        if (dName == null || dName.isEmpty())
                                            dName = routeDoc.getString("incharge_name");
                                        String dContact = routeDoc.getString("driver_contact");
                                        if (dContact == null || dContact.isEmpty())
                                            dContact = routeDoc.getString("incharge_contact");
                                        Object fee = routeDoc.get("fee");

                                        if (sector != null)
                                            updates.put("sector", sector);
                                        if (dName != null) {
                                            updates.put("driver_name", dName);
                                            updates.put("incharge_name", null);
                                        }
                                        if (dContact != null) {
                                            updates.put("driver_contact", dContact);
                                            updates.put("incharge_contact", null);
                                        }
                                        if (fee != null)
                                            updates.put("fee", fee);
                                    }

                                    // ✅ Update bus_assignments
                                    db.collection("bus_assignments")
                                            .document(assignmentId)
                                            .update(updates)
                                            .addOnSuccessListener(v -> {

                                                // ✅ Update change_requests status
                                                db.collection("change_requests")
                                                        .document(m.docId)
                                                        .update(
                                                                "status", "APPROVED",
                                                                "reviewed_at", Timestamp.now());

                                                Toast.makeText(this,
                                                        "✅ Approved! Student moved to new bus.",
                                                        Toast.LENGTH_LONG).show();

                                                pendingList.remove(m);
                                                historyList.add(0, m);
                                                m.status = "APPROVED";
                                                refreshPending();
                                                refreshHistory();
                                            })
                                            .addOnFailureListener(e -> Toast.makeText(this,
                                                    "Failed to update: " + e.getMessage(),
                                                    Toast.LENGTH_SHORT).show());
                                })
                                .addOnFailureListener(e -> Toast.makeText(this,
                                        "Failed to fetch route: " + e.getMessage(),
                                        Toast.LENGTH_SHORT).show());
                    } else {
                        Toast.makeText(this,
                                "No active bus assignment found for student",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
    }

    // ══════════════════════════════════════════════════════════════════
    // REJECT
    // ══════════════════════════════════════════════════════════════════
    private void onReject(AdminChangeRequestModel m) {
        db.collection("change_requests").document(m.docId)
                .update("status", "REJECTED",
                        "reviewed_at", Timestamp.now())
                .addOnSuccessListener(v -> {
                    Toast.makeText(this, "Rejected",
                            Toast.LENGTH_SHORT).show();
                    pendingList.remove(m);
                    historyList.add(0, m);
                    m.status = "REJECTED";
                    refreshPending();
                    refreshHistory();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
    }

    // ══════════════════════════════════════════════════════════════════
    // BUILD MODEL
    // ══════════════════════════════════════════════════════════════════
    private AdminChangeRequestModel buildModel(DocumentSnapshot doc) {
        AdminChangeRequestModel m = new AdminChangeRequestModel();
        m.docId = doc.getId();
        m.studentId = doc.getString("student_id");
        m.currentRoute = doc.getString("current_route");
        m.currentRouteName = doc.getString("current_route_name");
        m.requestedRoute = doc.getString("requested_route");
        m.requestedRouteName = doc.getString("requested_route_name");
        m.requestedBusNumber = doc.getString("requested_bus_number");
        m.requestedStop = doc.getString("requested_stop");
        m.reason = doc.getString("reason");
        m.status = doc.getString("status");
        m.adminRemark = doc.getString("admin_remark");

        Timestamp ts = doc.getTimestamp("submitted_timestamp");
        if (ts != null)
            m.submittedDate = sdf.format(ts.toDate());

        Timestamp rv = doc.getTimestamp("reviewed_at");
        if (rv != null)
            m.reviewedDate = sdf.format(rv.toDate());

        return m;
    }

    // ══════════════════════════════════════════════════════════════════
    // BOTTOM SHEET
    // ══════════════════════════════════════════════════════════════════
    private static void showDetailBottomSheet(Context ctx,
            AdminChangeRequestModel m,
            boolean showActions,
            OnAction onApprove,
            OnAction onReject) {
        BottomSheetDialog dialog = new BottomSheetDialog(ctx);
        View view = LayoutInflater.from(ctx).inflate(
                R.layout.layout_change_request_detail_sheet, null);
        dialog.setContentView(view);

        setText(view, R.id.tvSheetStudentName, m.studentName);
        setText(view, R.id.tvSheetStudentReg,
                "Register No: " + (m.studentRegNo != null ? m.studentRegNo : "--"));

        setText(view, R.id.tvSheetCurrentBusNumber,
                m.currentBusNumber != null ? m.currentBusNumber : "--");
        setText(view, R.id.tvSheetCurrentRoute,
                m.currentRouteFull != null ? m.currentRouteFull : "--");
        setText(view, R.id.tvSheetCurrentStop,
                m.currentStop != null ? m.currentStop : "--");
        setText(view, R.id.tvSheetCurrentDriver,
                m.currentDriver != null ? m.currentDriver : "--");

        setText(view, R.id.tvSheetRequestedBusNumber,
                m.requestedBusNumber != null ? m.requestedBusNumber : "--");
        setText(view, R.id.tvSheetRequestedRoute,
                m.requestedRouteName != null ? m.requestedRouteName : "--");
        setText(view, R.id.tvSheetRequestedStop,
                m.requestedStop != null ? m.requestedStop : "--");
        setText(view, R.id.tvSheetRequestedDriver,
                m.requestedDriver != null ? m.requestedDriver : "--");

        setText(view, R.id.tvSheetReason, m.reason);
        setText(view, R.id.tvSheetDate, m.submittedDate);

        view.findViewById(R.id.btnClose).setOnClickListener(v -> dialog.dismiss());

        LinearLayout layoutActions = view.findViewById(R.id.layoutSheetActions);
        if (showActions && "PENDING".equalsIgnoreCase(m.status)) {
            layoutActions.setVisibility(View.VISIBLE);
            view.findViewById(R.id.btnSheetApprove).setOnClickListener(v -> {
                if (onApprove != null)
                    onApprove.onAction(m);
                dialog.dismiss();
            });
            view.findViewById(R.id.btnSheetReject).setOnClickListener(v -> {
                if (onReject != null)
                    onReject.onAction(m);
                dialog.dismiss();
            });
        } else {
            layoutActions.setVisibility(View.GONE);
        }

        dialog.show();
    }

    private static void setText(View parent, int id, String text) {
        TextView tv = parent.findViewById(id);
        if (tv != null)
            tv.setText(text != null ? text : "--");
    }

    // ══════════════════════════════════════════════════════════════════
    // ADAPTER
    // ══════════════════════════════════════════════════════════════════
    interface OnAction {
        void onAction(AdminChangeRequestModel m);
    }

    static class ChangeRequestAdapter
            extends RecyclerView.Adapter<ChangeRequestAdapter.VH> {

        List<AdminChangeRequestModel> list;
        boolean showActions;
        OnAction onApprove, onReject;

        ChangeRequestAdapter(List<AdminChangeRequestModel> list,
                boolean showActions,
                OnAction onApprove,
                OnAction onReject) {
            this.list = list;
            this.showActions = showActions;
            this.onApprove = onApprove;
            this.onReject = onReject;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_change_request_card, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            AdminChangeRequestModel m = list.get(pos);

            // Card click → bottom sheet
            h.itemView.setOnClickListener(v -> showDetailBottomSheet(
                    v.getContext(), m, showActions, onApprove, onReject));

            h.tvStudentName.setText(
                    m.studentName != null ? m.studentName : "Unknown");
            h.tvStudentId.setText(
                    m.studentRegNo != null ? "ID: " + m.studentRegNo : "");

            h.tvCurrentBusNumber.setText(
                    "Bus " + (m.currentBusNumber != null
                            ? m.currentBusNumber
                            : (m.currentRouteName != null ? m.currentRouteName : "--")));
            h.tvCurrentRouteName.setText(
                    m.currentRouteFull != null ? m.currentRouteFull
                            : (m.currentRouteName != null ? m.currentRouteName : "--"));

            h.tvRequestedBusNumber.setText(
                    "Bus " + (m.requestedBusNumber != null
                            ? m.requestedBusNumber
                            : "--"));
            h.tvRequestedRouteName.setText(
                    m.requestedRouteName != null ? m.requestedRouteName : "--");

            h.tvStop.setText(m.requestedStop != null ? m.requestedStop : "--");
            h.tvDate.setText(m.submittedDate != null ? m.submittedDate : "--");
            h.tvReason.setText(m.reason != null ? m.reason : "--");

            // Status badge
            String status = m.status != null ? m.status.toUpperCase() : "PENDING";
            h.tvStatusBadge.setText(status);
            switch (status) {
                case "APPROVED":
                    h.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_approved);
                    break;
                case "REJECTED":
                    h.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_rejected);
                    break;
                default:
                    h.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending);
                    break;
            }

            // Admin remark
            if ("APPROVED".equals(status)
                    && m.adminRemark != null && !m.adminRemark.isEmpty()) {
                h.layoutAdminRemark.setVisibility(View.VISIBLE);
                h.tvAdminRemark.setText(m.adminRemark);
            } else {
                h.layoutAdminRemark.setVisibility(View.GONE);
            }

            // Rejection reason
            if ("REJECTED".equals(status)) {
                h.layoutRejectionReason.setVisibility(View.VISIBLE);
                h.tvRejectionReason.setText(
                        m.adminRemark != null ? m.adminRemark : "No reason provided");
            } else {
                h.layoutRejectionReason.setVisibility(View.GONE);
            }

            // Action buttons
            if (showActions && "PENDING".equals(status)) {
                h.layoutActions.setVisibility(View.VISIBLE);
                h.btnApprove.setOnClickListener(v -> {
                    if (onApprove != null)
                        onApprove.onAction(m);
                });
                h.btnReject.setOnClickListener(v -> {
                    if (onReject != null)
                        onReject.onAction(m);
                });
            } else {
                h.layoutActions.setVisibility(View.GONE);
            }
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvStudentName, tvStudentId;
            TextView tvCurrentBusNumber, tvCurrentRouteName;
            TextView tvRequestedBusNumber, tvRequestedRouteName;
            TextView tvStop, tvDate, tvReason, tvStatusBadge;
            TextView tvAdminRemark, tvRejectionReason;
            LinearLayout layoutAdminRemark, layoutRejectionReason, layoutActions;
            Button btnApprove, btnReject;

            VH(@NonNull View v) {
                super(v);
                tvStudentName = v.findViewById(R.id.tvStudentName);
                tvStudentId = v.findViewById(R.id.tvStudentId);
                tvCurrentBusNumber = v.findViewById(R.id.tvCurrentBusNumber);
                tvCurrentRouteName = v.findViewById(R.id.tvCurrentRouteName);
                tvRequestedBusNumber = v.findViewById(R.id.tvRequestedBusNumber);
                tvRequestedRouteName = v.findViewById(R.id.tvRequestedRouteName);
                tvStop = v.findViewById(R.id.tvStop);
                tvDate = v.findViewById(R.id.tvDate);
                tvReason = v.findViewById(R.id.tvReason);
                tvStatusBadge = v.findViewById(R.id.tvStatusBadge);
                tvAdminRemark = v.findViewById(R.id.tvAdminRemark);
                tvRejectionReason = v.findViewById(R.id.tvRejectionReason);
                layoutAdminRemark = v.findViewById(R.id.layoutAdminRemark);
                layoutRejectionReason = v.findViewById(R.id.layoutRejectionReason);
                layoutActions = v.findViewById(R.id.layoutActions);
                btnApprove = v.findViewById(R.id.btnApprove);
                btnReject = v.findViewById(R.id.btnReject);
            }
        }
    }
}