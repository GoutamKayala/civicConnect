package com.example.civicconnect.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.civicconnect.databinding.ActivityResetPasswordBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ResetPasswordActivity extends AppCompatActivity {

    private static final String TAG = "ResetPassword";
    private ActivityResetPasswordBinding binding;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityResetPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();

        binding.btnResetPassword.setOnClickListener(v -> resetPassword());
    }

    private void resetPassword() {
        String newPass = binding.etNewPassword.getText().toString().trim();
        String confirmPass = binding.etConfirmPassword.getText().toString().trim();

        if (newPass.isEmpty() || newPass.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!newPass.equals(confirmPass)) {
            Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnResetPassword.setEnabled(false);
        
        FirebaseUser user = mAuth.getCurrentUser();
        
        if (user != null) {
            // Updates the password in Firebase Authentication for the authenticated user
            user.updatePassword(newPass)
                .addOnCompleteListener(task -> {
                    binding.progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Password changed in Firebase! Please login with your new password.", Toast.LENGTH_LONG).show();
                        
                        // Sign out to ensure the user must log in with the new credentials
                        mAuth.signOut();
                        
                        Intent intent = new Intent(ResetPasswordActivity.this, RoleSelectionActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    } else {
                        binding.btnResetPassword.setEnabled(true);
                        Log.e(TAG, "Firebase Password Update Failed", task.getException());
                        Toast.makeText(this, "Update Failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
        } else {
            // Note: In a production app, the OTP verification (like Phone Auth) 
            // should sign the user in before they reach this page.
            binding.progressBar.setVisibility(View.GONE);
            binding.btnResetPassword.setEnabled(true);
            Toast.makeText(this, "Error: Authenticated session not found. Reset cancelled.", Toast.LENGTH_LONG).show();
        }
    }
}
