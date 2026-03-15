package com.example.campusride;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class StaffDetailsBottomSheet {

    private final Context context;
    private final String staffId;
    private boolean forceDriverMode = false;

    public StaffDetailsBottomSheet(Context context, String staffId) {
        this.context = context;
        this.staffId = staffId;
    }

    public StaffDetailsBottomSheet setDriverMode(boolean driverMode) {
        this.forceDriverMode = driverMode;
        return this;
    }

    public void show() {
        if (staffId == null || staffId.isEmpty() || "--".equals(staffId)) {
            Toast.makeText(context, "Staff information not available", Toast.LENGTH_SHORT).show();
            return;
        }

        // Search for the staff in users collection
        // Try direct ID lookup first
        FirebaseFirestore.getInstance().collection("users").document(staffId).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        displayDialog(doc);
                    } else {
                        // Not an ID, search by other fields (name, username, contact)
                        searchInUsersAggressively(staffId);
                    }
                })
                .addOnFailureListener(e -> searchInUsersAggressively(staffId));
    }

    private void searchInUsersAggressively(String query) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        // Try Name
        db.collection("users").whereEqualTo("name", query).limit(1).get()
                .addOnSuccessListener(snap -> {
                    if (!snap.isEmpty()) displayDialog(snap.getDocuments().get(0));
                    else {
                        // Try Username
                        db.collection("users").whereEqualTo("username", query).limit(1).get()
                                .addOnSuccessListener(snap2 -> {
                                    if (!snap2.isEmpty()) displayDialog(snap2.getDocuments().get(0));
                                    else {
                                        // Try Contact No
                                        db.collection("users").whereEqualTo("contact_no", query).limit(1).get()
                                                .addOnSuccessListener(snap3 -> {
                                                    if (!snap3.isEmpty()) displayDialog(snap3.getDocuments().get(0));
                                                    else {
                                                        // Try Phone
                                                        db.collection("users").whereEqualTo("phone", query).limit(1).get()
                                                                .addOnSuccessListener(snap4 -> {
                                                                    if (!snap4.isEmpty()) displayDialog(snap4.getDocuments().get(0));
                                                                    else Toast.makeText(context, "Staff profile not found", Toast.LENGTH_SHORT).show();
                                                                });
                                                    }
                                                });
                                    }
                                });
                    }
                });
    }

    private void displayDialog(DocumentSnapshot staffDoc) {
        if (!staffDoc.exists()) return;

        Dialog dialog = new Dialog(context, R.style.BottomSheetDialogTheme);
        dialog.setContentView(R.layout.layout_staff_details_sheet);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);

        String name = staffDoc.getString("username");
        if (name == null) name = staffDoc.getString("name");
        String designation = staffDoc.getString("designation");
        if (designation == null) designation = staffDoc.getString("staff_designation");
        
        // Final layout tweaks for animation
        View content = dialog.findViewById(R.id.btnCloseSheet).getRootView();
        content.setAlpha(0);
        content.animate().alpha(1).setDuration(400).start();
        String department = staffDoc.getString("department");
        if (department == null) department = staffDoc.getString("staff_department");
        String phone = staffDoc.getString("phone");
        if (phone == null) phone = staffDoc.getString("contact_no");

        ((TextView) dialog.findViewById(R.id.tvHeaderName)).setText(name != null ? name : "Staff Member");
        ((TextView) dialog.findViewById(R.id.tvHeaderRole)).setText((designation != null ? designation : "Staff") + " · " + (department != null ? department : "General"));

        boolean isDriver = forceDriverMode || (designation != null && (designation.toLowerCase().contains("driver") || designation.toLowerCase().contains("pilot")));

        setupDetailRow(dialog.findViewById(R.id.rowPhone), "Mobile", phone);
        setupDetailRow(dialog.findViewById(R.id.rowEmail), "Email", staffDoc.getString("email"));
        
        if (isDriver) {
            dialog.findViewById(R.id.rowAddress).setVisibility(View.GONE);
            dialog.findViewById(R.id.rowDept).setVisibility(View.GONE);
            dialog.findViewById(R.id.rowDesignation).setVisibility(View.GONE);
            // Completely hide transport section for drivers
            if (dialog.findViewById(R.id.headerTransportInfo) != null) dialog.findViewById(R.id.headerTransportInfo).setVisibility(View.GONE);
            if (dialog.findViewById(R.id.cardTransportInfo) != null) dialog.findViewById(R.id.cardTransportInfo).setVisibility(View.GONE);
        } else {
            setupDetailRow(dialog.findViewById(R.id.rowAddress), "Address", staffDoc.getString("address"));
            setupDetailRow(dialog.findViewById(R.id.rowDept), "Department", department);
            setupDetailRow(dialog.findViewById(R.id.rowDesignation), "Designation", designation);
        }

        // Transport details - fetch from bus_assignments if possible
        if (!isDriver) {
            FirebaseFirestore.getInstance().collection("bus_assignments")
                    .whereEqualTo("student_id", staffDoc.getId())
                    .whereEqualTo("status", "ACTIVE")
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snap -> {
                        if (!snap.isEmpty()) {
                            DocumentSnapshot a = snap.getDocuments().get(0);
                            setupDetailRow(dialog.findViewById(R.id.rowBus), "Bus Number", "Bus " + a.get("bus_number"));
                            setupDetailRow(dialog.findViewById(R.id.rowStop), "Boarding Stop", a.getString("selected_stop"));
                            setupDetailRow(dialog.findViewById(R.id.rowRoute), "Route", a.getString("route_name"));
                            setupDetailRow(dialog.findViewById(R.id.rowSector), "Sector", a.getString("sector"));
                            setupDetailRow(dialog.findViewById(R.id.rowTiming), "Timing", a.getString("timing"));
                        } else {
                            setupDetailRow(dialog.findViewById(R.id.rowBus), "Bus Number", "N/A");
                            setupDetailRow(dialog.findViewById(R.id.rowStop), "Boarding Stop", "N/A");
                        }
                    });
        }

        dialog.findViewById(R.id.btnCloseSheet).setOnClickListener(v -> dialog.dismiss());
        
        String finalPhone = phone;
        dialog.findViewById(R.id.btnCallStaff).setOnClickListener(v -> {
            if (finalPhone != null && !finalPhone.isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + finalPhone));
                context.startActivity(intent);
            } else {
                Toast.makeText(context, "Phone number not available", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    private void setupDetailRow(View row, String label, String value) {
        if (row == null) return;
        TextView tvLabel = row.findViewById(R.id.tvLabel);
        TextView tvValue = row.findViewById(R.id.tvValue);
        tvLabel.setText(label + ":");
        tvValue.setText(value != null && !value.isEmpty() ? value : "N/A");
    }
}
