package com.example.campusride;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class BusStudentAdapter
        extends RecyclerView.Adapter<BusStudentAdapter.VH> {

    List<StudentModel> list;
    Context context;

    public BusStudentAdapter(List<StudentModel> list, Context context) {
        this.list = list;
        this.context = context;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_bus_student, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {

        StudentModel s = list.get(pos);

        h.tvName.setText(s.getName());
        h.tvReg.setText(s.getRegisterNo());
        h.tvPhone.setText(s.getPhone());
        h.tvBus.setText("Bus " + s.getBusNumber());

    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class VH extends RecyclerView.ViewHolder {

        TextView tvName, tvReg, tvPhone, tvBus;

        VH(View v) {
            super(v);
            tvName = v.findViewById(R.id.tvName);
            tvReg = v.findViewById(R.id.tvReg);
            tvPhone = v.findViewById(R.id.tvPhone);
            tvBus = v.findViewById(R.id.tvBus);
        }
    }
}
