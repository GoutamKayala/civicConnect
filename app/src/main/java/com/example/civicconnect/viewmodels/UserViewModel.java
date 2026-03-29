package com.example.civicconnect.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.example.civicconnect.models.User;
import com.google.firebase.firestore.FirebaseFirestore;

public class UserViewModel extends ViewModel {
    private MutableLiveData<User> userLiveData = new MutableLiveData<>();
    private FirebaseFirestore db = FirebaseFirestore.getInstance();

    public LiveData<User> getUserData(String uid) {
        db.collection("Users").document(uid).addSnapshotListener((value, error) -> {
            if (value != null && value.exists()) {
                userLiveData.setValue(value.toObject(User.class));
            }
        });
        return userLiveData;
    }
}
