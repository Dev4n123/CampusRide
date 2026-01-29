package com.example.campusride;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class BusInChargeSubmissionAdapter
        extends RecyclerView.Adapter<BusInChargeSubmissionAdapter.VH> {

    private final List<Submission> list;

    public BusInChargeSubmissionAdapter(List<Submission> list) {
        this.list = list;
    }

    static class VH extends RecyclerView.ViewHolder {

        TextView tvRouteName, tvBusNumber, tvStatus;

        VH(View v) {
            super(v);
            tvRouteName = v.findViewById(R.id.tvRouteName);
            tvBusNumber = v.findViewById(R.id.tvBusNumber);
            tvStatus = v.findViewById(R.id.tvStatus);
        }
    }

    @Override
    public VH onCreateViewHolder(ViewGroup parent, int viewType) {
        return new VH(
                LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.item_bus_incharge_submission, parent, false)
        );
    }

    @Override
    public void onBindViewHolder(VH h, int position) {
        Submission s = list.get(position);

        h.tvRouteName.setText(s.routeName);
        h.tvBusNumber.setText("Bus: " + s.busNumber);

        String status = s.status.toUpperCase();
        h.tvStatus.setText(status);

        if (status.equals("APPROVED")) {
            h.tvStatus.setTextColor(Color.parseColor("#4CAF50"));
        } else if (status.equals("PENDING")) {
            h.tvStatus.setTextColor(Color.parseColor("#FF9800"));
        } else {
            h.tvStatus.setTextColor(Color.parseColor("#F44336"));
        }
    }

    @Override
    public int getItemCount() {
        return list.size();
    }
}
