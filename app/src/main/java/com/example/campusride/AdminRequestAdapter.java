package com.example.campusride;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class AdminRequestAdapter extends RecyclerView.Adapter<AdminRequestAdapter.VH> {

    Context context;
    List<RouteRequest> list;
    DatabaseHelper db;

    public AdminRequestAdapter(Context context, List<RouteRequest> list) {
        this.context = context;
        this.list = list;
        this.db = new DatabaseHelper(context);
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvRoute, tvBus, tvIncharge;
        Button btnApprove, btnReject;

        VH(View v) {
            super(v);
            tvRoute = v.findViewById(R.id.tvRoute);
            tvBus = v.findViewById(R.id.tvBus);
            tvIncharge = v.findViewById(R.id.tvIncharge);
            btnApprove = v.findViewById(R.id.btnApprove);
            btnReject = v.findViewById(R.id.btnReject);
        }
    }

    @Override
    public VH onCreateViewHolder(ViewGroup p, int v) {
        return new VH(LayoutInflater.from(context)
                .inflate(R.layout.item_admin_request, p, false));
    }

    @Override
    public void onBindViewHolder(VH h, int pos) {

        RouteRequest r = list.get(pos);

        h.tvRoute.setText(r.routeName);
        h.tvBus.setText("Bus: " + r.busNumber);
        h.tvIncharge.setText("In-charge: " + r.inchargeName);

        h.btnApprove.setOnClickListener(v -> {
            int p = h.getAdapterPosition();
            if (p == RecyclerView.NO_POSITION) return;

            db.approveRequest(list.get(p).requestId);
            list.remove(p);
            notifyItemRemoved(p);
        });

        h.btnReject.setOnClickListener(v -> {
            int p = h.getAdapterPosition();
            if (p == RecyclerView.NO_POSITION) return;

            db.rejectRequest(list.get(p).requestId);
            list.remove(p);
            notifyItemRemoved(p);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }
}
