package com.example.campusride;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

public class AdminRequestBottomSheet {

    public interface OnActionDone {
        void onDone();
    }

    public static void show(Context context, AdminRequestModel m,
                            String mode, OnActionDone callback) {

        BottomSheetDialog dialog = new BottomSheetDialog(context);
        View view = LayoutInflater.from(context)
                .inflate(R.layout.bottom_sheet_admin_request, null);
        dialog.setContentView(view);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.getBehavior().setSkipCollapsed(true);

        // Generic labels if Staff
        boolean isStaff = "Staff".equalsIgnoreCase(m.role);
        TextView tvTitle = view.findViewById(view.getResources().getIdentifier("tvTitle", "id", context.getPackageName()));
        // If the title view doesn't have an ID, we'll find it by parent
        if (view instanceof LinearLayout) {
            View header = ((LinearLayout) view).getChildAt(0);
            if (header instanceof LinearLayout) {
                View textLayout = ((LinearLayout) header).getChildAt(0);
                if (textLayout instanceof LinearLayout) {
                    View title = ((LinearLayout) textLayout).getChildAt(0);
                    if (title instanceof TextView) {
                        ((TextView) title).setText(isStaff ? "Staff Details" : "Student Details");
                    }
                }
            }
        }

        TextView tvClose = view.findViewById(R.id.tvClose);
        if (tvClose != null) tvClose.setOnClickListener(v -> dialog.dismiss());

        LinearLayout btnCancelSheet = view.findViewById(R.id.btnCancelSheet);
        if (btnCancelSheet != null)
            btnCancelSheet.setOnClickListener(v -> dialog.dismiss());

        setText(view, R.id.tvStudentName, m.studentName);
        setText(view, R.id.tvRegNo,       m.studentRegNo);
        
        // Update labels for Staff
        updateLabel(view, R.id.tvStudentName, isStaff ? "Full Name:" : "Full Name:");
        updateLabel(view, R.id.tvRegNo,       isStaff ? "Staff ID:" : "Register No:");

        setText(view, R.id.tvPhone,       m.studentPhone);
        setText(view, R.id.tvAddress,     m.studentAddress);
        
        // Hide parent info for Staff
        View tvParentNameView = view.findViewById(R.id.tvParentName);
        if (isStaff && tvParentNameView != null) {
            // row → section card → hide section card
            android.view.ViewParent row = tvParentNameView.getParent();
            if (row != null) {
                android.view.ViewParent section = row.getParent();
                if (section instanceof View) {
                    ((View) section).setVisibility(View.GONE);
                }
            }
        } else {
            setText(view, R.id.tvParentName,  m.parentName);
            setText(view, R.id.tvParentPhone, m.parentPhone);
        }

        setText(view, R.id.tvBusNumber,   m.busNumber);
        setText(view, R.id.tvRouteName,   m.routeName);
        setText(view, R.id.tvSector,      m.sector);
        setText(view, R.id.tvSelectedStop, m.selectedStop);

        String stop = (m.selectedStop != null && !m.selectedStop.isEmpty())
                ? m.selectedStop : "-";
        setText(view, R.id.tvMorningPickup,
                (m.morningPickup != null && !m.morningPickup.isEmpty())
                        ? m.morningPickup : stop);
        setText(view, R.id.tvEveningDrop,
                (m.eveningDrop != null && !m.eveningDrop.isEmpty())
                        ? m.eveningDrop : stop);

        setText(view, R.id.tvFee,
                m.fee > 0 ? "₹" + (int) m.fee : "N/A");
        setText(view, R.id.tvPaymentStatus,
                (m.paymentStatus != null && !m.paymentStatus.isEmpty())
                        ? m.paymentStatus : "PENDING");

        TextView tvPayStatus = view.findViewById(R.id.tvPaymentStatus);
        if (tvPayStatus != null)
            tvPayStatus.setTextColor("PAID".equalsIgnoreCase(m.paymentStatus)
                    ? 0xFF2E7D32 : 0xFFE53935);

        ImageView ivIdCard = view.findViewById(R.id.ivIdCard);
        if (ivIdCard != null && m.idCardUrl != null && !m.idCardUrl.isEmpty()) {
            Glide.with(context).load(m.idCardUrl)
                    .placeholder(R.drawable.ic_profile)
                    .error(R.drawable.ic_profile)
                    .into(ivIdCard);
            ivIdCard.setOnClickListener(v -> {
                Dialog imgDialog = new Dialog(context,
                        android.R.style.Theme_Black_NoTitleBar_Fullscreen);
                ImageView fullImg = new ImageView(context);
                fullImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
                Glide.with(context).load(m.idCardUrl).into(fullImg);
                imgDialog.setContentView(fullImg);
                fullImg.setOnClickListener(vv -> imgDialog.dismiss());
                imgDialog.show();
            });
        }

        LinearLayout layoutActions = view.findViewById(R.id.layoutActions);
        LinearLayout btnApprove   = view.findViewById(R.id.btnApprove);
        LinearLayout btnReject    = view.findViewById(R.id.btnReject);

        if ("VIEW".equals(mode)) {
            if (layoutActions != null) layoutActions.setVisibility(View.GONE);
        } else {
            if (layoutActions != null) layoutActions.setVisibility(View.VISIBLE);

            if (btnApprove != null)
                btnApprove.setOnClickListener(v ->
                        approveRequest(context, m, () -> {
                            dialog.dismiss();
                            if (callback != null) callback.onDone();
                        }));

            if (btnReject != null)
                btnReject.setOnClickListener(v ->
                        showRejectDialog(context, m, () -> {
                            dialog.dismiss();
                            if (callback != null) callback.onDone();
                        }));
        }

        dialog.show();
    }

