package com.example.campusride;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminBusTrackingActivity extends BaseAdminActivity {

    private TextView tvTotalBuses, tvGpsActiveCount, tvGpsInactiveCount;
    private Spinner spinnerBusFilter;
    private RecyclerView rvBuses;
    private AdminBusTrackingAdapter adapter;
    private List<AdminBusTrackingModel> busList = new ArrayList<>();
    private List<AdminBusTrackingModel> filteredList = new ArrayList<>();
    private List<String> busNumbers = new ArrayList<>();

    private FirebaseFirestore db;
    private ListenerRegistration locationListener;
    private Map<String, ListenerRegistration> individualListeners = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_admin_bus_tracking);
        setToolbarTitle("Bus Tracking");
        highlightMenu(navManageBuses); // Or create a new nav item

        db = FirebaseFirestore.getInstance();
        initViews();
        loadAllBuses();
    }

    private void initViews() {
        tvTotalBuses = findViewById(R.id.tvTotalBuses);
        tvGpsActiveCount = findViewById(R.id.tvGpsActiveCount);
        tvGpsInactiveCount = findViewById(R.id.tvGpsInactiveCount);
        spinnerBusFilter = findViewById(R.id.spinnerBusFilter);
        rvBuses = findViewById(R.id.rvBuses);

        rvBuses.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminBusTrackingAdapter(this, filteredList);
        rvBuses.setAdapter(adapter);

        spinnerBusFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applyFilter(busNumbers.get(position));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void loadAllBuses() {
        db.collection("routes").get().addOnSuccessListener(snap -> {
            busList.clear();
            busNumbers.clear();
            busNumbers.add("All Buses");

            for (DocumentSnapshot doc : snap.getDocuments()) {
                AdminBusTrackingModel model = new AdminBusTrackingModel();
                model.setBusNumber(doc.getString("bus_number"));
                model.setRouteName(doc.getString("route_name"));
                model.setSector(doc.getString("sector"));
                model.setTotalSeats(doc.getLong("total_seats") != null ? doc.getLong("total_seats").intValue() : 0);
                model.setDriverName(doc.getString("driver_name") != null ? doc.getString("driver_name")
                        : doc.getString("incharge_name"));
                model.setDriverPhone(doc.getString("driver_contact") != null ? doc.getString("driver_contact")
                        : doc.getString("incharge_contact"));
                model.setInchargeName(doc.getString("incharge_name"));
                model.setInchargePhone(doc.getString("incharge_contact"));
                model.setFrom(doc.getString("start_point"));
                model.setTo(doc.getString("end_point"));
                model.setRouteId(doc.getId());

                if (model.getBusNumber() != null) {
                    busList.add(model);
                    busNumbers.add(model.getBusNumber());
                    listenToLocation(model.getBusNumber());
                }
            }

            ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_dropdown_item, busNumbers);
            spinnerBusFilter.setAdapter(spinnerAdapter);

            tvTotalBuses.setText(String.valueOf(busList.size()));
            fetchStudentCounts();
            updateStats();
            applyFilter("All Buses");
        });
    }

    private void listenToLocation(String busNum) {
        if (individualListeners.containsKey(busNum))
            return;

        ListenerRegistration lr = db.collection("bus_locations").document(busNum)
                .addSnapshotListener((doc, err) -> {
                    if (doc != null && doc.exists()) {
                        for (AdminBusTrackingModel m : busList) {
                            if (busNum.equals(m.getBusNumber())) {
                                m.setLat(doc.getDouble("lat"));
                                m.setLng(doc.getDouble("lng"));
                                m.setStatus(doc.getString("status"));
                                m.setTimestamp(doc.getTimestamp("timestamp"));
                                m.setLastAddress(doc.getString("address"));
                                break;
                            }
                        }
                        updateStats();
                        adapter.notifyDataSetChanged();
                    }
                });
        individualListeners.put(busNum, lr);
    }

    private void fetchStudentCounts() {
        db.collection("bus_assignments")
                .whereEqualTo("status", "ACTIVE")
                .get()
                .addOnSuccessListener(snap -> {
                    Map<String, Integer> counts = new HashMap<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        String bus = doc.getString("bus_number");
                        if (bus != null) {
                            counts.put(bus, counts.getOrDefault(bus, 0) + 1);
                        }
                    }
                    for (AdminBusTrackingModel m : busList) {
                        m.setTotalStudents(counts.getOrDefault(m.getBusNumber(), 0));
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    private void updateStats() {
        int active = 0;
        int inactive = 0;
        for (AdminBusTrackingModel m : busList) {
            if ("STARTED".equalsIgnoreCase(m.getStatus()))
                active++;
            else
                inactive++;
        }
        tvGpsActiveCount.setText(String.valueOf(active));
        tvGpsInactiveCount.setText(String.valueOf(inactive));
    }

    private void applyFilter(String busNum) {
        filteredList.clear();
        if ("All Buses".equals(busNum)) {
            filteredList.addAll(busList);
        } else {
            for (AdminBusTrackingModel m : busList) {
                if (busNum.equals(m.getBusNumber())) {
                    filteredList.add(m);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }

    public void showDetailedBottomSheet(AdminBusTrackingModel m) {
        AdminBusDetailBottomSheet sheet = new AdminBusDetailBottomSheet(m);
        sheet.show(getSupportFragmentManager(), "BusDetail");
    }

    public void sendGpsReminder(AdminBusTrackingModel m) {
        // 1. Find the user ID for this bus (Driver or In-Charge)
        db.collection("users")
                .whereEqualTo("bus_number", m.getBusNumber())
                .get()
                .addOnSuccessListener(snap -> {
                    List<String> targetIds = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        String role = doc.getString("role");
                        if ("Driver".equalsIgnoreCase(role) || "Staff".equalsIgnoreCase(role)) {
                            targetIds.add(doc.getId());
                        }
                    }

                    if (targetIds.isEmpty()) {
                        // Fallback: search in bus_incharges collection
                        db.collection("bus_incharges")
                                .whereEqualTo("bus_number", m.getBusNumber())
                                .get()
                                .addOnSuccessListener(snap2 -> {
                                    for (DocumentSnapshot d2 : snap2.getDocuments()) {
                                        targetIds.add(d2.getString("staff_id"));
                                    }

                                    if (targetIds.isEmpty()) {
                                        Toast.makeText(this, "No Driver/In-Charge found for this bus to notify.",
                                                Toast.LENGTH_SHORT).show();
                                    } else {
                                        sendToIds(targetIds, m.getBusNumber());
                                    }
                                });
                    } else {
                        sendToIds(targetIds, m.getBusNumber());
                    }
                });
    }

    private void sendToIds(List<String> ids, String busNum) {
        for (String uid : ids) {
            Map<String, Object> notif = new HashMap<>();
            notif.put("title", "URGENT: Enable GPS Tracking");
            notif.put("message", "High priority: Admin is requesting you to enable GPS tracking for Bus " + busNum
                    + " immediately.");
            notif.put("type", "Alert"); // Red icon/urgent style in driver app
            notif.put("timestamp", System.currentTimeMillis());
            notif.put("is_read", false);
            notif.put("user_id", uid);
            notif.put("sender_id", "ADMIN_SYSTEM");
            notif.put("sender_type", "ADMIN");
            notif.put("bus_number", busNum);

            db.collection("notifications").add(notif);
        }
        showTopSuccessBar("Success", "GPS Reminder sent to all personnel on Bus " + busNum);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        for (ListenerRegistration lr : individualListeners.values()) {
            lr.remove();
        }
    }
}
