package com.example.campusride;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class StaffDashboardActivity extends AppCompatActivity {

    // ================= DRAWER =================
    DrawerLayout drawerLayout;

    // ================= DASHBOARD COUNTS =================
    TextView tvTotalRequests, tvPending, tvApproved, tvInCharges, tvViewAll;

    // ================= STAFF HEADER =================
    TextView tvStaffName, tvStaffEmail;

    // ================= LIST =================
    RecyclerView rvPendingApprovals;
    CardView cardPending;

    // ================= NAV ITEMS =================
    LinearLayout navDashboard;
    LinearLayout navPendingApprovals;
    LinearLayout navReports;
    LinearLayout navSettings;
    LinearLayout navBusStudents;
    LinearLayout navApprovedStudents;
    LinearLayout navStudentSearch;
    LinearLayout navVerificationRequests;
    LinearLayout navLogout;

    DatabaseHelper db;

    // =====================================================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_dashboard);

        db = new DatabaseHelper(this);

        bindViews();
        loadStaffProfile();
        loadDashboard();
        setupClicks();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboard();
    }

    // =====================================================
    // VIEW BINDING
    // =====================================================
    private void bindViews() {

        drawerLayout = findViewById(R.id.drawer_layout);

        // Dashboard counters
        tvTotalRequests = findViewById(R.id.tv_total_requests);
        tvPending = findViewById(R.id.tv_pending);
        tvApproved = findViewById(R.id.tv_approved);
        tvInCharges = findViewById(R.id.tv_in_charges);
        tvViewAll = findViewById(R.id.tv_view_all);

        // Staff header
        tvStaffName = findViewById(R.id.tv_staff_name);
        tvStaffEmail = findViewById(R.id.tv_staff_email);

        // List
        rvPendingApprovals = findViewById(R.id.rv_pending_approvals);
        cardPending = findViewById(R.id.card_pending);

        // Navigation items
        navDashboard = findViewById(R.id.nav_dashboard);
        navPendingApprovals = findViewById(R.id.nav_pending_approvals);
        navReports = findViewById(R.id.nav_reports);
        navSettings = findViewById(R.id.nav_settings);
        navBusStudents = findViewById(R.id.nav_bus_students);
        navApprovedStudents = findViewById(R.id.nav_approved_students);
        navStudentSearch = findViewById(R.id.nav_student_search);
        navVerificationRequests = findViewById(R.id.nav_verification_requests);
        navLogout = findViewById(R.id.nav_logout);
    }

    // =====================================================
    // DYNAMIC STAFF PROFILE
    // =====================================================
    private void loadStaffProfile() {

        Intent intent = getIntent();

        String name = intent.getStringExtra("staff_name");
        String email = intent.getStringExtra("staff_email");

        if (tvStaffName != null) {
            tvStaffName.setText(
                    name != null && !name.isEmpty() ? name : "Staff Member"
            );
        }

        if (tvStaffEmail != null) {
            tvStaffEmail.setText(
                    email != null && !email.isEmpty() ? email : ""
            );
        }
    }

    // =====================================================
    // DASHBOARD DATA
    // =====================================================
    private void loadDashboard() {

        tvTotalRequests.setText(String.valueOf(db.getTotalRequestsCount()));
        tvPending.setText(String.valueOf(db.getPendingCount()));
        tvApproved.setText(String.valueOf(db.getApprovedCount()));
        tvInCharges.setText(String.valueOf(db.getDistinctInchargeCount()));

        List<Submission> list = new ArrayList<>();
        Cursor c = db.getPendingRequests();

        if (c != null) {
            while (c.moveToNext()) {

                Submission s = new Submission();
                s.requestId = c.getInt(c.getColumnIndexOrThrow("request_id"));
                s.routeName = c.getString(c.getColumnIndexOrThrow("route_name"));
                s.busNumber = c.getString(c.getColumnIndexOrThrow("bus_number"));
                s.sector = c.getString(c.getColumnIndexOrThrow("sector"));
                s.startPoint = c.getString(c.getColumnIndexOrThrow("start_point"));
                s.endPoint = c.getString(c.getColumnIndexOrThrow("end_point"));
                s.inchargeName = c.getString(c.getColumnIndexOrThrow("incharge_name"));
                s.inchargeContact = c.getString(c.getColumnIndexOrThrow("incharge_contact"));

                s.stops = db.getStopsByRequest(s.requestId);
                list.add(s);
            }
            c.close();
        }

        rvPendingApprovals.setLayoutManager(new LinearLayoutManager(this));
        rvPendingApprovals.setAdapter(
                new SubmissionAdapter(this, list, SubmissionAdapter.MODE_STAFF)
        );
    }

    // =====================================================
    // CLICK HANDLERS (FIXED)
    // =====================================================
    private void setupClicks() {

        View menu = findViewById(R.id.iv_menu);
        if (menu != null) {
            menu.setOnClickListener(v ->
                    drawerLayout.openDrawer(android.view.Gravity.START)
            );
        }

        if (navDashboard != null) {
            navDashboard.setOnClickListener(v ->
                    drawerLayout.closeDrawers()
            );
        }

        if (navPendingApprovals != null) {
            navPendingApprovals.setOnClickListener(v -> {
                startActivity(new Intent(this, PendingListActivity.class));
                drawerLayout.closeDrawers();
            });
        }

        if (navReports != null) {
            navReports.setOnClickListener(v -> {
                startActivity(new Intent(this, ReportsActivity.class));
                drawerLayout.closeDrawers();
            });
        }

        if (navSettings != null) {
            navSettings.setOnClickListener(v -> {
                startActivity(new Intent(this, SettingsActivity.class));
                drawerLayout.closeDrawers();
            });
        }

        if (navBusStudents != null) {
            navBusStudents.setOnClickListener(v -> {
                startActivity(new Intent(this, BusStudentsActivity.class));
                drawerLayout.closeDrawers();
            });
        }

        if (navApprovedStudents != null) {
            navApprovedStudents.setOnClickListener(v -> {
                startActivity(new Intent(this, ApprovedStudentsActivity.class));
                drawerLayout.closeDrawers();
            });
        }

        if (navStudentSearch != null) {
            navStudentSearch.setOnClickListener(v -> {
                startActivity(new Intent(this, StudentSearchActivity.class));
                drawerLayout.closeDrawers();
            });
        }

        if (navVerificationRequests != null) {
            navVerificationRequests.setOnClickListener(v -> {
                startActivity(new Intent(this, VerificationRequestsActivity.class));
                drawerLayout.closeDrawers();
            });
        }

        if (cardPending != null) {
            cardPending.setOnClickListener(v ->
                    startActivity(new Intent(this, PendingListActivity.class))
            );
        }

        if (tvViewAll != null) {
            tvViewAll.setOnClickListener(v ->
                    startActivity(new Intent(this, PendingListActivity.class))
            );
        }

        if (navLogout != null) {
            navLogout.setOnClickListener(v -> {
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            });
        }
    }
}
