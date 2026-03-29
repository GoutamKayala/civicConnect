package com.example.civicconnect.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.civicconnect.databinding.ActivityLoginBinding;
import com.example.civicconnect.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";
    private ActivityLoginBinding binding;
    private FirebaseAuth mAuth;
    private String selectedRole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        selectedRole = getIntent().getStringExtra("selectedRole");

        if (selectedRole == null) {
            startActivity(new Intent(this, RoleSelectionActivity.class));
            finish();
            return;
        }

        updateUIForRole();

        binding.btnLogin.setOnClickListener(v -> loginUser());
        binding.tvGoToSignup.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, SignupActivity.class));
        });
        
        binding.tvForgotPassword.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class));
        });
    }

    private void updateUIForRole() {
        binding.toolbarTitle.setText(selectedRole + " Login");
        if ("User".equals(selectedRole)) {
            binding.loginHeader.setText("Citizen Login");
        } else if ("Municipal Officer".equals(selectedRole)) {
            binding.loginHeader.setText("Officer Login");
        } else {
            binding.loginHeader.setText("Commissioner Login");
        }
    }

    private void loginUser() {
        // Standardize email to lowercase to match the Signup/Forgot Password logic
        String email = binding.etEmail.getText().toString().trim().toLowerCase();
        String password = binding.etPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnLogin.setEnabled(false);

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        checkUserRole(mAuth.getCurrentUser().getUid());
                    } else {
                        binding.progressBar.setVisibility(View.GONE);
                        binding.btnLogin.setEnabled(true);
                        String errorMsg = task.getException() != null ? task.getException().getMessage() : "Authentication failed";
                        Log.e(TAG, "Login Error: ", task.getException());
                        Toast.makeText(LoginActivity.this, "Login failed: " + errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void checkUserRole(String uid) {
        FirebaseFirestore.getInstance().collection("Users").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    binding.progressBar.setVisibility(View.GONE);
                    if (documentSnapshot.exists()) {
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null) {
                            // Verify if the user's actual role matches the selected role
                            if (!user.getRole().equalsIgnoreCase(selectedRole)) {
                                mAuth.signOut();
                                binding.btnLogin.setEnabled(true);
                                Toast.makeText(this, "Access Denied: You are not registered as " + selectedRole, Toast.LENGTH_LONG).show();
                                return;
                            }

                            Intent intent;
                            if ("Municipal Officer".equalsIgnoreCase(user.getRole())) {
                                intent = new Intent(LoginActivity.this, OfficerDashboardActivity.class);
                            } else if ("Commissioner".equalsIgnoreCase(user.getRole())) {
                                intent = new Intent(LoginActivity.this, CommissionerDashboardActivity.class);
                            } else {
                                intent = new Intent(LoginActivity.this, UserHomeActivity.class);
                            }
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                            finish();
                        }
                    } else {
                        binding.btnLogin.setEnabled(true);
                        Toast.makeText(LoginActivity.this, "User data not found in database", Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnLogin.setEnabled(true);
                    Log.e(TAG, "Firestore Fetch Error: ", e);
                    Toast.makeText(LoginActivity.this, "Error fetching user profile: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}
