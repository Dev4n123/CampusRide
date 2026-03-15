package com.example.campusride;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public class BusShareLocationActivity extends AppCompatActivity {

    private static final int REQ_LOCATION = 101;
    private static final int REQ_NOTIF = 102;

    private TextView tvBusNumber, tvRouteName, tvCurrentStatus,
            tvLastUpdated, tvCoords;
    private LinearLayout btnStartSharing, btnStopSharing;
    private CardView cardStatusInfo;
    private View dotLive;

    private FirebaseFirestore db;
    private ListenerRegistration locationListener;

    private String busNumber;
    private String routeName;
    private boolean isSharing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bus_share_location);

        busNumber = getIntent().getStringExtra("BUS_NUMBER");
        routeName = getIntent().getStringExtra("ROUTE_NAME");

        if (busNumber == null || busNumber.isEmpty()) {
            Toast.makeText(this, "Bus not found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        bindViews();
        populateInfo();
        listenToLocationStatus(); // ✅ Real-time status from Firestore
    }

    private void bindViews() {
        tvBusNumber = findViewById(R.id.tvBusNum);
        tvRouteName = findViewById(R.id.tvRouteNameShare);
        tvCurrentStatus = findViewById(R.id.tvShareStatus);
        tvLastUpdated = findViewById(R.id.tvShareLastUpdated);
        tvCoords = findViewById(R.id.tvShareCoords);
        btnStartSharing = findViewById(R.id.btnStartSharing);
        btnStopSharing = findViewById(R.id.btnStopSharing);
        cardStatusInfo = findViewById(R.id.cardShareStatusInfo);
        dotLive = findViewById(R.id.dotLiveShare);

        btnStartSharing.setOnClickListener(v -> checkPermissionsAndStart());
        btnStopSharing.setOnClickListener(v -> stopSharing());

        View btnBack = findViewById(R.id.btnBackShare);
        if (btnBack != null)
            btnBack.setOnClickListener(v -> finish());
    }

    private void populateInfo() {
        if (tvBusNumber != null)
            tvBusNumber.setText("Bus " + busNumber);
        if (tvRouteName != null)
            tvRouteName.setText(routeName != null ? routeName : "");
    }

    // ══════════════════════════════════════════════════════════════════
    // PERMISSIONS
    // ══════════════════════════════════════════════════════════════════

    private void checkPermissionsAndStart() {
        // ✅ Check location permission
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[] {
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    }, REQ_LOCATION);
            return;
        }

        // ✅ Check notification permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this,
                        Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[] { Manifest.permission.POST_NOTIFICATIONS },
                    REQ_NOTIF);
            return;
        }

        startSharingService();
    }

    // ══════════════════════════════════════════════════════════════════
    // START / STOP
    // ══════════════════════════════════════════════════════════════════

    private void startSharingService() {
        isSharing = true;
        Intent intent = new Intent(this, BusLocationService.class);
        intent.setAction(BusLocationService.ACTION_START);
        intent.putExtra(BusLocationService.EXTRA_BUS_NUMBER, busNumber);
        intent.putExtra(BusLocationService.EXTRA_ROUTE_NAME, routeName);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            startForegroundService(intent);
        else
            startService(intent);

        updateButtons(true);
        Toast.makeText(this,
                "📍 Location sharing started for Bus " + busNumber,
                Toast.LENGTH_SHORT).show();
    }

    private void stopSharing() {
        isSharing = false;
        Intent intent = new Intent(this, BusLocationService.class);
        intent.setAction(BusLocationService.ACTION_STOP);
        intent.putExtra(BusLocationService.EXTRA_BUS_NUMBER, busNumber);
        startService(intent); // ✅ Call startService so onStartCommand runs the stop logic
        updateButtons(false);
        Toast.makeText(this, "Location sharing stopped.",
                Toast.LENGTH_SHORT).show();
    }

    private void updateButtons(boolean sharing) {
        if (btnStartSharing != null)
            btnStartSharing.setVisibility(sharing ? View.GONE : View.VISIBLE);
        if (btnStopSharing != null)
            btnStopSharing.setVisibility(sharing ? View.VISIBLE : View.GONE);
    }

    // ══════════════════════════════════════════════════════════════════
    // ✅ REAL-TIME LISTENER — shows live coords on incharge screen too
    // ══════════════════════════════════════════════════════════════════

    private void listenToLocationStatus() {
        locationListener = db.collection("bus_locations")
                .document(busNumber)
                .addSnapshotListener((doc, err) -> {
                    if (err != null || doc == null || !doc.exists()) {
                        if (tvCurrentStatus != null) {
                            tvCurrentStatus.setText("● Not Started");
                            tvCurrentStatus.setTextColor(
                                    Color.parseColor("#999999"));
                        }
                        if (dotLive != null)
                            dotLive.setVisibility(View.GONE);
                        return;
                    }

                    String status = doc.getString("status");
                    Double lat = doc.getDouble("lat");
                    Double lng = doc.getDouble("lng");

                    if ("ACTIVE".equalsIgnoreCase(status)) {
                        if (tvCurrentStatus != null) {
                            tvCurrentStatus.setText("● Sharing Live");
                            tvCurrentStatus.setTextColor(
                                    Color.parseColor("#2E7D32"));
                        }
                        if (cardStatusInfo != null)
                            cardStatusInfo.setCardBackgroundColor(
                                    Color.parseColor("#E8F5E9"));
                        if (dotLive != null)
                            dotLive.setVisibility(View.VISIBLE);
                        updateButtons(true);
                        isSharing = true;
                    } else {
                        if (tvCurrentStatus != null) {
                            tvCurrentStatus.setText("● Stopped");
                            tvCurrentStatus.setTextColor(
                                    Color.parseColor("#D32F2F"));
                        }
                        if (cardStatusInfo != null)
                            cardStatusInfo.setCardBackgroundColor(
                                    Color.parseColor("#FFEBEE"));
                        if (dotLive != null)
                            dotLive.setVisibility(View.GONE);
                        updateButtons(false);
                        isSharing = false;
                    }

                    // ✅ Show live coordinates on incharge screen
                    if (lat != null && lng != null && tvCoords != null)
                        tvCoords.setText(String.format(
                                java.util.Locale.getDefault(),
                                "%.5f,  %.5f", lat, lng));

                    com.google.firebase.Timestamp ts = doc.getTimestamp("timestamp");
                    if (ts != null && tvLastUpdated != null) {
                        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(
                                "hh:mm:ss a",
                                java.util.Locale.getDefault());
                        tvLastUpdated.setText("Last: " + sdf.format(ts.toDate()));
                    }
                });
    }

    // ══════════════════════════════════════════════════════════════════

    @Override
    public void onRequestPermissionsResult(int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQ_LOCATION) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                checkPermissionsAndStart();
            } else {
                Toast.makeText(this,
                        "Location permission is required to share bus location.",
                        Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == REQ_NOTIF) {
            startSharingService();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (locationListener != null)
            locationListener.remove();
    }
}