package com.example.campusride;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.FirebaseFirestore;

public class ParentStudentDetailsActivity extends BaseParentActivity {

    ImageView ivStudentPhoto;
    TextView tvStudentName, tvStudentReg, tvStudentPhone, tvStudentEmail, tvStudentDept, tvStudentAddress;
    android.widget.Button btnFeeStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_parent_student_details);
        setToolbarTitle("Student Details");
        highlightMenu(navStudentDetails);

        if (studentId == null || studentId.isEmpty()) {
            Toast.makeText(this, "Student link not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        bindViews();
        loadStudentData();
    }

    private void bindViews() {
        ivStudentPhoto = findViewById(R.id.ivStudentPhoto);
        tvStudentName = findViewById(R.id.tvStudentName);
        tvStudentReg = findViewById(R.id.tvStudentReg);
        tvStudentPhone = findViewById(R.id.tvStudentPhone);
        tvStudentEmail = findViewById(R.id.tvStudentEmail);
        tvStudentDept = findViewById(R.id.tvStudentDept);
        tvStudentAddress = findViewById(R.id.tvStudentAddress);
        btnFeeStatus = findViewById(R.id.btnFeeStatus);

        if (btnFeeStatus != null) {
            btnFeeStatus.setOnClickListener(v -> {
                android.content.Intent intent = new android.content.Intent(this, FeeStatusActivity.class);
                intent.putExtra("TARGET_STUDENT_ID", studentId);
                intent.putExtra("USER_ID", userId); // BaseParentActivity needs this
                startActivity(intent);
            });
        }
    }

    private void loadStudentData() {
        FirebaseFirestore.getInstance().collection("users").document(studentId).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String name = doc.getString("username") != null ? doc.getString("username")
                                : doc.getString("name");
                        tvStudentName.setText(name);
                        tvStudentReg.setText("REG NO: " + doc.getString("register_no"));
                        tvStudentPhone.setText(doc.getString("contact_no"));
                        tvStudentEmail.setText(doc.getString("email"));
                        tvStudentDept.setText(doc.getString("department") + " - " + doc.getString("course") + " ("
                                + doc.getString("year") + ")");
                        tvStudentAddress.setText(doc.getString("address"));

                        String photo = doc.getString("profile_image_url");
                        if (photo != null && !photo.isEmpty()) {
                            Glide.with(this).load(photo).placeholder(R.drawable.ic_person).into(ivStudentPhoto);
                        }
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to load details", Toast.LENGTH_SHORT).show());
    }
}
