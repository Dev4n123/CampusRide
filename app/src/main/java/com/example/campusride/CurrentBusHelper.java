package com.example.campusride;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class CurrentBusHelper {

    public static void loadFeeSection(Context ctx,
                                      com.google.firebase.firestore.DocumentSnapshot doc,
                                      TextView tvNextDueDate,
                                      TextView tvDaysRemaining,
                                      TextView tvFeeAmount,
                                      TextView tvUrgentBadge,
                                      LinearLayout llFeeWarning,
                                      TextView tvFeeWarningMsg,
                                      double fee) {

        // Override fee if stored on doc
        Object feeOverride = doc.get("fee_per_six_months");
        if (feeOverride instanceof Number)
            fee = ((Number) feeOverride).doubleValue();

        Timestamp lastPaidTs = doc.getTimestamp("last_paid_date");
        Timestamp assignedTs = doc.getTimestamp("assigned_at");

        Calendar cal = Calendar.getInstance();
        if (lastPaidTs != null)      cal.setTime(lastPaidTs.toDate());
        else if (assignedTs != null) cal.setTime(assignedTs.toDate());
        cal.add(Calendar.MONTH, 6);

        long diffDays = TimeUnit.MILLISECONDS
                .toDays(cal.getTimeInMillis() - System.currentTimeMillis());

        SimpleDateFormat sdf = new SimpleDateFormat("MMMM d, yyyy", Locale.getDefault());
        if (tvNextDueDate   != null) tvNextDueDate.setText(sdf.format(cal.getTime()));
        if (tvDaysRemaining != null) tvDaysRemaining.setText(String.valueOf(Math.max(diffDays, 0)));
        if (tvFeeAmount     != null) tvFeeAmount.setText(String.format(Locale.getDefault(), "%.0f", fee));

        if (diffDays <= 10 && diffDays >= 0) {
            if (tvUrgentBadge != null) tvUrgentBadge.setVisibility(View.VISIBLE);
            if (llFeeWarning  != null) llFeeWarning.setVisibility(View.VISIBLE);
            if (tvFeeWarningMsg != null)
                tvFeeWarningMsg.setText("Payment due soon! Please pay before "
                        + sdf.format(cal.getTime()) + " to avoid service interruption.");
        } else if (diffDays < 0) {
            if (tvUrgentBadge != null) {
                tvUrgentBadge.setVisibility(View.VISIBLE);
                tvUrgentBadge.setText("Overdue");
            }
            if (llFeeWarning  != null) llFeeWarning.setVisibility(View.VISIBLE);
            if (tvFeeWarningMsg != null)
                tvFeeWarningMsg.setText("Your fee payment is overdue! Please pay immediately.");
        }
    }

    public static void setupButtons(Context ctx, String userId, String routeId,
                                    String assignmentId, double fee,
                                    Timestamp assignedAt,
                                    Button btnTrack, Button btnRequestChange,
                                    Button btnCancelBus, Button btnPayNow,
                                    Button btnPaymentHistory) {

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        if (btnTrack != null)
            btnTrack.setOnClickListener(v ->
                    Toast.makeText(ctx, "Live tracking coming soon", Toast.LENGTH_SHORT).show());

        if (btnRequestChange != null)
            btnRequestChange.setOnClickListener(v ->
                    new AlertDialog.Builder(ctx)
                            .setTitle("Request Bus Change")
                            .setMessage("Are you sure you want to request a bus change?")
                            .setPositiveButton("Yes", (d, w) -> {
                                Map<String, Object> req = new HashMap<>();
                                req.put("student_id",    userId);
                                req.put("assignment_id", assignmentId);
                                req.put("route_id",      routeId);
                                req.put("type",          "CHANGE");
                                req.put("status",        "PENDING");
                                req.put("requested_at",  Timestamp.now());
                                db.collection("change_requests").add(req)
                                        .addOnSuccessListener(r ->
                                                Toast.makeText(ctx, "Bus change request submitted!", Toast.LENGTH_LONG).show())
                                        .addOnFailureListener(e ->
                                                Toast.makeText(ctx, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                            })
                            .setNegativeButton("No", null)
                            .show());

        if (btnCancelBus != null)
            btnCancelBus.setOnClickListener(v ->
                    new AlertDialog.Builder(ctx)
                            .setTitle("Cancel Bus")
                            .setMessage("Cancel your bus subscription? Awaiting admin approval.")
                            .setPositiveButton("Yes, Cancel", (d, w) -> {
                                Map<String, Object> req = new HashMap<>();
                                req.put("student_id",    userId);
                                req.put("assignment_id", assignmentId);
                                req.put("route_id",      routeId);
                                req.put("status",        "PENDING");
                                req.put("requested_at",  Timestamp.now());
                                db.collection("cancel_requests").add(req)
                                        .addOnSuccessListener(r ->
                                                Toast.makeText(ctx, "Cancel request submitted.", Toast.LENGTH_LONG).show())
                                        .addOnFailureListener(e ->
                                                Toast.makeText(ctx, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                            })
                            .setNegativeButton("No", null)
                            .show());

        if (btnPayNow != null)
            btnPayNow.setOnClickListener(v ->
                    Toast.makeText(ctx, "Payment gateway coming soon", Toast.LENGTH_SHORT).show());

        if (btnPaymentHistory != null)
            btnPaymentHistory.setOnClickListener(v ->
                    Toast.makeText(ctx, "Payment history coming soon", Toast.LENGTH_SHORT).show());
    }
}