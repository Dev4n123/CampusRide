package com.example.campusride;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.cardview.widget.CardView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FeeStatusActivity extends BaseStudentActivity {

    private TextView tvStudentName, tvCourseInfo, tvPaidCount, tvCurrentYear;
    private LinearLayout yearSectionsContainer;
    private View emptyState;
    private FirebaseFirestore db;

    private int totalSemesters = 0;
    private String studentYear = "1st Year";
    private Map<Integer, Boolean> semesterPaidMap = new HashMap<>();

    private String targetStudentId;
    private double dynamicFeeAmount = 45000.0; // Default fallback
    private com.google.firebase.firestore.ListenerRegistration profileListener, feeListener, assignmentListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_fee_status);

        targetStudentId = getIntent().getStringExtra("TARGET_STUDENT_ID");
        if (targetStudentId == null) {
            targetStudentId = (userId != null) ? userId : "";
        }

        setToolbarTitle("Fee Status");
        if (userId != null && !targetStudentId.equals(userId)) {
            setToolbarTitle("Student Fee Status");
        }

        highlightMenu(navFeeStatus);

        db = FirebaseFirestore.getInstance();
        initializeViews();
        startProfileListener();
    }

    private void initializeViews() {
        tvStudentName = findViewById(R.id.tvStudentName);
        tvCourseInfo = findViewById(R.id.tvCourseInfo);
        tvPaidCount = findViewById(R.id.tvPaidCount);
        tvCurrentYear = findViewById(R.id.tvCurrentYear);
        yearSectionsContainer = findViewById(R.id.yearSectionsContainer);
        emptyState = findViewById(R.id.emptyState);
    }

    private void startProfileListener() {
        if (targetStudentId == null || targetStudentId.isEmpty())
            return;

        profileListener = db.collection("users").document(targetStudentId)
                .addSnapshotListener((doc, error) -> {
                    if (doc != null && doc.exists()) {
                        processStudentProfile(doc);
                    }
                });

        // Also listen to bus assignment to get the dynamic fee amount
        assignmentListener = db.collection("bus_assignments")
                .whereEqualTo("student_id", targetStudentId)
                .limit(1)
                .addSnapshotListener((snapshot, e) -> {
                    if (snapshot != null && !snapshot.isEmpty()) {
                        DocumentSnapshot assignment = snapshot.getDocuments().get(0);
                        Double fee = assignment.getDouble("fee_per_six_months");
                        if (fee == null)
                            fee = assignment.getDouble("semester_fee");
                        if (fee != null) {
                            dynamicFeeAmount = fee;
                            renderTimeline(); // Re-render with new amount
                        }
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (profileListener != null)
            profileListener.remove();
        if (feeListener != null)
            feeListener.remove();
        if (assignmentListener != null)
            assignmentListener.remove();
    }

    private void processStudentProfile(DocumentSnapshot doc) {
        if (!doc.exists())
            return;

        String name = doc.getString("username");
        String course = doc.getString("course");
        String durationStr = doc.getString("course_duration"); // e.g., "4 Years"
        studentYear = doc.getString("year"); // e.g., "1st Year"

        tvStudentName.setText(name);
        tvCourseInfo.setText(course + " | " + durationStr);
        tvCurrentYear.setText(studentYear);

        int years = 0;
        if (durationStr != null) {
            try {
                years = Integer.parseInt(durationStr.split(" ")[0]);
            } catch (Exception e) {
                years = 0;
            }
        }

        if (years == 0) {
            emptyState.setVisibility(View.VISIBLE);
            return;
        }

        totalSemesters = years * 2;
        startFeeStatusListener();
    }

    private void startFeeStatusListener() {
        if (feeListener != null)
            feeListener.remove();

        feeListener = db.collection("semester_fees")
                .whereEqualTo("student_id", targetStudentId)
                .addSnapshotListener((querySnapshot, error) -> {
                    if (querySnapshot == null)
                        return;

                    semesterPaidMap.clear();
                    int paidCount = 0;
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        Long semNumObj = doc.getLong("semester_number");
                        Boolean isPaidObj = doc.getBoolean("is_paid");

                        if (semNumObj != null) {
                            int semNum = semNumObj.intValue();
                            boolean isPaid = isPaidObj != null && isPaidObj;
                            semesterPaidMap.put(semNum, isPaid);
                            if (isPaid)
                                paidCount++;
                        }
                    }
                    tvPaidCount.setText(paidCount + " / " + totalSemesters);
                    renderTimeline();
                });
    }

    private void renderTimeline() {
        yearSectionsContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        int years = totalSemesters / 2;

        // Checkpoint logic: Find the first year that is NOT fully paid
        int activeYearNum = 1;
        for (int y = 1; y <= years; y++) {
            if (!isYearPaid(y)) {
                activeYearNum = y;
                break;
            }
        }

        for (int y = 1; y <= years; y++) {
            View yearView = inflater.inflate(R.layout.item_fee_year_section, yearSectionsContainer, false);
            TextView tvYearTitle = yearView.findViewById(R.id.tvYearTitle);
            LinearLayout semestersContainer = yearView.findViewById(R.id.semestersContainer);

            tvYearTitle.setText(getYearOrdinal(y) + " Year");

            // A year is "enabled" if it's the current active year OR a past year
            boolean isYearPastOrActive = (y <= activeYearNum);

            for (int s = 1; s <= 2; s++) {
                int semNum = (y - 1) * 2 + s;
                View semView = inflater.inflate(R.layout.item_semester_fee, semestersContainer, false);

                TextView tvSemName = semView.findViewById(R.id.tvSemesterName);
                TextView tvStatus = semView.findViewById(R.id.tvStatus);
                ImageView btnDownload = semView.findViewById(R.id.btnDownload);
                TextView tvPayNow = semView.findViewById(R.id.tvPayNow);
                View viewOverlay = semView.findViewById(R.id.viewOverlay);
                CardView cardSemester = semView.findViewById(R.id.cardSemester);

                // Timeline parts
                View lineTop = semView.findViewById(R.id.lineTop);
                View lineBottom = semView.findViewById(R.id.lineBottom);
                View dotOuter = semView.findViewById(R.id.dotOuter);
                View dotInner = semView.findViewById(R.id.dotInner);
                ImageView ivCheck = semView.findViewById(R.id.ivCheck);

                tvSemName.setText("Semester " + semNum);

                // Hide top line for first sem, bottom for last sem
                if (semNum == 1)
                    lineTop.setVisibility(View.INVISIBLE);
                if (semNum == totalSemesters)
                    lineBottom.setVisibility(View.INVISIBLE);

                boolean isPaid = semesterPaidMap.containsKey(semNum) && semesterPaidMap.get(semNum);

                if (isPaid) {
                    tvStatus.setText("Status: Completed");
                    tvStatus.setTextColor(android.graphics.Color.parseColor("#27AE60"));
                    btnDownload.setVisibility(View.VISIBLE);
                    ivCheck.setVisibility(View.VISIBLE);
                    dotInner.setVisibility(View.GONE);
                    dotOuter.setBackgroundResource(R.drawable.bg_circle_blue); // Solid blue for paid

                    // High-end timeline: lines are blue if the following sem is also paid
                    lineTop.setBackgroundColor(android.graphics.Color.parseColor("#1976D2"));
                    lineBottom.setBackgroundColor(android.graphics.Color.parseColor("#1976D2"));

                    // Add receipt download logic if a URL exists in the record
                    String receiptUrl = null;
                    // Find the matching document for this semester to get the receipt URL
                    // (Stored in our semesterPaidMap logic as a simple boolean, but we can query it
                    // if needed)
                    // For now, let's keep it simple: if it's paid, it's downloadable.
                    btnDownload.setOnClickListener(v -> {
                        Toast.makeText(this, "Opening Receipt for Semester " + semNum + "...", Toast.LENGTH_SHORT)
                                .show();
                        // Logic to fetch doc and open URL could go here for "Full Dynamic"
                    });
                } else {
                    String feeText = "₹ " + String.format("%,.0f", dynamicFeeAmount);
                    tvStatus.setText("Status: Pending (" + feeText + ")");
                    tvStatus.setTextColor(android.graphics.Color.parseColor("#E74C3C"));

                    if (y == activeYearNum) {
                        // Current active checkpoint
                        tvPayNow.setVisibility(View.VISIBLE);
                        dotOuter.setBackgroundResource(R.drawable.bg_circle_blue_light);
                        dotInner.setBackgroundResource(R.drawable.bg_circle_blue);

                        if (userId != null && targetStudentId.equals(userId)) {
                            cardSemester.setOnClickListener(v -> {
                                android.content.Intent intent = new android.content.Intent(this, PaymentActivity.class);
                                intent.putExtra("AMOUNT", dynamicFeeAmount);
                                intent.putExtra("STUDENT_ID", userId);
                                intent.putExtra("SEMESTER_NUMBER", semNum);
                                startActivity(intent);
                            });
                        }
                    } else if (y > activeYearNum) {
                        // Locked future year
                        viewOverlay.setVisibility(View.VISIBLE);
                        dotOuter.setBackgroundResource(R.drawable.bg_circle_blue_light);
                        dotOuter.setAlpha(0.3f);
                        lineTop.setBackgroundColor(android.graphics.Color.parseColor("#E0E0E0"));
                        lineBottom.setBackgroundColor(android.graphics.Color.parseColor("#E0E0E0"));
                    }
                }

                semestersContainer.addView(semView);
            }

            yearSectionsContainer.addView(yearView);
        }
    }

    private boolean isYearPaid(int yearNum) {
        int sem1 = (yearNum - 1) * 2 + 1;
        int sem2 = (yearNum - 1) * 2 + 2;
        boolean p1 = semesterPaidMap.containsKey(sem1) && semesterPaidMap.get(sem1);
        boolean p2 = semesterPaidMap.containsKey(sem2) && semesterPaidMap.get(sem2);
        return p1 && p2;
    }

    private int getYearNumber(String yearStr) {
        if (yearStr == null)
            return 1;
        if (yearStr.contains("1st"))
            return 1;
        if (yearStr.contains("2nd"))
            return 2;
        if (yearStr.contains("3rd"))
            return 3;
        if (yearStr.contains("4th"))
            return 4;
        if (yearStr.contains("5th"))
            return 5;
        return 1;
    }

    private String getYearOrdinal(int y) {
        switch (y) {
            case 1:
                return "1st";
            case 2:
                return "2nd";
            case 3:
                return "3rd";
            case 4:
                return "4th";
            case 5:
                return "5th";
            default:
                return y + "th";
        }
    }
}