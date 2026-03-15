package com.example.campusride;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChangeRequestAdapter extends RecyclerView.Adapter<ChangeRequestAdapter.VH> {

    Context context;
    List<ChangeRequestModel> list;
    FirebaseFirestore db;

    public ChangeRequestAdapter(Context context, List<ChangeRequestModel> list) {
        this.context = context;
        this.list    = list;
        this.db      = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_change_request, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        ChangeRequestModel m = list.get(position);

        // ✅ tvDate (was tvSubmittedDate)
        SimpleDateFormat sdf =
                new SimpleDateFormat("MMMM d, yyyy", Locale.getDefault());
        h.tvDate.setText(m.submittedTimestamp > 0
                ? sdf.format(new Date(m.submittedTimestamp)) : "--");

        // ✅ tvFromRoute (was tvCurrentRoute)
        h.tvFromRoute.setText(
                m.currentRoute != null ? m.currentRoute : "Not specified");

        // ✅ tvToRoute (was tvRequestedRoute)
        h.tvToRoute.setText(
                m.requestedRoute != null ? m.requestedRoute : "Not specified");

        h.tvReason.setText(
                m.reason != null ? m.reason : "No reason provided");

        String status = m.status != null ? m.status.toUpperCase() : "PENDING";

        switch (status) {
            case "APPROVED":
                configureApprovedView(h, m);
                break;
            case "REJECTED":
                configureRejectedView(h, m);
                break;
            default:
                configurePendingView(h, m, position);
                break;
        }
    }

    private void configurePendingView(VH h, ChangeRequestModel m, int position) {
        h.tvStatusBadge.setText("Under Review");
        h.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending);
        h.tvStatusBadge.setTextColor(
                context.getResources().getColor(android.R.color.white));

        h.layoutRemarks.setVisibility(View.GONE);
        h.btnCancelRequest.setVisibility(View.VISIBLE);
        h.btnCancelRequest.setOnClickListener(v ->
                new AlertDialog.Builder(context)
                        .setTitle("Cancel Change Request")
                        .setMessage("Are you sure you want to cancel this change request?")
                        .setPositiveButton("Yes, Cancel", (dialog, which) ->
                                cancelRequest(m.requestId, position))
                        .setNegativeButton("No", null)
                        .show());
    }

    private void configureApprovedView(VH h, ChangeRequestModel m) {
        h.tvStatusBadge.setText("Approved");
        h.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_approved);
        h.tvStatusBadge.setTextColor(
                context.getResources().getColor(android.R.color.white));

        if (m.remarks != null && !m.remarks.isEmpty()) {
            h.layoutRemarks.setVisibility(View.VISIBLE);
            h.tvRemarks.setText(m.remarks);
        } else {
            h.layoutRemarks.setVisibility(View.GONE);
        }

        h.btnCancelRequest.setVisibility(View.GONE);
    }

    private void configureRejectedView(VH h, ChangeRequestModel m) {
        h.tvStatusBadge.setText("Rejected");
        h.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_rejected);
        h.tvStatusBadge.setTextColor(
                context.getResources().getColor(android.R.color.white));

        if (m.remarks != null && !m.remarks.isEmpty()) {
            h.layoutRemarks.setVisibility(View.VISIBLE);
            h.tvRemarks.setText(m.remarks);
        } else {
            h.layoutRemarks.setVisibility(View.GONE);
        }

        h.btnCancelRequest.setVisibility(View.GONE);
    }

    private void cancelRequest(String requestId, int position) {
        db.collection("change_requests")
                .document(requestId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    if (position < list.size()) {
                        list.remove(position);
                        notifyItemRemoved(position);
                        notifyItemRangeChanged(position, list.size());
                    }
                    Toast.makeText(context,
                            "Change request cancelled successfully",
                            Toast.LENGTH_SHORT).show();

                    if (context instanceof ChangeRequestStatusActivity) {
                        ((ChangeRequestStatusActivity) context).refreshRequests();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(context,
                                "Failed to cancel request. Please try again.",
                                Toast.LENGTH_SHORT).show());
    }

    @Override
    public int getItemCount() { return list.size(); }

    // ══════════════════════════════════════════════════════════════════
    // VIEW HOLDER — IDs match item_change_request.xml exactly
    // ══════════════════════════════════════════════════════════════════

    static class VH extends RecyclerView.ViewHolder {
        TextView     tvDate;          // ✅ was tvSubmittedDate
        TextView     tvStatusBadge;
        TextView     tvFromRoute;     // ✅ was tvCurrentRoute
        TextView     tvToRoute;       // ✅ was tvRequestedRoute
        TextView     tvReason;
        TextView     tvRemarks;
        LinearLayout layoutRemarks;
        Button       btnCancelRequest;

        VH(View v) {
            super(v);
            tvDate          = v.findViewById(R.id.tvDate);           // ✅
            tvStatusBadge   = v.findViewById(R.id.tvStatusBadge);
            tvFromRoute     = v.findViewById(R.id.tvFromRoute);      // ✅
            tvToRoute       = v.findViewById(R.id.tvToRoute);        // ✅
            tvReason        = v.findViewById(R.id.tvReason);
            tvRemarks       = v.findViewById(R.id.tvRemarks);
            layoutRemarks   = v.findViewById(R.id.layoutRemarks);
            btnCancelRequest = v.findViewById(R.id.btnCancelRequest);
        }
    }
}