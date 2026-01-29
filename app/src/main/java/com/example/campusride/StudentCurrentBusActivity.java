package com.example.campusride;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class StudentCurrentBusActivity extends AppCompatActivity {

    TextView tvRouteNumber, tvRouteName;
    TextView tvDriverName, tvDriverContact;
    TextView tvPickupPoint, tvPickupTime;
    TextView tvDropPoint, tvDropTime;
    TextView tvFeeDue;

    Button btnTrack, btnRequestChange;

    DatabaseHelper db;
    int studentId = 1; // TODO: replace with logged-in student id
    int requestId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_current_bus);

        db = new DatabaseHelper(this);

        bindViews();
        loadBusDetails();
        setupActions();
    }

    private void bindViews() {

        tvRouteNumber = findViewById(R.id.tvRouteNumber);
        tvRouteName = findViewById(R.id.tvRouteName);

        tvDriverName = findViewById(R.id.tvDriverName);
        tvDriverContact = findViewById(R.id.tvDriverContact);

        tvPickupPoint = findViewById(R.id.tvPickupPoint);
        tvPickupTime = findViewById(R.id.tvPickupTime);

        tvDropPoint = findViewById(R.id.tvDropPoint);
        tvDropTime = findViewById(R.id.tvDropTime);

        tvFeeDue = findViewById(R.id.tvFeeDue);

        btnTrack = findViewById(R.id.btnTrackLocation);
        btnRequestChange = findViewById(R.id.btnRequestChange);
    }

    private void loadBusDetails() {

        Cursor c = db.getStudentCurrentBus(studentId);

        if (c != null && c.moveToFirst()) {

            requestId = c.getInt(c.getColumnIndexOrThrow("request_id"));

            tvRouteNumber.setText(c.getString(c.getColumnIndexOrThrow("bus_number")));
            tvRouteName.setText(c.getString(c.getColumnIndexOrThrow("route_name")));

            tvDriverName.setText(c.getString(c.getColumnIndexOrThrow("incharge_name")));
            tvDriverContact.setText(c.getString(c.getColumnIndexOrThrow("incharge_contact")));

            tvPickupPoint.setText(c.getString(c.getColumnIndexOrThrow("start_point")));
            tvPickupTime.setText(c.getString(c.getColumnIndexOrThrow("morning_time")));

            tvDropPoint.setText(c.getString(c.getColumnIndexOrThrow("end_point")));
            tvDropTime.setText(c.getString(c.getColumnIndexOrThrow("evening_time")));

            tvFeeDue.setText("4 days remaining"); // can be dynamic later
        }

        if (c != null) c.close();
    }

    private void setupActions() {

        btnTrack.setOnClickListener(v ->
                Toast.makeText(this, "Live tracking coming soon", Toast.LENGTH_SHORT).show()
        );

        btnRequestChange.setOnClickListener(v -> {

            if (requestId != -1) {
                db.requestChange(requestId);
                Toast.makeText(this,
                        "Bus change request sent",
                        Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }
}
