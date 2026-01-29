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

import java.util.ArrayList;
import java.util.List;

public class BusStudentsActivity extends AppCompatActivity {

    Spinner spinnerBus;
    RecyclerView recyclerView;
    TextView tvBusCount;

    DatabaseHelper db;
    BusStudentAdapter adapter;
    List<StudentModel> studentList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bus_students);

        spinnerBus = findViewById(R.id.spinnerBus);
        recyclerView = findViewById(R.id.rvBusStudents);
        tvBusCount = findViewById(R.id.tvBusCount);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        db = new DatabaseHelper(this);

        loadBusNumbers();

        spinnerBus.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                loadStudents(parent.getItemAtPosition(pos).toString());
            }

            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void loadBusNumbers() {
        ArrayAdapter<String> spinnerAdapter =
                new ArrayAdapter<>(this,
                        android.R.layout.simple_spinner_dropdown_item,
                        db.getBusNumbers());
        spinnerBus.setAdapter(spinnerAdapter);
    }

    private void loadStudents(String busNo) {
        studentList.clear();
        studentList.addAll(db.getStudentsByBus(busNo));

        tvBusCount.setText("Total Students: " + studentList.size());

        if (adapter == null) {
            adapter = new BusStudentAdapter(studentList, this);
            recyclerView.setAdapter(adapter);
        } else {
            adapter.notifyDataSetChanged();
        }
    }
}
