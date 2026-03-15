package com.example.campusride;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class BusAdapter extends RecyclerView.Adapter<BusAdapter.ViewHolder> {

    private final Context context;
    private final List<DocumentSnapshot> list;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final OnEditClickListener editClickListener;

    // ================= EDIT CALLBACK =================
    public interface OnEditClickListener {
        void onEditClick(DocumentSnapshot doc);
    }

    public BusAdapter(Context context,
            List<DocumentSnapshot> list,
            OnEditClickListener listener) {
        this.context = context;
        this.list = list;
        this.editClickListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(
                LayoutInflater.from(context)
                        .inflate(R.layout.item_bus_route, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        DocumentSnapshot doc = list.get(position);
        String routeId = doc.getId();

        // ================= BUS DETAILS =================
        holder.tvBusNumber.setText(doc.getString("bus_number"));
        holder.tvSeats.setText(doc.getLong("total_seats") + " seats");
        String driverName = doc.getString("driver_name");
        String driverContact = doc.getString("driver_contact");

        holder.tvDriver.setText(driverName != null ? driverName : "--");
        holder.tvContact.setText(driverContact != null ? driverContact : "--");

        // ================= ROUTE DETAILS =================
        holder.tvRouteName.setText(doc.getString("route_name"));
        holder.tvSector.setText(doc.getString("sector"));
        holder.tvStart.setText(doc.getString("start_point"));
        holder.tvEnd.setText(doc.getString("end_point"));

        // ================= STATUS =================
        String status = doc.contains("status")
                ? doc.getString("status")
                : "ACTIVE";

        if ("ACTIVE".equals(status)) {
            holder.tvStatus.setText("ACTIVE");
            holder.tvStatus.setTextColor(0xFF4CAF50);
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_active);
            holder.btnToggle.setText("DISABLE");
            holder.btnToggle.setBackgroundColor(0xFFF44336);
            holder.btnToggle.setIconResource(R.drawable.ic_block);
        } else {
            holder.tvStatus.setText("INACTIVE");
            holder.tvStatus.setTextColor(0xFFF44336);
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_inactive);
            holder.btnToggle.setText("ENABLE");
            holder.btnToggle.setBackgroundColor(0xFF4CAF50);
            holder.btnToggle.setIconResource(R.drawable.ic_check_circle);
        }

        // ================= RESET STOPS VIEW (IMPORTANT) =================
        holder.layoutStops.setVisibility(View.GONE);
        holder.recyclerStops.setAdapter(null);
        holder.btnViewStops.setText("VIEW STOPS");
        holder.btnViewStops.setIconResource(R.drawable.ic_expand_more);

        // ================= LOAD STOPS FROM SUBCOLLECTION =================
        db.collection("routes")
                .document(routeId)
                .collection("stops")
                .get()
                .addOnSuccessListener(q -> {
                    List<DocumentSnapshot> sortedDocs = new ArrayList<>(q.getDocuments());
                    sortedDocs.sort((a, b) -> {
                        long o1 = a.contains("stop_order") ? a.getLong("stop_order") : 999;
                        long o2 = b.contains("stop_order") ? b.getLong("stop_order") : 999;
                        return Long.compare(o1, o2);
                    });

                    holder.tvStopsCount.setText(String.valueOf(sortedDocs.size()));

                    List<Map<String, Object>> stops = new ArrayList<>();
                    for (DocumentSnapshot d : sortedDocs) {
                        stops.add(d.getData());
                    }

                    holder.cachedStops = stops;
                })
                .addOnFailureListener(e -> holder.tvStopsCount.setText("0"));

        // ================= VIEW / HIDE STOPS (ANIMATED) =================
        holder.btnViewStops.setOnClickListener(v -> {

            if (holder.layoutStops.getVisibility() == View.GONE) {

                holder.layoutStops.setVisibility(View.VISIBLE);
                holder.layoutStops.setAlpha(0f);
                holder.layoutStops.setTranslationY(-20f);

                holder.layoutStops.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(220)
                        .setInterpolator(new AccelerateDecelerateInterpolator())
                        .start();

                holder.btnViewStops.setText("HIDE STOPS");
                holder.btnViewStops.setIconResource(R.drawable.ic_expand_less);

                if (holder.cachedStops != null && !holder.cachedStops.isEmpty()) {
                    holder.recyclerStops.setLayoutManager(
                            new LinearLayoutManager(context));
                    holder.recyclerStops.setAdapter(
                            new StopAdapter(context, holder.cachedStops));
                }

            } else {

                holder.layoutStops.animate()
                        .alpha(0f)
                        .translationY(-20f)
                        .setDuration(180)
                        .withEndAction(() -> holder.layoutStops.setVisibility(View.GONE))
                        .start();

                holder.btnViewStops.setText("VIEW STOPS");
                holder.btnViewStops.setIconResource(R.drawable.ic_expand_more);
            }
        });

        // ================= ENABLE / DISABLE WITH NOTIFICATION =================
        holder.btnToggle.setOnClickListener(v -> {

            String newStatus = "ACTIVE".equals(status)
                    ? "INACTIVE"
                    : "ACTIVE";

            String busNumber = doc.getString("bus_number");
            String routeName = doc.getString("route_name");

            db.collection("routes")
                    .document(routeId)
                    .update("status", newStatus)
                    .addOnSuccessListener(u -> {
                        Toast.makeText(context,
                                "Bus " + newStatus.toLowerCase(),
                                Toast.LENGTH_SHORT).show();

                        // ✅✅✅ SEND NOTIFICATION TO ALL USERS ✅✅✅
                        NotificationHelper.saveBusStatusNotification(
                                busNumber != null ? busNumber : "Bus",
                                routeName != null ? routeName : "Route",
                                newStatus);
                    });
        });

        // ================= EDIT =================
        holder.btnEdit.setOnClickListener(v -> {
            if (editClickListener != null) {
                editClickListener.onEditClick(doc);
            }
        });

        // ================= DELETE =================
        holder.btnDelete.setOnClickListener(v -> new AlertDialog.Builder(context)
                .setTitle("Delete Bus")
                .setMessage("Delete this bus permanently?")
                .setPositiveButton("DELETE", (d, w) -> db.collection("routes")
                        .document(routeId)
                        .delete()
                        .addOnSuccessListener(u -> Toast.makeText(context,
                                "Bus deleted",
                                Toast.LENGTH_SHORT).show()))
                .setNegativeButton("CANCEL", null)
                .show());
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    // ================= VIEW HOLDER =================
    static class ViewHolder extends RecyclerView.ViewHolder {

        TextView tvBusNumber, tvSeats, tvDriver, tvContact, tvStatus;
        TextView tvRouteName, tvSector, tvStart, tvEnd, tvStopsCount;
        MaterialButton btnEdit, btnToggle, btnDelete, btnViewStops;
        LinearLayout layoutStops;
        RecyclerView recyclerStops;

        List<Map<String, Object>> cachedStops;

        ViewHolder(@NonNull View itemView) {
            super(itemView);

            tvBusNumber = itemView.findViewById(R.id.tvBusNumber);
            tvSeats = itemView.findViewById(R.id.tvSeats);
            tvDriver = itemView.findViewById(R.id.tvDriver);
            tvContact = itemView.findViewById(R.id.tvContact);
            tvStatus = itemView.findViewById(R.id.tvStatus);

            tvRouteName = itemView.findViewById(R.id.tvRouteName);
            tvSector = itemView.findViewById(R.id.tvSector);
            tvStart = itemView.findViewById(R.id.tvStart);
            tvEnd = itemView.findViewById(R.id.tvEnd);
            tvStopsCount = itemView.findViewById(R.id.tvStopsCount);

            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnToggle = itemView.findViewById(R.id.btnToggle);
            btnDelete = itemView.findViewById(R.id.btnDelete);
            btnViewStops = itemView.findViewById(R.id.btnViewStops);

            layoutStops = itemView.findViewById(R.id.layoutStops);
            recyclerStops = itemView.findViewById(R.id.recyclerStops);
        }
    }
}