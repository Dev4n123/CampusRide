package com.example.campusride;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminCancelAdapter
        extends RecyclerView.Adapter<AdminCancelAdapter.VH> {

    private final Context context;
    private final List<CancellationHistoryModel> list;
    private final boolean isTempCancel; // ✅ true = temp bus cancellation

    private final SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());

    // ✅ Original constructor — permanent bus cancellations
    public AdminCancelAdapter(Context context,
            List<CancellationHistoryModel> list) {
        this.context = context;
        this.list = list;
        this.isTempCancel = false;
    }

    // ✅ New constructor — pass true for temp bus cancellations
    public AdminCancelAdapter(Context context,
            List<CancellationHistoryModel> list,
            boolean isTempCancel) {
        this.context = context;
        this.list = list;
        this.isTempCancel = isTempCancel;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_cancel_pending, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        CancellationHistoryModel m = list.get(pos);

        h.tvStudentName.setText(m.studentName != null ? m.studentName : "Unknown");
        h.tvStudentEmail.setText(m.studentEmail != null ? m.studentEmail : m.studentId);
        h.tvBusNumber.setText(m.busNumber != null ? "Bus " + m.busNumber : "Bus --");
        h.tvRouteName.setText(m.routeName != null ? m.routeName : "--");
        h.tvDate.setText(m.requestedAt != null ? sdf.format(m.requestedAt) : "--");

        h.btnApprove.setOnClickListener(v -> updateCancelStatus(m, "APPROVED", pos));
        h.btnReject.setOnClickListener(v -> updateCancelStatus(m, "REJECTED", pos));
    }

    // ══════════════════════════════════════════════════════════════════
    // UPDATE STATUS — branches on isTempCancel
    // ══════════════════════════════════════════════════════════════════

    private void updateCancelStatus(CancellationHistoryModel m,
            String status, int pos) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        Map<String, Object> update = new HashMap<>();
        update.put("status", status);
        update.put("reviewed_at", Timestamp.now());

        if (isTempCancel) {
            // ✅ TEMP BUS CANCELLATION — update temp_bus_cancel_requests
            db.collection("temp_bus_cancel_requests").document(m.docId)
                    .update(update)
                    .addOnSuccessListener(unused -> {
                        if ("APPROVED".equals(status)) {
                            approveTempCancellation(db, m);
                        }
                        removeItem(pos, status);
                    })
                    .addOnFailureListener(e -> Toast.makeText(context,
                            "Failed: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show());
        } else {
            // ✅ PERMANENT BUS CANCELLATION — update cancel_requests
            db.collection("cancel_requests").document(m.docId)
                    .update(update)
                    .addOnSuccessListener(unused -> {
                        if ("APPROVED".equals(status) && m.studentId != null) {
                            approvePermanentCancellation(db, m);
                        }
                        removeItem(pos, status);
                    })
                    .addOnFailureListener(e -> Toast.makeText(context,
                            "Failed: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show());
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // APPROVE TEMP CANCELLATION
    // Marks the linked temporary_bus_requests doc as CANCELLED
    // The student's real-time listener fires → redirects to normal dashboard
    // ══════════════════════════════════════════════════════════════════

    private void approveTempCancellation(FirebaseFirestore db,
            CancellationHistoryModel m) {
        if (m.requestId != null && !m.requestId.isEmpty()) {
            // ✅ Direct update using stored request_id
            db.collection("temporary_bus_requests")
                    .document(m.requestId)
                    .update("status", "CANCELLED")
                    .addOnFailureListener(e -> Toast.makeText(context,
                            "Warning: could not update temp bus status: "
                                    + e.getMessage(),
                            Toast.LENGTH_SHORT).show());
        } else if (m.studentId != null) {
            // ✅ Fallback — query by student_id if requestId not stored
            db.collection("temporary_bus_requests")
                    .whereEqualTo("student_id", m.studentId)
                    .whereEqualTo("status", "APPROVED")
                    .get()
                    .addOnSuccessListener(snap -> {
                        for (com.google.firebase.firestore.QueryDocumentSnapshot d : snap) {
                            d.getReference().update("status", "CANCELLED");
                        }
                    });
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // APPROVE PERMANENT CANCELLATION
    // 1. Marks bus_requests doc as CANCELLED
    // 2. Deletes the bus_assignments document so parent dashboard
    // correctly shows "No Bus Selected"
    // ══════════════════════════════════════════════════════════════════

    private void approvePermanentCancellation(FirebaseFirestore db,
            CancellationHistoryModel m) {
        // Step 1: Cancel the bus_requests entry
        db.collection("bus_requests")
                .whereEqualTo("student_id", m.studentId)
                .whereEqualTo("status", "APPROVED")
                .get()
                .addOnSuccessListener(snap -> {
                    for (com.google.firebase.firestore.QueryDocumentSnapshot d : snap) {
                        d.getReference().update("status", "CANCELLED");
                    }
                });

        // Step 2: Delete (or mark CANCELLED) the bus_assignments document
        // so the parent dashboard no longer sees an ACTIVE assignment
        db.collection("bus_assignments")
                .whereEqualTo("student_id", m.studentId)
                .whereEqualTo("status", "ACTIVE")
                .get()
                .addOnSuccessListener(snap -> {
                    for (com.google.firebase.firestore.QueryDocumentSnapshot d : snap) {
                        // Delete the document entirely — cleanest approach
                        d.getReference().delete()
                                .addOnFailureListener(e -> Toast.makeText(context,
                                        "Warning: could not remove bus assignment: "
                                                + e.getMessage(),
                                        Toast.LENGTH_SHORT).show());
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(context,
                        "Warning: could not query bus assignments: "
                                + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
    }

    // ══════════════════════════════════════════════════════════════════
    // REMOVE ITEM FROM LIST
    // ══════════════════════════════════════════════════════════════════

    private void removeItem(int pos, String status) {
        if (pos < list.size()) {
            list.remove(pos);
            notifyItemRemoved(pos);
            notifyItemRangeChanged(pos, list.size());
        }
        Toast.makeText(context,
                "Cancellation " + status.toLowerCase() + "d",
                Toast.LENGTH_SHORT).show();
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    // ══════════════════════════════════════════════════════════════════
    // VIEW HOLDER
    // ══════════════════════════════════════════════════════════════════

    static class VH extends RecyclerView.ViewHolder {
        TextView tvStudentName, tvStudentEmail, tvBusNumber, tvRouteName, tvDate;
        LinearLayout btnApprove, btnReject;

        VH(@NonNull View v) {
            super(v);
            tvStudentName = v.findViewById(R.id.tvStudentName);
            tvStudentEmail = v.findViewById(R.id.tvStudentEmail);
            tvBusNumber = v.findViewById(R.id.tvBusNumber);
            tvRouteName = v.findViewById(R.id.tvRouteName);
            tvDate = v.findViewById(R.id.tvRequestDate);
            btnApprove = v.findViewById(R.id.btnApprove);
            btnReject = v.findViewById(R.id.btnReject);
        }
    }
}