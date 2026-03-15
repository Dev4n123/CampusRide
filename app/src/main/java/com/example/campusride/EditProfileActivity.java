package com.example.campusride;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class EditProfileActivity extends BaseStudentActivity {

    EditText etName, etEmail, etPhone, etAddress;
    EditText etEmergencyName, etEmergencyPhone;
    EditText etDepartment, etCourse;
    Spinner spinnerYear, spinnerDuration;
    TextView tvRegisterNo;
    Button btnSave, btnCancel;
    ProgressBar progressBar;

    // Staff fields
    LinearLayout layoutStudentEmergency, layoutStudentAcademic, layoutStaffProfessional;
    EditText etStaffDepartment, etManualDesignation, etStaffStop;
    Spinner spinnerDesignation;

    FirebaseFirestore db;
    String currentRole = "Student";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        inflateContent(R.layout.activity_edit_profile);
        setToolbarTitle("Edit Profile");
        highlightMenu(navProfileSettings);

        if (userId == null) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();

        initializeViews();
        setupSpinners();
        setupActions();
        loadProfileData();
    }

    private void initializeViews() {
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etAddress = findViewById(R.id.etAddress);
        etEmergencyName = findViewById(R.id.etEmergencyName);
        etEmergencyPhone = findViewById(R.id.etEmergencyPhone);
        etDepartment = findViewById(R.id.etDepartment);
        etCourse = findViewById(R.id.etCourse);
        spinnerYear = findViewById(R.id.spinnerYear);
        spinnerDuration = findViewById(R.id.spinnerDuration);
        tvRegisterNo = findViewById(R.id.tvRegisterNo);
        btnSave = findViewById(R.id.btnSave);
        btnCancel = findViewById(R.id.btnCancel);
        progressBar = findViewById(R.id.progressBar);

        // Staff components
        layoutStudentEmergency = findViewById(R.id.layoutStudentEmergency);
        layoutStudentAcademic = findViewById(R.id.layoutStudentAcademic);
        layoutStaffProfessional = findViewById(R.id.layoutStaffProfessional);
        etStaffDepartment = findViewById(R.id.etStaffDepartment);
        etManualDesignation = findViewById(R.id.etManualDesignation);
        etStaffStop = findViewById(R.id.etStaffStop);
        spinnerDesignation = findViewById(R.id.spinnerDesignation);
    }

    private void setupSpinners() {
        String[] years = { "Select Year", "1st Year", "2nd Year", "3rd Year", "4th Year", "5th Year" };
        spinnerYear.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, years));

        String[] durations = { "Select Duration", "2 Years", "3 Years", "4 Years", "5 Years" };
        spinnerDuration.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, durations));

        String[] designations = { "Select Designation", "Assistant Professor", "Associate Professor", "Professor",
                "Other" };
        spinnerDesignation
                .setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, designations));

        spinnerDesignation.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (parent.getItemAtPosition(position).toString().equals("Other")) {
                    etManualDesignation.setVisibility(View.VISIBLE);
                } else {
                    etManualDesignation.setVisibility(View.GONE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupActions() {
        btnCancel.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> validateAndSave());
    }

    private void loadProfileData() {
        showLoading(true);
        db.collection("users").document(userId).get()
                .addOnSuccessListener(doc -> {
                    showLoading(false);
                    if (doc.exists()) {
                        currentRole = doc.getString("role");
                        if (currentRole == null)
                            currentRole = "Student";

                        etName.setText(doc.getString("username"));
                        etEmail.setText(doc.getString("email"));
                        etPhone.setText(doc.getString("contact_no"));
                        etAddress.setText(doc.getString("address"));
                        tvRegisterNo.setText(doc.getString("register_no"));

                        if ("Staff".equalsIgnoreCase(currentRole)) {
                            switchToStaffUI();
                            etStaffDepartment.setText(doc.getString("department"));
                            etStaffStop.setText(doc.getString("stop"));

                            String desig = doc.getString("designation");
                            if (desig != null) {
                                boolean found = false;
                                for (int i = 0; i < spinnerDesignation.getAdapter().getCount(); i++) {
                                    if (spinnerDesignation.getAdapter().getItem(i).toString().equals(desig)) {
                                        spinnerDesignation.setSelection(i);
                                        found = true;
                                        break;
                                    }
                                }
                                if (!found) {
                                    spinnerDesignation.setSelection(4); // "Other"
                                    etManualDesignation.setText(desig);
                                    etManualDesignation.setVisibility(View.VISIBLE);
                                }
                            }
                        } else if ("Student".equalsIgnoreCase(currentRole)) {
                            switchToStudentUI();
                            etEmergencyName.setText(doc.getString("emergency_contact_name"));
                            etEmergencyPhone.setText(doc.getString("emergency_contact"));
                            etDepartment.setText(doc.getString("department"));
                            etCourse.setText(doc.getString("course"));
                            setSpinner(spinnerYear, doc.getString("year"));
                            setSpinner(spinnerDuration, doc.getString("course_duration"));
                        } else {
                            // Hide everything role-specific for Admin/Driver etc
                            layoutStudentEmergency.setVisibility(View.GONE);
                            layoutStudentAcademic.setVisibility(View.GONE);
                            layoutStaffProfessional.setVisibility(View.GONE);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed to load profile", Toast.LENGTH_LONG).show();
                });
    }

    private void setSpinner(Spinner s, String val) {
        if (val == null)
            return;
        ArrayAdapter adapter = (ArrayAdapter) s.getAdapter();
        int pos = adapter.getPosition(val);
        if (pos >= 0)
            s.setSelection(pos);
    }

    private void switchToStaffUI() {
        layoutStudentEmergency.setVisibility(View.GONE);
        layoutStudentAcademic.setVisibility(View.GONE);
        layoutStaffProfessional.setVisibility(View.VISIBLE);
    }

    private void switchToStudentUI() {
        layoutStudentEmergency.setVisibility(View.VISIBLE);
        layoutStudentAcademic.setVisibility(View.VISIBLE);
        layoutStaffProfessional.setVisibility(View.GONE);
    }

    private void validateAndSave() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String address = etAddress.getText().toString().trim();

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty()) {
            Toast.makeText(this, "Name, Email and Phone are required", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> dataMap = new HashMap<>();
        dataMap.put("username", name);
        dataMap.put("email", email);
        dataMap.put("contact_no", phone);
        dataMap.put("address", address);

        if ("Staff".equalsIgnoreCase(currentRole)) {
            String dept = etStaffDepartment.getText().toString().trim();
            String stop = etStaffStop.getText().toString().trim();
            String desig = spinnerDesignation.getSelectedItem().toString();
            if (desig.equals("Other")) {
                desig = etManualDesignation.getText().toString().trim();
            }

            if (dept.isEmpty() || desig.isEmpty() || desig.equals("Select Designation")) {
                Toast.makeText(this, "Please fill all professional details", Toast.LENGTH_SHORT).show();
                return;
            }
            dataMap.put("department", dept);
            dataMap.put("designation", desig);
            dataMap.put("stop", stop);
        } else {
            String eName = etEmergencyName.getText().toString().trim();
            String ePhone = etEmergencyPhone.getText().toString().trim();
            String dept = etDepartment.getText().toString().trim();
            String course = etCourse.getText().toString().trim();
            String year = spinnerYear.getSelectedItem().toString();
            String duration = spinnerDuration.getSelectedItem().toString();

            if (dept.isEmpty() || year.equals("Select Year")) {
                Toast.makeText(this, "Please fill all academic details", Toast.LENGTH_SHORT).show();
                return;
            }
            dataMap.put("emergency_contact_name", eName);
            dataMap.put("emergency_contact", ePhone);
            dataMap.put("department", dept);
            dataMap.put("course", course);
            dataMap.put("year", year);
            dataMap.put("course_duration", duration);
        }

        saveProfile(dataMap);
    }

    private void saveProfile(Map<String, Object> dataMap) {
        showLoading(true);
        db.collection("users").document(userId).update(dataMap)
                .addOnSuccessListener(aVoid -> {
                    showLoading(false);
                    showSuccessBanner("Profile updated successfully");
                    finish();
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void showLoading(boolean show) {
        if (progressBar != null)
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!show);
        btnCancel.setEnabled(!show);
    }
}