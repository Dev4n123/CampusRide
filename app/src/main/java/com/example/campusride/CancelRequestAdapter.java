package com.example.campusride;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CancelRequestAdapter
        extends RecyclerView.Adapter<CancelRequestAdapter.VH> {

    Context context;
    List<CancelRequestModel> list;
    String statusType;

    public CancelRequestAdapter(Context context,
                                List<CancelRequestModel> list, String statusType) {
        this.context    = context;
        this.list       = list;
        this.statusType = statusType;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_cancel_request, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        CancelRequestModel m = list.get(position);

        h.tvCancelId.setText("Cancel Request #" + (position + 1));
        h.tvStatus.setText(m.status != null ? m.status.toUpperCase() : "PENDING");

        // Status badge color
        switch (statusType) {
            case "APPROVED":
                h.tvStatus.setBackgroundResource(R.drawable.badge_approved_bg);
                break;
            case "REJECTED":
                h.tvStatus.setBackgroundResource(R.drawable.badge_rejected_bg);
                break;
            default:
                h.tvStatus.setBackgroundResource(R.drawable.badge_pending_bg);
                break;
        }
        h.tvStatus.setTextColor(0xFFFFFFFF);

        SimpleDateFormat sdf = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
        h.tvRequestedDate.setText("Requested: " +
                (m.requestedAt > 0 ? sdf.format(new Date(m.requestedAt)) : "--"));

        if (m.reviewedAt > 0) {
            h.tvReviewedDate.setVisibility(View.VISIBLE);
            h.tvReviewedDate.setText("Reviewed: " + sdf.format(new Date(m.reviewedAt)));
        } else {
            h.tvReviewedDate.setVisibility(View.GONE);
        }

        if (m.adminRemark != null && !m.adminRemark.isEmpty()) {
            h.tvAdminRemark.setVisibility(View.VISIBLE);
            h.tvAdminRemark.setText("Admin note: " + m.adminRemark);
        } else {
            h.tvAdminRemark.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvCancelId, tvStatus, tvRequestedDate,
                tvReviewedDate, tvAdminRemark;

        VH(View v) {
            super(v);
            tvCancelId      = v.findViewById(R.id.tvCancelId);
            tvStatus        = v.findViewById(R.id.tvStatus);
            tvRequestedDate = v.findViewById(R.id.tvRequestedDate);
            tvReviewedDate  = v.findViewById(R.id.tvReviewedDate);
            tvAdminRemark   = v.findViewById(R.id.tvAdminRemark);
        }
    }
}