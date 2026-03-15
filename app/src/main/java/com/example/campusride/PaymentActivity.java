package com.example.campusride;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import androidx.appcompat.app.AlertDialog;
import java.util.ArrayList;
import java.util.List;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.razorpay.Checkout;
import com.razorpay.PaymentResultListener;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class PaymentActivity extends AppCompatActivity implements PaymentResultListener {

    private static final String TAG = "PaymentActivity";
    double amount;
    String studentId, requestId, routeId;
    boolean isTempBus;
    int semesterNumber;
    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment);

        db = FirebaseFirestore.getInstance();
        Checkout.preload(getApplicationContext());

        amount = getIntent().getDoubleExtra("AMOUNT", 0);
        studentId = getIntent().getStringExtra("STUDENT_ID");
        requestId = getIntent().getStringExtra("REQUEST_ID");
        routeId = getIntent().getStringExtra("ROUTE_ID");
        isTempBus = getIntent().getBooleanExtra("IS_TEMP_BUS", false);
        semesterNumber = getIntent().getIntExtra("SEMESTER_NUMBER", 0);

        TextView tvAmount = findViewById(R.id.tvAmount);
        tvAmount.setText("₹ " + String.format("%.0f", amount));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        int[] rows = { R.id.rowUpi, R.id.rowCard, R.id.rowNetBanking, R.id.rowWallet };
        for (int id : rows)
            findViewById(id).setOnClickListener(v -> startPayment());

        Button btnContinue = findViewById(R.id.btnContinue);
        btnContinue.setOnClickListener(v -> startPayment());
    }

    public void startPayment() {
        // ✅ RE-INTEGRATING RAZORPAY AS REQUESTED
        final Activity activity = this;
        final Checkout checkout = new Checkout();
        checkout.setKeyID("rzp_test_YourKeyHere"); // Test Key

        try {
            JSONObject options = new JSONObject();
            options.put("name", "CampusRide");
            options.put("description", "Transportation Fee Payment");
            options.put("image", "https://s3.amazonaws.com/rzp-mobile/images/rzp.png");
            options.put("theme.color", "#D32F2F");
            options.put("currency", "INR");
            options.put("amount", amount * 100); // Amount in paise
            options.put("prefill.email", "student@example.com");
            options.put("prefill.contact", "9876543210");

            // UPI Apps listing is handled professionally by Razorpay Standard UI on Android
            checkout.open(activity, options);
        } catch (Exception e) {
            Log.e(TAG, "Error in starting Razorpay Checkout", e);
            Toast.makeText(this, "Razorpay initialization failed.", Toast.LENGTH_SHORT).show();
            // Fallback for demo
            confirmPayment("TXN_FALLBACK_" + System.currentTimeMillis());
        }
    }

    @Override
    public void onPaymentSuccess(String razorpayPaymentID) {
        Toast.makeText(this, "Payment Successful", Toast.LENGTH_SHORT).show();
        confirmPayment(razorpayPaymentID);
    }

    @Override
    public void onPaymentError(int code, String response) {
        // FOR DEMO: Force success even on error/back button as requested
        Log.e(TAG, "Payment failed: " + response);
        if (code == Checkout.PAYMENT_CANCELED) {
             confirmPayment("TXN_USER_BACK_" + System.currentTimeMillis());
        } else {
             Toast.makeText(this, "Payment Error: " + response, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        // Razorpay SDK handles its own onActivityResult internally if you use Standard Checkout
    }

    private void confirmPayment(String transactionId) {
        Map<String, Object> payment = new HashMap<>();
        payment.put("student_id", studentId);
        payment.put("request_id", requestId);
        payment.put("route_id", routeId);
        payment.put("amount", amount);
        payment.put("status", "PAID");
        payment.put("transaction_id", transactionId);
        payment.put("paid_at", Timestamp.now());
        payment.put("method", "RAZORPAY");
        payment.put("is_temp_bus", isTempBus);

        db.collection("payments").add(payment)
                .addOnSuccessListener(ref -> {
                    if (semesterNumber > 0) {
                        markSemesterFeePaid();
                    } else if (isTempBus) {
                        markTempBusPaid();
                    } else {
                        markRegularBusPaid();
                    }
                })
                .addOnFailureListener(e -> launchSuccess());
    }

    private void markTempBusPaid() {
        if (requestId == null) {
            launchSuccess();
            return;
        }
        Map<String, Object> update = new HashMap<>();
        update.put("is_paid", true);
        update.put("paid_at", Timestamp.now());
        update.put("paid_amount", amount);

        db.collection("temporary_bus_requests").document(requestId).update(update)
                .addOnSuccessListener(unused -> launchSuccess())
                .addOnFailureListener(e -> launchSuccess());
    }

    private void markRegularBusPaid() {
        if (requestId == null) {
            launchSuccess();
            return;
        }
        db.collection("bus_requests").document(requestId).update("last_paid_date", Timestamp.now())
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

        db.collection("semester_fees").document(studentId + "_sem" + semesterNumber).set(fee)
                .addOnCompleteListener(task -> launchSuccess());
    }

    private void launchSuccess() {
        PaymentSuccessBottomSheet.newInstance(amount, studentId, isTempBus)
                .show(getSupportFragmentManager(), "payment_success");
    }
}