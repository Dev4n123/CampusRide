package com.example.campusride;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class TemporaryBusAdapter extends RecyclerView.Adapter<TemporaryBusAdapter.BusVH> {

    Context context;
    List<TemporaryBusModel> list;
    OnBusClickListener listener;
    String userId;
    boolean hasPending;
    String pendingRouteId;

    public interface OnBusClickListener {
        void onBusClick(TemporaryBusModel bus);
    }

    public TemporaryBusAdapter(Context context, List<TemporaryBusModel> list,
            String userId, boolean hasPending, String pendingRouteId,
            OnBusClickListener listener) {
        this.context = context;
        this.list = list;
        this.userId = userId;
        this.hasPending = hasPending;
        this.pendingRouteId = pendingRouteId;
        this.listener = listener;
    }

    public void setPending(boolean hasPending, String pendingRouteId) {
        this.hasPending = hasPending;
        this.pendingRouteId = pendingRouteId;
        notifyDataSetChanged();
    }

    @Override
    public BusVH onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_temporary_bus, parent, false);
        return new BusVH(v);
    }

    @Override
    public void onBindViewHolder(BusVH h, int position) {
        TemporaryBusModel bus = list.get(position);

        // ✅ Is this bus full?
        boolean isFull = bus.availableSeats <= 0;
        boolean isPending = hasPending;

        // ===== HEADER =====
        h.txtBusNumber.setText(bus.busNumber != null ? bus.busNumber : "");
        h.txtRoute.setText(bus.route != null ? bus.route : "");

        // ===== HEADER BACKGROUND — grey if full, blue if active =====
        h.headerLayout.setBackgroundColor(
                isFull ? 0xFF9E9E9E : 0xFF1976D2);

        // ===== START / END POINTS =====
        h.txtStartPoint.setText(bus.startPoint != null ? bus.startPoint : "-");
        h.txtEndPoint.setText(bus.endPoint != null ? bus.endPoint : "-");

        // ===== STOPS SUMMARY =====
        if (bus.stops != null && !bus.stops.isEmpty()) {
            int totalStops = bus.stops.size();
            String first = bus.stops.get(0).stopName;
            String second = totalStops > 1 ? bus.stops.get(1).stopName : "";
            String summary;
            if (totalStops == 1)
                summary = "1 stop: " + first;
            else if (totalStops == 2)
                summary = "2 stops: " + first + ", " + second;
            else
                summary = totalStops + " stops: " + first + ", " + second
                        + " +" + (totalStops - 2) + " more";
            h.txtStopsSummary.setVisibility(View.VISIBLE);
            h.txtStopsSummary.setText(summary);
        } else {
            h.txtStopsSummary.setVisibility(View.GONE);
        }

        // ===== DRIVER =====
        h.txtDriver.setText(bus.driverName != null ? bus.driverName : "N/A");
        h.txtDriverPhone.setText(bus.driverPhone != null ? bus.driverPhone : "N/A");

        // ===== IN-CHARGE =====
        h.txtBusInCharge.setText(bus.busInCharge != null ? bus.busInCharge : "N/A");
        h.icUid = null; // Clear old UID
        h.txtInChargeContact.setText("--");

        if (bus.busNumber != null) {
            com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("bus_incharges")
                    .whereEqualTo("bus_number", bus.busNumber)
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snap -> {
                        if (!snap.isEmpty()) {
                            com.google.firebase.firestore.DocumentSnapshot doc = snap.getDocuments().get(0);
                            h.icUid = doc.getString("staff_id");
                            String icName = doc.getString("staff_name");
                            h.txtBusInCharge.setText(icName != null ? icName : "--");
                            
                            if (h.icUid != null) {
                                com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(h.icUid).get()
                                        .addOnSuccessListener(uDoc -> {
                                            String ph = uDoc.getString("phone");
                                            if (ph == null) ph = uDoc.getString("contact_no");
                                            h.txtInChargeContact.setText(ph != null ? ph : "--");
                                            h.txtViewInChargeDetails.setVisibility(View.VISIBLE);
                                        });
                            } else {
                                h.txtViewInChargeDetails.setVisibility(View.GONE);
                            }
                        } else {
                            h.txtBusInCharge.setText("Not Assigned");
                            h.txtViewInChargeDetails.setVisibility(View.GONE);
                        }
                    });
        }
        
        h.txtViewInChargeDetails.setOnClickListener(v -> {
            if (h.icUid != null) {
                new StaffDetailsBottomSheet(context, h.icUid).show();
            } else {
                Toast.makeText(context, "Details not available", Toast.LENGTH_SHORT).show();
            }
        });

        // ===== SEATS =====
        if (isFull) {
            h.txtSeats.setText("No seats available");
            h.txtSeats.setTextColor(0xFFD32F2F);
        } else {
            h.txtSeats.setText(bus.availableSeats + " available");
            h.txtSeats.setTextColor(0xFF333333);
        }

        int progress = bus.totalSeats > 0
                ? (int) (((float) (bus.totalSeats - bus.availableSeats)
                        / bus.totalSeats) * 100)
                : 100;
        h.seatsProgress.setProgress(progress);

        // ===== STATUS BADGE =====
        if (isFull) {
            h.txtStatusBadge.setText("FULL");
            h.txtStatusBadge.setBackgroundResource(R.drawable.bg_status_red);
        } else {
            h.txtStatusBadge.setText("ACTIVE");
            h.txtStatusBadge.setBackgroundResource(R.drawable.bg_status_green);
        }

        // ===== FULL OVERLAY — dim card body if full =====
        h.contentLayout.setAlpha(isFull ? 0.6f : 1.0f);

        // ===== APPLY BUTTON =====
        if (isFull) {
            // ✅ Bus is full — disable apply entirely
            h.btnApply.setAlpha(0.4f);
            h.btnApply.setText("Bus Full");
            h.btnApply.setBackgroundResource(R.drawable.btn_solid_grey_rounded);
            h.btnApply.setOnClickListener(v -> Toast.makeText(context,
                    "This bus is full. No seats available.",
                    Toast.LENGTH_SHORT).show());
        } else if (isPending) {
            // ✅ Student has pending request
            h.btnApply.setAlpha(0.4f);
            h.btnApply.setText("Apply Temporary Service");
            h.btnApply.setBackgroundResource(R.drawable.btn_solid_blue_rounded);
            h.btnApply.setOnClickListener(v -> Toast.makeText(context,
                    "You already have a pending temporary bus request. Please wait for approval.",
                    Toast.LENGTH_LONG).show());
        } else {
            // ✅ Normal — allow apply
            h.btnApply.setAlpha(1.0f);
            h.btnApply.setText("Apply Temporary Service");
            h.btnApply.setBackgroundResource(R.drawable.btn_solid_blue_rounded);
            h.btnApply.setOnClickListener(v -> openConfirmSelection(bus));
        }

        // ===== CALL BUTTON =====
        h.btnCall.setOnClickListener(v -> {
            String phone = bus.driverPhone != null ? bus.driverPhone : "";
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:" + phone));
            context.startActivity(intent);
        });

        // ===== VIEW DETAILS / CARD TAP =====
        h.itemView.setOnClickListener(v -> {
            if (listener != null)
                listener.onBusClick(bus);
        });
        h.btnViewDetails.setOnClickListener(v -> {
            if (listener != null)
                listener.onBusClick(bus);
        });
    }

    private void openConfirmSelection(TemporaryBusModel bus) {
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
        context.startActivity(intent);
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class BusVH extends RecyclerView.ViewHolder {
        TextView txtBusNumber, txtRoute, txtStartPoint, txtEndPoint,
                txtStopsSummary, txtDriver, txtDriverPhone,
                txtSeats, txtStatusBadge, txtBusInCharge, txtInChargeContact, txtViewInChargeDetails;
        String icUid;
        Button btnViewDetails, btnApply;
        ImageView btnCall;
        ProgressBar seatsProgress;
        View headerLayout; // ✅ new
        View contentLayout; // ✅ new

        public BusVH(View v) {
            super(v);
            txtBusNumber = v.findViewById(R.id.txtBusNumber);
            txtRoute = v.findViewById(R.id.txtRoute);
            txtStartPoint = v.findViewById(R.id.txtStartPoint);
            txtEndPoint = v.findViewById(R.id.txtEndPoint);
            txtStopsSummary = v.findViewById(R.id.txtStopsSummary);
            txtDriver = v.findViewById(R.id.txtDriver);
            txtDriverPhone = v.findViewById(R.id.txtDriverPhone);
            txtSeats = v.findViewById(R.id.txtSeats);
            txtStatusBadge = v.findViewById(R.id.txtStatusBadge);
            txtBusInCharge = v.findViewById(R.id.txtBusInCharge);
            txtInChargeContact = v.findViewById(R.id.txtInChargeContact);
            txtViewInChargeDetails = v.findViewById(R.id.txtViewInChargeDetails);
            btnViewDetails = v.findViewById(R.id.btnViewDetails);
            btnApply = v.findViewById(R.id.btnApply);
            btnCall = v.findViewById(R.id.btnCall);
            seatsProgress = v.findViewById(R.id.seatsProgress);
            headerLayout = v.findViewById(R.id.headerLayout); // ✅ new
            contentLayout = v.findViewById(R.id.contentLayout); // ✅ new
        }
    }
}