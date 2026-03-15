package com.example.campusride;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class AdminBusTrackingAdapter extends RecyclerView.Adapter<AdminBusTrackingAdapter.VH> {

    private Context context;
    private List<AdminBusTrackingModel> list;
    private AdminBusTrackingActivity activity;

    public AdminBusTrackingAdapter(Context context, List<AdminBusTrackingModel> list) {
        this.context = context;
        this.list = list;
        if (context instanceof AdminBusTrackingActivity) {
            this.activity = (AdminBusTrackingActivity) context;
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_admin_bus_tracking, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        AdminBusTrackingModel m = list.get(position);

        holder.tvBusNumber.setText(m.getBusNumber());
        holder.tvRouteInfo.setText(m.getRouteName());
        holder.tvStudentCount.setText(m.getTotalStudents() + " students");

        boolean isLive = "STARTED".equalsIgnoreCase(m.getStatus());
        holder.tvGpsStatusTag.setText(isLive ? "GPS ON" : "GPS OFF");
        holder.tvGpsStatusTag.setBackgroundResource(isLive ? R.drawable.bg_status_paid : R.drawable.bg_status_pending);
        holder.tvGpsStatusTag.setTextColor(isLive ? 0xFF2E7D32 : 0xFFD32F2F);

        holder.ivBusIcon.setBackgroundResource(isLive ? R.drawable.bg_circle_green : R.drawable.bg_circle_red);

        // Address & Last updated
        if (m.getLat() != null) {
            String addr = m.getLastAddress() != null ? m.getLastAddress() : "Location acquired";
            holder.tvCurrentAddress.setText(addr);
            holder.tvLatLong.setText(
                    "Lat: " + String.format("%.4f", m.getLat()) + "  |  Long: " + String.format("%.4f", m.getLng()));

            if (m.getTimestamp() != null) {
                long diff = System.currentTimeMillis() - m.getTimestamp().toDate().getTime();
                long mins = TimeUnit.MILLISECONDS.toMinutes(diff);
                if (mins < 1)
                    holder.tvLastUpdatedTime.setText("Updated just now");
                else
                    holder.tvLastUpdatedTime.setText("Updated " + mins + " min ago");
            }
        } else {
            holder.tvCurrentAddress.setText("Waiting for location signal...");
            holder.tvLastUpdatedTime.setText("N/A");
            holder.tvLatLong.setText("---");
        }

        // Action: TRACK (opens student tracking map)
        holder.btnTrack.setOnClickListener(v -> {
            Intent i = new Intent(context, BusTrackingActivity.class);
            i.putExtra("BUS_NUMBER", m.getBusNumber());
            i.putExtra("ROUTE_NAME", m.getRouteName());
            context.startActivity(i);
        });

        // Action: REMIND (only show if GPS OFF)
        holder.btnRemindDriver.setVisibility(isLive ? View.GONE : View.VISIBLE);
        holder.btnRemindDriver.setOnClickListener(v -> {
            if (activity != null)
                activity.sendGpsReminder(m);
        });

        // Click Card: Detailed Bottom Sheet
        holder.cardBody.setOnClickListener(v -> {
            if (activity != null)
                activity.showDetailedBottomSheet(m);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvBusNumber, tvRouteInfo, tvStudentCount, tvGpsStatusTag;
        TextView tvCurrentAddress, tvLastUpdatedTime, tvLatLong;
        ImageView ivBusIcon;
        View btnTrack, btnRemindDriver, cardBody;

        VH(View v) {
            super(v);
            tvBusNumber = v.findViewById(R.id.tvBusNumber);
            tvRouteInfo = v.findViewById(R.id.tvRouteInfo);
            tvStudentCount = v.findViewById(R.id.tvStudentCount);
            tvGpsStatusTag = v.findViewById(R.id.tvGpsStatusTag);
            tvCurrentAddress = v.findViewById(R.id.tvCurrentAddress);
            tvLastUpdatedTime = v.findViewById(R.id.tvLastUpdatedTime);
            tvLatLong = v.findViewById(R.id.tvLatLong);
            ivBusIcon = v.findViewById(R.id.ivBusIcon);
            btnTrack = v.findViewById(R.id.btnTrack);
            btnRemindDriver = v.findViewById(R.id.btnRemindDriver);
            cardBody = v.findViewById(R.id.cardBody);
        }
    }
}
