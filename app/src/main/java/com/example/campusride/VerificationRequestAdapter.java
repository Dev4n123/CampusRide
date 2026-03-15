package com.example.campusride;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class VerificationRequestAdapter
        extends RecyclerView.Adapter<VerificationRequestAdapter.VH> {

    Context context;
    List<VerificationRequestModel> list;
    FirebaseFirestore db;

    public VerificationRequestAdapter(Context context,
                                      List<VerificationRequestModel> list) {
        this.context = context;
        this.list = list;
        this.db = FirebaseFirestore.getInstance();
    }

    @Override
    public VH onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_verification_request, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(VH h, int position) {

        VerificationRequestModel r = list.get(position);

        h.tvName.setText(r.name);
        h.tvReg.setText(r.regNo);
        h.tvPhone.setText(r.phone);
        h.tvBus.setText(r.bus);

        // 👁️ VIEW ID CARD
        h.btnViewId.setOnClickListener(v -> {
            Intent i = new Intent(context, ViewImageActivity.class);
            i.putExtra("path", r.idCard);
            context.startActivity(i);
        });

        // ✅ APPROVE
        h.btnApprove.setOnClickListener(v -> {

            // 1️⃣ Update request status
            db.collection("bus_requests")
                    .document(r.requestId)
                    .update("status", "APPROVED");

            // 2️⃣ Assign student to bus
            Map<String, Object> assign = new HashMap<>();
            assign.put("student_id", r.studentId);
            assign.put("route_id", r.routeId);

            db.collection("bus_assignments")
                    .add(assign)
                    .addOnSuccessListener(doc -> {
                        list.remove(position);
                        notifyItemRemoved(position);
                        Toast.makeText(context,
                                "Student Approved",
                                Toast.LENGTH_SHORT).show();
                    });
        });

        // ❌ REJECT
        h.btnReject.setOnClickListener(v -> {

            db.collection("bus_requests")
                    .document(r.requestId)
                    .update("status", "REJECTED")
                    .addOnSuccessListener(unused -> {
                        list.remove(position);
                        notifyItemRemoved(position);
                        Toast.makeText(context,
                                "Request Rejected",
                                Toast.LENGTH_SHORT).show();
                    });
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class VH extends RecyclerView.ViewHolder {

        TextView tvName, tvReg, tvPhone, tvBus;
        Button btnApprove, btnReject, btnViewId;

        VH(View v) {
            super(v);
            tvName = v.findViewById(R.id.tvName);
            tvReg = v.findViewById(R.id.tvReg);
            tvPhone = v.findViewById(R.id.tvPhone);
            tvBus = v.findViewById(R.id.tvBus);
            btnApprove = v.findViewById(R.id.btnApprove);
            btnReject = v.findViewById(R.id.btnReject);
            btnViewId = v.findViewById(R.id.btnViewId);
        }
    }
}
