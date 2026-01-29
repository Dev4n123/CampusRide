package com.example.campusride;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class RegisterActivity extends AppCompatActivity {

    EditText etEmail, etUsername, etPassword, etConfirm;
    EditText etRegisterNo, etContactNo;
    Spinner spRole;
    LinearLayout layoutStudentExtra;
    Button btnRegister;
    TextView tvLogin;

    DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // ================= INIT DB =================
        dbHelper = new DatabaseHelper(this);

        // ================= VIEW BINDING =================
        etEmail = findViewById(R.id.etEmail);
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        etConfirm = findViewById(R.id.etConfirm);
        etRegisterNo = findViewById(R.id.etRegisterNo);
        etContactNo = findViewById(R.id.etContactNo);
        spRole = findViewById(R.id.spRole);
        layoutStudentExtra = findViewById(R.id.layoutStudentExtra);
        btnRegister = findViewById(R.id.btnRegister);
        tvLogin = findViewById(R.id.tvLogin);

        // ================= ROLE SPINNER =================
        String[] roles = {"Student", "Staff", "BusInCharge", "Admin"};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                roles
        );
        spRole.setAdapter(adapter);

        spRole.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String role = parent.getItemAtPosition(position).toString();
                layoutStudentExtra.setVisibility(
                        role.equals("Student") ? View.VISIBLE : View.GONE
                );
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // ================= REGISTER BUTTON =================
        btnRegister.setOnClickListener(v -> registerUser());

        // ================= LOGIN LINK =================
        tvLogin.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    // =====================================================
    // REGISTER USER LOGIC
    // =====================================================
    private void registerUser() {

        String email = etEmail.getText().toString().trim();
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirm = etConfirm.getText().toString().trim();
        String role = spRole.getSelectedItem().toString();
        String registerNo = etRegisterNo.getText().toString().trim();
        String contactNo = etContactNo.getText().toString().trim();

        // ================= VALIDATIONS =================
        if (email.isEmpty() || username.isEmpty()
                || password.isEmpty() || confirm.isEmpty()) {
            toast("All fields are required");
            return;
        }

        if (!email.endsWith("@saintgits.org")) {
            toast("Only @saintgits.org email allowed");
            return;
        }

        if (!password.equals(confirm)) {
            toast("Passwords do not match");
            return;
        }

        if (password.length() < 6) {
            toast("Password must be at least 6 characters");
            return;
        }

        if (role.equals("Student")) {
            if (registerNo.isEmpty() || contactNo.isEmpty()) {
                toast("Register number and contact number required for students");
                return;
            }

            if (contactNo.length() != 10) {
                toast("Enter a valid 10-digit contact number");
                return;
            }
        }

        // ================= DUPLICATE EMAIL CHECK =================
        if (dbHelper.emailExists(email)) {
            toast("Email already registered");
            return;
        }

        // ================= SAVE USER =================
        boolean success = dbHelper.registerUser(
                email,
                username,
                password,
                role,
                registerNo,
                contactNo
        );

        if (success) {
            toast("Registration successful");
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        } else {
            toast("Registration failed");
        }
    }

    // ================= TOAST HELPER =================
    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}
