package com.example.campusride;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class NotificationsActivity extends BaseStudentActivity {

    RecyclerView  recyclerNotifications;
    ProgressBar   progressBar;
    LinearLayout  emptyState;
    TextView      txtUnreadCount, tvEmptyTitle, tvEmptySubtitle;
    Button        btnMarkAllRead;
    EditText      etSearch;

    FirebaseFirestore db;

    // allNotifications = full list from Firestore (never filtered)
    // filteredList     = what adapter shows (search filtered)
    final List<NotificationModel> allNotifications = new ArrayList<>();
    final List<NotificationModel> filteredList     = new ArrayList<>();

    NotificationsAdapter adapter;
    ListenerRegistration listener;

    String searchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_notifications);
        setToolbarTitle("Notifications");
        highlightMenu(navNotifications);

        if (userId == null) {
            Toast.makeText(this, "Session expired", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();

        recyclerNotifications = findViewById(R.id.recyclerNotifications);
        progressBar           = findViewById(R.id.progressBar);
        emptyState            = findViewById(R.id.emptyState);
        txtUnreadCount        = findViewById(R.id.txtUnreadCount);
        tvEmptyTitle          = findViewById(R.id.tvEmptyTitle);
        tvEmptySubtitle       = findViewById(R.id.tvEmptySubtitle);
        btnMarkAllRead        = findViewById(R.id.btnMarkAllRead);
        etSearch              = findViewById(R.id.etSearch);

        // Adapter works on filteredList (not allNotifications)
        adapter = new NotificationsAdapter(this, filteredList);
        recyclerNotifications.setLayoutManager(new LinearLayoutManager(this));
        recyclerNotifications.setAdapter(adapter);

        setupSearch();
        listenForNotifications();

        btnMarkAllRead.setOnClickListener(v -> markAllRead());
    }

    // ── SEARCH ────────────────────────────────────────────────────────
    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int i1, int i2) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override public void onTextChanged(CharSequence s, int i, int i1, int i2) {
                searchQuery = s.toString().trim().toLowerCase();
                applySearch();
            }
        });
    }

    private void applySearch() {
        filteredList.clear();

        for (NotificationModel n : allNotifications) {
            if (searchQuery.isEmpty()) {
                filteredList.add(n);
            } else {
                boolean match = contains(n.title,   searchQuery)
                        || contains(n.message, searchQuery)
                        || contains(n.type,    searchQuery);
                if (match) filteredList.add(n);
            }
        }

        adapter.notifyDataSetChanged();

        boolean empty = filteredList.isEmpty();
        recyclerNotifications.setVisibility(empty ? View.GONE    : View.VISIBLE);
        emptyState.setVisibility(           empty ? View.VISIBLE : View.GONE);

        if (empty && !searchQuery.isEmpty()) {
            tvEmptyTitle.setText("No results found");
            tvEmptySubtitle.setText("No notifications match \"" + searchQuery + "\"");
        } else if (empty) {
            tvEmptyTitle.setText("No notifications");
            tvEmptySubtitle.setText("You're all caught up!");
        }
    }

    private boolean contains(String field, String query) {
        return field != null && field.toLowerCase().contains(query);
    }

    // ── REAL-TIME LISTENER ────────────────────────────────────────────
    private void listenForNotifications() {
        showLoading(true);

        listener = db.collection("notifications")
                .whereEqualTo("student_id", userId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshot, e) -> {

                    showLoading(false);

                    if (e != null) {
                        Toast.makeText(this,
                                "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        showEmpty();
                        return;
                    }

                    allNotifications.clear();
                    int unreadCount = 0;

                    if (snapshot != null) {
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            NotificationModel m = new NotificationModel();
                            m.id       = doc.getId();
                            m.title    = doc.getString("title");
                            m.message  = doc.getString("message");
                            m.type     = doc.getString("type");
                            m.is_read  = Boolean.TRUE.equals(doc.getBoolean("is_read"));
                            Long ts    = doc.getLong("timestamp");
                            m.timestamp = ts != null ? ts : 0;

                            if (!m.is_read) unreadCount++;
                            allNotifications.add(m);
                        }
                    }

                    // ✅ Update toolbar bell badge (BaseStudentActivity method)
                    setNotificationCount(unreadCount);

                    // ✅ Update header text
                    if (unreadCount > 0) {
                        txtUnreadCount.setText("You have " + unreadCount
                                + " unread notification" + (unreadCount == 1 ? "" : "s"));
                        btnMarkAllRead.setVisibility(View.VISIBLE);
                    } else {
                        txtUnreadCount.setText("All caught up! No unread notifications ✓");
                        btnMarkAllRead.setVisibility(View.GONE);
                    }

                    // Re-apply search filter on top of fresh data
                    applySearch();
                });
    }

    // ── MARK ALL READ ─────────────────────────────────────────────────
    private void markAllRead() {
        int count = 0;
        for (NotificationModel n : allNotifications) {
            if (!n.is_read) {
                db.collection("notifications")
                        .document(n.id)
                        .update("is_read", true);
                count++;
            }
        }
        if (count == 0)
            Toast.makeText(this, "All already read", Toast.LENGTH_SHORT).show();
        // Real-time listener will auto-refresh
    }

    // ── UI HELPERS ────────────────────────────────────────────────────
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            recyclerNotifications.setVisibility(View.GONE);
            emptyState.setVisibility(View.GONE);
        }
    }

    private void showEmpty() {
        recyclerNotifications.setVisibility(View.GONE);
        emptyState.setVisibility(View.VISIBLE);
        txtUnreadCount.setText("No notifications yet");
        btnMarkAllRead.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null) listener.remove();
    }
}