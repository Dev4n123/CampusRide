package com.example.campusride;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class UpiPinActivity extends AppCompatActivity {

    private final View[] dots = new View[4];
    private final StringBuilder pin = new StringBuilder();

    double amount;
    String studentId, requestId, routeId;
    boolean isTempBus; // ✅ routes post-payment correctly
    int semesterNumber; // ✅ for semester fee payments
    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upi_pin);

        amount = getIntent().getDoubleExtra("AMOUNT", 0);
        studentId = getIntent().getStringExtra("STUDENT_ID");
        requestId = getIntent().getStringExtra("REQUEST_ID");
        routeId = getIntent().getStringExtra("ROUTE_ID");
        isTempBus = getIntent().getBooleanExtra("IS_TEMP_BUS", false); // ✅
        semesterNumber = getIntent().getIntExtra("SEMESTER_NUMBER", 0); // ✅
        db = FirebaseFirestore.getInstance();

        TextView tvAmount = findViewById(R.id.tvPinAmount);
        tvAmount.setText("₹" + String.format("%.0f", amount));

        dots[0] = findViewById(R.id.dot1);
        dots[1] = findViewById(R.id.dot2);
        dots[2] = findViewById(R.id.dot3);
        dots[3] = findViewById(R.id.dot4);

        int[] keyIds = {
                R.id.key0, R.id.key1, R.id.key2, R.id.key3,
                R.id.key4, R.id.key5, R.id.key6, R.id.key7,
                R.id.key8, R.id.key9
        };
        String[] keyVals = { "0", "1", "2", "3", "4", "5", "6", "7", "8", "9" };

        for (int i = 0; i < keyIds.length; i++) {
            final String val = keyVals[i];
            findViewById(keyIds[i]).setOnClickListener(v -> addDigit(val));
        }

        findViewById(R.id.keyBackspace).setOnClickListener(v -> removeDigit());
        findViewById(R.id.keyConfirm).setOnClickListener(v -> {
            if (pin.length() == 4)
                confirmPayment();
        });
    }

    private void addDigit(String d) {
        if (pin.length() >= 4)
            return;
        pin.append(d);
        updateDots();
        if (pin.length() == 4)
            confirmPayment();
    }

    private void removeDigit() {
        if (pin.length() > 0) {
            pin.deleteCharAt(pin.length() - 1);
            updateDots();
        }
    }

    private void updateDots() {
        for (int i = 0; i < 4; i++) {
            dots[i].setBackgroundResource(
                    i < pin.length()
                            ? R.drawable.pin_dot_filled
                            : R.drawable.pin_dot_empty);
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // CONFIRM PAYMENT — saves to payments collection, then branches
    // ══════════════════════════════════════════════════════════════════

    private void confirmPayment() {
        Map<String, Object> payment = new HashMap<>();
        payment.put("student_id", studentId);
        payment.put("request_id", requestId);
        payment.put("route_id", routeId);
        payment.put("amount", amount);
        payment.put("status", "PAID");
        payment.put("paid_at", Timestamp.now());
        payment.put("method", "UPI");
        payment.put("is_temp_bus", isTempBus); // ✅ useful for payment history filtering

        db.collection("payments").add(payment)
                .addOnSuccessListener(ref -> {
                    if (semesterNumber > 0) {
                        markSemesterFeePaid();
                    } else if (isTempBus) {
                        markTempBusPaid(); // ✅ write is_paid to temp request
                    } else {
                        markRegularBusPaid(); // ✅ update last_paid_date as before
                    }
                })
                .addOnFailureListener(e -> launchSuccess()); // still show success
    }

    // ══════════════════════════════════════════════════════════════════
    // TEMP BUS — write is_paid: true → fee card hides on return
    // ══════════════════════════════════════════════════════════════════

    private void markTempBusPaid() {
        if (requestId == null) {
            launchSuccess();
            return;
        }

        Map<String, Object> update = new HashMap<>();
        update.put("is_paid", true);
        update.put("paid_at", Timestamp.now());
        update.put("paid_amount", amount);

        db.collection("temporary_bus_requests")
                .document(requestId)
                .update(update)
                .addOnSuccessListener(unused -> launchSuccess())
                .addOnFailureListener(e -> launchSuccess()); // still proceed
    }

    // ══════════════════════════════════════════════════════════════════
    // REGULAR BUS — update last_paid_date as before
    // ══════════════════════════════════════════════════════════════════

    private void markRegularBusPaid() {
        if (requestId == null) {
            launchSuccess();
            return;
        }

        db.collection("bus_requests")
                .document(requestId)
                .update("last_paid_date", Timestamp.now())
                .addOnSuccessListener(unused -> launchSuccess())
                .addOnFailureListener(e -> launchSuccess());
    }

    private void markSemesterFeePaid() {
        Map<String, Object> fee = new HashMap<>();
        fee.put("student_id", studentId);
        fee.put("semester_number", semesterNumber);
        fee.put("is_paid", true);
        fee.put("paid_at", Timestamp.now());
        fee.put("amount", amount);

        db.collection("semester_fees")
                .document(studentId + "_sem" + semesterNumber)
                .set(fee)
                .addOnCompleteListener(task -> launchSuccess());
    }

    // ══════════════════════════════════════════════════════════════════
    // SHOW SUCCESS BOTTOM SHEET
    // PaymentSuccessBottomSheet handles navigation — pass isTempBus
    // so it can redirect to the right screen
    // ══════════════════════════════════════════════════════════════════

    private void launchSuccess() {
        PaymentSuccessBottomSheet
                .newInstance(amount, studentId, isTempBus) // ✅ pass flag
                .show(getSupportFragmentManager(), "payment_success");
    }
}