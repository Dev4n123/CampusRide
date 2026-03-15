package com.example.campusride;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AdminDashboardActivity extends BaseAdminActivity {

    private TextView tvBusCount, tvRouteCount, tvActiveRouteCount, tvDriverCount, tvStudentCount;
    private MaterialButton btnNavAssignInCharge;
    private RecyclerView rvRecentActivity;
    private FirebaseFirestore db;
    private List<DocumentSnapshot> activityList = new ArrayList<>();
    private ActivityAdapter activityAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_admin_dashboard);
        setToolbarTitle("Admin Operations");
        highlightMenu(navHome);

        db = FirebaseFirestore.getInstance();

        initializeViews();
        setupActions();
        loadDashboardData();

        // Premium Entrance Animation
        View title = findViewById(R.id.tvAdminTitle);
        if (title != null) {
            title.setAlpha(0);
            title.setTranslationY(-20);
            title.animate().alpha(1).translationY(0).setDuration(800).setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }

    private void initializeViews() {
        tvBusCount = findViewById(R.id.tvBusCount);
        tvRouteCount = findViewById(R.id.tvRouteCount);
        tvActiveRouteCount = findViewById(R.id.tvActiveRouteCount);
        tvDriverCount = findViewById(R.id.tvDriverCount);
        tvStudentCount = findViewById(R.id.tvStudentCount);
        btnNavAssignInCharge = findViewById(R.id.btnNavAssignInCharge);
        rvRecentActivity = findViewById(R.id.rvRecentActivity);

        if (rvRecentActivity != null) {
            rvRecentActivity.setLayoutManager(new LinearLayoutManager(this));
            rvRecentActivity.setNestedScrollingEnabled(false);
            activityAdapter = new ActivityAdapter(activityList);
            rvRecentActivity.setAdapter(activityAdapter);
        }
    }

    private void setupActions() {
        // Operations panel buttons
        if (btnNavAssignInCharge != null) {
            btnNavAssignInCharge.setOnClickListener(v -> {
                Bundle b = new Bundle();
                b.putString("mode", "ASSIGN");
                openActivity(AdminAssignInChargeActivity.class, b);
            });
        }

        View btnRoutes = findViewById(R.id.btnNavRoutes);
        if (btnRoutes != null)
            btnRoutes.setOnClickListener(v -> openActivity(AddBusAndRouteActivity.class));

        View btnFleet = findViewById(R.id.btnNavFleet);
        if (btnFleet != null)
            btnFleet.setOnClickListener(v -> openActivity(ManageBusesActivity.class));

        // Stat card clicks
        View cardBuses = findViewById(R.id.cardActiveBuses);
        if (cardBuses != null)
            cardBuses.setOnClickListener(v -> openActivity(ManageBusesActivity.class));

        View cardRoutes = findViewById(R.id.cardLiveRoutes);
        if (cardRoutes != null)
            cardRoutes.setOnClickListener(v -> openActivity(ManageBusesActivity.class));

        View cardInCharges = findViewById(R.id.cardInCharges);
        if (cardInCharges != null)
            cardInCharges.setOnClickListener(v -> openActivity(AdminAssignInChargeActivity.class));

        View cardStudents = findViewById(R.id.cardStudents);
        if (cardStudents != null)
            cardStudents.setOnClickListener(v -> openActivity(BusStudentsActivity.class));

        // Entrance animation
        View content = findViewById(R.id.operationsCard);
        if (content != null) {
            content.setAlpha(0f);
            content.setTranslationY(50f);
            content.animate().alpha(1f).translationY(0).setDuration(600).setStartDelay(300).start();
        }
    }

    private void loadDashboardData() {
        if (adminId != null) {
            db.collection("users").document(adminId).get().addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    String name = doc.getString("username");
                    if (name == null)
                        name = doc.getString("name");
                    if (name != null) {
                        ((TextView) findViewById(R.id.tvAdminTitle)).setText("Hello, " + name);
                    }
                }
            });
        }

        loadStats();
        loadRecentActivity();
    }

    private void loadStats() {
        // Routes and buses
        db.collection("routes").get().addOnSuccessListener(s -> {
            if (tvRouteCount != null)
                tvRouteCount.setText(String.valueOf(s.size()));

            Set<String> buses = new HashSet<>();
            int active = 0;

            for (DocumentSnapshot d : s.getDocuments()) {
                String bus = d.getString("bus_number");
                if (bus != null)
                    buses.add(bus);
                String status = d.getString("status");
                if ("ACTIVE".equalsIgnoreCase(status))
                    active++;
            }

            if (tvBusCount != null)
                tvBusCount.setText(String.valueOf(buses.size()));
            if (tvActiveRouteCount != null)
                tvActiveRouteCount.setText(String.valueOf(active));
        });

        // In-charges count
        db.collection("bus_incharges").get().addOnSuccessListener(s -> {
            if (tvDriverCount != null)
                tvDriverCount.setText(String.valueOf(s.size()));
        });

        // Students count
        db.collection("users").whereEqualTo("role", "Student").get().addOnSuccessListener(s -> {
            if (tvStudentCount != null)
                tvStudentCount.setText(String.valueOf(s.size()));
        });
    }

    private void loadRecentActivity() {
        // Fetch recent assignments as activity
        db.collection("bus_incharges")
                .orderBy("assigned_at", Query.Direction.DESCENDING)
                .limit(5)
                .get()
                .addOnSuccessListener(snapshot -> {
                    activityList.clear();
                    activityList.addAll(snapshot.getDocuments());
                    if (activityAdapter != null)
                        activityAdapter.notifyDataSetChanged();
                });
    }

    private class ActivityAdapter extends RecyclerView.Adapter<ActivityAdapter.VH> {
        private List<DocumentSnapshot> mList;

        public ActivityAdapter(List<DocumentSnapshot> list) {
            this.mList = list;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_activity, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int p) {
            DocumentSnapshot d = mList.get(p);
            String staff = d.getString("staff_name");
            String bus = d.getString("bus_number");

            // Assuming h.name and h.designation are added to VH and item_activity.xml
            // For now, we'll keep the existing structure and apply the name logic to the
            // description
            // If the layout is updated, these lines would be uncommented/modified.
            // h.name.setText(name != null ? name : "Unknown Staff");
            // h.designation.setText(d.getString("designation") + " • " +
            // d.getString("department"));

            h.title.setText("New In-Charge Assigned");
            h.desc.setText((staff != null ? staff : "Unknown Staff") + " is now In-Charge of Bus " + bus);

            com.google.firebase.Timestamp ts = d.getTimestamp("assigned_at");
            if (ts != null) {
                h.time.setText(android.text.format.DateUtils.getRelativeTimeSpanString(ts.toDate().getTime()));
            }
        }

        @Override
        public int getItemCount() {
            return mList.size();
        }

        class VH extends RecyclerView.ViewHolder {
            TextView title, desc, time;

            VH(View v) {
                super(v);
                title = v.findViewById(R.id.tvActivityTitle);
                desc = v.findViewById(R.id.tvActivityDescription);
                time = v.findViewById(R.id.tvActivityTime);
            }
        }
    }
}