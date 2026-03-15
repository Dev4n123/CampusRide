package com.example.campusride;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

public class AdminRequestAdapter
        extends RecyclerView.Adapter<AdminRequestAdapter.VH> {

    Context context;
    List<RouteRequest> list;
    FirebaseFirestore db;

    public AdminRequestAdapter(Context context, List<RouteRequest> list) {
        this.context = context;
        this.list = list;
        this.db = FirebaseFirestore.getInstance();
    }

    static class VH extends RecyclerView.ViewHolder {

        TextView tvRoute, tvBus, tvDriver;
        Button btnApprove, btnReject;

        VH(View v) {
            super(v);
            tvRoute = v.findViewById(R.id.tvRoute);
            tvBus = v.findViewById(R.id.tvBus);
            tvDriver = v.findViewById(R.id.tvDriver);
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
        h.tvDriver.setText("Driver: " + r.driverName);

        // ================= APPROVE =================
        h.btnApprove.setOnClickListener(v -> {

            int p = h.getAdapterPosition();
            if (p == RecyclerView.NO_POSITION)
                return;

            String routeId = list.get(p).requestId;

            db.collection("routes")
                    .document(routeId)
                    .update("status", "APPROVED")
                    .addOnSuccessListener(unused -> {
                        list.remove(p);
                        notifyItemRemoved(p);
                        Toast.makeText(context,
                                "Route approved",
                                Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e -> Toast.makeText(context,
                            "Approval failed",
                            Toast.LENGTH_SHORT).show());
        });

        // ================= REJECT =================
        h.btnReject.setOnClickListener(v -> {

            int p = h.getAdapterPosition();
            if (p == RecyclerView.NO_POSITION)
                return;

            String routeId = list.get(p).requestId;

            db.collection("routes")
                    .document(routeId)
                    .delete()
                    .addOnSuccessListener(unused -> {
                        list.remove(p);
                        notifyItemRemoved(p);
                        Toast.makeText(context,
                                "Route rejected",
                                Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e -> Toast.makeText(context,
                            "Rejection failed",
                            Toast.LENGTH_SHORT).show());
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }
}
