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

public class BusStaffAdapter extends RecyclerView.Adapter<BusStaffAdapter.VH> {

    public interface OnStaffClickListener {
        void onStaffClick(BusStaffModel staff);
    }

    private final Context context;
    private final List<BusStaffModel> list;
    private final OnStaffClickListener listener;

    public BusStaffAdapter(Context context, List<BusStaffModel> list, OnStaffClickListener listener) {
        this.context = context;
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_bus_staff_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        BusStaffModel m = list.get(position);

        String name = m.staffName != null ? m.staffName : "?";
        h.tvAvatar.setText(name.isEmpty() ? "?" : String.valueOf(name.charAt(0)).toUpperCase());

        h.tvStaffName.setText(name);
        h.tvStaffDept.setText(m.department != null ? m.department : "General Staff");
        h.tvBusNumber.setText("Bus " + (m.busNumber != null ? m.busNumber : "--"));
        h.tvSector.setText("Sector: " + (m.sector != null ? m.sector : "--"));

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onStaffClick(m);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvAvatar, tvStaffName, tvStaffDept,
                tvBusNumber, tvSector;

        VH(@NonNull View v) {
            super(v);
            tvAvatar = v.findViewById(R.id.tvAvatar);
            tvStaffName = v.findViewById(R.id.tvStaffName);
            tvStaffDept = v.findViewById(R.id.tvStaffDept);
            tvBusNumber = v.findViewById(R.id.tvBusNumber);
            tvSector = v.findViewById(R.id.tvSector);
        }
    }
}
