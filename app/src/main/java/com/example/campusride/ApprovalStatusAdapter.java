package com.example.campusride;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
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

public class ApprovalStatusAdapter extends RecyclerView.Adapter<ApprovalStatusAdapter.VH> {

    Context context;
    List<ApprovalRequestModel> list;
    String statusType;
    FirebaseFirestore db;

    public ApprovalStatusAdapter(Context context, List<ApprovalRequestModel> list, String statusType) {
        this.context    = context;
        this.list       = list;
        this.statusType = statusType;
        this.db         = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_approval_request, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        ApprovalRequestModel m = list.get(position);
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());

        // ── Route title ──────────────────────────────────────────────
        String title = (m.routeName != null && !m.routeName.isEmpty())
                ? m.routeName : "Bus Request";
        h.tvRoute.setText(title);

        // ── Route details ────────────────────────────────────────────
        if (m.routeDetails != null && !m.routeDetails.isEmpty()) {
            h.tvRouteDetails.setText(m.routeDetails);
            h.tvRouteDetails.setVisibility(View.VISIBLE);
        } else {
            h.tvRouteDetails.setVisibility(View.GONE);
        }

        // ── Extra info chips ─────────────────────────────────────────
        StringBuilder extraInfo = new StringBuilder();
        if (m.busNumber != null && !m.busNumber.isEmpty())
            extraInfo.append("🚌 ").append(m.busNumber);
        if (m.sector != null && !m.sector.isEmpty())
            extraInfo.append("   📍 ").append(m.sector);
        if (m.selectedStop != null && !m.selectedStop.isEmpty())
            extraInfo.append("   🛑 Stop: ").append(m.selectedStop);
        if (m.timing != null && !m.timing.isEmpty())
            extraInfo.append("   🕐 ").append(m.timing);

        if (h.tvExtraInfo != null) {
            if (extraInfo.length() > 0) {
                h.tvExtraInfo.setText(extraInfo.toString());
                h.tvExtraInfo.setVisibility(View.VISIBLE);
            } else {
                h.tvExtraInfo.setVisibility(View.GONE);
            }
        }

        // ── Request ID ───────────────────────────────────────────────
        h.tvRequestId.setText("Request ID: " + m.requestId);

        // ── Type ─────────────────────────────────────────────────────
        String type = (m.requestType != null) ? m.requestType : "Bus Selection";
        h.tvType.setText("Type: " + type);

        // ── Requested date ───────────────────────────────────────────
        if (m.timestamp > 0) {
            h.tvRequestedDate.setText("Requested on: " + sdf.format(new Date(m.timestamp)));
        } else {
            h.tvRequestedDate.setText("Requested on: -");
        }

        // ── Previous bus ─────────────────────────────────────────────
        if (m.previousBusRoute != null && !m.previousBusRoute.isEmpty()) {
            h.layoutPreviousBus.setVisibility(View.VISIBLE);
            h.tvPreviousBus.setText("Previous Bus:\n" + m.previousBusRoute);
        } else {
            h.layoutPreviousBus.setVisibility(View.GONE);
        }

        // ── Status config ────────────────────────────────────────────
        if ("PENDING".equals(statusType)) {
            configurePendingView(h, m, position, sdf);
        } else if ("APPROVED".equals(statusType)) {
            configureApprovedView(h, m, sdf);
        } else if ("REJECTED".equals(statusType)) {
            configureRejectedView(h, m, sdf);
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // PENDING
    // ══════════════════════════════════════════════════════════════════
    private void configurePendingView(VH h, ApprovalRequestModel m, int position,
                                      SimpleDateFormat sdf) {
        h.tvStatusBadge.setText("Pending Review");
        h.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending);

        h.layoutCurrentStatus.setVisibility(View.VISIBLE);
        h.tvCurrentStatus.setText("Request is under review by the transport department.");

        h.layoutReviewedDate.setVisibility(View.GONE);
        h.layoutReviewedBy.setVisibility(View.GONE);
        h.layoutAdminRemarks.setVisibility(View.GONE);
        h.layoutRejectionReason.setVisibility(View.GONE);

        h.btnCancelRequest.setVisibility(View.VISIBLE);
        h.btnCancelRequest.setOnClickListener(v ->
                new AlertDialog.Builder(context)
                        .setTitle("Cancel Request")
                        .setMessage("Are you sure you want to cancel this request?")
                        .setPositiveButton("Yes", (dialog, which) -> cancelRequest(m, position))
                        .setNegativeButton("No", null)
                        .show());
    }

    // ══════════════════════════════════════════════════════════════════
    // APPROVED
    // ══════════════════════════════════════════════════════════════════
    private void configureApprovedView(VH h, ApprovalRequestModel m, SimpleDateFormat sdf) {
        h.tvStatusBadge.setText("Approved");
        h.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_approved);

        h.layoutCurrentStatus.setVisibility(View.GONE);
        h.btnCancelRequest.setVisibility(View.GONE);
        h.layoutRejectionReason.setVisibility(View.GONE);

        h.layoutReviewedDate.setVisibility(View.VISIBLE);
        h.ivReviewedIcon.setImageResource(R.drawable.ic_check_circle);
        h.ivReviewedIcon.setColorFilter(
                context.getResources().getColor(android.R.color.holo_green_dark));
        if (m.reviewedTimestamp > 0) {
            h.tvReviewedDate.setText("Reviewed on: " + sdf.format(new Date(m.reviewedTimestamp)));
        }

