package com.example.civicconnect.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.example.civicconnect.databinding.ActivityReportComplaintBinding;
import com.example.civicconnect.models.Complaint;
import com.example.civicconnect.models.User;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ReportComplaintActivity extends AppCompatActivity {

    private static final String TAG = "ReportComplaint";
    private ActivityReportComplaintBinding binding;
    private Bitmap imageBitmap;
    private FusedLocationProviderClient fusedLocationClient;
    private double latitude = 0.0, longitude = 0.0;
    private String liveAddress = "";
    private FirebaseFirestore db;
    private String userId, userName, userArea;

    private final ActivityResultLauncher<String> cameraPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            isGranted -> {
                if (isGranted) dispatchTakePictureIntent();
                else Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show();
            }
    );

    private final ActivityResultLauncher<String[]> locationPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            result -> {
                if (result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false)) getCurrentLocation();
                else Toast.makeText(this, "Location permission required", Toast.LENGTH_SHORT).show();
            }
    );

    private final ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Bundle extras = result.getData().getExtras();
                    imageBitmap = (Bitmap) extras.get("data");
                    binding.ivCaptured.setImageBitmap(imageBitmap);
                }
            }
    );

    private final ActivityResultLauncher<Intent> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri selectedImage = result.getData().getData();
                    try {
                        InputStream inputStream = getContentResolver().openInputStream(selectedImage);
                        imageBitmap = BitmapFactory.decodeStream(inputStream);
                        binding.ivCaptured.setImageBitmap(imageBitmap);
                    } catch (IOException e) {
                        Log.e(TAG, "Gallery error", e);
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReportComplaintBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getUid();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        if (userId == null) {
            Toast.makeText(this, "Session expired", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadUserInfo();

        binding.btnCapture.setOnClickListener(v -> showImageSourceDialog());
        binding.btnLiveLocation.setOnClickListener(v -> checkLocationPermissions());
        binding.btnSubmit.setOnClickListener(v -> processAndSubmit());
        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void loadUserInfo() {
        db.collection("Users").document(userId).get()
                .addOnSuccessListener(doc -> {
                    User user = doc.toObject(User.class);
                    if (user != null) {
                        userName = user.getName();
                        userArea = user.getArea();
                    }
                });
    }

    private void showImageSourceDialog() {
        String[] options = {"Take Photo", "Choose from Gallery"};
        new AlertDialog.Builder(this)
                .setTitle("Select Image Source")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) dispatchTakePictureIntent();
                    else dispatchPickPictureIntent();
                }).show();
    }

    private void dispatchTakePictureIntent() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            return;
        }
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        cameraLauncher.launch(intent);
    }

    private void dispatchPickPictureIntent() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryLauncher.launch(intent);
    }

    private void checkLocationPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            locationPermissionLauncher.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION});
        } else getCurrentLocation();
    }

    private void getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                latitude = location.getLatitude();
                longitude = location.getLongitude();
                getAddressFromLocation(latitude, longitude);
            }
        });
    }

    private void getAddressFromLocation(double lat, double lng) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty()) {
                liveAddress = addresses.get(0).getAddressLine(0);
                binding.tvLocation.setText(liveAddress);
                if (binding.etCity.getText().toString().isEmpty()) binding.etCity.setText(addresses.get(0).getLocality());
                if (binding.etPincode.getText().toString().isEmpty()) binding.etPincode.setText(addresses.get(0).getPostalCode());
            }
        } catch (IOException e) { Log.e(TAG, "Geocoder error", e); }
    }

    private void processAndSubmit() {
        String desc = binding.etDescription.getText().toString().trim();
        String street = binding.etStreet.getText().toString().trim();
        String city = binding.etCity.getText().toString().trim();
        String pin = binding.etPincode.getText().toString().trim();

        if (imageBitmap == null || desc.isEmpty() || street.isEmpty() || city.isEmpty() || pin.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnSubmit.setEnabled(false);

        // Resize and Convert to Base64 String instead of uploading to Storage
        String base64Image = convertBitmapToBase64(imageBitmap);
        String fullAddr = street + ", " + city + " - " + pin + (liveAddress.isEmpty() ? "" : " (Live: " + liveAddress + ")");

        saveToFirestore(base64Image, desc, fullAddr);
    }

    private String convertBitmapToBase64(Bitmap bitmap) {
        // Resize to ensure it fits in Firestore (1MB limit)
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        float maxSide = 640f;
        float scale = Math.min(maxSide / width, maxSide / height);
        
        Bitmap resized;
        if (scale < 1) {
            resized = Bitmap.createScaledBitmap(bitmap, (int)(width * scale), (int)(height * scale), true);
        } else {
            resized = bitmap;
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        resized.compress(Bitmap.CompressFormat.JPEG, 70, baos);
        byte[] b = baos.toByteArray();
        return Base64.encodeToString(b, Base64.DEFAULT);
    }

    private void saveToFirestore(String base64Data, String desc, String addr) {
        String id = db.collection("Complaints").document().getId();
        // We store the Base64 string in the imageUrl field
        Complaint c = new Complaint(id, userId, userName != null ? userName : "User", "base64:" + base64Data, desc, latitude, longitude, addr, "Not Started", System.currentTimeMillis(), userArea != null ? userArea : "General");

        db.collection("Complaints").document(id).set(c)
            .addOnSuccessListener(v -> {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Complaint Submitted Successfully!", Toast.LENGTH_SHORT).show();
                finish();
            })
            .addOnFailureListener(e -> {
                binding.progressBar.setVisibility(View.GONE);
                binding.btnSubmit.setEnabled(true);
                Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }
}
