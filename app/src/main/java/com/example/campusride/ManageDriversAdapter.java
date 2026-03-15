package com.example.campusride;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

public class ManageDriversAdapter
                extends RecyclerView.Adapter<ManageDriversAdapter.ViewHolder> {

        // ================= CALLBACK =================
        public interface OnEditClickListener {
                void onEdit(DocumentSnapshot doc);
        }

        private final Context context;
        private final List<DocumentSnapshot> list;
        private final OnEditClickListener editListener;
        private final FirebaseFirestore db = FirebaseFirestore.getInstance();

        // ================= CONSTRUCTOR =================
        public ManageDriversAdapter(
                        Context context,
                        List<DocumentSnapshot> list,
                        OnEditClickListener editListener) {
                this.context = context;
                this.list = list;
                this.editListener = editListener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(
                        @NonNull ViewGroup parent,
                        int viewType) {

                View view = LayoutInflater.from(context)
                                .inflate(R.layout.item_driver, parent, false);
                return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(
                        @NonNull ViewHolder holder,
                        int position) {

                DocumentSnapshot doc = list.get(position);
                String docId = doc.getId();

                // ================= ROUTE DATA =================
                String busNumber = doc.getString("bus_number");
                String name = doc.getString("driver_name") != null ? doc.getString("driver_name")
                                : doc.getString("incharge_name");
                String contact = doc.getString("driver_contact") != null ? doc.getString("driver_contact")
                                : doc.getString("incharge_contact");
                String status = doc.getString("status") != null
                                ? doc.getString("status")
                                : "ACTIVE";

                holder.tvBusNumber.setText(busNumber != null ? busNumber : "—");
                holder.tvDriverName.setText(name != null ? name : "—");
                holder.tvDriverContact.setText(contact != null ? contact : "—");

                // ================= EMAIL (FROM USERS COLLECTION) =================
                // Firestore role may be stored as "Driver", "DRIVER", or "driver" — cover all
                // cases
                holder.tvDriverEmail.setText("—");

                if (contact != null && !contact.isEmpty()) {
                        db.collection("users")
                                        .whereEqualTo("contact_no", contact)
                                        .whereIn("role", java.util.Arrays.asList("Driver", "DRIVER", "driver"))
                                        .limit(1)
                                        .get()
                                        .addOnSuccessListener(snapshot -> {
                                                if (!snapshot.isEmpty()) {
                                                        String email = snapshot.getDocuments()
                                                                        .get(0)
                                                                        .getString("email");
                                                        holder.tvDriverEmail.setText(
                                                                        email != null ? email : "—");
                                                } else if (name != null && !name.isEmpty()) {
                                                        // Fallback: search by username if contact_no didn't match
                                                        db.collection("users")
                                                                        .whereEqualTo("username", name)
                                                                        .whereIn("role", java.util.Arrays.asList(
                                                                                        "Driver", "DRIVER", "driver"))
                                                                        .limit(1)
                                                                        .get()
                                                                        .addOnSuccessListener(snap2 -> {
                                                                                if (!snap2.isEmpty()) {
                                                                                        String email = snap2
                                                                                                        .getDocuments()
                                                                                                        .get(0)
                                                                                                        .getString("email");
                                                                                        holder.tvDriverEmail.setText(
                                                                                                        email != null ? email
                                                                                                                        : "—");
                                                                                }
                                                                        });
                                                }
                                        });
                } else if (name != null && !name.isEmpty()) {
                        // No contact available — search directly by username
                        db.collection("users")
                                        .whereEqualTo("username", name)
                                        .whereIn("role", java.util.Arrays.asList("Driver", "DRIVER", "driver"))
                                        .limit(1)
                                        .get()
                                        .addOnSuccessListener(snapshot -> {
                                                if (!snapshot.isEmpty()) {
                                                        String email = snapshot.getDocuments()
                                                                        .get(0)
                                                                        .getString("email");
                                                        holder.tvDriverEmail.setText(
                                                                        email != null ? email : "—");
                                                }
                                        });
                }

                // ================= STATUS UI =================
                if ("ACTIVE".equals(status)) {
                        holder.tvStatus.setText("ACTIVE");
                        holder.tvStatus.setTextColor(0xFF4CAF50);

                        holder.btnToggle.setText("DISABLE");
                        holder.btnToggle.setBackgroundTintList(
                                        context.getColorStateList(R.color.red_500));
                } else {
                        holder.tvStatus.setText("INACTIVE");
                        holder.tvStatus.setTextColor(0xFFF44336);

                        holder.btnToggle.setText("ENABLE");
                        holder.btnToggle.setBackgroundTintList(
                                        context.getColorStateList(R.color.green_500));
                }

                // ================= TOGGLE STATUS =================
                holder.btnToggle.setOnClickListener(v -> {

                        String newStatus = "ACTIVE".equals(status) ? "INACTIVE" : "ACTIVE";

                        db.collection("routes")
                                        .document(docId)
                                        .update("status", newStatus)
                                        .addOnSuccessListener(u -> Toast.makeText(
                                                        context,
                                                        "Status updated",
                                                        Toast.LENGTH_SHORT).show())
                                        .addOnFailureListener(e -> Toast.makeText(
                                                        context,
                                                        "Failed to update",
                                                        Toast.LENGTH_SHORT).show());
                });

                // ================= EDIT (OPEN PANEL) =================
                holder.btnEdit.setOnClickListener(v -> editListener.onEdit(doc));

                // ================= DELETE =================
                holder.btnDelete.setOnClickListener(v -> new AlertDialog.Builder(context)
                                .setTitle("Delete Bus Driver")
                                .setMessage("Are you sure you want to delete?")
                                .setPositiveButton("DELETE", (d, w) -> db.collection("routes")
                                                .document(docId)
                                                .delete())
                                .setNegativeButton("CANCEL", null)
                                .show());
        }

        @Override
        public int getItemCount() {
                return list.size();
        }

        // ================= VIEW HOLDER =================
        static class ViewHolder extends RecyclerView.ViewHolder {

                TextView tvBusNumber, tvStatus,
                                tvDriverName, tvDriverEmail, tvDriverContact;

                MaterialButton btnEdit, btnToggle, btnDelete;

                ViewHolder(@NonNull View itemView) {
                        super(itemView);

                        tvBusNumber = itemView.findViewById(R.id.tvBusNumber);
                        tvStatus = itemView.findViewById(R.id.tvStatus);
                        tvDriverName = itemView.findViewById(R.id.tvDriverName);
                        tvDriverEmail = itemView.findViewById(R.id.tvDriverEmail);
                        tvDriverContact = itemView.findViewById(R.id.tvDriverContact);

                        btnEdit = itemView.findViewById(R.id.btnEdit);
                        btnToggle = itemView.findViewById(R.id.btnToggle);
                        btnDelete = itemView.findViewById(R.id.btnDelete);
                }
        }
}
