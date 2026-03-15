package com.example.campusride;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class BusLocationService extends Service {

    private static final String TAG = "BusLocationService";
    private static final String CHANNEL_ID = "bus_location_channel";
    private static final int NOTIF_ID = 1001;
    private static final long INTERVAL_MS = 5_000L; // 5 seconds

    public static final String ACTION_START = "ACTION_START";
    public static final String ACTION_STOP = "ACTION_STOP";
    public static final String EXTRA_BUS_NUMBER = "BUS_NUMBER";
    public static final String EXTRA_ROUTE_NAME = "ROUTE_NAME";

    private FusedLocationProviderClient fusedClient;
    private LocationCallback locationCallback;
    private FirebaseFirestore db;
    private String busNumber;
    private String routeName;
    private boolean isServiceActive = false;

    @Override
    public void onCreate() {
        super.onCreate();
        db = FirebaseFirestore.getInstance();
        fusedClient = LocationServices.getFusedLocationProviderClient(this);
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }

        if (intent.hasExtra(EXTRA_BUS_NUMBER)) {
            busNumber = intent.getStringExtra(EXTRA_BUS_NUMBER);
        }
        if (intent.hasExtra(EXTRA_ROUTE_NAME)) {
            routeName = intent.getStringExtra(EXTRA_ROUTE_NAME);
        }

        if (ACTION_STOP.equals(intent.getAction())) {
            isServiceActive = false;
            stopTrackingAndDestroy();
            return START_NOT_STICKY;
        }

        if (busNumber == null || busNumber.isEmpty()) {
            stopSelf();
            return START_NOT_STICKY;
        }

        isServiceActive = true;
        startForeground(NOTIF_ID, buildNotification("Starting GPS..."));

        Map<String, Object> initial = new HashMap<>();
        initial.put("bus_number", busNumber);
        initial.put("route_name", routeName != null ? routeName : "");
        initial.put("status", "ACTIVE");
        initial.put("timestamp", Timestamp.now());
        db.collection("bus_locations")
                .document(busNumber)
                .set(initial)
                .addOnFailureListener(e -> Log.e(TAG, "Initial write failed: " + e.getMessage()));

        startLocationUpdates();
        return START_STICKY;
    }

    private void stopTrackingAndDestroy() {
        isServiceActive = false;
        if (fusedClient != null && locationCallback != null) {
            fusedClient.removeLocationUpdates(locationCallback);
        }

        if (busNumber != null) {
            Map<String, Object> data = new HashMap<>();
            data.put("status", "STOPPED");
            data.put("timestamp", Timestamp.now());
            db.collection("bus_locations")
                    .document(busNumber)
                    .update(data)
                    .addOnCompleteListener(task -> stopSelf());
        } else {
            stopSelf();
        }
    }

    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "Location permission not granted — stopping service");
            stopSelf();
            return;
        }

        LocationRequest req = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, INTERVAL_MS)
                .setMinUpdateIntervalMillis(2_000L)
                .setWaitForAccurateLocation(false)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult result) {
                if (!isServiceActive || result == null)
                    return;
                Location loc = result.getLastLocation();
                if (loc == null)
                    return;

                double lat = loc.getLatitude();
                double lng = loc.getLongitude();

                Log.d(TAG, "GPS fix: " + lat + ", " + lng);
                pushToFirestore(lat, lng);
                updateNotification(String.format(java.util.Locale.getDefault(), "📍 %.4f, %.4f", lat, lng));
            }
        };

        fusedClient.requestLocationUpdates(req, locationCallback, Looper.getMainLooper());
    }

    private void pushToFirestore(double lat, double lng) {
        if (!isServiceActive || busNumber == null)
            return;

        Map<String, Object> data = new HashMap<>();
        data.put("lat", lat);
        data.put("lng", lng);
        data.put("timestamp", Timestamp.now());
        data.put("bus_number", busNumber);
        data.put("route_name", routeName != null ? routeName : "");
        data.put("status", "ACTIVE");

        db.collection("bus_locations")
                .document(busNumber)
                .set(data)
                .addOnSuccessListener(a -> Log.d(TAG, "✅ Location pushed: " + lat + ", " + lng))
                .addOnFailureListener(e -> Log.e(TAG, "❌ Firestore write failed: " + e.getMessage()));
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Bus Location Sharing",
                    NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Active while CampusRide is sharing bus location");
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null)
                nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification(String text) {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("🚌 Bus " + busNumber + " — Live Location")
                .setContentText(text)
                .setSmallIcon(R.drawable.ic_bus)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    private void updateNotification(String text) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null)
            nm.notify(NOTIF_ID, buildNotification(text));
    }

    @Override
    public void onDestroy() {
        isServiceActive = false;
        if (fusedClient != null && locationCallback != null) {
            fusedClient.removeLocationUpdates(locationCallback);
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}