package com.example.campusride;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class InChargeNotificationActivity extends BaseStudentActivity {

    private RadioGroup rgTarget;
    private RadioButton rbAll, rbStop, rbUnpaid, rbIndividual;
    private Spinner spinnerStops, spinnerStudents;
    private EditText etTitle, etMessage;
    private Button btnSend;

    private FirebaseFirestore db;
    private String busNumber;
    private List<String> stopList = new ArrayList<>();
    private List<DocumentSnapshot> studentDocs = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_incharge_notification);
        setToolbarTitle("Send Notifications");

        db = FirebaseFirestore.getInstance();
        bindViews();
        fetchInChargeBus();
    }

    private void bindViews() {
        rgTarget = findViewById(R.id.rgTarget);
        rbAll = findViewById(R.id.rbAll);
        rbStop = findViewById(R.id.rbStop);
        rbUnpaid = findViewById(R.id.rbUnpaid);
        rbIndividual = findViewById(R.id.rbIndividual);

        spinnerStops = findViewById(R.id.spinnerStops);
        spinnerStudents = findViewById(R.id.spinnerStudents);

        etTitle = findViewById(R.id.etTitle);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSendNotification);

        rgTarget.setOnCheckedChangeListener((group, checkedId) -> {
            spinnerStops.setVisibility(checkedId == R.id.rbStop ? View.VISIBLE : View.GONE);
            spinnerStudents.setVisibility(checkedId == R.id.rbIndividual ? View.VISIBLE : View.GONE);
        });

        btnSend.setOnClickListener(v -> sendNotifications());
    }

    private void fetchInChargeBus() {
        db.collection("bus_incharges")
                .whereEqualTo("staff_id", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        busNumber = snapshot.getDocuments().get(0).getString("bus_number");
                        loadDataForBus();
                    } else {
                        Toast.makeText(this, "No bus assigned to you.", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
    }

    private void loadDataForBus() {
        // Load Stops
        db.collection("routes")
                .whereEqualTo("bus_number", busNumber)
                .limit(1)
                .get()
                .addOnSuccessListener(snap -> {
                    if (!snap.isEmpty()) {
                        String routeId = snap.getDocuments().get(0).getId();
                        db.collection("routes").document(routeId).collection("stops")
                                .get()
                                .addOnSuccessListener(stopsSnap -> {
                                    List<DocumentSnapshot> sortedDocs = new ArrayList<>(stopsSnap.getDocuments());
                                    sortedDocs.sort((a, b) -> {
                                        long o1 = a.contains("stop_order") ? a.getLong("stop_order") : 999;
                                        long o2 = b.contains("stop_order") ? b.getLong("stop_order") : 999;
                                        return Long.compare(o1, o2);
                                    });

                                    stopList.clear();
                                    for (DocumentSnapshot d : sortedDocs) {
                                        stopList.add(d.getString("stop_name"));
                                    }
                                    ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                                            android.R.layout.simple_spinner_dropdown_item, stopList);
                                    spinnerStops.setAdapter(adapter);
                                });
                    }
                });

        // Load Students on this bus
        db.collection("bus_assignments")
                .whereEqualTo("bus_number", busNumber)
                .whereEqualTo("status", "ACTIVE")
                .get()
                .addOnSuccessListener(snap -> {
                    studentDocs.clear();
                    List<String> userIds = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        String sid = d.getString("student_id");
                        if (sid != null)
                            userIds.add(sid);
                    }

                    if (userIds.isEmpty())
                        return;

                    if (userIds.isEmpty())
                        return;

                    // Fetch names for ALL students on this bus
                    // Since whereIn has a limit of 30, we'll fetch them in batches or just fetch
                    // all users
                    // and filter locally if the list is manageable.
                    // Better approach: fetch directly from users collection if we have the
                    // bus_number there?
                    // But in this app, bus_number is in bus_assignments.

                    db.collection("users")
                            .whereEqualTo("role", "Student")
                            // If users have bus_number directly in their doc, we could use that.
                            // For now, let's use the list from bus_assignments and handle the limit.
                            .get()
                            .addOnSuccessListener(users -> {
                                studentDocs.clear();
                                List<String> names = new ArrayList<>();
                                for (DocumentSnapshot d : users.getDocuments()) {
                                    String regNo = d.getString("register_no");
                                    if (regNo != null && userIds.contains(regNo)) {
                                        studentDocs.add(d);
                                        names.add(d.getString("username") + " (" + regNo + ")");
                                    }
                                }
                                ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                                        android.R.layout.simple_spinner_dropdown_item, names);
                                spinnerStudents.setAdapter(adapter);
                            });
                });
    }

    private void sendNotifications() {
        String title = etTitle.getText().toString().trim();
        String message = etMessage.getText().toString().trim();

        if (title.isEmpty() || message.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSend.setEnabled(false);

        if (rbAll.isChecked()) {
            sendToAllOnBus(title, message);
        } else if (rbStop.isChecked()) {
            sendToStop(spinnerStops.getSelectedItem().toString(), title, message);
        } else if (rbUnpaid.isChecked()) {
            sendToUnpaid(title, message);
        } else if (rbIndividual.isChecked()) {
            sendToIndividual(studentDocs.get(spinnerStudents.getSelectedItemPosition()).getId(), title, message);
        }
    }

    private void sendToAllOnBus(String title, String message) {
        db.collection("bus_assignments")
                .whereEqualTo("bus_number", busNumber)
                .whereEqualTo("status", "ACTIVE")
                .get()
                .addOnSuccessListener(snap -> {
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        String sid = d.getString("student_id");
                        if (sid != null)
                            NotificationHelper.createNotification(sid, title, message, "BUS_MESSAGE");
                    }
                    onSent();
                });
    }

    private void sendToStop(String stop, String title, String message) {
        db.collection("bus_assignments")
                .whereEqualTo("bus_number", busNumber)
                .whereEqualTo("selected_stop", stop)
                .whereEqualTo("status", "ACTIVE")
                .get()
                .addOnSuccessListener(snap -> {
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        String sid = d.getString("student_id");
                        if (sid != null)
                            NotificationHelper.createNotification(sid, title, message, "STOP_MESSAGE");
                    }
                    onSent();
                });
    }

    private void sendToUnpaid(String title, String message) {
        // Logic: All on bus MINUS those in payments collection with PAID status
        db.collection("bus_assignments")
                .whereEqualTo("bus_number", busNumber)
                .whereEqualTo("status", "ACTIVE")
                .get()
                .addOnSuccessListener(assignSnap -> {
                    db.collection("payments")
                            .whereEqualTo("bus_number", busNumber)
                            .whereEqualTo("status", "PAID")
                            .get()
                            .addOnSuccessListener(paySnap -> {
                                List<String> paidIds = new ArrayList<>();
                                for (DocumentSnapshot p : paySnap.getDocuments())
                                    paidIds.add(p.getString("student_id"));

                                for (DocumentSnapshot d : assignSnap.getDocuments()) {
                                    String sid = d.getString("student_id");
                                    if (sid != null && !paidIds.contains(sid)) {
                                        NotificationHelper.createNotification(sid, title, message, "FEE_REMINDER");
                                    }
                                }
                                onSent();
                            });
                });
    }

    private void sendToIndividual(String uid, String title, String message) {
        NotificationHelper.createNotification(uid, title, message, "DIRECT_MESSAGE");
        onSent();
    }

    private void onSent() {
        showSuccessBanner("Notification(s) sent successfully!");
        btnSend.setEnabled(true);
        etTitle.setText("");
        etMessage.setText("");
    }
}
