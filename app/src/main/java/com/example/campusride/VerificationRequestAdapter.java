package com.example.campusride;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;

public class VerificationRequestAdapter
        extends RecyclerView.Adapter<VerificationRequestAdapter.VH> {

    Context context;
    Cursor cursor;
    DatabaseHelper db;

    public VerificationRequestAdapter(Context context, Cursor cursor) {
        this.context = context;
        this.cursor = cursor;
        this.db = new DatabaseHelper(context);
    }

    @Override
    public VH onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_verification_request, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(VH h, int position) {
        cursor.moveToPosition(position);

        // ✅ CORRECT COLUMN MAPPING
        int rowId     = cursor.getInt(0); // sbr.id
        int studentId = cursor.getInt(1); // student_id
        int requestId = cursor.getInt(2); // request_id

        String name   = cursor.getString(3);
        String regNo  = cursor.getString(4);
        String phone  = cursor.getString(5);
        String bus    = cursor.getString(6) + " - " + cursor.getString(7);
        String idCard = cursor.getString(8);

        h.tvName.setText(name);
        h.tvReg.setText(regNo);
        h.tvPhone.setText(phone);
        h.tvBus.setText(bus);

        // 👁️ VIEW ID CARD
        h.btnViewId.setOnClickListener(v -> {
            Intent i = new Intent(context, ViewImageActivity.class);
            i.putExtra("path", idCard);
            context.startActivity(i);
        });

        // ✅ APPROVE REQUEST
        h.btnApprove.setOnClickListener(v -> {
            db.approveStudentBusRequest(rowId, studentId, requestId);
            Toast.makeText(context, "Student Approved", Toast.LENGTH_SHORT).show();
        });

        // ❌ REJECT REQUEST
        h.btnReject.setOnClickListener(v -> {
            db.rejectStudentBusRequest(rowId);
            Toast.makeText(context, "Request Rejected", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public int getItemCount() {
        return cursor == null ? 0 : cursor.getCount();
    }

    static class VH extends RecyclerView.ViewHolder {

        TextView tvName, tvReg, tvPhone, tvBus;
        Button btnApprove, btnReject, btnViewId;

        VH(View v) {
            super(v);
            tvName = v.findViewById(R.id.tvName);
            tvReg = v.findViewById(R.id.tvReg);
            tvPhone = v.findViewById(R.id.tvPhone);
            tvBus = v.findViewById(R.id.tvBus);
            btnApprove = v.findViewById(R.id.btnApprove);
            btnReject = v.findViewById(R.id.btnReject);
            btnViewId = v.findViewById(R.id.btnViewId);
        }
    }
}
