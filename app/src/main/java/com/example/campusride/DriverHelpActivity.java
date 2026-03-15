package com.example.campusride;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.campusride.R;

public class DriverHelpActivity extends AppCompatActivity {

    private static final String ADMIN_EMAIL = "demoemail325@gmail.com";
    private static final String ADMIN_PHONE = "+91 98765 43210";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_help_support);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        setupFAQToggles();
        setupContactActions();
    }

    private void setupFAQToggles() {
        setupToggle(R.id.q1Header, R.id.q1Body);
        setupToggle(R.id.q2Header, R.id.q2Body);
        setupToggle(R.id.q3Header, R.id.q3Body);
    }

    private void setupToggle(int headerId, int bodyId) {
        View header = findViewById(headerId);
        View body = findViewById(bodyId);
        if (header != null && body != null) {
            header.setOnClickListener(v -> {
                body.setVisibility(body.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            });
        }
    }

    private void setupContactActions() {
        // Email Button
        Button btnEmail = findViewById(R.id.btnEmailAdmin);
        if (btnEmail != null) {
            btnEmail.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_SENDTO);
                intent.setData(Uri.parse("mailto:" + ADMIN_EMAIL));
                intent.putExtra(Intent.EXTRA_SUBJECT, "Driver Support Request");
                try {
                    startActivity(Intent.createChooser(intent, "Contact Support"));
                } catch (Exception e) {
                    Toast.makeText(this, "No email app found", Toast.LENGTH_SHORT).show();
                }
            });
        }

        // Parent cards for Call/Email if I use a more modern layout
        // The current layout has cardEmailSupport and cardCallSupport from my previous
        // design attempt
        View cardEmail = findViewById(R.id.cardEmailSupport);
        if (cardEmail != null) {
            cardEmail.setOnClickListener(v -> {
                if (btnEmail != null)
                    btnEmail.performClick();
            });
        }

        View cardCall = findViewById(R.id.cardCallSupport);
        if (cardCall != null) {
            cardCall.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + ADMIN_PHONE));
                startActivity(intent);
            });
        }
    }
}
