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

public class AdminDashboardActivity extends AppCompatActivity {

    DrawerLayout drawerLayout;

    TextView tvTotalRequests, tvPending, tvApproved, tvInCharges, tvViewAll;
    RecyclerView rvPendingApprovals;

    LinearLayout navPendingApprovals, navLogout;
    CardView cardPending;

    DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        db = new DatabaseHelper(this);

        bindViews();
        loadDashboard();
        setupClicks();
    }

    private void bindViews() {

        drawerLayout = findViewById(R.id.drawer_layout);

        tvTotalRequests = findViewById(R.id.tv_total_requests);
        tvPending = findViewById(R.id.tv_pending);
        tvApproved = findViewById(R.id.tv_approved);
        tvInCharges = findViewById(R.id.tv_in_charges);
        tvViewAll = findViewById(R.id.tv_view_all);

        rvPendingApprovals = findViewById(R.id.rv_pending_approvals);
        navPendingApprovals = findViewById(R.id.nav_pending_approvals);
        navLogout = findViewById(R.id.nav_logout);

        cardPending = findViewById(R.id.card_pending);
    }

    private void loadDashboard() {

        tvTotalRequests.setText(String.valueOf(db.getTotalRequestsCount()));
        tvPending.setText(String.valueOf(db.getPendingCount()));
        tvApproved.setText(String.valueOf(db.getApprovedCount()));
        tvInCharges.setText(String.valueOf(db.getDistinctInchargeCount()));

        List<RouteRequest> list = new ArrayList<>();
        Cursor c = db.getPendingRequests();

        while (c.moveToNext()) {
            RouteRequest r = new RouteRequest();
            r.requestId = c.getInt(c.getColumnIndexOrThrow("request_id"));
            r.routeName = c.getString(c.getColumnIndexOrThrow("route_name"));
            r.busNumber = c.getString(c.getColumnIndexOrThrow("bus_number"));
            r.inchargeName = c.getString(c.getColumnIndexOrThrow("incharge_name"));
            list.add(r);
        }
        c.close();

        rvPendingApprovals.setLayoutManager(new LinearLayoutManager(this));
        rvPendingApprovals.setAdapter(new AdminRequestAdapter(this, list));
    }

    private void setupClicks() {

        View menu = findViewById(R.id.iv_menu);
        menu.setOnClickListener(v -> drawerLayout.open());

        navPendingApprovals.setOnClickListener(v ->
                startActivity(new Intent(this, PendingListActivity.class))
        );

        cardPending.setOnClickListener(v ->
                startActivity(new Intent(this, PendingListActivity.class))
        );

        tvViewAll.setOnClickListener(v ->
                startActivity(new Intent(this, PendingListActivity.class))
        );

        navLogout.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }
    // ================= ADMIN → PENDING ROUTE REQUESTS =================



}
