package com.example.campusride;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class ConfirmBusSelectionActivity extends AppCompatActivity {

    TextView tvRouteTitle, tvRouteName, tvRoutePath,
            tvTiming, tvFee, tvSeatsLeft;

    Button btnConfirmSelection, btnCancel;
    CheckBox cbAcceptTerms;

    LinearLayout layoutTakePhoto, layoutUploadGallery;
    LinearLayout layoutUploadSuccess;
    TextView btnViewId;

    DatabaseHelper db;
    int requestId;
    int studentId = 1;

    private static final int REQ_CAMERA = 101;
    private static final int REQ_GALLERY = 102;

    Uri uploadedImageUri = null;
    Bitmap capturedBitmap = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_confirm_bus_selection);

        db = new DatabaseHelper(this);

        bindViews();
        loadBusData();
        setupActions();
    }

    private void bindViews() {

        tvRouteTitle = findViewById(R.id.tvRouteTitle);
        tvRouteName = findViewById(R.id.tvRouteName);
        tvRoutePath = findViewById(R.id.tvRoutePath);
        tvTiming = findViewById(R.id.tvTiming);
        tvFee = findViewById(R.id.tvFee);
        tvSeatsLeft = findViewById(R.id.tvSeatsLeft);

        btnConfirmSelection = findViewById(R.id.btnConfirmSelection);
        btnCancel = findViewById(R.id.btnCancel);
        cbAcceptTerms = findViewById(R.id.cbAcceptTerms);

        layoutTakePhoto = findViewById(R.id.layoutTakePhoto);
        layoutUploadGallery = findViewById(R.id.layoutUploadGallery);

        layoutUploadSuccess = findViewById(R.id.layoutUploadSuccess);
        btnViewId = findViewById(R.id.btnViewId);
    }

    private void loadBusData() {

        Intent i = getIntent();

        requestId = i.getIntExtra("request_id", -1);

        tvRouteTitle.setText(i.getStringExtra("route_title"));
        tvRouteName.setText(i.getStringExtra("route_name"));
        tvRoutePath.setText(i.getStringExtra("route_path"));
        tvTiming.setText(i.getStringExtra("timing"));
        tvFee.setText("Monthly Fee: ₹" + i.getStringExtra("fee"));

        int seats = i.getIntExtra("seats_left", 0);
        tvSeatsLeft.setText(seats + " seats left");
    }

    private void setupActions() {

        layoutTakePhoto.setOnClickListener(v -> {
            Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            startActivityForResult(cameraIntent, REQ_CAMERA);
        });

        layoutUploadGallery.setOnClickListener(v -> {
            Intent galleryIntent = new Intent(
                    Intent.ACTION_PICK,
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            );
            startActivityForResult(galleryIntent, REQ_GALLERY);
        });

        btnViewId.setOnClickListener(v -> {
            if (uploadedImageUri != null) {
                Intent view = new Intent(Intent.ACTION_VIEW);
                view.setDataAndType(uploadedImageUri, "image/*");
                startActivity(view);
            } else {
                Toast.makeText(this,
                        "Preview not available",
                        Toast.LENGTH_SHORT).show();
            }
        });

        btnConfirmSelection.setOnClickListener(v -> {

            if (!cbAcceptTerms.isChecked()) {
                Toast.makeText(this,
                        "Please accept terms and conditions",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (uploadedImageUri == null && capturedBitmap == null) {
                Toast.makeText(this,
                        "Please upload ID card",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            String idPath = uploadedImageUri != null
                    ? uploadedImageUri.toString()
                    : "camera_image";

            boolean success = db.selectBus(studentId, requestId, idPath);


            if (success) {
                Toast.makeText(this,
                        "Request sent for approval",
                        Toast.LENGTH_LONG).show();
                finish();
            } else {
                Toast.makeText(this,
                        "No seats available",
                        Toast.LENGTH_LONG).show();
            }
        });

        btnCancel.setOnClickListener(v -> finish());
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK) return;

        if (requestCode == REQ_CAMERA) {
            capturedBitmap = (Bitmap) data.getExtras().get("data");
            showUploadSuccess();
        }

        if (requestCode == REQ_GALLERY) {
            uploadedImageUri = data.getData();
            showUploadSuccess();
        }
    }

    private void showUploadSuccess() {
        layoutTakePhoto.setVisibility(View.GONE);
        layoutUploadGallery.setVisibility(View.GONE);
        layoutUploadSuccess.setVisibility(View.VISIBLE);
    }
}
