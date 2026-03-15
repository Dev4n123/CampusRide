package com.example.campusride;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

public class BusStudentsActivity extends BaseAdminActivity {

    Spinner spinnerBus, spinnerSector;
    EditText etSearch;
    RecyclerView rvBusStudents;
    ProgressBar progressBar;
    LinearLayout llEmpty;
    TextView tvStudentCount, tvEmpty;

    FirebaseFirestore db;
    BusStudentAdapter adapter;

    final List<BusStudentModel> allStudents = new ArrayList<>();
    final List<BusStudentModel> filteredStudents = new ArrayList<>();

    String selectedBus = "All Buses";
    String selectedSector = "All Sectors";
    String searchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_bus_students);
        setToolbarTitle("Bus Students");
        highlightMenu(navBusStudents);

        db = FirebaseFirestore.getInstance();

        spinnerBus = findViewById(R.id.spinnerBus);
        spinnerSector = findViewById(R.id.spinnerSector);
        etSearch = findViewById(R.id.etSearch);
        rvBusStudents = findViewById(R.id.rvBusStudents);
        progressBar = findViewById(R.id.progressBar);
        llEmpty = findViewById(R.id.llEmpty);
        tvStudentCount = findViewById(R.id.tvStudentCount);
        tvEmpty = findViewById(R.id.tvEmpty);

        rvBusStudents.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BusStudentAdapter(this, filteredStudents, this::showStudentDetails);
        rvBusStudents.setAdapter(adapter);

        setupSearch();
        loadFiltersAndStudents();
    }

    private void loadFiltersAndStudents() {
        showLoading(true);

        db.collection("routes").get()
                .addOnSuccessListener(routeSnap -> {
                    Set<String> busSet = new LinkedHashSet<>();
                    Set<String> sectorSet = new LinkedHashSet<>();
                    Map<String, DocumentSnapshot> routeMap = new HashMap<>();

                    for (QueryDocumentSnapshot doc : routeSnap) {
                        routeMap.put(doc.getId(), doc);
                        String bus = doc.getString("bus_number");
                        String sector = doc.getString("sector");
                        if (bus != null && !bus.isEmpty())
                            busSet.add(bus);
                        if (sector != null && !sector.isEmpty())
                            sectorSet.add(sector);
                    }

                    setupBusSpinner(new ArrayList<>(busSet));
                    setupSectorSpinner(new ArrayList<>(sectorSet));
                    loadAllStudents(routeMap);
                })
                .addOnFailureListener(e -> showLoading(false));
    }

    private void loadAllStudents(Map<String, DocumentSnapshot> routeMap) {
        db.collection("bus_assignments").get()
                .addOnSuccessListener(assignSnap -> {
                    allStudents.clear();

                    // ✅ Only ACTIVE assignments with valid student_id
                    List<DocumentSnapshot> valid = new ArrayList<>();
                    for (DocumentSnapshot a : assignSnap.getDocuments()) {
                        String sid = a.getString("student_id");
                        String status = a.getString("status");
                        if (sid != null
                                && !sid.trim().isEmpty()
                                && "ACTIVE".equalsIgnoreCase(status))
                            valid.add(a);
                    }

                    if (valid.isEmpty()) {
                        showLoading(false);
                        applyFilters();
                        return;
                    }

                    AtomicInteger pending = new AtomicInteger(valid.size());

                    for (DocumentSnapshot assign : valid) {
                        String studentId = assign.getString("student_id").trim();
                        String routeId = assign.getString("route_id");

                        DocumentSnapshot routeDoc = routeMap.get(routeId);
                        String busNumber = routeDoc != null
                                ? routeDoc.getString("bus_number")
                                : null;
                        String routeName = routeDoc != null
                                ? routeDoc.getString("route_name")
                                : null;
                        String sector = routeDoc != null
                                ? routeDoc.getString("sector")
                                : null;

                        // status is always ACTIVE here (filtered above)
                        final String finalStatus = "ACTIVE";

                        db.collection("users").document(studentId).get()
                                .addOnSuccessListener(userDoc -> {
                                    if (userDoc.exists()) {
                                        BusStudentModel m = new BusStudentModel();
                                        m.studentId = userDoc.getId();
                                        m.studentName = userDoc.getString("username");
                                        if (m.studentName == null
                                                || m.studentName.isEmpty())
                                            m.studentName = userDoc.getString("name");
                                        m.registerNo = userDoc.getString("register_no");
                                        m.contactNo = userDoc.getString("contact_no");
                                        m.busNumber = busNumber;
                                        m.routeName = routeName;
                                        m.sector = sector;
                                        m.status = finalStatus;

                                        synchronized (allStudents) {
                                            allStudents.add(m);
                                        }
                                    }
                                    if (pending.decrementAndGet() == 0)
                                        runOnUiThread(() -> {
                                            showLoading(false);
                                            applyFilters();
                                        });
                                })
                                .addOnFailureListener(e -> {
                                    if (pending.decrementAndGet() == 0)
                                        runOnUiThread(() -> {
                                            showLoading(false);
                                            applyFilters();
                                        });
                                });
                    }
                })
                .addOnFailureListener(e -> showLoading(false));
    }

    private void setupBusSpinner(List<String> buses) {
        List<String> opts = new ArrayList<>();
        opts.add("All Buses");
        opts.addAll(buses);

        ArrayAdapter<String> a = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, opts);
        a.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        spinnerBus.setAdapter(a);

        spinnerBus.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> p,
                            View v, int pos, long id) {
                        selectedBus = opts.get(pos);
                        applyFilters();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> p) {
                    }
                });
    }

    private void setupSectorSpinner(List<String> sectors) {
        List<String> opts = new ArrayList<>();
        opts.add("All Sectors");
        opts.addAll(sectors);

        ArrayAdapter<String> a = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, opts);
        a.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        spinnerSector.setAdapter(a);

        spinnerSector.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> p,
                            View v, int pos, long id) {
                        selectedSector = opts.get(pos);
                        applyFilters();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> p) {
                    }
                });
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s,
                    int i, int i1, int i2) {
            }

            @Override
            public void afterTextChanged(Editable s) {
            }

            @Override
            public void onTextChanged(CharSequence s,
                    int i, int i1, int i2) {
                searchQuery = s.toString().trim().toLowerCase();
                applyFilters();
            }
        });
    }

    private void applyFilters() {
        filteredStudents.clear();

        for (BusStudentModel m : allStudents) {
            if (!"All Buses".equals(selectedBus)
                    && !selectedBus.equals(m.busNumber))
                continue;
            if (!"All Sectors".equals(selectedSector)
                    && !selectedSector.equals(m.sector))
                continue;
            if (!searchQuery.isEmpty()) {
                boolean match = contains(m.studentName, searchQuery)
                        || contains(m.registerNo, searchQuery)
                        || contains(m.busNumber, searchQuery);
                if (!match)
                    continue;
            }
            filteredStudents.add(m);
        }

        adapter.notifyDataSetChanged();

        boolean empty = filteredStudents.isEmpty();
        rvBusStudents.setVisibility(empty ? View.GONE : View.VISIBLE);
        llEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        tvStudentCount.setText(filteredStudents.size()
                + (filteredStudents.size() == 1 ? " Student" : " Students"));

        if (empty)
            tvEmpty.setText(!searchQuery.isEmpty()
                    ? "No results for \"" + searchQuery + "\""
                    : "No students currently on a bus");
    }

    private void showStudentDetails(BusStudentModel m) {
        android.app.Dialog dialog = new android.app.Dialog(this, R.style.BottomSheetDialogTheme);
        dialog.setContentView(R.layout.dialog_student_details);

        TextView tvAvatar = dialog.findViewById(R.id.tvDialogAvatar);
        TextView tvName = dialog.findViewById(R.id.tvDialogName);
        TextView tvRegNo = dialog.findViewById(R.id.tvDialogRegNo);
        TextView tvPhone = dialog.findViewById(R.id.tvDialogPhone);
        TextView tvBus = dialog.findViewById(R.id.tvDialogBus);
        TextView tvRoute = dialog.findViewById(R.id.tvDialogRoute);
        TextView tvPickup = dialog.findViewById(R.id.tvDialogPickup);
        TextView tvStatus = dialog.findViewById(R.id.tvDialogFeeStatus);

        tvName.setText(m.studentName);
        tvRegNo.setText(m.registerNo);
        tvAvatar.setText(m.studentName != null && !m.studentName.isEmpty() ? String.valueOf(m.studentName.charAt(0)).toUpperCase() : "?");
        tvPhone.setText(m.contactNo != null ? m.contactNo : "N/A");
        tvBus.setText("Bus " + (m.busNumber != null ? m.busNumber : "--"));
        tvRoute.setText(m.routeName != null ? m.routeName : "N/A");
        tvPickup.setText(m.sector != null ? m.sector : "N/A");
        tvStatus.setText(m.status != null ? m.status : "ACTIVE");

        dialog.findViewById(R.id.btnClose).setOnClickListener(v -> dialog.dismiss());
        
        // Mark as Paid button can lead to FeeStatusActivity
        View btnPaid = dialog.findViewById(R.id.btnMarkAsPaid);
        if (btnPaid != null) {
            btnPaid.setOnClickListener(v -> {
                android.content.Intent intent = new android.content.Intent(this, FeeStatusActivity.class);
                intent.putExtra("TARGET_STUDENT_ID", m.studentId);
                startActivity(intent);
                dialog.dismiss();
            });
        }

        dialog.show();
    }

    private boolean contains(String field, String query) {
        return field != null && field.toLowerCase().contains(query);
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            rvBusStudents.setVisibility(View.GONE);
            llEmpty.setVisibility(View.GONE);
        }
    }
}