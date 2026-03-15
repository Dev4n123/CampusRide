package com.example.campusride;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Map;

public class StopAdapter extends RecyclerView.Adapter<StopAdapter.ViewHolder> {

    private Context context;
    private List<Map<String, Object>> stops;

    public StopAdapter(Context context, List<Map<String, Object>> stops) {
        this.context = context;
        this.stops = stops;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_stop_view, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Map<String, Object> stop = stops.get(position);

        // Stop number (1-indexed)
        holder.tvStopNumber.setText(String.valueOf(position + 1));

        // Stop name
        String stopName = (String) stop.get("stop_name");
        holder.tvStopName.setText(stopName != null ? stopName : "Unknown Stop");

        // Morning and Evening times
        String morningTime = (String) stop.get("morning_time");
        String eveningTime = (String) stop.get("evening_time");

        String timeText = "Morning: " +
                (morningTime != null && !morningTime.isEmpty() ? morningTime : "--:--") +
                " • Evening: " +
                (eveningTime != null && !eveningTime.isEmpty() ? eveningTime : "--:--");

        holder.tvStopTime.setText(timeText);

        // Monthly fee
        Object feeObj = stop.get("semester_fee"); // ✅ CORRECT KEY

        String fee = "₹0";

        if (feeObj instanceof Long) {
            fee = "₹" + feeObj;
        } else if (feeObj instanceof Double) {
            fee = "₹" + ((Double) feeObj).intValue();
        } else if (feeObj instanceof String && !((String) feeObj).isEmpty()) {
            fee = "₹" + feeObj;
        }

        holder.tvStopFee.setText(fee);
    }


        @Override
    public int getItemCount() {
        return stops != null ? stops.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvStopNumber, tvStopName, tvStopTime, tvStopFee;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStopNumber = itemView.findViewById(R.id.tvStopNumber);
            tvStopName = itemView.findViewById(R.id.tvStopName);
            tvStopTime = itemView.findViewById(R.id.tvStopTime);
            tvStopFee = itemView.findViewById(R.id.tvStopFee);
        }
    }
}