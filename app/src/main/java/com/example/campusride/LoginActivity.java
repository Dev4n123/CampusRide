package com.example.campusride;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private EditText etLoginUser, etLoginPassword;
    private Button btnLogin;
    private TextView tvRegister;

    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        dbHelper = new DatabaseHelper(this);

        etLoginUser = findViewById(R.id.etLoginUser);
        etLoginPassword = findViewById(R.id.etLoginPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegister = findViewById(R.id.tvRegister);

        btnLogin.setOnClickListener(v -> loginUser());

        tvRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class))
        );
    }

    private void loginUser() {

        String email = etLoginUser.getText().toString().trim();
        String password = etLoginPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this,
                    "Please enter email and password",
                    Toast.LENGTH_LONG).show();
            return;
        }

        Cursor cursor = dbHelper.loginUser(email, password);

        if (cursor != null && cursor.moveToFirst()) {

            // 🔹 FETCH USER DETAILS
            String role = cursor.getString(
                    cursor.getColumnIndexOrThrow("role")
            ).trim().toUpperCase();

            String name = cursor.getString(
                    cursor.getColumnIndexOrThrow("username")
            );

            String userEmail = cursor.getString(
                    cursor.getColumnIndexOrThrow("email")
            );

            cursor.close();

            Intent intent;

            switch (role) {

                case "STUDENT":
                    intent = new Intent(this, StudentDashboardActivity.class);
                    break;

                case "STAFF":
                    intent = new Intent(this, StaffDashboardActivity.class);
                    break;

                case "BUSINCHARGE":
                case "BUS_IN_CHARGE":
                case "BUS INCHARGE":
                    intent = new Intent(this, BusInChargeDashboardActivity.class);
                    break;

                case "ADMIN":
                    intent = new Intent(this, AdminDashboardActivity.class);
                    break;

                default:
                    Toast.makeText(this,
                            "Invalid role: " + role,
                            Toast.LENGTH_LONG).show();
                    return;
            }

            // ✅ PASS DATA FOR DYNAMIC HEADER
            intent.putExtra("staff_name", name);
            intent.putExtra("staff_email", userEmail);

            startActivity(intent);
            finish();

        } else {
            Toast.makeText(this,
                    "Invalid email or password",
                    Toast.LENGTH_LONG).show();
        }
    }
}
