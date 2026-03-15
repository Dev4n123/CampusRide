package com.example.campusride;

import android.Manifest;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ParentPaymentHistoryActivity extends BaseParentActivity {

    RecyclerView rvPayments;
    View layoutEmpty, progressBar;
    TextView tvEmptyTitle, tvEmptySubtitle, tvTotalPaid, tvTotalCount;

    FirebaseFirestore db;
    List<PaymentHistoryActivity.PaymentRecord> payments = new ArrayList<>();
    PaymentHistoryActivity.PaymentAdapter adapter;

    // Student profile fields for PDF
    String studentName = "", studentRegNo = "", studentCourse = "",
            studentYear = "", busRoute = "", busStop = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_payment_history);
        setToolbarTitle("Payment History");
        highlightMenu(navPaymentHistory);

        if (studentId == null || studentId.isEmpty()) {
            Toast.makeText(this, "Student link not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        bindViews();
        loadStudentInfo();
    }

    private void bindViews() {
        rvPayments = findViewById(R.id.rvPayments);
        layoutEmpty = findViewById(R.id.tvEmpty); // LinearLayout container
        tvEmptyTitle = findViewById(R.id.tvEmptyTitle);
        tvEmptySubtitle = findViewById(R.id.tvEmptySubtitle);
        tvTotalPaid = findViewById(R.id.tvTotalPaid);
        tvTotalCount = findViewById(R.id.tvTotalCount);
        progressBar = findViewById(R.id.progressBar);

        adapter = new PaymentHistoryActivity.PaymentAdapter(payments, this::onDownloadClick);
        rvPayments.setLayoutManager(new LinearLayoutManager(this));
        rvPayments.setAdapter(adapter);
    }

    private void loadStudentInfo() {
        db.collection("users").document(studentId).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        studentName = doc.getString("username");
                        studentRegNo = doc.getString("register_no");
                        studentCourse = doc.getString("course");
                        studentYear = doc.getString("year");
                    }
                    loadBusInfo();
                })
                .addOnFailureListener(e -> loadBusInfo());
    }

    private void loadBusInfo() {
        progressBar.setVisibility(View.VISIBLE);
        db.collection("bus_assignments")
                .whereEqualTo("student_id", studentId)
                .whereEqualTo("status", "ACTIVE")
                .limit(1).get()
                .addOnSuccessListener(snap -> {
                    progressBar.setVisibility(View.GONE);
                    if (!snap.isEmpty()) {
                        // Student has an active bus — load their payments
                        QueryDocumentSnapshot d = (QueryDocumentSnapshot) snap.getDocuments().get(0);
                        busRoute = d.getString("route_name");
                        busStop = d.getString("selected_stop");
                        loadPayments();
                    } else {
                        // No active bus assignment — show a clear empty state, skip payments
                        tvTotalPaid.setText("Rs. 0");
                        tvTotalCount.setText("0 records");
                        if (tvEmptyTitle != null)
                            tvEmptyTitle.setText("No Bus Selected");
                        if (tvEmptySubtitle != null)
                            tvEmptySubtitle.setText("Payment history will appear once a bus is assigned.");
                        if (layoutEmpty != null)
                            layoutEmpty.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    // On error fall back to loading payments anyway
                    loadPayments();
                });
    }

    private void loadPayments() {
        progressBar.setVisibility(View.VISIBLE);
        db.collection("payments")
                .whereEqualTo("student_id", studentId)
                .orderBy("paid_at", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    progressBar.setVisibility(View.GONE);
                    payments.clear();
                    double total = 0;
                    for (QueryDocumentSnapshot doc : snap) {
                        PaymentHistoryActivity.PaymentRecord r = new PaymentHistoryActivity.PaymentRecord();
                        r.id = doc.getId();
                        r.amount = doc.getDouble("amount") != null ? doc.getDouble("amount") : 0;
                        r.method = doc.getString("method") == null ? "UPI" : doc.getString("method");
                        r.status = doc.getString("status") == null ? "PAID" : doc.getString("status");
                        com.google.firebase.Timestamp ts = doc.getTimestamp("paid_at");
                        r.paidAt = ts != null ? ts.toDate() : new Date();
                        payments.add(r);
                        if ("PAID".equalsIgnoreCase(r.status))
                            total += r.amount;
                    }
                    adapter.notifyDataSetChanged();
                    tvTotalPaid.setText("Rs. " + String.format("%.0f", total));
                    tvTotalCount.setText(payments.size() + " records");
                    if (payments.isEmpty()) {
                        if (tvEmptyTitle != null)
                            tvEmptyTitle.setText("No Payment History");
                        if (tvEmptySubtitle != null)
                            tvEmptySubtitle.setText("No payment records found for this student.");
                    }
                    if (layoutEmpty != null)
                        layoutEmpty.setVisibility(payments.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Failed to load history", Toast.LENGTH_SHORT).show();
                });
    }

    private void onDownloadClick(PaymentHistoryActivity.PaymentRecord record) {
        // Reuse PDF generation logic from PaymentHistoryActivity if possible or
        // implement here
        // For now, simple toast as users focus is on the dashboard side menu & activity
        Toast.makeText(this, "Downloading Receipt...", Toast.LENGTH_SHORT).show();
    }
}
