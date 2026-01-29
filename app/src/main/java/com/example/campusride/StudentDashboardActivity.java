package com.example.campusride;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class StudentDashboardActivity extends AppCompatActivity {

    RecyclerView recyclerViewRoutes;
    EditText searchRoutes;

    DatabaseHelper db;
    StudentRouteAdapter adapter;
    List<StudentRouteModel> routeList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_dashboard);

        recyclerViewRoutes = findViewById(R.id.recyclerViewRoutes);
        searchRoutes = findViewById(R.id.searchRoutes);

        recyclerViewRoutes.setLayoutManager(new LinearLayoutManager(this));

        db = new DatabaseHelper(this);
        routeList = new ArrayList<>();

        loadRoutesFromDatabase();

        adapter = new StudentRouteAdapter(this, routeList);
        recyclerViewRoutes.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        routeList.clear();
        loadRoutesFromDatabase();
        adapter.notifyDataSetChanged();
    }

    private void loadRoutesFromDatabase() {

        Cursor c = db.getApprovedRoutesForStudents();

        if (c != null) {
            while (c.moveToNext()) {

                StudentRouteModel m = new StudentRouteModel();

                m.requestId = c.getInt(c.getColumnIndexOrThrow("request_id"));
                m.routeName = c.getString(c.getColumnIndexOrThrow("route_name"));
                m.busNumber = c.getString(c.getColumnIndexOrThrow("bus_number"));
                m.startPoint = c.getString(c.getColumnIndexOrThrow("start_point"));
                m.endPoint = c.getString(c.getColumnIndexOrThrow("end_point"));

                // ✅ DYNAMIC SEATS
                m.totalSeats = c.getInt(c.getColumnIndexOrThrow("total_seats"));
                m.availableSeats = c.getInt(c.getColumnIndexOrThrow("available_seats"));

                // Existing fields kept
                m.timing = "Morning & Evening";
                m.fee = db.getFeeRange(m.requestId);


                routeList.add(m);
            }
            c.close();
        }
    }
}
