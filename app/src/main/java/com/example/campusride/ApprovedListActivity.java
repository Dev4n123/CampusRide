package com.example.campusride;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class ApprovedListActivity extends AppCompatActivity {

    RecyclerView rv;
    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.simple_list);

        rv = findViewById(R.id.recycler);
        rv.setLayoutManager(new LinearLayoutManager(this));

        db = FirebaseFirestore.getInstance();

        loadApprovedRoutes();
    }

    // =====================================================
    // LOAD APPROVED ROUTES FROM FIRESTORE
    // =====================================================
    private void loadApprovedRoutes() {

        db.collection("routes")
                .whereEqualTo("status", "APPROVED")
                .get()
                .addOnSuccessListener(snapshot -> {

                    List<Submission> submissions = new ArrayList<>();

                    for (var doc : snapshot.getDocuments()) {

                        Submission s = new Submission();
                        s.requestId = doc.getId(); // String
                        s.routeName = doc.getString("route_name");
                        s.busNumber = doc.getString("bus_number");
                        s.driverName = doc.getString("driver_name");
                        if (s.driverName == null)
                            s.driverName = doc.getString("incharge_name");
                        s.status = "APPROVED";

                        submissions.add(s);
                    }

                    SubmissionAdapter adapter = new SubmissionAdapter(this, submissions);

                    rv.setAdapter(adapter);
                });
    }
}
