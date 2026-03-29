package com.example.civicconnect.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.bumptech.glide.Glide;
import com.example.civicconnect.R;
import com.example.civicconnect.databinding.ActivityComplaintDetailBinding;
import com.example.civicconnect.models.Complaint;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.firestore.FirebaseFirestore;
import java.io.ByteArrayOutputStream;

public class ComplaintDetailActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final int CAMERA_REQUEST_CODE = 101;
    private static final int CAMERA_PERMISSION_CODE = 102;
    private ActivityComplaintDetailBinding binding;
    private FirebaseFirestore db;
    private String complaintId;
    private Complaint currentComplaint;
    private GoogleMap mMap;
    private String userRole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityComplaintDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();
        complaintId = getIntent().getStringExtra("complaintId");
        userRole = getIntent().getStringExtra("role");

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        loadComplaintDetails();

        binding.btnStartWork.setOnClickListener(v -> updateStatus("Work in Progress"));
        binding.btnCompleteWork.setOnClickListener(v -> checkCameraPermission());
        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void loadComplaintDetails() {
        db.collection("Complaints").document(complaintId).addSnapshotListener((value, error) -> {
            if (error != null || value == null) return;
            currentComplaint = value.toObject(Complaint.class);
            if (currentComplaint != null) {
                binding.tvDescription.setText(currentComplaint.getDescription());
                binding.tvAddress.setText(currentComplaint.getAddress());
                binding.tvStatus.setText(currentComplaint.getStatus());
                
                updateOfficerUI();
                displayImages();
                
                if (mMap != null) {
                    updateMapMarker();
                }
            }
        });
    }

    private void displayImages() {
        loadImage(currentComplaint.getImageUrl(), binding.ivComplaint);
        
        if (currentComplaint.getCompletedImageUrl() != null) {
            binding.cardCompletedImage.setVisibility(View.VISIBLE);
            loadImage(currentComplaint.getCompletedImageUrl(), binding.ivCompleted);
        } else {
            binding.cardCompletedImage.setVisibility(View.GONE);
        }
    }

    private void loadImage(String url, android.widget.ImageView imageView) {
        if (url == null) return;
        if (url.startsWith("base64:")) {
            try {
                byte[] decodedString = Base64.decode(url.substring(7), Base64.DEFAULT);
                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                imageView.setImageBitmap(decodedByte);
            } catch (Exception e) {
                imageView.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            Glide.with(this).load(url).placeholder(android.R.drawable.ic_menu_gallery).into(imageView);
        }
    }

    private void updateOfficerUI() {
        if ("Municipal Officer".equals(userRole)) {
            binding.officerControls.setVisibility(View.VISIBLE);
            String status = currentComplaint.getStatus();
            if ("Not Started".equals(status)) {
                binding.btnStartWork.setVisibility(View.VISIBLE);
                binding.btnCompleteWork.setVisibility(View.GONE);
            } else if ("Work in Progress".equals(status)) {
                binding.btnStartWork.setVisibility(View.GONE);
                binding.btnCompleteWork.setVisibility(View.VISIBLE);
            } else {
                binding.officerControls.setVisibility(View.GONE);
            }
        } else {
            binding.officerControls.setVisibility(View.GONE);
        }
    }

    private void checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
        } else {
            openCamera();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "Camera permission is required to take proof photo", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void openCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(takePictureIntent, CAMERA_REQUEST_CODE);
        } else {
            Toast.makeText(this, "No camera app found", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == CAMERA_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            Bundle extras = data.getExtras();
            Bitmap imageBitmap = (Bitmap) extras.get("data");
            if (imageBitmap != null) {
                processAndUploadImage(imageBitmap);
            }
        }
    }

    private void processAndUploadImage(Bitmap bitmap) {
        binding.progressBar.setVisibility(View.VISIBLE);
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, baos);
            String base64Image = "base64:" + Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT);

            db.collection("Complaints").document(complaintId)
                    .update("status", "Completed", "completedImageUrl", base64Image)
                    .addOnSuccessListener(aVoid -> {
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(this, "Complaint marked as Resolved with live proof!", Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e -> {
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(this, "Upload failed", Toast.LENGTH_SHORT).show();
                    });
        } catch (Exception e) {
            binding.progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "Error processing image", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        if (currentComplaint != null) {
            updateMapMarker();
        }
    }

    private void updateMapMarker() {
        LatLng location = new LatLng(currentComplaint.getLatitude(), currentComplaint.getLongitude());
        mMap.clear();
        mMap.addMarker(new MarkerOptions().position(location).title("Complaint Location"));
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(location, 15f));
    }

    private void updateStatus(String status) {
        db.collection("Complaints").document(complaintId)
                .update("status", status)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Status updated", Toast.LENGTH_SHORT).show());
    }
}
