package com.example.campusride;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class CancellationHistoryAdapter extends
        RecyclerView.Adapter<CancellationHistoryAdapter.VH> {

    public interface OnItemClickListener {
        void onItemClick(CancellationHistoryModel model);
    }

    private final Context            context;
    private final List<CancellationHistoryModel> list;
    private       OnItemClickListener listener;
    private final SimpleDateFormat sdf =
            new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    public CancellationHistoryAdapter(Context ctx,
                                      List<CancellationHistoryModel> list) {
        this.context = ctx;
        this.list    = list;
    }

    public void setOnItemClickListener(OnItemClickListener l) {
        this.listener = l;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_cancellation_history, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        CancellationHistoryModel m = list.get(pos);

        h.tvStudentName.setText(m.studentName != null ? m.studentName : "Loading...");
        h.tvStudentId.setText(m.studentEmail != null ? m.studentEmail : m.studentId);
        h.tvBusNumber.setText(m.busNumber != null ? m.busNumber : "--");
        h.tvRouteName.setText(m.routeName != null ? m.routeName : "--");

        if (m.requestedAt != null)
            h.tvRequestedDate.setText(sdf.format(m.requestedAt));
        else
            h.tvRequestedDate.setText("--");

        String status = m.status != null ? m.status.toUpperCase() : "PENDING";
        h.tvStatus.setText(status);

        switch (status) {
            case "APPROVED":
            case "CANCELLED":
                h.tvStatus.setText("APPROVED");
                h.tvStatus.setBackgroundColor(0xFF2E7D32);
                h.statusStrip.setBackgroundColor(0xFF4CAF50);
                if (m.reviewedAt != null) {
                    h.llReviewedDate.setVisibility(View.VISIBLE);
                    h.tvReviewedDate.setText(sdf.format(m.reviewedAt));
                }
                break;
            case "REJECTED":
                h.tvStatus.setBackgroundColor(0xFFC62828);
                h.statusStrip.setBackgroundColor(0xFFD32F2F);
                break;
            default:
                h.tvStatus.setBackgroundColor(0xFFE65100);
                h.statusStrip.setBackgroundColor(0xFFFF9800);
                h.llReviewedDate.setVisibility(View.GONE);
                break;
        }

        if (m.adminRemark != null && !m.adminRemark.isEmpty()) {
            h.llRemark.setVisibility(View.VISIBLE);
            h.tvRemark.setText(m.adminRemark);
        } else {
            h.llRemark.setVisibility(View.GONE);
        }

        // ✅ Card click
        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(m);
        });
    }

    @Override public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        View         statusStrip;
        TextView     tvStudentName, tvStudentId, tvBusNumber, tvRouteName;
        TextView     tvStatus, tvRequestedDate, tvReviewedDate, tvRemark;
        LinearLayout llReviewedDate, llRemark;

        VH(View v) {
            super(v);
            statusStrip     = v.findViewById(R.id.statusStrip);
            tvStudentName   = v.findViewById(R.id.tvStudentName);
            tvStudentId     = v.findViewById(R.id.tvStudentId);
            tvBusNumber     = v.findViewById(R.id.tvBusNumber);
            tvRouteName     = v.findViewById(R.id.tvRouteName);
            tvStatus        = v.findViewById(R.id.tvStatus);
            tvRequestedDate = v.findViewById(R.id.tvRequestedDate);
            tvReviewedDate  = v.findViewById(R.id.tvReviewedDate);
            llReviewedDate  = v.findViewById(R.id.llReviewedDate);
            llRemark        = v.findViewById(R.id.llRemark);
            tvRemark        = v.findViewById(R.id.tvRemark);
        }
    }
}