package com.example.campusride;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.View;
import androidx.cardview.widget.CardView;

import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private EditText etLoginUser, etLoginPassword;
    private Button btnLogin;
    private TextView tvRegister, tvWelcome;
    private CardView logoCard, loginCard;
    private View registerLayout;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        db = FirebaseFirestore.getInstance();

        logoCard = findViewById(R.id.logoCard);
        loginCard = findViewById(R.id.loginCard);
        registerLayout = findViewById(R.id.registerLayout);

        etLoginUser = findViewById(R.id.etLoginUser);
        etLoginPassword = findViewById(R.id.etLoginPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegister = findViewById(R.id.tvRegister);
        tvWelcome = findViewById(R.id.tvWelcomeText);

        View tilUser = findViewById(R.id.tilLoginUser);
        View tilPass = findViewById(R.id.tilLoginPassword);
        View btnLoginView = findViewById(R.id.btnLogin);
        View tvForgot = findViewById(R.id.tvForgotPassword);
        tvRegister = findViewById(R.id.tvRegister);

        // Set initial states for individual field animations
        tilUser.setAlpha(0f);
        tilUser.setTranslationY(40f);
        tilPass.setAlpha(0f);
        tilPass.setTranslationY(40f);
        btnLoginView.setAlpha(0f);
        btnLoginView.setTranslationY(40f);
        tvForgot.setAlpha(0f);
        tvForgot.setTranslationY(40f);

        // Load Header Animations
        Animation slideDown = AnimationUtils.loadAnimation(this, R.anim.slide_down);
        Animation slideUp = AnimationUtils.loadAnimation(this, R.anim.slide_up);

        // Start Animations
        logoCard.startAnimation(slideDown);
        tvWelcome.startAnimation(slideDown);
        loginCard.startAnimation(slideUp);
        registerLayout.startAnimation(slideUp);

        // Staggered field entrance WOW effect
        tilUser.animate().alpha(1f).translationY(0f).setDuration(500).setStartDelay(500).start();
        tilPass.animate().alpha(1f).translationY(0f).setDuration(500).setStartDelay(650).start();
        tvForgot.animate().alpha(1f).translationY(0f).setDuration(500).setStartDelay(750).start();
        btnLoginView.animate().alpha(1f).translationY(0f).setDuration(500).setStartDelay(850).start();

        btnLogin.setOnClickListener(v -> loginUser());

        tvRegister.setOnClickListener(v -> {
            Intent intent = new Intent(this, RegisterActivity.class);
            startActivity(intent);
            // Continues the animation "flow" by sliding login out down as register slides
            // in
            overridePendingTransition(R.anim.slide_down_enter, R.anim.slide_down_exit);
        });
    }

    private void loginUser() {
        String email = etLoginUser.getText().toString().trim();
        String password = etLoginPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter email and password", Toast.LENGTH_LONG).show();
            return;
        }

        db.collection("users")
                .whereEqualTo("email", email)
                .whereEqualTo("password", password)
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (snapshot.isEmpty()) {
                        Toast.makeText(this, "Invalid email or password", Toast.LENGTH_LONG).show();
                        return;
                    }

                    String userId = snapshot.getDocuments().get(0).getId();
                    String role = snapshot.getDocuments().get(0).getString("role");

                    if (role == null) {
                        Toast.makeText(this, "Role not found", Toast.LENGTH_LONG).show();
                        return;
                    }

                    role = role.trim().toUpperCase();
                    Intent intent;

                    switch (role) {
                        case "STUDENT":
                            intent = new Intent(this, StudentDashboardActivity.class);
                            break;

                        case "STAFF":
                            intent = new Intent(this, StudentDashboardActivity.class);
                            break;

                        case "PARENT": // ✅ THIS WAS MISSING
                            intent = new Intent(this, ParentDashboardActivity.class);
                            break;

                        case "DRIVER":
                            intent = new Intent(this, DriverDashboardActivity.class);
                            break;

                        case "ADMIN":
                            intent = new Intent(this, AdminDashboardActivity.class);
                            break;

                        default:
                            Toast.makeText(this, "Unknown role: " + role, Toast.LENGTH_LONG).show();
                            return;
                    }

                    intent.putExtra("USER_ID", userId);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(
                        e -> Toast.makeText(this, "Login failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
}