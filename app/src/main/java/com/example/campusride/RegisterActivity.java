package com.example.campusride;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import androidx.cardview.widget.CardView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText etEmail, etUsername, etPassword, etConfirm;
    private EditText etRegisterNo, etStudentContact, etDriverContact;
    private EditText etParentAddress, etParentStudentRegNo, etParentPhone;
    private Spinner spRole;
    private LinearLayout layoutStudentExtra, layoutDriverExtra, layoutParentExtra;
    private TextView tvLogin;

    private String verifiedStudentId = "";
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        db = FirebaseFirestore.getInstance();

        bindViews();
        setupRoleSpinner();
        setupClickListeners();

        // Load Animations
        Animation slideDown = AnimationUtils.loadAnimation(this, R.anim.slide_down);
        Animation slideUp = AnimationUtils.loadAnimation(this, R.anim.slide_up);

        View welcomeText = findViewById(R.id.tvWelcomeText);
        View registerCard = findViewById(R.id.registerCard);
        View loginLayout = findViewById(R.id.loginLayout);

        // Professional Staggered effect for registration fields
        View roleSel = findViewById(R.id.spRole);
        View emailField = findViewById(R.id.tilEmail);
        View userField = findViewById(R.id.tilUsername);
        View passField = findViewById(R.id.tilPassword);
        View confirmField = findViewById(R.id.tilConfirm);
        View btnReg = findViewById(R.id.btnRegister);

        // Initial states
        roleSel.setAlpha(0f);
        roleSel.setTranslationY(30f);
        emailField.setAlpha(0f);
        emailField.setTranslationY(30f);
        userField.setAlpha(0f);
        userField.setTranslationY(30f);
        passField.setAlpha(0f);
        passField.setTranslationY(30f);
        confirmField.setAlpha(0f);
        confirmField.setTranslationY(30f);
        btnReg.setAlpha(0f);
        btnReg.setTranslationY(30f);

        // Start Header Animations
        welcomeText.startAnimation(slideDown);
        registerCard.startAnimation(slideUp);
        loginLayout.startAnimation(slideUp);

        // Staggered trigger with delay
        roleSel.animate().alpha(1f).translationY(0f).setDuration(400).setStartDelay(500).start();
        emailField.animate().alpha(1f).translationY(0f).setDuration(400).setStartDelay(600).start();
        userField.animate().alpha(1f).translationY(0f).setDuration(400).setStartDelay(700).start();
        passField.animate().alpha(1f).translationY(0f).setDuration(400).setStartDelay(800).start();
        confirmField.animate().alpha(1f).translationY(0f).setDuration(400).setStartDelay(900).start();
        btnReg.animate().alpha(1f).translationY(0f).setDuration(400).setStartDelay(1000).start();
    }

    // ================= VIEW BINDING =================
    private void bindViews() {
        etEmail = findViewById(R.id.etEmail);
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        etConfirm = findViewById(R.id.etConfirm);

        etRegisterNo = findViewById(R.id.etRegisterNo);
        etStudentContact = findViewById(R.id.etContactNo);
        etDriverContact = findViewById(R.id.etDriverContact);

        etParentAddress = findViewById(R.id.etParentAddress);
        etParentStudentRegNo = findViewById(R.id.etParentStudentRegNo);
        etParentPhone = findViewById(R.id.etParentPhone);

        layoutStudentExtra = findViewById(R.id.layoutStudentExtra);
        layoutDriverExtra = findViewById(R.id.layoutDriverExtra);
        layoutParentExtra = findViewById(R.id.layoutParentExtra);

        spRole = findViewById(R.id.spRole);
        tvLogin = findViewById(R.id.tvLogin);

        findViewById(R.id.btnRegister).setOnClickListener(v -> registerUser());
    }

    // ================= ROLE SPINNER =================
    private void setupRoleSpinner() {
        String[] roles = { "Student", "Driver", "Staff", "Admin", "Parent" };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, roles);
        spRole.setAdapter(adapter);

        spRole.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String role = parent.getItemAtPosition(position).toString();

                layoutStudentExtra.setVisibility(View.GONE);
                layoutDriverExtra.setVisibility(View.GONE);
                if (layoutParentExtra != null)
                    layoutParentExtra.setVisibility(View.GONE);

                if (role.equals("Student")) {
                    layoutStudentExtra.setVisibility(View.VISIBLE);
                } else if (role.equals("Driver")) {
                    layoutDriverExtra.setVisibility(View.VISIBLE);
                } else if (role.equals("Parent")) {
                    if (layoutParentExtra != null)
                        layoutParentExtra.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupClickListeners() {
        tvLogin.setOnClickListener(v -> {
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            // Sliding register UP as login slides in from the top to complete the loop
            overridePendingTransition(R.anim.slide_down_enter, R.anim.slide_up_exit);
            finish();
        });
    }

    // ================= REGISTER USER =================
    private void registerUser() {
        String email = etEmail.getText().toString().trim();
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirm = etConfirm.getText().toString().trim();
        String role = spRole.getSelectedItem().toString();

        String registerNo = etRegisterNo.getText().toString().trim();
        String studentContact = etStudentContact.getText().toString().trim();
        String driverContact = etDriverContact.getText().toString().trim();

        // ---------- BASIC VALIDATION ----------
        if (email.isEmpty() || username.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
            toast("All required fields must be filled");
            return;
        }

        // Only enforce saintgits.org for non-parents
        if (!role.equals("Parent") && !email.endsWith("@saintgits.org")) {
            toast("Only @saintgits.org email allowed for staff/students");
            return;
        }

        if (!password.equals(confirm)) {
            toast("Passwords do not match");
            return;
        }

        if (password.length() < 8) {
            toast("Password must be at least 8 characters");
            return;
        }

        // ---------- ROLE BASED VALIDATION ----------
        if (role.equals("Student")) {
            if (registerNo.isEmpty()) {
                toast("Register number required");
                return;
            }
            if (studentContact.length() != 10) {
                toast("Valid 10-digit contact number required");
                return;
            }
        }

        if (role.equals("Driver")) {
            if (driverContact.length() != 10) {
                toast("Valid 10-digit contact number required");
                return;
            }
        }

        if (role.equals("Parent")) {
            String parentRegNo = etParentStudentRegNo.getText().toString().trim();
            String parentPhone = etParentPhone.getText().toString().trim();
            String parentAddr = etParentAddress.getText().toString().trim();

            if (parentRegNo.isEmpty()) {
                toast("Student register number is required");
                return;
            }
            if (parentAddr.isEmpty()) {
                toast("Address is required");
                return;
            }
            if (parentPhone.isEmpty()) {
                toast("Phone number is required");
                return;
            }

            // Validate student reg no before saving
            db.collection("users")
                    .whereEqualTo("role", "Student")
                    .whereEqualTo("register_no", parentRegNo)
                    .get()
                    .addOnSuccessListener(snapshot -> {
                        if (snapshot.isEmpty()) {
                            toast("Student Register Number not found. Please check again.");
                            return;
                        }
                        verifiedStudentId = snapshot.getDocuments().get(0).getId();
                        saveUser(email, username, password, role,
                                registerNo, studentContact, driverContact);
                    })
                    .addOnFailureListener(e -> toast("Error validating student. Try again."));
            return; // wait for async to complete
        }

        saveUser(email, username, password, role, registerNo, studentContact, driverContact);
    }

    // ================= SAVE USER =================
    private void saveUser(String email, String username, String password,
            String role, String registerNo, String studentContact,
            String driverContact) {

        Map<String, Object> user = new HashMap<>();
        user.put("email", email);
        user.put("username", username);
        user.put("password", password);
        user.put("role", role);

        if (role.equals("Student")) {
            user.put("register_no", registerNo);
            user.put("contact_no", studentContact);
        }

        if (role.equals("Driver")) {
            user.put("contact_no", driverContact);
        }

        if (role.equals("Parent")) {
            user.put("address", etParentAddress.getText().toString().trim());
            user.put("phone", etParentPhone.getText().toString().trim());
            user.put("student_reg_no", etParentStudentRegNo.getText().toString().trim());
            user.put("student_id", verifiedStudentId);
        }

        db.collection("users")
                .add(user)
                .addOnSuccessListener(doc -> {
                    if (role.equals("Parent") && verifiedStudentId != null && !verifiedStudentId.isEmpty()) {
                        NotificationHelper.createNotification(verifiedStudentId, "Parent Registered",
                                "A parent account has been successfully registered and linked to your profile.",
                                "SUCCESS");
                    }
                    toast("Registration successful!");
                    startActivity(new Intent(this, LoginActivity.class));
                    finish();
                })
                .addOnFailureListener(e -> toast("Registration failed: " + e.getMessage()));
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}
