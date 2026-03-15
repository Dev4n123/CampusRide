package com.example.campusride;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.HashMap;
import java.util.TreeSet;

public class AdminParentControlActivity extends BaseAdminActivity {

    private TextView tvParentCount;
    private RecyclerView rvParents;
    private AdminParentAdapter adapter;
    private List<ParentModel> allParents = new ArrayList<>();
    private List<ParentModel> filteredParents = new ArrayList<>();

    private EditText etSearch;
    private Spinner spinnerBusFilter, spinnerStopFilter, spinnerYearFilter, spinnerSectorFilter;
    private LinearLayout layoutStopFilter;

    private FirebaseFirestore db;
    private List<String> busList = new ArrayList<>();
    private List<String> stopList = new ArrayList<>();
    private List<String> yearList = new ArrayList<>();
    private List<String> sectorList = new ArrayList<>(); // Used as Department
    private Map<String, String> busToRouteIdMap = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_admin_parent_control);

        db = FirebaseFirestore.getInstance();
        bindViews();
        setupFilters();
        loadAllData();
    }

    private void bindViews() {
        tvParentCount = findViewById(R.id.tvParentCount);
        rvParents = findViewById(R.id.rvParents);
        etSearch = findViewById(R.id.etSearch);
        spinnerBusFilter = findViewById(R.id.spinnerBusFilter);
        spinnerStopFilter = findViewById(R.id.spinnerStopFilter);
        spinnerYearFilter = findViewById(R.id.spinnerYearFilter);
        spinnerSectorFilter = findViewById(R.id.spinnerSectorFilter);
        layoutStopFilter = findViewById(R.id.layoutStopFilter);

        rvParents.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminParentAdapter(this, filteredParents);
        rvParents.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {
            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable editable) {
            }
        });
    }

    private void setupFilters() {
        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int i, long l) {
                if (adapterView.getId() == R.id.spinnerBusFilter) {
                    String selected = spinnerBusFilter.getSelectedItem().toString();
                    updateStopFilter(selected);
                }
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {
            }
        };

        spinnerBusFilter.setOnItemSelectedListener(filterListener);
        spinnerStopFilter.setOnItemSelectedListener(filterListener);
        spinnerYearFilter.setOnItemSelectedListener(filterListener);
        spinnerSectorFilter.setOnItemSelectedListener(filterListener);
    }

    private void loadAllData() {
        db.collection("users").whereEqualTo("role", "Parent").get().addOnSuccessListener(parentSnaps -> {
            allParents.clear();
            for (QueryDocumentSnapshot doc : parentSnaps) {
                ParentModel pm = new ParentModel(
                        doc.getId(),
                        doc.getString("username"),
                        doc.getString("email"),
                        doc.getString("phone"),
                        doc.getString("address"),
                        doc.getString("student_reg_no"),
                        doc.getString("student_id"));
                allParents.add(pm);
            }
            enrichParentData();
        });
    }

    private void enrichParentData() {
        db.collection("users").whereEqualTo("role", "Student").get().addOnSuccessListener(studentSnaps -> {
            for (DocumentSnapshot doc : studentSnaps) {
                String sid = doc.getId();
                for (ParentModel pm : allParents) {
                    if (sid.equals(pm.getStudentId())) {
                        pm.setStudentName(
                                doc.getString("username") != null ? doc.getString("username") : doc.getString("name"));
                        pm.setYear(doc.getString("year"));
                        pm.setCourse(doc.getString("course"));
                    }
                }
            }

            db.collection("bus_assignments").whereEqualTo("status", "ACTIVE").get()
                    .addOnSuccessListener(assignSnaps -> {
                        for (DocumentSnapshot doc : assignSnaps) {
                            String sid = doc.getString("student_id");
                            for (ParentModel pm : allParents) {
                                if (sid != null && sid.equals(pm.getStudentId())) {
                                    pm.setBusNumber(doc.getString("bus_number"));
                                    pm.setStopName(doc.getString("selected_stop"));
                                }
                            }
                        }

                        db.collection("payments").whereEqualTo("status", "PAID").get()
                                .addOnSuccessListener(paySnaps -> {
                                    Set<String> paidStudents = new HashSet<>();
                                    for (DocumentSnapshot doc : paySnaps)
                                        paidStudents.add(doc.getString("student_id"));

                                    for (ParentModel pm : allParents) {
                                        pm.setPaymentStatus(
                                                paidStudents.contains(pm.getStudentId()) ? "PAID" : "PENDING");
                                    }

                                    populateFilterSpinners();
                                    applyFilters();
                                });
                    });
        });
    }

    private void populateFilterSpinners() {
        db.collection("routes").get().addOnSuccessListener(snapshot -> {
            Set<String> buses = new TreeSet<>();
            busToRouteIdMap.clear();
            for (DocumentSnapshot doc : snapshot) {
                String bn = doc.getString("bus_number");
                if (bn != null) {
                    buses.add(bn);
                    busToRouteIdMap.put(bn, doc.getId());
                }
            }
            busList.clear();
            busList.add("All Buses");
            busList.addAll(buses);
            spinnerBusFilter
                    .setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, busList));
        });

        Set<String> years = new HashSet<>();
        Set<String> depts = new HashSet<>();
        years.add("All Years");
        depts.add("All Departments");

        for (ParentModel pm : allParents) {
            if (pm.getYear() != null && !pm.getYear().isEmpty())
                years.add(pm.getYear());
            if (pm.getCourse() != null && !pm.getCourse().isEmpty())
                depts.add(pm.getCourse());
        }

        yearList = new ArrayList<>(years);
        sectorList = new ArrayList<>(depts);

        spinnerYearFilter.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, yearList));
        spinnerSectorFilter
                .setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, sectorList));
    }

    private void updateStopFilter(String busNum) {
        if (busNum.equals("All Buses") || !busToRouteIdMap.containsKey(busNum)) {
            layoutStopFilter.setVisibility(View.GONE);
            return;
        }

        layoutStopFilter.setVisibility(View.VISIBLE);
        String rId = busToRouteIdMap.get(busNum);
        db.collection("routes").document(rId).collection("stops").get()
                .addOnSuccessListener(snapshot -> {
                    Set<String> stops = new TreeSet<>();
                    for (DocumentSnapshot doc : snapshot) {
                        String name = doc.getString("stop_name");
                        if (name != null)
                            stops.add(name);
                    }
                    stopList.clear();
                    stopList.add("All Stops");
                    stopList.addAll(stops);
                    spinnerStopFilter.setAdapter(
                            new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, stopList));
                });
    }

    private void applyFilters() {
        filteredParents.clear();
        String query = etSearch.getText().toString().trim().toLowerCase();
        String selBus = spinnerBusFilter.getSelectedItem() != null ? spinnerBusFilter.getSelectedItem().toString()
                : "All Buses";
        String selStop = spinnerStopFilter.getSelectedItem() != null ? spinnerStopFilter.getSelectedItem().toString()
                : "All Stops";
        String selYear = spinnerYearFilter.getSelectedItem() != null ? spinnerYearFilter.getSelectedItem().toString()
                : "All Years";
        String selDept = spinnerSectorFilter.getSelectedItem() != null
                ? spinnerSectorFilter.getSelectedItem().toString()
                : "All Departments";

        for (ParentModel pm : allParents) {
            boolean matchQuery = query.isEmpty() ||
                    (pm.getStudentName() != null && pm.getStudentName().toLowerCase().contains(query)) ||
                    (pm.getUsername() != null && pm.getUsername().toLowerCase().contains(query)) ||
                    (pm.getPhone() != null && pm.getPhone().contains(query));

            boolean matchBus = selBus.equals("All Buses") || selBus.equals(pm.getBusNumber());
            boolean matchStop = selStop.equals("All Stops") || selStop.equals(pm.getStopName());
            boolean matchYear = selYear.equals("All Years") || selYear.equals(pm.getYear());
            boolean matchDept = selDept.equals("All Departments") || selDept.equals(pm.getCourse());

            if (matchQuery && matchBus && matchStop && matchYear && matchDept) {
                filteredParents.add(pm);
            }
        }

        tvParentCount.setText(String.valueOf(filteredParents.size()));
        adapter.notifyDataSetChanged();
    }

    public void showStudentDetails(ParentModel pm) {
        BottomSheetDialog bs = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        View v = LayoutInflater.from(this).inflate(R.layout.layout_student_details_bottom_sheet, null);
        bs.setContentView(v);

        ((TextView) v.findViewById(R.id.bsStudentName)).setText(pm.getStudentName());
        ((TextView) v.findViewById(R.id.bsStudentReg)).setText(pm.getStudentRegNo());
        ((TextView) v.findViewById(R.id.bsDept)).setText(pm.getCourse() != null ? pm.getCourse() : "N/A");
        ((TextView) v.findViewById(R.id.bsYear)).setText(pm.getYear() != null ? pm.getYear() : "N/A");
        ((TextView) v.findViewById(R.id.bsBus)).setText(pm.getBusNumber() != null ? pm.getBusNumber() : "N/A");
        ((TextView) v.findViewById(R.id.bsStop)).setText(pm.getStopName() != null ? pm.getStopName() : "N/A");

        TextView tvPay = v.findViewById(R.id.bsPayment);
        tvPay.setText(pm.getPaymentStatus());
        tvPay.setTextColor(pm.getPaymentStatus().equals("PAID") ? 0xFF388E3C : 0xFFD32F2F);

        v.findViewById(R.id.btnCloseBS).setOnClickListener(view -> bs.dismiss());
        bs.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        highlightMenu(navParentControl);
    }
}
