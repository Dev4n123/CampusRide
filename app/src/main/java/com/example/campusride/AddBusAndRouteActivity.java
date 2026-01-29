package com.example.campusride;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class AddBusAndRouteActivity extends AppCompatActivity {

    EditText etBusNumber, etSeats, etRouteName, etSector, etStartPoint, etEndPoint;
    EditText etInchargeName, etInchargeContact;

    LinearLayout stopsContainer;
    Button btnAddStop, btnSubmitRoute;

    DatabaseHelper dbHelper;

    int busInChargeId = 1; // TEMP

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_bus_and_route);

        dbHelper = new DatabaseHelper(this);

        etBusNumber = findViewById(R.id.etBusNumber);
        etSeats     = findViewById(R.id.etSeats);        // ✅ NEW
        etRouteName = findViewById(R.id.etRouteName);
        etSector    = findViewById(R.id.etSector);
        etStartPoint = findViewById(R.id.etStartPoint);
        etEndPoint   = findViewById(R.id.etEndPoint);

        etInchargeName    = findViewById(R.id.etInchargeName);
        etInchargeContact = findViewById(R.id.etInchargeContact);

        stopsContainer = findViewById(R.id.stopsContainer);
        btnAddStop = findViewById(R.id.btnAddStop);
        btnSubmitRoute = findViewById(R.id.btnSubmitRoute);

        btnAddStop.setOnClickListener(v -> addStopView());
        btnSubmitRoute.setOnClickListener(v -> submitRoute());
    }

    private void addStopView() {
        View stopView = LayoutInflater.from(this)
                .inflate(R.layout.item_stop, stopsContainer, false);

        ImageButton delete = stopView.findViewById(R.id.btnDeleteStop);
        delete.setOnClickListener(v -> stopsContainer.removeView(stopView));

        stopsContainer.addView(stopView);
    }

    private void submitRoute() {

        if (etBusNumber.getText().toString().trim().isEmpty()
                || etSeats.getText().toString().trim().isEmpty()
                || etRouteName.getText().toString().trim().isEmpty()
                || etSector.getText().toString().trim().isEmpty()) {

            Toast.makeText(this, "Fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        int totalSeats = Integer.parseInt(etSeats.getText().toString().trim());

        long requestId = dbHelper.submitRouteRequest(
                etBusNumber.getText().toString().trim(),
                totalSeats,                                 // ✅ PASS SEATS
                etRouteName.getText().toString().trim(),
                etStartPoint.getText().toString().trim(),
                etEndPoint.getText().toString().trim(),
                etSector.getText().toString().trim(),
                etInchargeName.getText().toString().trim(),
                etInchargeContact.getText().toString().trim(),
                busInChargeId
        );

        if (requestId == -1) {
            Toast.makeText(this, "Submission failed", Toast.LENGTH_LONG).show();
            return;
        }

        for (int i = 0; i < stopsContainer.getChildCount(); i++) {

            View v = stopsContainer.getChildAt(i);

            EditText etStopName = v.findViewById(R.id.etStopName);
            EditText etMorning  = v.findViewById(R.id.etMorningTime);
            EditText etEvening  = v.findViewById(R.id.etEveningTime);
            EditText etFee      = v.findViewById(R.id.etFee);

            dbHelper.insertStop(
                    (int) requestId,
                    etStopName.getText().toString().trim(),
                    etMorning.getText().toString().trim(),
                    etEvening.getText().toString().trim(),
                    etFee.getText().toString().trim()
            );
        }

        Toast.makeText(this, "Submitted for admin approval", Toast.LENGTH_LONG).show();
        finish();
    }
}
