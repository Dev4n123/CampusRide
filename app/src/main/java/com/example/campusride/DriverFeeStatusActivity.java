package com.example.campusride;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

public class DriverFeeStatusActivity extends AppCompatActivity {

    // ── Toolbar ───────────────────────────────────────────────────────

    // ── Search ────────────────────────────────────────────────────────
    android.widget.EditText etSearch;
    String searchQuery = "";

    // ── Filter tabs ───────────────────────────────────────────────────
    TextView tabAll, tabPaid, tabUnpaid;

    // ── List ──────────────────────────────────────────────────────────
    RecyclerView rvFeeList;
    ProgressBar progressBar;
    LinearLayout llEmpty;

    // ── Data ──────────────────────────────────────────────────────────
    FirebaseFirestore db;
    String busNumber, routeName, driverId;

    final List<FeeStudent> allStudents = new ArrayList<>();
    final List<FeeStudent> filteredStudents = new ArrayList<>();
    FeeAdapter adapter;
    String currentTab = "ALL"; // ALL / PAID / UNPAID

    // ══════════════════════════════════════════════════════════════════
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driver_fee_status);

        busNumber = getIntent().getStringExtra("BUS_NUMBER");
        routeName = getIntent().getStringExtra("ROUTE_NAME");
        driverId = getIntent().getStringExtra("USER_ID");

        if (busNumber == null) {
            Toast.makeText(this, "Bus not found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        bindViews();
        loadFeeData();
    }

    // ══════════════════════════════════════════════════════════════════
    // BIND VIEWS
    // ══════════════════════════════════════════════════════════════════
    private void bindViews() {
        etSearch = findViewById(R.id.etSearch);
        tabAll = findViewById(R.id.tabAll);
        tabPaid = findViewById(R.id.tabPaid);
        tabUnpaid = findViewById(R.id.tabUnpaid);

        rvFeeList = findViewById(R.id.rvFeeList);
        progressBar = findViewById(R.id.progressBar);
        llEmpty = findViewById(R.id.llEmpty);

        View btnBack = findViewById(R.id.btnBack);
        if (btnBack != null)
            btnBack.setOnClickListener(v -> finish());

        rvFeeList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new FeeAdapter(filteredStudents);
        rvFeeList.setAdapter(adapter);

        tabAll.setOnClickListener(v -> switchTab("ALL"));
        tabPaid.setOnClickListener(v -> switchTab("PAID"));
        tabUnpaid.setOnClickListener(v -> switchTab("UNPAID"));

        // ✅ Search — filters by name, reg no, stop, year (from register_no)
        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int i, int c, int a) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }

            @Override
            public void onTextChanged(CharSequence s, int i, int c, int a) {
                searchQuery = s.toString().trim().toLowerCase();
                applyFilter();
            }
        });
    }

    // ══════════════════════════════════════════════════════════════════
    // LOAD ALL DATA
    // ══════════════════════════════════════════════════════════════════
    private void loadFeeData() {
        showLoading(true);

        // Step 1: Get all ACTIVE bus_assignments for this bus
        db.collection("bus_assignments")
                .whereEqualTo("bus_number", busNumber)
                .whereEqualTo("status", "ACTIVE")
                .get()
                .addOnSuccessListener(assignSnap -> {
                    if (assignSnap.isEmpty()) {
                        showLoading(false);
                        showEmpty();
                        updateTabCounts(0, 0, 0);
                        return;
                    }

                    List<DocumentSnapshot> assignments = assignSnap.getDocuments();

                    // Step 2: Get all payments for this bus
                    db.collection("payments")
                            .whereEqualTo("bus_number", busNumber)
                            .get()
                            .addOnSuccessListener(paySnap -> {
                                // Map: student_id → payment doc
                                Map<String, DocumentSnapshot> paymentMap = new HashMap<>();
                                for (DocumentSnapshot p : paySnap.getDocuments()) {
                                    String sid = p.getString("student_id");
                                    if (sid != null)
                                        paymentMap.put(sid, p);
                                }

                                AtomicInteger pending = new AtomicInteger(assignments.size());
                                allStudents.clear();

                                for (DocumentSnapshot assign : assignments) {
                                    String studentId = assign.getString("student_id");
                                    String stop = assign.getString("selected_stop");

                                    if (studentId == null || studentId.isEmpty()) {
                                        if (pending.decrementAndGet() == 0)
                                            runOnUiThread(this::finishLoading);
                                        continue;
                                    }

                                    DocumentSnapshot payDoc = paymentMap.get(studentId);
                                    boolean isPaid = payDoc != null &&
                                            "PAID".equalsIgnoreCase(payDoc.getString("status"));

                                    // Amount paid and total fee
                                    long amountPaid = 0;
                                    long totalFee = 5000; // default
                                    long dueTimestamp = 0;

                                    if (payDoc != null) {
                                        Long ap = payDoc.getLong("amount_paid");
                                        Long tf = payDoc.getLong("amount");
                                        Long dt = payDoc.getLong("due_date");
                                        if (ap != null)
                                            amountPaid = ap;
                                        if (tf != null)
                                            totalFee = tf;
                                        if (dt != null)
                                            dueTimestamp = dt;
                                    }

                                    final long finalAmountPaid = amountPaid;
                                    final long finalTotalFee = totalFee;
                                    final long finalDueTs = dueTimestamp;
                                    final boolean finalIsPaid = isPaid;

                                    // Step 3: Fetch student user details
                                    db.collection("users").document(studentId).get()
                                            .addOnSuccessListener(userDoc -> {
                                                if (userDoc.exists()) {
                                                    FeeStudent s = new FeeStudent();
                                                    s.studentId = studentId;
                                                    s.name = userDoc.getString("username");
                                                    if (s.name == null || s.name.isEmpty())
                                                        s.name = userDoc.getString("name");
                                                    s.registerNo = userDoc.getString("register_no");
                                                    s.phone = userDoc.getString("phone");
                                                    s.stop = stop;
                                                    s.isPaid = finalIsPaid;
                                                    s.amountPaid = finalAmountPaid;
                                                    s.totalFee = finalTotalFee;
                                                    s.dueTimestamp = finalDueTs;
                                                    synchronized (allStudents) {
                                                        allStudents.add(s);
                                                    }
                                                }
                                                if (pending.decrementAndGet() == 0)
                                                    runOnUiThread(this::finishLoading);
                                            })
                                            .addOnFailureListener(e -> {
                                                if (pending.decrementAndGet() == 0)
                                                    runOnUiThread(this::finishLoading);
                                            });
                                }
                            })
                            .addOnFailureListener(e -> {
                                showLoading(false);
                                Toast.makeText(this, "Failed to load payments: "
                                        + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // FINISH LOADING → calculate summaries
    // ══════════════════════════════════════════════════════════════════
    private void finishLoading() {
        showLoading(false);

        int total = allStudents.size();
        int paid = 0;
        int unpaid = 0;

        for (FeeStudent s : allStudents) {
            if (s.isPaid)
                paid++;
            else
                unpaid++;
        }

        // ✅ Update tab labels with counts
        updateTabCounts(total, paid, unpaid);
        applyFilter();
    }

    private void updateTabCounts(int total, int paid, int unpaid) {
        if (tabAll != null)
            tabAll.setText("All (" + total + ")");
        if (tabPaid != null)
            tabPaid.setText("Paid (" + paid + ")");
        if (tabUnpaid != null)
            tabUnpaid.setText("Unpaid (" + unpaid + ")");
    }

    // ══════════════════════════════════════════════════════════════════
    // TAB SWITCHING
    // ══════════════════════════════════════════════════════════════════
    private void switchTab(String tab) {
        currentTab = tab;

        // Reset all tabs
        tabAll.setBackgroundResource(R.drawable.bg_tab_unselected);
        tabAll.setTextColor(0xFF555555);
        tabPaid.setBackgroundResource(R.drawable.bg_tab_unselected);
        tabPaid.setTextColor(0xFF555555);
        tabUnpaid.setBackgroundResource(R.drawable.bg_tab_unselected);
        tabUnpaid.setTextColor(0xFF555555);

        // Highlight active
        TextView active = "ALL".equals(tab) ? tabAll
                : "PAID".equals(tab) ? tabPaid : tabUnpaid;
        active.setBackgroundResource(R.drawable.bg_tab_selected);
        active.setTextColor(0xFFFFFFFF);

        applyFilter();
    }

    private void applyFilter() {
        filteredStudents.clear();
        for (FeeStudent s : allStudents) {
            // ── Tab filter ──
            if ("PAID".equals(currentTab) && !s.isPaid)
                continue;
            if ("UNPAID".equals(currentTab) && s.isPaid)
                continue;

            // ── Search filter — name, reg no, stop, year (from reg no prefix) ──
            if (!searchQuery.isEmpty()) {
                String name = s.name != null ? s.name.toLowerCase() : "";
                String reg = s.registerNo != null ? s.registerNo.toLowerCase() : "";
                String stop = s.stop != null ? s.stop.toLowerCase() : "";
                String phone = s.phone != null ? s.phone.toLowerCase() : "";
                // Extract year digits from reg no e.g. "CS2021001" → "2021"
                String year = reg.replaceAll("[^0-9]", "");

                boolean match = name.contains(searchQuery)
                        || reg.contains(searchQuery)
                        || stop.contains(searchQuery)
                        || phone.contains(searchQuery)
                        || year.contains(searchQuery);
                if (!match)
                    continue;
            }

            filteredStudents.add(s);
        }
        adapter.notifyDataSetChanged();
        boolean empty = filteredStudents.isEmpty();
        rvFeeList.setVisibility(empty ? View.GONE : View.VISIBLE);
        llEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    // ══════════════════════════════════════════════════════════════════
    // SEND PAYMENT REMINDER — confirmation dialog → send notification
    // ══════════════════════════════════════════════════════════════════
    private void showReminderConfirmDialog(FeeStudent student) {
        // Build exact dialog from screenshot 3
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_send_reminder, null);

        TextView tvStudentNameInDialog = dialogView.findViewById(R.id.tvDialogStudentName);
        LinearLayout btnSendReminder = dialogView.findViewById(R.id.btnDialogSend);
        LinearLayout btnCancel = dialogView.findViewById(R.id.btnDialogCancel);

        if (tvStudentNameInDialog != null)
            tvStudentNameInDialog.setText(
                    "Are you sure you want to send a payment reminder to "
                            + student.name + "?");

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(true)
                .create();

        if (dialog.getWindow() != null)
            dialog.getWindow().setBackgroundDrawableResource(
                    android.R.color.transparent);

        if (btnSendReminder != null)
            btnSendReminder.setOnClickListener(v -> {
                dialog.dismiss();
                sendReminderNotification(student);
            });

        if (btnCancel != null)
            btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void sendReminderNotification(FeeStudent student) {
        // ✅ Write notification to Firestore → student receives it
        Map<String, Object> notif = new HashMap<>();
        notif.put("user_id", student.studentId);
        notif.put("title", "Payment Reminder");
        notif.put("message", "Your bus fee payment of ₹"
                + student.totalFee + " is pending. Please pay before the due date.");
        notif.put("type", "Warning");
        notif.put("is_read", false);
        notif.put("timestamp", System.currentTimeMillis());
        notif.put("sender_id", driverId);
        notif.put("sender_type", "DRIVER");
        notif.put("bus_number", busNumber);

        db.collection("notifications").add(notif)
                .addOnSuccessListener(ref -> showSuccessDialog(student.name))
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to send: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
    }

    private void showSuccessDialog(String studentName) {
        // ✅ "Reminder Sent Successfully" dialog from screenshot 1
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_reminder_success, null);

        LinearLayout btnOk = dialogView.findViewById(R.id.btnOk);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        if (dialog.getWindow() != null)
            dialog.getWindow().setBackgroundDrawableResource(
                    android.R.color.transparent);

        if (btnOk != null)
            btnOk.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    // ══════════════════════════════════════════════════════════════════
    // UI HELPERS
    // ══════════════════════════════════════════════════════════════════
    private void showLoading(boolean show) {
        if (progressBar != null)
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            if (rvFeeList != null)
                rvFeeList.setVisibility(View.GONE);
            if (llEmpty != null)
                llEmpty.setVisibility(View.GONE);
        }
    }

    private void showEmpty() {
        if (rvFeeList != null)
            rvFeeList.setVisibility(View.GONE);
        if (llEmpty != null)
            llEmpty.setVisibility(View.VISIBLE);
    }

    // ══════════════════════════════════════════════════════════════════
    // DATA MODEL
    // ══════════════════════════════════════════════════════════════════
    static class FeeStudent {
        String studentId, name, registerNo, stop, phone;
        boolean isPaid;
        long amountPaid, totalFee, dueTimestamp;
    }

    // ══════════════════════════════════════════════════════════════════
    // ADAPTER
    // ══════════════════════════════════════════════════════════════════
    class FeeAdapter extends RecyclerView.Adapter<FeeAdapter.VH> {
        List<FeeStudent> list;

        FeeAdapter(List<FeeStudent> list) {
            this.list = list;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_fee_student, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            FeeStudent s = list.get(pos);

            // Name & reg
            h.tvName.setText(s.name != null ? s.name : "--");
            h.tvRegNo.setText(s.registerNo != null ? s.registerNo : "--");

            // ✅ Paid / Unpaid badge
            if (s.isPaid) {
                h.tvBadge.setText("Paid");
                h.tvBadge.setBackgroundResource(R.drawable.bg_badge_paid);
            } else {
                h.tvBadge.setText("Unpaid");
                h.tvBadge.setBackgroundResource(R.drawable.bg_badge_unpaid);
            }

            // ✅ Progress bar (amountPaid / totalFee)
            NumberFormat nf = NumberFormat.getInstance(new Locale("en", "IN"));
            if (s.totalFee > 0) {
                int percent = (int) ((s.amountPaid * 100) / s.totalFee);
                h.progressPayment.setProgress(percent);
                // Green for paid, orange for partial, red for zero
                int tint = percent >= 100 ? 0xFF4CAF50
                        : percent > 0 ? 0xFFFF9800
                                : 0xFFF44336;
                h.progressPayment.setProgressTintList(
                        android.content.res.ColorStateList.valueOf(tint));
            } else {
                h.progressPayment.setProgress(0);
            }
            h.tvAmount.setText("₹" + nf.format(s.amountPaid)
                    + " / ₹" + nf.format(s.totalFee));

            // ✅ Due date
            if (s.dueTimestamp > 0) {
                SimpleDateFormat sdf = new SimpleDateFormat(
                        "MMM d, yyyy", Locale.getDefault());
                h.tvDueDate.setText("Due Date: "
                        + sdf.format(new Date(s.dueTimestamp)));
            } else {
                h.tvDueDate.setText("Due Date: --");
            }

            // ✅ Show "Send Payment Reminder" button only for UNPAID
            if (!s.isPaid) {
                h.btnSendReminder.setVisibility(View.VISIBLE);
                h.btnSendReminder.setOnClickListener(v -> showReminderConfirmDialog(s));
            } else {
                h.btnSendReminder.setVisibility(View.GONE);
            }
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvRegNo, tvBadge, tvAmount, tvDueDate;
            ProgressBar progressPayment;
            LinearLayout btnSendReminder;

            VH(@NonNull View v) {
                super(v);
                tvName = v.findViewById(R.id.tvStudentName);
                tvRegNo = v.findViewById(R.id.tvRegNo);
                tvBadge = v.findViewById(R.id.tvFeeBadge);
                tvAmount = v.findViewById(R.id.tvAmountProgress);
                tvDueDate = v.findViewById(R.id.tvDueDate);
                progressPayment = v.findViewById(R.id.progressPayment);
                btnSendReminder = v.findViewById(R.id.btnSendReminder);
            }
        }
    }
}