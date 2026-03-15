package com.example.campusride;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.example.campusride.R;

public class HelpSupportActivity extends BaseStudentActivity {

    Button btnEmailAdmin;

    private static final String ADMIN_EMAIL = "demoemail325@gmail.com";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_help_support);

        // ✅ CRITICAL: Set toolbar title and highlight menu
        setToolbarTitle("Help & Support");
        highlightMenu(navHelpSupport);

        // ✅ Check userId like other activities do
        if (userId == null) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        initializeViews();
        setupFAQToggles();
        setupEmailButton();
    }

    private void initializeViews() {
        btnEmailAdmin = findViewById(R.id.btnEmailAdmin);
    }

    private void setupFAQToggles() {
        setupToggle(R.id.q1Header, R.id.q1Body);
        setupToggle(R.id.q2Header, R.id.q2Body);
        setupToggle(R.id.q3Header, R.id.q3Body);
        setupToggle(R.id.q4Header, R.id.q4Body);
        setupToggle(R.id.q5Header, R.id.q5Body);
        setupToggle(R.id.q6Header, R.id.q6Body);
        setupToggle(R.id.q7Header, R.id.q7Body);
        setupToggle(R.id.q8Header, R.id.q8Body);
    }

    private void setupToggle(int headerId, int bodyId) {
        View header = findViewById(headerId);
        View body = findViewById(bodyId);

        if (header != null && body != null) {
            header.setOnClickListener(v -> {
                body.setVisibility(
                        body.getVisibility() == View.VISIBLE
                                ? View.GONE
                                : View.VISIBLE);
            });
        }
    }

    private void setupEmailButton() {
        if (btnEmailAdmin == null)
            return;

        btnEmailAdmin.setOnClickListener(v -> {
            Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
            emailIntent.setData(Uri.parse("mailto:" + ADMIN_EMAIL));
            emailIntent.putExtra(Intent.EXTRA_SUBJECT, "Help & Support Request");

            try {
                startActivity(Intent.createChooser(emailIntent, "Contact Admin"));
            } catch (Exception e) {
                Toast.makeText(this, "No email app found", Toast.LENGTH_SHORT).show();
            }
        });
    }
}