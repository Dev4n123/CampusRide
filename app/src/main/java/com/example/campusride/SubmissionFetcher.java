package com.example.campusride;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class SubmissionFetcher {

    public interface Callback {
        void onResult(List<Submission> list);
    }

    // =====================================================
    // FETCH ROUTE SUBMISSIONS FROM FIRESTORE
    // =====================================================
    public static void fetch(String status, Callback callback) {

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("routes")
                .whereEqualTo("status", status)
                .get()
                .addOnSuccessListener(snapshot -> {

                    List<Submission> list = new ArrayList<>();

                    for (var doc : snapshot.getDocuments()) {

                        Submission s = new Submission();

                        // 🔑 Firestore ID (STRING)
                        s.requestId = doc.getId();

                        s.busNumber = doc.getString("bus_number");
                        s.routeName = doc.getString("route_name");
                        s.sector = doc.getString("sector");
                        s.startPoint = doc.getString("start_point");
                        s.endPoint = doc.getString("end_point");
                        s.driverName = doc.getString("driver_name");
                        if (s.driverName == null)
                            s.driverName = doc.getString("incharge_name");
                        s.driverContact = doc.getString("driver_contact");
                        if (s.driverContact == null)
                            s.driverContact = doc.getString("incharge_contact");
                        s.status = doc.getString("status");

                        list.add(s);
                    }

                    callback.onResult(list);
                });
    }
}
