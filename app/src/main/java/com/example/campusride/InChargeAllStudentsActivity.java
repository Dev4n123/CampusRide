package com.example.campusride;

import android.os.Bundle;
import android.widget.Toast;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;

public class InChargeAllStudentsActivity extends DriverStudentsActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Fetch assigned bus number for this staff
        FirebaseFirestore.getInstance().collection("bus_incharges")
                .whereEqualTo("staff_id", getIntent().getStringExtra("USER_ID"))
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot doc = snapshot.getDocuments().get(0);
                        String bus = doc.getString("bus_number");

                        // Set the bus number in intent so parent can use it
                        getIntent().putExtra("BUS_NUMBER", bus);

                        // Now call super.onCreate
                        super_onCreate(savedInstanceState);
                    } else {
                        Toast.makeText(this, "No bus assigned to you.", Toast.LENGTH_LONG).show();
                        finish();
                    }
                });
    }

    private void super_onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }
}
