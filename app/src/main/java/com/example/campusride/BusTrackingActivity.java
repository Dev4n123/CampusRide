package com.example.campusride;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.json.JSONObject;

public class BusTrackingActivity extends AppCompatActivity {

    private String busNumber;
    private String routeName;
    private String routeId;

    private TextView tvBusNumber, tvBusDisplay, tvRouteName, tvTrackingStatus,
            tvLastUpdated, tvOfflineReason,
            tvDistance, tvCurrentLocation, tvDriverName, tvBusInCharge, tvInChargeContact, tvViewInChargeDetails;
    private String inChargeUid = null;
    private View btnBack, btnOpenInMaps, dotPulse, btnCallDriver, btnToggleFullScreen;
    private androidx.cardview.widget.CardView cardStatus, cardMap, cardDriver;
    private LinearLayout layoutOffline, layoutEmptyPathway;
    private WebView webViewMap;
    private RecyclerView rvPathway;
    private PathwayAdapter pathwayAdapter;
    private List<StopModel> stopList = new ArrayList<>();

    private FirebaseFirestore db;
    private ListenerRegistration locationListener;

    private boolean mapReady = false;
    private boolean isFullScreen = false;
    private Double lastLat = null;
    private Double lastLng = null;
    private String driverPhone = null;
    private long lastGeocodeTime = 0;
    private String currentPlaceName = "Unknown Location";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bus_tracking);

        busNumber = getIntent().getStringExtra("BUS_NUMBER");
        routeName = getIntent().getStringExtra("ROUTE_NAME");

        if (busNumber == null || busNumber.isEmpty()) {
            Toast.makeText(this, "Bus information not found.",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        bindViews();
        setupWebView();
        setupRecyclerView();
        loadBusStaticDetails();
        startLocationListener();
    }

    private void bindViews() {
        tvBusNumber = findViewById(R.id.tvBusNumber);
        tvBusDisplay = findViewById(R.id.tvBusDisplay);
        tvRouteName = findViewById(R.id.tvRouteName);
        tvTrackingStatus = findViewById(R.id.tvTrackingStatus);
        tvLastUpdated = findViewById(R.id.tvLastUpdated);
        tvOfflineReason = findViewById(R.id.tvOfflineReason);
        tvDistance = findViewById(R.id.tvDistance);
        tvCurrentLocation = findViewById(R.id.tvCurrentLocation);
        tvDriverName = findViewById(R.id.tvDriverName);
        tvBusInCharge = findViewById(R.id.tvBusInCharge);
        tvInChargeContact = findViewById(R.id.tvInChargeContact);
        tvViewInChargeDetails = findViewById(R.id.tvViewInChargeDetails);

        btnBack = findViewById(R.id.btnBack);
        btnOpenInMaps = findViewById(R.id.btnOpenInMaps);
        btnCallDriver = findViewById(R.id.btnCallDriver);
        btnToggleFullScreen = findViewById(R.id.btnToggleFullScreen);

        cardStatus = findViewById(R.id.cardStatus);
        cardMap = findViewById(R.id.cardMap);
        cardDriver = findViewById(R.id.cardDriver);

        dotPulse = findViewById(R.id.dotPulse);
        layoutOffline = findViewById(R.id.layoutOffline);
        layoutEmptyPathway = findViewById(R.id.layoutEmptyPathway);
        webViewMap = findViewById(R.id.webViewMap);
        rvPathway = findViewById(R.id.rvPathway);

        if (tvBusNumber != null)
            tvBusNumber.setText("Bus- " + busNumber);
        if (tvBusDisplay != null)
            tvBusDisplay.setText("Bus " + busNumber + " Service");
        if (tvRouteName != null)
            tvRouteName.setText(routeName != null ? routeName : "School Bus");

        if (btnBack != null)
            btnBack.setOnClickListener(v -> handleBack());
        if (btnOpenInMaps != null)
            btnOpenInMaps.setOnClickListener(v -> openInGoogleMaps());
        if (btnCallDriver != null)
            btnCallDriver.setOnClickListener(v -> callDriver());
        if (btnToggleFullScreen != null)
            btnToggleFullScreen.setOnClickListener(v -> toggleFullScreen());
            
        if (tvViewInChargeDetails != null) {
            tvViewInChargeDetails.setOnClickListener(v -> {
                if (inChargeUid != null) {
                    new StaffDetailsBottomSheet(this, inChargeUid).show();
                } else {
                    Toast.makeText(this, "Staff details not available", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void handleBack() {
        if (isFullScreen) {
            toggleFullScreen();
        } else {
            finish();
        }
    }

    private void toggleFullScreen() {
        isFullScreen = !isFullScreen;

        View toolbar = findViewById(R.id.layoutToolbar);
        View contentLayout = findViewById(R.id.layoutMainContent);
        View pathwayHeader = findViewById(R.id.mainScrollView).findViewWithTag("pathwayHeader"); // I should add a tag
                                                                                                 // or just use indices

        if (isFullScreen) {
            if (toolbar != null)
                toolbar.setVisibility(View.GONE);
            cardStatus.setVisibility(View.GONE);
            cardDriver.setVisibility(View.GONE);
            // Hide everything in content layout except cardMap
            if (contentLayout instanceof LinearLayout) {
                LinearLayout ll = (LinearLayout) contentLayout;
                for (int i = 0; i < ll.getChildCount(); i++) {
                    View child = ll.getChildAt(i);
                    if (child.getId() != R.id.cardMap) {
                        child.setVisibility(View.GONE);
                    }
                }
                ll.setPadding(0, 0, 0, 0);
            }

            findViewById(R.id.mainScrollView).setNestedScrollingEnabled(false);

            // Expand map card to fill screen
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT);
            params.setMargins(0, 0, 0, 0);
            cardMap.setLayoutParams(params);
            cardMap.setRadius(0); // Square corners for full screen
        } else {
            if (toolbar != null)
                toolbar.setVisibility(View.VISIBLE);
            cardStatus.setVisibility(View.VISIBLE);
            cardDriver.setVisibility(View.VISIBLE);

            if (contentLayout instanceof LinearLayout) {
                LinearLayout ll = (LinearLayout) contentLayout;
                for (int i = 0; i < ll.getChildCount(); i++) {
                    ll.getChildAt(i).setVisibility(View.VISIBLE);
                }
                int p = (int) (16 * getResources().getDisplayMetrics().density);
                ll.setPadding(p, p, p, p);
            }

            findViewById(R.id.mainScrollView).setNestedScrollingEnabled(true);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    (int) (320 * getResources().getDisplayMetrics().density));
            int margin = (int) (16 * getResources().getDisplayMetrics().density);
            params.setMargins(0, 0, 0, margin);
            cardMap.setLayoutParams(params);
            cardMap.setRadius((int) (20 * getResources().getDisplayMetrics().density));
        }
    }

    private void setupRecyclerView() {
        rvPathway.setLayoutManager(new LinearLayoutManager(this));
        pathwayAdapter = new PathwayAdapter(stopList);
        rvPathway.setAdapter(pathwayAdapter);
    }

    private void loadBusStaticDetails() {
        db.collection("routes")
                .whereEqualTo("bus_number", busNumber)
                .limit(1)
                .get()
                .addOnSuccessListener(snap -> {
                    if (!snap.isEmpty()) {
                        com.google.firebase.firestore.DocumentSnapshot doc = snap.getDocuments().get(0);
                        routeId = doc.getId();
                        String dName = doc.getString("driver_name");
                        if (dName == null || dName.isEmpty())
                            dName = doc.getString("incharge_name");
                        String dContact = doc.getString("driver_contact");
                        if (dContact == null || dContact.isEmpty())
                            dContact = doc.getString("incharge_contact");
                        driverPhone = dContact;
                        String displayRoute = doc.getString("route_name");

                        if (dName != null && tvDriverName != null)
                            tvDriverName.setText(dName);

                        String incharge = doc.getString("bus_incharge");
                        if (incharge != null && tvBusInCharge != null)
                            tvBusInCharge.setText(incharge);
                        else if (tvBusInCharge != null)
                            tvBusInCharge.setText("Not Assigned");

                        // ✅ Fetch In-Charge Details from bus_incharges collection
                        db.collection("bus_incharges")
                                .whereEqualTo("bus_number", busNumber)
                                .limit(1)
                                .get()
                                .addOnSuccessListener(snapInCharge -> {
                                    if (!snapInCharge.isEmpty()) {
                                        com.google.firebase.firestore.DocumentSnapshot inDoc = snapInCharge.getDocuments().get(0);
                                        inChargeUid = inDoc.getString("staff_id");
                                        String icName = inDoc.getString("staff_name");
                                        if (tvBusInCharge != null) tvBusInCharge.setText(icName != null ? icName : "--");
                                        
                                        // Fetch contact from users collection
                                        if (inChargeUid != null) {
                                            db.collection("users").document(inChargeUid).get()
                                                    .addOnSuccessListener(staffUser -> {
                                                        String ph = staffUser.getString("phone");
                                                        if (ph == null) ph = staffUser.getString("contact_no");
                                                        if (tvInChargeContact != null) tvInChargeContact.setText(ph != null ? ph : "--");
                                                        if (tvViewInChargeDetails != null) tvViewInChargeDetails.setVisibility(View.VISIBLE);
                                                    });
                                        } else {
                                            if (tvInChargeContact != null) tvInChargeContact.setText("--");
                                            if (tvViewInChargeDetails != null) tvViewInChargeDetails.setVisibility(View.GONE);
                                        }
                                    } else {
                                        inChargeUid = null;
                                        if (tvInChargeContact != null) tvInChargeContact.setText("--");
                                        if (tvViewInChargeDetails != null) tvViewInChargeDetails.setVisibility(View.GONE);
                                    }
                                });

                        if (displayRoute != null && tvBusDisplay != null)
                            tvBusDisplay.setText(displayRoute + " Bus");

                        loadStops();
                    }
                });
    }

    private void loadStops() {
        if (routeId == null)
            return;

        db.collection("routes")
                .document(routeId)
                .collection("stops")
                .orderBy("stop_order", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    stopList.clear();
                    if (!snap.isEmpty()) {
                        for (com.google.firebase.firestore.DocumentSnapshot doc : snap.getDocuments()) {
                            StopModel stop = doc.toObject(StopModel.class);
                            if (stop != null)
                                stopList.add(stop);
                        }
                        pathwayAdapter.notifyDataSetChanged();
                        layoutEmptyPathway.setVisibility(View.GONE);
                        updatePathwayProgress();
                    } else {
                        layoutEmptyPathway.setVisibility(View.VISIBLE);
                    }
                });
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        WebSettings settings = webViewMap.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);

        webViewMap.loadDataWithBaseURL("https://example.com", buildLeafletHtml(), "text/html", "UTF-8", null);
        
        // Feed stops to map once page is loaded
        webViewMap.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                mapReady = true;
                if (!stopList.isEmpty()) {
                    injectStopsIntoMap();
                }
                if (lastLat != null && lastLng != null) {
                    updateMapMarker(lastLat, lastLng);
                }
            }
        });
    }

    private void injectStopsIntoMap() {
        try {
            org.json.JSONArray arr = new org.json.JSONArray();
            for (StopModel stop : stopList) {
                if (stop.lat != null && stop.lng != null && stop.lat != 0) {
                    org.json.JSONObject obj = new org.json.JSONObject();
                    obj.put("name", stop.stop_name);
                    obj.put("lat", stop.lat);
                    obj.put("lng", stop.lng);
                    arr.put(obj);
                }
            }
            String js = "javascript:addStopMarkers(" + arr.toString() + ");";
            webViewMap.evaluateJavascript(js, null);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void startLocationListener() {
        locationListener = db.collection("bus_locations")
                .document(busNumber)
                .addSnapshotListener((doc, err) -> {
                    if (err != null) {
                        showOffline("Error fetching location: " + err.getMessage());
                        return;
                    }

                    if (doc == null || !doc.exists()) {
                        showOffline("Bus is not sharing location yet.");
                        return;
                    }

                    String status = doc.getString("status");
                    Double lat = doc.getDouble("lat");
                    Double lng = doc.getDouble("lng");
                    Timestamp ts = doc.getTimestamp("timestamp");

                    if ("STOPPED".equalsIgnoreCase(status)) {
                        showOffline("Bus driver has stopped sharing.");
                        return;
                    }

                    if (lat == null || lng == null) {
                        updateStatusUI("Acquiring GPS...", "#FF9800", false);
                        if (layoutOffline != null)
                            layoutOffline.setVisibility(View.GONE);
                        return;
                    }

                    long nowMs = System.currentTimeMillis();
                    long dataMs = ts != null ? ts.toDate().getTime() : nowMs;
                    long diffMin = TimeUnit.MILLISECONDS.toMinutes(nowMs - dataMs);

                    if (diffMin > 10) {
                        updateStatusUI("Signal Lost", "#D32F2F", false);
                        if (tvLastUpdated != null)
                            tvLastUpdated.setText(diffMin + "m ago");
                    } else {
                        updateStatusUI("Live Tracking", "#4CAF50", true);
                        if (ts != null && tvLastUpdated != null) {
                            SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
                            tvLastUpdated.setText(sdf.format(ts.toDate()));
                        }
                    }

                    if (layoutOffline != null)
                        layoutOffline.setVisibility(View.GONE);

                    lastLat = lat;
                    lastLng = lng;

                    if (mapReady)
                        updateMapMarker(lat, lng);

                    // ✅ Reverse geocode to get place name (every 30 seconds or if first time)
                    if (System.currentTimeMillis() - lastGeocodeTime > 30000 || lastGeocodeTime == 0) {
                        fetchPlaceName(lat, lng);
                    }

                    updatePathwayProgress();
                });
    }

    private void updatePathwayProgress() {
        if (stopList.isEmpty() || lastLat == null || lastLng == null)
            return;

        int currentSegmentStart = 0;
        float segmentProgress = 0.0f;
        double minSegmentError = Double.MAX_VALUE;

        // 1. Check if we are physically AT a stop (Check from LAST to FIRST to
        // prioritize end of route)
        double arrivalThreshold = 200; // Increased threshold for better detection
        for (int i = stopList.size() - 1; i >= 0; i--) {
            StopModel stop = stopList.get(i);
            if (stop.lat != null && stop.lng != null && stop.lat != 0 && stop.lng != 0) {
                double dist = calculateDistance(lastLat, lastLng, stop.lat, stop.lng);
                if (dist < arrivalThreshold) {
                    pathwayAdapter.updateBusLocation(i, 0.0f, "Arrived");
                    if (tvDistance != null) {
                        if (i == stopList.size() - 1)
                            tvDistance.setText("( At Destination )");
                        else
                            tvDistance.setText("( At Stop: " + stop.stop_name + " )");
                    }
                    return;
                }
            }
        }

        // 2. Find the road segment the bus is currently on
        // Logic: Find the segment (S_i to S_i+1) where the sum of distances to both
        // stops
        // is closest to the actual distance between stops.
        for (int i = 0; i < stopList.size() - 1; i++) {
            StopModel s1 = stopList.get(i);
            StopModel s2 = stopList.get(i + 1);

            if (s1.lat != null && s1.lng != null && s2.lat != null && s2.lng != null &&
                    s1.lat != 0 && s1.lng != 0 && s2.lat != 0 && s2.lng != 0) {

                double d1 = calculateDistance(lastLat, lastLng, s1.lat, s1.lng);
                double d2 = calculateDistance(lastLat, lastLng, s2.lat, s2.lng);
                double dBetween = calculateDistance(s1.lat, s1.lng, s2.lat, s2.lng);

                // Accuracy fix: prevent dividing by zero or tiny segments
                if (dBetween < 10)
                    continue;

                double error = (d1 + d2) - dBetween;

                // If the bus has passed the entire segment (d1 > dBetween and d2 small),
                // it might be picked up by the next segment in the loop.
                if (error < minSegmentError) {
                    minSegmentError = error;
                    currentSegmentStart = i;
                    segmentProgress = (float) (d1 / dBetween);
                    if (segmentProgress > 1.0f)
                        segmentProgress = 1.0f;
                }
            }
        }

        // Extra check: If the bus is very far from any segment but very close to the
        // end,
        // force it to the end.
        StopModel lastStop = stopList.get(stopList.size() - 1);
        if (lastStop.lat != null && lastStop.lng != null) {
            double distToLast = calculateDistance(lastLat, lastLng, lastStop.lat, lastStop.lng);
            if (distToLast < 500) { // Within 500m of final destination
                currentSegmentStart = stopList.size() - 2;
                segmentProgress = 1.0f;
            }
        }

        String eta = "";
        if (currentSegmentStart < stopList.size() - 1) {
            StopModel nextStop = stopList.get(currentSegmentStart + 1);
            if (nextStop.lat != null && nextStop.lng != null) {
                double distToNext = calculateDistance(lastLat, lastLng, nextStop.lat, nextStop.lng);
                // Assume 30km/h average = 0.5km/min = 500m/min
                int mins = (int) Math.ceil(distToNext / 500.0);
                eta = mins + " mins away";
                if (tvDistance != null)
                    tvDistance.setText("( Next Stop ~" + eta + " )");
            }
        }

        pathwayAdapter.updateBusLocation(currentSegmentStart, segmentProgress, eta);
    }

    private double calculateDistance(double lat1, double lng1, double lat2, double lng2) {
        float[] results = new float[1];
        android.location.Location.distanceBetween(lat1, lng1, lat2, lng2, results);
        return results[0];
    }

    private void updateMapMarker(double lat, double lng) {
        String safePlace = currentPlaceName.replace("'", "\\'");
        String js = String.format(Locale.US, "javascript:moveMarker(%f, %f, '%s');", lat, lng, safePlace);
        webViewMap.evaluateJavascript(js, null);
    }

    private void fetchPlaceName(double lat, double lng) {
        lastGeocodeTime = System.currentTimeMillis();
        String url = String.format(Locale.US,
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=%f&lon=%f", lat, lng);

        new Thread(() -> {
            try {
                okhttp3.OkHttpClient client = new okhttp3.OkHttpClient();
                okhttp3.Request request = new okhttp3.Request.Builder()
                        .url(url)
                        .header("User-Agent", "CampusRide-App")
                        .build();

                try (okhttp3.Response response = client.newCall(request).execute()) {
                    if (response.isSuccessful() && response.body() != null) {
                        String jsonData = response.body().string();
                        org.json.JSONObject obj = new org.json.JSONObject(jsonData);
                        String displayName = obj.optString("display_name", "Unknown Location");

                        // Extract a shorter name (e.g., first 2-3 parts of address)
                        String[] parts = displayName.split(",");
                        StringBuilder shortName = new StringBuilder();
                        for (int i = 0; i < Math.min(parts.length, 3); i++) {
                            shortName.append(parts[i].trim());
                            if (i < Math.min(parts.length, 3) - 1) shortName.append(", ");
                        }
                        currentPlaceName = shortName.toString();

                        runOnUiThread(() -> {
                            if (tvCurrentLocation != null) {
                                tvCurrentLocation.setText(currentPlaceName);
                            }
                            if (mapReady) {
                                updateMapMarker(lat, lng);
                            }
                        });
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void updateStatusUI(String text, String colorStr, boolean isLive) {
        if (tvTrackingStatus != null) {
            tvTrackingStatus.setText(text);
            tvTrackingStatus.setTextColor(Color.parseColor(colorStr));
        }
        if (dotPulse != null) {
            dotPulse.setVisibility(isLive ? View.VISIBLE : View.GONE);
            dotPulse.setBackgroundResource(isLive ? R.drawable.bg_circle_green : R.drawable.bg_circle_gray);
        }
    }

    private void showOffline(String reason) {
        if (layoutOffline != null)
            layoutOffline.setVisibility(View.VISIBLE);
        if (tvOfflineReason != null)
            tvOfflineReason.setText(reason);
        updateStatusUI("Offline", "#D32F2F", false);
    }

    private void openInGoogleMaps() {
        if (lastLat == null || lastLng == null)
            return;
        Uri uri = Uri
                .parse("geo:" + lastLat + "," + lastLng + "?q=" + lastLat + "," + lastLng + "(Bus " + busNumber + ")");
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        intent.setPackage("com.google.android.apps.maps");
        startActivity(intent);
    }

    private void callDriver() {
        if (driverPhone == null || driverPhone.isEmpty()) {
            Toast.makeText(this, "Driver contact not available.", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + driverPhone));
        startActivity(intent);
    }

    private String buildLeafletHtml() {
        return "<!DOCTYPE html><html><head>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1.0, user-scalable=yes'>"
                + "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>"
                + "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>"
                + "<style>"
                + "body,html{margin:0;padding:0;height:100%;background:#f0f4f8; overflow:hidden;}"
                + "#map{width:100%;height:100vh; touch-action: none;}"
                + ".bus-marker{border: none; background: none;}"
                + ".bus-icon-inner{width:40px;height:40px;border-radius:50%;background:#ffffff;"
                + "display:flex;align-items:center;justify-content:center;box-shadow:0 4px 12px rgba(0,0,0,0.3);"
                + "border:2px solid #1A1A2E;font-size:20px; transition: all 0.3s ease;}"
                + ".bus-icon-inner.pulse{animation: pulse-border 2s infinite;}"
                + "@keyframes pulse-border{0%{box-shadow:0 0 0 0 rgba(26,26,46,0.4);}70%{box-shadow:0 0 0 10px rgba(26,26,46,0);}"
                + "100%{box-shadow:0 0 0 0 rgba(26,26,46,0);}}"
                + "</style></head><body>"
                + "<div id='map'></div>"
                + "<script>"
                + "var autoFollow = true;"
                + "var busIcon=L.divIcon({"
                + "  className:'bus-marker',"
                + "  html:'<div class=\"bus-icon-inner pulse\">🚌</div>',"
                + "  iconSize:[40,40],iconAnchor:[20,20]"
                + "});"
                + "var map=L.map('map',{"
                + "  zoomControl:false,"
                + "  attributionControl:false,"
                + "  inertia:true,"
                + "  inertiaDeceleration:3000,"
                + "  zoomAnimation:true,"
                + "  touchZoom: 'center',"
                + "  zoomSnap: 0,"
                + "  zoomDelta: 0.5"
                + "}).setView([20.5937,78.9629],5);"
                + "L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { attribution:'' }).addTo(map);"
                + "L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',{"
                + "  opacity: 0.8"
                + "}).addTo(map);"
                + "L.tileLayer('https://{s}.basemaps.cartocdn.com/light_only_labels/{z}/{x}/{y}{r}.png', { opacity: 1 }).addTo(map);"
                + "var marker=L.marker([20.5937,78.9629],{icon:busIcon,opacity:0}).addTo(map);"
                + "var stopLayer = L.layerGroup().addTo(map);"
                + "map.on('movestart', function(e) { if (!e.initial) autoFollow = false; });"
                + "function addStopMarkers(stops){"
                + "  stopLayer.clearLayers();"
                + "  stops.forEach(function(s){"
                + "    var pin = L.divIcon({"
                + "      className: 'stop-pin', "
                + "      html: '<div style=\"background:#E53935; width:14px; height:14px; border-radius:50%; border:2px solid #FFFFFF; box-shadow:0 2px 5px rgba(0,0,0,0.4);\"></div>',"
                + "      iconSize: [14, 14], iconAnchor: [7, 7]"
                + "    });"
                + "    var m = L.marker([s.lat, s.lng], { icon: pin }).addTo(stopLayer);"
                + "    m.bindTooltip(s.name, { permanent: true, direction: 'top', className: 'stop-label', offset: [0, -8] });"
                + "  });"
                + "}"
                + "function moveMarker(lat,lng, placeName){"
                + "  var ll=[lat,lng];"
                + "  marker.setLatLng(ll).setOpacity(1);"
                + "  if(autoFollow){"
                + "    if(marker.isFirst){ map.setView(ll,16,{animate:true}); delete marker.isFirst; }"
                + "    else { map.panTo(ll,{animate:true,duration:1.5}); }"
                + "  }"
                + "}"
                + "marker.isFirst = true;"
                + "</script><style>"
                + ".stop-label{ background: #D32F2F; color:white; border:none; border-radius:12px; padding:2px 10px; font-weight:bold; font-size:10px; box-shadow:0 2px 6px rgba(0,0,0,0.3); pointer-events:none; white-space:nowrap; border: 1px solid rgba(255,255,255,0.3); }"
                + ".leaflet-tooltip-top:before{ border-top-color: #D32F2F; }"
                + "</style></body></html>";
    }

    @Override
    public void onBackPressed() {
        if (isFullScreen) {
            toggleFullScreen();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (locationListener != null)
            locationListener.remove();
        if (webViewMap != null)
            webViewMap.destroy();
    }
}