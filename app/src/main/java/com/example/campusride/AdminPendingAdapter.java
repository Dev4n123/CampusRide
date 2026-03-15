package com.example.campusride;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AdminPendingAdapter
        extends RecyclerView.Adapter<AdminPendingAdapter.VH> {

    Context context;
    List<AdminRequestModel> list;

    public AdminPendingAdapter(Context context, List<AdminRequestModel> list) {
        this.context = context;
        this.list    = list;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_admin_pending_request, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        AdminRequestModel m = list.get(position);

        h.tvStudentName.setText(m.studentName != null ? m.studentName : "Loading...");
        h.tvRegNo.setText(m.studentRegNo  != null ? m.studentRegNo  : "-");
        h.tvPhone.setText(m.studentPhone  != null ? m.studentPhone  : "-");
        h.tvRoute.setText(m.routeName     != null ? m.routeName     : "-");
        h.tvStop.setText(m.selectedStop   != null ? m.selectedStop  : "-");
        h.tvFee.setText(m.fee > 0 ? "₹" + (int) m.fee : "-");

        if (m.timestamp > 0)
            h.tvDate.setText(new SimpleDateFormat("dd MMM yyyy",
                    Locale.getDefault()).format(new Date(m.timestamp)));

        // Load profile photo
        if (m.studentPhotoUrl != null && !m.studentPhotoUrl.isEmpty()) {
            Glide.with(context)
                    .load(m.studentPhotoUrl)
                    .circleCrop()
                    .skipMemoryCache(true)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .placeholder(R.drawable.ic_profile)
                    .error(R.drawable.ic_profile)
                    .into(h.ivAvatar);
            h.tvAvatarInitial.setVisibility(View.GONE);
            h.ivAvatar.setVisibility(View.VISIBLE);
        } else {
            h.ivAvatar.setVisibility(View.GONE);
            h.tvAvatarInitial.setVisibility(View.VISIBLE);
            if (m.studentName != null && !m.studentName.isEmpty())
                h.tvAvatarInitial.setText(
                        String.valueOf(m.studentName.charAt(0)).toUpperCase());
            else
                h.tvAvatarInitial.setText("?");
        }

        // Fill morningPickup & eveningDrop with selectedStop if empty
        if (m.morningPickup == null || m.morningPickup.isEmpty())
            m.morningPickup = m.selectedStop;
        if (m.eveningDrop == null || m.eveningDrop.isEmpty())
            m.eveningDrop = m.selectedStop;

        // ✅ Card tap → opens bottom sheet WITH approve/reject buttons
        h.itemView.setOnClickListener(v ->
                AdminRequestBottomSheet.show(context, m, "APPROVE", () -> {
                    int pos = h.getAdapterPosition();
                    if (pos >= 0 && pos < list.size()) {
                        list.remove(pos);
                        notifyItemRemoved(pos);
                    }
                    if (context instanceof PendingListActivity)
                        ((PendingListActivity) context).loadBusServiceRequests(); // ✅ FIXED
                }));

        // ✅ APPROVE button
        h.btnApprove.setOnClickListener(v -> {
            v.setPressed(true);
            AdminRequestBottomSheet.approveRequest(context, m, () -> {
                int pos = h.getAdapterPosition();
                if (pos >= 0 && pos < list.size()) {
                    list.remove(pos);
                    notifyItemRemoved(pos);
                }
                if (context instanceof PendingListActivity)
                    ((PendingListActivity) context).loadBusServiceRequests(); // ✅ FIXED
            });
        });

        // ✅ REJECT button
        h.btnReject.setOnClickListener(v -> {
            v.setPressed(true);
            AdminRequestBottomSheet.showRejectDialog(context, m, () -> {
                int pos = h.getAdapterPosition();
                if (pos >= 0 && pos < list.size()) {
                    list.remove(pos);
                    notifyItemRemoved(pos);
                }
                if (context instanceof PendingListActivity)
                    ((PendingListActivity) context).loadBusServiceRequests(); // ✅ FIXED
            });
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView    ivAvatar;
        TextView     tvAvatarInitial;
        TextView     tvStudentName, tvRegNo, tvPhone;
        TextView     tvRoute, tvStop, tvFee, tvDate;
        LinearLayout btnApprove, btnReject;

        VH(View v) {
            super(v);
            ivAvatar        = v.findViewById(R.id.ivAvatar);
            tvAvatarInitial = v.findViewById(R.id.tvAvatarInitial);
            tvStudentName   = v.findViewById(R.id.tvStudentName);
            tvRegNo         = v.findViewById(R.id.tvRegNo);
            tvPhone         = v.findViewById(R.id.tvPhone);
            tvRoute         = v.findViewById(R.id.tvRoute);
            tvStop          = v.findViewById(R.id.tvStop);
            tvFee           = v.findViewById(R.id.tvFee);
            tvDate          = v.findViewById(R.id.tvDate);
            btnApprove      = v.findViewById(R.id.btnApprove);
            btnReject       = v.findViewById(R.id.btnReject);
        }
    }
}