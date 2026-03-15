package com.example.campusride;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.widget.NestedScrollView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;

public class ParentBusDetailsActivity extends BaseParentActivity {

    private TextView tvBusNumber, tvRouteName, tvStopPoint, tvDriverName, tvDriverPhone, tvBusInCharge, tvInChargeContact, tvViewInChargeDetails, tvViewDriverDetails;
    private android.widget.ImageButton btnCallInCharge, btnEmailInCharge, btnCallDriver, btnEmailDriver;
    private com.google.android.material.card.MaterialCardView cardInCharge, cardDriver;
    private ProgressBar progressBar;
    private NestedScrollView scrollBusDetails;
    private LinearLayout layoutDriver, layoutNoBus;
    private View cardBus;
    private String inChargeUid = null;
    private String driverUid = null;
    private String inChargeEmail = null;
    private String driverEmail = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_parent_bus_details);
        setToolbarTitle("Bus & Driver Details");
        highlightMenu(navBusDetails);

        if (studentId == null || studentId.isEmpty()) {
            Toast.makeText(this, "Student link not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        bindViews();
        loadBusData();
    }

    private void bindViews() {
        tvBusNumber = findViewById(R.id.tvBusNumber);
        tvRouteName = findViewById(R.id.tvRouteName);
        tvStopPoint = findViewById(R.id.tvStopPoint);
        tvDriverName = findViewById(R.id.tvDriverName);
        tvDriverPhone = findViewById(R.id.tvDriverPhone);
        tvBusInCharge = findViewById(R.id.tvBusInCharge);
        tvInChargeContact = findViewById(R.id.tvInChargeContact);
        btnCallDriver = findViewById(R.id.btnCallDriver);
        tvViewInChargeDetails = findViewById(R.id.tvViewInChargeDetails);
        tvViewDriverDetails = findViewById(R.id.tvViewDriverDetails);

        progressBar = findViewById(R.id.progressBar);
        scrollBusDetails = findViewById(R.id.scrollBusDetails);
        layoutDriver = findViewById(R.id.layoutDriver);
        layoutNoBus = findViewById(R.id.layoutNoBus);
        cardBus = findViewById(R.id.cardBus);

        btnCallInCharge = findViewById(R.id.btnCallInCharge);
        btnEmailInCharge = findViewById(R.id.btnEmailInCharge);
        btnCallDriver = findViewById(R.id.btnCallDriver);
        btnEmailDriver = findViewById(R.id.btnEmailDriver);
        cardInCharge = findViewById(R.id.cardInCharge);
        cardDriver = findViewById(R.id.cardDriver);

        btnCallDriver.setOnClickListener(v -> {
            String ph = tvDriverPhone.getText().toString();
            if (ph.contains("X") || ph.isEmpty() || ph.equals("N/A"))
                return;
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + ph)));
        });

        if (tvViewInChargeDetails != null) {
            tvViewInChargeDetails.setOnClickListener(v -> {
                if (inChargeUid != null && !inChargeUid.isEmpty()) {
                    new StaffDetailsBottomSheet(this, inChargeUid).show();
                } else if (tvBusInCharge != null && !tvBusInCharge.getText().toString().equals("Not Assigned") && !tvBusInCharge.getText().toString().isEmpty()) {
                    new StaffDetailsBottomSheet(this, tvBusInCharge.getText().toString()).show();
                } else {
                    Toast.makeText(this, "In-Charge details not available", Toast.LENGTH_SHORT).show();
                }
            });
        }

        if (tvViewDriverDetails != null) {
            tvViewDriverDetails.setOnClickListener(v -> {
                if (driverUid != null && !driverUid.isEmpty()) {
                    new StaffDetailsBottomSheet(this, driverUid).setDriverMode(true).show();
                } else if (tvDriverName != null && !tvDriverName.getText().toString().equals("Not Assigned") && !tvDriverName.getText().toString().isEmpty()) {
                    new StaffDetailsBottomSheet(this, tvDriverName.getText().toString()).setDriverMode(true).show();
                } else {
                    Toast.makeText(this, "Driver details not available", Toast.LENGTH_SHORT).show();
                }
            });
        }

        if (cardInCharge != null) cardInCharge.setOnClickListener(v -> tvViewInChargeDetails.performClick());
        if (cardDriver != null) cardDriver.setOnClickListener(v -> tvViewDriverDetails.performClick());

        if (btnCallInCharge != null) btnCallInCharge.setOnClickListener(v -> handleCall(tvInChargeContact.getText().toString()));
        if (btnEmailInCharge != null) btnEmailInCharge.setOnClickListener(v -> handleEmail(inChargeEmail));
        if (btnCallDriver != null) btnCallDriver.setOnClickListener(v -> handleCall(tvDriverPhone.getText().toString()));
        if (btnEmailDriver != null) btnEmailDriver.setOnClickListener(v -> handleEmail(driverEmail));
    }

    private void handleCall(String phone) {
        if (phone == null || phone.isEmpty() || "--".equals(phone) || "N/A".equals(phone)) {
            Toast.makeText(this, "Phone not available", Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone)));
    }

    private void handleEmail(String email) {
        if (email == null || email.isEmpty()) {
            Toast.makeText(this, "Email not available", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("mailto:" + email));
        intent.putExtra(Intent.EXTRA_SUBJECT, "Parent Query - CampusRide");
        startActivity(Intent.createChooser(intent, "Choose Email App"));
    }

    private void loadBusData() {
        progressBar.setVisibility(View.VISIBLE);
        scrollBusDetails.setVisibility(View.GONE);

        FirebaseFirestore.getInstance().collection("bus_assignments")
                .whereEqualTo("student_id", studentId)
                .whereEqualTo("status", "ACTIVE")
                .limit(1)
                .get()
                .addOnSuccessListener(snap -> {
                    if (snap != null && !snap.isEmpty()) {
                        DocumentSnapshot doc = snap.getDocuments().get(0);
                        populateUI(doc, false);
                    } else {
                        checkTemporaryBus();
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Failed to load bus data", Toast.LENGTH_SHORT).show();
                });
    }

    private void checkTemporaryBus() {
        FirebaseFirestore.getInstance().collection("temporary_bus_requests")
                .whereEqualTo("student_id", studentId)
                .whereEqualTo("status", "APPROVED")
                .limit(1).get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot doc = snapshot.getDocuments().get(0);
                        populateUI(doc, true);
                    } else {
                        showNoBusUI();
                    }
                })
                .addOnFailureListener(e -> showNoBusUI());
    }

    private void populateUI(DocumentSnapshot doc, boolean isTemp) {
        String busNo;
        Object busNumObj = doc.get("bus_number");
        busNo = busNumObj instanceof Number
                ? String.valueOf(((Number) busNumObj).intValue())
                : String.valueOf(busNumObj);

        String route = doc.getString("route_name");
        if (route == null)
            route = doc.getString("route_title");

        String stop = doc.getString("selected_stop");
        if (stop == null)
            stop = doc.getString("stop_name");

        tvBusNumber.setText(busNo != null && !busNo.equals("null") ? "BUS-" + busNo : "No Bus");
        tvRouteName.setText(route != null ? route : "--");
        tvStopPoint.setText("Selected Stop: " + (stop != null ? stop : "--"));

        progressBar.setVisibility(View.GONE);
        scrollBusDetails.setVisibility(View.VISIBLE);
        cardBus.setVisibility(View.VISIBLE);
        layoutNoBus.setVisibility(View.GONE);
        applyEntryAnimation();

        if (busNo != null && !busNo.isEmpty() && !busNo.equals("null")) {
            layoutDriver.setVisibility(View.VISIBLE);
            loadDriverDetails(busNo);
        } else {
            layoutDriver.setVisibility(View.GONE);
        }
    }

    private void showNoBusUI() {
        progressBar.setVisibility(View.GONE);
        scrollBusDetails.setVisibility(View.VISIBLE);
        cardBus.setVisibility(View.GONE);
        layoutDriver.setVisibility(View.GONE);
        layoutNoBus.setVisibility(View.VISIBLE);
    }

    private void loadDriverDetails(String busNo) {
        FirebaseFirestore.getInstance().collection("routes")
                .whereEqualTo("bus_number", busNo)
                .limit(1)
                .get()
                .addOnSuccessListener(snap -> {
                    if (snap != null && !snap.isEmpty()) {
                        DocumentSnapshot doc = snap.getDocuments().get(0);
                        String dName = doc.getString("driver_name");
                        if (dName == null || dName.isEmpty())
                            dName = doc.getString("incharge_name");
                        String dContact = doc.getString("driver_contact");
                        if (dContact == null || dContact.isEmpty())
                            dContact = doc.getString("incharge_contact");

                        tvDriverName.setText(dName != null ? dName : "Not Assigned");
                        if (dContact != null && !dContact.isEmpty()) {
                            tvDriverPhone.setText(dContact);
                            btnCallDriver.setVisibility(View.VISIBLE);
                        } else {
                            tvDriverPhone.setText("N/A");
                            btnCallDriver.setVisibility(View.INVISIBLE);
                        }

                        // AGGRESSIVE LOOKUP: UID for Driver
                        driverUid = doc.getString("driver_id");
                        if (driverUid == null && dContact != null) {
                            FirebaseFirestore.getInstance().collection("users")
                                    .whereEqualTo("contact_no", dContact)
                                    .limit(1).get()
                                    .addOnSuccessListener(driveSnap -> {
                                        if (!driveSnap.isEmpty()) {
                                            DocumentSnapshot dDoc = driveSnap.getDocuments().get(0);
                                            driverUid = dDoc.getId();
                                            driverEmail = dDoc.getString("email");
                                        }
                                    });
                        } else if (driverUid != null && !driverUid.isEmpty()) {
                            FirebaseFirestore.getInstance().collection("users").document(driverUid).get()
                                    .addOnSuccessListener(dDoc -> {
                                        if (dDoc.exists()) driverEmail = dDoc.getString("email");
                                    });
                        }

                        // Load Bus In-Charge details from bus_incharges - Robust Client Side matching
                        FirebaseFirestore.getInstance().collection("bus_incharges")
                                .get()
                                .addOnSuccessListener(icSnap -> {
                                    boolean found = false;
                                    for (DocumentSnapshot icDoc : icSnap.getDocuments()) {
                                        String icBus = normalizeBusNum(icDoc.get("bus_number"));
                                        if (busNumsMatch(busNo, icBus)) {
                                            found = true;
                                            inChargeUid = icDoc.getString("staff_id");
                                            String icName = icDoc.getString("staff_name");
                                            if (icName != null) tvBusInCharge.setText(icName);

                                            if (inChargeUid != null && !inChargeUid.isEmpty()) {
                                                FirebaseFirestore.getInstance().collection("users").document(inChargeUid).get()
                                                        .addOnSuccessListener(u -> {
                                                            String ph = u.getString("phone");
                                                            if (ph == null) ph = u.getString("contact_no");
                                                            if (tvInChargeContact != null) tvInChargeContact.setText(ph != null ? ph : "N/A");
                                                            inChargeEmail = u.getString("email");
                                                        });
                                            }
                                            if (tvViewInChargeDetails != null) tvViewInChargeDetails.setVisibility(View.VISIBLE);
                                            break;
                                        }
                                    }
                                    if (!found) {
                                        tvBusInCharge.setText("Not Assigned");
                                        tvInChargeContact.setText("N/A");
                                        if (tvViewInChargeDetails != null) tvViewInChargeDetails.setVisibility(View.GONE);
                                    }
                                });
                    } else {
                        tvDriverName.setText("Not Assigned");
                        tvDriverPhone.setText("N/A");
                        btnCallDriver.setVisibility(View.INVISIBLE);
                        tvBusInCharge.setText("Not Assigned");
                        tvInChargeContact.setText("N/A");
                        if (tvViewInChargeDetails != null) tvViewInChargeDetails.setVisibility(View.GONE);
                    }
                })
                .addOnFailureListener(e -> {
                    tvDriverName.setText("N/A");
                    tvDriverPhone.setText("N/A");
                    btnCallDriver.setVisibility(View.INVISIBLE);
                });
    }
    private String normalizeBusNum(Object busObj) {
        if (busObj instanceof String) return ((String) busObj).trim();
        if (busObj instanceof Number) return String.valueOf(((Number) busObj).longValue());
        return null;
    }

    private boolean busNumsMatch(String a, String b) {
        if (a == null || b == null) return false;
        if (a.trim().equalsIgnoreCase(b.trim())) return true;
        try {
            return Long.parseLong(a.trim()) == Long.parseLong(b.trim());
        } catch (NumberFormatException e) {
            return false;
        }
    }
    private void applyEntryAnimation() {
        View mainContent = findViewById(R.id.main_content_container);
        if (mainContent != null) {
            mainContent.setTranslationY(100);
            mainContent.setAlpha(0);
            mainContent.animate().translationY(0).alpha(1).setDuration(600).start();
        }

        android.view.animation.Animation scaleUp = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.btn_scale_up);
        View[] buttons = {btnCallInCharge, btnEmailInCharge, btnCallDriver, btnEmailDriver};
        for (View b : buttons) {
            if (b != null) b.startAnimation(scaleUp);
        }
    }
}
