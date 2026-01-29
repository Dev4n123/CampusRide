package com.example.campusride;

import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

public class ViewImageActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_image);

        ImageView imageView = findViewById(R.id.imageView);

        String path = getIntent().getStringExtra("path");

        if (path != null) {
            imageView.setImageURI(Uri.parse(path));
        }
    }
}
