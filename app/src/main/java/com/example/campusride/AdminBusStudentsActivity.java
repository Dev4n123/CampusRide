package com.example.campusride;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminBusStudentsActivity extends AppCompatActivity {

    private Spinner spinnerBus, spinnerRole;
    private TextView tvTotalStudents, tvBusTitle;
    private RecyclerView rvStudents;
    private MaterialToolbar topAppBar;

    private StudentAdapter adapter;

    // Bus → All Users (BusUsers) map
    private Map<String, List<Student>> busUsersMap = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_bus_students);

        bindViews();
        setupToolbar();
        setupRecycler();
        loadDemoData(); // later replace with Firestore
        setupSpinners();
    }

    // ================= VIEW BINDING =================
    private void bindViews() {
        topAppBar = findViewById(R.id.topAppBar);
        spinnerBus = findViewById(R.id.spinnerBus);
        spinnerRole = findViewById(R.id.spinnerRole);
        tvTotalStudents = findViewById(R.id.tvTotalStudents);
        tvBusTitle = findViewById(R.id.tvBusTitle);
        rvStudents = findViewById(R.id.rvStudents);
    }

    // ================= TOOLBAR =================
    private void setupToolbar() {
        topAppBar.setNavigationOnClickListener(v -> finish());
    }

    // ================= RECYCLER =================
    private void setupRecycler() {
        rvStudents.setLayoutManager(new LinearLayoutManager(this));
        adapter = new StudentAdapter(new ArrayList<>());
        rvStudents.setAdapter(adapter);
    }

    // ================= SPINNERS =================
    private void setupSpinners() {

        List<String> buses = Arrays.asList("Bus 1", "Bus 2", "Bus 3", "Bus 4", "Bus 5", "Bus 6");
        List<String> roles = Arrays.asList("Student", "Staff");

        ArrayAdapter<String> busAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                buses);
        spinnerBus.setAdapter(busAdapter);

        ArrayAdapter<String> roleAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                roles);
        spinnerRole.setAdapter(roleAdapter);

        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateList();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };

        spinnerBus.setOnItemSelectedListener(filterListener);
        spinnerRole.setOnItemSelectedListener(filterListener);

        // Initial update
        updateList();
    }

    // ================= UPDATE LIST =================
    private void updateList() {
        String selectedBus = spinnerBus.getSelectedItem().toString();
        String selectedRole = spinnerRole.getSelectedItem().toString();

        List<Student> allBusUsers = busUsersMap.get(selectedBus);
        List<Student> filteredList = new ArrayList<>();

        if (allBusUsers != null) {
            for (Student user : allBusUsers) {
                if (user.getRole().equalsIgnoreCase(selectedRole)) {
                    filteredList.add(user);
                }
            }
        }

        tvTotalStudents.setText(String.valueOf(filteredList.size()));
        tvBusTitle.setText("Total " + selectedRole + "s in " + selectedBus);

        adapter.updateStudents(filteredList);
    }

    // ================= DEMO DATA =================
    private void loadDemoData() {
        List<Student> bus1 = new ArrayList<>();
        bus1.add(new Student("Arun Kumar", "CSE2021001", "9876543210", "Paid", "ID Uploaded", "Student"));
        bus1.add(new Student("Sneha Reddy", "ECE2021045", "9876543211", "Paid", "ID Uploaded", "Student"));
        bus1.add(new Student("Vijay Anand", "MECH2021032", "9876543212", "Paid", "Pending", "Student"));
        bus1.add(new Student("Dr. Lakshmi", "FAC001", "9000000001", "Paid", "ID Uploaded", "Staff"));
        bus1.add(new Student("Prof. Rajeev", "FAC002", "9000000002", "Paid", "ID Uploaded", "Staff"));
        busUsersMap.put("Bus 1", bus1);

        List<Student> bus2 = new ArrayList<>();
        bus2.add(new Student("Kavya Menon", "CSE2022015", "9876543213", "Pending", "Pending", "Student"));
        bus2.add(new Student("Ravi Krishnan", "EEE2022018", "9876543214", "Paid", "ID Uploaded", "Student"));
        bus2.add(new Student("Dr. Bindu", "FAC003", "9000000003", "Paid", "Pending", "Staff"));
        busUsersMap.put("Bus 2", bus2);

        busUsersMap.put("Bus 3", new ArrayList<>());
        busUsersMap.put("Bus 4", new ArrayList<>());
        busUsersMap.put("Bus 5", new ArrayList<>());
        busUsersMap.put("Bus 6", new ArrayList<>());
    }
}
