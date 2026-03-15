package com.example.campusride;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.widget.NestedScrollView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class MyBusDetailsActivity extends BaseStudentActivity {

    // Message state views
    LinearLayout layoutMessage;
    TextView tvMessage, tvMessageSubtitle;
    ImageView ivMessageIcon;
    Button btnBrowseRoutes;

    // Details views
    NestedScrollView scrollDetails;
    TextView tvRouteName, tvRouteDescription;
    TextView tvPickupPoint, tvPickupTime;
    TextView tvDropPoint, tvDropTime;
    TextView tvDriverName, tvDriverContact;
    TextView tvScheduleMon, tvScheduleTue, tvScheduleWed, tvScheduleThu, tvScheduleFri;
    TextView tvScheduleSat, tvScheduleSun;
    TextView tvEmergencyContact;
    Button btnTrack, btnContact, btnCancelBus;

    // Bus In-Charge Views
    androidx.cardview.widget.CardView cardInCharge;
    TextView tvInChargeName, tvInChargeContact, tvViewInChargeDetails;
    String inChargeId = "";

    FirebaseFirestore db;
    String driverContactNumber = "";
    String assignedBusNumber = ""; // ✅ actual bus number for tracking

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_my_bus_details);
        setToolbarTitle("My Bus Details");
        highlightMenu(navMyBusDetails);

        if (userId == null) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        initializeViews();
        setupButtonListeners();
        checkBusStatus();
    }

    private void initializeViews() {
        layoutMessage = findViewById(R.id.layoutMessage);
        tvMessage = findViewById(R.id.tvMessage);
        tvMessageSubtitle = findViewById(R.id.tvMessageSubtitle);
        ivMessageIcon = findViewById(R.id.ivMessageIcon);
        btnBrowseRoutes = findViewById(R.id.btnBrowseRoutes);

        scrollDetails = findViewById(R.id.scrollDetails);
        tvRouteName = findViewById(R.id.tvRouteName);
        tvRouteDescription = findViewById(R.id.tvRouteDescription);
        tvPickupPoint = findViewById(R.id.tvPickupPoint);
        tvPickupTime = findViewById(R.id.tvPickupTime);
        tvDropPoint = findViewById(R.id.tvDropPoint);
        tvDropTime = findViewById(R.id.tvDropTime);
        tvDriverName = findViewById(R.id.tvDriverName);
        tvDriverContact = findViewById(R.id.tvDriverContact);
        tvScheduleMon = findViewById(R.id.tvScheduleMon);
        tvScheduleTue = findViewById(R.id.tvScheduleTue);
        tvScheduleWed = findViewById(R.id.tvScheduleWed);
        tvScheduleThu = findViewById(R.id.tvScheduleThu);
        tvScheduleFri = findViewById(R.id.tvScheduleFri);
        tvScheduleSat = findViewById(R.id.tvScheduleSat);
        tvScheduleSun = findViewById(R.id.tvScheduleSun);
        tvEmergencyContact = findViewById(R.id.tvEmergencyContact);
        btnTrack = findViewById(R.id.btnTrack);
        btnContact = findViewById(R.id.btnContact);
        btnCancelBus = findViewById(R.id.btnCancelBus);

        cardInCharge = findViewById(R.id.cardInCharge);
        tvInChargeName = findViewById(R.id.tvInChargeName);
        tvInChargeContact = findViewById(R.id.tvInChargeContact);
        tvViewInChargeDetails = findViewById(R.id.tvViewInChargeDetails);
    }

    private void setupButtonListeners() {
        btnBrowseRoutes.setOnClickListener(v -> {
            Intent intent = new Intent(this, StudentDashboardActivity.class);
            intent.putExtra("USER_ID", userId);
            startActivity(intent);
            finish();
        });

        btnTrack.setOnClickListener(v -> {
            if (!assignedBusNumber.isEmpty()) {
                Intent intent = new Intent(this, BusTrackingActivity.class);
                intent.putExtra("BUS_NUMBER", assignedBusNumber);
                intent.putExtra("ROUTE_NAME", tvRouteName.getText().toString());
                intent.putExtra("USER_ID", userId);
                startActivity(intent);
            } else {
                Toast.makeText(this, "Bus information not available", Toast.LENGTH_SHORT).show();
            }
        });

        // ✅ Opens dialpad with driver's number
        btnContact.setOnClickListener(v -> {
            if (!driverContactNumber.isEmpty()) {
                Intent dialIntent = new Intent(Intent.ACTION_DIAL);
                dialIntent.setData(Uri.parse("tel:" + driverContactNumber));
                startActivity(dialIntent);
            } else {
                Toast.makeText(this, "Driver contact not available", Toast.LENGTH_SHORT).show();
            }
        });

        btnCancelBus.setOnClickListener(v -> checkFeeAndCancel());
    }

    // ===== FIRESTORE LOGIC =====

    private void checkBusStatus() {
        showLoadingMessage();

        db.collection("bus_assignments")
                .whereEqualTo("student_id", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot doc = snapshot.getDocuments().get(0);
                        populateFromAssignment(doc);
                    } else {
                        checkPendingRequest();
                    }
                })
                .addOnFailureListener(e -> showErrorMessage("Unable to load bus details"));
    }

    private void populateFromAssignment(DocumentSnapshot assignmentDoc) {

        String busNumber = orDash(assignmentDoc.getString("bus_number"));
        assignedBusNumber = assignmentDoc.getString("bus_number"); // ✅ Store for tracking
        String routeName = orDash(assignmentDoc.getString("route_name"));
        String timing = orDash(assignmentDoc.getString("timing"));
        String selectedStop = orDash(assignmentDoc.getString("selected_stop"));
        String sector = orDash(assignmentDoc.getString("sector"));

        tvRouteName.setText("Bus " + busNumber + " — " + routeName);
        tvRouteDescription.setText(sector);
        tvPickupPoint.setText(selectedStop);
        tvPickupTime.setText(timing);
        tvDropTime.setText(timing);

        tvScheduleMon.setText(timing);
        tvScheduleTue.setText(timing);
        tvScheduleWed.setText(timing);
        tvScheduleThu.setText(timing);
        tvScheduleFri.setText(timing);
        tvScheduleSat.setText("No Service");
        tvScheduleSun.setText("No Service");

        // Fetch route doc using route_name to get incharge + end_point
        db.collection("routes")
                .whereEqualTo("route_name", routeName)
                .limit(1)
                .get()
                .addOnSuccessListener(routeSnapshot -> {
                    if (!routeSnapshot.isEmpty()) {
                        DocumentSnapshot routeDoc = routeSnapshot.getDocuments().get(0);

                        tvDropPoint.setText(orDash(routeDoc.getString("end_point")));

                        String dName = routeDoc.getString("driver_name");
                        if (dName == null || dName.isEmpty())
                            dName = routeDoc.getString("incharge_name");
                        String dContact = routeDoc.getString("driver_contact");
                        if (dContact == null || dContact.isEmpty())
                            dContact = routeDoc.getString("incharge_contact");

                        tvDriverName.setText(orDash(dName));
                        tvDriverContact.setText(orDash(dContact));

                        if (dContact != null && !dContact.equals("—")) {
                            driverContactNumber = dContact;
                        }

                        // Fetch real In-Charge from bus_incharges collection
                        fetchRealInCharge(busNumber);

                    } else {
                        tvDropPoint.setText("Campus");
                        tvDriverName.setText("—");
                        tvDriverContact.setText("—");
                        cardInCharge.setVisibility(View.GONE);
                    }

                    showDetails();
                })
                .addOnFailureListener(e -> {
                    tvDropPoint.setText("Campus");
                    tvDriverName.setText("—");
                    tvDriverContact.setText("—");
                    cardInCharge.setVisibility(View.GONE);
                    showDetails();
                });
    }

    private void fetchRealInCharge(String busNum) {
        if (busNum == null || busNum.isEmpty()) return;

        db.collection("bus_incharges")
                .get()
                .addOnSuccessListener(snapshots -> {
                    boolean found = false;
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        String icBus = normalizeBusNum(doc.get("bus_number"));
                        if (busNumsMatch(busNum, icBus)) {
                            found = true;
                            inChargeId = doc.getString("staff_id");
                            String name = doc.getString("staff_name");

                            cardInCharge.setVisibility(View.VISIBLE);
                            tvInChargeName.setText(orDash(name));

                            if (inChargeId != null) {
                                db.collection("users").document(inChargeId).get()
                                        .addOnSuccessListener(userDoc -> {
                                            String ph = userDoc.getString("phone");
                                            if (ph == null) ph = userDoc.getString("contact_no");
                                            tvInChargeContact.setText(orDash(ph));
                                        });
                            }

                            tvViewInChargeDetails.setOnClickListener(v -> {
                                if (inChargeId != null && !inChargeId.isEmpty()) {
                                    new StaffDetailsBottomSheet(this, inChargeId).show();
                                }
                            });
                            break;
                        }
                    }
                    if (!found) cardInCharge.setVisibility(View.GONE);
                })
                .addOnFailureListener(e -> cardInCharge.setVisibility(View.GONE));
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

    private void checkPendingRequest() {
        db.collection("bus_requests")
                .whereEqualTo("student_id", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        String status = snapshot.getDocuments().get(0).getString("status");
                        if ("PENDING".equalsIgnoreCase(status))
                            showPendingMessage();
                        else if ("REJECTED".equalsIgnoreCase(status))
                            showRejectedMessage();
                        else
                            showNoSelectionMessage();
                    } else {
                        showNoSelectionMessage();
                    }
                })
                .addOnFailureListener(e -> showErrorMessage("Unable to check request status"));
    }

    // ===== UI STATE HELPERS =====

    private void showDetails() {
        layoutMessage.setVisibility(View.GONE);
        scrollDetails.setVisibility(View.VISIBLE);
    }

    private void showLoadingMessage() {
        scrollDetails.setVisibility(View.GONE);
        layoutMessage.setVisibility(View.VISIBLE);
        btnBrowseRoutes.setVisibility(View.GONE);
        tvMessage.setText("Checking...");
        tvMessageSubtitle.setText("Loading your bus details");
    }

    private void showNoSelectionMessage() {
        scrollDetails.setVisibility(View.GONE);
        layoutMessage.setVisibility(View.VISIBLE);
        tvMessage.setText("No Bus Selected");
        tvMessageSubtitle.setText("Please select a bus from available routes");
        btnBrowseRoutes.setVisibility(View.VISIBLE);
    }

    private void showPendingMessage() {
        scrollDetails.setVisibility(View.GONE);
        layoutMessage.setVisibility(View.VISIBLE);
        btnBrowseRoutes.setVisibility(View.GONE);
        tvMessage.setText("Request Pending");
        tvMessageSubtitle.setText("Waiting for admin approval");
    }

    private void showRejectedMessage() {
        scrollDetails.setVisibility(View.GONE);
        layoutMessage.setVisibility(View.VISIBLE);
        btnBrowseRoutes.setVisibility(View.VISIBLE);
        tvMessage.setText("Request Rejected");
        tvMessageSubtitle.setText("Please select another route");
    }

    private void showErrorMessage(String msg) {
        scrollDetails.setVisibility(View.GONE);
        layoutMessage.setVisibility(View.VISIBLE);
        btnBrowseRoutes.setVisibility(View.GONE);
        tvMessage.setText("Error");
        tvMessageSubtitle.setText(msg);
    }

    private void checkFeeAndCancel() {
        db.collection("users").document(userId).get()
                .addOnSuccessListener(userDoc -> {
                    String year = userDoc.getString("year");
                    int currentSem = calculateCurrentSem(year);

                    db.collection("semester_fees")
                            .whereEqualTo("student_id", userId)
                            .whereEqualTo("semester_number", currentSem)
                            .whereEqualTo("is_paid", true)
                            .get()
                            .addOnSuccessListener(feeSnapshot -> {
                                if (!feeSnapshot.isEmpty()) {
                                    // Paid, allow cancellation request
                                    startActivity(new Intent(this, CancellationHistoryActivity.class)
                                            .putExtra("USER_ID", userId));
                                } else {
                                    Toast.makeText(this,
                                            "Cannot cancel bus. Please pay Semester " + currentSem + " bus fees first.",
                                            Toast.LENGTH_LONG).show();
                                }
                            });
                });
    }

    private int calculateCurrentSem(String year) {
        if (year == null)
            return 1;
        if (year.contains("1st"))
            return 1; // Can be 1 or 2, assuming 1 as default for check
        if (year.contains("2nd"))
            return 3;
        if (year.contains("3rd"))
            return 5;
        if (year.contains("4th"))
            return 7;
        if (year.contains("5th"))
            return 9;
        return 1;
    }

    // ===== UTILITY =====

    private String orDash(String value) {
        return (value != null && !value.isEmpty()) ? value : "—";
    }
}