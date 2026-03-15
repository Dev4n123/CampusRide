package com.example.campusride;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

public class StudentDashboardActivity extends BaseStudentActivity {

    RecyclerView recyclerViewRoutes;
    EditText searchRoutes;
    ProgressBar progressBar;
    View tvActiveBusBanner;
    View layoutRouteList;

    FirebaseFirestore db;
    StudentRouteAdapter adapter;
    List<StudentRouteModel> routeList = new ArrayList<>();
    List<StudentRouteModel> filteredRouteList = new ArrayList<>();

    private ListenerRegistration assignmentListener;
    private ListenerRegistration tempBusListener;
    private ListenerRegistration requestsListener;

    private boolean hasActiveBus = false;
    private boolean viewRoutesMode = false;
    private boolean hasLaunchedCurrentBus = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_student_dashboard);
        if (userId == null) {
            Toast.makeText(this, "Session expired.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        viewRoutesMode = getIntent().getBooleanExtra("VIEW_ROUTES", false);

        db = FirebaseFirestore.getInstance();

        layoutRouteList = findViewById(R.id.layoutRouteList);
        recyclerViewRoutes = findViewById(R.id.recyclerViewRoutes);
        searchRoutes = findViewById(R.id.searchRoutes);
        progressBar = findViewById(R.id.progressBar);
        tvActiveBusBanner = findViewById(R.id.tvActiveBusBanner);

        recyclerViewRoutes.setLayoutManager(new LinearLayoutManager(this));
        adapter = new StudentRouteAdapter(this, filteredRouteList, userId);
        recyclerViewRoutes.setAdapter(adapter);

        setupSearch();
        startAssignmentListener();
        startTempBusListener(); // ✅ also check temp bus
        applyMode();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        viewRoutesMode = intent.getBooleanExtra("VIEW_ROUTES", false);
        hasLaunchedCurrentBus = false;
        applyMode();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyMode();
        if (assignmentListener == null)
            startAssignmentListener();
        if (tempBusListener == null)
            startTempBusListener();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (assignmentListener != null)
            assignmentListener.remove();
        if (tempBusListener != null)
            tempBusListener.remove();
        if (requestsListener != null)
            requestsListener.remove();
    }

    private void applyMode() {
        if (layoutRouteList != null)
            layoutRouteList.setVisibility(View.VISIBLE);
        if (tvActiveBusBanner != null)
            tvActiveBusBanner.setVisibility(
                    hasActiveBus && viewRoutesMode ? View.VISIBLE : View.GONE);
        if (adapter != null)
            adapter.setViewOnlyMode(hasActiveBus);

        if (viewRoutesMode) {
            setToolbarTitle("Available Routes");
            highlightMenu(navAvailableRoutes);
        } else {
            setToolbarTitle("Dashboard");
            highlightMenu(navDashboard);
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // LISTENER 1 — watch for APPROVED regular/permanent bus
    // ══════════════════════════════════════════════════════════════════
    private void startAssignmentListener() {
        showLoading(true);

        assignmentListener = db.collection("bus_requests")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("status", "APPROVED")
                .addSnapshotListener((snap, err) -> {
                    showLoading(false);
                    if (err != null)
                        return;

                    if (snap != null && !snap.isEmpty()) {
                        hasActiveBus = true;

                        if (viewRoutesMode) {
                            applyMode();
                        } else if (!hasLaunchedCurrentBus) {
                            hasLaunchedCurrentBus = true;
                            Intent intent = new Intent(this, StudentCurrentBusActivity.class);
                            intent.putExtra("USER_ID", userId);
                            startActivity(intent);
                            finish();
                        }
                    } else {
                        // No permanent bus — check temp bus before clearing flag
                        if (!hasTempBus()) {
                            hasActiveBus = false;
                            hasLaunchedCurrentBus = false;
                            applyMode();
                        }
                    }

                    if (requestsListener == null)
                        startRequestsListener();
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // LISTENER 2 — watch for APPROVED temporary bus
    // ✅ FIXED: correct collection name = temporary_bus_requests
    // ══════════════════════════════════════════════════════════════════
    private void startTempBusListener() {
        tempBusListener = db.collection("temporary_bus_requests") // ✅ FIXED collection name
                .whereEqualTo("student_id", userId)
                .whereEqualTo("status", "APPROVED")
                .addSnapshotListener((snap, err) -> {
                    if (err != null)
                        return;

                    if (snap != null && !snap.isEmpty()) {
                        hasActiveBus = true;

                        if (viewRoutesMode) {
                            applyMode();
                        } else if (!hasLaunchedCurrentBus) {
                            hasLaunchedCurrentBus = true;
                            Intent intent = new Intent(this, StudentCurrentTempBusActivity.class);
                            intent.putExtra("USER_ID", userId);
                            startActivity(intent);
                            finish();
                        }
                    }
                    // Don't set hasActiveBus=false here — permanent bus listener handles that
                });
    }

    // ── Helper: does student currently have an approved temp bus? ────
    // Used to avoid clearing hasActiveBus flag incorrectly
    private boolean hasTempBus() {
        // This is a best-effort sync check — the async listener is the source of truth
        // Return false by default; the listener will set hasActiveBus=true if needed
        return false;
    }

    // ══════════════════════════════════════════════════════════════════
    // LISTENER 3 — load routes
    // ══════════════════════════════════════════════════════════════════
    private void startRequestsListener() {
        if (requestsListener != null) {
            requestsListener.remove();
            requestsListener = null;
        }

        requestsListener = db.collection("bus_requests")
                .whereEqualTo("student_id", userId)
                .addSnapshotListener((reqSnap, err) -> {
                    if (err != null)
                        return;

                    List<String> blockedIds = new ArrayList<>();
                    boolean hasPending = false;

                    if (reqSnap != null) {
                        for (DocumentSnapshot d : reqSnap.getDocuments()) {
                            String status = d.getString("status");
                            String routeId = d.getString("route_id");
                            if (routeId != null &&
                                    ("PENDING".equalsIgnoreCase(status) ||
                                            "APPROVED".equalsIgnoreCase(status)))
                                blockedIds.add(routeId);
                            if ("PENDING".equalsIgnoreCase(status))
                                hasPending = true;
                        }
                    }
                    loadActiveRoutes(blockedIds, hasPending);
                });
    }

    private void loadActiveRoutes(List<String> blockedRouteIds, boolean hasPendingRequest) {
        db.collection("routes").get()
                .addOnSuccessListener(snapshot -> {
                    routeList.clear();
                    filteredRouteList.clear();

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String status = doc.getString("status");
                        if (status == null || !status.equalsIgnoreCase("ACTIVE"))
                            continue;
                        if (blockedRouteIds.contains(doc.getId()))
                            continue;

                        StudentRouteModel model = new StudentRouteModel();
                        model.requestId = doc.getId();

                        Object busObj = doc.get("bus_number");
                        if (busObj instanceof String)
                            model.busNumber = (String) busObj;
                        else if (busObj instanceof Number)
                            model.busNumber = String.valueOf(((Number) busObj).intValue());
                        else
                            model.busNumber = "N/A";

                        model.routeName = doc.getString("route_name") != null ? doc.getString("route_name") : "Route";
                        model.startPoint = doc.getString("start_point") != null ? doc.getString("start_point") : "N/A";
                        model.endPoint = doc.getString("end_point") != null ? doc.getString("end_point") : "N/A";
                        model.sector = doc.getString("sector") != null ? doc.getString("sector") : "-";

                        Long seats = doc.getLong("total_seats");
                        model.totalSeats = seats != null ? seats.intValue() : 0;
                        model.availableSeats = model.totalSeats;
                        model.timing = "Morning & Evening";
                        model.busInCharge = doc.getString("bus_incharge") != null ? doc.getString("bus_incharge") : "Not Assigned";
                        model.hasPendingRequest = hasPendingRequest;

                        loadFeeAndSeats(model);
                        routeList.add(model);
                    }

                    filteredRouteList.addAll(routeList);
                    adapter.setViewOnlyMode(hasActiveBus);
                    adapter.notifyDataSetChanged();
                    showLoading(false);
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed to load routes: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void loadFeeAndSeats(StudentRouteModel model) {
        db.collection("routes").document(model.requestId).collection("stops").get()
                .addOnSuccessListener(snapshot -> {
                    int min = Integer.MAX_VALUE, max = 0;
                    model.stops.clear();

                    for (DocumentSnapshot d : snapshot.getDocuments()) {
                        String stopName = d.getString("stop_name");
                        if (stopName != null)
                            model.stops.add(stopName);

                        Object feeObj = d.get("semester_fee");
                        if (feeObj == null)
                            feeObj = d.get("fee");

                        if (feeObj instanceof Number) {
                            int fee = ((Number) feeObj).intValue();
                            min = Math.min(min, fee);
                            max = Math.max(max, fee);
                        } else if (feeObj != null) {
                            try {
                                int fee = Integer.parseInt(feeObj.toString());
                                min = Math.min(min, fee);
                                max = Math.max(max, fee);
                            } catch (Exception ignored) {
                            }
                        }
                    }

                    model.stopCount = model.stops.size();
                    if (model.stopCount > 0) {
                        model.firstStop = model.stops.get(0);
                        model.lastStop = model.stops.get(model.stopCount - 1);
                    }

                    if (model.stopCount == 0)
                        model.stopsPreview = "No stops";
                    else if (model.stopCount == 1)
                        model.stopsPreview = "1 stop: " + model.stops.get(0);
                    else if (model.stopCount == 2)
                        model.stopsPreview = "2 stops: " + model.stops.get(0) + ", " + model.stops.get(1);
                    else
                        model.stopsPreview = model.stopCount + " stops: " + model.stops.get(0) + ", "
                                + model.stops.get(1) + " +" + (model.stopCount - 2) + " more";

                    if (min != Integer.MAX_VALUE) {
                        model.minSemesterFee = min;
                        model.maxSemesterFee = max;
                    }
                    adapter.notifyDataSetChanged();
                });

        db.collection("bus_assignments").whereEqualTo("route_id", model.requestId).get()
                .addOnSuccessListener(snapshot -> {
                    model.availableSeats = Math.max(0, model.totalSeats - snapshot.size());
                    adapter.notifyDataSetChanged();
                });
    }

    private void setupSearch() {
        searchRoutes.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE ||
                    (event != null && event.getAction() == KeyEvent.ACTION_DOWN &&
                            event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                performSearch(searchRoutes.getText().toString());
                searchRoutes.clearFocus();
                return true;
            }
            return false;
        });
        searchRoutes.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int i, int i1, int i2) {
            }

            @Override
            public void afterTextChanged(Editable s) {
            }

            @Override
            public void onTextChanged(CharSequence s, int i, int i1, int i2) {
                performSearch(s.toString());
            }
        });
    }

    private void performSearch(String query) {
        filteredRouteList.clear();
        if (query == null || query.trim().isEmpty()) {
            filteredRouteList.addAll(routeList);
        } else {
            String q = query.toLowerCase().trim();
            for (StudentRouteModel r : routeList) {
                if ((r.busNumber != null && r.busNumber.toLowerCase().contains(q)) ||
                        (r.routeName != null && r.routeName.toLowerCase().contains(q)) ||
                        (r.startPoint != null && r.startPoint.toLowerCase().contains(q)) ||
                        (r.endPoint != null && r.endPoint.toLowerCase().contains(q)) ||
                        (r.sector != null && r.sector.toLowerCase().contains(q)))
                    filteredRouteList.add(r);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void showLoading(boolean show) {
        if (progressBar != null)
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (recyclerViewRoutes != null)
            recyclerViewRoutes.setVisibility(show ? View.GONE : View.VISIBLE);
    }
}