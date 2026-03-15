package com.example.campusride;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminChangeRequestsActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    View progressBar, emptyState;
    FirebaseFirestore db;

    List<ChangeRequestModel> list = new ArrayList<>();
    ChangeRequestAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_change_requests);

        db = FirebaseFirestore.getInstance();

        recyclerView = findViewById(R.id.recyclerChangeRequests);
        progressBar = findViewById(R.id.progressBar);
        emptyState = findViewById(R.id.emptyState);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ChangeRequestAdapter(list, this::showDetailSheet);
        recyclerView.setAdapter(adapter);

        loadRequests();
    }

    private void loadRequests() {
        if (progressBar != null)
            progressBar.setVisibility(View.VISIBLE);

        db.collection("change_requests")
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (progressBar != null)
                        progressBar.setVisibility(View.GONE);
                    list.clear();

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        ChangeRequestModel m = new ChangeRequestModel();
                        m.id = doc.getId();
                        m.studentId = doc.getString("student_id");
                        m.currentRoute = doc.getString("current_route");
                        m.currentRouteName = doc.getString("current_route_name");
                        m.requestedRoute = doc.getString("requested_route");
                        m.requestedRouteName = doc.getString("requested_route_name");
                        m.requestedBusNumber = doc.getString("requested_bus_number");
                        m.requestedStop = doc.getString("requested_stop");
                        m.reason = doc.getString("reason");
                        m.status = doc.getString("status");
                        Object ts = doc.get("submitted_timestamp");
                        if (ts instanceof Timestamp)
                            m.submittedAt = ((Timestamp) ts).toDate().getTime();
                        list.add(m);
                    }

                    // Load and enrich details
                    enrichRequestData();

                    if (emptyState != null)
                        emptyState.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    if (progressBar != null)
                        progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void enrichRequestData() {
        for (ChangeRequestModel m : list) {
            if (m.studentId == null)
                continue;

            // 1. Load Student Info (Name, Reg No)
            db.collection("users").document(m.studentId).get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            m.studentName = doc.getString("username");
                            m.studentRegNo = doc.getString("register_no");
                        }
                        adapter.notifyDataSetChanged();
                    });

            // 2. Load CURRENT Assignment & Driver (Broaden status check)
            db.collection("bus_assignments")
                    .whereEqualTo("student_id", m.studentId)
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snap -> {
                        if (!snap.isEmpty()) {
                            DocumentSnapshot doc = snap.getDocuments().get(0);
                            m.currentBusNumber = doc.getString("bus_number");
                            m.currentStop = doc.getString("selected_stop");
                            if (m.currentRouteName == null || m.currentRouteName.isEmpty()
                                    || m.currentRouteName.equals("--"))
                                m.currentRouteName = doc.getString("route_name");

                            // If bus number is still missing but we have a route ID, fetch from routes
                            if ((m.currentBusNumber == null || m.currentBusNumber.isEmpty())
                                    && m.currentRoute != null) {
                                fetchRouteDetails(m);
                            } else if (m.currentBusNumber != null) {
                                // Now get the current driver from the bus_number
                                fetchDriverByBusNumber(m);
                            }
                        } else {
                            // Fallback: Use the route ID saved in the request document to at least get
                            // bus/route/driver
                            if (m.currentRoute != null && !m.currentRoute.isEmpty()) {
                                fetchRouteDetails(m);
                            }
                        }
                        adapter.notifyDataSetChanged();
                    });

            // 3. Load REQUESTED Route Driver
            if (m.requestedRoute != null) {
                db.collection("routes").document(m.requestedRoute).get()
                        .addOnSuccessListener(doc -> {
                            if (doc.exists()) {
                                String dName = doc.getString("driver_name");
                                if (dName == null)
                                    dName = doc.getString("incharge_name");
                                m.requestedDriver = dName;
                            }
                            adapter.notifyDataSetChanged();
                        });
            } else if (m.requestedBusNumber != null) {
                // fallback if route_id is missing but bus_number is present
                db.collection("routes").whereEqualTo("bus_number", m.requestedBusNumber)
                        .limit(1).get()
                        .addOnSuccessListener(snap -> {
                            if (!snap.isEmpty()) {
                                DocumentSnapshot doc = snap.getDocuments().get(0);
                                String dName = doc.getString("driver_name");
                                if (dName == null)
                                    dName = doc.getString("incharge_name");
                                m.requestedDriver = dName;
                            }
                            adapter.notifyDataSetChanged();
                        });
            }
        }
    }

    private void fetchRouteDetails(ChangeRequestModel m) {
        db.collection("routes").document(m.currentRoute).get()
                .addOnSuccessListener(rDoc -> {
                    if (rDoc.exists()) {
                        if (m.currentBusNumber == null || m.currentBusNumber.isEmpty())
                            m.currentBusNumber = rDoc.getString("bus_number");

                        if (m.currentRouteName == null || m.currentRouteName.isEmpty()
                                || m.currentRouteName.equals("--"))
                            m.currentRouteName = rDoc.getString("route_name");

                        String dName = rDoc.getString("driver_name");
                        if (dName == null)
                            dName = rDoc.getString("incharge_name");
                        m.currentDriver = dName;

                        adapter.notifyDataSetChanged();
                    }
                });
    }

    private void fetchDriverByBusNumber(ChangeRequestModel m) {
        db.collection("routes")
                .whereEqualTo("bus_number", m.currentBusNumber)
                .limit(1).get()
                .addOnSuccessListener(rSnap -> {
                    if (!rSnap.isEmpty()) {
                        DocumentSnapshot rDoc = rSnap.getDocuments().get(0);
                        String dName = rDoc.getString("driver_name");
                        if (dName == null)
                            dName = rDoc.getString("incharge_name");
                        m.currentDriver = dName;
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // BOTTOM SHEET — show details + approve/reject buttons
    // ══════════════════════════════════════════════════════════════════
    private void showDetailSheet(ChangeRequestModel m) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this)
                .inflate(R.layout.bottom_sheet_change_request, null);
        dialog.setContentView(view);

        // Bind data
        setText(view, R.id.tvStudentName, m.studentName != null ? m.studentName : "Loading...");
        setText(view, R.id.tvStudentRegNo, m.studentRegNo != null ? m.studentRegNo : "--");

        // Current assignment
        setText(view, R.id.tvCurrentBus, m.currentBusNumber != null ? "Bus " + m.currentBusNumber : "--");
        setText(view, R.id.tvCurrentRoute, m.currentRouteName != null ? m.currentRouteName : "--");
        setText(view, R.id.tvCurrentStop, m.currentStop != null ? m.currentStop : "--");
        setText(view, R.id.tvCurrentDriver, m.currentDriver != null ? m.currentDriver : "--");

        // Requested change
        setText(view, R.id.tvRequestedRoute, m.requestedRouteName != null
                ? "Bus " + m.requestedBusNumber + " - " + m.requestedRouteName
                : "--");
        setText(view, R.id.tvRequestedStop, m.requestedStop != null ? m.requestedStop : "--");
        setText(view, R.id.tvRequestedDriver, m.requestedDriver != null ? m.requestedDriver : "--");

        setText(view, R.id.tvReason, m.reason != null ? m.reason : "--");
        if (m.submittedAt > 0)
            setText(view, R.id.tvSubmittedAt,
                    new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                            .format(new Date(m.submittedAt)));

        // Approve button
        LinearLayout btnApprove = view.findViewById(R.id.btnApprove);
        LinearLayout btnReject = view.findViewById(R.id.btnReject);
        LinearLayout btnClose = view.findViewById(R.id.btnClose);

        if (btnClose != null)
            btnClose.setOnClickListener(v -> dialog.dismiss());

        if (btnApprove != null) {
            btnApprove.setOnClickListener(v -> {
                dialog.dismiss();
                approveChangeRequest(m);
            });
        }

        if (btnReject != null) {
            btnReject.setOnClickListener(v -> {
                dialog.dismiss();
                rejectChangeRequest(m);
            });
        }

        dialog.show();
    }

    // ══════════════════════════════════════════════════════════════════
    // APPROVE — update bus_requests + bus_assignments to new route
    // ══════════════════════════════════════════════════════════════════
    private void approveChangeRequest(ChangeRequestModel m) {
        db = FirebaseFirestore.getInstance();

        // Step 1: mark change_request as APPROVED
        Map<String, Object> crUpdate = new HashMap<>();
        crUpdate.put("status", "APPROVED");
        crUpdate.put("reviewed_at", Timestamp.now());
        crUpdate.put("reviewed_by", "Admin");

        db.collection("change_requests").document(m.id)
                .update(crUpdate)
                .addOnSuccessListener(u1 -> updateBusAssignment(m))
                .addOnFailureListener(e -> Toast.makeText(this, "Failed: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
    }

    private void updateBusAssignment(ChangeRequestModel m) {
        // ✅ Step 1: fetch route details for incharge/contact/fee
        db.collection("routes").document(m.requestedRoute).get()
                .addOnSuccessListener(routeDoc -> {
                    String inchargeName = routeDoc.getString("incharge_name");
                    String inchargeContact = routeDoc.getString("incharge_contact");
                    if (inchargeName == null)
                        inchargeName = routeDoc.getString("driver_name");
                    if (inchargeContact == null)
                        inchargeContact = routeDoc.getString("driver_contact");
                    Object feeObj = routeDoc.get("fee_per_six_months");
                    if (feeObj == null)
                        feeObj = routeDoc.get("fee");

                    final String finalIncharge = inchargeName;
                    final String finalContact = inchargeContact;
                    final Object finalFee = feeObj;

                    // ✅ Step 2: fetch stop timings
                    db.collection("routes").document(m.requestedRoute)
                            .collection("stops")
                            .whereEqualTo("stop_name", m.requestedStop)
                            .limit(1).get()
                            .addOnSuccessListener(stopSnap -> {
                                String morning = null, evening = null;
                                if (!stopSnap.isEmpty()) {
                                    DocumentSnapshot stopDoc = stopSnap.getDocuments().get(0);
                                    morning = stopDoc.getString("morning_time");
                                    evening = stopDoc.getString("evening_time");
                                }
                                final String finalMorning = morning;
                                final String finalEvening = evening;

                                // ✅ Step 3: build full update map
                                Map<String, Object> update = new HashMap<>();
                                update.put("route_id", m.requestedRoute);
                                update.put("route_name", m.requestedRouteName);
                                update.put("bus_number", m.requestedBusNumber);
                                update.put("selected_stop", m.requestedStop);
                                update.put("status", "ACTIVE");
                                update.put("changed_at", Timestamp.now());
                                if (finalIncharge != null)
                                    update.put("incharge_name", finalIncharge);
                                if (finalContact != null)
                                    update.put("incharge_contact", finalContact);
                                if (finalMorning != null)
                                    update.put("morning_pickup", finalMorning);
                                if (finalEvening != null)
                                    update.put("evening_drop", finalEvening);
                                if (finalFee != null)
                                    update.put("fee", finalFee);

                                // ✅ Step 4: write to bus_assignments
                                db.collection("bus_assignments")
                                        .whereEqualTo("student_id", m.studentId)
                                        .get()
                                        .addOnSuccessListener(snap -> {
                                            if (!snap.isEmpty()) {
                                                String assignDocId = snap.getDocuments().get(0).getId();
                                                db.collection("bus_assignments")
                                                        .document(assignDocId)
                                                        .update(update)
                                                        .addOnSuccessListener(u -> onApproveSuccess(m))
                                                        .addOnFailureListener(e -> Toast.makeText(this,
                                                                "Assignment update failed: " + e.getMessage(),
                                                                Toast.LENGTH_LONG).show());
                                            } else {
                                                update.put("student_id", m.studentId);
                                                update.put("assigned_at", Timestamp.now());
                                                db.collection("bus_assignments")
                                                        .add(update)
                                                        .addOnSuccessListener(u -> onApproveSuccess(m))
                                                        .addOnFailureListener(e -> Toast.makeText(this,
                                                                "Failed to create assignment: " + e.getMessage(),
                                                                Toast.LENGTH_LONG).show());
                                            }
                                        })
                                        .addOnFailureListener(e -> Toast
                                                .makeText(this, "Failed to find assignment: " + e.getMessage(),
                                                        Toast.LENGTH_LONG)
                                                .show());
                            })
                            .addOnFailureListener(e -> Toast.makeText(this,
                                    "Failed to load stop: " + e.getMessage(), Toast.LENGTH_LONG).show());
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Failed to load route: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void onApproveSuccess(ChangeRequestModel m) {
        // Notify student
        NotificationHelper.createNotification(
                m.studentId,
                "✅ Bus Change Approved",
                "Your bus change request has been approved! You've been moved to "
                        + m.requestedRouteName + ", Stop: " + m.requestedStop,
                "BUS_CHANGE_APPROVED");

        Toast.makeText(this, "Bus change approved successfully!", Toast.LENGTH_LONG).show();
        loadRequests(); // refresh list
    }

    // ══════════════════════════════════════════════════════════════════
    // REJECT
    // ══════════════════════════════════════════════════════════════════
    private void rejectChangeRequest(ChangeRequestModel m) {
        Map<String, Object> update = new HashMap<>();
        update.put("status", "REJECTED");
        update.put("reviewed_at", Timestamp.now());
        update.put("reviewed_by", "Admin");

        db.collection("change_requests").document(m.id)
                .update(update)
                .addOnSuccessListener(u -> {
                    NotificationHelper.createNotification(
                            m.studentId,
                            "❌ Bus Change Rejected",
                            "Your bus change request has been rejected. Contact admin for details.",
                            "BUS_CHANGE_REJECTED");
                    Toast.makeText(this, "Request rejected.", Toast.LENGTH_SHORT).show();
                    loadRequests();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void setText(View root, int id, String text) {
        TextView tv = root.findViewById(id);
        if (tv != null)
            tv.setText(text);
    }

    // ══════════════════════════════════════════════════════════════════
    // MODEL
    // ══════════════════════════════════════════════════════════════════
    public static class ChangeRequestModel {
        public String id, studentId, studentName, studentRegNo;
        public String currentRoute, currentRouteName, currentBusNumber, currentStop, currentDriver;
        public String requestedRoute, requestedRouteName, requestedBusNumber, requestedStop, requestedDriver;
        public String reason, status;
        public long submittedAt;
    }

    // ══════════════════════════════════════════════════════════════════
    // ADAPTER
    // ══════════════════════════════════════════════════════════════════
    public static class ChangeRequestAdapter
            extends RecyclerView.Adapter<ChangeRequestAdapter.VH> {

        interface OnClick {
            void onClick(ChangeRequestModel m);
        }

        List<ChangeRequestModel> list;
        OnClick cb;
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

        ChangeRequestAdapter(List<ChangeRequestModel> list, OnClick cb) {
            this.list = list;
            this.cb = cb;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int vt) {
            return new VH(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_change_request, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            ChangeRequestModel m = list.get(pos);
            h.tvName.setText(m.studentName != null ? m.studentName : "Loading...");
            h.tvRegNo.setText(m.studentRegNo != null ? m.studentRegNo : "--");
            h.tvFrom.setText(m.currentRouteName != null ? m.currentRouteName : "--");
            h.tvTo.setText(m.requestedRouteName != null
                    ? "Bus " + m.requestedBusNumber + " - " + m.requestedRouteName
                    : "--");
            h.tvStop.setText(m.requestedStop != null ? m.requestedStop : "--");
            if (m.submittedAt > 0)
                h.tvDate.setText(sdf.format(new Date(m.submittedAt)));
            h.itemView.setOnClickListener(v -> cb.onClick(m));
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvRegNo, tvFrom, tvTo, tvStop, tvDate;

            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvStudentName);
                tvRegNo = v.findViewById(R.id.tvRegNo);
                tvFrom = v.findViewById(R.id.tvFromRoute);
                tvTo = v.findViewById(R.id.tvToRoute);
                tvStop = v.findViewById(R.id.tvRequestedStop);
                tvDate = v.findViewById(R.id.tvDate);
            }
        }
    }
}