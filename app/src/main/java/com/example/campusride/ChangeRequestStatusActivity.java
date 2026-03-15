package com.example.campusride;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ChangeRequestStatusActivity extends BaseStudentActivity {

    RecyclerView recyclerRequests;
    ProgressBar progressBar;
    TextView tvEmpty;

    FirebaseFirestore db;
    ChangeRequestStatusAdapter adapter;
    List<StudentChangeRequestModel> requestList = new ArrayList<>();

    SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_change_request_status);
        setToolbarTitle("Change Request Status");
        highlightMenu(navChangeRequest);

        if (userId == null) {
            Toast.makeText(this, "Session expired", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();

        recyclerRequests = findViewById(R.id.recyclerRequests);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);

        recyclerRequests.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ChangeRequestStatusAdapter(requestList, this::onCancelRequest);
        recyclerRequests.setAdapter(adapter);

        loadRequests();
    }

    // ✅ Called by ChangeRequestAdapter after cancel
    public void refreshRequests() {
        loadRequests();
    }

    // ══════════════════════════════════════════════════════════════════
    // LOAD REQUESTS
    // ══════════════════════════════════════════════════════════════════

    private void loadRequests() {
        progressBar.setVisibility(View.VISIBLE);
        requestList.clear();
        adapter.notifyDataSetChanged();

        db.collection("change_requests")
                .whereEqualTo("student_id", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    progressBar.setVisibility(View.GONE);

                    if (snapshot.isEmpty()) {
                        tvEmpty.setVisibility(View.VISIBLE);
                        adapter.notifyDataSetChanged();
                        return;
                    }

                    tvEmpty.setVisibility(View.GONE);

                    // ✅ Sort by submitted_timestamp descending in Java
                    // No Firestore composite index needed
                    List<DocumentSnapshot> docs = new ArrayList<>(snapshot.getDocuments());
                    docs.sort((a, b) -> {
                        com.google.firebase.Timestamp tsA = a.getTimestamp("submitted_timestamp");
                        com.google.firebase.Timestamp tsB = b.getTimestamp("submitted_timestamp");
                        if (tsA == null && tsB == null)
                            return 0;
                        if (tsA == null)
                            return 1;
                        if (tsB == null)
                            return -1;
                        return tsB.compareTo(tsA);
                    });

                    int total = docs.size();
                    final int[] done = { 0 };

                    for (DocumentSnapshot doc : docs) {
                        StudentChangeRequestModel m = buildModel(doc);
                        requestList.add(m);
                        enrichWithData(m, total, done);
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // BUILD MODEL FROM FIRESTORE DOC
    // ══════════════════════════════════════════════════════════════════

    private StudentChangeRequestModel buildModel(DocumentSnapshot doc) {
        StudentChangeRequestModel m = new StudentChangeRequestModel();
        m.docId = doc.getId();
        m.currentRouteId = doc.getString("current_route");
        m.requestedRouteId = doc.getString("requested_route");
        m.requestedStop = doc.getString("requested_stop");
        m.reason = doc.getString("reason");
        m.status = doc.getString("status");
        m.adminRemark = doc.getString("admin_remark");

        Timestamp ts = doc.getTimestamp("submitted_timestamp");
        if (ts != null)
            m.submittedDate = sdf.format(ts.toDate());

        return m;
    }

    // ══════════════════════════════════════════════════════════════════
    // ENRICH — load route names, driver, stop timings dynamically
    // ══════════════════════════════════════════════════════════════════

    private void enrichWithData(StudentChangeRequestModel m,
            int total, int[] done) {
        final int[] subDone = { 0 };
        final int subTotal = 2;

        Runnable checkDone = () -> {
            subDone[0]++;
            if (subDone[0] == subTotal) {
                done[0]++;
                if (done[0] == total) {
                    runOnUiThread(() -> adapter.notifyDataSetChanged());
                }
            }
        };

        // ✅ Load current route details
        if (m.currentRouteId != null && !m.currentRouteId.isEmpty()) {
            db.collection("routes").document(m.currentRouteId).get()
                    .addOnSuccessListener(route -> {
                        if (route.exists()) {
                            m.currentBusNumber = getStringField(route, "bus_number");
                            m.currentRouteName = route.getString("route_name");
                            // driver_name is the primary field; fall back to legacy incharge_name
                            m.currentDriver = route.getString("driver_name");
                            if (m.currentDriver == null)
                                m.currentDriver = route.getString("incharge_name");
                            m.currentContact = route.getString("driver_contact");
                            if (m.currentContact == null)
                                m.currentContact = route.getString("incharge_contact");
                        }
                        checkDone.run();
                    })
                    .addOnFailureListener(e -> checkDone.run());
        } else {
            checkDone.run();
        }

        // ✅ Load requested route details + stop timing
        if (m.requestedRouteId != null && !m.requestedRouteId.isEmpty()) {
            db.collection("routes").document(m.requestedRouteId).get()
                    .addOnSuccessListener(route -> {
                        if (route.exists()) {
                            m.requestedBusNumber = getStringField(route, "bus_number");
                            m.requestedRouteName = route.getString("route_name");
                            // driver_name is the primary field; fall back to legacy incharge_name
                            m.requestedDriver = route.getString("driver_name");
                            if (m.requestedDriver == null)
                                m.requestedDriver = route.getString("incharge_name");
                            m.requestedContact = route.getString("driver_contact");
                            if (m.requestedContact == null)
                                m.requestedContact = route.getString("incharge_contact");

                            // ✅ Load stop timing dynamically
                            if (m.requestedStop != null && !m.requestedStop.isEmpty()) {
                                db.collection("routes")
                                        .document(m.requestedRouteId)
                                        .collection("stops")
                                        .whereEqualTo("stop_name", m.requestedStop)
                                        .limit(1)
                                        .get()
                                        .addOnSuccessListener(stopSnap -> {
                                            if (!stopSnap.isEmpty()) {
                                                DocumentSnapshot stop = stopSnap.getDocuments().get(0);
                                                m.morningTime = stop.getString("morning_time");
                                                m.eveningTime = stop.getString("evening_time");
                                            }
                                            // ✅ Notify only after stop data loaded
                                            runOnUiThread(() -> adapter.notifyDataSetChanged());
                                        })
                                        .addOnFailureListener(e -> runOnUiThread(() -> adapter.notifyDataSetChanged()));
                            }
                        }
                        checkDone.run();
                    })
                    .addOnFailureListener(e -> checkDone.run());
        } else {
            checkDone.run();
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // HELPERS
    // ══════════════════════════════════════════════════════════════════

    private String getStringField(DocumentSnapshot doc, String field) {
        Object obj = doc.get(field);
        if (obj instanceof Number)
            return String.valueOf(((Number) obj).intValue());
        return obj != null ? String.valueOf(obj) : null;
    }

    // ══════════════════════════════════════════════════════════════════
    // CANCEL REQUEST
    // ══════════════════════════════════════════════════════════════════

    private void onCancelRequest(StudentChangeRequestModel m) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Cancel Change Request")
                .setMessage("Are you sure you want to cancel this bus change request?")
                .setPositiveButton("Yes, Cancel", (d, w) -> db.collection("change_requests").document(m.docId)
                        .update("status", "CANCELLED",
                                "cancelled_at", Timestamp.now())
                        .addOnSuccessListener(v -> {
                            Toast.makeText(this, "Request cancelled",
                                    Toast.LENGTH_SHORT).show();
                            loadRequests();
                        })
                        .addOnFailureListener(e -> Toast.makeText(this,
                                "Failed: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show()))
                .setNegativeButton("No", null)
                .show();
    }

    // ══════════════════════════════════════════════════════════════════
    // ADAPTER
    // ══════════════════════════════════════════════════════════════════

    interface OnCancelListener {
        void onCancel(StudentChangeRequestModel m);
    }

    static class ChangeRequestStatusAdapter
            extends RecyclerView.Adapter<ChangeRequestStatusAdapter.VH> {

        List<StudentChangeRequestModel> list;
        OnCancelListener onCancel;

        ChangeRequestStatusAdapter(List<StudentChangeRequestModel> list,
                OnCancelListener onCancel) {
            this.list = list;
            this.onCancel = onCancel;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_change_request, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            StudentChangeRequestModel m = list.get(pos);

            // Date
            h.tvDate.setText(m.submittedDate != null ? m.submittedDate : "--");

            // ✅ Current bus — dynamic from routes collection
            String currentBus = "Bus "
                    + (m.currentBusNumber != null ? m.currentBusNumber : "--");
            if (m.currentRouteName != null)
                currentBus += " - " + m.currentRouteName;
            h.tvStudentName.setText(currentBus);

            String currentInfo = "";
            if (m.currentDriver != null)
                currentInfo = "Driver: " + m.currentDriver;
            if (m.currentContact != null) {
                if (!currentInfo.isEmpty())
                    currentInfo += " | ";
                currentInfo += m.currentContact;
            }
            h.tvRegNo.setText(currentInfo.isEmpty() ? "--" : currentInfo);

            // ✅ Requested bus — dynamic from routes collection
            String requestedBus = "Bus "
                    + (m.requestedBusNumber != null ? m.requestedBusNumber : "--");
            if (m.requestedRouteName != null)
                requestedBus += " - " + m.requestedRouteName;
            h.tvToRoute.setText(requestedBus);

            String requestedInfo = "";
            if (m.requestedDriver != null)
                requestedInfo = "Driver: " + m.requestedDriver;
            if (m.requestedContact != null) {
                if (!requestedInfo.isEmpty())
                    requestedInfo += " | ";
                requestedInfo += m.requestedContact;
            }
            h.tvFromRoute.setText(
                    requestedInfo.isEmpty() ? "--" : requestedInfo);

            // ✅ Stop — dynamic
            h.tvRequestedStop.setText(
                    m.requestedStop != null ? m.requestedStop : "--");

            // ✅ Timing — dynamic from stops subcollection
            String timing = "";
            if (m.morningTime != null)
                timing = "Morning: " + m.morningTime;
            if (m.eveningTime != null) {
                if (!timing.isEmpty())
                    timing += " | ";
                timing += "Evening: " + m.eveningTime;
            }
            h.tvTiming.setText(timing.isEmpty() ? "Not yet loaded" : timing);

            // Reason
            h.tvReason.setText(m.reason != null ? m.reason : "--");

            // Status badge
            String status = m.status != null ? m.status.toUpperCase() : "PENDING";
            h.tvStatusBadge.setText(
                    status.equals("UNDER_REVIEW") ? "Under Review"
                            : status.charAt(0) + status.substring(1).toLowerCase());

            switch (status) {
                case "APPROVED":
                    h.tvStatusBadge.setBackgroundResource(
                            R.drawable.bg_badge_approved);
                    break;
                case "REJECTED":
                    h.tvStatusBadge.setBackgroundResource(
                            R.drawable.bg_badge_rejected);
                    break;
                case "CANCELLED":
                    h.tvStatusBadge.setBackgroundResource(
                            R.drawable.bg_badge_cancelled);
                    break;
                default:
                    h.tvStatusBadge.setBackgroundResource(
                            R.drawable.bg_badge_pending);
                    break;
            }

            // Admin remarks
            if (m.adminRemark != null && !m.adminRemark.isEmpty()) {
                h.layoutRemarks.setVisibility(View.VISIBLE);
                h.tvRemarks.setText(m.adminRemark);
            } else {
                h.layoutRemarks.setVisibility(View.GONE);
            }

            // Cancel button — only for PENDING
            if ("PENDING".equals(status)) {
                h.btnCancelRequest.setVisibility(View.VISIBLE);
                h.btnCancelRequest.setOnClickListener(v -> {
                    if (onCancel != null)
                        onCancel.onCancel(m);
                });
            } else {
                h.btnCancelRequest.setVisibility(View.GONE);
            }
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvDate, tvStatusBadge, tvStudentName, tvRegNo;
            TextView tvFromRoute, tvToRoute, tvRequestedStop,
                    tvTiming, tvReason, tvRemarks;
            LinearLayout layoutRemarks;
            Button btnCancelRequest;

            VH(@NonNull View v) {
                super(v);
                tvDate = v.findViewById(R.id.tvDate);
                tvStatusBadge = v.findViewById(R.id.tvStatusBadge);
                tvStudentName = v.findViewById(R.id.tvStudentName);
                tvRegNo = v.findViewById(R.id.tvRegNo);
                tvFromRoute = v.findViewById(R.id.tvFromRoute);
                tvToRoute = v.findViewById(R.id.tvToRoute);
                tvRequestedStop = v.findViewById(R.id.tvRequestedStop);
                tvTiming = v.findViewById(R.id.tvTiming);
                tvReason = v.findViewById(R.id.tvReason);
                tvRemarks = v.findViewById(R.id.tvRemarks);
                layoutRemarks = v.findViewById(R.id.layoutRemarks);
                btnCancelRequest = v.findViewById(R.id.btnCancelRequest);
            }
        }
    }
}