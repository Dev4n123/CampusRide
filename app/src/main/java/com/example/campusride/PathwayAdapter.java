package com.example.campusride;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PathwayAdapter extends RecyclerView.Adapter<PathwayAdapter.ViewHolder> {

    private List<StopModel> stops;
    private int busCurrentStopIndex = -1;
    private float segmentProgress = 0.0f;
    private String nextStopETA = "";

    public PathwayAdapter(List<StopModel> stops) {
        this.stops = stops;
    }

    public void updateBusLocation(int currentStopIndex, float progress, String eta) {
        this.busCurrentStopIndex = currentStopIndex;
        this.segmentProgress = progress;
        this.nextStopETA = eta;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_pathway_stop, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        StopModel stop = stops.get(position);
        holder.tvStopName.setText(stop.stop_name);
        holder.tvStopTime.setText(stop.morning_time != null ? stop.morning_time : "");

        holder.lineTop.setVisibility(position == 0 ? View.INVISIBLE : View.VISIBLE);
        holder.lineBottom.setVisibility(position == stops.size() - 1 ? View.INVISIBLE : View.VISIBLE);

        // Reset translation for recycling
        holder.ivBusIcon.setTranslationY(0);

        if (position <= busCurrentStopIndex) {
            holder.viewStopDot.setBackgroundResource(R.drawable.bg_circle_green);
            holder.lineTop.setBackgroundColor(0xFF4CAF50);

            if (position < busCurrentStopIndex) {
                holder.lineBottom.setBackgroundColor(0xFF4CAF50);
                holder.ivStopStatus.setVisibility(View.VISIBLE);
                holder.ivBusIcon.setVisibility(View.GONE);
                holder.tvETA.setVisibility(View.GONE);
            } else {
                // Bus is currently on or after this stop
                holder.ivStopStatus.setVisibility(View.GONE);
                holder.ivBusIcon.setVisibility(View.VISIBLE);

                // Real-time Glide logic
                if (segmentProgress > 0 && position < stops.size() - 1) {
                    holder.lineBottom.setBackgroundColor(0xFFDDDDDD);
                    // Move the icon down based on progress between this stop and next
                    // 120 pixels is a safe height for the timeline segment in item_pathway_stop
                    float translationPx = segmentProgress * 120;
                    holder.ivBusIcon.setTranslationY(translationPx);
                    holder.tvETA.setVisibility(View.VISIBLE);
                    holder.tvETA.setText(nextStopETA != null ? " (" + nextStopETA + ")" : "");
                } else {
                    holder.lineBottom.setBackgroundColor(0xFFDDDDDD);
                    holder.tvETA.setVisibility(View.GONE);
                }
            }
        } else {
            holder.viewStopDot.setBackgroundResource(R.drawable.bg_circle_gray);
            holder.lineTop.setBackgroundColor(0xFFDDDDDD);
            holder.lineBottom.setBackgroundColor(0xFFDDDDDD);
            holder.ivStopStatus.setVisibility(View.GONE);
            holder.ivBusIcon.setVisibility(View.GONE);
            holder.tvETA.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return stops != null ? stops.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvStopName, tvStopTime, tvETA;
        View lineTop, lineBottom, viewStopDot;
        ImageView ivBusIcon, ivStopStatus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStopName = itemView.findViewById(R.id.tvStopName);
            tvStopTime = itemView.findViewById(R.id.tvStopTime);
            tvETA = itemView.findViewById(R.id.tvETA);
            lineTop = itemView.findViewById(R.id.lineTop);
            lineBottom = itemView.findViewById(R.id.lineBottom);
            viewStopDot = itemView.findViewById(R.id.viewStopDot);
            ivBusIcon = itemView.findViewById(R.id.ivBusIcon);
            ivStopStatus = itemView.findViewById(R.id.ivStopStatus);
        }
    }
}
