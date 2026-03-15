package com.example.campusride;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class StaffDashboardActivity extends AppCompatActivity {

        DrawerLayout drawerLayout;

        TextView tvTotalRequests, tvPending, tvApproved, tvDrivers, tvViewAll;
        TextView tvStaffName, tvStaffEmail;

        RecyclerView rvPendingApprovals;
        CardView cardPending;

        LinearLayout navDashboard, navPendingApprovals, navReports,
                        navSettings, navBusStudents, navApprovedStudents,
                        navStudentSearch, navVerificationRequests, navLogout;

        FirebaseFirestore db;

        @Override
        protected void onCreate(Bundle savedInstanceState) {
                super.onCreate(savedInstanceState);
                setContentView(R.layout.activity_staff_dashboard);

                db = FirebaseFirestore.getInstance();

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

                tvTotalRequests = findViewById(R.id.tv_total_requests);
                tvPending = findViewById(R.id.tv_pending);
                tvApproved = findViewById(R.id.tv_approved);
                tvDrivers = findViewById(R.id.tv_drivers);
                tvViewAll = findViewById(R.id.tv_view_all);

                tvStaffName = findViewById(R.id.tv_staff_name);
                tvStaffEmail = findViewById(R.id.tv_staff_email);

                rvPendingApprovals = findViewById(R.id.rv_pending_approvals);
                rvPendingApprovals.setLayoutManager(new LinearLayoutManager(this));

                cardPending = findViewById(R.id.card_pending);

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
        // STAFF PROFILE
        // =====================================================
        private void loadStaffProfile() {

                Intent i = getIntent();

                String name = i.getStringExtra("staff_name");
                String email = i.getStringExtra("staff_email");

                tvStaffName.setText(
                                name != null && !name.isEmpty() ? name : "Staff Member");

                tvStaffEmail.setText(
                                email != null && !email.isEmpty() ? email : "");
        }

        // =====================================================
        // LOAD DASHBOARD DATA (FIRESTORE)
        // =====================================================
        private void loadDashboard() {

                // TOTAL
                db.collection("routes").get()
                                .addOnSuccessListener(s -> tvTotalRequests.setText(String.valueOf(s.size())));

                // PENDING
                db.collection("routes")
                                .whereEqualTo("status", "PENDING")
                                .get()
                                .addOnSuccessListener(s -> tvPending.setText(String.valueOf(s.size())));

                // APPROVED
                db.collection("routes")
                                .whereEqualTo("status", "APPROVED")
                                .get()
                                .addOnSuccessListener(s -> tvApproved.setText(String.valueOf(s.size())));

                // DISTINCT INCHARGES
                db.collection("routes")
                                .whereEqualTo("status", "APPROVED")
                                .get()
                                .addOnSuccessListener(snapshot -> {

                                        Set<Long> set = new HashSet<>();
                                        for (var d : snapshot.getDocuments()) {
                                                Long id = d.getLong("driver_id");
                                                if (id == null)
                                                        id = d.getLong("incharge_id");
                                                if (id != null)
                                                        set.add(id);
                                        }
                                        tvDrivers.setText(String.valueOf(set.size()));
                                });

                // PENDING LIST
                loadPendingRoutes();
        }

        // =====================================================
        // LOAD PENDING ROUTES + STOPS
        // =====================================================
        private void loadPendingRoutes() {
                if (rvPendingApprovals == null)
                        return;

                db.collection("routes")
                                .whereEqualTo("status", "PENDING")
                                .get()
                                .addOnSuccessListener(snapshot -> {
                                        List<Submission> list = new ArrayList<>();
                                        if (snapshot.isEmpty()) {
                                                rvPendingApprovals.setAdapter(new SubmissionAdapter(this, list,
                                                                SubmissionAdapter.MODE_STAFF));
                                                return;
                                        }

                                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                                                Submission s = new Submission();
                                                s.requestId = doc.getId();
                                                s.routeName = doc.getString("route_name");
                                                s.busNumber = doc.getString("bus_number");
                                                s.sector = doc.getString("sector");
                                                s.startPoint = doc.getString("start_point");
                                                s.endPoint = doc.getString("end_point");

                                                String driverName = doc.getString("driver_name");
                                                if (driverName == null)
                                                        driverName = doc.getString("incharge_name");
                                                s.driverName = driverName;

                                                String driverContact = doc.getString("driver_contact");
                                                if (driverContact == null)
                                                        driverContact = doc.getString("incharge_contact");
                                                s.driverContact = driverContact;

                                                s.stops = new ArrayList<>();
                                                list.add(s);

                                                // Load stops subcollection for this route
                                                db.collection("routes").document(doc.getId()).collection("stops")
                                                                .get()
                                                                .addOnSuccessListener(stopSnap -> {
                                                                        for (DocumentSnapshot st : stopSnap
                                                                                        .getDocuments()) {
                                                                                String name = st.getString("stop_name");
                                                                                if (name == null)
                                                                                        continue;

                                                                                Object feeObj = st.get("semester_fee");
                                                                                if (feeObj == null)
                                                                                        feeObj = st.get("fee");
                                                                                String feeStr = (feeObj != null)
                                                                                                ? "₹" + feeObj
                                                                                                : "-";

                                                                                s.stops.add(name + " | " + st.getString(
                                                                                                "morning_time") + " - "
                                                                                                + st.getString("evening_time")
                                                                                                + " | " + feeStr);
                                                                        }
                                                                        // Refresh the whole list once stops for ANY
                                                                        // route return
                                                                        if (rvPendingApprovals.getAdapter() == null) {
                                                                                rvPendingApprovals.setAdapter(
                                                                                                new SubmissionAdapter(
                                                                                                                this,
                                                                                                                list,
                                                                                                                SubmissionAdapter.MODE_STAFF));
                                                                        } else {
                                                                                rvPendingApprovals.getAdapter()
                                                                                                .notifyDataSetChanged();
                                                                        }
                                                                });
                                        }
                                })
                                .addOnFailureListener(e -> {
                                        Toast.makeText(this, "Failed to load routes: " + e.getMessage(),
                                                        Toast.LENGTH_SHORT).show();
                                });
        }

        // =====================================================
        // NAVIGATION
        // =====================================================
        private void setupClicks() {

                View menu = findViewById(R.id.iv_menu);
                if (menu != null)
                        menu.setOnClickListener(v -> drawerLayout.openDrawer(android.view.Gravity.START));

                navPendingApprovals.setOnClickListener(v -> startActivity(new Intent(this, PendingListActivity.class)));

                navReports.setOnClickListener(v -> startActivity(new Intent(this, ReportsActivity.class)));

                navSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));

                navBusStudents.setOnClickListener(v -> startActivity(new Intent(this, BusStudentsActivity.class)));

                navApprovedStudents.setOnClickListener(
                                v -> startActivity(new Intent(this, ApprovedStudentsActivity.class)));

                navVerificationRequests.setOnClickListener(
                                v -> startActivity(new Intent(this, VerificationRequestsActivity.class)));

                cardPending.setOnClickListener(v -> startActivity(new Intent(this, PendingListActivity.class)));

                tvViewAll.setOnClickListener(v -> startActivity(new Intent(this, PendingListActivity.class)));

                navLogout.setOnClickListener(v -> {
                        startActivity(new Intent(this, LoginActivity.class));
                        finish();
                });
        }
}
