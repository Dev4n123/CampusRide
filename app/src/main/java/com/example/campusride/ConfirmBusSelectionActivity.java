package com.example.campusride;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ConfirmBusSelectionActivity extends AppCompatActivity {

    TextView tvRouteTitle, tvRouteName, tvRoutePath, tvTiming, tvFee, tvSeatsLeft, tvBusInCharge, tvViewInChargeDetails;
    Button btnConfirmSelection, btnCancel, btnChooseStop, btnEnterManual;
    ImageButton btnClose;

    LinearLayout layoutUploadGallery, layoutUploadSuccess;
    ImageView ivIdCardPreview;
    TextView btnReupload;
    ProgressBar progressUpload;
    TextView tvUploadStatus;

    LinearLayout layoutStopsList, layoutManualStop, layoutStopItems;
    TextView tvStopsHint;
    EditText etManualStop;
    CheckBox cbAcceptTerms;

    FirebaseFirestore db;

    String routeId, studentId;
    String selectedStop = null, selectedStopId = null;
    double selectedStopFee = 0;

    String intentRouteTitle = "", intentRouteName = "", intentRoutePath = "";
    String intentTiming = "", intentFee = "", intentSector = "", intentBusNumber = "", intentBusInCharge = "";
    int intentSeatsLeft = 0;
    String inChargeUid = null;

    String idCardDownloadUrl = null;

    // ✅ Cloudinary credentials
    private static final String CLOUD_NAME = "dsxhz7dzy";
    private static final String UPLOAD_PRESET = "mwhdqzxp";

    // ── Gallery ───────────────────────────────────────────────────────
    private final ActivityResultLauncher<String> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    showUploadPreview(uri);
                    uploadToCloudinary(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_confirm_bus_selection);

        db = FirebaseFirestore.getInstance();

        studentId = getIntent().getStringExtra("USER_ID");
        if (studentId == null || studentId.isEmpty()) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        bindViews();
        loadBusData();
        setupActions();

        // Debug Toast to help identify if routeId is reaching correctly
        if (routeId != null) {
            Toast.makeText(this, "Loading stops for Route ID: " + routeId, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Error: Route ID is NULL", Toast.LENGTH_LONG).show();
        }

        loadStopsFromFirestore();
    }

    private void bindViews() {
        tvRouteTitle = findViewById(R.id.tvRouteTitle);
        tvRouteName = findViewById(R.id.tvRouteName);
        tvRoutePath = findViewById(R.id.tvRoutePath);
        tvTiming = findViewById(R.id.tvTiming);
        tvFee = findViewById(R.id.tvFee);
        tvSeatsLeft = findViewById(R.id.tvSeatsLeft);
        tvBusInCharge = findViewById(R.id.tvBusInCharge);
        tvViewInChargeDetails = findViewById(R.id.tvViewInChargeDetails);

        btnConfirmSelection = findViewById(R.id.btnConfirmSelection);
        btnCancel = findViewById(R.id.btnCancel);
        btnChooseStop = findViewById(R.id.btnChooseStop);
        btnEnterManual = findViewById(R.id.btnEnterManual);
        btnClose = findViewById(R.id.btnClose);

        layoutUploadGallery = findViewById(R.id.layoutUploadGallery);
        layoutUploadSuccess = findViewById(R.id.layoutUploadSuccess);
        ivIdCardPreview = findViewById(R.id.ivIdCardPreview);
        btnReupload = findViewById(R.id.btnReupload);
        progressUpload = findViewById(R.id.progressUpload);
        tvUploadStatus = findViewById(R.id.tvUploadStatus);

        layoutStopsList = findViewById(R.id.layoutStopsList);
        layoutManualStop = findViewById(R.id.layoutManualStop);
        layoutStopItems = findViewById(R.id.layoutStopItems);
        tvStopsHint = findViewById(R.id.tvStopsHint);
        etManualStop = findViewById(R.id.etManualStop);
        cbAcceptTerms = findViewById(R.id.cbAcceptTerms);
    }

    private void loadBusData() {
        Intent i = getIntent();
        routeId = i.getStringExtra("route_id");

        intentRouteTitle = safe(i.getStringExtra("route_title"));
        intentRouteName = safe(i.getStringExtra("route_name"));
        intentRoutePath = safe(i.getStringExtra("route_path"));
        intentTiming = safe(i.getStringExtra("timing"));
        intentFee = safe(i.getStringExtra("fee"));
        intentSector = safe(i.getStringExtra("sector"));
        intentBusNumber = safe(i.getStringExtra("bus_number"));
        intentSeatsLeft = i.getIntExtra("seats_left", 0);

        tvRouteTitle.setText(intentRouteTitle);
        tvRouteName.setText(intentRouteName);
        tvRoutePath.setText(intentRoutePath);
        tvTiming.setText(intentTiming);
        tvFee.setText("Semester Fee: " + intentFee);
        tvSeatsLeft.setText(intentSeatsLeft + " seats left");
        intentBusInCharge = safe(i.getStringExtra("bus_incharge"));
        tvBusInCharge.setText("In-Charge: " + intentBusInCharge);

        if (intentBusNumber != null && !intentBusNumber.isEmpty()) {
            db.collection("bus_incharges")
                    .whereEqualTo("bus_number", intentBusNumber)
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snap -> {
                        if (!snap.isEmpty()) {
                            DocumentSnapshot inDoc = snap.getDocuments().get(0);
                            inChargeUid = inDoc.getString("staff_id");
                            String icName = inDoc.getString("staff_name");
                            if (icName != null) tvBusInCharge.setText("In-Charge: " + icName);
                        } else {
                            if (tvViewInChargeDetails != null) tvViewInChargeDetails.setVisibility(View.GONE);
                        }
                    });
        } else {
            if (tvViewInChargeDetails != null) tvViewInChargeDetails.setVisibility(View.GONE);
        }
    }

    private void setupActions() {
        if (btnClose != null)
            btnClose.setOnClickListener(v -> finish());
        btnCancel.setOnClickListener(v -> finish());

        if (layoutUploadGallery != null)
            layoutUploadGallery.setOnClickListener(v -> pickImageLauncher.launch("image/*"));

        if (btnReupload != null)
            btnReupload.setOnClickListener(v -> resetUpload());

        btnChooseStop.setOnClickListener(v -> {
            setActiveButton(btnChooseStop, btnEnterManual);
            layoutStopsList.setVisibility(View.VISIBLE);
            layoutManualStop.setVisibility(View.GONE);
            selectedStop = null;
            selectedStopId = null;
            selectedStopFee = 0;
        });

        btnEnterManual.setOnClickListener(v -> {
            setActiveButton(btnEnterManual, btnChooseStop);
            layoutStopsList.setVisibility(View.GONE);
            layoutManualStop.setVisibility(View.VISIBLE);
            selectedStop = null;
            selectedStopId = null;
            selectedStopFee = 0;
        });

        btnConfirmSelection.setOnClickListener(v -> submitRequest());

        if (tvViewInChargeDetails != null) {
            tvViewInChargeDetails.setOnClickListener(v -> {
                if (inChargeUid != null) {
                    new StaffDetailsBottomSheet(this, inChargeUid).show();
                } else {
                    Toast.makeText(this, "Details not available", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void setActiveButton(Button active, Button inactive) {
        active.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF1976D2));
        active.setTextColor(0xFFFFFFFF);
        inactive.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
        inactive.setTextColor(0xFF1976D2);
    }

    private void showUploadPreview(Uri uri) {
        if (layoutUploadGallery != null)
            layoutUploadGallery.setVisibility(View.GONE);
        if (layoutUploadSuccess != null)
            layoutUploadSuccess.setVisibility(View.VISIBLE);
        if (ivIdCardPreview != null) {
            ivIdCardPreview.setVisibility(View.VISIBLE);
            ivIdCardPreview.setImageURI(uri);
        }
        if (tvUploadStatus != null)
            tvUploadStatus.setText("Uploading ID card...");
        if (progressUpload != null) {
            progressUpload.setVisibility(View.VISIBLE);
            progressUpload.setProgress(0);
        }
    }

    private void resetUpload() {
        idCardDownloadUrl = null;
        if (layoutUploadSuccess != null)
            layoutUploadSuccess.setVisibility(View.GONE);
        if (ivIdCardPreview != null) {
            ivIdCardPreview.setVisibility(View.GONE);
            ivIdCardPreview.setImageDrawable(null);
        }
        if (layoutUploadGallery != null)
            layoutUploadGallery.setVisibility(View.VISIBLE);
        if (progressUpload != null)
            progressUpload.setVisibility(View.GONE);
        if (tvUploadStatus != null)
            tvUploadStatus.setText("");
    }

    // ══════════════════════════════════════════════════════════════════
    // ✅ UPLOAD TO CLOUDINARY
    // ══════════════════════════════════════════════════════════════════
    private void uploadToCloudinary(Uri uri) {
        idCardDownloadUrl = null;

        new Thread(() -> {
            try {
                // ✅ Convert URI to bitmap and compress
                android.graphics.Bitmap bitmap = android.provider.MediaStore.Images.Media
                        .getBitmap(getContentResolver(), uri);

                // Resize to max 800px width
                int maxWidth = 800;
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

                // ✅ Upload to Cloudinary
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

                // upload_preset field
                dos.writeBytes("--" + boundary + "\r\n");
                dos.writeBytes("Content-Disposition: form-data; name=\"upload_preset\"\r\n\r\n");
                dos.writeBytes(UPLOAD_PRESET + "\r\n");

                // file field as base64
                dos.writeBytes("--" + boundary + "\r\n");
                dos.writeBytes("Content-Disposition: form-data; name=\"file\"\r\n\r\n");
                dos.writeBytes("data:image/jpeg;base64," + base64Image + "\r\n");
                dos.writeBytes("--" + boundary + "--\r\n");
                dos.flush();
                dos.close();

                // ✅ Read response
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
                    // ✅ Parse secure_url
                    int startIndex = responseStr.indexOf("\"secure_url\":\"") + 14;
                    int endIndex = responseStr.indexOf("\"", startIndex);
                    idCardDownloadUrl = responseStr.substring(startIndex, endIndex)
                            .replace("\\/", "/");

                    runOnUiThread(() -> {
                        if (tvUploadStatus != null)
                            tvUploadStatus.setText("✓ ID Card uploaded successfully");
                        if (progressUpload != null)
                            progressUpload.setVisibility(View.GONE);
                    });

                } else {
                    throw new Exception("Server error: " + responseStr);
                }

            } catch (Exception e) {
                idCardDownloadUrl = null;
                runOnUiThread(() -> {
                    if (tvUploadStatus != null)
                        tvUploadStatus.setText("✗ Upload failed — tap Change to retry");
                    if (progressUpload != null)
                        progressUpload.setVisibility(View.GONE);
                    toast("Upload failed: " + e.getMessage());
                });
            }
        }).start();
    }

    // ══════════════════════════════════════════════════════════════════
    // LOAD STOPS
    // ══════════════════════════════════════════════════════════════════
    private void loadStopsFromFirestore() {
        if (routeId == null) {
            if (tvStopsHint != null)
                tvStopsHint.setText("No stops available");
            return;
        }

        db.collection("routes").document(routeId).collection("stops")
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (layoutStopItems != null)
                        layoutStopItems.removeAllViews();

                    if (snapshot.isEmpty()) {
                        if (tvStopsHint != null)
                            tvStopsHint.setText("No stops found for this route");
                        Toast.makeText(this, "Empty: No documents in stops collection for " + routeId,
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    if (tvStopsHint != null)
                        tvStopsHint.setText("Found " + snapshot.size() + " stops. Select your pickup point:");

                    // Sort in-memory to be resilient to missing fields
                    List<DocumentSnapshot> stops = new ArrayList<>(snapshot.getDocuments());
                    stops.sort((a, b) -> {
                        long o1 = a.contains("stop_order") ? a.getLong("stop_order") : 999;
                        long o2 = b.contains("stop_order") ? b.getLong("stop_order") : 999;
                        return Long.compare(o1, o2);
                    });

                    for (DocumentSnapshot doc : stops) {
                        final String stopName = safe(doc.getString("stop_name"));
                        final String morningTime = safe(doc.getString("morning_time"));
                        final String eveningTime = safe(doc.getString("evening_time"));
                        final String docId = doc.getId();

                        // Robust fee lookup
                        Object fObj = doc.get("semester_fee");
                        if (fObj == null)
                            fObj = doc.get("fee");

                        double stopFeeTemp = 0;
                        String feeDisplayTemp = "0";

                        if (fObj instanceof Number) {
                            stopFeeTemp = ((Number) fObj).doubleValue();
                            feeDisplayTemp = String.valueOf(((Number) fObj).longValue());
                        } else if (fObj != null && !fObj.toString().isEmpty()) {
                            feeDisplayTemp = fObj.toString();
                            try {
                                stopFeeTemp = Double.parseDouble(feeDisplayTemp);
                            } catch (Exception ignored) {
                            }
                        }

                        final double finalFeeValue = stopFeeTemp;
                        final String finalFeeDisplay = feeDisplayTemp;

                        View stopRow = getLayoutInflater().inflate(R.layout.item_stop_select, layoutStopItems, false);
                        TextView tvName = stopRow.findViewById(R.id.tvStopName);
                        TextView tvTiming = stopRow.findViewById(R.id.tvStopTiming);
                        TextView tvFee = stopRow.findViewById(R.id.tvStopFee);
                        ImageView ivCheck = stopRow.findViewById(R.id.ivSelected);

                        tvName.setText(stopName);
                        tvTiming.setText("Morning: " + morningTime + " • Evening: " + eveningTime);
                        tvFee.setText("Fee: ₹" + finalFeeDisplay);

                        if (ivCheck != null)
                            ivCheck.setVisibility(View.GONE);

                        stopRow.setOnClickListener(v -> {
                            selectedStop = stopName;
                            selectedStopId = docId;
                            selectedStopFee = finalFeeValue;

                            // Update UI
                            for (int i = 0; i < layoutStopItems.getChildCount(); i++) {
                                View row = layoutStopItems.getChildAt(i);
                                row.setBackgroundResource(R.drawable.input_bg);
                                ImageView iv = row.findViewById(R.id.ivSelected);
                                if (iv != null)
                                    iv.setVisibility(View.GONE);
                            }
                            stopRow.setBackgroundResource(R.drawable.input_bg_selected);
                            if (ivCheck != null)
                                ivCheck.setVisibility(View.VISIBLE);

                            Toast.makeText(this, "Selected: " + stopName, Toast.LENGTH_SHORT).show();
                        });

                        layoutStopItems.addView(stopRow);
                    }
                })
                .addOnFailureListener(e -> {
                    if (tvStopsHint != null)
                        tvStopsHint.setText("Failed to load stops");
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // SUBMIT
    // ══════════════════════════════════════════════════════════════════
    private void submitRequest() {
        if (!cbAcceptTerms.isChecked()) {
            toast("Please accept terms and conditions");
            return;
        }

        if (idCardDownloadUrl == null) {
            if (tvUploadStatus != null &&
                    tvUploadStatus.getText().toString().contains("Uploading")) {
                toast("Please wait — ID card is still uploading");
            } else {
                toast("Please upload your ID card first");
            }
            return;
        }

        String stopToSave = null, stopIdToSave = null;

        if (layoutManualStop.getVisibility() == View.VISIBLE) {
            stopToSave = etManualStop.getText().toString().trim();
            if (stopToSave.isEmpty()) {
                etManualStop.setError("Please enter your pickup stop");
                etManualStop.requestFocus();
                return;
            }
        } else {
            if (selectedStop == null) {
                toast("Please select your pickup stop");
                return;
            }
            stopToSave = selectedStop;
            stopIdToSave = selectedStopId;
        }

        if (routeId == null || routeId.isEmpty()) {
            toast("Invalid route. Please go back and try again.");
            return;
        }

        StringBuilder sb = new StringBuilder();
        if (!intentBusNumber.isEmpty())
            sb.append("Bus ").append(intentBusNumber);
        if (!intentSector.isEmpty())
            sb.append("  •  ").append(intentSector);
        if (!intentRoutePath.isEmpty())
            sb.append("  •  ").append(intentRoutePath);

        Map<String, Object> request = new HashMap<>();
        request.put("student_id", studentId);
        request.put("route_id", routeId);
        request.put("route_name", intentRouteTitle);
        request.put("route_details", sb.toString());
        request.put("bus_number", intentBusNumber);
        request.put("sector", intentSector);
        request.put("route_path", intentRoutePath);
        request.put("timing", intentTiming);
        request.put("selected_stop", stopToSave);
        request.put("stop_id", stopIdToSave);
        request.put("fee_per_six_months", selectedStopFee);
        request.put("id_card_url", idCardDownloadUrl); // ✅ Cloudinary URL
        request.put("request_type", "Bus Selection");
        request.put("status", "PENDING");
        request.put("timestamp", com.google.firebase.Timestamp.now());

        btnConfirmSelection.setEnabled(false);

        db.collection("bus_requests")
                .add(request)
                .addOnSuccessListener(doc -> {
                    showTopSuccessBar("Submitted successfully",
                            "Your request has been sent for approval");
                    new android.os.Handler().postDelayed(() -> {
                        setResult(RESULT_OK);
                        finish();
                    }, 2000);
                })
                .addOnFailureListener(e -> {
                    btnConfirmSelection.setEnabled(true);
                    toast("Submission failed: " + e.getMessage());
                });
    }

    private void showTopSuccessBar(String title, String message) {
        View root = findViewById(android.R.id.content);
        View bar = getLayoutInflater().inflate(R.layout.top_success_bar, null);
        TextView tvTitle = bar.findViewById(R.id.tvTitle);
        TextView tvMessage = bar.findViewById(R.id.tvMessage);
        if (tvTitle != null)
            tvTitle.setText(title);
        if (tvMessage != null)
            tvMessage.setText(message);
        ((android.widget.FrameLayout) root).addView(bar);
        bar.setTranslationY(-300f);
        bar.animate().translationY(0).setDuration(300).start();
        bar.postDelayed(() -> bar.animate().translationY(-300f).setDuration(300)
                .withEndAction(() -> ((android.widget.FrameLayout) root).removeView(bar))
                .start(), 2500);
    }

    private String safe(String value) {
        return value != null ? value : "";
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}