package com.example.campusride;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class ProfileSettingsActivity extends BaseStudentActivity {

    ImageView ivProfile;
    TextView tvName, tvRegisterNo, tvEmail, tvPhone, tvAddress;
    TextView tvEmergencyName, tvEmergencyPhone;
    TextView tvDepartment, tvCourse, tvYear, tvDuration;

    // Staff fields
    LinearLayout layoutStudentEmergency, layoutStudentAcademic, layoutStaffProfessionalView;
    TextView tvStaffDepartment, tvStaffDesignation;

    Button btnEditProfile;
    LinearLayout layoutLoading;
    FirebaseFirestore db;

    private static final String CLOUD_NAME = "dsxhz7dzy";
    private static final String UPLOAD_PRESET = "mwhdqzxp";

    private final ActivityResultLauncher<String> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    ivProfile.setImageURI(uri);
                    Toast.makeText(this, "Uploading photo...", Toast.LENGTH_SHORT).show();
                    uploadProfileToCloudinary(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_profile_settings);
        setToolbarTitle("Profile Settings");
        highlightMenu(navProfileSettings);

        if (userId == null) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        initializeViews();
        setupActions();
        loadProfileData();
    }

    private void initializeViews() {
        ivProfile = findViewById(R.id.ivProfile);
        tvName = findViewById(R.id.tvName);
        tvRegisterNo = findViewById(R.id.tvRegisterNo);
        tvEmail = findViewById(R.id.tvEmail);
        tvPhone = findViewById(R.id.tvPhone);
        tvAddress = findViewById(R.id.tvAddress);
        tvEmergencyName = findViewById(R.id.tvEmergencyName);
        tvEmergencyPhone = findViewById(R.id.tvEmergencyPhone);
        tvDepartment = findViewById(R.id.tvDepartment);
        tvCourse = findViewById(R.id.tvCourse);
        tvYear = findViewById(R.id.tvYear);
        tvDuration = findViewById(R.id.tvDuration);

        // Staff components
        layoutStudentEmergency = findViewById(R.id.layoutStudentEmergency);
        layoutStudentAcademic = findViewById(R.id.layoutStudentAcademic);
        layoutStaffProfessionalView = findViewById(R.id.layoutStaffProfessionalView);
        tvStaffDepartment = findViewById(R.id.tvStaffDepartment);
        tvStaffDesignation = findViewById(R.id.tvStaffDesignation);


        btnEditProfile = findViewById(R.id.btnEditProfile);
        layoutLoading = findViewById(R.id.layoutLoading);
    }

    private void setupActions() {
        btnEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(this, EditProfileActivity.class);
            intent.putExtra("USER_ID", userId);
            startActivity(intent);
        });

        ivProfile.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfileData();
    }

    private void loadProfileData() {
        showLoading(true);

        db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(doc -> {
                    showLoading(false);

                    if (!doc.exists()) {
                        Toast.makeText(this, "Profile not found", Toast.LENGTH_LONG).show();
                        return;
                    }

                    tvName.setText(safe(doc.getString("username")));
                    tvRegisterNo.setText(safe(doc.getString("register_no")));
                    tvEmail.setText(safe(doc.getString("email")));
                    tvPhone.setText(safe(doc.getString("contact_no")));
                    tvAddress.setText(safe(doc.getString("address")));

                    String role = doc.getString("role");
                    if ("Staff".equalsIgnoreCase(role)) {
                        layoutStudentEmergency.setVisibility(View.GONE);
                        layoutStudentAcademic.setVisibility(View.GONE);
                        layoutStaffProfessionalView.setVisibility(View.VISIBLE);

                        tvStaffDepartment.setText(safe(doc.getString("department")));
                        tvStaffDesignation.setText(safe(doc.getString("designation")));

                    } else if ("Student".equalsIgnoreCase(role)) {
                        layoutStudentEmergency.setVisibility(View.VISIBLE);
                        layoutStudentAcademic.setVisibility(View.VISIBLE);
                        layoutStaffProfessionalView.setVisibility(View.GONE);

                        tvEmergencyName.setText(safe(doc.getString("emergency_contact_name")));
                        tvEmergencyPhone.setText(safe(doc.getString("emergency_contact")));
                        tvDepartment.setText(safe(doc.getString("department")));
                        tvCourse.setText(safe(doc.getString("course")));
                        tvYear.setText(safe(doc.getString("year")));
                        tvDuration.setText(safe(doc.getString("course_duration")));
                    } else {
                        // Admin, Driver, or other: hide all role-specific sections unless defined
                        layoutStudentEmergency.setVisibility(View.GONE);
                        layoutStudentAcademic.setVisibility(View.GONE);
                        layoutStaffProfessionalView.setVisibility(View.GONE);
                    }

                    // ✅ Load profile image from Cloudinary URL
                    String imageUrl = doc.getString("profile_image_url");
                    if (imageUrl != null && !imageUrl.isEmpty()) {
                        loadProfileImage(imageUrl);
                        loadToolbarProfileImage(imageUrl);
                    } else {
                        ivProfile.setImageResource(R.drawable.ic_profile);
                    }
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed to load profile", Toast.LENGTH_LONG).show();
                });
    }

    private void uploadProfileToCloudinary(Uri uri) {
        new Thread(() -> {
            try {
                android.graphics.Bitmap bitmap = android.provider.MediaStore.Images.Media
                        .getBitmap(getContentResolver(), uri);

                int maxWidth = 400;
                if (bitmap.getWidth() > maxWidth) {
                    float ratio = (float) maxWidth / bitmap.getWidth();
                    int newHeight = Math.round(bitmap.getHeight() * ratio);
                    bitmap = android.graphics.Bitmap.createScaledBitmap(
                            bitmap, maxWidth, newHeight, true);
                }

                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, baos);
                byte[] imageBytes = baos.toByteArray();
                String base64Image = android.util.Base64.encodeToString(
                        imageBytes, android.util.Base64.NO_WRAP);

                String boundary = "----FormBoundary" + System.currentTimeMillis();
                java.net.URL url = new java.net.URL(
                        "https://api.cloudinary.com/v1_1/" + CLOUD_NAME + "/image/upload");

                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setConnectTimeout(30000);
                conn.setReadTimeout(30000);
                conn.setRequestProperty("Content-Type",
                        "multipart/form-data; boundary=" + boundary);

                java.io.DataOutputStream dos = new java.io.DataOutputStream(conn.getOutputStream());

                dos.writeBytes("--" + boundary + "\r\n");
                dos.writeBytes("Content-Disposition: form-data; name=\"upload_preset\"\r\n\r\n");
                dos.writeBytes(UPLOAD_PRESET + "\r\n");

                dos.writeBytes("--" + boundary + "\r\n");
                dos.writeBytes("Content-Disposition: form-data; name=\"file\"\r\n\r\n");
                dos.writeBytes("data:image/jpeg;base64," + base64Image + "\r\n");
                dos.writeBytes("--" + boundary + "--\r\n");
                dos.flush();
                dos.close();

                int responseCode = conn.getResponseCode();
                java.io.InputStream is = responseCode == 200
                        ? conn.getInputStream()
                        : conn.getErrorStream();
                java.io.BufferedReader br = new java.io.BufferedReader(
                        new java.io.InputStreamReader(is));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null)
                    response.append(line);
                br.close();

                String responseStr = response.toString();

                if (responseCode == 200 && responseStr.contains("secure_url")) {
                    int startIndex = responseStr.indexOf("\"secure_url\":\"") + 14;
                    int endIndex = responseStr.indexOf("\"", startIndex);
                    String imageUrl = responseStr.substring(startIndex, endIndex)
                            .replace("\\/", "/");

                    Map<String, Object> update = new HashMap<>();
                    update.put("profile_image_url", imageUrl);
                    update.put("profile_image_path", "");

                    db.collection("users").document(userId)
                            .set(update, SetOptions.merge())
                            .addOnSuccessListener(aVoid -> runOnUiThread(() -> {
                                loadProfileImage(imageUrl);
                                loadToolbarProfileImage(imageUrl);
                                showSuccessBanner("Profile photo updated!");
                            }));
                } else {
                    throw new Exception("Upload failed: " + responseStr);
                }

            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "Photo upload failed: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void loadProfileImage(String url) {
        Glide.with(this)
                .load(url)
                .circleCrop()
                .skipMemoryCache(true)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .override(300, 300)
                .placeholder(R.drawable.ic_profile)
                .error(R.drawable.ic_profile)
                .into(ivProfile);
    }

    protected void loadToolbarProfileImage(Uri uri) {
        ImageView btnProfile = findViewById(R.id.btnProfile);
        if (btnProfile == null)
            return;
        Glide.with(this)
                .load(uri)
                .circleCrop()
                .skipMemoryCache(true)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .override(96, 96)
                .placeholder(R.drawable.ic_profile)
                .error(R.drawable.ic_profile)
                .into(btnProfile);
    }

    protected void loadToolbarProfileImage(String url) {
        ImageView btnProfile = findViewById(R.id.btnProfile);
        if (btnProfile == null)
            return;
        Glide.with(this)
                .load(url)
                .circleCrop()
                .skipMemoryCache(true)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .override(96, 96)
                .placeholder(R.drawable.ic_profile)
                .error(R.drawable.ic_profile)
                .into(btnProfile);
    }

    private void showLoading(boolean show) {
        if (layoutLoading != null)
            layoutLoading.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private String safe(String val) {
        return val != null ? val : "Not set";
    }
}