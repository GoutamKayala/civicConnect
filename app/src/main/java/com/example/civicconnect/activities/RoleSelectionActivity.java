package com.example.civicconnect.activities;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.example.civicconnect.databinding.ActivityRoleSelectionBinding;

public class RoleSelectionActivity extends AppCompatActivity {

    private ActivityRoleSelectionBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRoleSelectionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.cardUser.setOnClickListener(v -> startLoginActivity("User"));
        binding.cardOfficer.setOnClickListener(v -> startLoginActivity("Municipal Officer"));
        binding.cardCommissioner.setOnClickListener(v -> startLoginActivity("Commissioner"));
    }

    private void startLoginActivity(String role) {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.putExtra("selectedRole", role);
        startActivity(intent);
    }
}