        h.layoutReviewedBy.setVisibility(View.VISIBLE);
        if (m.reviewedBy != null && !m.reviewedBy.isEmpty()) {
            h.tvReviewedBy.setText("Reviewed by: " + m.reviewedBy);
        }

        if (m.adminRemark != null && !m.adminRemark.isEmpty()) {
            h.layoutAdminRemarks.setVisibility(View.VISIBLE);
            h.tvAdminRemarks.setText(m.adminRemark);
        } else {
            h.layoutAdminRemarks.setVisibility(View.GONE);
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // REJECTED
    // ══════════════════════════════════════════════════════════════════
    private void configureRejectedView(VH h, ApprovalRequestModel m, SimpleDateFormat sdf) {
        h.tvStatusBadge.setText("Rejected");
        h.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_rejected);

        h.layoutCurrentStatus.setVisibility(View.GONE);
        h.btnCancelRequest.setVisibility(View.GONE);
        h.layoutAdminRemarks.setVisibility(View.GONE);

        h.layoutReviewedDate.setVisibility(View.VISIBLE);
        h.ivReviewedIcon.setImageResource(R.drawable.ic_close_circle);
        h.ivReviewedIcon.setColorFilter(
                context.getResources().getColor(android.R.color.holo_red_dark));
        if (m.reviewedTimestamp > 0) {
            h.tvReviewedDate.setText("Reviewed on: " + sdf.format(new Date(m.reviewedTimestamp)));
        }

        h.layoutReviewedBy.setVisibility(View.VISIBLE);
        if (m.reviewedBy != null && !m.reviewedBy.isEmpty()) {
            h.tvReviewedBy.setText("Reviewed by: " + m.reviewedBy);
        }

        h.layoutRejectionReason.setVisibility(View.VISIBLE);
        h.tvRejectionReason.setText(
                (m.adminRemark != null && !m.adminRemark.isEmpty())
                        ? m.adminRemark : "No reason provided.");
    }

    // ══════════════════════════════════════════════════════════════════
    // ✅ FIXED: delete from correct collection based on requestType
    // temporary_bus_requests → for TEMPORARY
    // bus_requests           → for PERMANENT (normal bus selection)
    // ══════════════════════════════════════════════════════════════════
    private void cancelRequest(ApprovalRequestModel m, int position) {
        boolean isTemporary = "TEMPORARY".equalsIgnoreCase(m.requestType);
        String collection   = isTemporary ? "temporary_bus_requests" : "bus_requests";

        db.collection(collection)
                .document(m.requestId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    if (position < list.size()) {
                        list.remove(position);
                        notifyItemRemoved(position);
                    }
                    Toast.makeText(context,
                            "Request cancelled successfully",
                            Toast.LENGTH_SHORT).show();
                    // ✅ triggers startPendingListener() in TemporaryBusSelectionActivity
                    // → hasPending = false → adapter.setPending(false, null)
                    // → all Apply buttons re-enable automatically
                    if (context instanceof ApprovalStatusActivity) {
                        ((ApprovalStatusActivity) context).refreshRequests();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(context,
                                "Failed to cancel: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    @Override
    public int getItemCount() { return list.size(); }

    // ══════════════════════════════════════════════════════════════════
    // VIEW HOLDER
    // ══════════════════════════════════════════════════════════════════
    static class VH extends RecyclerView.ViewHolder {
        TextView tvRoute, tvRouteDetails, tvExtraInfo, tvStatusBadge;
        TextView tvRequestId, tvType, tvPreviousBus;
        TextView tvRequestedDate, tvReviewedDate, tvReviewedBy, tvCurrentStatus;
        TextView tvAdminRemarks, tvRejectionReason;
        LinearLayout layoutPreviousBus, layoutReviewedDate, layoutReviewedBy;
        LinearLayout layoutCurrentStatus, layoutAdminRemarks, layoutRejectionReason;
        ImageView ivReviewedIcon;
        Button btnCancelRequest;

        VH(View v) {
            super(v);
            tvRoute               = v.findViewById(R.id.tvRoute);
            tvRouteDetails        = v.findViewById(R.id.tvRouteDetails);
            tvExtraInfo           = v.findViewById(R.id.tvExtraInfo);
            tvStatusBadge         = v.findViewById(R.id.tvStatusBadge);
            tvRequestId           = v.findViewById(R.id.tvRequestId);
            tvType                = v.findViewById(R.id.tvType);
            tvPreviousBus         = v.findViewById(R.id.tvPreviousBus);
            tvRequestedDate       = v.findViewById(R.id.tvRequestedDate);
            tvReviewedDate        = v.findViewById(R.id.tvReviewedDate);
            tvReviewedBy          = v.findViewById(R.id.tvReviewedBy);
            tvCurrentStatus       = v.findViewById(R.id.tvCurrentStatus);
            tvAdminRemarks        = v.findViewById(R.id.tvAdminRemarks);
            tvRejectionReason     = v.findViewById(R.id.tvRejectionReason);
            layoutPreviousBus     = v.findViewById(R.id.layoutPreviousBus);
            layoutReviewedDate    = v.findViewById(R.id.layoutReviewedDate);
            layoutReviewedBy      = v.findViewById(R.id.layoutReviewedBy);
            layoutCurrentStatus   = v.findViewById(R.id.layoutCurrentStatus);
            layoutAdminRemarks    = v.findViewById(R.id.layoutAdminRemarks);
            layoutRejectionReason = v.findViewById(R.id.layoutRejectionReason);
            ivReviewedIcon        = v.findViewById(R.id.ivReviewedIcon);
            btnCancelRequest      = v.findViewById(R.id.btnCancelRequest);
        }
    }
}