package com.example.campusride;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;

import java.util.ArrayList;
import java.util.List;

public class BusInChargeDashboardActivity extends AppCompatActivity {

    // Drawer & Navigation
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private MaterialToolbar topAppBar;
    private BottomNavigationView bottomNav;

    // Dashboard views
    private TextView tvBusCount, tvRouteCount, tvApprovedCount, tvPendingCount;
    private RecyclerView rvRecentSubmissions;

    private DatabaseHelper db;

    // TEMP — replace with logged-in user ID later
    private final int inchargeId = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bus_incharge_dashboard);

        db = new DatabaseHelper(this);

        bindViews();
        setupToolbarAndDrawer();
        setupDrawerMenu();
        setupBottomNav();
        loadDashboard();
    }

    // =====================================================
    // 🔥 REQUIRED: Refresh dashboard when returning
    // =====================================================
    @Override
    protected void onResume() {
        super.onResume();
        loadDashboard();
    }

    // =====================================================
    // View Binding
    // =====================================================
    private void bindViews() {

        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
        topAppBar = findViewById(R.id.topAppBar);
        bottomNav = findViewById(R.id.bottomNav);

        tvBusCount = findViewById(R.id.tvBusCount);
        tvRouteCount = findViewById(R.id.tvRouteCount);
        tvApprovedCount = findViewById(R.id.tvApprovedCount);
        tvPendingCount = findViewById(R.id.tvPendingCount);

        rvRecentSubmissions = findViewById(R.id.rvRecentSubmissions);
    }

    // =====================================================
    // Toolbar + Drawer
    // =====================================================
    private void setupToolbarAndDrawer() {

        setSupportActionBar(topAppBar);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this,
                drawerLayout,
                topAppBar,
                R.string.app_name,
                R.string.app_name
        );

        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();
    }

    // =====================================================
    // Drawer Menu
    // =====================================================
    private void setupDrawerMenu() {

        navigationView.setNavigationItemSelectedListener(item -> {

            int id = item.getItemId();

            if (id == R.id.drawer_profile) {
                Toast.makeText(this, "Profile clicked", Toast.LENGTH_SHORT).show();

            } else if (id == R.id.drawer_notifications) {
                Toast.makeText(this, "Notifications clicked", Toast.LENGTH_SHORT).show();

            } else if (id == R.id.drawer_settings) {
                Toast.makeText(this, "Settings clicked", Toast.LENGTH_SHORT).show();

            } else if (id == R.id.drawer_logout) {
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            }

            drawerLayout.closeDrawers();
            return true;
        });
    }

    // =====================================================
    // Bottom Navigation
    // =====================================================
    private void setupBottomNav() {
        bottomNav.setOnItemSelectedListener(this::handleBottomNav);
    }

    private boolean handleBottomNav(@NonNull MenuItem item) {

        int id = item.getItemId();

        if (id == R.id.nav_home) {
            return true;

        } else if (id == R.id.nav_add) {
            startActivity(new Intent(this, AddBusAndRouteActivity.class));
            return true;

        } else if (id == R.id.nav_status) {
            Toast.makeText(this, "Submissions clicked", Toast.LENGTH_SHORT).show();
            return true;
        }

        return false;
    }

    // =====================================================
    // Load Dashboard Data
    // =====================================================
    private void loadDashboard() {

        // Approved buses
        tvBusCount.setText(String.valueOf(db.getBusCount(inchargeId)));

        // Approved routes
        int approvedRoutes = db.getRouteCountByIncharge(inchargeId);
        tvRouteCount.setText(String.valueOf(approvedRoutes));
        tvApprovedCount.setText(String.valueOf(approvedRoutes));

        // Pending requests
        tvPendingCount.setText(
                String.valueOf(db.getPendingCountByIncharge(inchargeId))
        );

        // Recent submissions (VIEW ONLY)
        rvRecentSubmissions.setLayoutManager(new LinearLayoutManager(this));

        List<Submission> list = new ArrayList<>();
        Cursor c = db.getRecentSubmissionsByIncharge(inchargeId);

        while (c.moveToNext()) {
            Submission s = new Submission();
            s.routeName = c.getString(c.getColumnIndexOrThrow("route_name"));
            s.busNumber = c.getString(c.getColumnIndexOrThrow("bus_number"));
            s.status = c.getString(c.getColumnIndexOrThrow("status"));
            list.add(s);
        }
        c.close();

        // 🔥 CRITICAL FIX: MODE_INCHARGE
        rvRecentSubmissions.setAdapter(
                new BusInChargeSubmissionAdapter(list)
        );

    }
}
