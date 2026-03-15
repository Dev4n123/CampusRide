package com.example.campusride;

import android.content.Intent;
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
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class DriverRouteActivity extends AppCompatActivity {

    // ── Header info ───────────────────────────────────────────────────
    TextView tvRouteTitle, tvBusNumber, tvRouteName;
    TextView tvStartPoint, tvEndPoint, tvSector;
    TextView tvDriverName, tvDriverContact;
    TextView tvTotalStops, tvTotalStudents, tvTotalSeats, tvBusFee;

    // ── Stops list ────────────────────────────────────────────────────
    RecyclerView recyclerStops;
    ProgressBar progressStops;
    TextView tvEmptyStops;
    StopAdapter stopAdapter;
    List<StopModel> stopList = new ArrayList<>();

    // ── Data ──────────────────────────────────────────────────────────
    FirebaseFirestore db;
    String routeDocId;
    String busNumber;
    String routeName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driver_route);

        routeDocId = getIntent().getStringExtra("ROUTE_DOC_ID");
        busNumber = getIntent().getStringExtra("BUS_NUMBER");
        routeName = getIntent().getStringExtra("ROUTE_NAME");

        if (routeDocId == null || routeDocId.isEmpty()) {
            Toast.makeText(this, "Route not found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        bindViews();
        loadRouteDetails();
    }

    private void bindViews() {
        tvRouteTitle = findViewById(R.id.tvRouteTitle);
        tvBusNumber = findViewById(R.id.tvBusNumber);
        tvRouteName = findViewById(R.id.tvRouteName);
        tvStartPoint = findViewById(R.id.tvStartPoint);
        tvEndPoint = findViewById(R.id.tvEndPoint);
        tvSector = findViewById(R.id.tvSector);
        tvDriverName = findViewById(R.id.tvDriverName);
        tvDriverContact = findViewById(R.id.tvDriverContact);
        tvTotalStops = findViewById(R.id.tvTotalStops);
        tvTotalStudents = findViewById(R.id.tvTotalStudents);
        tvTotalSeats = findViewById(R.id.tvTotalSeats);
        tvBusFee = findViewById(R.id.tvBusFee);

        recyclerStops = findViewById(R.id.recyclerStops);
        progressStops = findViewById(R.id.progressStops);
        tvEmptyStops = findViewById(R.id.tvEmptyStops);

        recyclerStops.setLayoutManager(new LinearLayoutManager(this));
        stopAdapter = new StopAdapter(stopList, stop -> {
            Intent intent = new Intent(this, DriverStudentsActivity.class);
            intent.putExtra("BUS_NUMBER", busNumber);
            intent.putExtra("ROUTE_DOC_ID", routeDocId);
            intent.putExtra("PRE_FILTER_STOP", stop.stopName);
            startActivity(intent);
        });
        recyclerStops.setAdapter(stopAdapter);

        View btnBack = findViewById(R.id.btnBack);
        if (btnBack != null)
            btnBack.setOnClickListener(v -> finish());
    }

    private void loadRouteDetails() {
        db.collection("routes").document(routeDocId).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        Toast.makeText(this, "Route not found.", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    String rName = doc.getString("route_name");
                    String start = doc.getString("start_point");
                    String end = doc.getString("end_point");
                    String sector = doc.getString("sector");
                    String incharge = doc.getString("driver_name");
                    if (incharge == null)
                        incharge = doc.getString("incharge_name");
                    String contact = doc.getString("driver_contact");
                    if (contact == null)
                        contact = doc.getString("incharge_contact");

                    Object busNumObj = doc.get("bus_number");
                    String busNum = busNumObj instanceof Number
                            ? String.valueOf(((Number) busNumObj).intValue())
                            : String.valueOf(busNumObj);

                    if (tvRouteTitle != null)
                        tvRouteTitle.setText(rName != null ? rName : "Route");
                    if (tvBusNumber != null)
                        tvBusNumber.setText("Bus " + busNum);
                    if (tvRouteName != null)
                        tvRouteName.setText(rName != null ? rName : "--");
                    if (tvStartPoint != null)
                        tvStartPoint.setText(start != null ? start : "--");
                    if (tvEndPoint != null)
                        tvEndPoint.setText(end != null ? end : "--");
                    if (tvSector != null)
                        tvSector.setText(sector != null ? sector : "--");
                    if (tvDriverName != null)
                        tvDriverName.setText(incharge != null ? incharge : "--");
                    if (tvDriverContact != null)
                        tvDriverContact.setText(contact != null ? contact : "--");

                    Object feeObj = doc.get("bus_fee");
                    String feeStr = feeObj != null ? String.valueOf(feeObj) : "--";
                    if (tvBusFee != null)
                        tvBusFee.setText("₹ " + feeStr);

                    Object seatsObj = doc.get("total_seats");
                    String seatsStr = seatsObj != null ? String.valueOf(seatsObj) : "--";
                    if (tvTotalSeats != null)
                        tvTotalSeats.setText(seatsStr);

                    countStudents(busNum);
                    loadStops();
                })
                .addOnFailureListener(
                        e -> Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void countStudents(String busNum) {
        db.collection("bus_assignments")
                .whereEqualTo("bus_number", busNum)
                .whereEqualTo("status", "ACTIVE")
                .get()
                .addOnSuccessListener(snap -> {
                    if (tvTotalStudents != null)
                        tvTotalStudents.setText(String.valueOf(snap.size()));
                });
    }

    private void loadStops() {
        progressStops.setVisibility(View.VISIBLE);

        db.collection("routes").document(routeDocId)
                .collection("stops")
                .get()
                .addOnSuccessListener(snap -> {
                    progressStops.setVisibility(View.GONE);
                    stopList.clear();

                    List<DocumentSnapshot> sortedDocs = new ArrayList<>(snap.getDocuments());
                    sortedDocs.sort((a, b) -> {
                        long o1 = a.contains("stop_order") ? a.getLong("stop_order") : 999;
                        long o2 = b.contains("stop_order") ? b.getLong("stop_order") : 999;
                        return Long.compare(o1, o2);
                    });

                    for (DocumentSnapshot doc : sortedDocs) {
                        stopList.add(buildStopModel(doc));
                    }

                    if (tvTotalStops != null)
                        tvTotalStops.setText(String.valueOf(stopList.size()));

                    stopAdapter.notifyDataSetChanged();
                    tvEmptyStops.setVisibility(stopList.isEmpty() ? View.VISIBLE : View.GONE);
                    enrichStopsWithStudentCounts();
                })
                .addOnFailureListener(e -> {
                    progressStops.setVisibility(View.GONE);
                    tvEmptyStops.setVisibility(View.VISIBLE);
                });
    }

    private StopModel buildStopModel(DocumentSnapshot doc) {
        StopModel s = new StopModel();
        s.stopName = doc.getString("stop_name");
        s.morningTime = doc.getString("morning_time");
        s.eveningTime = doc.getString("evening_time");
        s.landmark = doc.getString("landmark");

        Object feeObj = doc.get("semester_fee");
        if (feeObj == null)
            feeObj = doc.get("fee");
        if (feeObj == null)
            feeObj = doc.get("stop_fee");
        s.fee = feeObj != null ? String.valueOf(feeObj) : "--";

        Object seatsObj = doc.get("available_seats");
        if (seatsObj == null)
            seatsObj = doc.get("seats");
        s.seats = seatsObj != null ? String.valueOf(seatsObj) : "--";

        Object orderObj = doc.get("stop_order");
        if (orderObj instanceof Number)
            s.order = ((Number) orderObj).intValue();
        return s;
    }

    private void enrichStopsWithStudentCounts() {
        if (busNumber == null)
            return;

        db.collection("bus_assignments")
                .whereEqualTo("bus_number", busNumber)
                .whereEqualTo("status", "ACTIVE")
                .get()
                .addOnSuccessListener(snap -> {
                    java.util.Map<String, Integer> stopCount = new java.util.HashMap<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        String stop = doc.getString("selected_stop");
                        if (stop != null) {
                            stopCount.put(stop, stopCount.getOrDefault(stop, 0) + 1);
                        }
                    }

                    for (StopModel s : stopList) {
                        if (s.stopName != null) {
                            s.studentCount = stopCount.getOrDefault(s.stopName, 0);
                        }
                    }
                    stopAdapter.notifyDataSetChanged();
                });
    }

    static class StopModel {
        String stopName, morningTime, eveningTime, landmark, fee, seats;
        int order = 0, studentCount = 0;
    }

    static class StopAdapter extends RecyclerView.Adapter<StopAdapter.VH> {
        List<StopModel> list;
        OnStopClickListener listener;

        StopAdapter(List<StopModel> list, OnStopClickListener listener) {
            this.list = list;
            this.listener = listener;
        }

        interface OnStopClickListener {
            void onStopClick(StopModel stop);
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_route_stop, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            StopModel s = list.get(pos);

            h.tvStopName.setText(s.stopName != null ? s.stopName : "--");
            h.tvMorningTime.setText(s.morningTime != null ? s.morningTime : "--");
            h.tvEveningTime.setText(s.eveningTime != null ? s.eveningTime : "--");
            h.tvStudentIndicator.setText(s.studentCount + " Students");
            h.tvStopFee.setText("₹ " + (s.fee != null ? s.fee : "--"));
            h.tvStopSeats.setText(s.seats != null ? s.seats : "--");

            if (s.landmark != null && !s.landmark.isEmpty()) {
                h.tvLandmark.setVisibility(View.VISIBLE);
                h.tvLandmark.setText(s.landmark);
            } else {
                h.tvLandmark.setVisibility(View.GONE);
            }

            h.viewTimelineLine.setVisibility(pos == list.size() - 1 ? View.INVISIBLE : View.VISIBLE);

            if (pos == 0 || pos == list.size() - 1) {
                h.viewDot.setBackgroundResource(R.drawable.bg_stop_dot_active);
            } else {
                h.viewDot.setBackgroundResource(R.drawable.bg_stop_dot);
            }

            h.itemView.setOnClickListener(v -> {
                if (listener != null)
                    listener.onStopClick(s);
            });
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvStopName, tvMorningTime, tvEveningTime, tvStudentIndicator, tvLandmark, tvStopFee, tvStopSeats;
            View viewDot, viewTimelineLine;

            VH(@NonNull View v) {
                super(v);
                tvStopName = v.findViewById(R.id.tvStopName);
                tvMorningTime = v.findViewById(R.id.tvMorningTime);
                tvEveningTime = v.findViewById(R.id.tvEveningTime);
                tvStudentIndicator = v.findViewById(R.id.tvStudentIndicator);
                tvLandmark = v.findViewById(R.id.tvLandmark);
                tvStopFee = v.findViewById(R.id.tvStopFee);
                tvStopSeats = v.findViewById(R.id.tvStopSeats);
                viewDot = v.findViewById(R.id.viewDot);
                viewTimelineLine = v.findViewById(R.id.viewTimelineLine);
            }
        }
    }
}