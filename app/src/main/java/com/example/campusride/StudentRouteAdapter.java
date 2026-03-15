package com.example.campusride;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class StudentRouteAdapter
        extends RecyclerView.Adapter<StudentRouteAdapter.RouteViewHolder> {

    private final Context context;
    private final List<StudentRouteModel> routeList;
    private final String userId;
    private boolean viewOnlyMode = false;

    public StudentRouteAdapter(Context context,
                               List<StudentRouteModel> routeList,
                               String userId) {
        this.context   = context;
        this.routeList = routeList;
        this.userId    = userId;
    }

    public void setViewOnlyMode(boolean viewOnly) {
        this.viewOnlyMode = viewOnly;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RouteViewHolder onCreateViewHolder(@NonNull ViewGroup parent,
                                              int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.bus_route_item, parent, false);
        return new RouteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RouteViewHolder holder, int position) {
        StudentRouteModel model = routeList.get(position);

        // ✅ Is this bus full?
        boolean isFull = model.availableSeats <= 0;

        holder.routeNumber.setText(model.busNumber);
        holder.routeName.setText(model.routeName);
        holder.seatsAvailable.setText(
                model.availableSeats + "/" + model.totalSeats + " seats");
        holder.pickupPoint.setText(
                model.firstStop != null ? model.firstStop : model.startPoint);
        holder.dropPoint.setText(
                model.lastStop != null ? model.lastStop : model.endPoint);
        holder.pickupStops.setText(
                model.stopsPreview != null ? model.stopsPreview : "");
        holder.timing.setText(model.timing);
        holder.semesterFee.setText(model.getFeeText());

        // ===== SEATS PROGRESS =====
        int percent = model.totalSeats == 0
                ? 100
                : (int)(((float)(model.totalSeats - model.availableSeats)
                / model.totalSeats) * 100);
        holder.progressSeats.setProgress(percent);

        if (isFull) {
            // ✅ FULL state
            holder.seatsCount.setText("No seats available");
            holder.seatsCount.setTextColor(0xFFD32F2F);
            holder.progressSeats.setProgressTintList(
                    android.content.res.ColorStateList.valueOf(0xFFD32F2F));

            // ✅ Seats badge — red
            holder.seatsAvailable.setText("FULL");
            holder.seatsAvailable.setBackgroundResource(R.drawable.badge_red);

        } else {
            // ✅ Normal state
            holder.seatsCount.setText(model.availableSeats + " available");
            holder.seatsCount.setTextColor(0xFF4CAF50);
            holder.progressSeats.setProgressTintList(
                    android.content.res.ColorStateList.valueOf(0xFF4CAF50));

            holder.seatsAvailable.setText(
                    model.availableSeats + "/" + model.totalSeats + " seats");
            holder.seatsAvailable.setBackgroundResource(R.drawable.badge_green);
        }

        // ===== CARD TAP → bottom sheet (always works) =====
        holder.itemView.setOnClickListener(v ->
                BusDetailsBottomSheet.show(context, model, userId));

        // ===== VIEW ONLY MODE — hide Select Bus =====
        if (viewOnlyMode) {
            holder.selectBus.setVisibility(View.GONE);
            return;
        }

        holder.selectBus.setVisibility(View.VISIBLE);

        if (isFull) {
            // ✅ Bus is full — disable button entirely
            holder.selectBus.setText("Bus Full");
            holder.selectBus.setAlpha(0.4f);
            holder.selectBus.setBackgroundResource(R.drawable.btn_solid_grey_rounded);
            holder.selectBus.setOnClickListener(v ->
                    new AlertDialog.Builder(context)
                            .setTitle("Bus Full")
                            .setMessage("This bus has no available seats. Please choose another route.")
                            .setPositiveButton("OK", null)
                            .show());

        } else if (model.hasPendingRequest) {
            // ✅ Student already has pending request
            holder.selectBus.setText("Select Bus");
            holder.selectBus.setAlpha(0.4f);
            holder.selectBus.setBackgroundResource(R.drawable.button_primary);
            holder.selectBus.setOnClickListener(v ->
                    new AlertDialog.Builder(context)
                            .setTitle("Bus Already Selected")
                            .setMessage(
                                    "You already have a pending bus request.\n\n" +
                                            "You cannot select another bus until your current " +
                                            "request is approved or cancelled.\n\n" +
                                            "Go to Approval Status to cancel it if you want to " +
                                            "select this route instead.")
                            .setPositiveButton("OK", null)
                            .setNegativeButton("Approval Status", (d, w) -> {
                                Intent intent = new Intent(context,
                                        ApprovalStatusActivity.class);
                                intent.addFlags(
                                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                                intent.putExtra("USER_ID", userId);
                                context.startActivity(intent);
                            })
                            .show());

        } else {
            // ✅ Normal — allow selection
            holder.selectBus.setText("Select Bus");
            holder.selectBus.setAlpha(1.0f);
            holder.selectBus.setBackgroundResource(R.drawable.button_primary);
            holder.selectBus.setOnClickListener(v -> {
                String pickupText = holder.pickupPoint.getText().toString();
                String dropText   = holder.dropPoint.getText().toString();

                Intent intent = new Intent(context,
                        ConfirmBusSelectionActivity.class);
                intent.putExtra("route_id",    model.requestId);
                intent.putExtra("route_title", model.routeName);
                intent.putExtra("route_name",  model.routeName);
                intent.putExtra("route_path",  pickupText + " → " + dropText);
                intent.putExtra("timing",      model.timing);
                intent.putExtra("fee",         model.getFeeText());
                intent.putExtra("seats_left",  model.availableSeats);
                intent.putExtra("USER_ID",     userId);
                intent.putExtra("sector",      model.sector);
                intent.putExtra("bus_number",  model.busNumber);
                context.startActivity(intent);
            });
        }

        // ✅ Fetch In-Charge Details for this route
        if (model.busNumber != null) {
            final String busNum = model.busNumber;
            com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("bus_incharges")
                    .whereEqualTo("bus_number", busNum)
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snap -> {
                        if (!snap.isEmpty()) {
                            com.google.firebase.firestore.DocumentSnapshot inDoc = snap.getDocuments().get(0);
                            String icUid = inDoc.getString("staff_id");
                            String icName = inDoc.getString("staff_name");
                            holder.inChargeName.setText(icName != null ? icName : "Not Assigned");

                            if (icUid != null) {
                                holder.viewInChargeDetails.setOnClickListener(v -> 
                                        new StaffDetailsBottomSheet(context, icUid).show());
                                holder.viewInChargeDetails.setVisibility(View.VISIBLE);

                                com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(icUid).get()
                                        .addOnSuccessListener(uDoc -> {
                                            String ph = uDoc.getString("phone");
                                            if (ph == null) ph = uDoc.getString("contact_no");
                                            holder.inChargeContact.setText(ph != null ? ph : "--");
                                        });
                            } else {
                                holder.viewInChargeDetails.setVisibility(View.GONE);
                                holder.inChargeContact.setText("--");
                            }
                        } else {
                            holder.inChargeName.setText("Not Assigned");
                            holder.inChargeContact.setText("--");
                            holder.viewInChargeDetails.setVisibility(View.GONE);
                        }
                    });
        }
    }

    @Override
    public int getItemCount() { return routeList.size(); }

    static class RouteViewHolder extends RecyclerView.ViewHolder {

        TextView    routeNumber, routeName, seatsAvailable;
        TextView    pickupPoint, dropPoint, pickupStops;
        TextView    timing, semesterFee, seatsCount;
        TextView    inChargeName, inChargeContact, viewInChargeDetails;
        ProgressBar progressSeats;
        Button      selectBus;

        RouteViewHolder(@NonNull View itemView) {
            super(itemView);
            routeNumber    = itemView.findViewById(R.id.tvRouteNumber);
            routeName      = itemView.findViewById(R.id.tvRouteName);
            seatsAvailable = itemView.findViewById(R.id.tvSeatsAvailable);
            pickupPoint    = itemView.findViewById(R.id.tvPickupPoint);
            pickupStops    = itemView.findViewById(R.id.tvPickupStops);
            dropPoint      = itemView.findViewById(R.id.tvDropPoint);
            timing         = itemView.findViewById(R.id.tvTiming);
            semesterFee    = itemView.findViewById(R.id.tvMonthlyFee);
            progressSeats  = itemView.findViewById(R.id.progressSeats);
            seatsCount     = itemView.findViewById(R.id.tvSeatsCount);
            selectBus      = itemView.findViewById(R.id.btnSelectBus);
            
            inChargeName   = itemView.findViewById(R.id.tvBusInCharge);
            inChargeContact = itemView.findViewById(R.id.tvInChargeContact);
            viewInChargeDetails = itemView.findViewById(R.id.tvViewInChargeDetails);
        }
    }
}