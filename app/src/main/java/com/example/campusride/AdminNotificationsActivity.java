package com.example.campusride;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AdminNotificationsActivity extends BaseAdminActivity {

    private TextView tabView, tabSend, tvRecentCount;
    private LinearLayout layoutViewNotifications, llEmptyView;
    private View layoutSendNotification;
    private RecyclerView rvAdminNotifications;

    private LinearLayout typeInfo, typeWarning, typeSuccess;
    private String selectedType = "INFO";

    private EditText etTitle, etMessage;
    private MaterialButton btnSendNotification;

    // Targets
    private LinearLayout targetAllStudents, targetInCharges, targetSpecificBus, targetIndividual, targetUnpaid;
    private CheckBox cbAllStudents, cbInCharges, cbSpecificBus, cbIndividual, cbUnpaid;
    private TextView tvAllStudentsCount;

    // Specific Bus Spinners
    private LinearLayout layoutBusSelection;
    private Spinner spinnerBuses, spinnerStops;
    private List<String> busList = new ArrayList<>();
    private List<String> currentStopList = new ArrayList<>();

    // Individual
    private LinearLayout layoutStudentSelection;
    private EditText etStudentSearch;
    private Spinner spinnerDeptFilter, spinnerYearFilter;
    private RecyclerView rvStudentSelection;
    private StudentSelectionAdapter studentSelectionAdapter;

    private List<UserProfile> allStudents = new ArrayList<>();
    private List<UserProfile> filteredStudents = new ArrayList<>();

    private FirebaseFirestore db;
    private NotificationsAdapter adapter;
    private List<NotificationModel> mySentNotifications = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_admin_notifications);
        setToolbarTitle("Admin Notifications");
        highlightMenu(navNotifications);
        db = FirebaseFirestore.getInstance();

        bindViews();
        setupTabs();
        setupTypeSelector();
        setupTargetToggles();
        loadAllStudentsIntoCache();
        loadBusList();
        loadSentNotifications();
    }

    private void bindViews() {
        tabView = findViewById(R.id.tabView);
        tabSend = findViewById(R.id.tabSend);
        tvRecentCount = findViewById(R.id.tvRecentCount);
        layoutViewNotifications = findViewById(R.id.layoutViewNotifications);
        layoutSendNotification = findViewById(R.id.layoutSendNotification);
        llEmptyView = findViewById(R.id.llEmptyView);
        rvAdminNotifications = findViewById(R.id.rvAdminNotifications);

        typeInfo = findViewById(R.id.typeInfo);
        typeWarning = findViewById(R.id.typeWarning);
        typeSuccess = findViewById(R.id.typeSuccess);

        etTitle = findViewById(R.id.etTitle);
        etMessage = findViewById(R.id.etMessage);
        btnSendNotification = findViewById(R.id.btnSendNotification);

        targetAllStudents = findViewById(R.id.targetAllStudents);
        targetInCharges = findViewById(R.id.targetInCharges);
        targetSpecificBus = findViewById(R.id.targetSpecificBus);
        targetIndividual = findViewById(R.id.targetIndividual);
        targetUnpaid = findViewById(R.id.targetUnpaid);

        cbAllStudents = findViewById(R.id.cbAllStudents);
        cbInCharges = findViewById(R.id.cbInCharges);
        cbSpecificBus = findViewById(R.id.cbSpecificBus);
        cbIndividual = findViewById(R.id.cbIndividual);
        cbUnpaid = findViewById(R.id.cbUnpaid);

        tvAllStudentsCount = findViewById(R.id.tvAllStudentsCount);

        layoutBusSelection = findViewById(R.id.layoutBusSelection);
        spinnerBuses = findViewById(R.id.spinnerBuses);
        spinnerStops = findViewById(R.id.spinnerStops);

        layoutStudentSelection = findViewById(R.id.layoutStudentSelection);
        etStudentSearch = findViewById(R.id.etStudentSearch);
        spinnerDeptFilter = findViewById(R.id.spinnerDeptFilter);
        spinnerYearFilter = findViewById(R.id.spinnerYearFilter);
        rvStudentSelection = findViewById(R.id.rvStudentSelection);

        rvStudentSelection.setLayoutManager(new LinearLayoutManager(this));
        studentSelectionAdapter = new StudentSelectionAdapter(filteredStudents);
        rvStudentSelection.setAdapter(studentSelectionAdapter);

        rvAdminNotifications.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationsAdapter(this, mySentNotifications);
        rvAdminNotifications.setAdapter(adapter);

        btnSendNotification.setOnClickListener(v -> sendNotifications());

        // Count all students for display
        db.collection("users").whereEqualTo("role", "Student").get().addOnSuccessListener(snap -> {
            tvAllStudentsCount.setText(snap.size() + " STUDENTS");
        });
    }

    private void setupTabs() {
        tabView.setOnClickListener(v -> {
            tabView.setBackgroundResource(R.drawable.bg_tab_selected);
            tabView.setTextColor(Color.WHITE);
            tabSend.setBackgroundResource(android.R.color.transparent);
            tabSend.setTextColor(Color.parseColor("#555555"));

            layoutViewNotifications.setVisibility(View.VISIBLE);
            layoutSendNotification.setVisibility(View.GONE);
        });

        tabSend.setOnClickListener(v -> {
            tabSend.setBackgroundResource(R.drawable.bg_tab_selected);
            tabSend.setTextColor(Color.WHITE);
            tabView.setBackgroundResource(android.R.color.transparent);
            tabView.setTextColor(Color.parseColor("#555555"));

            layoutViewNotifications.setVisibility(View.GONE);
            layoutSendNotification.setVisibility(View.VISIBLE);
        });
    }

    private void setupTypeSelector() {
        View.OnClickListener clicker = v -> {
            typeInfo.setBackgroundResource(R.drawable.bg_chip_unselected);
            // findViewById(R.id.tvIconInfo).setVisibility(View.GONE); // using tint
            // instead, simplify just bg string
            typeWarning.setBackgroundResource(R.drawable.bg_chip_unselected);
            typeSuccess.setBackgroundResource(R.drawable.bg_chip_unselected);

            if (v == typeInfo) {
                selectedType = "INFO";
                typeInfo.setBackgroundResource(R.drawable.bg_chip_selected_blue);
            } else if (v == typeWarning) {
                selectedType = "WARNING";
                typeWarning.setBackgroundResource(R.drawable.bg_chip_selected_blue); // Would be great to tint
                                                                                     // dynamically but using bg is fine
            } else if (v == typeSuccess) {
                selectedType = "SUCCESS";
                typeSuccess.setBackgroundResource(R.drawable.bg_chip_selected_blue);
            }
        };

        typeInfo.setOnClickListener(clicker);
        typeWarning.setOnClickListener(clicker);
        typeSuccess.setOnClickListener(clicker);
    }

    private void setupTargetToggles() {
        View.OnClickListener targetClicker = v -> {
            if (v == targetAllStudents || v == cbAllStudents) {
                cbAllStudents.setChecked(!cbAllStudents.isChecked());
                targetAllStudents.setBackgroundResource(
                        cbAllStudents.isChecked() ? R.drawable.button_outline_blue : R.drawable.card_white_rounded);
            } else if (v == targetInCharges || v == cbInCharges) {
                cbInCharges.setChecked(!cbInCharges.isChecked());
                targetInCharges.setBackgroundResource(
                        cbInCharges.isChecked() ? R.drawable.button_outline_blue : R.drawable.card_white_rounded);
            } else if (v == targetSpecificBus || v == cbSpecificBus) {
                cbSpecificBus.setChecked(!cbSpecificBus.isChecked());
                targetSpecificBus.setBackgroundResource(
                        cbSpecificBus.isChecked() ? R.drawable.button_outline_blue : R.drawable.card_white_rounded);
                layoutBusSelection.setVisibility(cbSpecificBus.isChecked() ? View.VISIBLE : View.GONE);
            } else if (v == targetIndividual || v == cbIndividual) {
                cbIndividual.setChecked(!cbIndividual.isChecked());
                targetIndividual.setBackgroundResource(
                        cbIndividual.isChecked() ? R.drawable.button_outline_blue : R.drawable.card_white_rounded);
                layoutStudentSelection.setVisibility(cbIndividual.isChecked() ? View.VISIBLE : View.GONE);
            } else if (v == targetUnpaid || v == cbUnpaid) {
                cbUnpaid.setChecked(!cbUnpaid.isChecked());
                targetUnpaid.setBackgroundResource(
                        cbUnpaid.isChecked() ? R.drawable.button_outline_blue : R.drawable.card_white_rounded);
            }
        };

        targetAllStudents.setOnClickListener(targetClicker);
        cbAllStudents.setOnClickListener(targetClicker);

        targetInCharges.setOnClickListener(targetClicker);
        cbInCharges.setOnClickListener(targetClicker);

        targetSpecificBus.setOnClickListener(targetClicker);
        cbSpecificBus.setOnClickListener(targetClicker);

        targetIndividual.setOnClickListener(targetClicker);
        cbIndividual.setOnClickListener(targetClicker);

        targetUnpaid.setOnClickListener(targetClicker);
        cbUnpaid.setOnClickListener(targetClicker);

        spinnerBuses.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    currentStopList.clear();
                    currentStopList.add("All Stops");
                    ArrayAdapter<String> adapt = new ArrayAdapter<>(AdminNotificationsActivity.this,
                            android.R.layout.simple_spinner_dropdown_item, currentStopList);
                    spinnerStops.setAdapter(adapt);
                    return;
                }
                String selectedBusNumber = busList.get(position);
                loadStopsForBus(selectedBusNumber);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void loadBusList() {
        busList.clear();
        busList.add("Select a bus");

        db.collection("routes").get().addOnSuccessListener(snap -> {
            Set<String> bl = new HashSet<>();
            for (DocumentSnapshot doc : snap) {
                String bn = doc.getString("bus_number");
                if (bn != null && !bn.isEmpty())
                    bl.add(bn);
            }
            busList.addAll(bl);
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                    busList);
            spinnerBuses.setAdapter(adapter);
        });
    }

    private void loadStopsForBus(String busNum) {
        db.collection("routes").whereEqualTo("bus_number", busNum).limit(1).get().addOnSuccessListener(routesSnap -> {
            if (!routesSnap.isEmpty()) {
                String routeId = routesSnap.getDocuments().get(0).getId();
                db.collection("routes").document(routeId).collection("stops").get()
                        .addOnSuccessListener(stopsSnap -> {
                            currentStopList.clear();
                            currentStopList.add("All Stops");

                            List<DocumentSnapshot> stops = new ArrayList<>(stopsSnap.getDocuments());
                            stops.sort((a, b) -> {
                                long o1 = a.contains("stop_order") ? a.getLong("stop_order") : 999;
                                long o2 = b.contains("stop_order") ? b.getLong("stop_order") : 999;
                                return Long.compare(o1, o2);
                            });

                            for (DocumentSnapshot d : stops) {
                                currentStopList.add(d.getString("stop_name"));
                            }
                            ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                                    android.R.layout.simple_spinner_dropdown_item, currentStopList);
                            spinnerStops.setAdapter(adapter);
                        });
            }
        });
    }

    private void loadAllStudentsIntoCache() {
        db.collection("users").whereEqualTo("role", "Student").get().addOnSuccessListener(snap -> {
            allStudents.clear();
            List<String> depts = new ArrayList<>();
            List<String> years = new ArrayList<>();
            depts.add("All Departments");
            years.add("All Years");

            for (DocumentSnapshot doc : snap.getDocuments()) {
                UserProfile p = new UserProfile();
                p.id = doc.getId();
                p.name = doc.getString("username");
                if (p.name == null)
                    p.name = doc.getString("name");
                p.regNo = doc.getString("register_no");
                p.dept = doc.getString("department");
                p.year = doc.getString("year");

                if (p.name != null && p.regNo != null) {
                    allStudents.add(p);
                    if (p.dept != null && !p.dept.isEmpty() && !depts.contains(p.dept))
                        depts.add(p.dept);
                    if (p.year != null && !p.year.isEmpty() && !years.contains(p.year))
                        years.add(p.year);
                }
            }

            // Setup Spinners
            ArrayAdapter<String> deptAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                    depts);
            spinnerDeptFilter.setAdapter(deptAdapter);

            ArrayAdapter<String> yearAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                    years);
            spinnerYearFilter.setAdapter(yearAdapter);

            filterStudentList();

            // Set up listeners for search and filters
            etStudentSearch.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    filterStudentList();
                }

                @Override
                public void afterTextChanged(Editable s) {
                }
            });

            AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                    filterStudentList();
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            };
            spinnerDeptFilter.setOnItemSelectedListener(filterListener);
            spinnerYearFilter.setOnItemSelectedListener(filterListener);
        });
    }

    private void filterStudentList() {
        filteredStudents.clear();
        String query = etStudentSearch.getText().toString().trim().toLowerCase();

        String selDept = "";
        if (spinnerDeptFilter.getSelectedItem() != null) {
            selDept = spinnerDeptFilter.getSelectedItem().toString();
        }

        String selYear = "";
        if (spinnerYearFilter.getSelectedItem() != null) {
            selYear = spinnerYearFilter.getSelectedItem().toString();
        }

        for (UserProfile p : allStudents) {
            boolean matchQuery = query.isEmpty() ||
                    (p.name != null && p.name.toLowerCase().contains(query)) ||
                    (p.regNo != null && p.regNo.toLowerCase().contains(query));

            boolean matchDept = selDept.isEmpty() || selDept.equals("All Departments") ||
                    (p.dept != null && p.dept.equals(selDept));

            boolean matchYear = selYear.isEmpty() || selYear.equals("All Years") ||
                    (p.year != null && p.year.equals(selYear));

            if (matchQuery && matchDept && matchYear) {
                filteredStudents.add(p);
            }
        }

        if (studentSelectionAdapter != null) {
            studentSelectionAdapter.notifyDataSetChanged();
        }
    }

    private void loadSentNotifications() {
        db.collection("system_logs").whereEqualTo("type", "ADMIN_NOTIFICATION")
                .orderBy("timestamp", Query.Direction.DESCENDING).limit(10).addSnapshotListener((snap, e) -> {
                    if (snap != null) {
                        mySentNotifications.clear();
                        for (DocumentSnapshot d : snap.getDocuments()) {
                            NotificationModel nm = new NotificationModel();
                            nm.id = d.getId();
                            nm.title = d.getString("title");
                            nm.message = d.getString("message");
                            nm.type = d.getString("level");
                            Long ts = d.getLong("timestamp");
                            nm.timestamp = ts == null ? 0 : ts;
                            nm.is_read = true; // For adapter styling
                            mySentNotifications.add(nm);
                        }
                        adapter.notifyDataSetChanged();
                        tvRecentCount.setText(String.valueOf(mySentNotifications.size()));

                        if (mySentNotifications.isEmpty()) {
                            rvAdminNotifications.setVisibility(View.GONE);
                            llEmptyView.setVisibility(View.VISIBLE);
                        } else {
                            rvAdminNotifications.setVisibility(View.VISIBLE);
                            llEmptyView.setVisibility(View.GONE);
                        }
                    }
                });
    }

    private void sendNotifications() {
        String title = etTitle.getText().toString().trim();
        String message = etMessage.getText().toString().trim();

        if (title.isEmpty() || message.isEmpty()) {
            Toast.makeText(this, "Title and message are required", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!cbAllStudents.isChecked() && !cbInCharges.isChecked() && !cbSpecificBus.isChecked()
                && !cbIndividual.isChecked() && !cbUnpaid.isChecked()) {
            Toast.makeText(this, "Select at least one target", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSendNotification.setEnabled(false);

        Set<String> finalUserIds = new HashSet<>();

        Runnable onReadyToSend = () -> {
            for (String uid : finalUserIds) {
                NotificationHelper.createNotification(uid, title, message, selectedType);
            }

            // Log it
            java.util.Map<String, Object> log = new java.util.HashMap<>();
            log.put("type", "ADMIN_NOTIFICATION");
            log.put("title", title);
            log.put("message", message);
            log.put("level", selectedType);
            log.put("timestamp", System.currentTimeMillis());
            db.collection("system_logs").add(log);

            runOnUiThread(() -> {
                btnSendNotification.setEnabled(true);
                etTitle.setText("");
                etMessage.setText("");
                Toast.makeText(AdminNotificationsActivity.this, "Sent to " + finalUserIds.size() + " users!",
                        Toast.LENGTH_LONG).show();
                tabView.performClick();
            });
        };

        // We run multiple queries. To simplify, we keep track using an AtomicInteger or
        // similar.
        final int taskCount = (cbAllStudents.isChecked() ? 1 : 0)
                + (cbInCharges.isChecked() ? 1 : 0)
                + (cbSpecificBus.isChecked() ? 1 : 0)
                + (cbIndividual.isChecked() ? 1 : 0)
                + (cbUnpaid.isChecked() ? 1 : 0);

        final int[] completedTasks = { 0 };

        Runnable taskDone = () -> {
            completedTasks[0]++;
            if (completedTasks[0] >= taskCount) {
                onReadyToSend.run();
            }
        };

        if (cbIndividual.isChecked()) {
            for (UserProfile p : allStudents) {
                if (p.isSelected) {
                    finalUserIds.add(p.id);
                }
            }
            taskDone.run();
        }

        if (cbAllStudents.isChecked()) {
            db.collection("users").whereEqualTo("role", "Student").get().addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    for (DocumentSnapshot d : task.getResult())
                        finalUserIds.add(d.getId());
                }
                taskDone.run();
            });
        }

        if (cbInCharges.isChecked()) {
            db.collection("users").whereEqualTo("role", "Driver").get().addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    for (DocumentSnapshot d : task.getResult())
                        finalUserIds.add(d.getId());
                }
                taskDone.run();
            });
        }

        if (cbSpecificBus.isChecked()) {
            String bN = spinnerBuses.getSelectedItem().toString();
            if (bN.equals("Select a bus")) {
                taskDone.run();
            } else {
                String st = spinnerStops.getSelectedItem().toString();
                Query q = db.collection("bus_assignments").whereEqualTo("bus_number", bN).whereEqualTo("status",
                        "ACTIVE");
                if (!st.equals("All Stops")) {
                    q = q.whereEqualTo("selected_stop", st);
                }
                q.get().addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        for (DocumentSnapshot d : task.getResult())
                            finalUserIds.add(d.getString("student_id"));
                    }
                    taskDone.run();
                });
            }
        }

        if (cbUnpaid.isChecked()) {
            db.collection("bus_assignments").whereEqualTo("status", "ACTIVE").get().addOnSuccessListener(assigns -> {
                db.collection("payments").whereEqualTo("status", "PAID").get().addOnSuccessListener(pays -> {
                    Set<String> paidIds = new HashSet<>();
                    for (DocumentSnapshot p : pays)
                        paidIds.add(p.getString("student_id"));

                    for (DocumentSnapshot a : assigns) {
                        String student_id = a.getString("student_id");
                        if (student_id != null && !paidIds.contains(student_id)) {
                            finalUserIds.add(student_id);
                        }
                    }
                    taskDone.run();
                }).addOnFailureListener(e -> taskDone.run());
            }).addOnFailureListener(e -> taskDone.run());
        }
    }

    private static class UserProfile {
        String id, name, regNo, dept, year;
        boolean isSelected = false;
    }

    private class StudentSelectionAdapter extends RecyclerView.Adapter<StudentSelectionAdapter.VH> {
        List<UserProfile> list;

        StudentSelectionAdapter(List<UserProfile> list) {
            this.list = list;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(AdminNotificationsActivity.this).inflate(R.layout.item_student_selection,
                    parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            UserProfile p = list.get(position);
            holder.tvName.setText(p.name);

            String deptStr = (p.dept != null && !p.dept.isEmpty()) ? p.dept : "N/A";
            String yearStr = (p.year != null && !p.year.isEmpty()) ? p.year : "N/A";
            holder.tvDetails.setText(p.regNo + " | " + deptStr + " | " + yearStr);

            // Remove listener so it doesn't trigger when we manually set checked state
            holder.cbSelect.setOnCheckedChangeListener(null);
            holder.cbSelect.setChecked(p.isSelected);

            holder.cbSelect.setOnCheckedChangeListener((btn, isChecked) -> p.isSelected = isChecked);
            holder.itemView.setOnClickListener(v -> holder.cbSelect.setChecked(!p.isSelected));
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvDetails;
            CheckBox cbSelect;

            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvName);
                tvDetails = v.findViewById(R.id.tvDetails);
                cbSelect = v.findViewById(R.id.cbSelect);
            }
        }
    }
}
