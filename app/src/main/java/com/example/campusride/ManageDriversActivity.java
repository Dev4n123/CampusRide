package com.example.campusride;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class ManageDriversActivity extends BaseAdminActivity {

    private RecyclerView recyclerView;
    private TextView tvCount, tvStatus;

    // EDIT PANEL
    private View editPanel, btnCloseEdit, btnSaveEdit;
    private TextInputEditText etEditDriverName, etEditContact, etEditEmail;

    private FirebaseFirestore db;
    private final List<DocumentSnapshot> list = new ArrayList<>();
    private ManageDriversAdapter adapter;

    private DocumentSnapshot currentEditingDoc;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // ✅ Use inflateContent — NO setContentView()
        inflateContent(R.layout.activity_manage_drivers);
        setToolbarTitle("Bus Drivers");
        highlightMenu(navBusDrivers);

        db = FirebaseFirestore.getInstance();

        bindViews();
        setupRecycler();
        setupEditPanel();
        loadDrivers();
    }

    // ================= VIEW BINDING =================
    private void bindViews() {
        recyclerView = findViewById(R.id.recyclerDrivers);
        tvCount = findViewById(R.id.tvCount);
        tvStatus = findViewById(R.id.tvOverallStatus);

        editPanel = findViewById(R.id.editPanel);
        btnCloseEdit = findViewById(R.id.btnCloseEdit);
        btnSaveEdit = findViewById(R.id.btnSaveEdit);

        etEditDriverName = findViewById(R.id.etEditDriverName);
        etEditContact = findViewById(R.id.etEditContact);
        etEditEmail = findViewById(R.id.etEditEmail);
    }

    // ================= RECYCLER =================
    private void setupRecycler() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ManageDriversAdapter(this, list, this::showEditPanel);
        recyclerView.setAdapter(adapter);
    }

    // ================= EDIT PANEL =================
    private void setupEditPanel() {
        btnCloseEdit.setOnClickListener(v -> hideEditPanel());

        btnSaveEdit.setOnClickListener(v -> {
            if (currentEditingDoc == null)
                return;

            String name = etEditDriverName.getText().toString().trim();
            String contact = etEditContact.getText().toString().trim();
            String email = etEditEmail.getText().toString().trim();

            if (name.isEmpty()) {
                etEditDriverName.setError("Required");
                return;
            }
            if (contact.length() != 10) {
                etEditContact.setError("Invalid number");
                return;
            }

            currentEditingDoc.getReference()
                    .update("driver_name", name,
                            "driver_contact", contact,
                            "driver_email", email)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Updated successfully",
                                Toast.LENGTH_SHORT).show();
                        hideEditPanel();
                    })
                    .addOnFailureListener(e -> Toast.makeText(this, "Update failed",
                            Toast.LENGTH_SHORT).show());
        });
    }

    private void showEditPanel(DocumentSnapshot doc) {
        currentEditingDoc = doc;
        etEditDriverName.setText(doc.getString("driver_name"));
        etEditContact.setText(doc.getString("driver_contact"));

        // Try driver_email in route doc first; otherwise fetch from users collection
        String routeEmail = doc.getString("driver_email");

        String contactStr = doc.getString("driver_contact");
        if (routeEmail != null && !routeEmail.isEmpty()) {
            etEditEmail.setText(routeEmail);
        } else if (contactStr != null && !contactStr.isEmpty()) {
            // Email is stored in the users collection — look it up by contact_no
            db.collection("users")
                    .whereEqualTo("contact_no", contactStr)
                    .whereIn("role", java.util.Arrays.asList("Driver", "DRIVER", "driver"))
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snap -> {
                        if (!snap.isEmpty()) {
                            String email = snap.getDocuments().get(0).getString("email");
                            etEditEmail.setText(email != null ? email : "");
                        }
                    });
        }

        editPanel.setVisibility(View.VISIBLE);
        editPanel.post(() -> {
            editPanel.setTranslationY(editPanel.getHeight());
            editPanel.animate().translationY(0).setDuration(300).start();
        });
    }

    private void hideEditPanel() {
        editPanel.animate()
                .translationY(editPanel.getHeight())
                .setDuration(250)
                .withEndAction(() -> editPanel.setVisibility(View.GONE))
                .start();
    }

    // ================= FIRESTORE =================
    private void loadDrivers() {
        db.collection("routes")
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Toast.makeText(this, error.getMessage(),
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    list.clear();
                    int active = 0, inactive = 0;
                    for (DocumentSnapshot doc : value.getDocuments()) {
                        String status = doc.getString("status");
                        if ("ACTIVE".equals(status))
                            active++;
                        else
                            inactive++;
                        list.add(doc);
                    }
                    tvCount.setText(String.valueOf(list.size()));
                    tvStatus.setText(active + " active • " + inactive + " inactive");
                    adapter.notifyDataSetChanged();
                });
    }
}