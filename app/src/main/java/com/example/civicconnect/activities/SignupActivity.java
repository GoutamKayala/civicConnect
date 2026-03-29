package com.example.civicconnect.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.civicconnect.databinding.ActivitySignupBinding;
import com.example.civicconnect.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;

public class SignupActivity extends AppCompatActivity {

    private static final String TAG = "SignupActivity";
    private ActivitySignupBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySignupBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        
        FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(true)
                .build();
        db.setFirestoreSettings(settings);

        String[] roles = {"User", "Municipal Officer", "Commissioner"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, roles);
        binding.spinnerRole.setAdapter(adapter);

        binding.btnSignup.setOnClickListener(v -> signupUser());
        binding.tvGoToLogin.setOnClickListener(v -> finish());
    }

    private void signupUser() {
        String name = binding.etName.getText().toString().trim();
        String rawEmail = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();
        String role = binding.spinnerRole.getText().toString().trim();
        String area = binding.etArea.getText().toString().trim();

        if (name.isEmpty() || rawEmail.isEmpty() || password.isEmpty() || role.isEmpty() || area.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // Enforce that email contains only lowercase letters
        if (!rawEmail.equals(rawEmail.toLowerCase())) {
            Toast.makeText(this, "Email must contain only lower case letters", Toast.LENGTH_SHORT).show();
            return;
        }

        String email = rawEmail.toLowerCase();

        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnSignup.setEnabled(false);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        String uid = mAuth.getCurrentUser().getUid();
                        User user = new User(uid, name, email, role, area);
                        saveUserToFirestore(user);
                    } else {
                        binding.progressBar.setVisibility(View.GONE);
                        binding.btnSignup.setEnabled(true);
                        String errorMsg = task.getException() != null ? task.getException().getMessage() : "Signup failed";
                        Toast.makeText(SignupActivity.this, "Signup failed: " + errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveUserToFirestore(User user) {
        db.collection("Users").document(user.getUserId()).set(user)
                .addOnSuccessListener(aVoid -> {
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(SignupActivity.this, "Signup successful", Toast.LENGTH_SHORT).show();
                    Intent intent;
                    if ("Municipal Officer".equals(user.getRole())) {
                        intent = new Intent(SignupActivity.this, OfficerDashboardActivity.class);
                    } else if ("Commissioner".equals(user.getRole())) {
                        intent = new Intent(SignupActivity.this, CommissionerDashboardActivity.class);
                    } else {
                        intent = new Intent(SignupActivity.this, UserHomeActivity.class);
                    }
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnSignup.setEnabled(true);
                    Toast.makeText(SignupActivity.this, "Error saving profile: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}
