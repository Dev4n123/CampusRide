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

public class ParentNotificationsActivity extends BaseParentActivity {

    RecyclerView recyclerNotifications;
    ProgressBar progressBar;
    LinearLayout emptyState;
    TextView txtUnreadCount, tvEmptyTitle, tvEmptySubtitle;
    Button btnMarkAllRead;
    EditText etSearch;

    FirebaseFirestore db;
    final List<NotificationModel> allNotifications = new ArrayList<>();
    final List<NotificationModel> filteredList = new ArrayList<>();
    NotificationsAdapter adapter;
    ListenerRegistration listener;
    String searchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_notifications);
        setToolbarTitle("Notifications");
        highlightMenu(navNotifications);

        if (studentId == null || studentId.isEmpty()) {
            Toast.makeText(this, "Student link not found", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        bindViews();
        setupSearch();
        listenForNotifications();
    }

    private void bindViews() {
        recyclerNotifications = findViewById(R.id.recyclerNotifications);
        progressBar = findViewById(R.id.progressBar);
        emptyState = findViewById(R.id.emptyState);
        txtUnreadCount = findViewById(R.id.txtUnreadCount);
        tvEmptyTitle = findViewById(R.id.tvEmptyTitle);
        tvEmptySubtitle = findViewById(R.id.tvEmptySubtitle);
        btnMarkAllRead = findViewById(R.id.btnMarkAllRead);
        etSearch = findViewById(R.id.etSearch);

        adapter = new NotificationsAdapter(this, filteredList);
        recyclerNotifications.setLayoutManager(new LinearLayoutManager(this));
        recyclerNotifications.setAdapter(adapter);

        btnMarkAllRead.setOnClickListener(v -> markAllRead());
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int i, int i1, int i2) {
            }

            @Override
            public void onTextChanged(CharSequence s, int i, int i1, int i2) {
                searchQuery = s.toString().trim().toLowerCase();
                applySearch();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void applySearch() {
        filteredList.clear();
        for (NotificationModel n : allNotifications) {
            if (searchQuery.isEmpty() || (n.title != null && n.title.toLowerCase().contains(searchQuery))
                    || (n.message != null && n.message.toLowerCase().contains(searchQuery))) {
                filteredList.add(n);
            }
        }
        adapter.notifyDataSetChanged();
        emptyState.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void listenForNotifications() {
        progressBar.setVisibility(View.VISIBLE);
        listener = db.collection("notifications")
                .whereEqualTo("user_id", studentId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshot, e) -> {
                    progressBar.setVisibility(View.GONE);
                    if (e != null)
                        return;

                    allNotifications.clear();
                    int unreadCount = 0;
                    if (snapshot != null) {
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            NotificationModel m = new NotificationModel();
                            m.id = doc.getId();
                            m.title = doc.getString("title");
                            m.message = doc.getString("message");
                            m.type = doc.getString("type");
                            m.is_read = Boolean.TRUE.equals(doc.getBoolean("is_read"));
                            Long ts = doc.getLong("timestamp");
                            m.timestamp = ts != null ? ts : 0;
                            if (!m.is_read)
                                unreadCount++;
                            allNotifications.add(m);
                        }
                    }
                    txtUnreadCount.setText(unreadCount + " Unread");
                    btnMarkAllRead.setVisibility(unreadCount > 0 ? View.VISIBLE : View.GONE);
                    applySearch();
                });
    }

    private void markAllRead() {
        for (NotificationModel n : allNotifications) {
            if (!n.is_read)
                db.collection("notifications").document(n.id).update("is_read", true);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null)
            listener.remove();
    }
}
