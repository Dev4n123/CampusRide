package com.example.campusride;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BusChangeRequestActivity extends AppCompatActivity {

    TextView tvCurrentRoute, tvCharCount;
    EditText etReason;
    Spinner spinnerNewRoute, spinnerStop;
    LinearLayout layoutStopDetails;
    TextView tvStopName, tvMorningTime, tvEveningTime, tvSemesterFee;
    CheckBox cbTerms;
    Button btnSubmit;

    LinearLayout bannerSuccess;
    TextView bannerTitle, bannerMessage;
    ImageView bannerClose;

    FirebaseFirestore db;
    String userId, currentRouteId, currentRouteName, currentBusNum;
    String selectedRouteId, selectedStopName;
    List<String> routeIds = new ArrayList<>();
    List<String> routeNames = new ArrayList<>();
    List<String> stopNames = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bus_change_request);

        db = FirebaseFirestore.getInstance();
        userId = getIntent().getStringExtra("USER_ID");

        if (userId == null || userId.isEmpty()) {
            Toast.makeText(this, "Session expired", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        bindViews();
        setupCharacterCounter();
        loadCurrentRoute();
        setupSpinners();
        setupSubmit();
    }

    private void bindViews() {
        tvCurrentRoute = findViewById(R.id.tvCurrentRoute);
        tvCharCount = findViewById(R.id.tvCharCount);
        etReason = findViewById(R.id.etReason);
        spinnerNewRoute = findViewById(R.id.spinnerNewRoute);
        spinnerStop = findViewById(R.id.spinnerStop);
        layoutStopDetails = findViewById(R.id.layoutStopDetails);
        tvStopName = findViewById(R.id.tvStopName);
        tvMorningTime = findViewById(R.id.tvMorningTime);
        tvEveningTime = findViewById(R.id.tvEveningTime);
        tvSemesterFee = findViewById(R.id.tvSemesterFee);
        cbTerms = findViewById(R.id.cbTerms);
        btnSubmit = findViewById(R.id.btnSubmit);

        bannerSuccess = findViewById(R.id.bannerSuccess);
        bannerTitle = findViewById(R.id.tvBannerTitle);
        bannerMessage = findViewById(R.id.tvBannerMessage);
        bannerClose = findViewById(R.id.btnBannerClose);

        if (bannerClose != null)
            bannerClose.setOnClickListener(v -> hideBanner());
    }

    private void showSuccessBanner(String title, String message) {
        if (bannerSuccess == null)
            return;
        if (bannerTitle != null)
            bannerTitle.setText(title);
        if (bannerMessage != null)
            bannerMessage.setText(message);
        bannerSuccess.setVisibility(View.VISIBLE);

        // ✅ After 2 seconds show banner, then after 2 more seconds go back
        new Handler().postDelayed(() -> {
            hideBanner();
            // ✅ Return to StudentCurrentBusActivity
            Intent intent = new Intent(this, StudentCurrentBusActivity.class);
            intent.putExtra("USER_ID", userId);
            // ✅ Clear this activity from stack so back button doesn't return here
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        }, 2000);
    }

    private void hideBanner() {
        if (bannerSuccess != null)
            bannerSuccess.setVisibility(View.GONE);
    }

    private void setupCharacterCounter() {
        etReason.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
                tvCharCount.setText(s.length() + "/500 characters");
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() > 500)
                    s.delete(500, s.length());
            }
        });
    }

    private void loadCurrentRoute() {
        db.collection("bus_assignments")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("status", "ACTIVE")
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot latestDoc = snapshot.getDocuments().get(0);
                        long maxTime = 0;
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            long time = 0;
                            if (doc.contains("changed_at") && doc.getTimestamp("changed_at") != null) {
                                time = doc.getTimestamp("changed_at").toDate().getTime();
                            } else if (doc.contains("assigned_at") && doc.getTimestamp("assigned_at") != null) {
                                time = doc.getTimestamp("assigned_at").toDate().getTime();
                            }
                            if (time > maxTime) {
                                maxTime = time;
                                latestDoc = doc;
                            }
                        }

                        currentRouteId = latestDoc.getString("route_id");
                        currentRouteName = latestDoc.getString("route_name");
                        Object busNumObj = latestDoc.get("bus_number");
                        currentBusNum = busNumObj instanceof Number
                                ? String.valueOf(((Number) busNumObj).intValue())
                                : String.valueOf(busNumObj);

                        tvCurrentRoute.setText(currentBusNum != null && !currentBusNum.isEmpty()
                                ? currentBusNum + " - " + currentRouteName
                                : currentRouteName);

                        loadAvailableRoutes();
                        checkExistingChangeRequest(); // ✅
                    } else {
                        checkTemporaryBus();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                    finish();
                });
    }

    private void checkTemporaryBus() {
        db.collection("temporary_bus_requests")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("status", "APPROVED")
                .limit(1).get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot doc = snapshot.getDocuments().get(0);
                        currentRouteId = doc.getString("route_id");
                        currentRouteName = doc.getString("route_title");
                        Object busNumObj = doc.get("bus_number");
                        currentBusNum = busNumObj instanceof Number
                                ? String.valueOf(((Number) busNumObj).intValue())
                                : String.valueOf(busNumObj);
                        tvCurrentRoute.setText(currentRouteName);
                        loadAvailableRoutes();
                        checkExistingChangeRequest(); // ✅
                    } else {
                        Toast.makeText(this, "No active bus assignment found",
                                Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                    finish();
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // ✅ CHECK IF A PENDING CHANGE REQUEST ALREADY EXISTS
    // If yes → disable submit button and show message
    // ══════════════════════════════════════════════════════════════════
    private void checkExistingChangeRequest() {
        db.collection("change_requests")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("status", "PENDING")
                .limit(1)
                .get()
                .addOnSuccessListener(snap -> {
                    if (!snap.isEmpty()) {
                        // ✅ Already has pending request — fade & disable everything
                        disableFormPending();
                    }
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // ✅ DISABLE FORM — shows faded state with pending message
    // ══════════════════════════════════════════════════════════════════
    private void disableFormPending() {
        // Fade out the entire form
        etReason.setEnabled(false);
        etReason.setAlpha(0.4f);
        spinnerNewRoute.setEnabled(false);
        spinnerNewRoute.setAlpha(0.4f);
        spinnerStop.setEnabled(false);
        spinnerStop.setAlpha(0.4f);
        cbTerms.setEnabled(false);
        cbTerms.setAlpha(0.4f);

        // ✅ Fade and disable submit button
        btnSubmit.setEnabled(false);
        btnSubmit.setAlpha(0.4f);
        btnSubmit.setText("Request Already Pending");

        // ✅ Show a notice below the button
        TextView tvPendingNote = findViewById(R.id.tvPendingNote);
        if (tvPendingNote != null) {
            tvPendingNote.setVisibility(View.VISIBLE);
        }
    }

    private void loadAvailableRoutes() {
        db.collection("routes").whereEqualTo("status", "ACTIVE").get()
                .addOnSuccessListener(snapshot -> {
                    routeIds.clear();
                    routeNames.clear();
                    routeNames.add("Select a route");
                    routeIds.add("");

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        Object busNumObj = doc.get("bus_number");
                        String busNumber = busNumObj instanceof Number
                                ? String.valueOf(((Number) busNumObj).intValue())
                                : String.valueOf(busNumObj);

                        if (doc.getId().equals(currentRouteId)
                                || (currentBusNum != null && currentBusNum.equals(busNumber))) {
                            continue;
                        }

                        String routeName = doc.getString("route_name");
                        Long totalSeats = doc.getLong("total_seats");
                        routeNames.add("Route " + busNumber + " - " + routeName +
                                " (" + (totalSeats != null ? totalSeats : 0) + " seats)");
                        routeIds.add(doc.getId());
                    }

                    spinnerNewRoute.setAdapter(new ArrayAdapter<>(
                            this,
                            android.R.layout.simple_spinner_dropdown_item,
                            routeNames));
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Error loading routes",
                        Toast.LENGTH_SHORT).show());
    }

    private void setupSpinners() {
        spinnerNewRoute.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                        if (pos > 0) {
                            selectedRouteId = routeIds.get(pos);
                            loadStopsForRoute(selectedRouteId);
                        } else {
                            selectedRouteId = null;
                            spinnerStop.setAdapter(null);
                            layoutStopDetails.setVisibility(View.GONE);
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> p) {
                    }
                });

        spinnerStop.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                        if (pos > 0 && selectedRouteId != null) {
                            selectedStopName = stopNames.get(pos);
                            loadStopDetails(selectedRouteId, selectedStopName);
                        } else {
                            layoutStopDetails.setVisibility(View.GONE);
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> p) {
                    }
                });
    }

    private void loadStopsForRoute(String routeId) {
        db.collection("routes").document(routeId)
                .collection("stops").get()
                .addOnSuccessListener(snapshot -> {
                    stopNames.clear();
                    stopNames.add("Select a stop");

                    List<DocumentSnapshot> docs = new ArrayList<>(snapshot.getDocuments());
                    docs.sort((a, b) -> {
                        long o1 = a.contains("stop_order") ? a.getLong("stop_order") : 999;
                        long o2 = b.contains("stop_order") ? b.getLong("stop_order") : 999;
                        return Long.compare(o1, o2);
                    });

                    for (DocumentSnapshot doc : docs) {
                        String s = doc.getString("stop_name");
                        if (s != null)
                            stopNames.add(s);
                    }
                    spinnerStop.setAdapter(new ArrayAdapter<>(
                            this,
                            android.R.layout.simple_spinner_dropdown_item,
                            stopNames));
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Error loading stops",
                        Toast.LENGTH_SHORT).show());
    }

    private void loadStopDetails(String routeId, String stopName) {
        db.collection("routes").document(routeId)
                .collection("stops")
                .whereEqualTo("stop_name", stopName).limit(1).get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot doc = snapshot.getDocuments().get(0);
                        String morning = doc.getString("morning_time");
                        String evening = doc.getString("evening_time");
                        Object semFeeObj = doc.get("semester_fee");
                        long semFee = semFeeObj instanceof Number
                                ? ((Number) semFeeObj).longValue()
                                : 0;
                        tvStopName.setText(stopName);
                        tvMorningTime.setText(morning != null ? morning : "--");
                        tvEveningTime.setText(evening != null ? evening : "--");
                        tvSemesterFee.setText("₹" + semFee);
                        layoutStopDetails.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void setupSubmit() {
        btnSubmit.setOnClickListener(v -> {
            String reason = etReason.getText().toString().trim();
            if (reason.isEmpty() || reason.length() < 10) {
                etReason.setError(
                        "Please provide a detailed reason (minimum 10 characters)");
                etReason.requestFocus();
                return;
            }
            if (selectedRouteId == null) {
                Toast.makeText(this, "Please select a new route",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if (selectedStopName == null) {
                Toast.makeText(this, "Please select a stop",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if (!cbTerms.isChecked()) {
                Toast.makeText(this, "Please accept terms and conditions",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            submitChangeRequest(reason);
        });
    }

    private void submitChangeRequest(String reason) {
        btnSubmit.setEnabled(false);
        btnSubmit.setText("Submitting...");

        db.collection("routes").document(selectedRouteId).get()
                .addOnSuccessListener(routeDoc -> {
                    String requestedRouteName = routeDoc.getString("route_name");
                    Object busNumObj = routeDoc.get("bus_number");
                    String requestedBusNumber = busNumObj instanceof Number
                            ? String.valueOf(((Number) busNumObj).intValue())
                            : String.valueOf(busNumObj);

                    Map<String, Object> request = new HashMap<>();
                    request.put("student_id", userId);
                    request.put("current_route", currentRouteId);
                    request.put("current_route_name", currentRouteName);
                    request.put("requested_route", selectedRouteId);
                    request.put("requested_route_name", requestedRouteName);
                    request.put("requested_bus_number", requestedBusNumber);
                    request.put("requested_stop", selectedStopName);
                    request.put("reason", reason);
                    request.put("status", "PENDING");
                    request.put("submitted_timestamp", Timestamp.now());

                    db.collection("change_requests").add(request)
                            .addOnSuccessListener(doc -> {
                                // ✅ Show banner then auto-navigate back
                                showSuccessBanner(
                                        "Request submitted successfully!",
                                        "Your bus change request has been sent for admin approval.");

                                // ✅ Disable form immediately after submit
                                disableFormPending();
                            })
                            .addOnFailureListener(e -> {
                                btnSubmit.setEnabled(true);
                                btnSubmit.setText("📤 Submit Request");
                                Toast.makeText(this, "Failed: " + e.getMessage(),
                                        Toast.LENGTH_LONG).show();
                            });
                })
                .addOnFailureListener(e -> {
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("📤 Submit Request");
                    Toast.makeText(this, "Failed to load route info",
                            Toast.LENGTH_SHORT).show();
                });
    }
}