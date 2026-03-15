package com.example.campusride;

import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

public abstract class BaseStudentActivity extends AppCompatActivity {

    protected DrawerLayout drawerLayout;

    protected ImageView btnMenu, btnNotifications, btnProfile, closeDrawer;
    protected TextView toolbarTitle, notificationBadge;
    protected TextView drawerNotificationBadge; // ✅ Badge in drawer menu

    protected LinearLayout navDashboard, navMyBusDetails, navAvailableRoutes,
            navPaymentHistory, navFeeStatus, navChangeRequest, navNotifications,
            navProfileSettings, navHelpSupport, navTemporaryBus,
            navLogout, navApprovalStatus, navAllStudents, navCreateNotification;

    protected String userId;

    private static final String PREFS_NAME = "campusride_prefs";
    private static final String KEY_PROFILE_URL = "profile_image_url";

    private ListenerRegistration notificationListener; // ✅ Firestore listener

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.base_student_activity);
        userId = getIntent().getStringExtra("USER_ID");
    }

    protected void inflateContent(int layoutId) {
        getLayoutInflater().inflate(layoutId,
                findViewById(R.id.contentFrame), true);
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

        // ✅ Bind drawer notification badge
        drawerNotificationBadge = findViewById(R.id.tvDrawerNotificationBadge);

        navDashboard = findViewById(R.id.navDashboard);
        navMyBusDetails = findViewById(R.id.navMyBusDetails);
        navAvailableRoutes = findViewById(R.id.navAvailableRoutes);
        navPaymentHistory = findViewById(R.id.navPaymentHistory);
        navFeeStatus = findViewById(R.id.navFeeStatus);
        navChangeRequest = findViewById(R.id.navChangeRequest);
        navApprovalStatus = findViewById(R.id.navApprovalStatus);
        navNotifications = findViewById(R.id.navNotifications);
        navProfileSettings = findViewById(R.id.navProfileSettings);
        navHelpSupport = findViewById(R.id.navHelpSupport);
        navTemporaryBus = findViewById(R.id.navTemporaryBus);
        navLogout = findViewById(R.id.navLogout);
        navAllStudents = findViewById(R.id.navAllStudents);
        navCreateNotification = findViewById(R.id.navCreateNotification);

        if (btnMenu != null)
            btnMenu.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        if (closeDrawer != null)
            closeDrawer.setOnClickListener(v -> drawerLayout.closeDrawer(GravityCompat.START));

        if (btnNotifications != null)
            btnNotifications.setOnClickListener(v -> openActivity(NotificationsActivity.class));

        if (btnProfile != null)
            btnProfile.setOnClickListener(v -> openActivity(ProfileSettingsActivity.class));

        setupNavigation();
        controlAvailableRoutesVisibility();
    }

    private void checkBusInChargeStatus() {
        if (userId == null)
            return;
        FirebaseFirestore.getInstance().collection("bus_incharges")
                .whereEqualTo("staff_id", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        if (navAllStudents != null)
                            navAllStudents.setVisibility(View.VISIBLE);
                        if (navCreateNotification != null)
                            navCreateNotification.setVisibility(View.VISIBLE);

                        // Show banner once per session if possible, or just on every resume if not
                        // annoying
                        // User requested a green banner upon successful assignment (and presumably upon
                        // role detection)
                        DocumentSnapshot doc = snapshot.getDocuments().get(0);
                        String busNum = doc.getString("bus_number");
                        showSuccessBanner("You are Assigned as In-Charge for Bus " + busNum);
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkBusInChargeStatus();
        applyCachedProfileImage();
        refreshProfileImageFromFirestore();
        startNotificationListener(); // ✅ Start listening for unread count
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // ✅ Clean up listener
        if (notificationListener != null) {
            notificationListener.remove();
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // ✅ NOTIFICATION BADGE LISTENER
    // ══════════════════════════════════════════════════════════════════
    private void startNotificationListener() {
        if (userId == null)
            return;

        // Remove old listener if exists
        if (notificationListener != null) {
            notificationListener.remove();
        }

        notificationListener = FirebaseFirestore.getInstance()
                .collection("notifications")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("is_read", false)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null)
                        return;

                    int unreadCount = snapshot != null ? snapshot.size() : 0;

                    // ✅ Update toolbar badge
                    setNotificationCount(unreadCount);

                    // ✅ Update drawer menu badge
                    if (drawerNotificationBadge != null) {
                        if (unreadCount > 0) {
                            drawerNotificationBadge.setText(String.valueOf(unreadCount));
                            drawerNotificationBadge.setVisibility(View.VISIBLE);
                        } else {
                            drawerNotificationBadge.setVisibility(View.GONE);
                        }
                    }
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // PROFILE IMAGE HANDLING
    // ══════════════════════════════════════════════════════════════════
    private void applyCachedProfileImage() {
        if (btnProfile == null || userId == null)
            return;

        String cachedUrl = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getString(KEY_PROFILE_URL + "_" + userId, null);

        if (cachedUrl != null && !cachedUrl.isEmpty()) {
            loadUrlIntoToolbar(cachedUrl);
        } else {
            btnProfile.setImageResource(R.drawable.ic_profile);
        }
    }

    private void refreshProfileImageFromFirestore() {
        if (userId == null || btnProfile == null)
            return;

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc == null || !doc.exists())
                        return;

                    String imageUrl = doc.getString("profile_image_url");

                    if (imageUrl != null && !imageUrl.isEmpty()) {
                        saveProfileUrlToCache(imageUrl);
                        loadUrlIntoToolbar(imageUrl);
                    } else {
                        clearProfileCache();
                        btnProfile.setImageResource(R.drawable.ic_profile);
                    }
                })
                .addOnFailureListener(e -> {
                    // Network failed — cached image already showing
                });
    }

    public void saveProfileUrlToCache(String imageUrl) {
        if (userId == null || imageUrl == null)
            return;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putString(KEY_PROFILE_URL + "_" + userId, imageUrl)
                .apply();
    }

    public void clearProfileCache() {
        if (userId == null)
            return;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .remove(KEY_PROFILE_URL + "_" + userId)
                .apply();
    }

    private void loadUrlIntoToolbar(String url) {
        if (btnProfile == null || url == null || url.isEmpty())
            return;
        Glide.with(this)
                .load(url)
                .circleCrop()
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .override(96, 96)
                .placeholder(R.drawable.ic_profile)
                .error(R.drawable.ic_profile)
                .into(btnProfile);
    }

    // ══════════════════════════════════════════════════════════════════
    // NAVIGATION & MENU
    // ══════════════════════════════════════════════════════════════════
    protected void controlAvailableRoutesVisibility() {
        if (userId == null)
            return;

        FirebaseFirestore.getInstance()
                .collection("bus_assignments")
                .whereEqualTo("student_id", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (navAvailableRoutes != null)
                        navAvailableRoutes.setVisibility(
                                snapshot.isEmpty() ? View.GONE : View.VISIBLE);
                })
                .addOnFailureListener(e -> {
                    if (navAvailableRoutes != null)
                        navAvailableRoutes.setVisibility(View.GONE);
                });
    }

    protected void highlightMenu(LinearLayout selected) {
        LinearLayout[] menus = {
                navDashboard, navMyBusDetails, navAvailableRoutes,
                navPaymentHistory, navFeeStatus, navChangeRequest, navApprovalStatus,
                navNotifications, navProfileSettings, navHelpSupport,
                navTemporaryBus
        };

        for (LinearLayout menu : menus) {
            if (menu == null || menu.getVisibility() != View.VISIBLE)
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

    private void setupNavigation() {
        if (navDashboard != null)
            navDashboard.setOnClickListener(v -> openActivity(StudentDashboardActivity.class));

        if (navAvailableRoutes != null)
            navAvailableRoutes.setOnClickListener(v -> {
                if (drawerLayout != null)
                    drawerLayout.closeDrawer(GravityCompat.START);
                Intent intent = new Intent(this, StudentDashboardActivity.class);
                intent.putExtra("USER_ID", userId);
                intent.putExtra("VIEW_ROUTES", true);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
            });

        if (navMyBusDetails != null)
            navMyBusDetails.setOnClickListener(v -> openActivity(MyBusDetailsActivity.class));
        if (navPaymentHistory != null)
            navPaymentHistory.setOnClickListener(v -> openActivity(PaymentHistoryActivity.class));
        if (navFeeStatus != null)
            navFeeStatus.setOnClickListener(v -> openActivity(FeeStatusActivity.class));
        if (navChangeRequest != null)
            navChangeRequest.setOnClickListener(v -> openActivity(ChangeRequestStatusActivity.class));
        if (navApprovalStatus != null)
            navApprovalStatus.setOnClickListener(v -> openActivity(ApprovalStatusActivity.class));
        if (navNotifications != null)
            navNotifications.setOnClickListener(v -> openActivity(NotificationsActivity.class));
        if (navProfileSettings != null)
            navProfileSettings.setOnClickListener(v -> openActivity(ProfileSettingsActivity.class));
        if (navHelpSupport != null)
            navHelpSupport.setOnClickListener(v -> openActivity(HelpSupportActivity.class));
        if (navTemporaryBus != null)
            navTemporaryBus.setOnClickListener(v -> openActivity(TemporaryBusSelectionActivity.class));
        if (navLogout != null)
            navLogout.setOnClickListener(v -> {
                clearProfileCache();
                startActivity(new Intent(this, LoginActivity.class));
                finishAffinity();
            });
    }

    private void openActivity(Class<?> cls) {
        if (drawerLayout != null)
            drawerLayout.closeDrawer(GravityCompat.START);
        if (!this.getClass().equals(cls))
            startActivity(new Intent(this, cls)
                    .putExtra("USER_ID", userId));
    }

    protected void setToolbarTitle(String title) {
        if (toolbarTitle != null)
            toolbarTitle.setText(title);
    }

    protected void setNotificationCount(int count) {
        if (notificationBadge != null) {
            if (count > 0) {
                notificationBadge.setText(String.valueOf(count));
                notificationBadge.setVisibility(TextView.VISIBLE);
            } else {
                notificationBadge.setVisibility(TextView.GONE);
            }
        }
    }

    protected void showSuccessBanner(String message) {
        View banner = getLayoutInflater().inflate(R.layout.layout_success_banner, null);
        TextView tv = banner.findViewById(R.id.tvMessage);
        tv.setText(message);

        android.widget.Toast toast = new android.widget.Toast(this);
        toast.setDuration(android.widget.Toast.LENGTH_SHORT);
        toast.setView(banner);
        toast.setGravity(Gravity.TOP | Gravity.FILL_HORIZONTAL, 0, 80);
        toast.show();
    }

    protected void loadToolbarProfileImage(Uri imageUri) {
        if (btnProfile == null || imageUri == null)
            return;
        Glide.with(this)
                .load(imageUri)
                .circleCrop()
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .override(96, 96)
                .placeholder(R.drawable.ic_profile)
                .error(R.drawable.ic_profile)
                .into(btnProfile);
    }

    protected void loadToolbarProfileImage(String imageUrl) {
        loadUrlIntoToolbar(imageUrl);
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