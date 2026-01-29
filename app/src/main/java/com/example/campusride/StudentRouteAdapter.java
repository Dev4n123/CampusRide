package com.example.campusride;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class StudentRouteAdapter
        extends RecyclerView.Adapter<StudentRouteAdapter.RouteViewHolder> {

    private Context context;
    private List<StudentRouteModel> routeList;

    // EXISTING CONSTRUCTOR (DO NOT REMOVE)
    public StudentRouteAdapter(List<StudentRouteModel> routeList) {
        this.routeList = routeList;
    }

    // REQUIRED CONSTRUCTOR
    public StudentRouteAdapter(Context context, List<StudentRouteModel> routeList) {
        this.context = context;
        this.routeList = routeList;
    }

    @NonNull
    @Override
    public RouteViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.bus_route_item, parent, false);
        return new RouteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull RouteViewHolder holder, int position) {

        StudentRouteModel model = routeList.get(position);

        holder.routeNumber.setText(model.busNumber);
        holder.routeName.setText(model.routeName);

        holder.seatsAvailable.setText(
                model.availableSeats + "/" + model.totalSeats + " seats"
        );

        holder.pickupPoint.setText(model.startPoint);
        holder.dropPoint.setText(model.endPoint);

        holder.timing.setText(model.timing);
        holder.monthlyFee.setText("₹" + model.fee);

        int percent = (model.availableSeats * 100) / model.totalSeats;
        holder.progressSeats.setProgress(percent);
        holder.seatsCount.setText(model.availableSeats + " available");

        // ✅ SELECT BUS → CONFIRM PAGE
        holder.selectBus.setOnClickListener(v -> {

            Intent intent = new Intent(context, ConfirmBusSelectionActivity.class);

            intent.putExtra("request_id", model.requestId);
            intent.putExtra("route_title", model.busNumber);
            intent.putExtra("route_name", model.routeName);
            intent.putExtra(
                    "route_path",
                    model.startPoint + " → " + model.endPoint
            );
            intent.putExtra("timing", model.timing);
            intent.putExtra("fee", model.fee);
            intent.putExtra("seats_left", model.availableSeats);

            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return routeList.size();
    }

    static class RouteViewHolder extends RecyclerView.ViewHolder {

        TextView routeNumber, routeName, seatsAvailable;
        TextView pickupPoint, dropPoint;
        TextView timing, monthlyFee;
        TextView seatsCount;
        ProgressBar progressSeats;
        Button selectBus;

        public RouteViewHolder(@NonNull View itemView) {
            super(itemView);

            routeNumber = itemView.findViewById(R.id.tvRouteNumber);
            routeName = itemView.findViewById(R.id.tvRouteName);
            seatsAvailable = itemView.findViewById(R.id.tvSeatsAvailable);

            pickupPoint = itemView.findViewById(R.id.tvPickupPoint);
            dropPoint = itemView.findViewById(R.id.tvDropPoint);

            timing = itemView.findViewById(R.id.tvTiming);
            monthlyFee = itemView.findViewById(R.id.tvMonthlyFee);

            progressSeats = itemView.findViewById(R.id.progressSeats);
            seatsCount = itemView.findViewById(R.id.tvSeatsCount);

            selectBus = itemView.findViewById(R.id.btnSelectBus);
        }
    }
}
