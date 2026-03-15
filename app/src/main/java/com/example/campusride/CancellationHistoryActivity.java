package com.example.campusride;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

public class CancellationHistoryActivity extends BaseAdminActivity {

    RecyclerView recycler;
    ProgressBar  progressBar;
    LinearLayout llEmpty;
    TextView     tvEmpty;
    EditText     etSearch;
    ImageView    btnClearSearch;

    FirebaseFirestore db;
    CancellationHistoryAdapter adapter;

    final List<CancellationHistoryModel> allList      = new ArrayList<>();
    final List<CancellationHistoryModel> filteredList = new ArrayList<>();

    String currentSearch = "";

    final SimpleDateFormat sdf =
            new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());

    // ─────────────────────────────────────────────────────────────
    //  onCreate
    // ─────────────────────────────────────────────────────────────
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);          // loads base layout + drawer + toolbar
        inflateContent(R.layout.activity_cancellation_history); // injects page into frame
        setToolbarTitle("Cancellation History");
        highlightMenu(navCancellationHistory);

        db = FirebaseFirestore.getInstance();

        recycler       = findViewById(R.id.recyclerCancellations);
        progressBar    = findViewById(R.id.progressBar);
        llEmpty        = findViewById(R.id.llEmpty);
        tvEmpty        = findViewById(R.id.tvEmpty);
        etSearch       = findViewById(R.id.etSearch);
        btnClearSearch = findViewById(R.id.btnClearSearch);

        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CancellationHistoryAdapter(this, filteredList);
        recycler.setAdapter(adapter);

        adapter.setOnItemClickListener(this::showDetailBottomSheet);

        setupSearch();
        loadData();
    }

    // ─────────────────────────────────────────────────────────────
    //  Search
    // ─────────────────────────────────────────────────────────────
    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int i1, int i2) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override public void onTextChanged(CharSequence s, int i, int i1, int i2) {
                currentSearch = s.toString().trim().toLowerCase();
                btnClearSearch.setVisibility(
                        currentSearch.isEmpty() ? View.GONE : View.VISIBLE);
                applyFilters();
            }
        });
        btnClearSearch.setOnClickListener(v -> {
            etSearch.setText("");
            currentSearch = "";
            btnClearSearch.setVisibility(View.GONE);
            applyFilters();
        });
    }

    // ─────────────────────────────────────────────────────────────
    //  Bottom Sheet
    // ─────────────────────────────────────────────────────────────
    private void showDetailBottomSheet(CancellationHistoryModel m) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = LayoutInflater.from(this)
                .inflate(R.layout.bottom_sheet_cancellation_detail, null);

        // Expand fully so content is scrollable and nothing is cut off
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.getBehavior().setSkipCollapsed(true);

        // ── View references ──
        ShapeableImageView bsAvatar    = sheet.findViewById(R.id.bsStudentAvatar);
        TextView bsStudentName         = sheet.findViewById(R.id.bsStudentName);
        TextView bsStudentEmail        = sheet.findViewById(R.id.bsStudentEmail);
        TextView bsStatus              = sheet.findViewById(R.id.bsStatus);
        TextView bsBusNumber           = sheet.findViewById(R.id.bsBusNumber);
        TextView bsRouteName           = sheet.findViewById(R.id.bsRouteName);
        TextView bsRequestedDate       = sheet.findViewById(R.id.bsRequestedDate);
        TextView bsReviewedDate        = sheet.findViewById(R.id.bsReviewedDate);
        TextView bsReviewedLabel       = sheet.findViewById(R.id.bsReviewedLabel);
        TextView bsRemark              = sheet.findViewById(R.id.bsRemark);
        View     bsLlReviewedDate      = sheet.findViewById(R.id.bsLlReviewedDate);
        View     bsLlRemark            = sheet.findViewById(R.id.bsLlRemark);
        ImageView bsReviewedIcon       = sheet.findViewById(R.id.bsReviewedIcon);
        View     bsReviewedIconBg      = sheet.findViewById(R.id.bsReviewedIconBg);

        // ── Static text fields ──
        bsStudentName.setText(m.studentName  != null ? m.studentName  : "Unknown");
        bsStudentEmail.setText(m.studentEmail != null ? m.studentEmail : m.studentId);
        bsBusNumber.setText(m.busNumber       != null ? m.busNumber    : "--");
        bsRouteName.setText(m.routeName       != null ? m.routeName    : "--");

        if (m.requestedAt != null)
            bsRequestedDate.setText(sdf.format(m.requestedAt));

        // ── Profile image: load from Firestore → Glide ──
        if (m.studentId != null && !m.studentId.trim().isEmpty()) {
            db.collection("users").document(m.studentId.trim()).get()
                    .addOnSuccessListener(doc -> {
                        if (doc != null && doc.exists()) {
                            String url = doc.getString("profile_image_url");
                            if (url == null || url.isEmpty())
                                url = doc.getString("profile_image_uri");
                            if (url != null && !url.isEmpty()) {
                                final String finalUrl = url;
                                runOnUiThread(() ->
                                        Glide.with(CancellationHistoryActivity.this)
                                                .load(finalUrl)
                                                .placeholder(R.drawable.ic_profile)
                                                .error(R.drawable.ic_profile)
                                                .centerCrop()
                                                .into(bsAvatar)
                                );
                            }
                        }
                    });
        }

        // ── Status pill + timeline row ──
        String status = m.status != null
                ? m.status.toUpperCase(Locale.ROOT) : "PENDING";

        switch (status) {
            case "APPROVED":
            case "CANCELLED":
                setStatusPill(bsStatus, "APPROVED",
                        Color.parseColor("#2E7D32"),   // dark green
                        Color.WHITE);
                if (m.reviewedAt != null) {
                    bsLlReviewedDate.setVisibility(View.VISIBLE);
                    bsReviewedDate.setText(sdf.format(m.reviewedAt));
                    bsReviewedDate.setTextColor(Color.parseColor("#4CAF50"));
                    bsReviewedLabel.setText("Cancellation Approved");
                    bsReviewedLabel.setTextColor(Color.parseColor("#212121"));
                    bsReviewedIcon.setImageResource(R.drawable.ic_check_circle);
                    bsReviewedIcon.setColorFilter(Color.parseColor("#4CAF50"));
                    bsReviewedIconBg.setBackgroundResource(R.drawable.bg_circle_green_light);
                }
                break;

            case "REJECTED":
                setStatusPill(bsStatus, "REJECTED",
                        Color.parseColor("#C62828"),   // dark red
                        Color.WHITE);
                if (m.reviewedAt != null) {
                    bsLlReviewedDate.setVisibility(View.VISIBLE);
                    bsReviewedDate.setText(sdf.format(m.reviewedAt));
                    bsReviewedDate.setTextColor(Color.parseColor("#E53935"));
                    bsReviewedLabel.setText("Cancellation Rejected");
                    bsReviewedLabel.setTextColor(Color.parseColor("#212121"));
                    bsReviewedIcon.setImageResource(R.drawable.ic_cancel);
                    bsReviewedIcon.setColorFilter(Color.parseColor("#E53935"));
                    bsReviewedIconBg.setBackgroundTintList(
                            ColorStateList.valueOf(Color.parseColor("#FFEBEE")));
                }
                break;

            default: // PENDING
                setStatusPill(bsStatus, "PENDING",
                        Color.parseColor("#E65100"),   // deep orange
                        Color.WHITE);
                break;
        }

        // ── Admin remark ──
        if (m.adminRemark != null && !m.adminRemark.isEmpty()) {
            bsLlRemark.setVisibility(View.VISIBLE);
            bsRemark.setText(m.adminRemark);
        }

        dialog.setContentView(sheet);
        dialog.show();
    }

    /**
     * Applies a fully-rounded pill background with the given colour to a TextView.
     */
    private void setStatusPill(TextView tv, String text, int bgColor, int textColor) {
        tv.setText(text);
        tv.setTextColor(textColor);
        GradientDrawable pill = new GradientDrawable();
        pill.setShape(GradientDrawable.RECTANGLE);
        pill.setCornerRadius(100f);
        pill.setColor(bgColor);
        tv.setBackground(pill);
    }

    // ─────────────────────────────────────────────────────────────
    //  Data loading
    // ─────────────────────────────────────────────────────────────
    private void loadData() {
        progressBar.setVisibility(View.VISIBLE);
        llEmpty.setVisibility(View.GONE);
        recycler.setVisibility(View.GONE);

        db.collection("cancel_requests")
                .get()
                .addOnSuccessListener(snap -> {
                    allList.clear();

                    // Filter out docs with no student_id (bad/incomplete Firestore data)
                    List<DocumentSnapshot> validDocs = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        String sid = doc.getString("student_id");
                        if (sid != null && !sid.trim().isEmpty()) {
                            validDocs.add(doc);
                        }
                    }

                    if (validDocs.isEmpty()) {
                        progressBar.setVisibility(View.GONE);
                        llEmpty.setVisibility(View.VISIBLE);
                        return;
                    }

                    AtomicInteger pending = new AtomicInteger(validDocs.size());

                    for (DocumentSnapshot doc : validDocs) {
                        CancellationHistoryModel m = new CancellationHistoryModel();
                        m.docId        = doc.getId();
                        m.studentId    = doc.getString("student_id");
                        m.assignmentId = doc.getString("assignment_id");
                        m.routeId      = doc.getString("route_id");
                        m.status       = doc.getString("status");
                        m.adminRemark  = doc.getString("admin_remark");

                        Timestamp ts = doc.getTimestamp("requested_at");
                        if (ts != null) m.requestedAt = ts.toDate();

                        Timestamp rv = doc.getTimestamp("reviewed_at");
                        if (rv != null) m.reviewedAt = rv.toDate();

                        allList.add(m);

                        loadStudentAndRoute(m, () -> {
                            if (pending.decrementAndGet() == 0) {
                                runOnUiThread(() -> {
                                    progressBar.setVisibility(View.GONE);
                                    applyFilters();
                                });
                            }
                        });
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    llEmpty.setVisibility(View.VISIBLE);
                    tvEmpty.setText("Failed to load. Check connection.");
                });
    }

    private void loadStudentAndRoute(CancellationHistoryModel m, Runnable onDone) {
        db.collection("users").document(m.studentId.trim()).get()
                .addOnSuccessListener(doc -> {
                    if (doc != null && doc.exists()) {
                        m.studentName = doc.getString("username");
                        if (m.studentName == null || m.studentName.isEmpty())
                            m.studentName = doc.getString("name");
                        m.studentEmail = doc.getString("email");
                    }
                    loadRoute(m, onDone);
                })
                .addOnFailureListener(e -> loadRoute(m, onDone));
    }

    private void loadRoute(CancellationHistoryModel m, Runnable onDone) {
        if (m.routeId != null && !m.routeId.trim().isEmpty()) {
            db.collection("routes").document(m.routeId.trim()).get()
                    .addOnSuccessListener(doc -> {
                        if (doc != null && doc.exists()) {
                            m.busNumber = doc.getString("bus_number");
                            m.routeName = doc.getString("route_name");
                            if (m.busNumber == null) m.busNumber = doc.getString("busNumber");
                            if (m.routeName == null) m.routeName = doc.getString("routeName");
                        }
                        onDone.run();
                    })
                    .addOnFailureListener(e -> onDone.run());
        } else if (m.assignmentId != null && !m.assignmentId.trim().isEmpty()) {
            db.collection("bus_requests").document(m.assignmentId.trim()).get()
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

    // ─────────────────────────────────────────────────────────────
    //  Filtering
    // ─────────────────────────────────────────────────────────────
    private void applyFilters() {
        filteredList.clear();

        for (CancellationHistoryModel m : allList) {
            if (!currentSearch.isEmpty()) {
                boolean match = contains(m.studentName,  currentSearch)
                        || contains(m.studentEmail, currentSearch)
                        || contains(m.busNumber,    currentSearch)
                        || contains(m.routeName,    currentSearch)
                        || contains(m.studentId,    currentSearch);
                if (!match) continue;
            }
            filteredList.add(m);
        }

        adapter.notifyDataSetChanged();

        boolean empty = filteredList.isEmpty();
        llEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);

        if (empty && !currentSearch.isEmpty())
            tvEmpty.setText("No results for \"" + currentSearch + "\"");
        else if (empty)
            tvEmpty.setText("No cancellation records found");
    }

    private boolean contains(String field, String query) {
        return field != null && field.toLowerCase().contains(query);
    }
}