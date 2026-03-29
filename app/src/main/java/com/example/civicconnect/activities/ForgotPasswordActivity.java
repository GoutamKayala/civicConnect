package com.example.civicconnect.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.civicconnect.databinding.ActivityForgotPasswordBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.Random;

public class ForgotPasswordActivity extends AppCompatActivity {

    private static final String TAG = "ForgotPassword";
    private ActivityForgotPasswordBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String generatedOtp = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityForgotPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        binding.btnSendOtp.setOnClickListener(v -> checkUserAndSendOtp());
        binding.btnVerifyOtp.setOnClickListener(v -> verifyOtp());
    }

    private void checkUserAndSendOtp() {
        String email = binding.etIdentifier.getText().toString().trim().toLowerCase();

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Please enter a valid registered email", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnSendOtp.setEnabled(false);

        // Check Firestore to see if the user is registered in the CivicConnect app
        db.collection("Users")
                .whereEqualTo("email", email)
                .limit(1)
                .get()
                .addOnCompleteListener(task -> {
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnSendOtp.setEnabled(true);

                    if (task.isSuccessful()) {
                        if (task.getResult() != null && !task.getResult().isEmpty()) {
                            // User is registered in CivicConnect! Now send the OTP.
                            Log.d(TAG, "User found in CivicConnect: " + email);
                            generateAndShowOtp(email);
                        } else {
                            // No user found with this email in CivicConnect database
                            Toast.makeText(ForgotPasswordActivity.this, 
                                "Account not found. This email is not registered with CivicConnect.", 
                                Toast.LENGTH_LONG).show();
                        }
                    } else {
                        // Handle Firestore error (e.g., connection or rules issue)
                        String error = task.getException() != null ? task.getException().getMessage() : "Database error";
                        Log.e(TAG, "Firestore error: " + error);
                        Toast.makeText(ForgotPasswordActivity.this, "Error: " + error, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void generateAndShowOtp(String targetEmail) {
        Random random = new Random();
        generatedOtp = String.format("%06d", random.nextInt(1000000));
        
        binding.otpSection.setVisibility(View.VISIBLE);
        binding.btnSendOtp.setText("Resend OTP");
        
        // In a production app, you would send this via an email service.
        // For development, we show it in a Toast.
        Toast.makeText(this, "OTP generated for " + targetEmail + "\nCODE: " + generatedOtp, Toast.LENGTH_LONG).show();
    }

    private void verifyOtp() {
        String enteredOtp = binding.etOtp.getText().toString().trim();
        if (enteredOtp.isEmpty()) {
            Toast.makeText(this, "Please enter the OTP", Toast.LENGTH_SHORT).show();
            return;
        }

        if (enteredOtp.equals(generatedOtp)) {
            Toast.makeText(this, "OTP Verified!", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, ResetPasswordActivity.class);
            // Passing verification state to the next activity
            intent.putExtra("user_email", binding.etIdentifier.getText().toString().trim().toLowerCase());
            intent.putExtra("otp_verified", true);
            startActivity(intent);
            finish();
        } else {
            Toast.makeText(this, "Incorrect OTP code. Please try again.", Toast.LENGTH_SHORT).show();
        }
    }
}
