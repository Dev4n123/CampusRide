package com.example.campusride;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class BusDetailsBottomSheet {

    private static final String TAG = "BusDetailsSheet";

    public static void show(Context context, StudentRouteModel model, String userId) {

        BottomSheetDialog dialog = new BottomSheetDialog(context);

        View view = LayoutInflater.from(context)
                .inflate(R.layout.bus_details_bottomsheet, null);

        dialog.setContentView(view);

        // ===== FIND VIEWS =====
        TextView tvTitle = view.findViewById(R.id.tvSheetBusTitle);
        TextView tvRoute = view.findViewById(R.id.tvSheetRoute);
        TextView tvSeatCount = view.findViewById(R.id.tvSeatCount);
        TextView tvSeatStatus = view.findViewById(R.id.tvSeatStatus);
        TextView tvStart = view.findViewById(R.id.tvStartingPoint);
        TextView tvDest = view.findViewById(R.id.tvDestination);
        TextView tvPrice = view.findViewById(R.id.tvPrice);
        TextView tvTotalStops = view.findViewById(R.id.tvTotalStops);
        LinearLayout layoutStops = view.findViewById(R.id.layoutStops);

        TextView tvDepartureTime = view.findViewById(R.id.tvDepartureTimeSchedule);
        TextView tvDepartureFrom = view.findViewById(R.id.tvDepartureFrom);
        TextView tvArrivalTime = view.findViewById(R.id.tvArrivalTimeSchedule);
        TextView tvArrivalAt = view.findViewById(R.id.tvArrivalAt);
        TextView tvSector = view.findViewById(R.id.tvSector);
        TextView tvBusInCharge = view.findViewById(R.id.tvBusInCharge);
        TextView tvInChargeContact = view.findViewById(R.id.tvInChargeContact);
        TextView tvViewInChargeDetails = view.findViewById(R.id.tvViewInChargeDetails);
        
        final String[] icUidHolder = {null};

        // ===== SET DATA =====
        tvTitle.setText("Bus " + safe(model.busNumber));
        tvRoute.setText(safe(model.routeName));
        tvSeatCount.setText(model.availableSeats + "/" + model.totalSeats + " seats");
        tvSeatStatus.setText(model.availableSeats + " seats available for booking");
        tvStart.setText(safe(model.startPoint));
        tvDest.setText(safe(model.endPoint));

        tvDepartureTime.setText(safe(model.timing));
        tvDepartureFrom.setText("From " + safe(model.startPoint));
        tvArrivalTime.setText(safe(model.timing));
        tvArrivalAt.setText("At " + safe(model.endPoint));
        tvSector.setText("Sector: " + safe(model.sector));
        tvBusInCharge.setText("In-Charge: " + safe(model.busInCharge));

        // ✅ Fetch In-Charge Details dynamically for Contact & "View Details"
        if (model.busNumber != null) {
            FirebaseFirestore.getInstance().collection("bus_incharges")
                    .whereEqualTo("bus_number", model.busNumber)
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snapInCharge -> {
                        if (!snapInCharge.isEmpty()) {
                            DocumentSnapshot inDoc = snapInCharge.getDocuments().get(0);
                            String uid = inDoc.getString("staff_id");
                            icUidHolder[0] = uid;
                            
                            if (uid != null) {
                                FirebaseFirestore.getInstance().collection("users").document(uid).get()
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

        if (tvViewInChargeDetails != null) {
            tvViewInChargeDetails.setOnClickListener(v -> {
                if (icUidHolder[0] != null) {
                    new StaffDetailsBottomSheet(context, icUidHolder[0]).show();
                } else {
                    Toast.makeText(context, "Details not available", Toast.LENGTH_SHORT).show();
                }
            });
        }

        layoutStops.removeAllViews();

        // ===== LOAD STOPS =====
        FirebaseFirestore.getInstance()
                .collection("routes")
                .document(model.requestId)
                .collection("stops")
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<DocumentSnapshot> sortedDocs = new ArrayList<>(snapshot.getDocuments());
                    sortedDocs.sort((a, b) -> {
                        long o1 = a.contains("stop_order") ? a.getLong("stop_order") : 999;
                        long o2 = b.contains("stop_order") ? b.getLong("stop_order") : 999;
                        return Long.compare(o1, o2);
                    });

                    int min = Integer.MAX_VALUE;
                    int max = 0;
                    int count = 0;

                    for (DocumentSnapshot d : sortedDocs) {

                        String stopName = safe(d.getString("stop_name"));

                        View stopRow = LayoutInflater.from(context)
                                .inflate(R.layout.stop_item_simple, layoutStops, false);

                        TextView tvStopName = stopRow.findViewById(R.id.tvStopName);
                        tvStopName.setText(stopName);

                        layoutStops.addView(stopRow);

                        count++;

                        int fee = 0;
                        if (d.contains("semester_fee")) {
                            fee = parseFeeSafely(d.get("semester_fee"));
                        } else if (d.contains("fee")) {
                            fee = parseFeeSafely(d.get("fee"));
                        }

                        if (fee > 0) {
                            min = Math.min(min, fee);
                            max = Math.max(max, fee);
                        }
                    }

                    tvTotalStops.setText("Total stops: " + count);

                    if (min == Integer.MAX_VALUE)
                        tvPrice.setText("₹0");
                    else if (min == max)
                        tvPrice.setText("₹" + min);
                    else
                        tvPrice.setText("₹" + min + " – ₹" + max);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load stops: " + e.getMessage());
                    tvTotalStops.setText("Could not load stops");
                });

        // ===== BUTTONS =====
        view.findViewById(R.id.btnClose).setOnClickListener(v -> dialog.dismiss());
        view.findViewById(R.id.btnCancel).setOnClickListener(v -> dialog.dismiss());

        // ✅ Confirm button
        view.findViewById(R.id.btnConfirmSelect).setOnClickListener(v -> {
            Log.d(TAG, "Confirm button clicked for user: " + userId);
            checkExistingBusAndProceed(context, dialog, model, userId);
        });

        dialog.show();
    }

    // ✅ Check both permanent and temporary buses with detailed logging
    private static void checkExistingBusAndProceed(Context context, BottomSheetDialog dialog,
            StudentRouteModel model, String userId) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        Log.d(TAG, "=== Starting validation for user: " + userId + " ===");

        // Step 1: Check permanent bus (APPROVED only)
        db.collection("bus_requests")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("status", "APPROVED")
                .get()
                .addOnSuccessListener(regularSnapshot -> {

                    Log.d(TAG, "Permanent bus check: found " + regularSnapshot.size() + " APPROVED requests");

                    if (!regularSnapshot.isEmpty()) {
                        for (DocumentSnapshot doc : regularSnapshot.getDocuments()) {
                            Log.d(TAG, "Found APPROVED permanent: " + doc.getId() +
                                    ", status: " + doc.getString("status"));
                        }
                        Toast.makeText(context,
                                "You already have an approved permanent bus",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    // Step 2: Check temporary bus (APPROVED only)
                    db.collection("temporary_bus_bookings")
                            .whereEqualTo("student_id", userId)
                            .whereEqualTo("status", "APPROVED")
                            .get()
                            .addOnSuccessListener(tempSnapshot -> {

                                Log.d(TAG, "Temporary bus check: found " + tempSnapshot.size() + " APPROVED bookings");

                                if (!tempSnapshot.isEmpty()) {
                                    for (DocumentSnapshot doc : tempSnapshot.getDocuments()) {
                                        Log.d(TAG, "Found APPROVED temporary: " + doc.getId() +
                                                ", status: " + doc.getString("status"));
                                    }
                                    Toast.makeText(context,
                                            "You already have an approved temporary bus",
                                            Toast.LENGTH_LONG).show();
                                    return;
                                }

                                // Step 3: Check pending permanent requests
                                db.collection("bus_requests")
                                        .whereEqualTo("student_id", userId)
                                        .whereEqualTo("status", "PENDING")
                                        .get()
                                        .addOnSuccessListener(pendingSnapshot -> {

                                            Log.d(TAG, "Pending request check: found " + pendingSnapshot.size()
                                                    + " PENDING requests");

                                            if (!pendingSnapshot.isEmpty()) {
                                                for (DocumentSnapshot doc : pendingSnapshot.getDocuments()) {
                                                    Log.d(TAG, "Found PENDING request: " + doc.getId() +
                                                            ", status: " + doc.getString("status"));
                                                }
                                                Toast.makeText(context,
                                                        "You already have a pending bus request",
                                                        Toast.LENGTH_LONG).show();
                                                return;
                                            }

                                            // ✅ All clear - proceed
                                            Log.d(TAG, "✅ All validation passed - proceeding to selection");
                                            dialog.dismiss();
                                            openConfirmSelection(context, model, userId);
                                        })
                                        .addOnFailureListener(e -> {
                                            Log.e(TAG, "Error checking pending requests: " + e.getMessage());
                                            Toast.makeText(context,
                                                    "Error: " + e.getMessage(),
                                                    Toast.LENGTH_SHORT).show();
                                        });
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Error checking temporary bus: " + e.getMessage());
                                Toast.makeText(context,
                                        "Error: " + e.getMessage(),
                                        Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error checking permanent bus: " + e.getMessage());
                    Toast.makeText(context,
                            "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private static void openConfirmSelection(Context context, StudentRouteModel model, String userId) {
        Log.d(TAG, "Opening ConfirmBusSelectionActivity");

        Intent intent = new Intent(context, ConfirmBusSelectionActivity.class);
        intent.putExtra("route_id", model.requestId);
        intent.putExtra("route_title", model.busNumber);
        intent.putExtra("route_name", model.routeName);
        intent.putExtra("route_path", safe(model.startPoint) + " → " + safe(model.endPoint));
        intent.putExtra("timing", safe(model.timing));
        intent.putExtra("fee", model.getFeeText());
        intent.putExtra("seats_left", model.availableSeats);
        intent.putExtra("USER_ID", userId);
        intent.putExtra("sector", model.sector);
        intent.putExtra("bus_number", model.busNumber);
        intent.putExtra("bus_incharge", model.busInCharge);

        context.startActivity(intent);
    }

    private static String safe(String value) {
        return value != null ? value : "-";
    }

    private static int parseFeeSafely(Object feeObj) {
        if (feeObj == null)
            return 0;
        try {
            if (feeObj instanceof Long)
                return ((Long) feeObj).intValue();
            if (feeObj instanceof Double)
                return ((Double) feeObj).intValue();
            if (feeObj instanceof String)
                return Integer.parseInt((String) feeObj);
        } catch (Exception ignored) {
        }
        return 0;
    }
}