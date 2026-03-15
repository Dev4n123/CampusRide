package com.example.campusride;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class PendingListActivity extends BaseAdminActivity {

    // ── Permanent ─────────────────────────────────────────────────────
    RecyclerView recyclerView;
    AdminPendingAdapter adapter;
    List<AdminRequestModel> requestList = new ArrayList<>();

    RecyclerView recyclerCancellations;
    AdminCancelAdapter cancelAdapter;
    List<CancellationHistoryModel> cancelList = new ArrayList<>();

    // ── Temporary ─────────────────────────────────────────────────────
    RecyclerView recyclerTempRequests;
    AdminTempPendingAdapter tempAdapter;
    List<AdminRequestModel> tempRequestList = new ArrayList<>();

    RecyclerView recyclerTempCancellations;
    AdminCancelAdapter tempCancelAdapter;
    List<CancellationHistoryModel> tempCancelList = new ArrayList<>();

    // ── Common views ──────────────────────────────────────────────────
    ProgressBar  progressBar;
    TextView     tvPendingCount, tvEmpty;
    LinearLayout tabBusService, tabCancellation;
    TextView     tvTabService, tvTabCancel;
    TextView     tvServiceBadge, tvCancelBadge;

    // ── Top tabs ──────────────────────────────────────────────────────
    LinearLayout tabPermanentBus, tabTemporaryBus;
    LinearLayout contentPermanent, contentTemporary;
    ImageView    iconPermanentBus, iconTemporaryBus;
    TextView     textPermanentBus, textTemporaryBus;
    View         indicatorPermanentBus, indicatorTemporaryBus;

    // ✅ Top tab red badges
    TextView tvPermBadge, tvTempBadge;

    FirebaseFirestore db;

    boolean showingCancellation = false;
    boolean showingTemporaryBus = false;

    // ✅ Separate counts for each section
    int countPermService = 0;
    int countPermCancel  = 0;
    int countTempService = 0;
    int countTempCancel  = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_pending_list);
        setToolbarTitle("Pending Requests");
        highlightMenu(navPendingRequests);

        db = FirebaseFirestore.getInstance();

        // Common
        progressBar     = findViewById(R.id.progressBar);
        tvPendingCount  = findViewById(R.id.tvPendingCount);
        tvEmpty         = findViewById(R.id.tvEmpty);
        tabBusService   = findViewById(R.id.tabBusService);
        tabCancellation = findViewById(R.id.tabCancellation);
        tvTabService    = findViewById(R.id.tvTabService);
        tvTabCancel     = findViewById(R.id.tvTabCancel);
        tvServiceBadge  = findViewById(R.id.tvServiceBadge);
        tvCancelBadge   = findViewById(R.id.tvCancelBadge);

        // Top tabs
        tabPermanentBus       = findViewById(R.id.tabPermanentBus);
        tabTemporaryBus       = findViewById(R.id.tabTemporaryBus);
        contentPermanent      = findViewById(R.id.contentPermanent);
        contentTemporary      = findViewById(R.id.contentTemporary);
        iconPermanentBus      = findViewById(R.id.iconPermanentBus);
        iconTemporaryBus      = findViewById(R.id.iconTemporaryBus);
        textPermanentBus      = findViewById(R.id.textPermanentBus);
        textTemporaryBus      = findViewById(R.id.textTemporaryBus);
        indicatorPermanentBus = findViewById(R.id.indicatorPermanentBus);
        indicatorTemporaryBus = findViewById(R.id.indicatorTemporaryBus);

        // ✅ Tab red badges
        tvPermBadge = findViewById(R.id.tvPermBadge);
        tvTempBadge = findViewById(R.id.tvTempBadge);

        // Permanent recyclers
        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminPendingAdapter(this, requestList);
        recyclerView.setAdapter(adapter);

        recyclerCancellations = findViewById(R.id.recyclerCancellations);
        recyclerCancellations.setLayoutManager(new LinearLayoutManager(this));
        cancelAdapter = new AdminCancelAdapter(this, cancelList);
        recyclerCancellations.setAdapter(cancelAdapter);

        // Temporary recyclers
        recyclerTempRequests = findViewById(R.id.recyclerTempRequests);
        recyclerTempRequests.setLayoutManager(new LinearLayoutManager(this));
        tempAdapter = new AdminTempPendingAdapter(this, tempRequestList);
        recyclerTempRequests.setAdapter(tempAdapter);

        recyclerTempCancellations = findViewById(R.id.recyclerTempCancellations);
        recyclerTempCancellations.setLayoutManager(new LinearLayoutManager(this));
        tempCancelAdapter = new AdminCancelAdapter(this, tempCancelList, true);
        recyclerTempCancellations.setAdapter(tempCancelAdapter);

        // Listeners
        tabPermanentBus.setOnClickListener(v -> switchBusTypeTab(false));
        tabTemporaryBus.setOnClickListener(v -> switchBusTypeTab(true));
        tabBusService.setOnClickListener(v -> switchServiceTab(false));
        tabCancellation.setOnClickListener(v -> switchServiceTab(true));

        switchBusTypeTab(false);
        switchServiceTab(false);

        loadBusServiceRequests();
        loadCancellationRequests();
        loadTempRequests();
        loadTempCancellationRequests();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBusServiceRequests();
        loadCancellationRequests();
        loadTempRequests();
        loadTempCancellationRequests();
    }

    // ══════════════════════════════════════════════════════════════════
    // ✅ REFRESH ALL BADGES
    // ══════════════════════════════════════════════════════════════════
    private void refreshAllBadges() {
        int permTotal = countPermService + countPermCancel;
        int tempTotal = countTempService + countTempCancel;
        int grandTotal = permTotal + tempTotal;

        // Top tab badges
        setRedBadge(tvPermBadge, permTotal);
        setRedBadge(tvTempBadge, tempTotal);

        // Inner tab badges (depends on which top tab is active)
        if (!showingTemporaryBus) {
            setWhiteBadge(tvServiceBadge, countPermService);
            setOrangeBadge(tvCancelBadge,  countPermCancel);
        } else {
            setWhiteBadge(tvServiceBadge, countTempService);
            setOrangeBadge(tvCancelBadge,  countTempCancel);
        }

        // Orange card big number
        updateTotalBadge();

        // ✅ Toolbar bell + nav menu from base
        setNotificationBadge(grandTotal);
        setNavPendingBadge(grandTotal);
    }

    private void setRedBadge(TextView tv, int count) {
        if (tv == null) return;
        if (count > 0) {
            tv.setText(count > 99 ? "99+" : String.valueOf(count));
            tv.setVisibility(View.VISIBLE);
        } else {
            tv.setVisibility(View.GONE);
        }
    }

    private void setWhiteBadge(TextView tv, int count) {
        if (tv == null) return;
        if (count > 0) {
            tv.setText(count > 99 ? "99+" : String.valueOf(count));
            tv.setVisibility(View.VISIBLE);
        } else {
            tv.setVisibility(View.GONE);
        }
    }

    private void setOrangeBadge(TextView tv, int count) {
        if (tv == null) return;
        if (count > 0) {
            tv.setText(count > 99 ? "99+" : String.valueOf(count));
            tv.setVisibility(View.VISIBLE);
        } else {
            tv.setVisibility(View.GONE);
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // TOP TAB: PERMANENT ↔ TEMPORARY
    // ══════════════════════════════════════════════════════════════════
    private void switchBusTypeTab(boolean temporary) {
        showingTemporaryBus = temporary;

        int permColor = temporary ? 0xFFAAAAAA : 0xFF1976D2;
        iconPermanentBus.setColorFilter(permColor);
        textPermanentBus.setTextColor(permColor);
        textPermanentBus.setTypeface(null, temporary
                ? android.graphics.Typeface.NORMAL
                : android.graphics.Typeface.BOLD);
        indicatorPermanentBus.setBackgroundColor(
                temporary ? 0x00000000 : 0xFF1976D2);

        int tempColor = temporary ? 0xFF1976D2 : 0xFFAAAAAA;
        iconTemporaryBus.setColorFilter(tempColor);
        textTemporaryBus.setTextColor(tempColor);
        textTemporaryBus.setTypeface(null, temporary
                ? android.graphics.Typeface.BOLD
                : android.graphics.Typeface.NORMAL);
        indicatorTemporaryBus.setBackgroundColor(
                temporary ? 0xFF1976D2 : 0x00000000);

        contentPermanent.setVisibility(temporary ? View.GONE  : View.VISIBLE);
        contentTemporary.setVisibility(temporary ? View.VISIBLE : View.GONE);

        switchServiceTab(false);
        refreshAllBadges();
    }

    // ══════════════════════════════════════════════════════════════════
    // INNER TAB: BUS SERVICE ↔ CANCELLATION
    // ══════════════════════════════════════════════════════════════════
    private void switchServiceTab(boolean cancellation) {
        showingCancellation = cancellation;

        if (!cancellation) {
            tabBusService.setBackgroundResource(R.drawable.tab_selected_bg);
            tabCancellation.setBackgroundColor(Color.TRANSPARENT);
            tvTabService.setTextColor(Color.WHITE);
            tvTabCancel.setTextColor(Color.parseColor("#E65100"));
        } else {
            tabCancellation.setBackgroundResource(R.drawable.tab_selected_bg);
            tabBusService.setBackgroundColor(Color.TRANSPARENT);
            tvTabCancel.setTextColor(Color.WHITE);
            tvTabService.setTextColor(Color.parseColor("#E65100"));
        }

        if (!showingTemporaryBus) {
            recyclerView.setVisibility(!cancellation ? View.VISIBLE : View.GONE);
            recyclerCancellations.setVisibility(cancellation ? View.VISIBLE : View.GONE);
        } else {
            recyclerTempRequests.setVisibility(!cancellation ? View.VISIBLE : View.GONE);
            recyclerTempCancellations.setVisibility(cancellation ? View.VISIBLE : View.GONE);
        }

        updateEmptyState();
        updateTotalBadge();
    }

    private void updateEmptyState() {
        boolean empty;
        if (!showingTemporaryBus)
            empty = showingCancellation ? cancelList.isEmpty() : requestList.isEmpty();
        else
            empty = showingCancellation ? tempCancelList.isEmpty() : tempRequestList.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        tvEmpty.setText(showingCancellation
                ? "No pending cancellation requests"
                : "No pending bus service requests");
    }

    private void updateTotalBadge() {
        int total;
        if (!showingTemporaryBus)
            total = showingCancellation ? countPermCancel : countPermService;
        else
            total = showingCancellation ? countTempCancel : countTempService;
        tvPendingCount.setText(String.valueOf(total));
    }

    // ══════════════════════════════════════════════════════════════════
    // PERMANENT BUS SERVICE — bus_requests
    // ══════════════════════════════════════════════════════════════════
    public void loadBusServiceRequests() {
        showLoading(true);
        db.collection("bus_requests")
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(snapshot -> {
                    showLoading(false);
                    requestList.clear();
                    countPermService = snapshot.size(); // ✅

                    if (snapshot.isEmpty()) {
                        adapter.notifyDataSetChanged();
                        refreshAllBadges();
                        updateEmptyState();
                        return;
                    }

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        AdminRequestModel m = new AdminRequestModel();
                        m.requestId     = doc.getId();
                        m.studentId     = doc.getString("student_id");
                        m.routeId       = doc.getString("route_id");
                        m.routeName     = doc.getString("route_name");
                        m.routeDetails  = doc.getString("route_details");
                        m.busNumber     = doc.getString("bus_number");
                        m.sector        = doc.getString("sector");
                        m.selectedStop  = doc.getString("selected_stop");
                        m.timing        = doc.getString("timing");
                        m.idCardUrl     = doc.getString("id_card_url");
                        m.status        = doc.getString("status");
                        m.routePath     = doc.getString("route_path");
                        m.morningPickup = doc.getString("morning_pickup");
                        m.eveningDrop   = doc.getString("evening_drop");
                        m.paymentStatus = doc.getString("payment_status");
                        if (m.paymentStatus == null || m.paymentStatus.isEmpty())
                            m.paymentStatus = "PENDING";
                        Object feeObj = doc.get("fee_per_six_months");
                        if (feeObj instanceof Number)
                            m.fee = ((Number) feeObj).doubleValue();
                        Object tsObj = doc.get("timestamp");
                        if (tsObj instanceof Timestamp)
                            m.timestamp = ((Timestamp) tsObj).toDate().getTime();
                        requestList.add(m);
                    }
                    fetchStudentDetails();
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void fetchStudentDetails() {
        int total = requestList.size();
        if (total == 0) { updateServiceUI(); return; }
        final int[] done = {0};
        for (AdminRequestModel m : requestList) {
            if (m.studentId == null || m.studentId.isEmpty()) {
                done[0]++;
                if (done[0] == total) updateServiceUI();
                continue;
            }
            db.collection("users").document(m.studentId).get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            m.studentName     = doc.getString("username");
                            m.studentRegNo    = doc.getString("register_no");
                            m.studentPhone    = doc.getString("contact_no");
                            m.studentEmail    = doc.getString("email");
                            m.studentDept     = doc.getString("department");
                            m.studentCourse   = doc.getString("course");
                            m.studentYear     = doc.getString("year");
                            m.studentPhotoUrl = doc.getString("profile_image_url");
                            m.studentAddress  = doc.getString("address");
                            m.parentName      = doc.getString("emergency_contact_name");
                            m.parentPhone     = doc.getString("emergency_contact");
                            m.role            = doc.getString("role");
                        }
                        done[0]++;
                        if (done[0] == total) updateServiceUI();
                    })
                    .addOnFailureListener(e -> {
                        done[0]++;
                        if (done[0] == total) updateServiceUI();
                    });
        }
    }

    private void updateServiceUI() {
        adapter.notifyDataSetChanged();
        refreshAllBadges();
        updateEmptyState();
    }

    // ══════════════════════════════════════════════════════════════════
    // PERMANENT CANCELLATION — cancel_requests
    // ══════════════════════════════════════════════════════════════════
    private void loadCancellationRequests() {
        db.collection("cancel_requests")
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(snap -> {
                    cancelList.clear();
                    countPermCancel = snap.size(); // ✅

                    if (snap.isEmpty()) {
                        cancelAdapter.notifyDataSetChanged();
                        refreshAllBadges();
                        updateEmptyState();
                        return;
                    }
                    AtomicInteger pending = new AtomicInteger(snap.size());
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        CancellationHistoryModel m = new CancellationHistoryModel();
                        m.docId       = doc.getId();
                        m.studentId   = doc.getString("student_id");
                        m.routeId     = doc.getString("route_id");
                        m.status      = doc.getString("status");
                        m.adminRemark = doc.getString("admin_remark");
                        Timestamp ts  = doc.getTimestamp("requested_at");
                        if (ts != null) m.requestedAt = ts.toDate();
                        cancelList.add(m);
                        loadCancelStudentAndRoute(m, () -> {
                            if (pending.decrementAndGet() == 0) {
                                runOnUiThread(() -> {
                                    cancelAdapter.notifyDataSetChanged();
                                    refreshAllBadges();
                                    updateEmptyState();
                                });
                            }
                        });
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Failed to load cancellations: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    // ══════════════════════════════════════════════════════════════════
    // TEMPORARY BUS SERVICE — temporary_bus_requests
    // ══════════════════════════════════════════════════════════════════
    public void loadTempRequests() {
        db.collection("temporary_bus_requests")
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(snapshot -> {
                    tempRequestList.clear();
                    countTempService = snapshot.size(); // ✅

                    if (snapshot.isEmpty()) {
                        tempAdapter.notifyDataSetChanged();
                        refreshAllBadges();
                        updateEmptyState();
                        return;
                    }

                    AtomicInteger pending = new AtomicInteger(snapshot.size());
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        AdminRequestModel m = new AdminRequestModel();
                        m.requestId    = doc.getId();
                        m.studentId    = doc.getString("student_id");
                        m.routeName    = doc.getString("route_name");
                        m.selectedStop = doc.getString("selected_stop");
                        m.status       = doc.getString("status");
                        m.idCardUrl    = doc.getString("id_card_url");
                        m.reason       = doc.getString("reason");

                        String startStr = doc.getString("start_date");
                        String endStr   = doc.getString("end_date");
                        if (startStr != null && endStr != null)
                            m.timing = startStr + " → " + endStr;

                        Long startMs = doc.getLong("start_date_ms");
                        Long endMs   = doc.getLong("end_date_ms");
                        if (startMs != null) m.startDate = startMs;
                        if (endMs   != null) m.endDate   = endMs;

                        Object tsObj = doc.get("created_at");
                        if (tsObj instanceof Long)
                            m.timestamp = (Long) tsObj;
                        else if (tsObj instanceof Timestamp)
                            m.timestamp = ((Timestamp) tsObj).toDate().getTime();

                        tempRequestList.add(m);

                        if (m.studentId != null && !m.studentId.isEmpty()) {
                            db.collection("users").document(m.studentId).get()
                                    .addOnSuccessListener(userDoc -> {
                                        if (userDoc.exists()) {
                                            m.studentName     = userDoc.getString("username");
                                            m.studentRegNo    = userDoc.getString("register_no");
                                            m.studentPhone    = userDoc.getString("contact_no");
                                            m.studentEmail    = userDoc.getString("email");
                                            m.studentPhotoUrl = userDoc.getString("profile_image_url");
                                        }
                                        if (pending.decrementAndGet() == 0)
                                            runOnUiThread(this::updateTempServiceUI);
                                    })
                                    .addOnFailureListener(e -> {
                                        if (pending.decrementAndGet() == 0)
                                            runOnUiThread(this::updateTempServiceUI);
                                    });
                        } else {
                            if (pending.decrementAndGet() == 0)
                                runOnUiThread(this::updateTempServiceUI);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Failed to load temp requests: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    private void updateTempServiceUI() {
        tempAdapter.notifyDataSetChanged();
        refreshAllBadges();
        updateEmptyState();
    }

    // ══════════════════════════════════════════════════════════════════
    // TEMPORARY CANCELLATION — temp_bus_cancel_requests
    // ══════════════════════════════════════════════════════════════════
    private void loadTempCancellationRequests() {
        db.collection("temp_bus_cancel_requests")
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(snap -> {
                    tempCancelList.clear();
                    countTempCancel = snap.size(); // ✅

                    if (snap.isEmpty()) {
                        tempCancelAdapter.notifyDataSetChanged();
                        refreshAllBadges();
                        updateEmptyState();
                        return;
                    }
                    AtomicInteger pending = new AtomicInteger(snap.size());
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        CancellationHistoryModel m = new CancellationHistoryModel();
                        m.docId       = doc.getId();
                        m.studentId   = doc.getString("student_id");
                        m.routeId     = doc.getString("route_id");
                        m.status      = doc.getString("status");
                        m.adminRemark = doc.getString("admin_remark");
                        m.requestId   = doc.getString("request_id");
                        Timestamp ts  = doc.getTimestamp("requested_at");
                        if (ts != null) m.requestedAt = ts.toDate();
                        tempCancelList.add(m);
                        loadCancelStudentAndRoute(m, () -> {
                            if (pending.decrementAndGet() == 0) {
                                runOnUiThread(() -> {
                                    tempCancelAdapter.notifyDataSetChanged();
                                    refreshAllBadges();
                                    updateEmptyState();
                                });
                            }
                        });
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Failed to load temp cancellations: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    // ── Shared helpers ────────────────────────────────────────────────
    private void loadCancelStudentAndRoute(CancellationHistoryModel m,
                                           Runnable onDone) {
        if (m.studentId != null && !m.studentId.isEmpty()) {
            db.collection("users").document(m.studentId).get()
                    .addOnSuccessListener(doc -> {
                        if (doc != null && doc.exists()) {
                            m.studentName = doc.getString("username");
                            if (m.studentName == null)
                                m.studentName = doc.getString("name");
                            m.studentEmail = doc.getString("email");
                        }
                        loadCancelRoute(m, onDone);
                    })
                    .addOnFailureListener(e -> loadCancelRoute(m, onDone));
        } else {
            loadCancelRoute(m, onDone);
        }
    }

    private void loadCancelRoute(CancellationHistoryModel m, Runnable onDone) {
        if (m.routeId != null && !m.routeId.isEmpty()) {
            db.collection("routes").document(m.routeId).get()
                    .addOnSuccessListener(doc -> {
                        if (doc != null && doc.exists()) {
                            m.busNumber = doc.getString("bus_number");
                            m.routeName = doc.getString("route_name");
                        }
                        onDone.run();
                    })
                    .addOnFailureListener(e -> onDone.run());
        } else {
            onDone.run();
        }
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!showingTemporaryBus && !showingCancellation)
            recyclerView.setVisibility(show ? View.GONE : View.VISIBLE);
    }
}