    private static void updateLabel(View root, int id, String label) {
        View v = root.findViewById(id);
        if (v != null && v.getParent() instanceof LinearLayout) {
            LinearLayout row = (LinearLayout) v.getParent();
            if (row.getChildAt(0) instanceof TextView) {
                ((TextView) row.getChildAt(0)).setText(label);
            }
        }
    }

    public static void approveRequest(Context context, AdminRequestModel m,
                                      OnActionDone callback) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        WriteBatch batch = db.batch();

        // 1. Update Request Status
        Map<String, Object> requestUpdate = new HashMap<>();
        requestUpdate.put("status",             "APPROVED");
        requestUpdate.put("admin_remark",       "");
        requestUpdate.put("reviewed_timestamp", Timestamp.now());
        requestUpdate.put("reviewed_by",        "Admin");

        batch.update(db.collection("bus_requests").document(m.requestId), requestUpdate);

        // 2. Create Assignment
        Map<String, Object> assignment = new HashMap<>();
        assignment.put("student_id",     m.studentId);
        assignment.put("route_id",       m.routeId != null ? m.routeId : m.routeName);
        assignment.put("route_name",     m.routeName);
        assignment.put("bus_number",     m.busNumber);
        assignment.put("sector",         m.sector);
        assignment.put("selected_stop",  m.selectedStop);
        assignment.put("timing",         m.timing);
        assignment.put("fee",            m.fee);
        assignment.put("student_name",   m.studentName);
        assignment.put("student_reg_no", m.studentRegNo);
        assignment.put("student_phone",  m.studentPhone);
        assignment.put("assigned_at",    Timestamp.now());
        assignment.put("status",         "ACTIVE");
        assignment.put("role",           m.role != null ? m.role : "Student");

        batch.set(db.collection("bus_assignments").document(), assignment);

        // 3. If Staff, update user document directly (CRITICAL for management pages)
        if ("Staff".equalsIgnoreCase(m.role)) {
            Map<String, Object> userUpdate = new HashMap<>();
            userUpdate.put("bus_number", m.busNumber);
            userUpdate.put("sector", m.sector);
            userUpdate.put("assigned_stop", m.selectedStop);
            batch.update(db.collection("users").document(m.studentId), userUpdate);
        }

