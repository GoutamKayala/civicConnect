package com.example.civicconnect.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.example.civicconnect.models.Complaint;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.util.List;

public class ComplaintViewModel extends ViewModel {

    private MutableLiveData<List<Complaint>> complaints = new MutableLiveData<>();
    private FirebaseFirestore db = FirebaseFirestore.getInstance();

    public LiveData<List<Complaint>> getComplaintsForUser(String userId) {
        db.collection("Complaints")
                .whereEqualTo("userId", userId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        complaints.setValue(value.toObjects(Complaint.class));
                    }
                });
        return complaints;
    }

    public LiveData<List<Complaint>> getComplaintsForArea(String area) {
        db.collection("Complaints")
                .whereEqualTo("area", area)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        complaints.setValue(value.toObjects(Complaint.class));
                    }
                });
        return complaints;
    }

    public LiveData<List<Complaint>> getAllComplaints() {
        db.collection("Complaints")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        complaints.setValue(value.toObjects(Complaint.class));
                    }
                });
        return complaints;
    }
}
