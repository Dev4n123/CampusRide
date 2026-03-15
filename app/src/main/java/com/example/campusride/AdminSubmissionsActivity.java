package com.example.campusride;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class AdminSubmissionsActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    FirebaseFirestore db;

    List<RouteRequest> routeList;
    AdminRequestAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_submissions);

        db = FirebaseFirestore.getInstance();

        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        routeList = new ArrayList<>();
        adapter = new AdminRequestAdapter(this, routeList);
        recyclerView.setAdapter(adapter);

        loadRoutes();
    }

    // =====================================================
    // LOAD ROUTES (ADMIN CREATED)
    // =====================================================
    private void loadRoutes() {

        db.collection("routes")
                .whereEqualTo("created_by", "ADMIN")
                .get()
                .addOnSuccessListener(snapshot -> {

                    routeList.clear();

                    for (var doc : snapshot.getDocuments()) {

                        RouteRequest r = new RouteRequest();
                        r.requestId = doc.getId();
                        r.routeName = doc.getString("route_name");
                        r.busNumber = doc.getString("bus_number");
                        r.driverName = doc.getString("driver_name");
                        if (r.driverName == null)
                            r.driverName = doc.getString("incharge_name");

                        routeList.add(r);
                    }

                    adapter.notifyDataSetChanged();
                });
    }
}
