package com.example.campusride;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.cardview.widget.CardView;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class StudentCurrentTempBusActivity extends BaseStudentActivity {

    TextView tvRouteNumber, tvRouteName;
    TextView tvDriverName, tvDriverContact, tvBusInCharge;
    TextView tvPickupPoint, tvPickupTime;
    TextView tvDropPoint, tvDropTime;
    TextView tvStartDate, tvEndDate;
    TextView tvTotalDays, tvDaysRemaining;
    TextView tvFeeAmount, tvDailyRate, tvDaysUsed;
    TextView tvNextDueDate, tvDaysToPay;
    TextView tvUrgentBadge, tvFeeWarningMsg, tvFeeTitle, tvInChargeContact, tvViewInChargeDetails;
    TextView tvCancelPending;
    LinearLayout llFeeWarning, btnPayNow;
    CardView cardFeeReminder;
    LinearLayout btnTrackLocation;
    LinearLayout btnCancelRequest;

    FirebaseFirestore db;

    String routeId = null;
    String requestId = null;
    String busNum = null; // ✅ actual bus number for tracking
    String studentStop = null;
    String inChargeUid = null;

    Date startDate = null;
    Date endDate = null;
    int dailyFee = 0;

    boolean isPaid = false;
    long totalFeeAmount = 0;

    private ListenerRegistration cancelApprovalListener;

    // ✅ Track if cancellation was already processed
    // so we don't re-trigger on rotation or resume
    private boolean cancellationAlreadyHandled = false;

    private static final int FINE_PER_DAY = 50;

    private final SimpleDateFormat[] parsers = {
            new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()),
            new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()),
            new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()),
            new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()),
            new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()),
    };

    private final SimpleDateFormat displaySdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    // ══════════════════════════════════════════════════════════════════
    // LIFECYCLE
    // ══════════════════════════════════════════════════════════════════

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_student_current_temp_bus);
        setToolbarTitle("My Temporary Bus");
        highlightMenu(navTemporaryBus);

        if (userId == null) {
            Toast.makeText(this, "Session expired.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        bindViews();
        setupActions();
        loadTempBusDetails();

        // ✅ Start listener AFTER checking current state first
        checkCancellationStatusThenListen();

        if (getIntent().getBooleanExtra("PAYMENT_SUCCESS", false)) {
            showPaymentSuccessBanner();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        loadTempBusDetails();
        if (intent.getBooleanExtra("PAYMENT_SUCCESS", false)) {
            showPaymentSuccessBanner();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cancelApprovalListener != null)
            cancelApprovalListener.remove();
    }

    // ══════════════════════════════════════════════════════════════════
    // ✅ FIXED: Check existing cancellation state FIRST (one-time get),
    // then start real-time listener only for NEW changes.
    // This prevents the toast firing on every login.
    // ══════════════════════════════════════════════════════════════════

    private void checkCancellationStatusThenListen() {
        // Step 1: one-time get to see if cancellation was ALREADY approved
        // before we attach the real-time listener
        db.collection("temp_bus_cancel_requests")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("status", "APPROVED")
                .get()
                .addOnSuccessListener(existingSnap -> {
                    if (!existingSnap.isEmpty()) {
                        // ✅ Cancellation was already approved previously —
                        // the temp bus request's status should be CANCELLED.
                        // loadTempBusDetails() will find no APPROVED temp bus
                        // and call finish() automatically. Mark as handled.
                        cancellationAlreadyHandled = true;
                    }
                    // Step 2: Now start real-time listener
                    // It will only fire on NEW changes since we already
                    // know the current state
                    startCancelApprovalListener();
                })
                .addOnFailureListener(e -> startCancelApprovalListener());
    }

    private void startCancelApprovalListener() {
        // ✅ Skip first snapshot — it always fires immediately with
        // current Firestore state, causing false toast on login
        final boolean[] isFirstSnapshot = { true };

        cancelApprovalListener = db.collection("temp_bus_cancel_requests")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("status", "APPROVED")
                .addSnapshotListener((snap, err) -> {
                    if (err != null)
                        return;

                    // ✅ Always skip first emission
                    if (isFirstSnapshot[0]) {
                        isFirstSnapshot[0] = false;
                        return;
                    }

                    // ✅ Only react if not already handled
                    if (cancellationAlreadyHandled)
                        return;

                    if (snap != null && !snap.isEmpty()) {
                        cancellationAlreadyHandled = true;
                        Toast.makeText(this,
                                "Your temporary bus cancellation has been approved.",
                                Toast.LENGTH_LONG).show();

                        // ✅ Update the temp bus request status to CANCELLED
                        // so next login doesn't find an APPROVED temp bus
                        if (requestId != null) {
                            db.collection("temporary_bus_requests")
                                    .document(requestId)
                                    .update("status", "CANCELLED")
                                    .addOnCompleteListener(task -> goToNormalDashboard());
                        } else {
                            goToNormalDashboard();
                        }
                    }
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // BIND VIEWS
    // ══════════════════════════════════════════════════════════════════

    private void bindViews() {
        tvRouteNumber = findViewById(R.id.tvRouteNumber);
        tvRouteName = findViewById(R.id.tvRouteName);
        tvDriverName = findViewById(R.id.tvDriverName);
        tvDriverContact = findViewById(R.id.tvDriverContact);
        tvBusInCharge = findViewById(R.id.tvBusInCharge);
        tvPickupPoint = findViewById(R.id.tvPickupPoint);
        tvPickupTime = findViewById(R.id.tvPickupTime);
        tvDropPoint = findViewById(R.id.tvDropPoint);
        tvDropTime = findViewById(R.id.tvDropTime);
        tvStartDate = findViewById(R.id.tvStartDate);
        tvEndDate = findViewById(R.id.tvEndDate);
        tvTotalDays = findViewById(R.id.tvTotalDays);
        tvDaysRemaining = findViewById(R.id.tvDaysRemaining);
        tvFeeAmount = findViewById(R.id.tvFeeAmount);
        tvDailyRate = findViewById(R.id.tvDailyRate);
        tvDaysUsed = findViewById(R.id.tvDaysUsed);
        tvNextDueDate = findViewById(R.id.tvNextDueDate);
        tvDaysToPay = findViewById(R.id.tvDaysToPay);
        tvUrgentBadge = findViewById(R.id.tvUrgentBadge);
        tvFeeWarningMsg = findViewById(R.id.tvFeeWarningMsg);
        tvFeeTitle = findViewById(R.id.tvFeeTitle);
        tvCancelPending = findViewById(R.id.tvCancelPending);
        tvInChargeContact = findViewById(R.id.tvInChargeContact);
        tvViewInChargeDetails = findViewById(R.id.tvViewInChargeDetails);
        llFeeWarning = findViewById(R.id.llFeeWarning);
        cardFeeReminder = findViewById(R.id.cardFeeReminder);
        btnPayNow = findViewById(R.id.btnPayNow);
        btnTrackLocation = findViewById(R.id.btnTrackLocation);
        btnCancelRequest = findViewById(R.id.btnCancelRequest);
    }

    // ══════════════════════════════════════════════════════════════════
    // ACTIONS
    // ══════════════════════════════════════════════════════════════════

    private void setupActions() {
        if (btnTrackLocation != null)
            btnTrackLocation.setOnClickListener(v -> {
                if (busNum == null || busNum.isEmpty()) {
                    Toast.makeText(this, "Bus information still loading...", Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent intent = new Intent(this, BusTrackingActivity.class);
                intent.putExtra("BUS_NUMBER", busNum);
                intent.putExtra("ROUTE_NAME", tvRouteName.getText().toString());
                intent.putExtra("USER_ID", userId);
                startActivity(intent);
            });

        if (btnPayNow != null)
            btnPayNow.setOnClickListener(v -> launchPayment());

        if (btnCancelRequest != null)
            btnCancelRequest.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Cancel Temporary Bus")
                    .setMessage(
                            "Are you sure you want to cancel your temporary bus? This will be sent to admin for approval.")
                    .setPositiveButton("Yes, Cancel", (d, w) -> submitCancelRequest())
                    .setNegativeButton("No", null)
                    .show());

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

    // ══════════════════════════════════════════════════════════════════
    // LOAD TEMP BUS DETAILS
    // ══════════════════════════════════════════════════════════════════

    private void loadTempBusDetails() {
        db.collection("temporary_bus_requests")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("status", "APPROVED")
                .limit(1)
                .get()
                .addOnSuccessListener(snap -> {
                    if (snap.isEmpty()) {
                        // ✅ No approved temp bus — silently go back
                        // Don't show toast here, it confuses the user
                        finish();
                        return;
                    }

                    DocumentSnapshot doc = snap.getDocuments().get(0);
                    requestId = doc.getId();
                    routeId = doc.getString("route_id");
                    studentStop = doc.getString("selected_stop");

                    Boolean paid = doc.getBoolean("is_paid");
                    isPaid = paid != null && paid;

                    tvRouteNumber.setText(nvl(doc.getString("route_title"), "--"));
                    tvRouteName.setText(nvl(doc.getString("route_name"), "--"));
                    tvPickupPoint.setText(nvl(studentStop, "--"));
                    tvDropPoint.setText(nvl(studentStop, "--"));

                    startDate = parseDate(doc, "start_date", "start_date_ms");
                    endDate = parseDate(doc, "end_date", "end_date_ms");

                    tvStartDate.setText(startDate != null
                            ? displaySdf.format(startDate)
                            : "--");
                    tvEndDate.setText(endDate != null
                            ? displaySdf.format(endDate)
                            : "--");

                    populateDurationCard();

                    // Auto-complete if service period ended
                    if (endDate != null) {
                        long endMs = stripTime(endDate);
                        long todayMs = stripTime(new Date());
                        if (todayMs > endMs) {
                            db.collection("temporary_bus_requests")
                                    .document(requestId)
                                    .update("status", "COMPLETED")
                                    .addOnCompleteListener(task -> {
                                        Toast.makeText(this,
                                                "Your temporary bus service has ended.",
                                                Toast.LENGTH_LONG).show();
                                        goToNormalDashboard();
                                    });
                            return;
                        }
                    }

                    checkCancelPending();
                    if (routeId != null)
                        loadRouteDetails();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Error: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
    }

    // ══════════════════════════════════════════════════════════════════
    // CANCEL REQUEST
    // ══════════════════════════════════════════════════════════════════

    private void checkCancelPending() {
        db.collection("temp_bus_cancel_requests")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(snap -> {
                    if (!snap.isEmpty()) {
                        if (btnCancelRequest != null) {
                            btnCancelRequest.setAlpha(0.4f);
                            btnCancelRequest.setEnabled(false);
                        }
                        if (tvCancelPending != null)
                            tvCancelPending.setVisibility(View.VISIBLE);
                    } else {
                        if (btnCancelRequest != null) {
                            btnCancelRequest.setAlpha(1.0f);
                            btnCancelRequest.setEnabled(true);
                        }
                        if (tvCancelPending != null)
                            tvCancelPending.setVisibility(View.GONE);
                    }
                });
    }

    private void submitCancelRequest() {
        if (requestId == null)
            return;

        Map<String, Object> req = new HashMap<>();
        req.put("student_id", userId);
        req.put("request_id", requestId);
        req.put("route_id", routeId);
        req.put("status", "PENDING");
        req.put("requested_at", Timestamp.now());

        db.collection("temp_bus_cancel_requests").add(req)
                .addOnSuccessListener(ref -> {
                    Toast.makeText(this,
                            "Cancellation request submitted. Awaiting admin approval.",
                            Toast.LENGTH_LONG).show();
                    if (btnCancelRequest != null) {
                        btnCancelRequest.setAlpha(0.4f);
                        btnCancelRequest.setEnabled(false);
                    }
                    if (tvCancelPending != null)
                        tvCancelPending.setVisibility(View.VISIBLE);
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
    }

    // ══════════════════════════════════════════════════════════════════
    // PAYMENT
    // ══════════════════════════════════════════════════════════════════

    private void launchPayment() {
        if (totalFeeAmount <= 0) {
            Toast.makeText(this, "Fee not calculated yet.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, PaymentActivity.class);
        intent.putExtra("AMOUNT", (double) totalFeeAmount);
        intent.putExtra("STUDENT_ID", userId);
        intent.putExtra("REQUEST_ID", requestId);
        intent.putExtra("ROUTE_ID", routeId);
        intent.putExtra("IS_TEMP_BUS", true);
        startActivity(intent);
    }

    private void showPaymentSuccessBanner() {
        View banner = findViewById(R.id.paymentSuccessBanner);
        if (banner != null) {
            banner.setVisibility(View.VISIBLE);
            View closeBtn = banner.findViewById(R.id.btnCloseBanner);
            if (closeBtn != null)
                closeBtn.setOnClickListener(v -> banner.setVisibility(View.GONE));
            banner.postDelayed(() -> banner.setVisibility(View.GONE), 5000);
        }
        loadTempBusDetails();
    }

    // ══════════════════════════════════════════════════════════════════
    // PARSE DATE
    // ══════════════════════════════════════════════════════════════════

    private Date parseDate(DocumentSnapshot doc,
            String stringField, String msField) {
        try {
            Object raw = doc.get(stringField);
            if (raw instanceof com.google.firebase.Timestamp)
                return ((com.google.firebase.Timestamp) raw).toDate();

            Long ms = doc.getLong(msField);
            if (ms != null && ms > 0)
                return new Date(ms);

            String str = (raw instanceof String) ? (String) raw : null;
            if (str != null && !str.isEmpty()) {
                for (SimpleDateFormat fmt : parsers) {
                    try {
                        fmt.setLenient(false);
                        return fmt.parse(str);
                    } catch (ParseException ignored) {
                    }
                }
            }
        } catch (Exception e) {
            android.util.Log.e("TempBus",
                    "parseDate error for '" + stringField
                            + "': " + e.getMessage());
        }
        return null;
    }

    // ══════════════════════════════════════════════════════════════════
    // ROUTE & STOP DETAILS
    // ══════════════════════════════════════════════════════════════════

    private void loadRouteDetails() {
        db.collection("routes").document(routeId).get()
                .addOnSuccessListener(route -> {
                    String dName = route.getString("driver_name");
                    if (dName == null || dName.isEmpty())
                        dName = route.getString("incharge_name");
                    String dContact = route.getString("driver_contact");
                    if (dContact == null || dContact.isEmpty())
                        dContact = route.getString("incharge_contact");

                    busNum = route.getString("bus_number"); // ✅ Set bus number for tracking

                    tvDriverName.setText(nvl(dName, "--"));
                    tvDriverContact.setText(nvl(dContact, "--"));
                    tvBusInCharge.setText(nvl(route.getString("bus_incharge"), "--"));

                    if (busNum != null) {
                        db.collection("bus_incharges")
                                .whereEqualTo("bus_number", busNum)
                                .limit(1)
                                .get()
                                .addOnSuccessListener(snap -> {
                                    if (!snap.isEmpty()) {
                                        DocumentSnapshot inDoc = snap.getDocuments().get(0);
                                        inChargeUid = inDoc.getString("staff_id");
                                        String icName = inDoc.getString("staff_name");
                                        if (icName != null) tvBusInCharge.setText(icName);

                                        if (inChargeUid != null) {
                                            db.collection("users").document(inChargeUid).get()
                                                    .addOnSuccessListener(staffUser -> {
                                                        String ph = staffUser.getString("phone");
                                                        if (ph == null) ph = staffUser.getString("contact_no");
                                                        if (tvInChargeContact != null) tvInChargeContact.setText(ph != null ? ph : "--");
                                                    });
                                        }
                                    } else {
                                        if (tvInChargeContact != null) tvInChargeContact.setText("--");
                                        if (tvViewInChargeDetails != null) tvViewInChargeDetails.setVisibility(View.GONE);
                                    }
                                });
                    }

                    loadStopDetails();
                })
                .addOnFailureListener(e -> loadStopDetails());
    }

    private void loadStopDetails() {
        if (routeId == null || studentStop == null)
            return;

        db.collection("routes").document(routeId)
                .collection("stops")
                .whereEqualTo("stop_name", studentStop)
                .limit(1)
                .get()
                .addOnSuccessListener(snap -> {
                    if (!snap.isEmpty()) {
                        DocumentSnapshot stopDoc = snap.getDocuments().get(0);
                        tvPickupTime.setText(
                                nvl(stopDoc.getString("morning_time"), "--"));
                        tvDropTime.setText(
                                nvl(stopDoc.getString("evening_time"), "--"));

                        Object dailyObj = stopDoc.get("daily_fee");
                        if (dailyObj instanceof Number) {
                            dailyFee = ((Number) dailyObj).intValue();
                        } else {
                            Object semObj = stopDoc.get("semester_fee");
                            if (semObj instanceof Number)
                                dailyFee = Math.round(
                                        ((Number) semObj).intValue() / 110f);
                        }
                    } else {
                        tvPickupTime.setText("--");
                        tvDropTime.setText("--");
                    }
                    populateFeeCard();
                })
                .addOnFailureListener(e -> {
                    tvPickupTime.setText("--");
                    tvDropTime.setText("--");
                    populateFeeCard();
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // DURATION CARD
    // ══════════════════════════════════════════════════════════════════

    private void populateDurationCard() {
        if (startDate == null || endDate == null) {
            tvTotalDays.setText("--");
            tvDaysRemaining.setText("--");
            return;
        }

        long startMs = stripTime(startDate);
        long endMs = stripTime(endDate);
        long todayMs = stripTime(new Date());
        long totalDays = TimeUnit.MILLISECONDS.toDays(endMs - startMs) + 1;
        tvTotalDays.setText(String.valueOf(totalDays));

        if (todayMs < startMs) {
            long daysToStart = TimeUnit.MILLISECONDS.toDays(startMs - todayMs);
            tvDaysRemaining.setText("Starts in " + daysToStart
                    + " day" + (daysToStart == 1 ? "" : "s"));
            tvDaysRemaining.setTextColor(
                    android.graphics.Color.parseColor("#1976D2"));
        } else if (todayMs <= endMs) {
            long daysRemaining = TimeUnit.MILLISECONDS.toDays(endMs - todayMs);
            tvDaysRemaining.setText(String.valueOf(daysRemaining));
            tvDaysRemaining.setTextColor(daysRemaining <= 3
                    ? android.graphics.Color.parseColor("#D32F2F")
                    : android.graphics.Color.parseColor("#1976D2"));
        } else {
            tvDaysRemaining.setText("0");
            tvDaysRemaining.setTextColor(
                    android.graphics.Color.parseColor("#D32F2F"));
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // FEE CARD
    // ══════════════════════════════════════════════════════════════════

    private void populateFeeCard() {
        if (startDate == null || endDate == null)
            return;

        if (isPaid) {
            if (cardFeeReminder != null)
                cardFeeReminder.setVisibility(View.GONE);
            if (btnPayNow != null)
                btnPayNow.setVisibility(View.GONE);
            return;
        }

        long startMs = stripTime(startDate);
        long endMs = stripTime(endDate);
        long todayMs = stripTime(new Date());
        long totalDays = TimeUnit.MILLISECONDS.toDays(endMs - startMs) + 1;
        totalFeeAmount = (long) dailyFee * totalDays;
        long daysToPay = TimeUnit.MILLISECONDS.toDays(endMs - todayMs);

        tvFeeAmount.setText("₹" + totalFeeAmount);
        tvNextDueDate.setText(displaySdf.format(endDate));
        tvDaysToPay.setText(daysToPay >= 0
                ? String.valueOf(daysToPay)
                : "0");

        if (daysToPay > 3) {
            setFeeCardColor("#E8F5E9", "#2E7D32");
            tvUrgentBadge.setVisibility(View.GONE);
            llFeeWarning.setVisibility(View.GONE);
        } else if (daysToPay >= 0) {
            setFeeCardColor("#FFEBEE", "#C62828");
            tvUrgentBadge.setVisibility(View.VISIBLE);
            tvUrgentBadge.setText("Urgent");
            llFeeWarning.setVisibility(View.VISIBLE);
            tvFeeWarningMsg.setText("⚠ Pay before "
                    + displaySdf.format(endDate)
                    + " to avoid a fine of ₹" + FINE_PER_DAY + "/day.");
        } else {
            long overdueDays = Math.abs(daysToPay);
            long fineAmount = overdueDays * FINE_PER_DAY;
            long totalWithFine = totalFeeAmount + fineAmount;
            totalFeeAmount = totalWithFine;

            setFeeCardColor("#FFEBEE", "#C62828");
            tvFeeAmount.setText("₹" + totalWithFine
                    + " (incl. ₹" + fineAmount + " fine)");
            tvUrgentBadge.setVisibility(View.VISIBLE);
            tvUrgentBadge.setText("Overdue");
            llFeeWarning.setVisibility(View.VISIBLE);
            tvFeeWarningMsg.setText("⚠ Overdue by " + overdueDays
                    + " day(s)! Fine: ₹" + FINE_PER_DAY
                    + "/day. Total: ₹" + totalWithFine);
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // HELPERS
    // ══════════════════════════════════════════════════════════════════

    private void goToNormalDashboard() {
        Intent intent = new Intent(this, StudentDashboardActivity.class);
        intent.putExtra("USER_ID", userId);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private long stripTime(Date date) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(date);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private void setFeeCardColor(String bgHex, String textHex) {
        int bg = android.graphics.Color.parseColor(bgHex);
        int text = android.graphics.Color.parseColor(textHex);
        if (cardFeeReminder != null)
            cardFeeReminder.setCardBackgroundColor(bg);
        if (tvFeeTitle != null)
            tvFeeTitle.setTextColor(text);
        tvFeeAmount.setTextColor(text);
        tvNextDueDate.setTextColor(text);
        tvDaysToPay.setTextColor(text);
    }

    private String nvl(String val, String fallback) {
        return (val != null && !val.isEmpty()) ? val : fallback;
    }
}