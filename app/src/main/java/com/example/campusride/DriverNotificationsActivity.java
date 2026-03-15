package com.example.campusride;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class DriverNotificationsActivity extends AppCompatActivity {

    // Tabs
    TextView tabCreateSend, tabReceived;
    View panelCreateSend;
    LinearLayout panelReceived;

    // Create & Send panel
    CheckBox cbAllStudents, cbUnpaidFees, cbAdmin, cbStaff, cbParents;
    View cardAllStudents, cardUnpaidFees, cardAdmin, cardStaff, cardParents;
    EditText etTitle, etMessage;
    Switch switchSchedule;
    LinearLayout layoutSchedulePicker;
    EditText etScheduleDate, etScheduleTime;
    LinearLayout btnSendNotification;

    // Received panel
    EditText etSearch;
    TextView chipAll, chipInfo, chipWarning, chipAlert, chipSuccess;
    RecyclerView rvNotifications;
    ProgressBar progressBar;
    LinearLayout llEmpty;

    FirebaseFirestore db;
    ListenerRegistration listener;

    String userId, busNumber, routeName;
    String currentChip = "ALL";
    String scheduledDate = "";
    String scheduledTime = "";

    final List<NotifItem> allNotifications = new ArrayList<>();
    final List<NotifItem> filteredNotifications = new ArrayList<>();
    NotifAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driver_notifications);

        userId = getIntent().getStringExtra("USER_ID");
        busNumber = getIntent().getStringExtra("BUS_NUMBER");
        routeName = getIntent().getStringExtra("ROUTE_NAME");

        if (userId == null) {
            Toast.makeText(this, "Session expired.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        bindViews();
        setupTabs();
        setupRecipientCards();
        setupScheduleSwitch();
        setupChips();
        setupSearch();
        setupSendButton();
        showTab(true); // start on Create & Send
    }

    private void bindViews() {
        tabCreateSend = findViewById(R.id.tabCreateSend);
        tabReceived = findViewById(R.id.tabReceived);
        panelCreateSend = findViewById(R.id.panelCreateSend);
        panelReceived = findViewById(R.id.panelReceived);

        cbAllStudents = findViewById(R.id.cbAllStudents);
        cbUnpaidFees = findViewById(R.id.cbUnpaidFees);
        cbAdmin = findViewById(R.id.cbAdmin);
        cbStaff = findViewById(R.id.cbStaff);
        cbParents = findViewById(R.id.cbParents);

        cardAllStudents = findViewById(R.id.cardAllStudents);
        cardUnpaidFees = findViewById(R.id.cardUnpaidFees);
        cardAdmin = findViewById(R.id.cardAdmin);
        cardStaff = findViewById(R.id.cardStaff);
        cardParents = findViewById(R.id.cardParents);

        etTitle = findViewById(R.id.etTitle);
        etMessage = findViewById(R.id.etMessage);
        switchSchedule = findViewById(R.id.switchSchedule);
        layoutSchedulePicker = findViewById(R.id.layoutSchedulePicker);
        etScheduleDate = findViewById(R.id.etScheduleDate);
        etScheduleTime = findViewById(R.id.etScheduleTime);
        btnSendNotification = findViewById(R.id.btnSendNotification);

        etSearch = findViewById(R.id.etSearch);
        chipAll = findViewById(R.id.chipAll);
        chipInfo = findViewById(R.id.chipInfo);
        chipWarning = findViewById(R.id.chipWarning);
        chipAlert = findViewById(R.id.chipAlert);
        chipSuccess = findViewById(R.id.chipSuccess);
        rvNotifications = findViewById(R.id.rvNotifications);
        progressBar = findViewById(R.id.progressBar);
        llEmpty = findViewById(R.id.llEmpty);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotifAdapter(filteredNotifications);
        rvNotifications.setAdapter(adapter);
    }

    private void setupTabs() {
        tabCreateSend.setOnClickListener(v -> showTab(true));
        tabReceived.setOnClickListener(v -> {
            showTab(false);
            loadReceivedNotifications();
        });
    }

    private void showTab(boolean createSend) {
        panelCreateSend.setVisibility(createSend ? View.VISIBLE : View.GONE);
        panelReceived.setVisibility(createSend ? View.GONE : View.VISIBLE);

        tabCreateSend.setBackgroundResource(
                createSend ? R.drawable.bg_tab_selected : R.drawable.bg_tab_unselected);
        tabCreateSend.setTextColor(createSend ? 0xFFFFFFFF : 0xFF555555);

        tabReceived.setBackgroundResource(
                createSend ? R.drawable.bg_tab_unselected : R.drawable.bg_tab_selected);
        tabReceived.setTextColor(createSend ? 0xFF555555 : 0xFFFFFFFF);
    }

    private void setupRecipientCards() {
        cardAllStudents.setOnClickListener(v -> cbAllStudents.setChecked(!cbAllStudents.isChecked()));
        cardUnpaidFees.setOnClickListener(v -> cbUnpaidFees.setChecked(!cbUnpaidFees.isChecked()));
        cardAdmin.setOnClickListener(v -> cbAdmin.setChecked(!cbAdmin.isChecked()));
        cardStaff.setOnClickListener(v -> cbStaff.setChecked(!cbStaff.isChecked()));
        cardParents.setOnClickListener(v -> cbParents.setChecked(!cbParents.isChecked()));
    }

    private void setupScheduleSwitch() {
        switchSchedule.setOnCheckedChangeListener(
                (btn, checked) -> layoutSchedulePicker.setVisibility(checked ? View.VISIBLE : View.GONE));

        etScheduleDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (p, y, m, d) -> {
                scheduledDate = String.format(Locale.getDefault(), "%02d/%02d/%d", m + 1, d, y);
                etScheduleDate.setText(scheduledDate);
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        etScheduleTime.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new TimePickerDialog(this, (p, h, min) -> {
                scheduledTime = String.format(Locale.getDefault(), "%02d:%02d", h, min);
                etScheduleTime.setText(scheduledTime);
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show();
        });
    }

    private void setupSendButton() {
        btnSendNotification.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String message = etMessage.getText().toString().trim();
            if (title.isEmpty()) {
                etTitle.setError("Required");
                return;
            }
            if (message.isEmpty()) {
                etMessage.setError("Required");
                return;
            }
            btnSendNotification.setAlpha(0.6f);
            btnSendNotification.setEnabled(false);
            dispatchNotification(title, message);
        });
    }

    private void dispatchNotification(String title, String message) {
        long ts = System.currentTimeMillis();
        if (switchSchedule.isChecked() && !scheduledDate.isEmpty() && !scheduledTime.isEmpty()) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("MM/dd/yyyy HH:mm", Locale.getDefault());
                Date d = sdf.parse(scheduledDate + " " + scheduledTime);
                if (d != null)
                    ts = d.getTime();
            } catch (Exception ignored) {
            }
        }
        final long finalTs = ts;

        boolean anySelected = cbAllStudents.isChecked() || cbUnpaidFees.isChecked() ||
                cbAdmin.isChecked() || cbStaff.isChecked() || cbParents.isChecked();

        if (!anySelected) {
            Toast.makeText(this, "Please select at least one recipient group", Toast.LENGTH_SHORT).show();
            resetBtn();
            return;
        }

        if (cbAllStudents.isChecked()) {
            db.collection("bus_assignments")
                    .whereEqualTo("bus_number", busNumber)
                    .whereEqualTo("status", "ACTIVE").get()
                    .addOnSuccessListener(snap -> {
                        for (DocumentSnapshot d : snap.getDocuments())
                            pushNotif(d.getString("student_id"), title, message, "Info", finalTs);
                    });
        }

        if (cbUnpaidFees.isChecked()) {
            db.collection("bus_assignments")
                    .whereEqualTo("bus_number", busNumber)
                    .whereEqualTo("status", "ACTIVE").get()
                    .addOnSuccessListener(assignSnap -> {
                        List<String> all = new ArrayList<>();
                        for (DocumentSnapshot d : assignSnap.getDocuments())
                            if (d.getString("student_id") != null)
                                all.add(d.getString("student_id"));

                        db.collection("payments")
                                .whereEqualTo("bus_number", busNumber)
                                .whereEqualTo("status", "PAID").get()
                                .addOnSuccessListener(paySnap -> {
                                    Set<String> paid = new HashSet<>();
                                    for (DocumentSnapshot p : paySnap.getDocuments())
                                        if (p.getString("student_id") != null)
                                            paid.add(p.getString("student_id"));
                                    for (String sid : all)
                                        if (!paid.contains(sid))
                                            pushNotif(sid, title, message, "Warning", finalTs);
                                });
                    });
        }

        if (cbAdmin.isChecked()) {
            db.collection("users").whereEqualTo("role", "ADMIN").get()
                    .addOnSuccessListener(snap -> {
                        for (DocumentSnapshot d : snap.getDocuments())
                            pushNotif(d.getId(), title, message, "Info", finalTs);
                    });
        }

        if (cbStaff.isChecked()) {
            db.collection("users").whereIn("role", java.util.Arrays.asList("STAFF", "TEACHER")).get()
                    .addOnSuccessListener(snap -> {
                        for (DocumentSnapshot d : snap.getDocuments())
                            pushNotif(d.getId(), title, message, "Info", finalTs);
                    });
        }

        if (cbParents.isChecked()) {
            db.collection("bus_assignments")
                    .whereEqualTo("bus_number", busNumber)
                    .whereEqualTo("status", "ACTIVE").get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && task.getResult() != null) {
                            for (DocumentSnapshot d : task.getResult().getDocuments()) {
                                String sid = d.getString("student_id");
                                if (sid != null) {
                                    db.collection("users")
                                            .whereEqualTo("role", "Parent")
                                            .whereEqualTo("student_id", sid)
                                            .get()
                                            .addOnSuccessListener(pSnap -> {
                                                for (DocumentSnapshot p : pSnap.getDocuments())
                                                    pushNotif(p.getId(), title, message, "Info", finalTs);
                                            });
                                }
                            }
                        }
                    });
        }

        onSent();
    }

    private void pushNotif(String toUserId, String title, String message,
            String type, long ts) {
        if (toUserId == null || toUserId.isEmpty())
            return;
        Map<String, Object> n = new HashMap<>();
        n.put("user_id", toUserId);
        n.put("title", title);
        n.put("message", message);
        n.put("type", type);
        n.put("is_read", false);
        n.put("timestamp", ts);
        n.put("sender_id", userId);
        n.put("sender_type", "DRIVER");
        n.put("bus_number", busNumber);
        db.collection("notifications").add(n);
    }

    private void onSent() {
        runOnUiThread(() -> {
            Toast.makeText(this, "Notification sent!", Toast.LENGTH_SHORT).show();
            etTitle.setText("");
            etMessage.setText("");
            resetBtn();
        });
    }

    private void onFail(String msg) {
        runOnUiThread(() -> {
            Toast.makeText(this, "Failed: " + msg, Toast.LENGTH_SHORT).show();
            resetBtn();
        });
    }

    private void resetBtn() {
        btnSendNotification.setAlpha(1f);
        btnSendNotification.setEnabled(true);
    }

    // ══════════════════════════════════════════════════════════════════
    // FILTER CHIPS
    // ══════════════════════════════════════════════════════════════════
    private void setupChips() {
        chipAll.setOnClickListener(v -> selectChip("ALL", chipAll));
        chipInfo.setOnClickListener(v -> selectChip("Info", chipInfo));
        chipWarning.setOnClickListener(v -> selectChip("Warning", chipWarning));
        chipAlert.setOnClickListener(v -> selectChip("Alert", chipAlert));
        chipSuccess.setOnClickListener(v -> selectChip("Success", chipSuccess));
    }

    private void selectChip(String type, TextView selected) {
        currentChip = type;
        for (TextView chip : new TextView[] { chipAll, chipInfo, chipWarning, chipAlert, chipSuccess }) {
            chip.setBackgroundResource(R.drawable.bg_chip_unselected);
            chip.setTextColor(0xFF555555);
        }
        selected.setBackgroundResource(R.drawable.bg_chip_selected_blue);
        selected.setTextColor(0xFFFFFFFF);
        applyFilters();
    }

    // ══════════════════════════════════════════════════════════════════
    // SEARCH
    // ══════════════════════════════════════════════════════════════════
    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int i, int c, int a) {
            }

            @Override
            public void afterTextChanged(Editable s) {
            }

            @Override
            public void onTextChanged(CharSequence s, int i, int c, int a) {
                applyFilters();
            }
        });
    }

    // ══════════════════════════════════════════════════════════════════
    // LOAD RECEIVED — real-time listener
    // ══════════════════════════════════════════════════════════════════
    private void loadReceivedNotifications() {
        if (listener != null)
            return;
        showLoading(true);

        listener = db.collection("notifications")
                .whereEqualTo("user_id", userId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, err) -> {
                    showLoading(false);
                    if (err != null)
                        return;
                    allNotifications.clear();
                    if (snap != null) {
                        for (DocumentSnapshot doc : snap.getDocuments()) {
                            NotifItem item = new NotifItem();
                            item.id = doc.getId();
                            item.title = doc.getString("title");
                            item.message = doc.getString("message");
                            item.type = doc.getString("type");
                            item.senderType = doc.getString("sender_type");
                            item.isRead = Boolean.TRUE.equals(doc.getBoolean("is_read"));
                            Long ts = doc.getLong("timestamp");
                            item.timestamp = ts != null ? ts : 0;
                            allNotifications.add(item);
                        }
                    }
                    applyFilters();
                });
    }

    private void applyFilters() {
        String q = etSearch != null ? etSearch.getText().toString().trim().toLowerCase() : "";
        filteredNotifications.clear();
        for (NotifItem item : allNotifications) {
            if (!"ALL".equals(currentChip) && !currentChip.equalsIgnoreCase(item.type))
                continue;
            if (!q.isEmpty() && !contains(item.title, q) && !contains(item.message, q))
                continue;
            filteredNotifications.add(item);
        }
        if (adapter != null)
            adapter.notifyDataSetChanged();
        boolean empty = filteredNotifications.isEmpty();
        if (rvNotifications != null)
            rvNotifications.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (llEmpty != null)
            llEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private boolean contains(String f, String q) {
        return f != null && f.toLowerCase().contains(q);
    }

    private void showLoading(boolean show) {
        if (progressBar != null)
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            if (rvNotifications != null)
                rvNotifications.setVisibility(View.GONE);
            if (llEmpty != null)
                llEmpty.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null)
            listener.remove();
    }

    // ══════════════════════════════════════════════════════════════════
    // MODEL
    // ══════════════════════════════════════════════════════════════════
    static class NotifItem {
        String id, title, message, type, senderType;
        long timestamp;
        boolean isRead;
    }

    // ══════════════════════════════════════════════════════════════════
    // ADAPTER
    // ══════════════════════════════════════════════════════════════════
    class NotifAdapter extends RecyclerView.Adapter<NotifAdapter.VH> {
        List<NotifItem> list;

        NotifAdapter(List<NotifItem> list) {
            this.list = list;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext())
                    .inflate(R.layout.item_driver_notification, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            NotifItem item = list.get(pos);
            h.tvTitle.setText(item.title != null ? item.title : "Notification");
            h.tvMessage.setText(item.message != null ? item.message : "");

            // From label
            String from = "ADMIN".equalsIgnoreCase(item.senderType) ? "From: Admin"
                    : "DRIVER".equalsIgnoreCase(item.senderType) ? "From: Driver"
                            : "From: System";
            h.tvFrom.setText(from);

            // Time
            if (item.timestamp > 0) {
                h.tvTime.setText(new SimpleDateFormat(
                        "M/d/yyyy, h:mm:ss a", Locale.getDefault())
                        .format(new Date(item.timestamp)));
            }

            // Unread dot
            h.viewUnreadDot.setVisibility(item.isRead ? View.GONE : View.VISIBLE);

            // Icon color by type
            int tint = "Warning".equals(item.type) ? 0xFFFF9800
                    : "Alert".equals(item.type) ? 0xFFF44336
                            : "Success".equals(item.type) ? 0xFF4CAF50
                                    : 0xFF1976D2;
            if (h.ivIcon != null)
                h.ivIcon.setColorFilter(tint);

            // Mark read on click
            h.itemView.setOnClickListener(v -> {
                if (!item.isRead)
                    db.collection("notifications").document(item.id).update("is_read", true);
            });
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        class VH extends RecyclerView.ViewHolder {
            TextView tvTitle, tvMessage, tvTime, tvFrom;
            View viewUnreadDot;
            android.widget.ImageView ivIcon;

            VH(@NonNull View v) {
                super(v);
                tvTitle = v.findViewById(R.id.tvNotifTitle);
                tvMessage = v.findViewById(R.id.tvNotifMessage);
                tvTime = v.findViewById(R.id.tvNotifTime);
                tvFrom = v.findViewById(R.id.tvNotifFrom);
                viewUnreadDot = v.findViewById(R.id.viewUnreadDot);
                ivIcon = v.findViewById(R.id.ivNotifIcon);
            }
        }
    }
}