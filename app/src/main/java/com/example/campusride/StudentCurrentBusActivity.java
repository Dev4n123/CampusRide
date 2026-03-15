package com.example.campusride;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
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

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class StudentCurrentBusActivity extends BaseStudentActivity {

    TextView tvRouteNumber, tvRouteName;
    TextView tvDriverName, tvDriverContact, tvBusInCharge;
    TextView tvPickupPoint, tvPickupTime;
    TextView tvDropPoint, tvDropTime;
    TextView tvNextDueDate, tvDaysRemaining, tvFeeAmount;
    TextView tvUrgentBadge, tvFeeWarningMsg, tvFeeTitle;
    TextView tvCancelPending;
    TextView tvInChargeContact, tvViewInChargeDetails;
    TextView tvViewDriverDetails;
    android.widget.ImageButton btnCallInCharge, btnEmailInCharge, btnCallDriver, btnEmailDriver;

    String inChargeUid = null;
    String driverUid = null;
    String inChargeEmail = null;
    String driverEmail = null;

    CardView cardInCharge, cardDriver;

    LinearLayout llFeeWarning;
    CardView cardFeeReminder;

    View btnTrack, btnRequestChange, btnCancelBus;
    View btnPayNow, btnPaymentHistory;

    View cancelNotification;

    FirebaseFirestore db;
    String routeId = null;
    String requestId = null;
    double feePerSixMonths = 0;
    String courseDuration = "Not set";
    int totalSemesters = 0;
    Date nextDueDate = null;

    private ListenerRegistration busListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_student_current_bus);
        setToolbarTitle("My Bus");
        highlightMenu(navDashboard);

        if (userId == null) {
            Toast.makeText(this, "Session expired.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        bindViews();
        setupActions();
        fetchStudentDuration();
        startBusListener();

        if (getIntent().getBooleanExtra("PAYMENT_SUCCESS", false)) {
            showPaymentSuccessBanner();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (busListener != null)
            busListener.remove();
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
        tvNextDueDate = findViewById(R.id.tvNextDueDate);
        tvDaysRemaining = findViewById(R.id.tvDaysRemaining);
        tvFeeAmount = findViewById(R.id.tvFeeAmount);
        tvUrgentBadge = findViewById(R.id.tvUrgentBadge);
        tvFeeWarningMsg = findViewById(R.id.tvFeeWarningMsg);
        tvFeeTitle = findViewById(R.id.tvFeeTitle);
        tvCancelPending = findViewById(R.id.tvCancelPending);
        llFeeWarning = findViewById(R.id.llFeeWarning);
        cardFeeReminder = findViewById(R.id.cardFeeReminder);

        btnTrack = findViewById(R.id.btnTrackLocation);
        btnRequestChange = findViewById(R.id.btnRequestChange);
        btnCancelBus = findViewById(R.id.btnCancelBus);
        btnPayNow = findViewById(R.id.btnPayNow);
        btnPaymentHistory = findViewById(R.id.btnPaymentHistory);
        cancelNotification = findViewById(R.id.cancelNotification);

        tvInChargeContact = findViewById(R.id.tvInChargeContact);
        tvViewInChargeDetails = findViewById(R.id.tvViewInChargeDetails);
        tvViewDriverDetails = findViewById(R.id.tvViewDriverDetails);
        cardInCharge = findViewById(R.id.cardInCharge);
        cardDriver = findViewById(R.id.cardDriver);

        btnCallInCharge = findViewById(R.id.btnCallInCharge);
        btnEmailInCharge = findViewById(R.id.btnEmailInCharge);
        btnCallDriver = findViewById(R.id.btnCallDriver);
        btnEmailDriver = findViewById(R.id.btnEmailDriver);

        applyEntryAnimation();
    }

    private void applyEntryAnimation() {
        View[] cards = {findViewById(R.id.ticketCard), findViewById(R.id.btnTrackLocation), 
                       cardInCharge, cardDriver, cardFeeReminder};
        for (int i = 0; i < cards.length; i++) {
            if (cards[i] != null) {
                cards[i].setTranslationY(100);
                cards[i].setAlpha(0);
                cards[i].animate().translationY(0).alpha(1).setDuration(500).setStartDelay(100L * i).start();
            }
        }

        // Action Buttons Animation
        android.view.animation.Animation scaleUp = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.btn_scale_up);
        View[] buttons = {btnCallInCharge, btnEmailInCharge, btnCallDriver, btnEmailDriver};
        for (int i = 0; i < buttons.length; i++) {
            if (buttons[i] != null) {
                buttons[i].startAnimation(scaleUp);
            }
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // REAL-TIME BUS LISTENER
    // ══════════════════════════════════════════════════════════════════
    private void startBusListener() {
        busListener = db.collection("bus_assignments")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("status", "ACTIVE")
                .limit(1)
                .addSnapshotListener((snap, err) -> {
                    if (err != null)
                        return;

                    if (snap == null || snap.isEmpty()) {
                        Toast.makeText(this,
                                "Your bus has been cancelled.",
                                Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }

                    DocumentSnapshot doc = snap.getDocuments().get(0);
                    String newRouteId = doc.getString("route_id");

                    // ✅ Detect route change
                    if (routeId != null && !routeId.equals(newRouteId)) {
                        Toast.makeText(this,
                                "✅ Your bus has been changed!",
                                Toast.LENGTH_LONG).show();
                    }

                    requestId = doc.getId();
                    routeId = newRouteId; // stores bus_number value e.g. "1"

                    // ✅ Read fields from bus_assignments
                    String busNumber = doc.getString("bus_number");
                    String routeName = doc.getString("route_name");
                    String stop = doc.getString("selected_stop");

                    tvRouteNumber.setText(busNumber != null ? busNumber : "--");
                    tvRouteName.setText(routeName != null ? routeName : "--");
                    tvPickupPoint.setText(stop != null ? stop : "--");
                    tvDropPoint.setText(stop != null ? stop : "--");

                    // Placeholders while fetching from routes
                    tvDriverName.setText("Loading...");
                    tvDriverContact.setText("Loading...");
                    tvBusInCharge.setText("Loading...");
                    tvInChargeContact.setText("--");
                    tvPickupTime.setText("--");
                    tvDropTime.setText("--");

                    Object feeObj = doc.get("fee");
                    if (feeObj instanceof Number)
                        feePerSixMonths = ((Number) feeObj).doubleValue();

                    loadFeeDetails(doc);
                    checkCancelPending();

                    // ✅ route_id stores bus_number value (e.g. "1"), NOT Firestore doc ID
                    // So we query routes by bus_number field to get the real document
                    if (busNumber != null) {
                        db.collection("routes")
                                .whereEqualTo("bus_number", busNumber)
                                .limit(1)
                                .get()
                                .addOnSuccessListener(routeSnap -> {
                                    if (!routeSnap.isEmpty()) {
                                        DocumentSnapshot routeDoc = routeSnap.getDocuments().get(0);

                                        String dNameRaw = routeDoc.getString("driver_name");
                                        if (dNameRaw == null || dNameRaw.isEmpty()) dNameRaw = routeDoc.getString("incharge_name");
                                        final String dName = dNameRaw;

                                        String dContactRaw = routeDoc.getString("driver_contact");
                                        if (dContactRaw == null || dContactRaw.isEmpty()) dContactRaw = routeDoc.getString("incharge_contact");
                                        final String dContact = dContactRaw;
                                        
                                        driverUid = routeDoc.getString("driver_id"); // Try to get UID if exists

                                        tvDriverName.setText(dName != null ? dName : "--");
                                        tvDriverContact.setText(dContact != null ? dContact : "--");
                                        // ✅ AGGRESSIVE LOOKUP: If driverUid is missing, try to find it via contact number or name
                                        if (driverUid == null && dName != null && !dName.equals("--")) {
                                            if (dContact != null && !dContact.isEmpty()) {
                                                db.collection("users")
                                                    .whereEqualTo("contact_no", dContact)
                                                    .limit(1)
                                                    .get()
                                                    .addOnSuccessListener(driverSearch -> {
                                                        if (!driverSearch.isEmpty()) {
                                                            DocumentSnapshot dDoc = driverSearch.getDocuments().get(0);
                                                            driverUid = dDoc.getId();
                                                            driverEmail = dDoc.getString("email");
                                                        } else {
                                                            db.collection("users").whereEqualTo("username", dName).limit(1).get()
                                                                .addOnSuccessListener(nameSearch -> {
                                                                    if (!nameSearch.isEmpty()) {
                                                                        DocumentSnapshot nDoc = nameSearch.getDocuments().get(0);
                                                                        driverUid = nDoc.getId();
                                                                        driverEmail = nDoc.getString("email");
                                                                    }
                                                                });
                                                        }
                                                    });
                                            } else {
                                                db.collection("users").whereEqualTo("username", dName).limit(1).get()
                                                    .addOnSuccessListener(nameSnap -> {
                                                        if (!nameSnap.isEmpty()) {
                                                            DocumentSnapshot nDoc = nameSnap.getDocuments().get(0);
                                                            driverUid = nDoc.getId();
                                                            driverEmail = nDoc.getString("email");
                                                        }
                                                    });
                                            }
                                        } else if (driverUid != null && !driverUid.isEmpty()) {
                                            // Fetch driver email if UID was already present
                                            db.collection("users").document(driverUid).get()
                                                .addOnSuccessListener(dDoc -> {
                                                    if (dDoc.exists()) driverEmail = dDoc.getString("email");
                                                });
                                        }

                                        if (tvViewDriverDetails != null) {
                                            tvViewDriverDetails.setVisibility(View.VISIBLE);
                                        }
                                        
                                        // ✅ Fetch In-Charge Details from bus_incharges collection
                                        db.collection("bus_incharges")
                                                .whereEqualTo("bus_number", busNumber)
                                                .limit(1)
                                                .get()
                                                .addOnSuccessListener(snapInCharge -> {
                                                    if (!snapInCharge.isEmpty()) {
                                                        DocumentSnapshot inDoc = snapInCharge.getDocuments().get(0);
                                                        inChargeUid = inDoc.getString("staff_id");
                                                        String icName = inDoc.getString("staff_name");
                                                        tvBusInCharge.setText(icName != null ? icName : "--");
                                                        
                                                        // Fetch contact from users collection
                                                        if (inChargeUid != null && !inChargeUid.isEmpty()) {
                                                            db.collection("users").document(inChargeUid).get()
                                                                    .addOnSuccessListener(staffUser -> {
                                                                        String ph = staffUser.getString("phone");
                                                                        if (ph == null) ph = staffUser.getString("contact_no");
                                                                        tvInChargeContact.setText(ph != null ? ph : "--");
                                                                        inChargeEmail = staffUser.getString("email");
                                                                        if (tvViewInChargeDetails != null) tvViewInChargeDetails.setVisibility(View.VISIBLE);
                                                                    });
                                                        } else {
                                                            tvInChargeContact.setText("--");
                                                            if (tvViewInChargeDetails != null) tvViewInChargeDetails.setVisibility(View.GONE);
                                                        }
                                                    } else {
                                                        tvBusInCharge.setText("--");
                                                        tvInChargeContact.setText("--");
                                                        inChargeUid = null;
                                                        if (tvViewInChargeDetails != null) tvViewInChargeDetails.setVisibility(View.GONE);
                                                    }
                                                });

                                        // ✅ Fetch stop timings using real Firestore doc ID
                                        if (stop != null && !stop.isEmpty()) {
                                            db.collection("routes")
                                                    .document(routeDoc.getId())
                                                    .collection("stops")
                                                    .whereEqualTo("stop_name", stop)
                                                    .limit(1)
                                                    .get()
                                                    .addOnSuccessListener(stopSnap -> {
                                                        if (!stopSnap.isEmpty()) {
                                                            DocumentSnapshot stopDoc = stopSnap.getDocuments().get(0);
                                                            String morning = stopDoc.getString("morning_time");
                                                            String evening = stopDoc.getString("evening_time");
                                                            tvPickupTime.setText(
                                                                    morning != null ? morning : "--");
                                                            tvDropTime.setText(
                                                                    evening != null ? evening : "--");
                                                        } else {
                                                            tvPickupTime.setText("--");
                                                            tvDropTime.setText("--");
                                                        }
                                                    })
                                                    .addOnFailureListener(e -> {
                                                        tvPickupTime.setText("--");
                                                        tvDropTime.setText("--");
                                                    });
                                        } else {
                                            tvPickupTime.setText("--");
                                            tvDropTime.setText("--");
                                        }

                                    } else {
                                        // No route doc found for this bus number
                                        tvDriverName.setText("--");
                                        tvDriverContact.setText("--");
                                        tvPickupTime.setText("--");
                                        tvDropTime.setText("--");
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    tvDriverName.setText("--");
                                    tvDriverContact.setText("--");
                                    tvPickupTime.setText("--");
                                    tvDropTime.setText("--");
                                });
                    }
                });
    }

    private void fetchStudentDuration() {
        db.collection("users").document(userId).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        courseDuration = doc.getString("course_duration");
                        if (courseDuration != null && courseDuration.contains(" ")) {
                            try {
                                String yearsStr = courseDuration.split(" ")[0];
                                int years = Integer.parseInt(yearsStr);
                                totalSemesters = years * 2;
                            } catch (Exception e) {
                                totalSemesters = 0;
                            }
                        }
                    }
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // FEE DETAILS
    // ══════════════════════════════════════════════════════════════════
    private void loadFeeDetails(DocumentSnapshot doc) {
        Timestamp lastPaidTs = doc.getTimestamp("last_paid_date");
        Timestamp joinedTs = doc.getTimestamp("timestamp");

        Calendar cal = Calendar.getInstance();
        if (lastPaidTs != null)
            cal.setTime(lastPaidTs.toDate());
        else if (joinedTs != null)
            cal.setTime(joinedTs.toDate());
        cal.add(Calendar.MONTH, 6);
        nextDueDate = cal.getTime();

        long diffDays = TimeUnit.MILLISECONDS.toDays(
                nextDueDate.getTime() - System.currentTimeMillis());

        SimpleDateFormat sdf = new SimpleDateFormat("MMMM d, yyyy", Locale.getDefault());
        tvNextDueDate.setText(sdf.format(nextDueDate));
        tvDaysRemaining.setText(String.valueOf(Math.max(diffDays, 0)));
        tvFeeAmount.setText(String.format(Locale.getDefault(), "%.0f", feePerSixMonths));

        // ✅ Calculate current semester
        if (totalSemesters > 0 && joinedTs != null) {
            long diffMillis = nextDueDate.getTime() - joinedTs.toDate().getTime();
            long diffMonths = diffMillis / (1000L * 60 * 60 * 24 * 30);
            int currentSem = (int) Math.ceil(diffMonths / 6.0);
            if (currentSem < 1)
                currentSem = 1;
            if (currentSem > totalSemesters)
                currentSem = totalSemesters;

            if (tvFeeTitle != null) {
                tvFeeTitle.setText("Bus Fees (Semester " + currentSem + " of " + totalSemesters + ")");
            }
        }

        if (diffDays > 10) {
            if (cardFeeReminder != null)
                cardFeeReminder.setCardBackgroundColor(Color.parseColor("#E8F5E9"));
            tvNextDueDate.setTextColor(Color.parseColor("#2E7D32"));
            tvDaysRemaining.setTextColor(Color.parseColor("#2E7D32"));
            if (tvFeeTitle != null)
                tvFeeTitle.setTextColor(Color.parseColor("#2E7D32"));
            tvUrgentBadge.setVisibility(View.GONE);
            llFeeWarning.setVisibility(View.GONE);
        } else if (diffDays >= 0) {
            if (cardFeeReminder != null)
                cardFeeReminder.setCardBackgroundColor(Color.parseColor("#FFEBEE"));
            tvNextDueDate.setTextColor(Color.parseColor("#D32F2F"));
            tvDaysRemaining.setTextColor(Color.parseColor("#D32F2F"));
            if (tvFeeTitle != null)
                tvFeeTitle.setTextColor(Color.parseColor("#C62828"));
            tvUrgentBadge.setVisibility(View.VISIBLE);
            tvUrgentBadge.setText("Urgent");
            llFeeWarning.setVisibility(View.VISIBLE);
            tvFeeWarningMsg.setText("Payment due soon! Please pay before "
                    + sdf.format(nextDueDate) + " to avoid service interruption.");
        } else {
            if (cardFeeReminder != null)
                cardFeeReminder.setCardBackgroundColor(Color.parseColor("#FFEBEE"));
            tvNextDueDate.setTextColor(Color.parseColor("#D32F2F"));
            tvDaysRemaining.setTextColor(Color.parseColor("#D32F2F"));
            if (tvFeeTitle != null)
                tvFeeTitle.setTextColor(Color.parseColor("#C62828"));
            tvUrgentBadge.setVisibility(View.VISIBLE);
            tvUrgentBadge.setText("Overdue");
            llFeeWarning.setVisibility(View.VISIBLE);
            tvFeeWarningMsg.setText("Your fee payment is overdue! Please pay immediately.");
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // CANCEL PENDING CHECK
    // ══════════════════════════════════════════════════════════════════
    private void checkCancelPending() {
        db.collection("cancel_requests")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(snap -> {
                    if (!snap.isEmpty()) {
                        btnCancelBus.setAlpha(0.4f);
                        btnCancelBus.setEnabled(false);
                        if (tvCancelPending != null)
                            tvCancelPending.setVisibility(View.VISIBLE);
                    } else {
                        btnCancelBus.setAlpha(1.0f);
                        btnCancelBus.setEnabled(true);
                        if (tvCancelPending != null)
                            tvCancelPending.setVisibility(View.GONE);
                    }
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // PAYMENT SUCCESS BANNER
    // ══════════════════════════════════════════════════════════════════
    private void showPaymentSuccessBanner() {
        View banner = findViewById(R.id.paymentSuccessBanner);
        if (banner != null) {
            banner.setVisibility(View.VISIBLE);
            View closeBtn = banner.findViewById(R.id.btnCloseBanner);
            if (closeBtn != null)
                closeBtn.setOnClickListener(v -> banner.setVisibility(View.GONE));
            banner.postDelayed(() -> banner.setVisibility(View.GONE), 5000);
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // BUTTON ACTIONS
    // ══════════════════════════════════════════════════════════════════
    private void setupActions() {
        if (tvViewInChargeDetails != null) {
            tvViewInChargeDetails.setOnClickListener(v -> {
                if (inChargeUid != null && !inChargeUid.isEmpty()) {
                    new StaffDetailsBottomSheet(this, inChargeUid).show();
                } else if (tvBusInCharge != null && !tvBusInCharge.getText().toString().equals("--")) {
                    new StaffDetailsBottomSheet(this, tvBusInCharge.getText().toString()).show();
                } else {
                    Toast.makeText(this, "In-Charge details not available", Toast.LENGTH_SHORT).show();
                }
            });
        }
        if (cardInCharge != null) {
            cardInCharge.setOnClickListener(v -> tvViewInChargeDetails.performClick());
        }

        if (tvViewDriverDetails != null) {
            tvViewDriverDetails.setOnClickListener(v -> {
                if (driverUid != null && !driverUid.isEmpty()) {
                    new StaffDetailsBottomSheet(this, driverUid).setDriverMode(true).show();
                } else if (tvDriverName != null && !tvDriverName.getText().toString().equals("--")) {
                    new StaffDetailsBottomSheet(this, tvDriverName.getText().toString()).setDriverMode(true).show();
                } else {
                    Toast.makeText(this, "Driver details search starting...", Toast.LENGTH_SHORT).show();
                    if (tvDriverContact != null && !tvDriverContact.getText().toString().equals("--")) {
                        new StaffDetailsBottomSheet(this, tvDriverContact.getText().toString()).setDriverMode(true).show();
                    } else {
                        Toast.makeText(this, "Driver details not available", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }
        if (cardDriver != null) {
            cardDriver.setOnClickListener(v -> tvViewDriverDetails.performClick());
        }

        btnTrack.setOnClickListener(v -> {
            // ✅ busNumber is displayed in tvRouteNumber (e.g. "1")
            // This matches the Firestore bus_locations document ID
            String busNum = tvRouteNumber.getText().toString().trim();
            String route = tvRouteName.getText().toString().trim();

            if (busNum.isEmpty() || "--".equals(busNum)) {
                Toast.makeText(this,
                        "Bus information is still loading.",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            Intent trackIntent = new Intent(this, BusTrackingActivity.class);
            trackIntent.putExtra("BUS_NUMBER", busNum); // ✅ "1" matches doc ID in bus_locations
            trackIntent.putExtra("ROUTE_NAME", route);
            trackIntent.putExtra("USER_ID", userId);
            startActivity(trackIntent);
        });

        btnRequestChange.setOnClickListener(v -> {
            if (routeId == null)
                return;
            Intent intent = new Intent(this, BusChangeRequestActivity.class);
            intent.putExtra("USER_ID", userId);
            startActivity(intent);
        });

        btnCancelBus.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Cancel Bus")
                .setMessage("Are you sure? This will be sent to admin for approval.")
                .setPositiveButton("Yes, Cancel", (d, w) -> submitCancelRequest())
                .setNegativeButton("No", null)
                .show());

        btnPayNow.setOnClickListener(v -> launchPayment());

        btnPaymentHistory.setOnClickListener(v -> {
            Intent intent = new Intent(this, PaymentHistoryActivity.class);
            intent.putExtra("USER_ID", userId);
            startActivity(intent);
        });

        // Staff Action Buttons
        if (btnCallInCharge != null) btnCallInCharge.setOnClickListener(v -> handleCall(tvInChargeContact.getText().toString()));
        if (btnEmailInCharge != null) btnEmailInCharge.setOnClickListener(v -> handleEmail(inChargeEmail));
        if (btnCallDriver != null) btnCallDriver.setOnClickListener(v -> handleCall(tvDriverContact.getText().toString()));
        if (btnEmailDriver != null) btnEmailDriver.setOnClickListener(v -> handleEmail(driverEmail));
    }

    private void handleCall(String phone) {
        if (phone == null || phone.isEmpty() || "--".equals(phone)) {
            Toast.makeText(this, "Phone not available", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + phone));
        startActivity(intent);
    }

    private void handleEmail(String email) {
        if (email == null || email.isEmpty()) {
            Toast.makeText(this, "Email not available", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(android.net.Uri.parse("mailto:" + email));
        intent.putExtra(Intent.EXTRA_SUBJECT, "Student Query - CampusRide");
        startActivity(Intent.createChooser(intent, "Choose Email App"));
    }

    private void launchPayment() {
        Intent intent = new Intent(this, PaymentActivity.class);
        intent.putExtra("AMOUNT", feePerSixMonths);
        intent.putExtra("STUDENT_ID", userId);
        intent.putExtra("REQUEST_ID", requestId);
        intent.putExtra("ROUTE_ID", routeId);
        startActivity(intent);
    }

    // ══════════════════════════════════════════════════════════════════
    // SUBMIT CANCEL REQUEST
    // ══════════════════════════════════════════════════════════════════
    private void submitCancelRequest() {
        if (requestId == null)
            return;
        Map<String, Object> req = new HashMap<>();
        req.put("student_id", userId);
        req.put("request_id", requestId);
        req.put("route_id", routeId);
        req.put("status", "PENDING");
        req.put("requested_at", Timestamp.now());

        db.collection("cancel_requests").add(req)
                .addOnSuccessListener(r -> {
                    if (cancelNotification != null) {
                        cancelNotification.setVisibility(View.VISIBLE);
                        View closeBtn = cancelNotification.findViewById(R.id.btnClose);
                        if (closeBtn != null)
                            closeBtn.setOnClickListener(v -> cancelNotification.setVisibility(View.GONE));
                        cancelNotification.postDelayed(() -> cancelNotification.setVisibility(View.GONE), 4000);
                    }
                    btnCancelBus.setAlpha(0.4f);
                    btnCancelBus.setEnabled(false);
                    if (tvCancelPending != null)
                        tvCancelPending.setVisibility(View.VISIBLE);
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
    }
}