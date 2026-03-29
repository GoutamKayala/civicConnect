package com.example.civicconnect.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.civicconnect.adapters.ComplaintAdapter;
import com.example.civicconnect.databinding.ActivityCommissionerDashboardBinding;
import com.example.civicconnect.models.Complaint;
import com.example.civicconnect.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.util.ArrayList;
import java.util.List;

public class CommissionerDashboardActivity extends AppCompatActivity {

    private static final String TAG = "CommissionerDashboard";
    private ActivityCommissionerDashboardBinding binding;
    private ComplaintAdapter adapter;
    private List<Complaint> allComplaints = new ArrayList<>();
    private List<Complaint> filteredComplaints = new ArrayList<>();
    private FirebaseFirestore db;
    private String selectedStatus = "All";
    private String areaFilterText = "";
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCommissionerDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getUid();

        setupRecyclerView();
        setupFilters();
        loadCommissionerInfo();
        loadAllComplaints();

        binding.btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(CommissionerDashboardActivity.this, RoleSelectionActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void setupRecyclerView() {
        binding.rvComplaints.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ComplaintAdapter(filteredComplaints, complaint -> {
            Intent intent = new Intent(CommissionerDashboardActivity.this, ComplaintDetailActivity.class);
            intent.putExtra("complaintId", complaint.getComplaintId());
            startActivity(intent);
        });
        binding.rvComplaints.setAdapter(adapter);
    }

    private void setupFilters() {
        String[] statusFilters = {"All", "Not Started", "Work in Progress", "Completed"};
        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, statusFilters);
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerStatusFilter.setAdapter(statusAdapter);

        binding.spinnerStatusFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedStatus = statusFilters[position];
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        binding.etAreaFilter.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                areaFilterText = s.toString().toLowerCase();
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void loadCommissionerInfo() {
        if (userId == null) return;
        db.collection("Users").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    User user = documentSnapshot.toObject(User.class);
                    if (user != null) {
                        binding.tvCommissionerArea.setText("Area: " + (user.getArea() != null ? user.getArea() : "All Districts"));
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error loading commissioner info", e));
    }

    private void loadAllComplaints() {
        db.collection("Complaints")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Toast.makeText(this, "Error loading complaints", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (value != null) {
                        allComplaints = value.toObjects(Complaint.class);
                        updateStats(allComplaints);
                        applyFilters();
                    }
                });
    }

    private void applyFilters() {
        filteredComplaints.clear();
        for (Complaint c : allComplaints) {
            boolean matchesStatus = selectedStatus.equals("All") || c.getStatus().equals(selectedStatus);
            boolean matchesArea = areaFilterText.isEmpty() || (c.getArea() != null && c.getArea().toLowerCase().contains(areaFilterText));
            
            if (matchesStatus && matchesArea) {
                filteredComplaints.add(c);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void updateStats(List<Complaint> complaints) {
        int total = complaints.size();
        int completed = 0;
        int pending = 0;

        for (Complaint c : complaints) {
            if ("Completed".equals(c.getStatus())) {
                completed++;
            } else {
                pending++;
            }
        }

        binding.tvTotal.setText(String.valueOf(total));
        binding.tvCompleted.setText(String.valueOf(completed));
        binding.tvPending.setText(String.valueOf(pending));
    }
}
