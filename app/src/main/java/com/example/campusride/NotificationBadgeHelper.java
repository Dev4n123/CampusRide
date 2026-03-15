package com.example.campusride;

/**
 * Manages the global unread notification count so the bell badge
 * and menu badge stay in sync across all activities.
 *
 * Usage:
 *   NotificationBadgeHelper.startListening(userId) — call once in your
 *   base activity's onStart() or wherever you initialise the session.
 *   NotificationBadgeHelper.stop()                 — call in onDestroy().
 *
 * Any activity that extends BaseStudentActivity automatically gets the
 * badge updated because BaseStudentActivity calls setNotificationCount()
 * which reads from this helper.
 */

import android.app.Activity;
import android.view.View;
import android.widget.TextView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

public class NotificationBadgeHelper {

    private static ListenerRegistration reg;
    private static int unreadCount = 0;
    private static OnUnreadCountChanged callback;

    public interface OnUnreadCountChanged {
        void onCountChanged(int count);
    }

    /** Call once when user logs in. Keeps a persistent real-time count. */
    public static void startListening(String userId, OnUnreadCountChanged cb) {
        callback = cb;
        stop(); // clear any old listener

        reg = FirebaseFirestore.getInstance()
                .collection("notifications")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("is_read", false)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) return;
                    unreadCount = snap.size();
                    if (callback != null) callback.onCountChanged(unreadCount);
                });
    }

    public static void stop() {
        if (reg != null) { reg.remove(); reg = null; }
    }

    public static int getUnreadCount() { return unreadCount; }

    /**
     * Applies the badge to a TextView that overlays the bell icon.
     * Pass the badge TextView; this method shows/hides and sets count.
     */
    public static void applyBadge(TextView badge, int count) {
        if (badge == null) return;
        if (count > 0) {
            badge.setVisibility(View.VISIBLE);
            badge.setText(count > 99 ? "99+" : String.valueOf(count));
        } else {
            badge.setVisibility(View.GONE);
        }
    }
}