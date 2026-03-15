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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BusStaffActivity extends BaseAdminActivity {

    Spinner spinnerBus, spinnerSector;
    EditText etSearch;
    RecyclerView rvBusStaff;
    ProgressBar progressBar;
    LinearLayout llEmpty;
    TextView tvStaffCount, tvEmpty;

    FirebaseFirestore db;
    BusStaffAdapter adapter;

    final List<BusStaffModel> allStaff = new ArrayList<>();
    final List<BusStaffModel> filteredStaff = new ArrayList<>();

    // Store ALL buses from routes (busNumber -> routeDocId)
    final LinkedHashMap<String, String> allBusMap = new LinkedHashMap<>();
    // Store stops per bus (busNumber -> List<stopName>)
    final Map<String, List<String>> busStopsMap = new LinkedHashMap<>();

    String selectedBus = "All Buses";
    String selectedSector = "All Sectors";
    String searchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_bus_staff);
        setToolbarTitle("Bus Staff");
        highlightMenu(navBusStaff);

        db = FirebaseFirestore.getInstance();

        spinnerBus = findViewById(R.id.spinnerBus);
        spinnerSector = findViewById(R.id.spinnerSector);
        etSearch = findViewById(R.id.etSearch);
        rvBusStaff = findViewById(R.id.rvBusStaff);
        progressBar = findViewById(R.id.progressBar);
        llEmpty = findViewById(R.id.llEmpty);
        tvStaffCount = findViewById(R.id.tvStaffCount);
        tvEmpty = findViewById(R.id.tvEmpty);

        rvBusStaff.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BusStaffAdapter(this, filteredStaff, this::showStaffDetails);
        rvBusStaff.setAdapter(adapter);

        setupSearch();
        // Step 1: Load buses from routes collection first (so spinner is populated immediately)
        loadBusesFromRoutes();
    }

    /**
     * Step 1: Load all bus numbers from the `routes` collection.
     * This ensures the Bus spinner is always populated from real data.
     */
    private void loadBusesFromRoutes() {
        showLoading(true);
        allBusMap.clear();
        busStopsMap.clear();

        db.collection("routes")
                .whereEqualTo("status", "ACTIVE")
                .get()
                .addOnSuccessListener(snapshot -> {
                    // If no active routes, try all routes
                    if (snapshot.isEmpty()) {
                        db.collection("routes").get()
                                .addOnSuccessListener(allSnapshot -> {
                                    processBusRoutes(allSnapshot.getDocuments());
                                })
                                .addOnFailureListener(e -> loadStaffData());
                    } else {
                        processBusRoutes(snapshot.getDocuments());
                    }
                })
                .addOnFailureListener(e -> loadStaffData());
    }

    private void processBusRoutes(List<DocumentSnapshot> routeDocs) {
        final int[] pending = {routeDocs.size()};
        if (routeDocs.isEmpty()) {
            loadStaffData();
            return;
        }

        for (DocumentSnapshot routeDoc : routeDocs) {
            // Bus number may be stored as string or number
            String busNum = null;
            Object busObj = routeDoc.get("bus_number");
            if (busObj instanceof String) busNum = (String) busObj;
            else if (busObj instanceof Number) busNum = String.valueOf(((Number) busObj).longValue());

            if (busNum != null && !busNum.isEmpty()) {
                allBusMap.put(busNum, routeDoc.getId());
            }

            final String finalBusNum = busNum;

            // Load stops for this route
            db.collection("routes").document(routeDoc.getId())
                    .collection("stops")
                    .get()
                    .addOnSuccessListener(stopsSnap -> {
                        List<String> stops = new ArrayList<>();
                        for (DocumentSnapshot stop : stopsSnap.getDocuments()) {
                            String stopName = stop.getString("stop_name");
                            if (stopName != null) stops.add(stopName);
                        }
                        if (finalBusNum != null) {
                            busStopsMap.put(finalBusNum, stops);
                        }
                        pending[0]--;
                        if (pending[0] <= 0) {
                            loadStaffData();
                        }
                    })
                    .addOnFailureListener(e -> {
                        pending[0]--;
                        if (pending[0] <= 0) loadStaffData();
                    });
        }

        // Setup bus spinner right away from routes (even before staff loads)
        setupBusSpinner(new ArrayList<>(allBusMap.keySet()));
    }

    /**
     * Step 2: Load staff data from users collection.
     */
    private void loadStaffData() {
        db.collection("users")
                .whereEqualTo("role", "Staff")
                .get()
                .addOnSuccessListener(snapshot -> {
                    allStaff.clear();

                    for (QueryDocumentSnapshot doc : snapshot) {
                        BusStaffModel m = new BusStaffModel();
                        m.staffId = doc.getId();

                        String name = doc.getString("username");
                        if (name == null) name = doc.getString("name");
                        m.staffName = name;

                        String dept = doc.getString("department");
                        if (dept == null) dept = doc.getString("staff_department");
                        m.department = dept;

                        // Normalize bus number (could be string or number in DB)
                        Object busObj = doc.get("bus_number");
                        String bus = null;
                        if (busObj instanceof String) bus = (String) busObj;
                        else if (busObj instanceof Number) bus = String.valueOf(((Number) busObj).longValue());

                        // Only show staff that have a bus assigned
                        if (bus == null || bus.isEmpty() || bus.equalsIgnoreCase("none") || bus.equals("0")) {
                            continue;
                        }
                        m.busNumber = bus;

                        m.contactNo = doc.getString("phone");
                        if (m.contactNo == null) m.contactNo = doc.getString("contact_no");
                        m.profileUrl = doc.getString("profile_image_url");

                        String sector = doc.getString("sector");
                        if (sector == null) sector = dept;
                        m.sector = sector;
                        m.staffDoc = doc;

                        allStaff.add(m);
                    }

                    // Setup sector spinner from staff data
                    setupSectorSpinnerFromStaff();

                    // Also update bus spinner to include buses from routes (already done) 
                    // but if allBusMap is empty, build from staff data as fallback
                    if (allBusMap.isEmpty()) {
                        LinkedHashMap<String, String> fallbackBuses = new LinkedHashMap<>();
                        for (BusStaffModel m : allStaff) {
                            if (m.busNumber != null) fallbackBuses.put(m.busNumber, "");
                        }
                        setupBusSpinner(new ArrayList<>(fallbackBuses.keySet()));
                    }

                    showLoading(false);
                    applyFilters();
                })
                .addOnFailureListener(e -> showLoading(false));
    }

    private void setupBusSpinner(List<String> buses) {
        List<String> opts = new ArrayList<>();
        opts.add("All Buses");
        // Sort bus numbers
        buses.sort((a, b) -> {
            try {
                return Long.compare(Long.parseLong(a), Long.parseLong(b));
            } catch (NumberFormatException e) {
                return a.compareTo(b);
            }
        });
        opts.addAll(buses);

        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, opts);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerBus.setAdapter(a);

        spinnerBus.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                selectedBus = opts.get(pos);

                // Dynamically update sector spinner with stops for the selected bus
                if (!"All Buses".equals(selectedBus)) {
                    List<String> stops = busStopsMap.get(selectedBus);
                    if (stops != null && !stops.isEmpty()) {
                        setupSectorSpinner(stops);
                    } else {
                        // Fallback: derive sectors from staff on this bus
                        setupSectorSpinnerFromStaff();
                    }
                } else {
                    setupSectorSpinnerFromStaff();
                }

                applyFilters();
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
    }

    private void setupSectorSpinnerFromStaff() {
        List<String> sectors = new ArrayList<>();
        for (BusStaffModel m : allStaff) {
            if (!"All Buses".equals(selectedBus) && !selectedBus.equals(m.busNumber)) continue;
            if (m.sector != null && !sectors.contains(m.sector)) sectors.add(m.sector);
        }
        setupSectorSpinner(sectors);
    }

    private void setupSectorSpinner(List<String> sectors) {
        List<String> opts = new ArrayList<>();
        opts.add("All Sectors");
        opts.addAll(sectors);

        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, opts);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSector.setAdapter(a);
        selectedSector = "All Sectors"; // reset on change

        spinnerSector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                selectedSector = opts.get(pos);
                applyFilters();
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int i1, int i2) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int i, int i1, int i2) {
                searchQuery = s.toString().trim().toLowerCase();
                applyFilters();
            }
        });
    }

    private void applyFilters() {
        filteredStaff.clear();

        for (BusStaffModel m : allStaff) {
            if (!"All Buses".equals(selectedBus) && !selectedBus.equals(m.busNumber)) continue;
            if (!"All Sectors".equals(selectedSector) && !selectedSector.equals(m.sector)) continue;

            if (!searchQuery.isEmpty()) {
                boolean match = contains(m.staffName, searchQuery)
                        || contains(m.staffId, searchQuery)
                        || contains(m.department, searchQuery)
                        || contains(m.busNumber, searchQuery);
                if (!match) continue;
            }
            filteredStaff.add(m);
        }

        adapter.notifyDataSetChanged();

        boolean empty = filteredStaff.isEmpty();
        rvBusStaff.setVisibility(empty ? View.GONE : View.VISIBLE);
        llEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        tvStaffCount.setText(filteredStaff.size() + (filteredStaff.size() == 1 ? " Staff Member" : " Staff Members"));

        if (empty) {
            tvEmpty.setText(!searchQuery.isEmpty()
                    ? "No results for \"" + searchQuery + "\""
                    : "All Buses".equals(selectedBus)
                        ? "No staff assigned to any bus yet"
                        : "No staff found for Bus " + selectedBus);
        }
    }

    private void showStaffDetails(BusStaffModel m) {
        android.app.Dialog dialog = new android.app.Dialog(this, R.style.BottomSheetDialogTheme);
        dialog.setContentView(R.layout.dialog_staff_details);

        TextView tvHeaderName  = dialog.findViewById(R.id.tvHeaderName);
        TextView tvDisplayName = dialog.findViewById(R.id.tvDisplayName);
        TextView tvDisplayId   = dialog.findViewById(R.id.tvDisplayId);
        TextView tvDisplaySector = dialog.findViewById(R.id.tvDisplaySector);

        tvHeaderName.setText(m.staffName);
        tvDisplayName.setText(m.staffName);

        String sid = m.staffId;
        String displayId = sid.length() > 8 ? sid.substring(0, 8).toUpperCase() : sid.toUpperCase();
        tvDisplayId.setText("STF-" + displayId);
        tvDisplaySector.setText("Dept: " + (m.department != null ? m.department : "N/A"));

        setupDetailRow(dialog.findViewById(R.id.rowPhone), "Phone Number", m.contactNo);
        setupDetailRow(dialog.findViewById(R.id.rowBus), "Assigned Bus", "Bus " + m.busNumber);
        setupDetailRow(dialog.findViewById(R.id.rowStop), "Boarding Stop", m.sector);
        setupDetailRow(dialog.findViewById(R.id.rowRoute), "Department", m.department);

        dialog.findViewById(R.id.btnCloseDialog).setOnClickListener(v -> dialog.dismiss());

        View btnAssign = dialog.findViewById(R.id.btnSelectStaff);
        if (btnAssign != null) btnAssign.setVisibility(View.GONE);

        dialog.show();
    }

    private void setupDetailRow(View row, String label, String value) {
        if (row == null) return;
        TextView tvLabel = row.findViewById(R.id.tvLabel);
        TextView tvValue = row.findViewById(R.id.tvValue);
        tvLabel.setText(label + ":");
        tvValue.setText(value != null ? value : "N/A");
    }

    private boolean contains(String field, String query) {
        return field != null && field.toLowerCase().contains(query);
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            rvBusStaff.setVisibility(View.GONE);
            llEmpty.setVisibility(View.GONE);
        }
    }
}
