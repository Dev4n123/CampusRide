package com.example.campusride;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.concurrent.TimeUnit;

public class AdminBusDetailBottomSheet extends BottomSheetDialogFragment {

    private AdminBusTrackingModel m;

    public AdminBusDetailBottomSheet(AdminBusTrackingModel m) {
        this.m = m;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NORMAL, R.style.BottomSheetDialogTheme);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.layout_admin_bus_detail_sheet, container, false);

        LinearLayout layoutSheetHeader = v.findViewById(R.id.layoutSheetHeader);
        TextView tvSheetBusNumber = v.findViewById(R.id.tvSheetBusNumber);
        TextView tvSheetGpsStatus = v.findViewById(R.id.tvSheetGpsStatus);
        View dotStatusSheet = v.findViewById(R.id.dotStatusSheet);

        TextView tvSheetAddress = v.findViewById(R.id.tvSheetAddress);
        TextView tvSheetLat = v.findViewById(R.id.tvSheetLat);
        TextView tvSheetLng = v.findViewById(R.id.tvSheetLng);
        TextView tvSheetLastUpdate = v.findViewById(R.id.tvSheetLastUpdate);

        TextView tvSheetBusNum2 = v.findViewById(R.id.tvSheetBusNum2);
        TextView tvSheetSeats = v.findViewById(R.id.tvSheetSeats);
        TextView tvSheetRoute = v.findViewById(R.id.tvSheetRoute);
        TextView tvSheetStudentCount = v.findViewById(R.id.tvSheetStudentCount);

        TextView tvSheetDriverName = v.findViewById(R.id.tvSheetDriverName);
        TextView tvSheetDriverPhone = v.findViewById(R.id.tvSheetDriverPhone);

        LinearLayout layoutSheetGpsStatus = v.findViewById(R.id.layoutSheetGpsStatus);
        ImageView ivSheetGpsIcon = v.findViewById(R.id.ivSheetGpsIcon);
        TextView tvSheetGpsMain = v.findViewById(R.id.tvSheetGpsMain);
        TextView tvSheetGpsSub = v.findViewById(R.id.tvSheetGpsSub);
        View btnSheetRemind = v.findViewById(R.id.btnSheetRemind);

        // Bind Data
        boolean isLive = "STARTED".equalsIgnoreCase(m.getStatus());
        tvSheetBusNumber.setText(m.getBusNumber());
        tvSheetGpsStatus.setText(isLive ? "GPS Active" : "GPS Inactive");
        layoutSheetHeader.setBackgroundColor(isLive ? 0xFF4CAF50 : 0xFFD32F2F);
        dotStatusSheet.setBackgroundResource(isLive ? R.drawable.bg_circle_green : R.drawable.bg_circle_red);

        tvSheetBusNum2.setText(m.getBusNumber());
        tvSheetSeats.setText(String.valueOf(m.getTotalSeats()));
        tvSheetRoute.setText(m.getRouteName());
        tvSheetStudentCount.setText(m.getTotalStudents() + " / " + m.getTotalSeats());

        tvSheetDriverName.setText(m.getDriverName());
        tvSheetDriverPhone.setText(m.getDriverPhone());

        if (m.getLat() != null) {
            tvSheetAddress.setText(m.getLastAddress() != null ? m.getLastAddress() : "Location acquired");
            tvSheetLat.setText(String.format("%.6f", m.getLat()));
            tvSheetLng.setText(String.format("%.6f", m.getLng()));
            if (m.getTimestamp() != null) {
                long diff = System.currentTimeMillis() - m.getTimestamp().toDate().getTime();
                long mins = TimeUnit.MILLISECONDS.toMinutes(diff);
                tvSheetLastUpdate.setText("🕒 Last updated: " + (mins < 1 ? "just now" : mins + " min ago"));
            }
        } else {
            tvSheetAddress.setText("Signal Lost");
            tvSheetLat.setText("---");
            tvSheetLng.setText("---");
            tvSheetLastUpdate.setText("🕒 No signal received");
        }

        // GPS Panel style
        if (isLive) {
            layoutSheetGpsStatus.setBackgroundResource(R.drawable.bg_status_paid);
            ivSheetGpsIcon.setImageResource(R.drawable.ic_location);
            ivSheetGpsIcon.setColorFilter(0xFF2E7D32);
            tvSheetGpsMain.setText("GPS Tracking Active");
            tvSheetGpsMain.setTextColor(0xFF2E7D32);
            tvSheetGpsSub.setText("This bus is being tracked in real-time");
            tvSheetGpsSub.setTextColor(0xFF2E7D32);
            btnSheetRemind.setVisibility(View.GONE);
        } else {
            layoutSheetGpsStatus.setBackgroundResource(R.drawable.bg_status_pending);
            ivSheetGpsIcon.setImageResource(R.drawable.ic_notifications);
            ivSheetGpsIcon.setColorFilter(0xFFD32F2F);
            tvSheetGpsMain.setText("GPS Not Active");
            tvSheetGpsMain.setTextColor(0xFFD32F2F);
            tvSheetGpsSub.setText("This bus's GPS is currently turned off.\nSend a reminder to the driver.");
            tvSheetGpsSub.setTextColor(0xFFD32F2F);
            btnSheetRemind.setVisibility(View.VISIBLE);
        }

        v.findViewById(R.id.btnBackSheet).setOnClickListener(v1 -> dismiss());
        btnSheetRemind.setOnClickListener(v1 -> {
            if (getActivity() instanceof AdminBusTrackingActivity) {
                ((AdminBusTrackingActivity) getActivity()).sendGpsReminder(m);
            }
            dismiss();
        });

        return v;
    }
}
