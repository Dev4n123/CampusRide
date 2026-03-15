package com.example.campusride;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.bottomsheet.BottomSheetDialog;

public class BottomSheetTemporaryBusDetails {

    private final Context context;
    private final TemporaryBusModel bus;
    private final String userId;
    private final boolean hasPending; // ✅ true = student has any pending temp request
    private final String pendingRouteId; // ✅ specific route (may be null)
    private BottomSheetDialog dialog;

    public BottomSheetTemporaryBusDetails(Context context, TemporaryBusModel bus,
            String userId, boolean hasPending,
            String pendingRouteId) {
        this.context = context;
        this.bus = bus;
        this.userId = userId;
        this.hasPending = hasPending;
        this.pendingRouteId = pendingRouteId;
    }

    public void show() {
        dialog = new BottomSheetDialog(context);
        View view = LayoutInflater.from(context)
                .inflate(R.layout.layout_bottom_sheet_temp_bus, null);
        dialog.setContentView(view);
        bindViews(view);
        dialog.show();
    }

    private void bindViews(View view) {

        // ===== HEADER =====
        TextView tvBusNumber = view.findViewById(R.id.tvBusNumber);
        TextView tvRoute = view.findViewById(R.id.tvRoute);
        ImageView btnClose = view.findViewById(R.id.btnClose);
        TextView tvBusInCharge = view.findViewById(R.id.tvBusInCharge);
        TextView tvInChargeContact = view.findViewById(R.id.tvInChargeContact);
        TextView tvViewInChargeDetails = view.findViewById(R.id.tvViewInChargeDetails);
        
        tvBusNumber.setText(bus.busNumber != null ? "Bus " + bus.busNumber : "Bus");
        tvRoute.setText(bus.route != null ? bus.route : "-");
        tvBusInCharge.setText("In-Charge: " + (bus.busInCharge != null ? bus.busInCharge : "Not Assigned"));

        final String[] icUidHolder = {null};
        if (bus.busNumber != null) {
            com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("bus_incharges")
                    .whereEqualTo("bus_number", bus.busNumber)
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snapInCharge -> {
                        if (!snapInCharge.isEmpty()) {
                            com.google.firebase.firestore.DocumentSnapshot inDoc = snapInCharge.getDocuments().get(0);
                            String uid = inDoc.getString("staff_id");
                            icUidHolder[0] = uid;
                            
                            if (uid != null) {
                                com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(uid).get()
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

        btnClose.setOnClickListener(v -> dialog.dismiss());

        // ===== SEATS =====
        TextView tvSeats = view.findViewById(R.id.tvSeats);
        TextView tvSeatsSubtitle = view.findViewById(R.id.tvSeatsSubtitle);
        tvSeats.setText(bus.availableSeats + "/" + bus.totalSeats + " seats");
        tvSeatsSubtitle.setText(bus.availableSeats > 0
                ? "seats available for booking"
                : "No seats available");

        // ===== ROUTE =====
        TextView tvStartPoint = view.findViewById(R.id.tvStartPoint);
        TextView tvEndPoint = view.findViewById(R.id.tvEndPoint);
        TextView tvStopsCount = view.findViewById(R.id.tvStopsCount);
        tvStartPoint.setText(bus.startPoint != null ? bus.startPoint : "-");
        tvEndPoint.setText(bus.endPoint != null ? bus.endPoint : "-");
        int stopCount = bus.stops != null ? bus.stops.size() : 0;
        tvStopsCount.setText("Total stops: " + stopCount);

        // ===== DRIVER =====
        TextView tvDriver = view.findViewById(R.id.tvDriver);
        TextView tvDriverPhone = view.findViewById(R.id.tvDriverPhone);
        ImageView btnCall = view.findViewById(R.id.btnCall);
        tvDriver.setText(bus.driverName != null ? bus.driverName : "-");
        tvDriverPhone.setText(bus.driverPhone != null ? bus.driverPhone : "-");
        btnCall.setOnClickListener(v -> {
            String phone = bus.driverPhone != null ? bus.driverPhone : "";
            Intent call = new Intent(Intent.ACTION_DIAL);
            call.setData(Uri.parse("tel:" + phone));
            context.startActivity(call);
        });

        // ===== STOPS TABLE =====
        LinearLayout stopsContainer = view.findViewById(R.id.stopsContainer);
        stopsContainer.removeAllViews();
        if (bus.stops != null) {
            for (int i = 0; i < bus.stops.size(); i++) {
                TempBusStop stop = bus.stops.get(i);
                View row = LayoutInflater.from(context)
                        .inflate(R.layout.item_stop_fee, stopsContainer, false);
                row.setBackgroundColor(i % 2 == 0 ? Color.WHITE : Color.parseColor("#F5F7FA"));
                ((TextView) row.findViewById(R.id.tvStopName)).setText(stop.stopName != null ? stop.stopName : "-");
                ((TextView) row.findViewById(R.id.tvDailyFee)).setText(stop.dailyFee > 0 ? "₹" + stop.dailyFee : "-");
                ((TextView) row.findViewById(R.id.tvWeeklyFee))
                        .setText(stop.weeklyFee > 0 ? "₹" + stop.weeklyFee : "-");
                ((TextView) row.findViewById(R.id.tvMonthlyFee))
                        .setText(stop.monthlyFee > 0 ? "₹" + stop.monthlyFee : "-");
                ((TextView) row.findViewById(R.id.tvSemesterFee))
                        .setText(stop.semesterFee > 0 ? "₹" + stop.semesterFee : "-");
                stopsContainer.addView(row);
            }
        }

        // ===== SELECT BUTTON =====
        Button btnSelectBus = view.findViewById(R.id.btnSelectBus);
        Button btnCancel = view.findViewById(R.id.btnCancel);

        // ✅ Same logic as adapter: disable if any pending request exists
        boolean isPending = hasPending &&
                (pendingRouteId == null || pendingRouteId.equals(bus.id));

        if (isPending) {
            btnSelectBus.setAlpha(0.4f);
            btnSelectBus.setOnClickListener(v -> Toast.makeText(context,
                    "You already have a pending temporary bus request. Please wait for approval.",
                    Toast.LENGTH_LONG).show());
        } else {
            btnSelectBus.setAlpha(1.0f);
            btnSelectBus.setOnClickListener(v -> {
                Intent intent = new Intent(context, TempConfirmBusSelectionActivity.class);
                intent.putExtra("USER_ID", userId);
                intent.putExtra("route_id", bus.id);
                intent.putExtra("route_title", "Bus " + bus.busNumber);
                intent.putExtra("route_name", bus.route);
                intent.putExtra("route_path", bus.startPoint + " → " + bus.endPoint);
                intent.putExtra("timing",
                        "Morning: " + bus.morningStart + "-" + bus.morningEnd +
                                " • Evening: " + bus.eveningStart + "-" + bus.eveningEnd);
                intent.putExtra("seats_left", bus.availableSeats);
                intent.putExtra("bus_incharge", bus.busInCharge);
                context.startActivity(intent);
                dialog.dismiss();
            });
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());
    }
}