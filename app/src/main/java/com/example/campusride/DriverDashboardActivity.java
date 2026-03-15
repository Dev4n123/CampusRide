package com.example.campusride;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class DriverDashboardActivity extends AppCompatActivity {

    // ── Toolbar / Nav ─────────────────────────────────────────────────
    DrawerLayout drawerLayout;
    NavigationView navigationView;
    MaterialToolbar topAppBar;
    BottomNavigationView bottomNav;

    // ── Hero card ─────────────────────────────────────────────────────
    TextView tvBusLabel; // "BUS-1"
    TextView tvRouteLabel; // "Mavelikkara"
    TextView tvApprovedCount; // "8/49" (students / total_seats)
    TextView tvLiveStatus; // "active" / "● live"

    TextView tvTotalStudents; // total active bus_assignments
    TextView tvStopsCount; // stops subcollection count

    // ── Notification badge ────────────────────────────────────────────
    TextView tvNotifBadge;

    // ── Recent list ───────────────────────────────────────────────────
    RecyclerView rvRecentSubmissions;

    // ── Quick action buttons ──────────────────────────────────────────
    LinearLayout btnShareLocation;
    LinearLayout quickShareLocation;
    LinearLayout quickNotifications;
    LinearLayout quickStudentList;
    LinearLayout quickBusDetails;

    // ── Firestore / state ─────────────────────────────────────────────
    FirebaseFirestore db;
    ListenerRegistration trackingListener;

    String driverId;
    String assignedBusNumber; // e.g. "2"
    String assignedRouteName; // e.g. "Mavelikkara"
    String assignedRouteDocId; // actual Firestore doc ID
    long totalSeats = 0; // from routes.total_seats

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driver_dashboard);

        driverId = getIntent().getStringExtra("USER_ID");
        if (driverId == null || driverId.isEmpty()) {
            Toast.makeText(this, "Session error.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        bindViews();
        setupToolbar();
        setupDrawer();
        setupBottomNav();
        setupClickListeners();
        loadAssignedBus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAssignedBus();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (trackingListener != null)
            trackingListener.remove();
    }

    // ══════════════════════════════════════════════════════════════════
    // BIND VIEWS
    // ══════════════════════════════════════════════════════════════════
    private void bindViews() {
        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
        topAppBar = findViewById(R.id.topAppBar);
        bottomNav = findViewById(R.id.bottomNav);

        tvBusLabel = findViewById(R.id.tvBusLabel);
        tvRouteLabel = findViewById(R.id.tvRouteLabel);
        tvApprovedCount = findViewById(R.id.tvApprovedCount);
        tvLiveStatus = findViewById(R.id.tvLiveStatus);

        tvTotalStudents = findViewById(R.id.tvTotalStudents);
        tvStopsCount = findViewById(R.id.tvPendingCount);
        tvNotifBadge = findViewById(R.id.tvNotifBadge);

        rvRecentSubmissions = findViewById(R.id.rvRecentSubmissions);
        rvRecentSubmissions.setLayoutManager(new LinearLayoutManager(this));

        btnShareLocation = findViewById(R.id.btnShareLocation);
        quickShareLocation = findViewById(R.id.quickShareLocation);
        quickNotifications = findViewById(R.id.quickNotifications);
        quickStudentList = findViewById(R.id.quickStudentList);
        quickBusDetails = findViewById(R.id.quickBusDetails);
    }

    // ══════════════════════════════════════════════════════════════════
    // TOOLBAR + NAVIGATION
    // ══════════════════════════════════════════════════════════════════
    private void setupToolbar() {
        setSupportActionBar(topAppBar);
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, topAppBar,
                R.string.app_name, R.string.app_name);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();
    }

    private void setupDrawer() {
        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                /* already here */ } else if (id == R.id.nav_status)
                openShareLocation();
            else if (id == R.id.nav_help) {
                startActivity(new Intent(this, DriverHelpActivity.class));
            } else if (id == R.id.nav_logout) {
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            }
            drawerLayout.closeDrawers();
            return true;
        });
    }

    private void setupBottomNav() {
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home)
                return true;
            if (id == R.id.nav_status) {
                openShareLocation();
                return true;
            }
            return false;
        });
    }

    // ══════════════════════════════════════════════════════════════════
    // CLICK LISTENERS
    // ══════════════════════════════════════════════════════════════════
    private void setupClickListeners() {
        if (btnShareLocation != null)
            btnShareLocation.setOnClickListener(v -> openShareLocation());
        if (quickShareLocation != null)
            quickShareLocation.setOnClickListener(v -> openShareLocation());

        if (quickNotifications != null)
            quickNotifications.setOnClickListener(v -> openNotifications());

        if (quickStudentList != null)
            quickStudentList.setOnClickListener(v -> openStudentList());

        if (quickBusDetails != null)
            quickBusDetails.setOnClickListener(v -> openBusDetails());
    }

    // ══════════════════════════════════════════════════════════════════
    // STEP 1: FIND ROUTE ASSIGNED TO THIS INCHARGE
    // Strategy: try incharge_id → incharge_contact → incharge_name
    // ══════════════════════════════════════════════════════════════════
    private void loadAssignedBus() {
        // Try new DRIVER fields first
        db.collection("routes")
                .whereEqualTo("driver_id", driverId)
                .limit(1).get()
                .addOnSuccessListener(snap -> {
                    if (!snap.isEmpty()) {
                        processRouteDoc(snap.getDocuments().get(0));
                    } else {
                        // Try old INCHARGE_ID for compatibility
                        db.collection("routes")
                                .whereEqualTo("incharge_id", driverId)
                                .limit(1).get()
                                .addOnSuccessListener(s1 -> {
                                    if (!s1.isEmpty()) {
                                        processRouteDoc(s1.getDocuments().get(0));
                                    } else {
                                        fallbackToUserDoc();
                                    }
                                });
                    }
                })
                .addOnFailureListener(e -> fallbackToUserDoc());
    }

    private void fallbackToUserDoc() {
        db.collection("users").document(driverId).get()
                .addOnSuccessListener(userDoc -> {
                    if (!userDoc.exists()) {
                        showNoBus();
                        return;
                    }
                    String phone = userDoc.getString("phone");
                    String name = userDoc.getString("username");
                    if (phone != null && !phone.isEmpty()) {
                        // Search by driver_contact then incharge_contact
                        db.collection("routes")
                                .whereEqualTo("driver_contact", phone)
                                .limit(1).get()
                                .addOnSuccessListener(s2 -> {
                                    if (!s2.isEmpty()) {
                                        processRouteDoc(s2.getDocuments().get(0));
                                    } else {
                                        db.collection("routes")
                                                .whereEqualTo("incharge_contact", phone)
                                                .limit(1).get()
                                                .addOnSuccessListener(s3 -> {
                                                    if (!s3.isEmpty())
                                                        processRouteDoc(s3.getDocuments().get(0));
                                                    else if (name != null)
                                                        matchByName(name);
                                                    else
                                                        showNoBus();
                                                });
                                    }
                                });
                    } else if (name != null) {
                        matchByName(name);
                    } else {
                        showNoBus();
                    }
                });
    }

    private void matchByName(String name) {
        // Try driver_name then incharge_name
        db.collection("routes")
                .whereEqualTo("driver_name", name)
                .limit(1).get()
                .addOnSuccessListener(snap -> {
                    if (!snap.isEmpty()) {
                        processRouteDoc(snap.getDocuments().get(0));
                    } else {
                        db.collection("routes")
                                .whereEqualTo("incharge_name", name)
                                .limit(1).get()
                                .addOnSuccessListener(s2 -> {
                                    if (!s2.isEmpty())
                                        processRouteDoc(s2.getDocuments().get(0));
                                    else
                                        showNoBus();
                                });
                    }
                })
                .addOnFailureListener(e -> showNoBus());
    }

    // ══════════════════════════════════════════════════════════════════
    // STEP 2: PROCESS ROUTE DOC → fill all UI
    // ══════════════════════════════════════════════════════════════════
    private void processRouteDoc(DocumentSnapshot routeDoc) {
        assignedRouteDocId = routeDoc.getId();

        // ✅ bus_number can be String or Number in Firestore
        Object busNumObj = routeDoc.get("bus_number");
        assignedBusNumber = busNumObj instanceof Number
                ? String.valueOf(((Number) busNumObj).intValue())
                : String.valueOf(busNumObj);

        assignedRouteName = routeDoc.getString("route_name");

        // ✅ total_seats from routes doc — used in hero card "8/49"
        Long ts = routeDoc.getLong("total_seats");
        totalSeats = ts != null ? ts : 0;

        // Hero card
        if (tvBusLabel != null)
            tvBusLabel.setText("BUS-" + assignedBusNumber);
        if (tvRouteLabel != null)
            tvRouteLabel.setText(assignedRouteName != null ? assignedRouteName : "--");

        // Load all data in parallel
        loadStudentStats();
        loadStopCount();
        loadNotificationBadge();
        listenToTrackingStatus();
    }

    // ══════════════════════════════════════════════════════════════════
    // LOAD STUDENT STATS: Total / Paid / Unpaid
    // ══════════════════════════════════════════════════════════════════
    private void loadStudentStats() {
        if (assignedBusNumber == null)
            return;

        // ✅ Count ACTIVE students on this bus
        db.collection("bus_assignments")
                .whereEqualTo("bus_number", assignedBusNumber)
                .whereEqualTo("status", "ACTIVE")
                .get()
                .addOnSuccessListener(assignSnap -> {
                    int total = assignSnap.size();

                    // Update total immediately
                    if (tvTotalStudents != null)
                        tvTotalStudents.setText(String.valueOf(total));

                    // Hero card: "8/49"
                    if (tvApprovedCount != null)
                        tvApprovedCount.setText(total + "/" + totalSeats);
                })
                .addOnFailureListener(e -> {
                    if (tvTotalStudents != null)
                        tvTotalStudents.setText("--");
                    if (tvApprovedCount != null)
                        tvApprovedCount.setText("--/--");
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // LOAD STOP COUNT + recent stops list
    // ══════════════════════════════════════════════════════════════════
    private void loadStopCount() {
        if (assignedRouteDocId == null)
            return;

        db.collection("routes").document(assignedRouteDocId)
                .collection("stops")
                .get()
                .addOnSuccessListener(snap -> {
                    List<DocumentSnapshot> sortedDocs = new ArrayList<>(snap.getDocuments());
                    sortedDocs.sort((a, b) -> {
                        long o1 = a.contains("stop_order") ? a.getLong("stop_order") : 999;
                        long o2 = b.contains("stop_order") ? b.getLong("stop_order") : 999;
                        return Long.compare(o1, o2);
                    });

                    if (tvStopsCount != null)
                        tvStopsCount.setText(String.valueOf(sortedDocs.size()));

                    // ✅ Show stops in the recycler as recent list
                    List<Submission> items = new ArrayList<>();
                    for (DocumentSnapshot doc : sortedDocs) {
                        Submission s = new Submission();
                        s.routeName = doc.getString("stop_name");
                        s.busNumber = assignedBusNumber;
                        String morning = doc.getString("morning_time");
                        String evening = doc.getString("evening_time");
                        s.status = (morning != null ? morning : "--")
                                + " / " + (evening != null ? evening : "--");
                        items.add(s);
                    }
                    if (rvRecentSubmissions != null)
                        rvRecentSubmissions.setAdapter(
                                new DriverSubmissionAdapter(items));
                })
                .addOnFailureListener(e -> {
                    // retry without orderBy if stop_order field missing
                    db.collection("routes").document(assignedRouteDocId)
                            .collection("stops").get()
                            .addOnSuccessListener(snap2 -> {
                                if (tvStopsCount != null)
                                    tvStopsCount.setText(String.valueOf(snap2.size()));

                                List<Submission> items = new ArrayList<>();
                                for (DocumentSnapshot doc : snap2.getDocuments()) {
                                    Submission s = new Submission();
                                    s.routeName = doc.getString("stop_name");
                                    s.busNumber = assignedBusNumber;
                                    s.status = doc.getString("morning_time")
                                            + " / " + doc.getString("evening_time");
                                    items.add(s);
                                }
                                if (rvRecentSubmissions != null)
                                    rvRecentSubmissions.setAdapter(
                                            new DriverSubmissionAdapter(items));
                            });
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // NOTIFICATION BADGE COUNT
    // ══════════════════════════════════════════════════════════════════
    private void loadNotificationBadge() {
        // ✅ Notifications for this incharge (user_id field)
        db.collection("notifications")
                .whereEqualTo("user_id", driverId)
                .whereEqualTo("is_read", false)
                .get()
                .addOnSuccessListener(snap -> {
                    if (tvNotifBadge == null)
                        return;
                    int count = snap.size();
                    if (count > 0) {
                        tvNotifBadge.setText(String.valueOf(count));
                        tvNotifBadge.setVisibility(View.VISIBLE);
                    } else {
                        tvNotifBadge.setVisibility(View.GONE);
                    }
                })
                .addOnFailureListener(e -> {
                    if (tvNotifBadge != null)
                        tvNotifBadge.setVisibility(View.GONE);
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // LIVE TRACKING STATUS — real-time listener
    // ══════════════════════════════════════════════════════════════════
    private void listenToTrackingStatus() {
        if (assignedBusNumber == null)
            return;
        if (trackingListener != null)
            trackingListener.remove();

        trackingListener = db.collection("bus_locations")
                .document(assignedBusNumber)
                .addSnapshotListener((doc, err) -> {
                    if (tvLiveStatus == null)
                        return;
                    if (doc != null && doc.exists()
                            && "ACTIVE".equalsIgnoreCase(doc.getString("status"))) {
                        tvLiveStatus.setText("● live");
                        tvLiveStatus.setTextColor(0xFF2E7D32); // Deep Green
                        tvLiveStatus.setBackgroundResource(R.drawable.bg_badge_active_green);
                    } else {
                        tvLiveStatus.setText("● offline");
                        tvLiveStatus.setTextColor(0xFFD32F2F); // Red
                        tvLiveStatus.setBackgroundResource(R.drawable.bg_badge_rejected);
                    }
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // NAVIGATION HELPERS
    // ══════════════════════════════════════════════════════════════════
    private void openShareLocation() {
        if (assignedBusNumber == null) {
            Toast.makeText(this, "No bus assigned yet.", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, BusShareLocationActivity.class);
        intent.putExtra("BUS_NUMBER", assignedBusNumber);
        intent.putExtra("ROUTE_NAME", assignedRouteName != null ? assignedRouteName : "");
        startActivity(intent);
    }

    private void openStudentList() {
        if (assignedBusNumber == null)
            return;
        // ✅ Opens driver-specific student list filtered to this bus
        Intent i = new Intent(this, DriverStudentsActivity.class);
        i.putExtra("BUS_NUMBER", assignedBusNumber);
        i.putExtra("ROUTE_NAME", assignedRouteName != null ? assignedRouteName : "");
        i.putExtra("ROUTE_DOC_ID", assignedRouteDocId);
        i.putExtra("USER_ID", driverId);
        startActivity(i);
    }

    private void openNotifications() {
        Intent i = new Intent(this, DriverNotificationsActivity.class);
        i.putExtra("USER_ID", driverId);
        startActivity(i);
    }

    private void openBusDetails() {
        if (assignedRouteDocId == null)
            return;
        Intent i = new Intent(this, DriverRouteActivity.class);
        i.putExtra("ROUTE_DOC_ID", assignedRouteDocId);
        i.putExtra("BUS_NUMBER", assignedBusNumber);
        i.putExtra("ROUTE_NAME", assignedRouteName);
        startActivity(i);
    }

    // ══════════════════════════════════════════════════════════════════
    // NO BUS ASSIGNED STATE
    // ══════════════════════════════════════════════════════════════════
    private void showNoBus() {
        if (tvBusLabel != null)
            tvBusLabel.setText("No Bus");
        if (tvRouteLabel != null)
            tvRouteLabel.setText("Contact admin");
        if (tvApprovedCount != null)
            tvApprovedCount.setText("0/0");
        if (tvTotalStudents != null)
            tvTotalStudents.setText("0");
        if (tvStopsCount != null)
            tvStopsCount.setText("0");
        if (btnShareLocation != null) {
            btnShareLocation.setAlpha(0.4f);
            btnShareLocation.setEnabled(false);
        }
        Toast.makeText(this, "No bus assigned. Contact admin.", Toast.LENGTH_LONG).show();
    }
}