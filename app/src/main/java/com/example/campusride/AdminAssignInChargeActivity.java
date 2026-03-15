package com.example.campusride;

import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminAssignInChargeActivity extends BaseAdminActivity {

    private Spinner spinnerBuses;
    private RecyclerView rvEligibleStaff, rvCurrentAssignments;
    private TextView tvSummaryCount, tvStaffListTitle, tvStaffCountSub, tvReadyMessage;
    private View layoutAssign, layoutViewAssigned, layoutStaffList, layoutConfirmAssignment, layoutEmpty;
    private com.google.android.material.tabs.TabLayout tabMain;
    private EditText etSearchAssigned;
    private com.google.android.material.button.MaterialButton btnCancelEdit;
    private boolean isEditMode = false;

    private FirebaseFirestore db;
    private List<DocumentSnapshot> allBuses = new ArrayList<>();
    private List<String> filteredBusNumbers = new ArrayList<>();
    private List<DocumentSnapshot> eligibleStaffList = new ArrayList<>();
    private List<DocumentSnapshot> assignedList = new ArrayList<>();
    private List<DocumentSnapshot> filteredAssignedList = new ArrayList<>();

    private StaffAdapter staffAdapter;
    private AssignmentAdapter assignmentAdapter;
    private DocumentSnapshot selectedStaffForAssignment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_admin_assign_in_charge);
        setToolbarTitle("Bus In-Charges");
        highlightMenu(navAssignInCharge);

        db = FirebaseFirestore.getInstance();

        initializeViews();
        setupTabs();
        loadBuses();
        loadAllAssignments();

        String mode = getIntent().getStringExtra("mode");
        if ("VIEW_ASSIGNED".equals(mode)) {
            if (tabMain.getTabCount() > 1) {
                tabMain.getTabAt(1).select();
            }
        }
    }

    private void initializeViews() {
        spinnerBuses = findViewById(R.id.spinnerBuses);
        rvEligibleStaff = findViewById(R.id.rvEligibleStaff);
        rvCurrentAssignments = findViewById(R.id.rvCurrentAssignments);
        tvSummaryCount = findViewById(R.id.tvSummaryCount);
        tvStaffListTitle = findViewById(R.id.tvStaffListTitle);
        tvStaffCountSub = findViewById(R.id.tvStaffCountSub);
        tvReadyMessage = findViewById(R.id.tvReadyMessage);

        layoutAssign = findViewById(R.id.layoutAssign);
        layoutViewAssigned = findViewById(R.id.layoutViewAssigned);
        layoutStaffList = findViewById(R.id.layoutStaffList);
        layoutConfirmAssignment = findViewById(R.id.layoutConfirmAssignment);
        layoutEmpty = findViewById(R.id.layoutEmpty);

        tabMain = findViewById(R.id.tabMain);
        etSearchAssigned = findViewById(R.id.etSearchAssigned);
        btnCancelEdit = findViewById(R.id.btnCancelEdit);

        rvEligibleStaff.setLayoutManager(new LinearLayoutManager(this));
        staffAdapter = new StaffAdapter(eligibleStaffList);
        rvEligibleStaff.setAdapter(staffAdapter);

        rvCurrentAssignments.setLayoutManager(new LinearLayoutManager(this));
        assignmentAdapter = new AssignmentAdapter(filteredAssignedList);
        rvCurrentAssignments.setAdapter(assignmentAdapter);

        findViewById(R.id.btnConfirmAssignment).setOnClickListener(v -> confirmAssignment());
        findViewById(R.id.btnCancelReady).setOnClickListener(v -> hideConfirmationBar());

        btnCancelEdit.setOnClickListener(v -> exitEditMode());

        etSearchAssigned.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterAssignments(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void setupTabs() {
        tabMain.addOnTabSelectedListener(new com.google.android.material.tabs.TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(com.google.android.material.tabs.TabLayout.Tab tab) {
                if (tab.getPosition() == 0) {
                    layoutAssign.setVisibility(View.VISIBLE);
                    layoutViewAssigned.setVisibility(View.GONE);
                } else {
                    layoutAssign.setVisibility(View.GONE);
                    layoutViewAssigned.setVisibility(View.VISIBLE);
                    hideConfirmationBar();
                }
            }

            @Override
            public void onTabUnselected(com.google.android.material.tabs.TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(com.google.android.material.tabs.TabLayout.Tab tab) {
            }
        });
    }

    private void exitEditMode() {
        isEditMode = false;
        btnCancelEdit.setVisibility(View.GONE);
        spinnerBuses.setSelection(0);
        hideConfirmationBar();
    }

    private void loadBuses() {
        db.collection("routes").get().addOnSuccessListener(snapshot -> {
            allBuses.clear();
            allBuses.addAll(snapshot.getDocuments());

            filteredBusNumbers.clear();
            filteredBusNumbers.add("Choose a bus...");
            for (DocumentSnapshot doc : allBuses) {
                String busNum = doc.getString("bus_number");
                if (busNum != null && !filteredBusNumbers.contains(busNum)) {
                    filteredBusNumbers.add(busNum);
                }
            }
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                    filteredBusNumbers);
            spinnerBuses.setAdapter(adapter);

            spinnerBuses.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    if (position > 0) {
                        String busNum = filteredBusNumbers.get(position);
                        loadEligibleStaff(busNum);
                        tvStaffListTitle.setText("Staff Traveling in " + busNum);
                        layoutStaffList.setVisibility(View.VISIBLE);
                    } else {
                        layoutStaffList.setVisibility(View.GONE);
                        hideConfirmationBar();
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });
        });
    }

    private void loadEligibleStaff(String busNum) {
        if (busNum == null || busNum.equals("Choose a bus...")) return;

        eligibleStaffList.clear();
        staffAdapter.notifyDataSetChanged();
        tvStaffCountSub.setText("Loading staff for Bus " + busNum + "...");

        // ── Strategy: query bus_assignments (the authoritative source) ──
        // This covers staff whose user profile may not have bus_number set yet.
        db.collection("bus_assignments")
                .whereEqualTo("status", "ACTIVE")
                .get()
                .addOnSuccessListener(assignSnap -> {
                    // Collect student_ids that are assigned to this bus
                    List<String> staffIdsOnBus = new ArrayList<>();

                    for (DocumentSnapshot doc : assignSnap.getDocuments()) {
                        // Normalize stored bus_number
                        Object busObj = doc.get("bus_number");
                        String assignedBus = normalizeBusNum(busObj);

                        if (busNumsMatch(busNum, assignedBus)) {
                            String sid = doc.getString("student_id");
                            if (sid != null && !sid.isEmpty()) {
                                staffIdsOnBus.add(sid);
                            }
                        }
                    }

                    if (staffIdsOnBus.isEmpty()) {
                        // Fallback: check users collection directly
                        loadEligibleStaffFromUsers(busNum);
                        return;
                    }

                    // Now fetch user docs to confirm role = Staff
                    final int[] pending = {staffIdsOnBus.size()};
                    for (String sid : staffIdsOnBus) {
                        db.collection("users").document(sid).get()
                                .addOnSuccessListener(userDoc -> {
                                    if (userDoc.exists()) {
                                        String role = userDoc.getString("role");
                                        if ("Staff".equalsIgnoreCase(role)) {
                                            eligibleStaffList.add(userDoc);
                                        }
                                    }
                                    pending[0]--;
                                    if (pending[0] <= 0) {
                                        // If still none from assignments, try users collection
                                        if (eligibleStaffList.isEmpty()) {
                                            loadEligibleStaffFromUsers(busNum);
                                        } else {
                                            runOnUiThread(() -> {
                                                staffAdapter.notifyDataSetChanged();
                                                tvStaffCountSub.setText(eligibleStaffList.size()
                                                        + " staff member(s) on Bus " + busNum);
                                            });
                                        }
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    pending[0]--;
                                    if (pending[0] <= 0 && eligibleStaffList.isEmpty()) {
                                        loadEligibleStaffFromUsers(busNum);
                                    }
                                });
                    }
                })
                .addOnFailureListener(e -> loadEligibleStaffFromUsers(busNum));
    }

    /**
     * Fallback: query the users collection directly using client-side
     * bus_number normalization (handles String vs Number type mismatch).
     */
    private void loadEligibleStaffFromUsers(String busNum) {
        db.collection("users")
                .whereEqualTo("role", "Staff")
                .get()
                .addOnSuccessListener(snapshot -> {
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String staffBus = normalizeBusNum(doc.get("bus_number"));
                        if (busNumsMatch(busNum, staffBus)) {
                            // Avoid duplicates
                            boolean alreadyAdded = false;
                            for (DocumentSnapshot existing : eligibleStaffList) {
                                if (existing.getId().equals(doc.getId())) {
                                    alreadyAdded = true;
                                    break;
                                }
                            }
                            if (!alreadyAdded) eligibleStaffList.add(doc);
                        }
                    }
                    runOnUiThread(() -> {
                        staffAdapter.notifyDataSetChanged();
                        if (eligibleStaffList.isEmpty()) {
                            tvStaffCountSub.setText("No staff found for Bus " + busNum);
                        } else {
                            tvStaffCountSub.setText(eligibleStaffList.size()
                                    + " staff member(s) on Bus " + busNum);
                        }
                    });
                })
                .addOnFailureListener(e ->
                        runOnUiThread(() -> tvStaffCountSub.setText("Failed to load staff")));
    }

    /** Normalize a Firestore bus_number field (String or Number) to a plain String. */
    private String normalizeBusNum(Object busObj) {
        if (busObj instanceof String) return ((String) busObj).trim();
        if (busObj instanceof Number) return String.valueOf(((Number) busObj).longValue());
        return null;
    }

    /** Compare two bus number strings — handles numeric and string variants. */
    private boolean busNumsMatch(String a, String b) {
        if (a == null || b == null) return false;
        if (a.trim().equalsIgnoreCase(b.trim())) return true;
        try {
            return Long.parseLong(a.trim()) == Long.parseLong(b.trim());
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void loadAllAssignments() {
        db.collection("bus_incharges")
                .orderBy("assigned_at", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshot, e) -> {
                    if (snapshot != null) {
                        assignedList.clear();
                        assignedList.addAll(snapshot.getDocuments());
                        tvSummaryCount.setText(String.valueOf(assignedList.size()));
                        if (tabMain.getTabCount() > 1) {
                            tabMain.getTabAt(1).setText("View Assigned (" + assignedList.size() + ")");
                        }
                        filterAssignments(etSearchAssigned.getText().toString());
                        if (staffAdapter != null) staffAdapter.notifyDataSetChanged();
                    }
                });
    }

    private void filterAssignments(String query) {
        filteredAssignedList.clear();
        if (query.isEmpty()) {
            filteredAssignedList.addAll(assignedList);
        } else {
            String lowerQuery = query.toLowerCase();
            for (DocumentSnapshot doc : assignedList) {
                String name = doc.getString("staff_name");
                String bus = doc.getString("bus_number");
                String dept = doc.getString("staff_department");
                if ((name != null && name.toLowerCase().contains(lowerQuery)) ||
                        (bus != null && bus.toLowerCase().contains(lowerQuery)) ||
                        (dept != null && dept.toLowerCase().contains(lowerQuery))) {
                    filteredAssignedList.add(doc);
                }
            }
        }
        assignmentAdapter.notifyDataSetChanged();
        layoutEmpty.setVisibility(filteredAssignedList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showStaffDetails(DocumentSnapshot initialDoc) {
        final String staffId = initialDoc.getId();
        
        // Fetch full user document to ensure we have all details (phone, address, etc)
        db.collection("users").document(staffId).get().addOnSuccessListener(userDoc -> {
            DocumentSnapshot actualDoc = userDoc.exists() ? userDoc : initialDoc;
            
            Dialog dialog = new Dialog(this, R.style.BottomSheetDialogTheme);
            dialog.setContentView(R.layout.dialog_staff_details);
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);

            // ── Resolve name ──────────────────────────────────────────────
            String rawName = actualDoc.getString("username");
            if (rawName == null) rawName = actualDoc.getString("name");
            if (rawName == null) rawName = actualDoc.getString("staff_name");
            final String displayName = rawName != null ? rawName : "Unknown Staff";

            String designation = actualDoc.getString("designation");
            if (designation == null) designation = actualDoc.getString("staff_designation");
            if (designation == null) designation = "Staff Member";

            String department = actualDoc.getString("department");
            if (department == null) department = actualDoc.getString("staff_department");
            if (department == null) department = "General";

            // ── Header ────────────────────────────────────────────────────
            setText(dialog, R.id.tvHeaderName, displayName);
            setText(dialog, R.id.tvHeaderRole, designation + " · " + department);

            // Digital ID Card - show name + dept only, hide raw UID
            setText(dialog, R.id.tvDisplayName, displayName);
            setText(dialog, R.id.tvDisplaySector, "Dept: " + department);
            TextView tvDisplayId = dialog.findViewById(R.id.tvDisplayId);
            if (tvDisplayId != null) tvDisplayId.setVisibility(View.GONE);

            // ── Profile avatar ────────────────────────────────────────────
            String profileUrl = actualDoc.getString("profile_image_url");
            if (profileUrl == null) profileUrl = actualDoc.getString("staff_profile");
            ImageView ivAvatar = dialog.findViewById(R.id.ivStaffLargeAvatar);
            if (ivAvatar != null && profileUrl != null && !profileUrl.isEmpty()) {
                com.bumptech.glide.Glide.with(this)
                        .load(profileUrl)
                        .placeholder(R.drawable.ic_profile)
                        .error(R.drawable.ic_profile)
                        .into(ivAvatar);
            }

            // Fetch ID card from bus_requests
            ImageView ivIdCard = dialog.findViewById(R.id.ivIdCardImage);
            db.collection("bus_requests")
                    .whereEqualTo("student_id", staffId)
                    .whereEqualTo("status", "APPROVED")
                    .limit(1)
                    .get()
                    .addOnSuccessListener(reqSnap -> {
                        String url = null;
                        if (!reqSnap.isEmpty()) {
                            DocumentSnapshot req = reqSnap.getDocuments().get(0);
                            url = req.getString("id_card_url");
                            if (url == null) url = req.getString("id_card");
                        }
                        if ((url == null || url.isEmpty()) && actualDoc.getString("id_card_url") != null)
                            url = actualDoc.getString("id_card_url");

                        if (ivIdCard != null) {
                            if (url != null && !url.isEmpty()) {
                                final String finalUrl = url;
                                ivIdCard.setAlpha(1f);
                                com.bumptech.glide.Glide.with(AdminAssignInChargeActivity.this)
                                        .load(finalUrl)
                                        .placeholder(R.drawable.ic_profile)
                                        .error(R.drawable.ic_profile)
                                        .into(ivIdCard);
                                ivIdCard.setOnClickListener(v -> {
                                    Dialog full = new Dialog(AdminAssignInChargeActivity.this,
                                            android.R.style.Theme_Black_NoTitleBar_Fullscreen);
                                    ImageView img = new ImageView(AdminAssignInChargeActivity.this);
                                    img.setScaleType(ImageView.ScaleType.FIT_CENTER);
                                    img.setBackgroundColor(0xFF000000);
                                    com.bumptech.glide.Glide.with(AdminAssignInChargeActivity.this).load(finalUrl).into(img);
                                    full.setContentView(img);
                                    img.setOnClickListener(vv -> full.dismiss());
                                    full.show();
                                });
                            } else {
                                ivIdCard.setImageResource(R.drawable.ic_profile);
                                ivIdCard.setAlpha(0.35f);
                            }
                        }
                    });

            // ── Personal information rows ───────────────────────────────
            String phone = actualDoc.getString("phone");
            if (phone == null) phone = actualDoc.getString("contact_no");
            setupDetailRow(dialog.findViewById(R.id.rowPhone),      "Mobile",       phone);
            setupDetailRow(dialog.findViewById(R.id.rowEmail),      "Email",        actualDoc.getString("email"));
            setupDetailRow(dialog.findViewById(R.id.rowAddress),    "Address",      actualDoc.getString("address"));
            setupDetailRow(dialog.findViewById(R.id.rowDept),       "Department",   department);
            setupDetailRow(dialog.findViewById(R.id.rowDesignation), "Designation", designation);

            // ── Bus & Transport rows ─────────────────────────────────────
            Object busObj = actualDoc.get("bus_number");
            String assignedBus = normalizeBusNum(busObj);
            String spinnerBus = (spinnerBuses.getSelectedItem() != null)
                    ? spinnerBuses.getSelectedItem().toString() : null;
            if (spinnerBus != null && !spinnerBus.equals("Choose a bus...")) {
                assignedBus = spinnerBus;
            }
            if (assignedBus == null || assignedBus.isEmpty()) assignedBus = "N/A";
            final String finalBusNum = assignedBus;

            setupDetailRow(dialog.findViewById(R.id.rowBus),    "Bus Number",    "Bus " + finalBusNum);
            
            // Initial simple fetch for rows that might be in actualDoc
            setupDetailRow(dialog.findViewById(R.id.rowStop),   "Boarding Stop", actualDoc.getString("selected_stop"));
            setupDetailRow(dialog.findViewById(R.id.rowRoute),  "Route",         actualDoc.getString("route_name"));
            setupDetailRow(dialog.findViewById(R.id.rowSector), "Sector",        actualDoc.getString("sector"));
            setupDetailRow(dialog.findViewById(R.id.rowTiming), "Timing",        actualDoc.getString("timing"));

            // Enrich from bus_assignments
            db.collection("bus_assignments")
                    .whereEqualTo("student_id", staffId)
                    .whereEqualTo("status", "ACTIVE")
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snap -> {
                        if (!snap.isEmpty()) {
                            DocumentSnapshot a = snap.getDocuments().get(0);
                            String bn = normalizeBusNum(a.get("bus_number"));
                            String t  = a.getString("timing");
                            if (t == null) t = a.getString("morning_pickup");
                            setupDetailRow(dialog.findViewById(R.id.rowBus),    "Bus Number",    "Bus " + (bn != null ? bn : finalBusNum));
                            setupDetailRow(dialog.findViewById(R.id.rowStop),   "Boarding Stop", a.getString("selected_stop"));
                            setupDetailRow(dialog.findViewById(R.id.rowRoute),  "Route",         a.getString("route_name"));
                            setupDetailRow(dialog.findViewById(R.id.rowSector), "Sector",        a.getString("sector"));
                            setupDetailRow(dialog.findViewById(R.id.rowTiming), "Timing",        t);
                        }
                    });

            // ── Buttons ──────────────────────────────────────────────────
            View btnSelect = dialog.findViewById(R.id.btnSelectStaff);
            View layoutManage = dialog.findViewById(R.id.layoutManageStaff);
            View btnEdit = dialog.findViewById(R.id.btnEditAssigned);
            View btnRemove = dialog.findViewById(R.id.btnRemoveAssigned);

            boolean isAlreadyAssigned = false;
            DocumentSnapshot assignmentDoc = null;
            for (DocumentSnapshot doc : assignedList) {
                if (doc.getId().equals(staffId) || staffId.equals(doc.getString("staff_id"))) {
                    isAlreadyAssigned = true;
                    assignmentDoc = doc;
                    break;
                }
            }

            if (isAlreadyAssigned) {
                btnSelect.setVisibility(View.GONE);
                layoutManage.setVisibility(View.VISIBLE);
                final DocumentSnapshot finalAssignDoc = assignmentDoc;
                btnEdit.setOnClickListener(v -> { dialog.dismiss(); editAssignment(finalAssignDoc); });
                btnRemove.setOnClickListener(v -> { dialog.dismiss(); removeAssignment(finalAssignDoc); });
            } else {
                btnSelect.setVisibility(View.VISIBLE);
                layoutManage.setVisibility(View.GONE);
                btnSelect.setOnClickListener(v -> {
                    selectedStaffForAssignment = actualDoc;
                    tvReadyMessage.setText(displayName + " will be assigned to Bus " + finalBusNum);
                    layoutConfirmAssignment.setVisibility(View.VISIBLE);
                    layoutConfirmAssignment.setAlpha(0);
                    layoutConfirmAssignment.animate().alpha(1).setDuration(300).start();
                    staffAdapter.notifyDataSetChanged();
                    dialog.dismiss();
                });
            }

            dialog.findViewById(R.id.btnCloseDialog).setOnClickListener(v -> dialog.dismiss());
            dialog.show();
        });
    }

    private void editAssignment(DocumentSnapshot d) {
        isEditMode = true;
        btnCancelEdit.setVisibility(View.VISIBLE);
        if (tabMain.getTabCount() > 0)
            tabMain.getTabAt(0).select();

        String bus = d.getString("bus_number");
        for (int i = 0; i < filteredBusNumbers.size(); i++) {
            if (filteredBusNumbers.get(i).equals(bus)) {
                spinnerBuses.setSelection(i);
                break;
            }
        }
        Toast.makeText(this, "Update selection for " + d.getString("staff_name"), Toast.LENGTH_SHORT).show();
    }

    private void removeAssignment(DocumentSnapshot d) {
        new AlertDialog.Builder(this)
                .setTitle("Remove Assignment")
                .setMessage("Revert this staff's Bus In-Charge status?")
                .setPositiveButton("Remove", (dd, w) -> {
                    String busNum = d.getString("bus_number");
                    d.getReference().delete().addOnSuccessListener(aVoid -> {
                        if (busNum != null) {
                            db.collection("routes")
                                    .whereEqualTo("bus_number", busNum)
                                    .get()
                                    .addOnSuccessListener(routeSnap -> {
                                        if (!routeSnap.isEmpty()) {
                                            routeSnap.getDocuments().get(0).getReference()
                                                    .update("bus_incharge", null);
                                        }
                                    });
                        }
                    });
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void setText(Dialog d, int id, String val) {
        TextView tv = d.findViewById(id);
        if (tv != null) tv.setText(val != null && !val.isEmpty() ? val : "N/A");
    }



    private void setupDetailRow(View row, String label, String value) {
        if (row == null)
            return;
        TextView tvLabel = row.findViewById(R.id.tvLabel);
        TextView tvValue = row.findViewById(R.id.tvValue);
        tvLabel.setText(label + ":");
        tvValue.setText(value != null ? value : "N/A");
    }

    private void hideConfirmationBar() {
        selectedStaffForAssignment = null;
        layoutConfirmAssignment.animate().alpha(0).setDuration(200).withEndAction(() -> {
            layoutConfirmAssignment.setVisibility(View.GONE);
            staffAdapter.notifyDataSetChanged();
        }).start();
    }

    private void confirmAssignment() {
        if (selectedStaffForAssignment == null) {
            Toast.makeText(this, "Please select a staff member first", Toast.LENGTH_SHORT).show();
            return;
        }

        Object selectedBus = spinnerBuses.getSelectedItem();
        if (selectedBus == null || selectedBus.toString().equals("Choose a bus...")) {
            Toast.makeText(this, "Please select a bus first", Toast.LENGTH_SHORT).show();
            return;
        }

        final String finalBusNum = selectedBus.toString();
        String rawName = selectedStaffForAssignment.getString("username");
        if (rawName == null)
            rawName = selectedStaffForAssignment.getString("name");
        if (rawName == null)
            rawName = selectedStaffForAssignment.getString("staff_name");
        final String finalName = rawName != null ? rawName : "Unknown Staff";

        String designation = selectedStaffForAssignment.getString("designation");
        if (designation == null)
            designation = selectedStaffForAssignment.getString("staff_designation");

        String department = selectedStaffForAssignment.getString("department");
        if (department == null)
            department = selectedStaffForAssignment.getString("staff_department");

        Map<String, Object> assignment = new HashMap<>();
        assignment.put("staff_id", selectedStaffForAssignment.getId());
        assignment.put("staff_name", finalName);
        assignment.put("staff_designation", designation);
        assignment.put("staff_department", department);
        assignment.put("staff_profile", selectedStaffForAssignment.getString("profile_image_url"));
        assignment.put("bus_number", finalBusNum);
        assignment.put("assigned_at", Timestamp.now());

        db.collection("bus_incharges")
                .document(selectedStaffForAssignment.getId())
                .set(assignment)
                .addOnSuccessListener(aVoid -> {
                    // ✅ Also update the routes collection so students/parents can see it
                    db.collection("routes")
                            .whereEqualTo("bus_number", finalBusNum)
                            .limit(1)
                            .get()
                            .addOnSuccessListener(routeSnap -> {
                                if (!routeSnap.isEmpty()) {
                                    routeSnap.getDocuments().get(0).getReference()
                                            .update("bus_incharge", finalName);
                                }
                            });

                    showTopSuccessBar("Assignment Successful", finalName + " is now In-Charge of Bus " + finalBusNum);
                    exitEditMode();
                    if (tabMain.getTabCount() > 1) {
                        com.google.android.material.tabs.TabLayout.Tab tab = tabMain.getTabAt(1);
                        if (tab != null)
                            tab.select();
                    }
                });
    }

    private class StaffAdapter extends RecyclerView.Adapter<StaffAdapter.VH> {
        private List<DocumentSnapshot> mList;

        StaffAdapter(List<DocumentSnapshot> list) {
            this.mList = list;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_eligible_staff, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int p) {
            DocumentSnapshot d = mList.get(p);

            // Name
            String name = d.getString("username");
            if (name == null) name = d.getString("name");
            h.name.setText(name != null ? name : "Unknown Staff");

            // Designation + Department
            String dept = d.getString("department");
            if (dept == null) dept = d.getString("staff_department");
            h.deptBadge.setText(dept != null ? dept : "STAFF");
            String desig = d.getString("designation");
            if (desig == null) desig = d.getString("staff_designation");
            h.designation.setText(desig != null ? desig + " \u2022 " + dept : "Staff Member");

            // Hide raw UID badge
            h.uid.setVisibility(View.GONE);

            // Bus number — normalize type (may be stored as Number or String)
            String busNum = normalizeBusNum(d.get("bus_number"));
            h.tvBus.setText(busNum != null ? "Bus " + busNum : "Selecting...");

            // Stop — async fetch from bus_assignments (not in user doc)
            h.tvStop.setText("Loading...");
            db.collection("bus_assignments")
                    .whereEqualTo("student_id", d.getId())
                    .whereEqualTo("status", "ACTIVE")
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snap -> {
                        String stop = null;
                        String bn   = null;
                        if (!snap.isEmpty()) {
                            DocumentSnapshot a = snap.getDocuments().get(0);
                            stop = a.getString("selected_stop");
                            bn   = normalizeBusNum(a.get("bus_number"));
                        }
                        // Fallback to user doc fields
                        if (stop == null) stop = d.getString("selected_stop");
                        if (stop == null) stop = d.getString("boarding_stop");
                        if (stop == null) stop = d.getString("stop_name");

                        final String finalStop = stop;
                        final String finalBn   = bn != null ? bn : busNum;
                        h.tvStop.post(() -> h.tvStop.setText(finalStop != null ? finalStop : "Not set"));
                        h.tvBus.post(() -> h.tvBus.setText(finalBn != null ? "Bus " + finalBn : (busNum != null ? "Bus " + busNum : "N/A")));
                    })
                    .addOnFailureListener(e -> h.tvStop.post(() -> h.tvStop.setText("N/A")));

            // Avatar
            String profileUrl = d.getString("profile_image_url");
            if (profileUrl != null && !profileUrl.isEmpty()) {
                com.bumptech.glide.Glide.with(h.itemView.getContext()).load(profileUrl)
                        .placeholder(R.drawable.ic_profile).into(h.avatar);
            } else {
                h.avatar.setImageResource(R.drawable.ic_profile);
            }

            // In-Charge Badge
            boolean isStaffInCharge = false;
            for (DocumentSnapshot assigned : assignedList) {
                if (assigned.getId().equals(d.getId())) {
                    isStaffInCharge = true;
                    break;
                }
            }
            h.inChargeBadge.setVisibility(isStaffInCharge ? View.VISIBLE : View.GONE);

            // Selection highlight
            boolean isSelected = selectedStaffForAssignment != null
                    && selectedStaffForAssignment.getId().equals(d.getId());
            h.check.setVisibility(isSelected ? View.VISIBLE : View.GONE);
            h.card.setStrokeColor(isSelected ? Color.parseColor("#3B82F6") : Color.TRANSPARENT);
            h.card.setStrokeWidth(isSelected ? 6 : 0);

            h.itemView.setOnClickListener(v -> showStaffDetails(d));
        }

        @Override
        public int getItemCount() {
            return mList.size();
        }

        class VH extends RecyclerView.ViewHolder {
            TextView name, designation, uid, deptBadge, tvStop, tvBus, inChargeBadge;
            ImageView check, avatar;
            com.google.android.material.card.MaterialCardView card;

            VH(View v) {
                super(v);
                name = v.findViewById(R.id.tvStaffName);
                designation = v.findViewById(R.id.tvStaffDesignation);
                uid = v.findViewById(R.id.tvStaffUID);
                deptBadge = v.findViewById(R.id.tvStaffDepartmentBadge);
                inChargeBadge = v.findViewById(R.id.tvInChargeBadge);
                tvStop = v.findViewById(R.id.tvCardStop);
                tvBus = v.findViewById(R.id.tvCardBus);
                check = v.findViewById(R.id.ivSelectedCheck);
                avatar = v.findViewById(R.id.ivStaffAvatar);
                card = (com.google.android.material.card.MaterialCardView) v.findViewById(R.id.cardStaff);
            }
        }
    }

    private class AssignmentAdapter extends RecyclerView.Adapter<AssignmentAdapter.VH> {
        private List<DocumentSnapshot> mList;

        AssignmentAdapter(List<DocumentSnapshot> list) {
            this.mList = list;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_assigned_in_charge, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int p) {
            DocumentSnapshot d = mList.get(p);
            h.busNum.setText(d.getString("bus_number"));
            h.staffName.setText(d.getString("staff_name"));
            String sId = d.getString("staff_id");
            if (sId != null) {
                String displayId = sId.length() > 6 ? sId.substring(0, 6).toUpperCase() : sId.toUpperCase();
                h.staffId.setText("STF-" + displayId);
            } else {
                h.staffId.setText("STF-UNKNOWN");
            }
            h.details.setText(d.getString("staff_designation"));

            // Fetch real route name from routes collection
            String busNum = d.getString("bus_number");
            if (busNum != null) {
                db.collection("routes")
                        .whereEqualTo("bus_number", busNum)
                        .limit(1)
                        .get()
                        .addOnSuccessListener(routeSnap -> {
                            if (!routeSnap.isEmpty()) {
                                String route = routeSnap.getDocuments().get(0).getString("route_name");
                                if (route != null) h.routeName.setText(route);
                            }
                        });
            }

            h.btnRemove.setOnClickListener(v -> removeAssignment(d));

            h.btnEdit.setOnClickListener(v -> editAssignment(d));

            h.btnView.setOnClickListener(v -> {
                // Show similar details dialog but for already assigned
                showStaffDetails(d); // Note: d here is from bus_incharges, might need to fetch user doc
            });
        }

        @Override
        public int getItemCount() {
            return mList.size();
        }

        class VH extends RecyclerView.ViewHolder {
            TextView busNum, staffName, staffId, details, routeName;
            View btnEdit, btnRemove, btnView;

            VH(View v) {
                super(v);
                busNum = v.findViewById(R.id.tvBusNum);
                staffName = v.findViewById(R.id.tvAssignedStaffName);
                staffId = v.findViewById(R.id.tvAssignedStaffId);
                details = v.findViewById(R.id.tvAssignedStaffDetails);
                routeName = v.findViewById(R.id.tvRouteName);
                btnEdit = v.findViewById(R.id.btnEditAssignment);
                btnRemove = v.findViewById(R.id.btnRemoveAssignment);
                btnView = v.findViewById(R.id.btnViewDetails);
            }
        }
    }
}
