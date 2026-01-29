package com.example.campusride;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class SubmissionAdapter extends RecyclerView.Adapter<SubmissionAdapter.VH> {

    public static final int MODE_STAFF = 1;
    public static final int MODE_INCHARGE = 2;

    Context context;
    List<Submission> list;
    DatabaseHelper db;
    int mode;

    // EXISTING CONSTRUCTOR (DO NOT REMOVE)
    public SubmissionAdapter(Context context, List<Submission> list) {
        this.context = context;
        this.list = list;
        this.mode = MODE_STAFF; // default
        db = new DatabaseHelper(context);
    }

    // NEW ROLE-AWARE CONSTRUCTOR
    public SubmissionAdapter(Context context, List<Submission> list, int mode) {
        this.context = context;
        this.list = list;
        this.mode = mode;
        db = new DatabaseHelper(context);
    }

    static class VH extends RecyclerView.ViewHolder {

        TextView tvRoute, tvBus, tvSector, tvRoutePoints, tvIncharge;
        LinearLayout layoutStops;
        Button btnApprove, btnReject, btnRequestChange;

        VH(View v) {
            super(v);
            tvRoute = v.findViewById(R.id.tvRoute);
            tvBus = v.findViewById(R.id.tvBus);
            tvSector = v.findViewById(R.id.tvSector);
            tvRoutePoints = v.findViewById(R.id.tvRoutePoints);
            tvIncharge = v.findViewById(R.id.tvIncharge);
            layoutStops = v.findViewById(R.id.layoutStops);

            btnApprove = v.findViewById(R.id.btnApprove);
            btnReject = v.findViewById(R.id.btnReject);
            btnRequestChange = v.findViewById(R.id.btnRequestChange);
        }
    }

    @Override
    public VH onCreateViewHolder(ViewGroup parent, int viewType) {
        return new VH(
                LayoutInflater.from(context)
                        .inflate(R.layout.item_dashboard_stat_pending, parent, false)
        );
    }

    @Override
    public void onBindViewHolder(VH h, int position) {

        Submission s = list.get(position);

        h.tvRoute.setText(s.routeName);
        h.tvBus.setText("Bus: " + s.busNumber);
        h.tvSector.setText("Sector: " + s.sector);
        h.tvRoutePoints.setText(s.startPoint + " → " + s.endPoint);
        h.tvIncharge.setText(
                "In-charge: " + s.inchargeName + " (" + s.inchargeContact + ")"
        );

        // ================= STOPS (SAFE) =================
        h.layoutStops.removeAllViews();

        if (s.stops == null) {
            s.stops = new ArrayList<>();
        }

        if (s.stops.isEmpty()) {
            TextView tv = new TextView(context);
            tv.setText("• No stops added");
            tv.setPadding(8, 4, 8, 4);
            h.layoutStops.addView(tv);
        } else {
            for (String stop : s.stops) {
                TextView tv = new TextView(context);
                tv.setText("• " + stop);
                tv.setPadding(8, 4, 8, 4);
                h.layoutStops.addView(tv);
            }
        }

        // ================= ROLE-BASED ACTIONS =================
        if (mode == MODE_STAFF) {

            h.btnApprove.setVisibility(View.VISIBLE);
            h.btnReject.setVisibility(View.VISIBLE);
            h.btnRequestChange.setVisibility(View.VISIBLE);

            h.btnApprove.setOnClickListener(v -> {
                db.approveRequest(s.requestId);
                Toast.makeText(context, "Approved", Toast.LENGTH_SHORT).show();
                list.remove(position);
                notifyItemRemoved(position);
            });

            h.btnReject.setOnClickListener(v -> {
                db.rejectRequest(s.requestId);
                Toast.makeText(context, "Rejected", Toast.LENGTH_SHORT).show();
                list.remove(position);
                notifyItemRemoved(position);
            });

            h.btnRequestChange.setOnClickListener(v -> {
                db.requestChange(s.requestId);
                Toast.makeText(context, "Change requested", Toast.LENGTH_SHORT).show();
                list.remove(position);
                notifyItemRemoved(position);
            });

        } else {
            // BUS IN-CHARGE → VIEW ONLY
            h.btnApprove.setVisibility(View.GONE);
            h.btnReject.setVisibility(View.GONE);
            h.btnRequestChange.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return list.size();
    }
}
