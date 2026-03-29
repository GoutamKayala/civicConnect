package com.example.civicconnect.utils;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

public class FirebaseUtils {
    public static FirebaseAuth getAuth() {
        return FirebaseAuth.getInstance();
    }

    public static FirebaseFirestore getFirestore() {
        return FirebaseFirestore.getInstance();
    }

    public static FirebaseStorage getStorage() {
        return FirebaseStorage.getInstance();
    }

    public static CollectionReference getUsersCollection() {
        return getFirestore().collection("Users");
    }

    public static CollectionReference getComplaintsCollection() {
        return getFirestore().collection("Complaints");
    }

    public static String getCurrentUserId() {
        return getAuth().getUid();
    }
}
