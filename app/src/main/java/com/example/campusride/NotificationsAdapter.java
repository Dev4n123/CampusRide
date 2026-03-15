package com.example.campusride;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotificationsAdapter extends RecyclerView.Adapter<NotificationsAdapter.VH> {

    private final Context context;
    private final List<NotificationModel> list; // filtered list shown in RecyclerView

    public NotificationsAdapter(Context context, List<NotificationModel> list) {
        this.context = context;
        this.list    = list;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_notification, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        NotificationModel m = list.get(position);

        h.txtTitle.setText(m.title != null ? m.title : "");
        h.txtMessage.setText(m.message != null ? m.message : "");

        // Format timestamp
        if (m.timestamp > 0) {
            String time = new SimpleDateFormat("dd MMM yyyy • hh:mm a",
                    Locale.getDefault()).format(new Date(m.timestamp));
            h.txtTime.setText(time);
        } else {
            h.txtTime.setText("Just now");
        }

        // ── UNREAD STYLING ────────────────────────────────────────────
        if (!m.is_read) {
            h.unreadDot.setVisibility(View.VISIBLE);
            h.unreadBar.setVisibility(View.VISIBLE);
            h.btnMarkRead.setVisibility(View.VISIBLE);
            // Slightly tinted background for unread
            h.card.setCardBackgroundColor(
                    context.getResources().getColor(android.R.color.white));
            h.card.setCardElevation(4f);
        } else {
            h.unreadDot.setVisibility(View.GONE);
            h.unreadBar.setVisibility(View.GONE);
            h.btnMarkRead.setVisibility(View.GONE);
            h.card.setCardBackgroundColor(0xFFF9F9F9);
            h.card.setCardElevation(1f);
        }

        // ── MARK AS READ ──────────────────────────────────────────────
        h.btnMarkRead.setOnClickListener(v ->
                FirebaseFirestore.getInstance()
                        .collection("notifications")
                        .document(m.id)
                        .update("is_read", true));

        // Also mark as read when card is clicked
        h.card.setOnClickListener(v -> {
            if (!m.is_read) {
                FirebaseFirestore.getInstance()
                        .collection("notifications")
                        .document(m.id)
                        .update("is_read", true);
            }
        });

        // ── DELETE WITH CONFIRMATION ──────────────────────────────────
        h.btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(context)
                    .setTitle("Delete Notification")
                    .setMessage("Are you sure you want to delete this notification?\n\n\""
                            + (m.title != null ? m.title : "") + "\"")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        FirebaseFirestore.getInstance()
                                .collection("notifications")
                                .document(m.id)
                                .delete();
                        // Real-time listener in Activity will auto-refresh the list
                    })
                    .setNegativeButton("Cancel", null) // dismiss, do nothing
                    .setIcon(android.R.drawable.ic_dialog_alert)
                    .show();
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    // ─────────────────────────────────────────────────────────────────
    static class VH extends RecyclerView.ViewHolder {
        CardView card;
        TextView txtTitle, txtMessage, txtTime;
        View unreadDot, unreadBar;
        Button btnMarkRead;
        ImageView btnDelete;

        VH(@NonNull View v) {
            super(v);
            card        = (CardView) v; // root is CardView
            txtTitle    = v.findViewById(R.id.txtTitle);
            txtMessage  = v.findViewById(R.id.txtMessage);
            txtTime     = v.findViewById(R.id.txtTime);
            unreadDot   = v.findViewById(R.id.unreadDot);
            unreadBar   = v.findViewById(R.id.unreadBar);
            btnMarkRead = v.findViewById(R.id.btnMarkRead);
            btnDelete   = v.findViewById(R.id.btnDelete);
        }
    }
}