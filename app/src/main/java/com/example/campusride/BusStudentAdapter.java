package com.example.campusride;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class BusStudentAdapter extends RecyclerView.Adapter<BusStudentAdapter.VH> {

    public interface OnStudentClickListener {
        void onStudentClick(BusStudentModel student);
    }

    private final Context context;
    private final List<BusStudentModel> list;
    private final OnStudentClickListener listener;

    public BusStudentAdapter(Context context, List<BusStudentModel> list, OnStudentClickListener listener) {
        this.context = context;
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_bus_student_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        BusStudentModel m = list.get(position);

        String name = m.studentName != null ? m.studentName : "?";
        h.tvAvatar.setText(name.isEmpty() ? "?" : String.valueOf(name.charAt(0)).toUpperCase());

        h.tvStudentName.setText(name);
        h.tvRegNo.setText(m.registerNo != null ? m.registerNo : "--");
        h.tvBusNumber.setText("Bus " + (m.busNumber != null ? m.busNumber : "--"));
        h.tvRoute.setText("Stop: " + (m.sector != null ? m.sector : "--"));

        String status = "ACTIVE";
        if (m.status != null) status = m.status.toUpperCase();
        h.tvStatus.setText(status);
        
        if ("ACTIVE".equalsIgnoreCase(status) || "APPROVED".equalsIgnoreCase(status)) {
            h.tvStatus.setTextColor(Color.parseColor("#10B981"));
        } else if ("PENDING".equalsIgnoreCase(status)) {
            h.tvStatus.setTextColor(Color.parseColor("#F59E0B"));
        } else {
            h.tvStatus.setTextColor(Color.parseColor("#EF4444"));
        }

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onStudentClick(m);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvAvatar, tvStudentName, tvRegNo,
                tvBusNumber, tvRoute, tvStatus;

        VH(@NonNull View v) {
            super(v);
            tvAvatar = v.findViewById(R.id.tvAvatar);
            tvStudentName = v.findViewById(R.id.tvStudentName);
            tvRegNo = v.findViewById(R.id.tvRegNo);
            tvBusNumber = v.findViewById(R.id.tvBusNumber);
            tvRoute = v.findViewById(R.id.tvRoute);
            tvStatus = v.findViewById(R.id.tvStatus);
        }
    }
}