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
import com.example.civicconnect.databinding.ActivityOfficerDashboardBinding;
import com.example.civicconnect.models.Complaint;
import com.example.civicconnect.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class OfficerDashboardActivity extends AppCompatActivity {

    private static final String TAG = "OfficerDashboard";
    private ActivityOfficerDashboardBinding binding;
    private ComplaintAdapter adapter;
    private List<Complaint> complaintList = new ArrayList<>();
    private FirebaseFirestore db;
    private String userId;
    private String officerArea = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOfficerDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getUid();

        if (userId == null) {
            startActivity(new Intent(this, RoleSelectionActivity.class));
            finish();
            return;
        }

        setupRecyclerView();
        loadOfficerInfo();
        setupBottomNavigation();

        binding.btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(OfficerDashboardActivity.this, RoleSelectionActivity.class);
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
                binding.toolbar.setTitle("Officer Dashboard");
                return true;
            } else if (itemId == R.id.nav_profile) {
                binding.homeLayout.setVisibility(View.GONE);
                binding.profileLayout.setVisibility(View.VISIBLE);
                binding.toolbar.setTitle("Officer Profile");
                updateProfileStats();
                return true;
            }
            return false;
        });
    }

    private void setupRecyclerView() {
        binding.rvComplaints.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ComplaintAdapter(complaintList, complaint -> {
            Intent intent = new Intent(OfficerDashboardActivity.this, ComplaintDetailActivity.class);
            intent.putExtra("complaintId", complaint.getComplaintId());
            intent.putExtra("role", "Municipal Officer");
            startActivity(intent);
        });
        binding.rvComplaints.setAdapter(adapter);
    }

    private void loadOfficerInfo() {
        binding.progressBar.setVisibility(View.VISIBLE);
        db.collection("Users").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    User user = documentSnapshot.toObject(User.class);
                    if (user != null) {
                        officerArea = user.getArea() != null ? user.getArea().trim() : "";
                        binding.tvAreaInfo.setText("Area: " + (officerArea.isEmpty() ? "Not Assigned" : officerArea));
                        binding.profileName.setText(user.getName());
                        binding.profileArea.setText("Area: " + (officerArea.isEmpty() ? "Not Assigned" : officerArea));
                        
                        Log.d(TAG, "Officer info loaded. Area: " + officerArea);
                        loadComplaintsForArea();
                    } else {
                        binding.progressBar.setVisibility(View.GONE);
                        Log.e(TAG, "User document is null");
                    }
                })
                .addOnFailureListener(e -> {
                    binding.progressBar.setVisibility(View.GONE);
                    Log.e(TAG, "Error loading officer info", e);
                    Toast.makeText(this, "Failed to load profile", Toast.LENGTH_SHORT).show();
                });
    }

    private void loadComplaintsForArea() {
        if (officerArea.isEmpty()) {
            binding.progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "No area assigned to this officer", Toast.LENGTH_LONG).show();
            return;
        }

        Log.d(TAG, "Fetching complaints for area: " + officerArea);

        db.collection("Complaints")
                .whereEqualTo("area", officerArea)
                .addSnapshotListener((value, error) -> {
                    binding.progressBar.setVisibility(View.GONE);
                    if (error != null) {
                        Log.e(TAG, "Firestore Snapshot Error: ", error);
                        Toast.makeText(this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (value != null) {
                        complaintList.clear();
                        List<Complaint> items = value.toObjects(Complaint.class);
                        complaintList.addAll(items);
                        
                        Log.d(TAG, "Loaded " + complaintList.size() + " complaints for area: " + officerArea);
                        
                        // Sort by timestamp (newest first - top)
                        Collections.sort(complaintList, (c1, c2) -> Long.compare(c2.getTimestamp(), c1.getTimestamp()));
                        
                        adapter.notifyDataSetChanged();
                        updateProfileStats();
                        
                        if (complaintList.isEmpty()) {
                            Log.d(TAG, "No complaints found matching area: " + officerArea);
                        }
                    }
                });
    }

    private void updateProfileStats() {
        int total = complaintList.size();
        int completed = 0;
        for (Complaint c : complaintList) {
            if ("Completed".equals(c.getStatus())) {
                completed++;
            }
        }
        
        binding.tvTotalAssigned.setText(String.valueOf(total));
        binding.tvCompletedCount.setText(String.valueOf(completed));
        
        if (total > 0) {
            int progress = (completed * 100) / total;
            binding.profileProgressBar.setProgress(progress);
            binding.tvProgressPercent.setText(progress + "%");
        } else {
            binding.profileProgressBar.setProgress(0);
            binding.tvProgressPercent.setText("0%");
        }
    }
}
