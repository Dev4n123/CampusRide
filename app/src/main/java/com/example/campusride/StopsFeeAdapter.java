package com.example.campusride;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class StopsFeeAdapter extends RecyclerView.Adapter<StopsFeeAdapter.StopVH> {

    Context context;
    List<TempBusStop> stops;

    public StopsFeeAdapter(Context context, List<TempBusStop> stops) {
        this.context = context;
        this.stops   = stops;
    }

    @Override
    public StopVH onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_stop_fee, parent, false);
        return new StopVH(v);
    }

    @Override
    public void onBindViewHolder(StopVH h, int position) {
        TempBusStop stop = stops.get(position);

        // Alternating row background
        h.itemView.setBackgroundColor(
                position % 2 == 0 ? Color.WHITE : Color.parseColor("#F5F7FA"));

        h.tvStopName.setText(stop.stopName != null ? stop.stopName : "-");
        h.tvDailyFee.setText(stop.dailyFee   > 0 ? "₹" + stop.dailyFee   : "-");
        h.tvWeeklyFee.setText(stop.weeklyFee  > 0 ? "₹" + stop.weeklyFee  : "-");
        h.tvMonthlyFee.setText(stop.monthlyFee > 0 ? "₹" + stop.monthlyFee : "-");
        h.tvSemesterFee.setText(stop.semesterFee > 0 ? "₹" + stop.semesterFee : "-");
    }

    @Override
    public int getItemCount() {
        return stops != null ? stops.size() : 0;
    }

    static class StopVH extends RecyclerView.ViewHolder {
        TextView tvStopName, tvDailyFee, tvWeeklyFee, tvMonthlyFee, tvSemesterFee;

        public StopVH(View v) {
            super(v);
            tvStopName    = v.findViewById(R.id.tvStopName);
            tvDailyFee    = v.findViewById(R.id.tvDailyFee);
            tvWeeklyFee   = v.findViewById(R.id.tvWeeklyFee);
            tvMonthlyFee  = v.findViewById(R.id.tvMonthlyFee);
            tvSemesterFee = v.findViewById(R.id.tvSemesterFee);
        }
    }
}