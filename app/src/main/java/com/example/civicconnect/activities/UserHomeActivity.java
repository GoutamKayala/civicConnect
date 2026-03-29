package com.example.civicconnect.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.civicconnect.R;
import com.example.civicconnect.adapters.ComplaintAdapter;
import com.example.civicconnect.databinding.ActivityUserHomeBinding;
import com.example.civicconnect.models.Complaint;
import com.example.civicconnect.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class UserHomeActivity extends AppCompatActivity {

    private static final String TAG = "UserHomeActivity";
    private ActivityUserHomeBinding binding;
    private ComplaintAdapter adapter;
    private List<Complaint> complaintList = new ArrayList<>();
    private FirebaseFirestore db;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityUserHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getUid();

        if (userId == null) {
            startActivity(new Intent(this, RoleSelectionActivity.class));
            finish();
            return;
        }

        setupRecyclerView();
        loadUserInfo();
        loadComplaints();
        setupBottomNavigation();

        binding.btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(UserHomeActivity.this, RoleSelectionActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                binding.homeLayout.setVisibility(View.VISIBLE);
                binding.profileLayout.setVisibility(View.GONE);
                binding.toolbar.setTitle("CivicConnect");
                return true;
            } else if (itemId == R.id.nav_upload) {
                startActivity(new Intent(UserHomeActivity.this, ReportComplaintActivity.class));
                return false; // Don't select this item as it opens new activity
            } else if (itemId == R.id.nav_profile) {
                binding.homeLayout.setVisibility(View.GONE);
                binding.profileLayout.setVisibility(View.VISIBLE);
                binding.toolbar.setTitle("Profile");
                updateProfileStats();
                return true;
            }
            return false;
        });
    }

    private void setupRecyclerView() {
        binding.rvComplaints.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ComplaintAdapter(complaintList, complaint -> {
            Intent intent = new Intent(UserHomeActivity.this, ComplaintDetailActivity.class);
            intent.putExtra("complaintId", complaint.getComplaintId());
            startActivity(intent);
        });
        binding.rvComplaints.setAdapter(adapter);
    }

    private void loadUserInfo() {
        db.collection("Users").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    User user = documentSnapshot.toObject(User.class);
                    if (user != null) {
                        binding.tvWelcome.setText("Welcome, " + user.getName());
                        binding.profileName.setText(user.getName());
                        binding.profileArea.setText("Area: " + (user.getArea() != null ? user.getArea() : "Not Specified"));
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error loading user info", e));
    }

    private void loadComplaints() {
        binding.progressBar.setVisibility(View.VISIBLE);
        
        db.collection("Complaints")
                .whereEqualTo("userId", userId)
                .addSnapshotListener((value, error) -> {
                    binding.progressBar.setVisibility(View.GONE);
                    if (error != null) {
                        Log.e(TAG, "Error loading complaints: " + error.getMessage(), error);
                        return;
                    }
                    if (value != null) {
                        complaintList.clear();
                        complaintList.addAll(value.toObjects(Complaint.class));
                        // Manual sort by timestamp (newest first)
                        Collections.sort(complaintList, (c1, c2) -> Long.compare(c2.getTimestamp(), c1.getTimestamp()));
                        adapter.notifyDataSetChanged();
                        updateProfileStats();
                    }
                });
    }

    private void updateProfileStats() {
        int submitted = complaintList.size();
        int completed = 0;
        for (Complaint c : complaintList) {
            if ("Completed".equals(c.getStatus())) {
                completed++;
            }
        }
        
        binding.tvSubmittedCount.setText(String.valueOf(submitted));
        binding.tvCompletedCount.setText(String.valueOf(completed));
        
        if (submitted > 0) {
            int progress = (completed * 100) / submitted;
            binding.profileProgressBar.setProgress(progress);
            binding.tvProgressPercent.setText(progress + "%");
        } else {
            binding.profileProgressBar.setProgress(0);
            binding.tvProgressPercent.setText("0%");
        }
    }
}
