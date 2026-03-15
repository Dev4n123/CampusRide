package com.example.campusride;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.Map;

public class FirestoreUserRepository {

    private final FirebaseFirestore db;

    public FirestoreUserRepository() {
        db = FirebaseFirestore.getInstance();
    }

    // =====================================================
    // CREATE / UPDATE USER
    // =====================================================
    public void saveUser(String userId, Map<String, Object> data) {
        db.collection("users")
                .document(userId)
                .set(data, SetOptions.merge());
    }

    // =====================================================
    // GET USER BY ID
    // =====================================================
    public void getUser(String userId,
                        com.google.firebase.firestore.EventListener<com.google.firebase.firestore.DocumentSnapshot> listener) {

        db.collection("users")
                .document(userId)
                .addSnapshotListener(listener);
    }
}
