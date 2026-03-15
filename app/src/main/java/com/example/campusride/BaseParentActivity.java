package com.example.campusride;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public abstract class BaseParentActivity extends AppCompatActivity {

    protected DrawerLayout drawerLayout;
    protected ImageView btnMenu, btnNotifications, btnProfile, closeDrawer;
    protected TextView toolbarTitle, notificationBadge, drawerNotificationBadge;

    protected LinearLayout navDashboard, navStudentDetails, navBusDetails,
            navPaymentHistory, navNotifications, navLogout;

    protected String userId;    // Parent ID
    protected String studentId; // Linked Student ID

    private ListenerRegistration notificationListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.base_parent_activity);
        userId = getIntent().getStringExtra("USER_ID");
        studentId = getIntent().getStringExtra("STUDENT_ID");
    }

    protected void inflateContent(int layoutId) {
        getLayoutInflater().inflate(layoutId, findViewById(R.id.contentFrame), true);
        setupBase();
    }

    private void setupBase() {
        drawerLayout = findViewById(R.id.drawerLayout);
        btnMenu = findViewById(R.id.btnMenu);
        btnNotifications = findViewById(R.id.btnNotifications);
        btnProfile = findViewById(R.id.btnProfile);
        toolbarTitle = findViewById(R.id.tvToolbarTitle);
        notificationBadge = findViewById(R.id.tvNotificationBadge);
        closeDrawer = findViewById(R.id.closeDrawer);
        drawerNotificationBadge = findViewById(R.id.tvDrawerNotificationBadge);

        navDashboard = findViewById(R.id.navDashboard);
        navStudentDetails = findViewById(R.id.navStudentDetails);
        navBusDetails = findViewById(R.id.navBusDetails);
        navPaymentHistory = findViewById(R.id.navPaymentHistory);
        navNotifications = findViewById(R.id.navNotifications);
        navLogout = findViewById(R.id.navLogout);

        if (btnMenu != null)
            btnMenu.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        if (closeDrawer != null)
            closeDrawer.setOnClickListener(v -> drawerLayout.closeDrawer(GravityCompat.START));

        setupNavigation();
        startNotificationListener();
    }

    private void startNotificationListener() {
        if (studentId == null || studentId.isEmpty()) return;

        if (notificationListener != null)
            notificationListener.remove();

        notificationListener = FirebaseFirestore.getInstance()
                .collection("notifications")
                .whereEqualTo("user_id", studentId)
                .whereEqualTo("is_read", false)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) return;
                    int unreadCount = snapshot != null ? snapshot.size() : 0;
                    updateNotificationUI(unreadCount);
                });
    }

    private void updateNotificationUI(int count) {
        if (notificationBadge != null) {
            notificationBadge.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
            notificationBadge.setText(String.valueOf(count));
        }
        if (drawerNotificationBadge != null) {
            drawerNotificationBadge.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
            drawerNotificationBadge.setText(String.valueOf(count));
        }
    }

    private void setupNavigation() {
        if (navDashboard != null)
            navDashboard.setOnClickListener(v -> openActivity(ParentDashboardActivity.class));
        if (navStudentDetails != null)
            navStudentDetails.setOnClickListener(v -> openActivity(ParentStudentDetailsActivity.class));
        if (navBusDetails != null)
            navBusDetails.setOnClickListener(v -> openActivity(ParentBusDetailsActivity.class));
        if (navPaymentHistory != null)
            navPaymentHistory.setOnClickListener(v -> openActivity(ParentPaymentHistoryActivity.class));
        if (navNotifications != null)
            navNotifications.setOnClickListener(v -> openActivity(ParentNotificationsActivity.class));
        if (navLogout != null)
            navLogout.setOnClickListener(v -> {
                startActivity(new Intent(this, LoginActivity.class));
                finishAffinity();
            });
    }

    protected void openActivity(Class<?> cls) {
        if (drawerLayout != null)
            drawerLayout.closeDrawer(GravityCompat.START);
        if (this.getClass().equals(cls)) return;

        Intent intent = new Intent(this, cls);
        intent.putExtra("USER_ID", userId);
        intent.putExtra("STUDENT_ID", studentId);
        startActivity(intent);
    }

    protected void highlightMenu(LinearLayout selected) {
        LinearLayout[] menus = {navDashboard, navStudentDetails, navBusDetails,
                navPaymentHistory, navNotifications};
        for (LinearLayout m : menus) {
            if (m == null) continue;
            m.setBackgroundResource(R.drawable.nav_item_background);
        }
        if (selected != null)
            selected.setBackgroundResource(R.drawable.nav_item_selected_bg);
    }

    protected void setToolbarTitle(String title) {
        if (toolbarTitle != null)
            toolbarTitle.setText(title);
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START))
            drawerLayout.closeDrawer(GravityCompat.START);
        else
            super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (notificationListener != null)
            notificationListener.remove();
    }
}