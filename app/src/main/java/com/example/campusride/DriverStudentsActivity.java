package com.example.campusride;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

public class DriverStudentsActivity extends AppCompatActivity {

    TextView tvTitle, tvStudentCount;
    EditText etSearch;
    RecyclerView rvStudents;
    ProgressBar progressBar;
    LinearLayout llEmpty;

    FirebaseFirestore db;
    String busNumber, routeName, routeDocId, userId;

    final List<StudentItem> allStudents = new ArrayList<>();
    final List<StudentItem> filteredStudents = new ArrayList<>();
    StudentAdapter adapter;

    // Filters
    String selectedYear = "All"; // "All", "1", "2", "3", "4"
    String selectedStop = "All";

    TextView[] yearChips;
    LinearLayout llStopChips;
    String preFilterStop;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driver_students);

        busNumber = getIntent().getStringExtra("BUS_NUMBER");
        routeName = getIntent().getStringExtra("ROUTE_NAME");
        routeDocId = getIntent().getStringExtra("ROUTE_DOC_ID");
        userId = getIntent().getStringExtra("USER_ID");
        preFilterStop = getIntent().getStringExtra("PRE_FILTER_STOP");
        if (preFilterStop != null)
            selectedStop = preFilterStop;

        if (busNumber == null) {
            Toast.makeText(this, "Bus not found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        bindViews();
        loadStudents();
    }

    private void bindViews() {
        tvTitle = findViewById(R.id.tvTitle);
        tvStudentCount = findViewById(R.id.tvStudentCount);
        etSearch = findViewById(R.id.etSearch);
        rvStudents = findViewById(R.id.rvStudents);
        progressBar = findViewById(R.id.progressBar);
        llEmpty = findViewById(R.id.llEmpty);

        if (tvTitle != null)
            tvTitle.setText("Bus " + busNumber + " Students");

        rvStudents.setLayoutManager(new LinearLayoutManager(this));
        adapter = new StudentAdapter(filteredStudents, this::showStudentDetails);
        rvStudents.setAdapter(adapter);

        llStopChips = findViewById(R.id.llStopChips);
        setupFilterChips();

        View btnBack = findViewById(R.id.btnBack);
        if (btnBack != null)
            btnBack.setOnClickListener(v -> finish());

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int i, int i1, int i2) {
            }

            @Override
            public void afterTextChanged(Editable s) {
            }

            @Override
            public void onTextChanged(CharSequence s, int i, int i1, int i2) {
                applyFilters();
            }
        });
    }

    private void setupFilterChips() {
        yearChips = new TextView[] {
                findViewById(R.id.chipAllYears),
                findViewById(R.id.chip1stYear),
                findViewById(R.id.chip2ndYear),
                findViewById(R.id.chip3rdYear),
                findViewById(R.id.chip4thYear)
        };

        for (int i = 0; i < yearChips.length; i++) {
            final int idx = i;
            yearChips[idx].setOnClickListener(v -> {
                selectedYear = (idx == 0) ? "All" : String.valueOf(idx);
                updateChipUI(yearChips, idx);
                applyFilters();
            });
        }

        // ✅ Fetch all stops for the route to show in filter chips
        fetchRouteStops();
    }

    private void fetchRouteStops() {
        if (routeDocId == null || routeDocId.isEmpty())
            return;

        db.collection("routes").document(routeDocId)
                .collection("stops")
                .get()
                .addOnSuccessListener(snap -> {
                    List<DocumentSnapshot> sortedDocs = new ArrayList<>(snap.getDocuments());
                    sortedDocs.sort((a, b) -> {
                        long o1 = a.contains("stop_order") ? a.getLong("stop_order") : 999;
                        long o2 = b.contains("stop_order") ? b.getLong("stop_order") : 999;
                        return Long.compare(o1, o2);
                    });

                    List<String> routeStops = new ArrayList<>();
                    routeStops.add("All");
                    for (DocumentSnapshot doc : sortedDocs) {
                        String name = doc.getString("stop_name");
                        if (name != null)
                            routeStops.add(name);
                    }
                    populateStopChipsFromList(routeStops);
                });
    }

    private void populateStopChipsFromList(List<String> routeStops) {
        if (llStopChips == null)
            return;
        llStopChips.removeAllViews();

        for (String stopName : routeStops) {
            TextView chip = new TextView(this);
            chip.setText(stopName);
            chip.setTextSize(11);
            chip.setPadding(32, 16, 32, 16);
            chip.setGravity(android.view.Gravity.CENTER);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    (int) (32 * getResources().getDisplayMetrics().density));
            params.setMargins(0, 0, 16, 0);
            chip.setLayoutParams(params);

            if (selectedStop.equals(stopName)) {
                chip.setBackgroundResource(R.drawable.bg_chip_selected_blue);
                chip.setTextColor(android.graphics.Color.WHITE);
            } else {
                chip.setBackgroundResource(R.drawable.bg_chip_unselected);
                chip.setTextColor(android.graphics.Color.parseColor("#555555"));
            }

            chip.setOnClickListener(v -> {
                selectedStop = stopName;
                populateStopChipsFromList(routeStops);
                applyFilters();
            });

            llStopChips.addView(chip);
        }
    }

    private void updateChipUI(TextView[] group, int selectedIdx) {
        for (int i = 0; i < group.length; i++) {
            if (i == selectedIdx) {
                group[i].setBackgroundResource(R.drawable.bg_chip_selected_blue);
                group[i].setTextColor(android.graphics.Color.WHITE);
            } else {
                group[i].setBackgroundResource(R.drawable.bg_chip_unselected);
                group[i].setTextColor(android.graphics.Color.parseColor("#555555"));
            }
        }
    }

    // ══════════════════════════════════════════════════════════════════
    // LOAD STUDENTS ON THIS BUS
    // ══════════════════════════════════════════════════════════════════
    private void loadStudents() {
        showLoading(true);

        db.collection("bus_assignments")
                .whereEqualTo("bus_number", busNumber)
                .whereEqualTo("status", "ACTIVE")
                .get()
                .addOnSuccessListener(assignSnap -> {
                    if (assignSnap.isEmpty()) {
                        showLoading(false);
                        showEmpty("No students on Bus " + busNumber);
                        return;
                    }

                    List<DocumentSnapshot> assignments = assignSnap.getDocuments();
                    AtomicInteger pending = new AtomicInteger(assignments.size());
                    allStudents.clear();

                    for (DocumentSnapshot assign : assignments) {
                        String studentId = assign.getString("student_id");
                        String stop = assign.getString("selected_stop");

                        if (studentId == null || studentId.isEmpty()) {
                            if (pending.decrementAndGet() == 0)
                                finishLoading();
                            continue;
                        }

                        db.collection("users").document(studentId).get()
                                .addOnSuccessListener(userDoc -> {
                                    if (userDoc.exists()) {
                                        StudentItem item = new StudentItem();
                                        item.studentId = studentId;
                                        item.name = userDoc.getString("username");
                                        if (item.name == null)
                                            item.name = userDoc.getString("name");
                                        item.registerNo = userDoc.getString("register_no");
                                        item.phone = userDoc.getString("phone");
                                        if (item.phone == null)
                                            item.phone = userDoc.getString("contact_no");
                                        item.profileImage = userDoc.getString("profile_image");
                                        if (item.profileImage == null)
                                            item.profileImage = userDoc.getString("image_url");
                                        if (item.profileImage == null)
                                            item.profileImage = userDoc.getString("profileUrl");
                                        if (item.profileImage == null)
                                            item.profileImage = userDoc.getString("avatar");
                                        item.stop = stop;
                                        item.department = userDoc.getString("department");
                                        item.batch = userDoc.getString("batch");
                                        item.courseDuration = userDoc.getString("course_duration");
                                        item.currentYear = userDoc.getString("current_year");
                                        item.currentSemester = userDoc.getString("current_semester");
                                        item.address = userDoc.getString("address");
                                        item.sector = assign.getString("sector");

                                        // Fetch ID Card from bus_requests
                                        db.collection("bus_requests")
                                                .whereEqualTo("student_id", studentId)
                                                .whereEqualTo("status", "APPROVED")
                                                .limit(1)
                                                .get()
                                                .addOnSuccessListener(reqSnap -> {
                                                    if (!reqSnap.isEmpty()) {
                                                        item.idCardUrl = reqSnap.getDocuments().get(0)
                                                                .getString("id_card_url");
                                                    } else {
                                                        db.collection("bus_requests")
                                                                .whereEqualTo("student_id", studentId)
                                                                .limit(5)
                                                                .get()
                                                                .addOnSuccessListener(anyReqSnap -> {
                                                                    for (DocumentSnapshot d : anyReqSnap
                                                                            .getDocuments()) {
                                                                        String url = d
                                                                                .getString("id_card_url");
                                                                        if (url != null && !url.isEmpty()) {
                                                                            item.idCardUrl = url;
                                                                            break;
                                                                        }
                                                                    }
                                                                });
                                                    }
                                                });

                                        synchronized (allStudents) {
                                            allStudents.add(item);
                                        }
                                    }
                                    if (pending.decrementAndGet() == 0)
                                        runOnUiThread(this::finishLoading);
                                })
                                .addOnFailureListener(e -> {
                                    if (pending.decrementAndGet() == 0)
                                        runOnUiThread(this::finishLoading);
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void finishLoading() {
        showLoading(false);
        applyFilters();
    }

    private void applyFilters() {
        String query = etSearch.getText().toString().trim().toLowerCase();
        filteredStudents.clear();

        for (StudentItem item : allStudents) {
            boolean matchesSearch = query.isEmpty()
                    || contains(item.name, query)
                    || contains(item.registerNo, query)
                    || contains(item.sector, query);
            boolean matchesYear = selectedYear.equals("All")
                    || (item.currentYear != null && item.currentYear.equals(selectedYear));
            boolean matchesStop = selectedStop.equals("All") || (item.stop != null && item.stop.equals(selectedStop));

            if (matchesSearch && matchesYear && matchesStop) {
                filteredStudents.add(item);
            }
        }
        adapter.notifyDataSetChanged();

        int count = filteredStudents.size();
        if (tvStudentCount != null)
            tvStudentCount.setText(count + (count == 1 ? " Student" : " Students"));

        boolean empty = filteredStudents.isEmpty();
        rvStudents.setVisibility(empty ? View.GONE : View.VISIBLE);
        llEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private boolean contains(String field, String query) {
        return field != null && field.toLowerCase().contains(query);
    }

    private void showLoading(boolean show) {
        if (progressBar != null)
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            if (rvStudents != null)
                rvStudents.setVisibility(View.GONE);
            if (llEmpty != null)
                llEmpty.setVisibility(View.GONE);
        }
    }

    private void showEmpty(String msg) {
        if (rvStudents != null)
            rvStudents.setVisibility(View.GONE);
        if (llEmpty != null)
            llEmpty.setVisibility(View.VISIBLE);
        if (tvStudentCount != null)
            tvStudentCount.setText("0 Students");
    }

    // ══════════════════════════════════════════════════════════════════
    // STUDENT BOTTOM SHEET DETAILS
    // ══════════════════════════════════════════════════════════════════
    private void showStudentDetails(StudentItem student) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_incharge_student_details, null);
        dialog.setContentView(view);

        ImageView ivSheetAvatar = view.findViewById(R.id.ivSheetAvatar);
        TextView tvSheetName = view.findViewById(R.id.tvSheetName);
        TextView tvSheetRegNo = view.findViewById(R.id.tvSheetRegNo);
        TextView tvSheetPhone = view.findViewById(R.id.tvSheetPhone);
        TextView tvSheetStop = view.findViewById(R.id.tvSheetStop);
        ImageButton btnCloseSheet = view.findViewById(R.id.btnCloseSheet);
        View btnCallStudent = view.findViewById(R.id.btnCallStudent);

        ImageView ivIdAvatar = view.findViewById(R.id.ivIdAvatar);
        TextView tvIdRegNo = view.findViewById(R.id.tvIdRegNo);
        TextView tvIdBus = view.findViewById(R.id.tvIdBus);
        TextView tvIdStop = view.findViewById(R.id.tvIdStop);
        TextView tvIdExpiry = view.findViewById(R.id.tvIdExpiry);

        // Actual Physical ID Card View
        ImageView ivPhysicalIdCard = view.findViewById(R.id.ivPhysicalIdCard);
        View layoutIdCardUI = view.findViewById(R.id.layoutIdCardUI);

        if (student.idCardUrl != null && !student.idCardUrl.isEmpty()) {
            if (ivPhysicalIdCard != null) {
                ivPhysicalIdCard.setVisibility(View.VISIBLE);
                Glide.with(this).load(student.idCardUrl).into(ivPhysicalIdCard);
                if (layoutIdCardUI != null)
                    layoutIdCardUI.setVisibility(View.GONE);
            }
        } else {
            if (ivPhysicalIdCard != null)
                ivPhysicalIdCard.setVisibility(View.GONE);
            if (layoutIdCardUI != null)
                layoutIdCardUI.setVisibility(View.VISIBLE);
        }

        if (student.profileImage != null && !student.profileImage.isEmpty()) {
            Glide.with(this).load(student.profileImage).placeholder(R.drawable.ic_person).into(ivSheetAvatar);
        } else {
            ivSheetAvatar.setImageResource(R.drawable.ic_person);
        }

        tvSheetName.setText(student.name != null ? student.name : "--");
        tvSheetRegNo.setText("REG NO: " + (student.registerNo != null ? student.registerNo : "--"));
        tvSheetPhone.setText(student.phone != null ? student.phone : "--");
        tvSheetStop.setText("Assigned Stop: " + (student.stop != null ? student.stop : "--"));

        TextView tvSheetDept = view.findViewById(R.id.tvSheetDept);
        TextView tvSheetBatch = view.findViewById(R.id.tvSheetBatch);
        TextView tvSheetDuration = view.findViewById(R.id.tvSheetDuration);
        TextView tvSheetStatus = view.findViewById(R.id.tvSheetStatus);
        TextView tvSheetAddress = view.findViewById(R.id.tvSheetAddress);

        tvSheetDept.setText(student.department != null ? student.department : "--");
        tvSheetBatch.setText(student.batch != null ? student.batch : "--");
        tvSheetDuration.setText(student.courseDuration != null ? student.courseDuration + " Years" : "--");

        String yearStr = (student.currentYear != null && !student.currentYear.equals("All"))
                ? student.currentYear + " Year"
                : "--";
        String semStr = student.currentSemester != null ? student.currentSemester + " Sem" : "--";
        tvSheetStatus.setText(yearStr + ", " + semStr);
        tvSheetAddress.setText("Address: " + (student.address != null ? student.address : "--"));

        TextView tvIdName = view.findViewById(R.id.tvIdName);
        if (tvIdName != null)
            tvIdName.setText(student.name != null ? student.name.toUpperCase() : "STUDENT NAME");
        tvIdRegNo.setText(student.registerNo != null ? student.registerNo : "CS2021001");
        tvIdBus.setText("Bus: " + (busNumber != null ? "BUS-" + busNumber : "--"));
        tvIdStop.setText("Stop: " + (student.stop != null ? student.stop : "--"));
        tvIdExpiry.setText("Validity: " + (student.batch != null ? student.batch : "--"));

        if (student.profileImage != null && !student.profileImage.isEmpty()) {
            Glide.with(this).load(student.profileImage).placeholder(R.drawable.ic_person).into(ivIdAvatar);
        }

        btnCloseSheet.setOnClickListener(v -> dialog.dismiss());
        btnCallStudent.setOnClickListener(v -> {
            if (student.phone != null && !student.phone.isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + student.phone));
                startActivity(intent);
            } else {
                Toast.makeText(this, "Student phone not available", Toast.LENGTH_SHORT).show();
            }
        });

        view.findViewById(R.id.cardCallStudent).setOnClickListener(v -> btnCallStudent.performClick());

        LinearLayout llParentInfo = view.findViewById(R.id.llParentInfo);
        ProgressBar pbParentLoader = view.findViewById(R.id.pbParentLoader);
        TextView tvNoParent = view.findViewById(R.id.tvNoParent);

        TextView tvParentName = view.findViewById(R.id.tvParentName);
        TextView tvParentAddress = view.findViewById(R.id.tvParentAddress);
        TextView tvEmergencyContact = view.findViewById(R.id.tvEmergencyContact);
        TextView tvParentEmail = view.findViewById(R.id.tvParentEmail);
        View btnCallEmergency = view.findViewById(R.id.btnCallEmergency);
        View btnEmailParent = view.findViewById(R.id.btnEmailParent);

        llParentInfo.setVisibility(View.GONE);
        tvNoParent.setVisibility(View.GONE);
        pbParentLoader.setVisibility(View.VISIBLE);

        fetchParentDetails(student.studentId, view, llParentInfo, pbParentLoader, tvNoParent,
                tvParentName, tvParentAddress, tvEmergencyContact, tvParentEmail, btnCallEmergency, btnEmailParent);

        dialog.show();
    }

    private void fetchParentDetails(String studentId, View dialogView,
            LinearLayout llParentInfo, ProgressBar pbLoader, TextView tvNoParent,
            TextView tvName, TextView tvAddress, TextView tvPhone, TextView tvEmail,
            View btnCall, View btnEmail) {

        db.collection("users")
                .whereEqualTo("role", "Parent")
                .whereEqualTo("student_id", studentId)
                .limit(1)
                .get()
                .addOnSuccessListener(snap -> {
                    pbLoader.setVisibility(View.GONE);
                    if (snap != null && !snap.isEmpty()) {
                        DocumentSnapshot doc = snap.getDocuments().get(0);
                        llParentInfo.setVisibility(View.VISIBLE);

                        String name = doc.getString("username");
                        if (name == null || name.isEmpty())
                            name = doc.getString("name");
                        String address = doc.getString("address");
                        String phone = doc.getString("phone");
                        if (phone == null || phone.isEmpty())
                            phone = doc.getString("contact_no");
                        String email = doc.getString("email");

                        tvName.setText(name != null ? name : "--");
                        tvAddress.setText(address != null ? address : "--");
                        tvPhone.setText(phone != null ? phone : "--");
                        tvEmail.setText(email != null ? email : "--");

                        final String finalPhone = phone;
                        View.OnClickListener callParentListener = v -> {
                            if (finalPhone != null && !finalPhone.isEmpty()) {
                                Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + finalPhone));
                                startActivity(intent);
                            } else {
                                Toast.makeText(DriverStudentsActivity.this, "Emergency contact not available",
                                        Toast.LENGTH_SHORT).show();
                            }
                        };
                        btnCall.setOnClickListener(callParentListener);
                        dialogView.findViewById(R.id.cardCallParent).setOnClickListener(callParentListener);

                        final String finalEmail = email;
                        btnEmail.setOnClickListener(v -> {
                            if (finalEmail != null && !finalEmail.isEmpty()) {
                                Intent intent = new Intent(Intent.ACTION_SENDTO);
                                intent.setData(Uri.parse("mailto:" + finalEmail));
                                startActivity(intent);
                            } else {
                                Toast.makeText(this, "Parent email not available", Toast.LENGTH_SHORT).show();
                            }
                        });

                    } else {
                        tvNoParent.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> {
                    pbLoader.setVisibility(View.GONE);
                    tvNoParent.setVisibility(View.VISIBLE);
                    tvNoParent.setText("Failed to load parent details.");
                });
    }

    static class StudentItem {
        String studentId, name, registerNo, phone, stop, profileImage, sector, idCardUrl;
        String department, batch, courseDuration, currentYear, currentSemester, address;
    }

    interface OnStudentClickListener {
        void onClick(StudentItem item);
    }

    static class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.VH> {
        List<StudentItem> list;
        OnStudentClickListener listener;

        StudentAdapter(List<StudentItem> list, OnStudentClickListener listener) {
            this.list = list;
            this.listener = listener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_driver_student, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            StudentItem s = list.get(pos);
            h.tvName.setText(s.name != null ? s.name : "--");
            h.tvRegNo.setText("REG: " + (s.registerNo != null ? s.registerNo : "--"));
            h.tvPhone.setText(s.phone != null ? s.phone : "--");
            h.tvStop.setText(s.stop != null ? s.stop : "--");
            h.tvSectorBadge.setText("Sector: " + (s.sector != null ? s.sector : "--"));

            if (s.profileImage != null && !s.profileImage.isEmpty()) {
                Glide.with(h.itemView.getContext()).load(s.profileImage).placeholder(R.drawable.ic_person)
                        .into(h.ivAvatar);
            } else {
                h.ivAvatar.setImageResource(R.drawable.ic_person);
            }

            String yearStr = (s.currentYear != null && !s.currentYear.equals("All")) ? s.currentYear + " Year" : "--";
            h.tvYearMajor.setText(yearStr);

            h.itemView.setOnClickListener(v -> {
                if (listener != null)
                    listener.onClick(s);
            });
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvRegNo, tvPhone, tvStop, tvYearMajor, tvSectorBadge;
            ImageView ivAvatar;

            VH(@NonNull View v) {
                super(v);
                tvName = v.findViewById(R.id.tvName);
                tvRegNo = v.findViewById(R.id.tvRegNo);
                tvPhone = v.findViewById(R.id.tvPhone);
                tvStop = v.findViewById(R.id.tvStop);
                tvYearMajor = v.findViewById(R.id.tvYearMajor);
                tvSectorBadge = v.findViewById(R.id.tvSectorBadge);
                ivAvatar = v.findViewById(R.id.ivAvatar);
            }
        }
    }
}
