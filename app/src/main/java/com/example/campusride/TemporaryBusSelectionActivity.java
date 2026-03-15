package com.example.campusride;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class TemporaryBusSelectionActivity extends BaseStudentActivity {

    RecyclerView recyclerBuses;
    ProgressBar progressBar;
    LinearLayout emptyState;
    TextView busCountText;
    EditText searchBus;

    FirebaseFirestore db;

    final List<TemporaryBusModel> allBuses = new ArrayList<>();
    final List<TemporaryBusModel> filteredBuses = new ArrayList<>();
    TemporaryBusAdapter adapter;

    String searchQuery = "";

    // ✅ hasPending = true means student has ANY pending temp request
    // ✅ pendingRouteId = the specific route (may be empty string if not saved
    // properly)
    boolean hasPending = false;
    String pendingRouteId = null;
    ListenerRegistration pendingListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        inflateContent(R.layout.temporary_bus_service);
        setToolbarTitle("Temporary Bus");
        highlightMenu(navTemporaryBus);

        if (userId == null) {
            Toast.makeText(this, "Session expired", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();

        recyclerBuses = findViewById(R.id.recyclerBuses);
        progressBar = findViewById(R.id.progressBar);
        emptyState = findViewById(R.id.emptyState);
        busCountText = findViewById(R.id.busCountText);
        searchBus = findViewById(R.id.searchBus);

        recyclerBuses.setLayoutManager(new LinearLayoutManager(this));

        adapter = new TemporaryBusAdapter(
                this,
                filteredBuses,
                userId,
                hasPending,
                pendingRouteId,
                bus -> new BottomSheetTemporaryBusDetails(
                        this, bus, userId, hasPending, pendingRouteId).show());

        recyclerBuses.setAdapter(adapter);

        setupSearch();
        startPendingListener();
        loadRoutes();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (pendingListener != null)
            pendingListener.remove();
    }

    // ══════════════════════════════════════════════════════════════════
    // REAL-TIME LISTENER — watch ANY pending temp request for this student
    // ══════════════════════════════════════════════════════════════════
    private void startPendingListener() {
        pendingListener = db.collection("temporary_bus_requests")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("status", "PENDING")
                .addSnapshotListener((snap, err) -> {
                    if (err != null)
                        return;

                    if (snap != null && !snap.isEmpty()) {
                        hasPending = true;
                        // Get route_id — may be empty string if not saved properly
                        DocumentSnapshot doc = snap.getDocuments().get(0);
                        String rid = doc.getString("route_id");
                        pendingRouteId = (rid != null && !rid.isEmpty()) ? rid : null;
                    } else {
                        hasPending = false;
                        pendingRouteId = null;
                    }

                    // ✅ Update adapter in real time
                    adapter.setPending(hasPending, pendingRouteId); // notifyDataSetChanged() called inside
                });
    }

    private void setupSearch() {
        if (searchBus == null)
            return;
        searchBus.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int i, int i1, int i2) {
            }

            @Override
            public void afterTextChanged(Editable s) {
            }

            @Override
            public void onTextChanged(CharSequence s, int i, int i1, int i2) {
                searchQuery = s.toString().trim().toLowerCase();
                applySearch();
            }
        });
    }

    private void loadRoutes() {
        progressBar.setVisibility(View.VISIBLE);
        emptyState.setVisibility(View.GONE);
        recyclerBuses.setVisibility(View.GONE);
        if (busCountText != null)
            busCountText.setText("Loading...");

        db.collection("routes")
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.isEmpty()) {
                        progressBar.setVisibility(View.GONE);
                        allBuses.clear();
                        updateBusCount();
                        applySearch();
                        return;
                    }

                    final List<TemporaryBusModel> tempList = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        TemporaryBusModel bus = new TemporaryBusModel();
                        bus.id = doc.getId();
                        bus.busNumber = doc.getString("bus_number");
                        bus.route = doc.getString("route_name");
                        bus.startPoint = doc.getString("start_point");
                        bus.endPoint = doc.getString("end_point");
                        String driverName = doc.getString("driver_name");
                        if (driverName == null || driverName.isEmpty())
                            driverName = doc.getString("incharge_name");
                        bus.driverName = driverName;

                        String driverPhone = doc.getString("driver_contact");
                        if (driverPhone == null || driverPhone.isEmpty())
                            driverPhone = doc.getString("incharge_contact");
                        bus.driverPhone = driverPhone;
                        bus.busInCharge = doc.getString("bus_incharge") != null ? doc.getString("bus_incharge") : "Not Assigned";
                        bus.totalSeats = safeInt(doc.get("total_seats"));
                        bus.availableSeats = bus.totalSeats;
                        String status = doc.getString("status");
                        bus.isActive = status != null && status.equalsIgnoreCase("ACTIVE");
                        tempList.add(bus);
                    }

                    final int total = tempList.size();
                    final AtomicInteger pending = new AtomicInteger(total);

                    for (TemporaryBusModel bus : tempList) {
                        loadStops(bus, () -> {
                            if (pending.decrementAndGet() == 0) {
                                runOnUiThread(() -> {
                                    allBuses.clear();
                                    allBuses.addAll(tempList);
                                    progressBar.setVisibility(View.GONE);
                                    updateBusCount();
                                    applySearch();
                                });
                            }
                        });
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    if (busCountText != null)
                        busCountText.setText("0 buses available");
                    Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void loadStops(TemporaryBusModel bus, Runnable onDone) {
        db.collection("routes").document(bus.id).collection("stops").get()
                .addOnSuccessListener(snapshot -> {
                    bus.stops.clear();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        TempBusStop stop = new TempBusStop();
                        stop.stopName = doc.getString("stop_name");
                        stop.morningTime = doc.getString("morning_time");
                        stop.eveningTime = doc.getString("evening_time");
                        stop.stopOrder = safeInt(doc.get("stop_order"));
                        stop.semesterFee = safeInt(doc.get("semester_fee"));
                        stop.monthlyFee = Math.round(stop.semesterFee / 5f);
                        stop.weeklyFee = Math.round(stop.semesterFee / 22f);
                        stop.dailyFee = Math.round(stop.semesterFee / 110f);
                        bus.stops.add(stop);
                    }
                    bus.stops.sort((a, b) -> Integer.compare(a.stopOrder, b.stopOrder));
                    onDone.run();
                })
                .addOnFailureListener(e -> onDone.run());
    }

    private void updateBusCount() {
        if (busCountText == null)
            return;
        int count = allBuses.size();
        busCountText.setText(count + (count == 1 ? " bus available" : " buses available"));
    }

    private void applySearch() {
        filteredBuses.clear();
        for (TemporaryBusModel bus : allBuses) {
            // ✅ Task 1: Hide disabled buses from temporary dashboard
            if (!bus.isActive)
                continue;

            if (searchQuery.isEmpty()) {
                filteredBuses.add(bus);
            } else {
                if (contains(bus.busNumber, searchQuery) ||
                        contains(bus.route, searchQuery) ||
                        contains(bus.startPoint, searchQuery) ||
                        contains(bus.endPoint, searchQuery) ||
                        contains(bus.driverName, searchQuery)) {
                    filteredBuses.add(bus);
                }
            }
        }
        adapter.notifyDataSetChanged();
        boolean empty = filteredBuses.isEmpty();
        recyclerBuses.setVisibility(empty ? View.GONE : View.VISIBLE);
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private boolean contains(String field, String query) {
        return field != null && field.toLowerCase().contains(query);
    }

    private int safeInt(Object value) {
        if (value == null)
            return 0;
        if (value instanceof Number)
            return ((Number) value).intValue();
        try {
            return Integer.parseInt(value.toString());
        } catch (Exception e) {
            return 0;
        }
    }
}