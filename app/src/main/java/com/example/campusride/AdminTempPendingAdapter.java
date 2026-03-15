package com.example.campusride;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminTempPendingAdapter
        extends RecyclerView.Adapter<AdminTempPendingAdapter.VH> {

    Context context;
    List<AdminRequestModel> list;
    FirebaseFirestore db;

    public AdminTempPendingAdapter(Context context, List<AdminRequestModel> list) {
        this.context = context;
        this.list    = list;
        this.db      = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_admin_pending_request, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        AdminRequestModel m = list.get(position);

        h.tvStudentName.setText(m.studentName != null ? m.studentName : "Loading...");
        h.tvRegNo.setText(m.studentRegNo  != null ? m.studentRegNo  : "-");
        h.tvPhone.setText(m.studentPhone  != null ? m.studentPhone  : "-");
        h.tvRoute.setText(m.routeName     != null ? m.routeName     : "-");
        h.tvStop.setText(m.selectedStop   != null ? m.selectedStop  : "-");

        if (m.startDate > 0 && m.endDate > 0) {
            SimpleDateFormat sdf =
                    new SimpleDateFormat("dd MMM", Locale.getDefault());
            h.tvFee.setText(sdf.format(new Date(m.startDate))
                    + " → " + sdf.format(new Date(m.endDate)));
        } else if (m.timing != null && !m.timing.isEmpty()) {
            h.tvFee.setText(m.timing);
        } else {
            h.tvFee.setText("-");
        }

        if (m.timestamp > 0)
            h.tvDate.setText(new SimpleDateFormat("dd MMM yyyy",
                    Locale.getDefault()).format(new Date(m.timestamp)));

        if (m.studentPhotoUrl != null && !m.studentPhotoUrl.isEmpty()) {
            Glide.with(context)
                    .load(m.studentPhotoUrl)
                    .circleCrop()
                    .skipMemoryCache(true)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .placeholder(R.drawable.ic_profile)
                    .error(R.drawable.ic_profile)
                    .into(h.ivAvatar);
            h.tvAvatarInitial.setVisibility(View.GONE);
            h.ivAvatar.setVisibility(View.VISIBLE);
        } else {
            h.ivAvatar.setVisibility(View.GONE);
            h.tvAvatarInitial.setVisibility(View.VISIBLE);
            h.tvAvatarInitial.setText(
                    (m.studentName != null && !m.studentName.isEmpty())
                            ? String.valueOf(m.studentName.charAt(0)).toUpperCase()
                            : "?");
        }

        h.itemView.setOnClickListener(v ->
                showApproveDialog(m, h.getAdapterPosition()));
        h.btnApprove.setOnClickListener(v ->
                showApproveDialog(m, h.getAdapterPosition()));
        h.btnReject.setOnClickListener(v ->
                showRejectDialog(m, h.getAdapterPosition()));
    }

    // ─────────────────────────────────────────────────────────────
    // APPROVE — temp bus request
    // ✅ Decrements available_seats after approval
    // ─────────────────────────────────────────────────────────────
    private void showApproveDialog(AdminRequestModel m, int position) {
        new AlertDialog.Builder(context)
                .setTitle("Approve Temporary Request")
                .setMessage("Approve temporary bus request for "
                        + (m.studentName != null ? m.studentName : "this student") + "?")
                .setPositiveButton("Approve", (dialog, which) -> {
                    db.collection("temporary_bus_requests")
                            .document(m.requestId)
                            .update("status", "APPROVED")
                            .addOnSuccessListener(unused -> {

                                // ✅ Decrement seat from the route
                                // routeId stored in m.routeId, fallback to busNumber
                                AdminRequestBottomSheet.decrementSeat(
                                        db, m.routeId, m.busNumber, context);

                                NotificationHelper.createNotification(
                                        m.studentId,
                                        "Temporary Bus Request Approved",
                                        "Your temporary bus request for "
                                                + (m.routeName != null
                                                ? m.routeName : "the route")
                                                + " has been approved.",
                                        "TEMP_BUS_APPROVED");

                                removeItem(position);
                                Toast.makeText(context,
                                        "Request approved ✓",
                                        Toast.LENGTH_SHORT).show();
                                refreshActivity();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(context,
                                            "Failed: " + e.getMessage(),
                                            Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ─────────────────────────────────────────────────────────────
    // REJECT — temp bus request (no seat change needed)
    // ─────────────────────────────────────────────────────────────
    private void showRejectDialog(AdminRequestModel m, int position) {
        EditText etRemark = new EditText(context);
        etRemark.setHint("Enter rejection reason (optional)");
        etRemark.setPadding(40, 20, 40, 20);

        new AlertDialog.Builder(context)
                .setTitle("Reject Temporary Request")
                .setMessage("Reject temporary bus request for "
                        + (m.studentName != null ? m.studentName : "this student") + "?")
                .setView(etRemark)
                .setPositiveButton("Reject", (dialog, which) -> {
                    String remark = etRemark.getText().toString().trim();
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("status", "REJECTED");
                    if (!remark.isEmpty()) updates.put("admin_remark", remark);

                    db.collection("temporary_bus_requests")
                            .document(m.requestId)
                            .update(updates)
                            .addOnSuccessListener(unused -> {
                                NotificationHelper.createNotification(
                                        m.studentId,
                                        "Temporary Bus Request Rejected",
                                        "Your temporary bus request for "
                                                + (m.routeName != null
                                                ? m.routeName : "the route")
                                                + " was rejected."
                                                + (!remark.isEmpty()
                                                ? " Reason: " + remark : ""),
                                        "TEMP_BUS_REJECTED");

                                removeItem(position);
                                Toast.makeText(context,
                                        "Request rejected",
                                        Toast.LENGTH_SHORT).show();
                                refreshActivity();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(context,
                                            "Failed: " + e.getMessage(),
                                            Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void removeItem(int position) {
        if (position >= 0 && position < list.size()) {
            list.remove(position);
            notifyItemRemoved(position);
        }
    }

    private void refreshActivity() {
        if (context instanceof PendingListActivity)
            ((PendingListActivity) context).loadTempRequests();
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView    ivAvatar;
        TextView     tvAvatarInitial;
        TextView     tvStudentName, tvRegNo, tvPhone;
        TextView     tvRoute, tvStop, tvFee, tvDate;
        LinearLayout btnApprove, btnReject;

        VH(View v) {
            super(v);
            ivAvatar        = v.findViewById(R.id.ivAvatar);
            tvAvatarInitial = v.findViewById(R.id.tvAvatarInitial);
            tvStudentName   = v.findViewById(R.id.tvStudentName);
            tvRegNo         = v.findViewById(R.id.tvRegNo);
            tvPhone         = v.findViewById(R.id.tvPhone);
            tvRoute         = v.findViewById(R.id.tvRoute);
            tvStop          = v.findViewById(R.id.tvStop);
            tvFee           = v.findViewById(R.id.tvFee);
            tvDate          = v.findViewById(R.id.tvDate);
            btnApprove      = v.findViewById(R.id.btnApprove);
            btnReject       = v.findViewById(R.id.btnReject);
        }
    }
}