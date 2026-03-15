package com.example.campusride;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.StudentViewHolder> {

    private List<Student> students;

    public StudentAdapter() {
        this.students = new ArrayList<>();
        // Add demo data
        loadDemoData();
    }

    public StudentAdapter(List<Student> students) {
        this.students = students != null ? students : new ArrayList<>();
    }

    private void loadDemoData() {
        students.add(new Student(
                "Rahul Kumar",
                "REG2024001",
                "+91 98765 43210",
                "Paid",
                "ID Uploaded"
        ));
        students.add(new Student(
                "Priya Sharma",
                "REG2024002",
                "+91 98765 43211",
                "Pending",
                "ID Uploaded"
        ));
        students.add(new Student(
                "Amit Singh",
                "REG2024003",
                "+91 98765 43212",
                "Paid",
                "Pending"
        ));
    }

    public void updateStudents(List<Student> newStudents) {
        this.students = newStudents != null ? newStudents : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public StudentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_bus_student, parent, false);
        return new StudentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StudentViewHolder holder, int position) {
        Student student = students.get(position);
        holder.bind(student);

        // Add click listener to show student details dialog
        holder.itemView.setOnClickListener(v -> {
            StudentDetailsDialog dialog = new StudentDetailsDialog(v.getContext(), student);
            dialog.show();
        });
    }

    @Override
    public int getItemCount() {
        return students.size();
    }

    static class StudentViewHolder extends RecyclerView.ViewHolder {
        TextView tvAvatar;
        TextView tvName;
        TextView tvRegNo;
        TextView tvPhone;
        LinearLayout chipPayment;
        TextView tvPayment;
        ImageView ivPaymentIcon;
        LinearLayout chipIdStatus;
        TextView tvIdStatus;
        ImageView ivIdIcon;

        public StudentViewHolder(@NonNull View itemView) {
            super(itemView);
            // Match exact IDs from item_admin_bus_student.xml
            tvAvatar = itemView.findViewById(R.id.tvAvatar);
            tvName = itemView.findViewById(R.id.tvName);
            tvRegNo = itemView.findViewById(R.id.tvRegNo);
            tvPhone = itemView.findViewById(R.id.tvPhone);
            chipPayment = itemView.findViewById(R.id.chipPayment);
            tvPayment = itemView.findViewById(R.id.tvPayment);
            ivPaymentIcon = itemView.findViewById(R.id.ivPaymentIcon);
            chipIdStatus = itemView.findViewById(R.id.chipIdStatus);
            tvIdStatus = itemView.findViewById(R.id.tvIdStatus);
            ivIdIcon = itemView.findViewById(R.id.ivIdIcon);
        }

        public void bind(Student student) {
            // Set avatar
            tvAvatar.setText(student.getInitial());

            // Set random avatar color for variety
            int[] colors = {
                    Color.parseColor("#1976D2"), // Blue
                    Color.parseColor("#7B1FA2"), // Purple
                    Color.parseColor("#C62828"), // Red
                    Color.parseColor("#2E7D32"), // Green
                    Color.parseColor("#EF6C00"), // Orange
            };
            int colorIndex = Math.abs(student.getName().hashCode()) % colors.length;
            tvAvatar.setBackgroundColor(colors[colorIndex]);

            // Set student info
            tvName.setText(student.getName());
            tvRegNo.setText(student.getRegNo());
            tvPhone.setText(student.getPhone());

            // Set payment status
            if ("Paid".equalsIgnoreCase(student.getPaymentStatus())) {
                chipPayment.setBackgroundResource(R.drawable.bg_chip_green);
                tvPayment.setText("Paid");
                tvPayment.setTextColor(Color.parseColor("#2E7D32"));
                ivPaymentIcon.setImageResource(R.drawable.ic_check_circle);
                ivPaymentIcon.setColorFilter(Color.parseColor("#2E7D32"));
            } else {
                chipPayment.setBackgroundResource(R.drawable.bg_chip_orange);
                tvPayment.setText("Pending");
                tvPayment.setTextColor(Color.parseColor("#E65100"));
                ivPaymentIcon.setImageResource(R.drawable.ic_pending);
                ivPaymentIcon.setColorFilter(Color.parseColor("#E65100"));
            }

            // Set ID upload status
            if ("ID Uploaded".equalsIgnoreCase(student.getIdStatus())) {
                chipIdStatus.setBackgroundResource(R.drawable.bg_chip_blue);
                tvIdStatus.setText("ID Uploaded");
                tvIdStatus.setTextColor(Color.parseColor("#1565C0"));
                ivIdIcon.setImageResource(R.drawable.ic_id_card);
                ivIdIcon.setColorFilter(Color.parseColor("#1565C0"));
            } else {
                chipIdStatus.setBackgroundResource(R.drawable.bg_chip_orange);
                tvIdStatus.setText("Pending");
                tvIdStatus.setTextColor(Color.parseColor("#E65100"));
                ivIdIcon.setImageResource(R.drawable.ic_pending);
                ivIdIcon.setColorFilter(Color.parseColor("#E65100"));
            }
        }
    }
}