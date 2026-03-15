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

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.firestore.FirebaseFirestore;

public abstract class BaseAdminActivity extends AppCompatActivity {

    protected DrawerLayout drawerLayout;
    protected ImageView btnMenu, btnAdminProfile, btnAdminNotifications, btnCloseDrawer;
    protected TextView tvNotificationBadge;

    protected TextView tvNavPendingBadge;
    protected TextView tvNavPendingBadgeDrawer;

    protected LinearLayout navHome, navAddBusRoute, navManageBuses;
    protected LinearLayout navBusDrivers, navBusStudents, navBusStaff, navAssignInCharge;
    protected LinearLayout navPendingRequests, navAllRequests, navChangeRequests;
    protected LinearLayout navStudentSearch;
    protected LinearLayout navTemporaryService, navFeeStatus, navPaymentHistory;
    protected LinearLayout navCancellationHistory;
    protected LinearLayout navReports, navSettings, navLogout, navNotifications, navParentControl, navBusTracking;

    protected String adminId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.base_admin_activity);
        adminId = getIntent().getStringExtra("ADMIN_ID");
    }

    protected void inflateContent(int layoutId) {
        getLayoutInflater().inflate(layoutId,
                findViewById(R.id.adminContentFrame), true);
        setupBase();
    }

    private void setupBase() {
        drawerLayout = findViewById(R.id.drawerLayout);
        btnMenu = findViewById(R.id.btnMenu);
        btnAdminProfile = findViewById(R.id.btnAdminProfile);
        btnAdminNotifications = findViewById(R.id.btnAdminNotifications);
        btnCloseDrawer = findViewById(R.id.btnCloseDrawer);
        tvNotificationBadge = findViewById(R.id.tvNotificationBadge);

        tvNavPendingBadge = findViewById(R.id.tvNavPendingBadge);
        tvNavPendingBadgeDrawer = findViewById(R.id.tvNavPendingBadgeDrawer);

        navHome = findViewById(R.id.nav_home);
        navAddBusRoute = findViewById(R.id.nav_add_bus_route);
        navManageBuses = findViewById(R.id.nav_manage_buses);
        navBusDrivers = findViewById(R.id.nav_bus_drivers);
        navBusStudents = findViewById(R.id.nav_bus_students);
        navBusStaff = findViewById(R.id.nav_bus_staff);
        navPendingRequests = findViewById(R.id.nav_pending_requests);
        navAllRequests = findViewById(R.id.nav_all_requests);
        navChangeRequests = findViewById(R.id.nav_change_requests);
        navStudentSearch = findViewById(R.id.nav_student_search);
        navTemporaryService = findViewById(R.id.nav_temporary_service);
        navFeeStatus = findViewById(R.id.nav_fee_status);
        navPaymentHistory = findViewById(R.id.nav_payment_history);
        navCancellationHistory = findViewById(R.id.nav_cancellation_history);
        navReports = findViewById(R.id.nav_reports);
        navSettings = findViewById(R.id.nav_settings);
        navAssignInCharge = findViewById(R.id.nav_assign_in_charge);
        navLogout = findViewById(R.id.nav_logout);
        navNotifications = findViewById(R.id.nav_notifications);
        navParentControl = findViewById(R.id.nav_parent_control);
        navBusTracking = findViewById(R.id.nav_bus_tracking);

        if (btnMenu != null)
            btnMenu.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        if (btnCloseDrawer != null)
            btnCloseDrawer.setOnClickListener(v -> drawerLayout.closeDrawer(GravityCompat.START));

        if (btnAdminNotifications != null)
            btnAdminNotifications.setOnClickListener(v -> openActivity(AdminNotificationsActivity.class));

        if (btnAdminProfile != null)
            btnAdminProfile.setOnClickListener(v -> openActivity(AdminProfileActivity.class));

        setupNavigation();
    }

    private void setupNavigation() {
        if (navHome != null)
            navHome.setOnClickListener(v -> openActivity(AdminDashboardActivity.class));
        if (navAddBusRoute != null)
            navAddBusRoute.setOnClickListener(v -> openActivity(AddBusAndRouteActivity.class));
        if (navManageBuses != null)
            navManageBuses.setOnClickListener(v -> openActivity(ManageBusesActivity.class));
        if (navBusDrivers != null)
            navBusDrivers.setOnClickListener(v -> openActivity(ManageDriversActivity.class));
        if (navBusStudents != null)
            navBusStudents.setOnClickListener(v -> openActivity(BusStudentsActivity.class));
        if (navBusStaff != null)
            navBusStaff.setOnClickListener(v -> openActivity(BusStaffActivity.class));
        if (navAssignInCharge != null)
            navAssignInCharge.setOnClickListener(v -> {
                Bundle b = new Bundle();
                b.putString("mode", "ASSIGN");
                openActivity(AdminAssignInChargeActivity.class, b);
            });
        if (navPendingRequests != null)
            navPendingRequests.setOnClickListener(v -> openActivity(PendingListActivity.class));
        if (navAllRequests != null)
            navAllRequests.setOnClickListener(v -> openActivity(AllRequestsActivity.class));
        if (navChangeRequests != null)
            navChangeRequests.setOnClickListener(v -> openActivity(ChangeRequestsActivity.class)); // ✅ FIXED — was
                                                                                                   // ChangeRequestStatusActivity

        if (navTemporaryService != null)
            navTemporaryService.setOnClickListener(v -> openActivity(TemporaryServiceActivity.class));
        if (navFeeStatus != null)
            navFeeStatus.setOnClickListener(v -> openActivity(FeeStatusActivity.class));
        if (navPaymentHistory != null)
            navPaymentHistory.setOnClickListener(v -> openActivity(AdminPaymentHistoryActivity.class));
        if (navCancellationHistory != null)
            navCancellationHistory.setOnClickListener(v -> openActivity(CancellationHistoryActivity.class));
        if (navReports != null)
            navReports.setOnClickListener(v -> openActivity(ReportsActivity.class));
        if (navSettings != null)
            navSettings.setOnClickListener(v -> openActivity(SettingsActivity.class));
        if (navNotifications != null)
            navNotifications.setOnClickListener(v -> openActivity(AdminNotificationsActivity.class));
        if (navParentControl != null)
            navParentControl.setOnClickListener(v -> openActivity(AdminParentControlActivity.class));
        if (navBusTracking != null)
            navBusTracking.setOnClickListener(v -> openActivity(AdminBusTrackingActivity.class));

        if (navLogout != null)
            navLogout.setOnClickListener(v -> {
                Intent intent = new Intent(this, LoginActivity.class);
                intent.setFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK |
                                Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finishAffinity();
            });
    }

    // ══════════════════════════════════════════════════════════════════
    // LOAD ALL PENDING COUNTS
    // ══════════════════════════════════════════════════════════════════
    protected void loadPendingBadges() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        final int[] counts = { 0, 0, 0, 0 };
        final int[] done = { 0 };

        Runnable onAllDone = () -> {
            done[0]++;
            if (done[0] == 4) {
                int total = counts[0] + counts[1] + counts[2] + counts[3];
                runOnUiThread(() -> {
                    setNavPendingBadge(total);
                    setNavPendingBadgeDrawer(total);
                });
            }
        };

        db.collection("bus_requests")
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(s -> {
                    counts[0] = s.size();
                    onAllDone.run();
                })
                .addOnFailureListener(e -> onAllDone.run());

        db.collection("temporary_bus_requests")
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(s -> {
                    counts[1] = s.size();
                    onAllDone.run();
                })
                .addOnFailureListener(e -> onAllDone.run());

        db.collection("cancel_requests")
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(s -> {
                    counts[2] = s.size();
                    onAllDone.run();
                })
                .addOnFailureListener(e -> onAllDone.run());

        db.collection("temp_bus_cancel_requests")
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(s -> {
                    counts[3] = s.size();
                    onAllDone.run();
                })
                .addOnFailureListener(e -> onAllDone.run());
    }

    // ══════════════════════════════════════════════════════════════════
    // BADGE HELPERS
    // ══════════════════════════════════════════════════════════════════
    protected void setNotificationBadge(int count) {
        if (tvNotificationBadge == null)
            return;
        if (count > 0) {
            tvNotificationBadge.setText(count > 99 ? "99+" : String.valueOf(count));
            tvNotificationBadge.setVisibility(View.VISIBLE);
        } else {
            tvNotificationBadge.setVisibility(View.GONE);
        }
    }

    protected void setNavPendingBadge(int count) {
        if (tvNavPendingBadge == null)
            return;
        tvNavPendingBadge.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
    }

    protected void setNavPendingBadgeDrawer(int count) {
        if (tvNavPendingBadgeDrawer == null)
            return;
        if (count > 0) {
            tvNavPendingBadgeDrawer.setText(count > 99 ? "99+" : String.valueOf(count));
            tvNavPendingBadgeDrawer.setVisibility(View.VISIBLE);
        } else {
            tvNavPendingBadgeDrawer.setVisibility(View.GONE);
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // HIGHLIGHT MENU
    // ══════════════════════════════════════════════════════════════════
    protected void highlightMenu(LinearLayout selected) {
        LinearLayout[] menus = {
                navHome, navAddBusRoute, navManageBuses,
                navBusDrivers, navBusStudents, navBusStaff, navAssignInCharge,
                navPendingRequests, navAllRequests, navChangeRequests,
                navStudentSearch, navTemporaryService,
                navFeeStatus, navPaymentHistory,
                navCancellationHistory,
                navReports, navSettings, navNotifications, navParentControl, navBusTracking
        };

        for (LinearLayout menu : menus) {
            if (menu == null)
                continue;
            menu.setBackgroundResource(R.drawable.nav_item_background);
            for (int i = 0; i < menu.getChildCount(); i++) {
                View child = menu.getChildAt(i);
                if (child instanceof ImageView)
                    ((ImageView) child).setColorFilter(
                            getResources().getColor(R.color.iconDefault));
                else if (child instanceof TextView)
                    ((TextView) child).setTextColor(
                            getResources().getColor(R.color.textPrimary));
            }
        }

        if (selected != null) {
            selected.setBackgroundResource(R.drawable.nav_item_selected_bg);
            for (int i = 0; i < selected.getChildCount(); i++) {
                View child = selected.getChildAt(i);
                if (child instanceof ImageView)
                    ((ImageView) child).setColorFilter(
                            getResources().getColor(android.R.color.white));
                else if (child instanceof TextView)
                    ((TextView) child).setTextColor(
                            getResources().getColor(android.R.color.white));
            }
        }
    }

    protected void setToolbarTitle(String title) {
        TextView tv = findViewById(R.id.tvToolbarTitle);
        if (tv != null)
            tv.setText(title);
    }

    protected void showTopSuccessBar(String title, String message) {
        final View root = findViewById(android.R.id.content);
        if (!(root instanceof android.view.ViewGroup))
            return;

        final android.view.ViewGroup viewGroup = (android.view.ViewGroup) root;
        final View bar = getLayoutInflater().inflate(R.layout.top_success_bar, viewGroup, false);
        if (bar == null)
            return;

        TextView tvTitle = bar.findViewById(R.id.tvTitle);
        TextView tvMessage = bar.findViewById(R.id.tvMessage);
        View btnClose = bar.findViewById(R.id.btnClose);

        if (tvTitle != null)
            tvTitle.setText(title);
        if (tvMessage != null)
            tvMessage.setText(message);
        if (btnClose != null)
            btnClose.setOnClickListener(v -> viewGroup.removeView(bar));

        viewGroup.addView(bar);
        bar.setTranslationY(-400f);
        bar.animate().translationY(0).setDuration(400)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();

        bar.postDelayed(() -> {
            if (bar.getParent() != null) {
                bar.animate().translationY(-400f).setDuration(400)
                        .withEndAction(() -> viewGroup.removeView(bar))
                        .start();
            }
        }, 3000);
    }

    protected void openActivity(Class<?> cls) {
        openActivity(cls, null);
    }

    protected void openActivity(Class<?> cls, Bundle extras) {
        if (drawerLayout != null)
            drawerLayout.closeDrawer(GravityCompat.START);
        if (!this.getClass().equals(cls)) {
            Intent intent = new Intent(this, cls);
            intent.putExtra("ADMIN_ID", adminId);
            if (extras != null)
                intent.putExtras(extras);
            startActivity(intent);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAdminProfileImage();
        loadPendingBadges();
    }

    private void loadAdminProfileImage() {
        if (adminId == null || btnAdminProfile == null)
            return;
        FirebaseFirestore.getInstance()
                .collection("users")
                .document(adminId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc == null || !doc.exists())
                        return;
                    String url = doc.getString("profile_image_url");
                    if (url != null && !url.isEmpty()) {
                        Glide.with(this).load(url)
                                .circleCrop()
                                .skipMemoryCache(true)
                                .diskCacheStrategy(DiskCacheStrategy.NONE)
                                .override(96, 96)
                                .placeholder(R.drawable.ic_profile)
                                .error(R.drawable.ic_profile)
                                .into(btnAdminProfile);
                    }
                });
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout != null &&
                drawerLayout.isDrawerOpen(GravityCompat.START))
            drawerLayout.closeDrawer(GravityCompat.START);
        else
            super.onBackPressed();
    }
}