package com.example.campusride;

import android.app.Dialog;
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
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.List;

public class AllRequestsAdapter
        extends RecyclerView.Adapter<AllRequestsAdapter.VH> {

    Context context;
    List<AllRequestModel> list;

    public AllRequestsAdapter(Context context, List<AllRequestModel> list) {
        this.context = context;
        this.list    = list;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_all_request, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        AllRequestModel m = list.get(position);

        h.tvStudentName.setText(m.studentName != null ? m.studentName : "-");
        h.tvRegNo.setText(m.studentRegNo != null ? m.studentRegNo : "-");
        h.tvBus.setText(m.busNumber != null ? m.busNumber : "-");
        h.tvRoute.setText(m.routeName != null ? m.routeName : "-");
        h.tvStop.setText(m.selectedStop != null ? m.selectedStop : "-");
        h.tvFee.setText(m.fee > 0 ? "₹" + (int) m.fee : "-");

        // ✅ Status badge — always white text
        String status = m.status != null ? m.status.toUpperCase() : "PENDING";
        h.tvStatus.setText(status);
        h.tvStatus.setTextColor(0xFFFFFFFF);

        switch (status) {
            case "APPROVED":
                h.tvStatus.setBackgroundResource(R.drawable.badge_approved_bg);
                h.ivStatusIcon.setImageResource(R.drawable.ic_check_circle);
                h.ivStatusIcon.setColorFilter(0xFF2E7D32);
                break;
            case "REJECTED":
                h.tvStatus.setBackgroundResource(R.drawable.badge_rejected_bg);
                h.ivStatusIcon.setImageResource(R.drawable.ic_close);
                h.ivStatusIcon.setColorFilter(0xFFD32F2F);
                break;
            default: // PENDING
                h.tvStatus.setBackgroundResource(R.drawable.badge_pending_bg);
                h.ivStatusIcon.setImageResource(R.drawable.ic_notifications);
                h.ivStatusIcon.setColorFilter(0xFFE65100);
                break;
        }

        h.btnViewDetails.setOnClickListener(v -> showDetailSheet(m));
    }

    @Override
    public int getItemCount() { return list.size(); }

    private void showDetailSheet(AllRequestModel m) {
        BottomSheetDialog dialog = new BottomSheetDialog(context);
        View view = LayoutInflater.from(context)
                .inflate(R.layout.bottom_sheet_all_request_detail, null);
        dialog.setContentView(view);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.getBehavior().setSkipCollapsed(true);

        // Status header colour
        LinearLayout headerLayout = view.findViewById(R.id.layoutDetailHeader);
        TextView tvHeaderStatus   = view.findViewById(R.id.tvHeaderStatus);
        String status = m.status != null ? m.status.toUpperCase() : "PENDING";
        tvHeaderStatus.setText("Status: " + capitalize(status));
        if (headerLayout != null) {
            switch (status) {
                case "APPROVED":
                    headerLayout.setBackgroundColor(0xFF2E7D32); break;
                case "REJECTED":
                    headerLayout.setBackgroundColor(0xFFD32F2F); break;
                default:
                    headerLayout.setBackgroundColor(0xFFE65100); break;
            }
        }

        // Close
        TextView tvClose = view.findViewById(R.id.tvClose);
        if (tvClose != null) tvClose.setOnClickListener(v -> dialog.dismiss());

        // Personal Info
        setText(view, R.id.tvStudentName, m.studentName);
        setText(view, R.id.tvRegNo,       m.studentRegNo);
        setText(view, R.id.tvPhone,       m.studentPhone);
        setText(view, R.id.tvAddress,     m.studentAddress);

        // Parent Info
        setText(view, R.id.tvParentName,  m.parentName);
        setText(view, R.id.tvParentPhone, m.parentPhone);

        // Bus & Route Info
        setText(view, R.id.tvBusNumber,    m.busNumber);
        setText(view, R.id.tvRouteName,    m.routeName);
        setText(view, R.id.tvSector,       m.sector);
        setText(view, R.id.tvSelectedStop, m.selectedStop);

        String stop = m.selectedStop != null && !m.selectedStop.isEmpty()
                ? m.selectedStop : "-";
        setText(view, R.id.tvMorningPickup,
                m.morningPickup != null && !m.morningPickup.isEmpty()
                        ? m.morningPickup : stop);
        setText(view, R.id.tvEveningDrop,
                m.eveningDrop != null && !m.eveningDrop.isEmpty()
                        ? m.eveningDrop : stop);

        // Fee Info
        setText(view, R.id.tvFee,
                m.fee > 0 ? "₹" + (int) m.fee : "Not set");
        String ps = m.paymentStatus != null && !m.paymentStatus.isEmpty()
                ? m.paymentStatus : "PENDING";
        setText(view, R.id.tvPaymentStatus, ps);
        TextView tvPay = view.findViewById(R.id.tvPaymentStatus);
        if (tvPay != null)
            tvPay.setTextColor("PAID".equalsIgnoreCase(ps)
                    ? 0xFF2E7D32 : 0xFFE53935);

        // ID Card
        ImageView ivIdCard = view.findViewById(R.id.ivIdCard);
        if (ivIdCard != null && m.idCardUrl != null && !m.idCardUrl.isEmpty()) {
            Glide.with(context).load(m.idCardUrl)
                    .placeholder(R.drawable.ic_profile)
                    .error(R.drawable.ic_profile)
                    .into(ivIdCard);
            ivIdCard.setOnClickListener(v -> {
                Dialog imgDialog = new Dialog(context,
                        android.R.style.Theme_Black_NoTitleBar_Fullscreen);
                ImageView full = new ImageView(context);
                full.setScaleType(ImageView.ScaleType.FIT_CENTER);
                Glide.with(context).load(m.idCardUrl).into(full);
                imgDialog.setContentView(full);
                full.setOnClickListener(vv -> imgDialog.dismiss());
                imgDialog.show();
            });
        }

        // Bottom status banner
        TextView tvStatusBanner = view.findViewById(R.id.tvStatusBanner);
        if (tvStatusBanner != null) {
            tvStatusBanner.setText("This request has been " + status);
            switch (status) {
                case "APPROVED":
                    tvStatusBanner.setBackgroundColor(0xFF2E7D32); break;
                case "REJECTED":
                    tvStatusBanner.setBackgroundColor(0xFFD32F2F); break;
                default:
                    tvStatusBanner.setBackgroundColor(0xFFE65100); break;
            }
        }

        dialog.show();
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.charAt(0) + s.substring(1).toLowerCase();
    }

    private void setText(View root, int id, String value) {
        TextView tv = root.findViewById(id);
        if (tv != null)
            tv.setText(value != null && !value.isEmpty() ? value : "-");
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView     tvStudentName, tvRegNo, tvBus, tvRoute,
                tvStop, tvFee, tvStatus;
        ImageView    ivStatusIcon;
        LinearLayout btnViewDetails;

        VH(View v) {
            super(v);
            tvStudentName  = v.findViewById(R.id.tvStudentName);
            tvRegNo        = v.findViewById(R.id.tvRegNo);
            tvBus          = v.findViewById(R.id.tvBus);
            tvRoute        = v.findViewById(R.id.tvRoute);
            tvStop         = v.findViewById(R.id.tvStop);
            tvFee          = v.findViewById(R.id.tvFee);
            tvStatus       = v.findViewById(R.id.tvStatus);
            ivStatusIcon   = v.findViewById(R.id.ivStatusIcon);
            btnViewDetails = v.findViewById(R.id.btnViewDetails);
        }
    }
}