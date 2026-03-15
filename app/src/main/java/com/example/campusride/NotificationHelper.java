package com.example.campusride;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class NotificationHelper {

    private static final FirebaseFirestore db = FirebaseFirestore.getInstance();

    /**
     * Send notification to ALL students
     * Used when a new bus is added (everyone should know)
     */
    public static void notifyAllStudents(String title, String message, String type) {

        // Get all students from users collection
        db.collection("users")
                .whereEqualTo("role", "student") // Adjust field name if different
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    // For each student, create a notification
                    querySnapshot.forEach(doc -> {
                        String studentId = doc.getId();
                        createNotification(studentId, title, message, type);
                    });
                })
                .addOnFailureListener(e -> {
                    // Handle error silently or log
                });
    }

    /**
     * Send notification to ALL staff members
     */
    public static void notifyAllStaff(String title, String message, String type) {

        db.collection("users")
                .whereEqualTo("role", "staff") // Adjust field name if different
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    querySnapshot.forEach(doc -> {
                        String staffId = doc.getId();
                        createNotification(staffId, title, message, type);
                    });
                });
    }

    /**
     * Send notification to both students AND staff
     */
    public static void notifyAllUsers(String title, String message, String type) {
        notifyAllStudents(title, message, type);
        notifyAllStaff(title, message, type);
    }

    /**
     * Create a single notification for a specific user
     */
    public static void createNotification(String userId, String title, String message, String type) {

        Map<String, Object> notification = new HashMap<>();
        notification.put("student_id", userId); // Your existing field name
        notification.put("title", title);
        notification.put("message", message);
        notification.put("type", type);
        notification.put("timestamp", System.currentTimeMillis());
        notification.put("is_read", false);

        db.collection("notifications")
                .add(notification)
                .addOnSuccessListener(documentReference -> {
                    // Notification created successfully
                })
                .addOnFailureListener(e -> {
                    // Handle error
                });
    }

    /**
     * Save notification when a new bus is added
     * Sends to ALL students and staff
     */
    public static void saveBusAddedNotification(String busNumber, String sector, String routeName) {

        String title = "🚌 New Bus Added";
        String message = "Bus " + busNumber + " has been added to " + routeName +
                " (" + sector + "). Check it out!";
        String type = "BUS_ADDED";

        notifyAllUsers(title, message, type);
    }

    /**
     * Save notification when a route is updated
     */
    public static void saveRouteUpdatedNotification(String busNumber, String routeName) {

        String title = "📍 Route Updated";
        String message = "Route " + routeName + " (Bus " + busNumber + ") has been updated.";
        String type = "ROUTE_UPDATED";

        notifyAllUsers(title, message, type);
    }

    /**
     * Save notification when a bus status changes (Active/Inactive)
     */
    public static void saveBusStatusNotification(String busNumber, String routeName, String status) {

        String title = status.equals("ACTIVE") ? "✅ Bus Activated" : "⚠️ Bus Deactivated";
        String message = "Bus " + busNumber + " (" + routeName + ") is now " + status + ".";
        String type = "BUS_STATUS";

        notifyAllUsers(title, message, type);
    }

    /**
     * Send notification to specific students (e.g., students on a specific route)
     */
    public static void notifySpecificStudents(String[] studentIds, String title, String message, String type) {

        for (String studentId : studentIds) {
            createNotification(studentId, title, message, type);
        }
    }
}