        batch.commit().addOnSuccessListener(unused -> {
            // Decrement seat
            decrementSeat(db, m.routeId, m.busNumber, context);

            NotificationHelper.createNotification(
                    m.studentId,
                    "✅ Bus Request Approved",
                    "Your bus request has been approved! Welcome aboard.",
                    "BUS_REQUEST_APPROVED");

            Toast.makeText(context,
                    ( "Staff".equalsIgnoreCase(m.role) ? "Staff" : "Student" ) + " approved successfully!",
                    Toast.LENGTH_SHORT).show();

            if (callback != null) callback.onDone();
        }).addOnFailureListener(e -> 
            Toast.makeText(context, "Approval failed: " + e.getMessage(), Toast.LENGTH_LONG).show()
        );
    }

    public static void showRejectDialog(Context context, AdminRequestModel m,
                                        OnActionDone callback) {
        EditText input = new EditText(context);
        input.setHint("Enter reason for rejection...");
        input.setPadding(40, 20, 40, 20);

        new AlertDialog.Builder(context)
                .setTitle("Rejection Reason")
                .setView(input)
                .setPositiveButton("Reject", (d, which) -> {
                    String remark = input.getText().toString().trim();
                    if (remark.isEmpty()) {
                        Toast.makeText(context,
                                "Please provide a reason",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    rejectRequest(context, m, remark, callback);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void rejectRequest(Context context, AdminRequestModel m,
                                      String remark, OnActionDone callback) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        Map<String, Object> update = new HashMap<>();
        update.put("status",             "REJECTED");
        update.put("admin_remark",       remark);
        update.put("reviewed_timestamp", Timestamp.now());
        update.put("reviewed_by",        "Admin");

        db.collection("bus_requests")
                .document(m.requestId)
                .update(update)
                .addOnSuccessListener(unused -> {
                    NotificationHelper.createNotification(
                            m.studentId,
                            "❌ Bus Request Rejected",
                            "Your bus request was rejected. Reason: " + remark,
                            "BUS_REQUEST_REJECTED");

                    Toast.makeText(context,
                            "Request rejected successfully",
                            Toast.LENGTH_SHORT).show();

                    if (callback != null) callback.onDone();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(context,
                                "Failed to reject: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    public static void decrementSeat(FirebaseFirestore db,
                                     String routeId,
                                     String busNumber,
                                     Context context) {
        if (routeId != null && !routeId.trim().isEmpty()) {
            db.collection("routes").document(routeId).get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) doDecrement(db, doc, context);
                        else if (busNumber != null)
                            decrementByBusNumber(db, busNumber, context);
                    })
                    .addOnFailureListener(e -> {
                        if (busNumber != null)
                            decrementByBusNumber(db, busNumber, context);
                    });
        } else if (busNumber != null && !busNumber.trim().isEmpty()) {
            decrementByBusNumber(db, busNumber, context);
        }
    }

    private static void decrementByBusNumber(FirebaseFirestore db,
                                             String busNumber,
                                             Context context) {
        db.collection("routes")
                .whereEqualTo("bus_number", busNumber)
                .limit(1)
                .get()
                .addOnSuccessListener(snap -> {
                    if (!snap.isEmpty())
                        doDecrement(db, snap.getDocuments().get(0), context);
                });
    }

    private static void doDecrement(FirebaseFirestore db,
                                    DocumentSnapshot doc,
                                    Context context) {
        long totalSeats = 0;
        Object totalObj = doc.get("total_seats");
        if (totalObj instanceof Number)
            totalSeats = ((Number) totalObj).longValue();

        long availableSeats;
        Object availObj = doc.get("available_seats");

        if (availObj instanceof Number) {
            availableSeats = ((Number) availObj).longValue();
        } else {
            availableSeats = totalSeats;
        }

        long newSeats = Math.max(0, availableSeats - 1);

        db.collection("routes")
                .document(doc.getId())
                .update("available_seats", newSeats);
    }

    private static void setText(View root, int id, String value) {
        TextView tv = root.findViewById(id);
        if (tv != null)
            tv.setText(value != null && !value.isEmpty() ? value : "-");
    }
}