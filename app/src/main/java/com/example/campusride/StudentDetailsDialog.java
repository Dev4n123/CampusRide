package com.example.campusride;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.google.android.material.button.MaterialButton;

public class StudentDetailsDialog extends Dialog {

    private Student student;
    private TextView tvDialogAvatar;
    private TextView tvDialogName;
    private TextView tvDialogRegNo;
    private TextView tvDialogPhone;
    private TextView tvDialogBus;
    private TextView tvDialogRoute;
    private TextView tvDialogPickup;
    private TextView tvDialogDrop;
    private TextView tvDialogMorningTime;
    private TextView tvDialogEveningTime;
    private TextView tvDialogFeeStatus;
    private TextView tvDialogFeeAmount;
    private TextView tvDialogApprovalDate;
    private ImageView btnClose;
    private MaterialButton btnViewIdCard;
    private MaterialButton btnMarkAsPaid;

    public StudentDetailsDialog(@NonNull Context context, Student student) {
        super(context);
        this.student = student;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_student_details);

        // Make dialog full width
        if (getWindow() != null) {
            getWindow().setLayout(
                    (int) (getContext().getResources().getDisplayMetrics().widthPixels * 0.95),
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            );
            getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        initViews();
        populateData();
        setupListeners();
    }

    private void initViews() {
        tvDialogAvatar = findViewById(R.id.tvDialogAvatar);
        tvDialogName = findViewById(R.id.tvDialogName);
        tvDialogRegNo = findViewById(R.id.tvDialogRegNo);
        tvDialogPhone = findViewById(R.id.tvDialogPhone);
        tvDialogBus = findViewById(R.id.tvDialogBus);
        tvDialogRoute = findViewById(R.id.tvDialogRoute);
        tvDialogPickup = findViewById(R.id.tvDialogPickup);
        tvDialogDrop = findViewById(R.id.tvDialogDrop);
        tvDialogMorningTime = findViewById(R.id.tvDialogMorningTime);
        tvDialogEveningTime = findViewById(R.id.tvDialogEveningTime);
        tvDialogFeeStatus = findViewById(R.id.tvDialogFeeStatus);
        tvDialogFeeAmount = findViewById(R.id.tvDialogFeeAmount);
        tvDialogApprovalDate = findViewById(R.id.tvDialogApprovalDate);
        btnClose = findViewById(R.id.btnClose);
        btnViewIdCard = findViewById(R.id.btnViewIdCard);
        btnMarkAsPaid = findViewById(R.id.btnMarkAsPaid);
    }

    private void populateData() {
        // Set avatar
        tvDialogAvatar.setText(student.getInitial());

        // Set avatar color based on student name (same as card)
        int[] colors = {
                Color.parseColor("#1976D2"), // Blue
                Color.parseColor("#7B1FA2"), // Purple
                Color.parseColor("#C62828"), // Red
                Color.parseColor("#2E7D32"), // Green
                Color.parseColor("#EF6C00"), // Orange
        };
        int colorIndex = Math.abs(student.getName().hashCode()) % colors.length;
        tvDialogAvatar.setBackgroundColor(colors[colorIndex]);

        // Set basic info from Student object
        tvDialogName.setText(student.getName());
        tvDialogRegNo.setText(student.getRegNo());
        tvDialogPhone.setText(student.getPhone());

        // Set default/hardcoded values (you can replace these with real data later)
        tvDialogBus.setText("Bus 1");
        tvDialogRoute.setText("Railway Station - College");
        tvDialogPickup.setText("Railway Station Gate 2");
        tvDialogDrop.setText("College Main Gate");
        tvDialogMorningTime.setText("7:30 AM");
        tvDialogEveningTime.setText("5:00 PM");
        tvDialogFeeAmount.setText("₹3,500");
        tvDialogApprovalDate.setText("January 12, 2024");

        // Set fee status based on student payment status
        if ("Paid".equalsIgnoreCase(student.getPaymentStatus())) {
            tvDialogFeeStatus.setText("Paid");
            tvDialogFeeStatus.setTextColor(Color.parseColor("#2E7D32"));
            tvDialogFeeStatus.setBackgroundResource(R.drawable.bg_chip_green);
            btnMarkAsPaid.setVisibility(View.GONE);
        } else {
            tvDialogFeeStatus.setText("Pending");
            tvDialogFeeStatus.setTextColor(Color.parseColor("#E65100"));
            tvDialogFeeStatus.setBackgroundResource(R.drawable.bg_chip_orange);
            btnMarkAsPaid.setVisibility(View.VISIBLE);
        }
    }

    private void setupListeners() {
        btnClose.setOnClickListener(v -> dismiss());

        btnViewIdCard.setOnClickListener(v -> {
            Toast.makeText(getContext(), "View ID Card: " + student.getName(), Toast.LENGTH_SHORT).show();
            // TODO: Implement ID card viewing functionality
        });

        btnMarkAsPaid.setOnClickListener(v -> {
            // Update payment status in UI
            tvDialogFeeStatus.setText("Paid");
            tvDialogFeeStatus.setTextColor(Color.parseColor("#2E7D32"));
            tvDialogFeeStatus.setBackgroundResource(R.drawable.bg_chip_green);
            btnMarkAsPaid.setVisibility(View.GONE);

            Toast.makeText(getContext(), "Marked as Paid: " + student.getName(), Toast.LENGTH_SHORT).show();

            // TODO: Update in database/backend
            // TODO: Update the student object and refresh the list
        });
    }
}