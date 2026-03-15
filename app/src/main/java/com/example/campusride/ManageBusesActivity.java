package com.example.campusride;

import android.os.Bundle;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ManageBusesActivity extends BaseAdminActivity {

    // ================= MAIN =================
    private RecyclerView recyclerViewBuses;
    private TextView tvTotalBuses, tvBusStatus;

    // ================= EDIT PANEL =================
    private NestedScrollView editPanel;
    private ImageView btnCloseEdit;
    private TextInputEditText etEditBusNumber, etEditSeats,
            etEditDriver, etEditContact,
            etEditRouteName, etEditSector,
            etEditStartPoint, etEditEndPoint;
    private MaterialButton btnCancelEdit, btnSaveEdit, btnAddStop;
    private RecyclerView recyclerEditStops;

    // ================= DATA =================
    private FirebaseFirestore db;
    private BusAdapter adapter;
    private final List<DocumentSnapshot> busList = new ArrayList<>();

    private DocumentSnapshot currentEditingDoc;
    private EditStopAdapter editStopAdapter;
    private final List<Map<String, Object>> editingStops = new ArrayList<>();
    private boolean hasLoadedStops = false; // Safety flag

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // ✅ Use inflateContent — NO setContentView()
        inflateContent(R.layout.activity_manage_buses);
        setToolbarTitle("Manage Buses");
        highlightMenu(navManageBuses);

        db = FirebaseFirestore.getInstance();

        bindViews();
        // ✅ No setupToolbar() — toolbar is handled by BaseAdminActivity
        setupRecyclerView();
        setupEditPanel();
        loadBusesRealtime();
    }

    // =====================================================
    // VIEW BINDING
    // =====================================================
    private void bindViews() {
        // ✅ No toolbar binding here — base handles it
        recyclerViewBuses = findViewById(R.id.recyclerViewBuses);
        tvTotalBuses = findViewById(R.id.tvTotalBuses);
        tvBusStatus = findViewById(R.id.tvBusStatus);

        editPanel = findViewById(R.id.editPanel);
        btnCloseEdit = findViewById(R.id.btnCloseEdit);

        etEditBusNumber = findViewById(R.id.etEditBusNumber);
        etEditSeats = findViewById(R.id.etEditSeats);
        etEditDriver = findViewById(R.id.etEditDriver);
        etEditContact = findViewById(R.id.etEditContact);
        etEditRouteName = findViewById(R.id.etEditRouteName);
        etEditSector = findViewById(R.id.etEditSector);
        etEditStartPoint = findViewById(R.id.etEditStartPoint);
        etEditEndPoint = findViewById(R.id.etEditEndPoint);

        btnCancelEdit = findViewById(R.id.btnCancelEdit);
        btnSaveEdit = findViewById(R.id.btnSaveEdit);
        btnAddStop = findViewById(R.id.btnAddStop);
        recyclerEditStops = findViewById(R.id.recyclerEditStops);
    }

    // =====================================================
    // BUS LIST
    // =====================================================
    private void setupRecyclerView() {
        recyclerViewBuses.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BusAdapter(this, busList, this::showEditPanel);
        recyclerViewBuses.setAdapter(adapter);
    }

    // =====================================================
    // EDIT PANEL
    // =====================================================
    private void setupEditPanel() {
        btnCancelEdit.setOnClickListener(v -> hideEditPanel());
        btnCloseEdit.setOnClickListener(v -> hideEditPanel());
        btnSaveEdit.setOnClickListener(v -> saveEditedBus());
        btnAddStop.setOnClickListener(v -> addNewStop());

        recyclerEditStops.setLayoutManager(new LinearLayoutManager(this));
        editStopAdapter = new EditStopAdapter(this, editingStops);
        recyclerEditStops.setAdapter(editStopAdapter);
    }

    public void showEditPanel(DocumentSnapshot doc) {
        currentEditingDoc = doc;

        etEditBusNumber.setText(doc.getString("bus_number"));
        etEditSeats.setText(String.valueOf(doc.getLong("total_seats")));
        String dName = doc.getString("driver_name");
        if (dName == null || dName.isEmpty())
            dName = doc.getString("incharge_name");
        etEditDriver.setText(dName);

        String dContact = doc.getString("driver_contact");
        if (dContact == null || dContact.isEmpty())
            dContact = doc.getString("incharge_contact");
        etEditContact.setText(dContact);
        etEditRouteName.setText(doc.getString("route_name"));
        etEditSector.setText(doc.getString("sector"));
        etEditStartPoint.setText(doc.getString("start_point"));
        etEditEndPoint.setText(doc.getString("end_point"));

        hasLoadedStops = false;
        btnSaveEdit.setEnabled(false);
        btnSaveEdit.setText("Loading Stops...");
        loadStopsForEdit(doc.getId());

        editPanel.setVisibility(View.VISIBLE);
        editPanel.setTranslationY(editPanel.getHeight());
        editPanel.animate()
                .translationY(0)
                .setDuration(250)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
    }

    private void hideEditPanel() {
        editPanel.animate()
                .translationY(editPanel.getHeight())
                .setDuration(200)
                .withEndAction(() -> {
                    editPanel.setVisibility(View.GONE);
                    editingStops.clear();
                    currentEditingDoc = null;
                })
                .start();
    }

    // =====================================================
    // STOPS
    // =====================================================
    private void loadStopsForEdit(String routeId) {
        editingStops.clear();
        editStopAdapter.notifyDataSetChanged();

        db.collection("routes")
                .document(routeId)
                .collection("stops")
                .get()
                .addOnSuccessListener(q -> {
                    List<DocumentSnapshot> docs = new ArrayList<>(q.getDocuments());
                    // Sort in-memory to prevent documents with missing stop_order from being
                    // excluded
                    docs.sort((a, b) -> {
                        long o1 = a.contains("stop_order") ? a.getLong("stop_order") : 999;
                        long o2 = b.contains("stop_order") ? b.getLong("stop_order") : 999;
                        return Long.compare(o1, o2);
                    });

                    for (DocumentSnapshot s : docs) {
                        Map<String, Object> data = s.getData();
                        if (data != null) {
                            editingStops.add(new HashMap<>(data));
                        }
                    }
                    hasLoadedStops = true;
                    btnSaveEdit.setEnabled(true);
                    btnSaveEdit.setText("SAVE CHANGES");
                    editStopAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    hasLoadedStops = false; // Safety: didn't load, don't allow save
                    btnSaveEdit.setEnabled(true);
                    btnSaveEdit.setText("SAVE CHANGES");
                    Toast.makeText(this, "Error loading stops. Be careful when saving.", Toast.LENGTH_LONG).show();
                });
    }

    private void addNewStop() {
        Map<String, Object> stop = new HashMap<>();
        stop.put("stop_name", "");
        stop.put("morning_time", "");
        stop.put("evening_time", "");
        stop.put("semester_fee", "0");
        editingStops.add(stop);
        editStopAdapter.notifyItemInserted(editingStops.size() - 1);
        recyclerEditStops.smoothScrollToPosition(editingStops.size() - 1);
    }

    private void saveEditedBus() {
        if (currentEditingDoc == null)
            return;

        Map<String, Object> update = new HashMap<>();
        update.put("bus_number", etEditBusNumber.getText().toString().trim());
        update.put("total_seats", Integer.parseInt(etEditSeats.getText().toString().trim()));
        update.put("driver_name", etEditDriver.getText().toString().trim());
        update.put("driver_contact", etEditContact.getText().toString().trim());
        update.put("route_name", etEditRouteName.getText().toString().trim());
        update.put("sector", etEditSector.getText().toString().trim());
        update.put("start_point", etEditStartPoint.getText().toString().trim());
        update.put("end_point", etEditEndPoint.getText().toString().trim());

        currentEditingDoc.getReference()
                .update(update)
                .addOnSuccessListener(v -> {
                    saveStopsForEdit(currentEditingDoc.getId(), () -> {
                        Toast.makeText(this, "Bus and stops updated successfully",
                                Toast.LENGTH_SHORT).show();
                        hideEditPanel();
                    });
                })
                .addOnFailureListener(e -> {
                    btnSaveEdit.setEnabled(true);
                    btnSaveEdit.setText("SAVE CHANGES");
                    Toast.makeText(this, "Failed to update bus: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void saveStopsForEdit(String routeId, Runnable onComplete) {
        if (!hasLoadedStops && !editingStops.isEmpty()) {
            Toast.makeText(this, "Stops still loading. Please wait.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Take a snapshot/copy of current stops to avoid race conditions
        final List<Map<String, Object>> stopsCopy = new ArrayList<>();
        for (Map<String, Object> s : editingStops) {
            stopsCopy.add(new HashMap<>(s));
        }

        // 1. Get current old stops
        db.collection("routes").document(routeId).collection("stops").get()
                .addOnSuccessListener(querySnapshot -> {

                    // 2. Start a Batch transaction
                    com.google.firebase.firestore.WriteBatch batch = db.batch();

                    // 3. Mark old documents for deletion
                    for (DocumentSnapshot ds : querySnapshot.getDocuments()) {
                        batch.delete(ds.getReference());
                    }

                    // 4. Create new documents in the same batch
                    for (int i = 0; i < stopsCopy.size(); i++) {
                        Map<String, Object> newStop = stopsCopy.get(i);
                        newStop.put("stop_order", i + 1);

                        // Ensure fee is double/number for Firestore
                        Object fee = newStop.get("semester_fee");
                        if (fee != null) {
                            try {
                                newStop.put("semester_fee", Double.parseDouble(fee.toString()));
                            } catch (Exception e) {
                                newStop.put("semester_fee", 0.0);
                            }
                        }

                        // Ensure coords are doubles
                        if (newStop.get("lat") != null) {
                            try {
                                newStop.put("lat", Double.parseDouble(newStop.get("lat").toString()));
                            } catch (Exception e) {
                            }
                        }
                        if (newStop.get("lng") != null) {
                            try {
                                newStop.put("lng", Double.parseDouble(newStop.get("lng").toString()));
                            } catch (Exception e) {
                            }
                        }

                        // Add new stop doc to batch
                        com.google.firebase.firestore.DocumentReference newStopRef = db.collection("routes")
                                .document(routeId).collection("stops").document();
                        batch.set(newStopRef, newStop);
                    }

                    // 5. Commit the entire batch at once
                    batch.commit().addOnSuccessListener(aVoid -> {
                        if (onComplete != null)
                            onComplete.run();
                    }).addOnFailureListener(e -> {
                        btnSaveEdit.setEnabled(true);
                        btnSaveEdit.setText("SAVE CHANGES");
                        Toast.makeText(this, "Batch failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
                })
                .addOnFailureListener(e -> {
                    btnSaveEdit.setEnabled(true);
                    btnSaveEdit.setText("SAVE CHANGES");
                });
    }

    // =====================================================
    // REALTIME BUS LIST
    // =====================================================
    private void loadBusesRealtime() {
        db.collection("routes")
                .addSnapshotListener((value, error) -> {
                    if (value == null)
                        return;
                    busList.clear();
                    int active = 0, inactive = 0;
                    for (DocumentSnapshot d : value.getDocuments()) {
                        String status = d.getString("status");
                        if ("ACTIVE".equals(status))
                            active++;
                        else
                            inactive++;
                        busList.add(d);
                    }
                    tvTotalBuses.setText(String.valueOf(busList.size()));
                    tvBusStatus.setText(active + " active • " + inactive + " inactive");
                    adapter.notifyDataSetChanged();
                });
    }

    @Override
    public void onBackPressed() {
        if (editPanel != null && editPanel.getVisibility() == View.VISIBLE)
            hideEditPanel();
        else
            super.onBackPressed();
    }
}