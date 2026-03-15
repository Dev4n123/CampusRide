package com.example.campusride;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TempConfirmBusSelectionActivity extends AppCompatActivity {

    TextView tvRouteTitle, tvRouteName, tvRoutePath, tvTiming, tvFee, tvSeatsLeft, tvBusInCharge, tvViewInChargeDetails;
    private String inChargeUid = null;
    TextView tvStartDate, tvEndDate;
    Calendar startDate = null;
    Calendar endDate = null;

    Spinner spinnerReason;
    LinearLayout layoutOtherReason;
    EditText etOtherReason;

    Button btnConfirmSelection, btnCancel;
    Button btnChooseStop, btnEnterManual;
    ImageButton btnClose;

    LinearLayout layoutUploadGallery, layoutUploadSuccess;
    LinearLayout layoutStopsList, layoutManualStop, layoutStopItems;
    TextView tvStopsHint;
    EditText etManualStop;
    CheckBox cbAcceptTerms;

    FirebaseFirestore db;

    String routeId;
    String studentId;
    String routeTitle;
    String routeName;
    String routePath;
    String timing;

    String selectedStop = null;
    Uri uploadedImageUri = null;

    List<TempBusStop> routeStops = new ArrayList<>();

    private final ActivityResultLauncher<String> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    uploadedImageUri = uri;
                    showUploadSuccess();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_temp_confirm_bus_selection);

        db = FirebaseFirestore.getInstance();
        studentId = getIntent().getStringExtra("USER_ID");

        if (studentId == null || studentId.isEmpty()) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        bindViews();
        loadIntentData();
        setupReasonSpinner();
        setupActions();
        loadStopsFromFirestore();
    }

    private void bindViews() {
        tvRouteTitle = findViewById(R.id.tvRouteTitle);
        tvRouteName = findViewById(R.id.tvRouteName);
        tvRoutePath = findViewById(R.id.tvRoutePath);
        tvTiming = findViewById(R.id.tvTiming);
        tvFee = findViewById(R.id.tvFee);
        tvSeatsLeft = findViewById(R.id.tvSeatsLeft);
        tvBusInCharge = findViewById(R.id.tvBusInCharge);
        tvViewInChargeDetails = findViewById(R.id.tvViewInChargeDetails);
        tvStartDate = findViewById(R.id.tvStartDate);
        tvEndDate = findViewById(R.id.tvEndDate);
        spinnerReason = findViewById(R.id.spinnerReason);
        layoutOtherReason = findViewById(R.id.layoutOtherReason);
        etOtherReason = findViewById(R.id.etOtherReason);
        btnConfirmSelection = findViewById(R.id.btnConfirmSelection);
        btnCancel = findViewById(R.id.btnCancel);
        btnChooseStop = findViewById(R.id.btnChooseStop);
        btnEnterManual = findViewById(R.id.btnEnterManual);
        btnClose = findViewById(R.id.btnClose);
        layoutUploadGallery = findViewById(R.id.layoutUploadGallery);
        layoutUploadSuccess = findViewById(R.id.layoutUploadSuccess);
        layoutStopsList = findViewById(R.id.layoutStopsList);
        layoutManualStop = findViewById(R.id.layoutManualStop);
        layoutStopItems = findViewById(R.id.layoutStopItems);
        tvStopsHint = findViewById(R.id.tvStopsHint);
        etManualStop = findViewById(R.id.etManualStop);
        cbAcceptTerms = findViewById(R.id.cbAcceptTerms);
    }

    private void loadIntentData() {
        Intent i = getIntent();
        routeId = i.getStringExtra("route_id");
        routeTitle = safe(i.getStringExtra("route_title"));
        routeName = safe(i.getStringExtra("route_name"));
        routePath = safe(i.getStringExtra("route_path"));
        timing = safe(i.getStringExtra("timing"));

        tvRouteTitle.setText(routeTitle);
        tvRouteName.setText(routeName);
        tvRoutePath.setText(routePath);
        tvTiming.setText(timing);
        tvBusInCharge.setText("In-Charge: " + safe(i.getStringExtra("bus_incharge")));

        String busNum = i.getStringExtra("bus_number");
        if (busNum != null) {
            db.collection("bus_incharges")
                    .whereEqualTo("bus_number", busNum)
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snap -> {
                        if (!snap.isEmpty()) {
                            DocumentSnapshot doc = snap.getDocuments().get(0);
                            inChargeUid = doc.getString("staff_id");
                            String name = doc.getString("staff_name");
                            if (name != null) tvBusInCharge.setText("In-Charge: " + name);
                            if (inChargeUid != null && tvViewInChargeDetails != null) {
                                tvViewInChargeDetails.setVisibility(View.VISIBLE);
                            }
                        }
                    });
        }

        int seats = i.getIntExtra("seats_left", 0);
        tvSeatsLeft.setText(seats + " seats left");
        tvFee.setText("Fee: Loading...");
    }

    private void setupReasonSpinner() {
        String[] reasons = {
                "Choose a reason",
                "Internship",
                "Part-time job",
                "Medical reasons",
                "Family emergency",
                "Personal reasons",
                "Other"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, reasons);
        spinnerReason.setAdapter(adapter);

        spinnerReason.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                layoutOtherReason.setVisibility(
                        reasons[position].equals("Other") ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });
    }

    private void setupActions() {
        if (btnClose != null)
            btnClose.setOnClickListener(v -> finish());
        btnCancel.setOnClickListener(v -> finish());

        tvStartDate.setOnClickListener(v -> showStartDatePicker());
        tvEndDate.setOnClickListener(v -> showEndDatePicker());

        if (layoutUploadGallery != null)
            layoutUploadGallery.setOnClickListener(v -> pickImageLauncher.launch("image/*"));

        btnChooseStop.setOnClickListener(v -> {
            btnChooseStop.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(0xFF1976D2));
            btnChooseStop.setTextColor(0xFFFFFFFF);
            btnEnterManual.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
            btnEnterManual.setTextColor(0xFF1976D2);
            layoutStopsList.setVisibility(View.VISIBLE);
            layoutManualStop.setVisibility(View.GONE);
            selectedStop = null;
        });

        btnEnterManual.setOnClickListener(v -> {
            btnEnterManual.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(0xFF1976D2));
            btnEnterManual.setTextColor(0xFFFFFFFF);
            btnChooseStop.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
            btnChooseStop.setTextColor(0xFF1976D2);
            layoutStopsList.setVisibility(View.GONE);
            layoutManualStop.setVisibility(View.VISIBLE);
            selectedStop = null;
        });

        btnConfirmSelection.setOnClickListener(v -> submitRequest());

        if (tvViewInChargeDetails != null) {
            tvViewInChargeDetails.setOnClickListener(v -> {
                if (inChargeUid != null) {
                    new StaffDetailsBottomSheet(this, inChargeUid).show();
                } else {
                    Toast.makeText(this, "Details not available", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void showStartDatePicker() {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog picker = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    startDate = Calendar.getInstance();
                    startDate.set(year, month, dayOfMonth);
                    tvStartDate.setText(formatDate(startDate));
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH));
        picker.getDatePicker().setMinDate(System.currentTimeMillis());
        picker.show();
    }

    private void showEndDatePicker() {
        if (startDate == null) {
            toast("Please select start date first");
            return;
        }
        Calendar cal = (Calendar) startDate.clone();
        DatePickerDialog picker = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    endDate = Calendar.getInstance();
                    endDate.set(year, month, dayOfMonth);
                    tvEndDate.setText(formatDate(endDate));
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH));
        picker.getDatePicker().setMinDate(startDate.getTimeInMillis());
        picker.show();
    }

    private void loadStopsFromFirestore() {
        if (routeId == null || routeId.isEmpty()) {
            if (tvStopsHint != null)
                tvStopsHint.setText("No route found");
            tvFee.setText("Fee: N/A");
            return;
        }

        db.collection("routes")
                .document(routeId)
                .collection("stops")
                .get()
                .addOnSuccessListener(snapshot -> {

                    routeStops.clear();
                    if (layoutStopItems != null)
                        layoutStopItems.removeAllViews();

                    if (snapshot.isEmpty()) {
                        if (tvStopsHint != null)
                            tvStopsHint.setText("No stops found");
                        tvFee.setText("Fee: N/A");
                        return;
                    }

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        TempBusStop stop = new TempBusStop();
                        stop.stopName = safe(doc.getString("stop_name"));
                        stop.morningTime = safe(doc.getString("morning_time"));
                        stop.eveningTime = safe(doc.getString("evening_time"));
                        stop.stopOrder = safeInt(doc.get("stop_order"));
                        stop.semesterFee = safeInt(doc.get("semester_fee"));
                        stop.monthlyFee = Math.round(stop.semesterFee / 5f);
                        stop.weeklyFee = Math.round(stop.semesterFee / 22f);
                        stop.dailyFee = Math.round(stop.semesterFee / 110f);
                        routeStops.add(stop);
                    }

                    routeStops.sort((a, b) -> Integer.compare(a.stopOrder, b.stopOrder));

                    int minFee = Integer.MAX_VALUE, maxFee = 0;
                    for (TempBusStop s : routeStops) {
                        if (s.semesterFee > 0) {
                            minFee = Math.min(minFee, s.semesterFee);
                            maxFee = Math.max(maxFee, s.semesterFee);
                        }
                    }
                    if (minFee == Integer.MAX_VALUE) {
                        tvFee.setText("Fee: N/A");
                    } else if (minFee == maxFee) {
                        tvFee.setText("Semester Fee: ₹" + minFee);
                    } else {
                        tvFee.setText("Semester Fee: ₹" + minFee + " - ₹" + maxFee);
                    }

                    if (tvStopsHint != null)
                        tvStopsHint.setText("Select your pickup stop:");

                    for (TempBusStop stop : routeStops) {
                        View stopRow = getLayoutInflater()
                                .inflate(R.layout.item_stop_select, layoutStopItems, false);

                        TextView tvName = stopRow.findViewById(R.id.tvStopName);
                        TextView tvTime = stopRow.findViewById(R.id.tvStopTiming);
                        TextView tvFeeRow = stopRow.findViewById(R.id.tvStopFee);
                        android.widget.ImageView ivCheck = stopRow.findViewById(R.id.ivSelected);

                        tvName.setText(stop.stopName);
                        tvTime.setText("Morning: " + stop.morningTime + "  •  Evening: " + stop.eveningTime);
                        tvFeeRow.setText("Semester Fee: ₹" + stop.semesterFee
                                + "  |  Monthly: ₹" + stop.monthlyFee);

                        stopRow.setOnClickListener(v -> {
                            selectedStop = stop.stopName;

                            for (int i = 0; i < layoutStopItems.getChildCount(); i++) {
                                View row = layoutStopItems.getChildAt(i);
                                row.setBackgroundResource(R.drawable.input_bg);
                                android.widget.ImageView iv = row.findViewById(R.id.ivSelected);
                                if (iv != null)
                                    iv.setVisibility(View.GONE);
                            }

                            stopRow.setBackgroundResource(R.drawable.input_bg_selected);
                            if (ivCheck != null)
                                ivCheck.setVisibility(View.VISIBLE);
                            toast("Selected: " + stop.stopName);
                        });

                        layoutStopItems.addView(stopRow);
                    }
                })
                .addOnFailureListener(e -> {
                    if (tvStopsHint != null)
                        tvStopsHint.setText("Failed to load stops");
                    tvFee.setText("Fee: Error");
                });
    }

    private void submitRequest() {

        if (startDate == null || endDate == null) {
            toast("Please select service duration");
            return;
        }

        String reason = spinnerReason.getSelectedItem().toString();
        if (reason.equals("Choose a reason")) {
            toast("Please select a reason");
            return;
        }
        if (reason.equals("Other")) {
            String other = etOtherReason.getText().toString().trim();
            if (other.isEmpty()) {
                etOtherReason.setError("Please specify your reason");
                etOtherReason.requestFocus();
                return;
            }
            reason = other;
        }

        if (!cbAcceptTerms.isChecked()) {
            toast("Please accept terms and conditions");
            return;
        }

        if (uploadedImageUri == null) {
            toast("Please upload your ID card");
            return;
        }

        String stopToSave;
        if (layoutManualStop.getVisibility() == View.VISIBLE) {
            stopToSave = etManualStop.getText().toString().trim();
            if (stopToSave.isEmpty()) {
                etManualStop.setError("Please enter your pickup stop");
                return;
            }
        } else {
            stopToSave = selectedStop;
            if (stopToSave == null) {
                toast("Please select your pickup stop");
                return;
            }
        }

        if (routeId == null || routeId.isEmpty()) {
            toast("Invalid route");
            return;
        }

        // ✅ CHECK FOR EXISTING PENDING REQUEST
        btnConfirmSelection.setEnabled(false);
        checkForExistingPendingRequest(stopToSave, reason);
    }

    // ✅ Prevent duplicate requests
    private void checkForExistingPendingRequest(String stopToSave, String reason) {
        db.collection("temporary_bus_requests")
                .whereEqualTo("student_id", studentId)
                .whereEqualTo("route_id", routeId)
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        // ❌ Already has pending request for this route
                        btnConfirmSelection.setEnabled(true);
                        toast("You already have a pending request for this route. Please wait for approval.");
                    } else {
                        // ✅ No pending request - proceed
                        proceedWithSubmission(stopToSave, reason);
                    }
                })
                .addOnFailureListener(e -> {
                    btnConfirmSelection.setEnabled(true);
                    toast("Failed to check existing requests: " + e.getMessage());
                });
    }

    private void proceedWithSubmission(String stopToSave, String reason) {
        int selectedSemFee = 0;
        int selectedMonthFee = 0;
        for (TempBusStop s : routeStops) {
            if (s.stopName.equals(stopToSave)) {
                selectedSemFee = s.semesterFee;
                selectedMonthFee = s.monthlyFee;
                break;
            }
        }

        Map<String, Object> request = new HashMap<>();
        request.put("student_id", studentId);
        request.put("route_id", routeId);
        request.put("route_title", routeTitle);
        request.put("route_name", routeName);
        request.put("route_path", routePath);
        request.put("selected_stop", stopToSave);
        request.put("start_date", formatDate(startDate));
        request.put("end_date", formatDate(endDate));
        request.put("start_date_ms", startDate.getTimeInMillis());
        request.put("end_date_ms", endDate.getTimeInMillis());
        request.put("reason", reason);
        request.put("id_card_url", uploadedImageUri.toString());
        request.put("semester_fee", selectedSemFee);
        request.put("monthly_fee", selectedMonthFee);
        request.put("status", "PENDING");
        request.put("created_at", System.currentTimeMillis());

        db.collection("temporary_bus_requests")
                .add(request)
                .addOnSuccessListener(doc -> {
                    // ✅ Create notification
                    NotificationHelper.createNotification(
                            studentId,
                            "Temporary Bus Request Submitted",
                            "Your request for " + routeTitle + " has been submitted and is under review.",
                            "TEMP_BUS_PENDING");

                    showTopSuccessBar("Request Submitted",
                            "Temporary bus request sent for approval");

                    new android.os.Handler().postDelayed(() -> {
                        setResult(RESULT_OK);
                        finish();
                    }, 2000);
                })
                .addOnFailureListener(e -> {
                    btnConfirmSelection.setEnabled(true);
                    toast("Submission failed: " + e.getMessage());
                });
    }

    private void showUploadSuccess() {
        if (layoutUploadGallery != null)
            layoutUploadGallery.setVisibility(View.GONE);
        if (layoutUploadSuccess != null)
            layoutUploadSuccess.setVisibility(View.VISIBLE);
    }

    private void showTopSuccessBar(String title, String message) {
        View root = findViewById(android.R.id.content);
        View bar = getLayoutInflater().inflate(R.layout.top_success_bar, null);

        TextView tvTitle = bar.findViewById(R.id.tvTitle);
        TextView tvMessage = bar.findViewById(R.id.tvMessage);
        if (tvTitle != null)
            tvTitle.setText(title);
        if (tvMessage != null)
            tvMessage.setText(message);

        ((android.widget.FrameLayout) root).addView(bar);
        bar.setTranslationY(-300f);
        bar.animate().translationY(0).setDuration(300).start();

        bar.postDelayed(() -> bar.animate().translationY(-300f).setDuration(300)
                .withEndAction(() -> ((android.widget.FrameLayout) root).removeView(bar))
                .start(), 2500);
    }

    private String formatDate(Calendar cal) {
        return new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(cal.getTime());
    }

    private int safeInt(Object value) {
        if (value == null)
            return 0;
        if (value instanceof Number)
            return ((Number) value).intValue();
        if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }

    private String safe(String value) {
        return value != null ? value : "";
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}