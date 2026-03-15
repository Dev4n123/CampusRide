package com.example.campusride;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class AdminParentAdapter extends RecyclerView.Adapter<AdminParentAdapter.VH> {

    private Context context;
    private List<ParentModel> list;
    private AdminParentControlActivity activity;

    public AdminParentAdapter(Context context, List<ParentModel> list) {
        this.context = context;
        this.list = list;
        if (context instanceof AdminParentControlActivity) {
            this.activity = (AdminParentControlActivity) context;
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_admin_parent, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        ParentModel pm = list.get(position);

        holder.tvStudentName.setText(pm.getStudentName() != null ? pm.getStudentName() : "No Registration Found");
        holder.tvStudentRegId.setText(pm.getStudentRegNo() != null ? pm.getStudentRegNo() : "ID: N/A");

        String busStr = pm.getBusNumber() != null ? pm.getBusNumber() : "No Bus";
        String sectorStr = pm.getSector() != null ? pm.getSector() : "N/A";
        holder.tvBusSector.setText(busStr + " • " + sectorStr);
        holder.tvStopName.setText(pm.getStopName() != null ? pm.getStopName() : "N/A");

        holder.tvParentName.setText(pm.getUsername());
        holder.tvParentPhone.setText(pm.getPhone());

        // Status Tag
        boolean isPaid = "PAID".equals(pm.getPaymentStatus());
        holder.tvPaymentStatus.setText(isPaid ? "PAID" : "PENDING");
        holder.tvPaymentStatus.setBackgroundResource(isPaid ? R.drawable.bg_status_paid : R.drawable.bg_status_pending);
        holder.tvPaymentStatus.setTextColor(isPaid ? 0xFF2E7D32 : 0xFFD32F2F);

        // Actions
        holder.btnCall.setOnClickListener(v -> {
            if (pm.getPhone() != null) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + pm.getPhone()));
                context.startActivity(intent);
            }
        });

        holder.btnEmail.setOnClickListener(v -> {
            if (pm.getEmail() != null) {
                Intent intent = new Intent(Intent.ACTION_SENDTO);
                intent.setData(Uri.parse("mailto:" + pm.getEmail()));
                context.startActivity(Intent.createChooser(intent, "Send Email"));
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (activity != null) {
                activity.showStudentDetails(pm);
            }
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvStudentName, tvStudentRegId, tvPaymentStatus, tvBusSector, tvStopName;
        TextView tvParentName, tvParentPhone;
        View btnCall, btnEmail;

        VH(View v) {
            super(v);
            tvStudentName = v.findViewById(R.id.tvStudentName);
            tvStudentRegId = v.findViewById(R.id.tvStudentRegId);
            tvPaymentStatus = v.findViewById(R.id.tvPaymentStatus);
            tvBusSector = v.findViewById(R.id.tvBusSector);
            tvStopName = v.findViewById(R.id.tvStopName);
            tvParentName = v.findViewById(R.id.tvParentName);
            tvParentPhone = v.findViewById(R.id.tvParentPhone);
            btnCall = v.findViewById(R.id.btnCall);
            btnEmail = v.findViewById(R.id.btnEmail);
        }
    }
}
