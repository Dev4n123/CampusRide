package com.example.campusride;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class ApprovalStatusActivity extends BaseStudentActivity {

    // ── TAB VIEWS ──
    private LinearLayout tabPermanent, tabTemporary;
    private ImageView iconPermanent, iconTemporary;
    private TextView textPermanent, textTemporary;
    private View indicatorPermanent, indicatorTemporary;
    private LinearLayout contentPermanent, contentTemporary;

    // ── PERMANENT BUS ──
    private RecyclerView recyclerPending, recyclerApproved, recyclerRejected;
    private View sectionBusRequests, sectionPending, sectionApproved, sectionRejected;
    private RecyclerView recyclerCancelPending, recyclerCancelApproved, recyclerCancelRejected;
    private View sectionCancelRequests, sectionCancelPending, sectionCancelApproved, sectionCancelRejected;

    // ── TEMPORARY BUS ──
    private RecyclerView recyclerTempPending, recyclerTempApproved, recyclerTempRejected;
    private View sectionTempRequests, sectionTempPending, sectionTempApproved, sectionTempRejected;
    private RecyclerView recyclerTempCancelPending, recyclerTempCancelApproved, recyclerTempCancelRejected;
    private View sectionTempCancelRequests, sectionTempCancelPending, sectionTempCancelApproved, sectionTempCancelRejected;

    private ProgressBar progressBar;
    private TextView tvEmpty;
    private Spinner spinnerStatusType;

    private FirebaseFirestore db;

    // Permanent adapters
    private ApprovalStatusAdapter adapterPending, adapterApproved, adapterRejected;
    private CancelRequestAdapter adapterCancelPending, adapterCancelApproved, adapterCancelRejected;

    // Temporary adapters
    private ApprovalStatusAdapter adapterTempPending, adapterTempApproved, adapterTempRejected;
    private CancelRequestAdapter adapterTempCancelPending, adapterTempCancelApproved, adapterTempCancelRejected;

    // Permanent lists
    private final List<ApprovalRequestModel> listPending  = new ArrayList<>();
    private final List<ApprovalRequestModel> listApproved = new ArrayList<>();
    private final List<ApprovalRequestModel> listRejected = new ArrayList<>();
    private final List<CancelRequestModel> listCancelPending  = new ArrayList<>();
    private final List<CancelRequestModel> listCancelApproved = new ArrayList<>();
    private final List<CancelRequestModel> listCancelRejected = new ArrayList<>();

    // Temporary lists
    private final List<ApprovalRequestModel> listTempPending  = new ArrayList<>();
    private final List<ApprovalRequestModel> listTempApproved = new ArrayList<>();
    private final List<ApprovalRequestModel> listTempRejected = new ArrayList<>();
    private final List<CancelRequestModel> listTempCancelPending  = new ArrayList<>();
    private final List<CancelRequestModel> listTempCancelApproved = new ArrayList<>();
    private final List<CancelRequestModel> listTempCancelRejected = new ArrayList<>();

    private boolean isTemporaryTab = false;
    private int spinnerSelection   = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_approval_status);
        setToolbarTitle("Request Status");
        highlightMenu(navApprovalStatus);

        if (userId == null) {
            Toast.makeText(this, "Session expired.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        initViews();
        setupTabs();
        setupSpinner();
        setupRecyclerViews();
        loadBusRequests();
        loadCancelRequests();
        loadTempRequests();
        loadTempCancelRequests();
    }

    // ══════════════════════════════════════════════════════════════════
    // INIT VIEWS
    // ══════════════════════════════════════════════════════════════════

    private void initViews() {
        tabPermanent       = findViewById(R.id.tabPermanent);
        tabTemporary       = findViewById(R.id.tabTemporary);
        iconPermanent      = findViewById(R.id.iconPermanent);
        iconTemporary      = findViewById(R.id.iconTemporary);
        textPermanent      = findViewById(R.id.textPermanent);
        textTemporary      = findViewById(R.id.textTemporary);
        indicatorPermanent = findViewById(R.id.indicatorPermanent);
        indicatorTemporary = findViewById(R.id.indicatorTemporary);
        contentPermanent   = findViewById(R.id.contentPermanent);
        contentTemporary   = findViewById(R.id.contentTemporary);

        spinnerStatusType  = findViewById(R.id.spinnerStatusType);
        progressBar        = findViewById(R.id.progressBar);
        tvEmpty            = findViewById(R.id.tvEmpty);

        // Permanent
        sectionBusRequests   = findViewById(R.id.sectionBusRequests);
        sectionPending       = findViewById(R.id.sectionPending);
        sectionApproved      = findViewById(R.id.sectionApproved);
        sectionRejected      = findViewById(R.id.sectionRejected);
        recyclerPending      = findViewById(R.id.recyclerPending);
        recyclerApproved     = findViewById(R.id.recyclerApproved);
        recyclerRejected     = findViewById(R.id.recyclerRejected);

        sectionCancelRequests  = findViewById(R.id.sectionCancelRequests);
        sectionCancelPending   = findViewById(R.id.sectionCancelPending);
        sectionCancelApproved  = findViewById(R.id.sectionCancelApproved);
        sectionCancelRejected  = findViewById(R.id.sectionCancelRejected);
        recyclerCancelPending  = findViewById(R.id.recyclerCancelPending);
        recyclerCancelApproved = findViewById(R.id.recyclerCancelApproved);
        recyclerCancelRejected = findViewById(R.id.recyclerCancelRejected);

        // Temporary
        sectionTempRequests      = findViewById(R.id.sectionTempRequests);
        sectionTempPending       = findViewById(R.id.sectionTempPending);
        sectionTempApproved      = findViewById(R.id.sectionTempApproved);
        sectionTempRejected      = findViewById(R.id.sectionTempRejected);
        recyclerTempPending      = findViewById(R.id.recyclerTempPending);
        recyclerTempApproved     = findViewById(R.id.recyclerTempApproved);
        recyclerTempRejected     = findViewById(R.id.recyclerTempRejected);

        sectionTempCancelRequests  = findViewById(R.id.sectionTempCancelRequests);
        sectionTempCancelPending   = findViewById(R.id.sectionTempCancelPending);
        sectionTempCancelApproved  = findViewById(R.id.sectionTempCancelApproved);
        sectionTempCancelRejected  = findViewById(R.id.sectionTempCancelRejected);
        recyclerTempCancelPending  = findViewById(R.id.recyclerTempCancelPending);
        recyclerTempCancelApproved = findViewById(R.id.recyclerTempCancelApproved);
        recyclerTempCancelRejected = findViewById(R.id.recyclerTempCancelRejected);
    }

    // ══════════════════════════════════════════════════════════════════
    // TABS
    // ══════════════════════════════════════════════════════════════════

    private void setupTabs() {
        tabPermanent.setOnClickListener(v -> switchTab(false));
        tabTemporary.setOnClickListener(v -> switchTab(true));
        switchTab(false);
    }

    private void switchTab(boolean temporary) {
        isTemporaryTab = temporary;

        int permanentColor = temporary ? 0xFFAAAAAA : 0xFF1976D2;
        iconPermanent.setColorFilter(permanentColor);
        textPermanent.setTextColor(permanentColor);
        textPermanent.setTypeface(null, temporary
                ? android.graphics.Typeface.NORMAL
                : android.graphics.Typeface.BOLD);
        indicatorPermanent.setBackgroundColor(temporary ? 0x00000000 : 0xFF1976D2);

        int temporaryColor = temporary ? 0xFF1976D2 : 0xFFAAAAAA;
        iconTemporary.setColorFilter(temporaryColor);
        textTemporary.setTextColor(temporaryColor);
        textTemporary.setTypeface(null, temporary
                ? android.graphics.Typeface.BOLD
                : android.graphics.Typeface.NORMAL);
        indicatorTemporary.setBackgroundColor(temporary ? 0xFF1976D2 : 0x00000000);

        contentPermanent.setVisibility(temporary ? View.GONE  : View.VISIBLE);
        contentTemporary.setVisibility(temporary ? View.VISIBLE : View.GONE);

        updateSectionVisibility();
    }

    // ══════════════════════════════════════════════════════════════════
    // SPINNER
    // ══════════════════════════════════════════════════════════════════

    private void setupSpinner() {
        List<String> options = new ArrayList<>();
        options.add("Approval Status");
        options.add("Cancellation Status");

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        spinnerStatusType.setAdapter(adapter);

        spinnerStatusType.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent,
                                               View view, int pos, long id) {
                        spinnerSelection = pos;
                        updateSectionVisibility();
                    }
                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // RECYCLER VIEWS
    // ══════════════════════════════════════════════════════════════════

    private void setupRecyclerViews() {
        setLM(recyclerPending, recyclerApproved, recyclerRejected,
                recyclerCancelPending, recyclerCancelApproved,
                recyclerCancelRejected);

        adapterPending        = new ApprovalStatusAdapter(this, listPending,  "PENDING");
        adapterApproved       = new ApprovalStatusAdapter(this, listApproved, "APPROVED");
        adapterRejected       = new ApprovalStatusAdapter(this, listRejected, "REJECTED");
        adapterCancelPending  = new CancelRequestAdapter(this, listCancelPending,  "PENDING");
        adapterCancelApproved = new CancelRequestAdapter(this, listCancelApproved, "APPROVED");
        adapterCancelRejected = new CancelRequestAdapter(this, listCancelRejected, "REJECTED");

        recyclerPending.setAdapter(adapterPending);
        recyclerApproved.setAdapter(adapterApproved);
        recyclerRejected.setAdapter(adapterRejected);
        recyclerCancelPending.setAdapter(adapterCancelPending);
        recyclerCancelApproved.setAdapter(adapterCancelApproved);
        recyclerCancelRejected.setAdapter(adapterCancelRejected);

        setLM(recyclerTempPending, recyclerTempApproved, recyclerTempRejected,
                recyclerTempCancelPending, recyclerTempCancelApproved,
                recyclerTempCancelRejected);

        adapterTempPending        = new ApprovalStatusAdapter(this, listTempPending,  "PENDING");
        adapterTempApproved       = new ApprovalStatusAdapter(this, listTempApproved, "APPROVED");
        adapterTempRejected       = new ApprovalStatusAdapter(this, listTempRejected, "REJECTED");
        adapterTempCancelPending  = new CancelRequestAdapter(this, listTempCancelPending,  "PENDING");
        adapterTempCancelApproved = new CancelRequestAdapter(this, listTempCancelApproved, "APPROVED");
        adapterTempCancelRejected = new CancelRequestAdapter(this, listTempCancelRejected, "REJECTED");

        recyclerTempPending.setAdapter(adapterTempPending);
        recyclerTempApproved.setAdapter(adapterTempApproved);
        recyclerTempRejected.setAdapter(adapterTempRejected);
        recyclerTempCancelPending.setAdapter(adapterTempCancelPending);
        recyclerTempCancelApproved.setAdapter(adapterTempCancelApproved);
        recyclerTempCancelRejected.setAdapter(adapterTempCancelRejected);
    }

    private void setLM(RecyclerView... recyclers) {
        for (RecyclerView rv : recyclers) {
            rv.setLayoutManager(new LinearLayoutManager(this));
            rv.setNestedScrollingEnabled(false);
        }
    }

    public void refreshRequests() {
        loadBusRequests();
        loadCancelRequests();
        loadTempRequests();
        loadTempCancelRequests();
    }

    // ══════════════════════════════════════════════════════════════════
    // PERMANENT BUS APPROVAL — bus_requests
    // ══════════════════════════════════════════════════════════════════

    private void loadBusRequests() {
        showLoading(true);
        db.collection("bus_requests")
                .whereEqualTo("student_id", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    listPending.clear();
                    listApproved.clear();
                    listRejected.clear();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        ApprovalRequestModel m = buildApprovalModel(doc);
                        if (m.status == null) continue;
                        switch (m.status.toUpperCase()) {
                            case "PENDING":  listPending.add(m);  break;
                            case "APPROVED": listApproved.add(m); break;
                            case "REJECTED": listRejected.add(m); break;
                        }
                    }
                    adapterPending.notifyDataSetChanged();
                    adapterApproved.notifyDataSetChanged();
                    adapterRejected.notifyDataSetChanged();
                    showLoading(false);
                    updateSectionVisibility();
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // PERMANENT BUS CANCELLATION — cancel_requests
    // ══════════════════════════════════════════════════════════════════

    private void loadCancelRequests() {
        db.collection("cancel_requests")
                .whereEqualTo("student_id", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    listCancelPending.clear();
                    listCancelApproved.clear();
                    listCancelRejected.clear();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        CancelRequestModel m = buildCancelModel(doc);
                        if (m.status == null) continue;
                        switch (m.status.toUpperCase()) {
                            case "PENDING":  listCancelPending.add(m);  break;
                            case "APPROVED": listCancelApproved.add(m); break;
                            case "REJECTED": listCancelRejected.add(m); break;
                        }
                    }
                    adapterCancelPending.notifyDataSetChanged();
                    adapterCancelApproved.notifyDataSetChanged();
                    adapterCancelRejected.notifyDataSetChanged();
                    updateSectionVisibility();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load cancellations: "
                                + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    // ══════════════════════════════════════════════════════════════════
    // TEMPORARY BUS APPROVAL — temporary_bus_requests
    // ══════════════════════════════════════════════════════════════════

    private void loadTempRequests() {
        db.collection("temporary_bus_requests")
                .whereEqualTo("student_id", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    listTempPending.clear();
                    listTempApproved.clear();
                    listTempRejected.clear();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        ApprovalRequestModel m = new ApprovalRequestModel();
                        m.requestId    = doc.getId();
                        m.routeName    = doc.getString("route_name");
                        m.busNumber    = doc.getString("route_title");
                        m.selectedStop = doc.getString("selected_stop");
                        m.timing       = doc.getString("start_date")
                                + " → " + doc.getString("end_date");
                        m.status       = doc.getString("status");
                        m.adminRemark  = doc.getString("admin_remark");
                        m.requestType  = "TEMPORARY";
                        Object ts = doc.get("created_at");
                        if (ts instanceof Long)
                            m.timestamp = (Long) ts;
                        else if (ts instanceof Timestamp)
                            m.timestamp = ((Timestamp) ts).toDate().getTime();
                        if (m.status == null) continue;
                        switch (m.status.toUpperCase()) {
                            case "PENDING":   listTempPending.add(m);  break;
                            case "APPROVED":  listTempApproved.add(m); break;
                            case "REJECTED":  listTempRejected.add(m); break;
                            case "COMPLETED": listTempApproved.add(m); break; // show completed as approved
                            case "CANCELLED": listTempRejected.add(m); break; // show cancelled as rejected
                        }
                    }
                    adapterTempPending.notifyDataSetChanged();
                    adapterTempApproved.notifyDataSetChanged();
                    adapterTempRejected.notifyDataSetChanged();
                    updateSectionVisibility();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load temp requests: "
                                + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    // ══════════════════════════════════════════════════════════════════
    // ✅ FIXED: TEMPORARY BUS CANCELLATION — temp_bus_cancel_requests
    // Was wrongly reading from cancel_requests with request_type=TEMPORARY
    // ══════════════════════════════════════════════════════════════════

    private void loadTempCancelRequests() {
        db.collection("temp_bus_cancel_requests") // ✅ correct collection
                .whereEqualTo("student_id", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    listTempCancelPending.clear();
                    listTempCancelApproved.clear();
                    listTempCancelRejected.clear();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        CancelRequestModel m = buildCancelModel(doc);
                        if (m.status == null) continue;
                        switch (m.status.toUpperCase()) {
                            case "PENDING":  listTempCancelPending.add(m);  break;
                            case "APPROVED": listTempCancelApproved.add(m); break;
                            case "REJECTED": listTempCancelRejected.add(m); break;
                        }
                    }
                    adapterTempCancelPending.notifyDataSetChanged();
                    adapterTempCancelApproved.notifyDataSetChanged();
                    adapterTempCancelRejected.notifyDataSetChanged();
                    updateSectionVisibility();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load temp cancellations: "
                                + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    // ══════════════════════════════════════════════════════════════════
    // MODEL BUILDERS
    // ══════════════════════════════════════════════════════════════════

    private ApprovalRequestModel buildApprovalModel(DocumentSnapshot doc) {
        ApprovalRequestModel m = new ApprovalRequestModel();
        m.routeName        = doc.getString("route_name");
        m.routeDetails     = doc.getString("route_details");
        m.busNumber        = doc.getString("bus_number");
        m.sector           = doc.getString("sector");
        m.selectedStop     = doc.getString("selected_stop");
        m.timing           = doc.getString("timing");
        m.status           = doc.getString("status");
        m.requestId        = doc.getId();
        m.requestType      = doc.getString("request_type");
        m.previousBusRoute = doc.getString("previous_bus_route");
        m.reviewedBy       = doc.getString("reviewed_by");
        m.adminRemark      = doc.getString("admin_remark");
        Object tsObj = doc.get("timestamp");
        if (tsObj instanceof Timestamp)
            m.timestamp = ((Timestamp) tsObj).toDate().getTime();
        else if (tsObj instanceof Number)
            m.timestamp = ((Number) tsObj).longValue();
        Object rtsObj = doc.get("reviewed_timestamp");
        if (rtsObj instanceof Timestamp)
            m.reviewedTimestamp = ((Timestamp) rtsObj).toDate().getTime();
        else if (rtsObj instanceof Number)
            m.reviewedTimestamp = ((Number) rtsObj).longValue();
        return m;
    }

    private CancelRequestModel buildCancelModel(DocumentSnapshot doc) {
        CancelRequestModel m = new CancelRequestModel();
        m.cancelId    = doc.getId();
        m.studentId   = doc.getString("student_id");
        m.requestId   = doc.getString("request_id");
        m.routeId     = doc.getString("route_id");
        m.status      = doc.getString("status");
        m.adminRemark = doc.getString("admin_remark");
        Object tsObj = doc.get("requested_at");
        if (tsObj instanceof Timestamp)
            m.requestedAt = ((Timestamp) tsObj).toDate().getTime();
        Object rtsObj = doc.get("reviewed_at");
        if (rtsObj instanceof Timestamp)
            m.reviewedAt = ((Timestamp) rtsObj).toDate().getTime();
        return m;
    }

    // ══════════════════════════════════════════════════════════════════
    // SECTION VISIBILITY
    // ══════════════════════════════════════════════════════════════════

    private void updateSectionVisibility() {
        if (!isTemporaryTab) {
            contentPermanent.setVisibility(View.VISIBLE);
            contentTemporary.setVisibility(View.GONE);
            if (spinnerSelection == 0) {
                sectionBusRequests.setVisibility(View.VISIBLE);
                sectionCancelRequests.setVisibility(View.GONE);
                sectionPending.setVisibility(
                        listPending.isEmpty() ? View.GONE : View.VISIBLE);
                sectionApproved.setVisibility(
                        listApproved.isEmpty() ? View.GONE : View.VISIBLE);
                sectionRejected.setVisibility(
                        listRejected.isEmpty() ? View.GONE : View.VISIBLE);
                tvEmpty.setVisibility(
                        listPending.isEmpty() && listApproved.isEmpty()
                                && listRejected.isEmpty()
                                ? View.VISIBLE : View.GONE);
            } else {
                sectionBusRequests.setVisibility(View.GONE);
                sectionCancelRequests.setVisibility(View.VISIBLE);
                sectionCancelPending.setVisibility(
                        listCancelPending.isEmpty() ? View.GONE : View.VISIBLE);
                sectionCancelApproved.setVisibility(
                        listCancelApproved.isEmpty() ? View.GONE : View.VISIBLE);
                sectionCancelRejected.setVisibility(
                        listCancelRejected.isEmpty() ? View.GONE : View.VISIBLE);
                tvEmpty.setVisibility(
                        listCancelPending.isEmpty() && listCancelApproved.isEmpty()
                                && listCancelRejected.isEmpty()
                                ? View.VISIBLE : View.GONE);
            }
        } else {
            contentPermanent.setVisibility(View.GONE);
            contentTemporary.setVisibility(View.VISIBLE);
            if (spinnerSelection == 0) {
                sectionTempRequests.setVisibility(View.VISIBLE);
                sectionTempCancelRequests.setVisibility(View.GONE);
                sectionTempPending.setVisibility(
                        listTempPending.isEmpty() ? View.GONE : View.VISIBLE);
                sectionTempApproved.setVisibility(
                        listTempApproved.isEmpty() ? View.GONE : View.VISIBLE);
                sectionTempRejected.setVisibility(
                        listTempRejected.isEmpty() ? View.GONE : View.VISIBLE);
                tvEmpty.setVisibility(
                        listTempPending.isEmpty() && listTempApproved.isEmpty()
                                && listTempRejected.isEmpty()
                                ? View.VISIBLE : View.GONE);
            } else {
                sectionTempRequests.setVisibility(View.GONE);
                sectionTempCancelRequests.setVisibility(View.VISIBLE);
                sectionTempCancelPending.setVisibility(
                        listTempCancelPending.isEmpty() ? View.GONE : View.VISIBLE);
                sectionTempCancelApproved.setVisibility(
                        listTempCancelApproved.isEmpty() ? View.GONE : View.VISIBLE);
                sectionTempCancelRejected.setVisibility(
                        listTempCancelRejected.isEmpty() ? View.GONE : View.VISIBLE);
                tvEmpty.setVisibility(
                        listTempCancelPending.isEmpty()
                                && listTempCancelApproved.isEmpty()
                                && listTempCancelRejected.isEmpty()
                                ? View.VISIBLE : View.GONE);
            }
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // HELPERS
    // ══════════════════════════════════════════════════════════════════

    private void showLoading(boolean show) {
        if (progressBar != null)
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }
}