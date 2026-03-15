package com.example.campusride;

import android.Manifest;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PaymentHistoryActivity extends BaseStudentActivity {

    RecyclerView rvPayments;
    TextView tvEmpty, tvTotalPaid, tvTotalCount;
    View progressBar;

    FirebaseFirestore db;
    List<PaymentRecord> payments = new ArrayList<>();
    PaymentAdapter adapter;

    // Student profile fields
    String studentName = "", studentRegNo = "", studentCourse = "",
            studentYear = "", busRoute = "", busStop = "";

    private static final int PERM_REQUEST = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        inflateContent(R.layout.activity_payment_history);
        setToolbarTitle("Payment History");
        highlightMenu(navPaymentHistory);

        if (userId == null) {
            Toast.makeText(this, "Session expired.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        bindViews();
        loadStudentInfo();
    }

    private void bindViews() {
        rvPayments = findViewById(R.id.rvPayments);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvTotalPaid = findViewById(R.id.tvTotalPaid);
        tvTotalCount = findViewById(R.id.tvTotalCount);
        progressBar = findViewById(R.id.progressBar);

        adapter = new PaymentAdapter(payments, this::onDownloadClick);
        rvPayments.setLayoutManager(new LinearLayoutManager(this));
        rvPayments.setAdapter(adapter);
    }

    // Step 1: load student name/reg/course
    private void loadStudentInfo() {
        db.collection("users").document(userId).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        studentName = str(doc.getString("username"));
                        studentRegNo = str(doc.getString("register_no"));
                        studentCourse = str(doc.getString("course"));
                        studentYear = str(doc.getString("year"));
                    }
                    loadBusInfo();
                })
                .addOnFailureListener(e -> loadBusInfo());
    }

    // Step 2: load route/stop from approved bus request
    private void loadBusInfo() {
        db.collection("bus_requests")
                .whereEqualTo("student_id", userId)
                .whereEqualTo("status", "APPROVED")
                .limit(1).get()
                .addOnSuccessListener(snap -> {
                    if (!snap.isEmpty()) {
                        QueryDocumentSnapshot d = (QueryDocumentSnapshot) snap.getDocuments().get(0);
                        busRoute = str(d.getString("route_name"));
                        busStop = str(d.getString("selected_stop"));
                    }
                    loadPayments();
                })
                .addOnFailureListener(e -> loadPayments());
    }

    // Step 3: load all payments and show summary
    private void loadPayments() {
        if (progressBar != null)
            progressBar.setVisibility(View.VISIBLE);

        db.collection("payments")
                .whereEqualTo("student_id", userId)
                .orderBy("paid_at",
                        com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    if (progressBar != null)
                        progressBar.setVisibility(View.GONE);
                    payments.clear();
                    double total = 0;

                    for (QueryDocumentSnapshot doc : snap) {
                        PaymentRecord r = new PaymentRecord();
                        r.id = doc.getId();
                        r.amount = doc.getDouble("amount") != null ? doc.getDouble("amount") : 0;
                        r.method = str(doc.getString("method"), "UPI");
                        r.status = str(doc.getString("status"), "PAID");
                        r.routeId = doc.getString("route_id");
                        r.requestId = doc.getString("request_id");
                        com.google.firebase.Timestamp ts = doc.getTimestamp("paid_at");
                        r.paidAt = ts != null ? ts.toDate() : new Date();
                        payments.add(r);
                        if ("PAID".equalsIgnoreCase(r.status))
                            total += r.amount;
                    }

                    adapter.notifyDataSetChanged();
                    if (tvTotalPaid != null)
                        tvTotalPaid.setText("Rs. " + String.format("%.0f", total));
                    if (tvTotalCount != null)
                        tvTotalCount.setText(payments.size() + " transactions");
                    if (tvEmpty != null)
                        tvEmpty.setVisibility(payments.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e -> {
                    if (progressBar != null)
                        progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Failed to load history", Toast.LENGTH_SHORT).show();
                });
    }

    // ══════════════════════════════════════════════════════════════════
    // RECEIPT PDF — college format filled with real data
    // ══════════════════════════════════════════════════════════════════
    private void onDownloadClick(PaymentRecord record) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[] { Manifest.permission.WRITE_EXTERNAL_STORAGE }, PERM_REQUEST);
                return;
            }
        }
        generateReceipt(record);
    }

    @Override
    public void onRequestPermissionsResult(int req, @NonNull String[] p, @NonNull int[] r) {
        super.onRequestPermissionsResult(req, p, r);
        if (req == PERM_REQUEST && r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED)
            Toast.makeText(this, "Permission granted. Tap Download again.", Toast.LENGTH_SHORT).show();
    }

    private void generateReceipt(PaymentRecord rec) {
        SimpleDateFormat ddmmyyyy = new SimpleDateFormat("dd / MM / yyyy", Locale.getDefault());
        SimpleDateFormat fullDate = new SimpleDateFormat("dd MMMM yyyy", Locale.getDefault());
        SimpleDateFormat fileDate = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());

        String dateDisplay = ddmmyyyy.format(rec.paidAt);
        String dateFull = fullDate.format(rec.paidAt);
        String fileName = "CampusRide_Receipt_" + fileDate.format(rec.paidAt) + ".pdf";
        String receiptNo = rec.id.substring(0, 10).toUpperCase();
        String amountWords = numberToWords((long) rec.amount);

        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(rec.paidAt);
        int yr = cal.get(java.util.Calendar.YEAR);
        int mo = cal.get(java.util.Calendar.MONTH);
        String academicYear = (mo >= 5)
                ? yr + "-" + String.valueOf(yr + 1).substring(2)
                : (yr - 1) + "-" + String.valueOf(yr).substring(2);

        PdfDocument pdf = new PdfDocument();
        PdfDocument.Page pg = pdf.startPage(
                new PdfDocument.PageInfo.Builder(595, 842, 1).create());
        Canvas cv = pg.getCanvas();
        Paint pt = new Paint();
        pt.setAntiAlias(true);

        // ── Navy header ───────────────────────────────────────────────
        pt.setColor(Color.parseColor("#1A237E"));
        cv.drawRect(0, 0, 595, 115, pt);

        pt.setColor(Color.WHITE);
        pt.setTextAlign(Paint.Align.CENTER);
        pt.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        pt.setTextSize(18f);
        cv.drawText("SAINTGITS COLLEGE OF ENGINEERING", 297, 38, pt);
        pt.setTypeface(Typeface.DEFAULT);
        pt.setTextSize(11f);
        cv.drawText("Pathamuttom P.O, Kottayam, Kerala — Transport Office", 297, 58, pt);
        pt.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        pt.setTextSize(15f);
        cv.drawText("BUS FEE PAYMENT RECEIPT", 297, 96, pt);
        pt.setTypeface(Typeface.DEFAULT);
        pt.setTextAlign(Paint.Align.LEFT);

        // ── Receipt No + Date ──────────────────────────────────────────
        pt.setColor(Color.parseColor("#424242"));
        pt.setTextSize(10f);
        cv.drawText("Receipt No: " + receiptNo, 40, 135, pt);
        pt.setTextAlign(Paint.Align.RIGHT);
        cv.drawText("Date: " + dateFull, 555, 135, pt);
        pt.setTextAlign(Paint.Align.LEFT);

        pt.setColor(Color.parseColor("#BDBDBD"));
        pt.setStrokeWidth(1f);
        cv.drawLine(40, 145, 555, 145, pt);

        // ── Certification paragraph ───────────────────────────────────
        pt.setColor(Color.parseColor("#212121"));
        pt.setTextSize(11f);

        int y = 170;
        y = drawParagraph(cv, pt,
                "This is to certify that Mr./Ms. " + studentName +
                        " (Student Name), Register/Admission Number " + studentRegNo +
                        ", studying in " + studentCourse + " (Course & Branch), " +
                        studentYear + " Year/Semester, has paid the College Bus Fee for the" +
                        " academic year " + academicYear +
                        " at Saintgits College of Engineering, Kottayam.",
                40, y, 515);

        y += 16;
        y = drawParagraph(cv, pt,
                "The student has paid a total amount of Rs. " +
                        String.format("%.0f", rec.amount) +
                        " (Rupees " + amountWords + " only) towards the bus fee for" +
                        " the route " + busRoute + " (Bus Route/Stop: " + busStop + ") on " +
                        dateDisplay + " through " + rec.method +
                        " with transaction/reference number " + receiptNo + ".",
                40, y, 515);

        y += 16;
        cv.drawText("This receipt is issued for official purposes.", 40, y, pt);
        y += 40;

        // ── Green amount box ──────────────────────────────────────────
        pt.setColor(Color.parseColor("#E8F5E9"));
        cv.drawRoundRect(new android.graphics.RectF(40, y, 555, y + 72), 10, 10, pt);

        pt.setColor(Color.parseColor("#1B5E20"));
        pt.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        pt.setTextSize(12f);
        cv.drawText("Amount Paid", 60, y + 24, pt);
        pt.setTextSize(28f);
        cv.drawText("Rs. " + String.format("%.0f", rec.amount), 60, y + 62, pt);

        pt.setTextAlign(Paint.Align.RIGHT);
        pt.setTypeface(Typeface.DEFAULT);
        pt.setTextSize(10f);
        pt.setColor(Color.parseColor("#388E3C"));
        cv.drawText("Status: PAID ✓", 545, y + 24, pt);
        cv.drawText("Method: " + rec.method, 545, y + 40, pt);
        cv.drawText("Academic Year: " + academicYear, 545, y + 56, pt);
        pt.setTextAlign(Paint.Align.LEFT);
        y += 90;

        // ── Details table ─────────────────────────────────────────────
        String[][] rows = {
                { "Student Name", studentName.isEmpty() ? "—" : studentName },
                { "Register No.", studentRegNo.isEmpty() ? "—" : studentRegNo },
                { "Course", studentCourse.isEmpty() ? "—" : studentCourse },
                { "Year / Semester", studentYear.isEmpty() ? "—" : studentYear + " Year" },
                { "Bus Route", busRoute.isEmpty() ? "—" : busRoute },
                { "Bus Stop", busStop.isEmpty() ? "—" : busStop },
                { "Payment Date", dateFull },
                { "Payment Mode", rec.method },
                { "Transaction ID", receiptNo },
                { "Academic Year", academicYear },
        };

        // Table header
        pt.setColor(Color.parseColor("#E8EAF6"));
        cv.drawRect(40, y, 555, y + 24, pt);
        pt.setColor(Color.parseColor("#283593"));
        pt.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        pt.setTextSize(10f);
        cv.drawText("FIELD", 50, y + 17, pt);
        pt.setTextAlign(Paint.Align.RIGHT);
        cv.drawText("DETAILS", 545, y + 17, pt);
        pt.setTextAlign(Paint.Align.LEFT);
        pt.setTypeface(Typeface.DEFAULT);
        y += 24;

        for (int i = 0; i < rows.length; i++) {
            pt.setColor(i % 2 == 0 ? Color.WHITE : Color.parseColor("#F9F9F9"));
            cv.drawRect(40, y, 555, y + 24, pt);

            pt.setColor(Color.parseColor("#757575"));
            pt.setTextSize(10f);
            cv.drawText(rows[i][0], 50, y + 17, pt);

            pt.setColor(Color.parseColor("#212121"));
            pt.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            pt.setTextAlign(Paint.Align.RIGHT);
            cv.drawText(rows[i][1], 545, y + 17, pt);
            pt.setTextAlign(Paint.Align.LEFT);
            pt.setTypeface(Typeface.DEFAULT);
            y += 24;
        }

        y += 20;

        // ── Signature ────────────────────────────────────────────────
        pt.setColor(Color.parseColor("#BDBDBD"));
        cv.drawLine(40, y + 36, 220, y + 36, pt);
        pt.setColor(Color.parseColor("#424242"));
        pt.setTextSize(10f);
        cv.drawText("Authorised Signatory", 40, y + 50, pt);
        pt.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        cv.drawText("Transport Office / Accounts Department", 40, y + 66, pt);
        cv.drawText("Saintgits College of Engineering", 40, y + 80, pt);
        pt.setTypeface(Typeface.DEFAULT);

        // ── Footer bar ───────────────────────────────────────────────
        pt.setColor(Color.parseColor("#1A237E"));
        cv.drawRect(0, 806, 595, 842, pt);
        pt.setColor(Color.WHITE);
        pt.setTextSize(9f);
        pt.setTextAlign(Paint.Align.CENTER);
        cv.drawText(
                "Computer-generated receipt — No physical signature required  |  CampusRide Bus Management System",
                297, 828, pt);
        pt.setTextAlign(Paint.Align.LEFT);

        pdf.finishPage(pg);

        // ── Write to file ─────────────────────────────────────────────
        try {
            OutputStream out;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues cv2 = new ContentValues();
                cv2.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                cv2.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
                cv2.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri uri = getContentResolver()
                        .insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv2);
                if (uri == null)
                    throw new IOException("Could not create file");
                out = getContentResolver().openOutputStream(uri);
            } else {
                java.io.File file = new java.io.File(
                        Environment.getExternalStoragePublicDirectory(
                                Environment.DIRECTORY_DOWNLOADS),
                        fileName);
                out = new java.io.FileOutputStream(file);
            }
            pdf.writeTo(out);
            out.close();
            Toast.makeText(this, "Receipt saved to Downloads!", Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        } finally {
            pdf.close();
        }
    }

    // Draw text wrapped to maxWidth, return new y position
    private int drawParagraph(Canvas cv, Paint pt, String text, int x, int y, int maxW) {
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        for (String word : words) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (pt.measureText(test) > maxW) {
                cv.drawText(line.toString(), x, y, pt);
                y += 17;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) {
            cv.drawText(line.toString(), x, y, pt);
            y += 17;
        }
        return y;
    }

    // Convert number to Indian words
    private String numberToWords(long n) {
        if (n == 0)
            return "Zero";
        String[] ones = { "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight",
                "Nine", "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen",
                "Sixteen", "Seventeen", "Eighteen", "Nineteen" };
        String[] tens = { "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety" };
        if (n < 20)
            return ones[(int) n];
        if (n < 100)
            return tens[(int) (n / 10)] + (n % 10 != 0 ? " " + ones[(int) (n % 10)] : "");
        if (n < 1000)
            return ones[(int) (n / 100)] + " Hundred" + (n % 100 != 0 ? " " + numberToWords(n % 100) : "");
        if (n < 100000)
            return numberToWords(n / 1000) + " Thousand" + (n % 1000 != 0 ? " " + numberToWords(n % 1000) : "");
        if (n < 10000000)
            return numberToWords(n / 100000) + " Lakh" + (n % 100000 != 0 ? " " + numberToWords(n % 100000) : "");
        return numberToWords(n / 10000000) + " Crore" + (n % 10000000 != 0 ? " " + numberToWords(n % 10000000) : "");
    }

    private String str(String s) {
        return s != null ? s : "";
    }

    private String str(String s, String fallback) {
        return s != null ? s : fallback;
    }

    // ── Data model ────────────────────────────────────────────────────
    public static class PaymentRecord {
        String id, method, status, routeId, requestId;
        double amount;
        Date paidAt;
    }

    // ── Adapter ───────────────────────────────────────────────────────
    public static class PaymentAdapter extends RecyclerView.Adapter<PaymentAdapter.VH> {
        interface OnDownload {
            void download(PaymentRecord r);
        }

        List<PaymentRecord> list;
        OnDownload cb;
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());

        PaymentAdapter(List<PaymentRecord> list, OnDownload cb) {
            this.list = list;
            this.cb = cb;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int vt) {
            return new VH(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_payment_history, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            PaymentRecord r = list.get(pos);
            h.tvAmount.setText("Rs. " + String.format("%.0f", r.amount));
            h.tvDate.setText(sdf.format(r.paidAt));
            h.tvMethod.setText(r.method);
            h.tvStatus.setText(r.status);
            h.tvReceiptId.setText("Receipt: #" + r.id.substring(0, 8).toUpperCase());
            boolean paid = "PAID".equalsIgnoreCase(r.status);
            h.tvStatus.setTextColor(Color.parseColor(paid ? "#2E7D32" : "#E65100"));
            h.btnDownload.setVisibility(paid ? View.VISIBLE : View.GONE);
            h.btnDownload.setOnClickListener(v -> cb.download(r));
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvAmount, tvDate, tvMethod, tvStatus, tvReceiptId;
            LinearLayout btnDownload;

            VH(View v) {
                super(v);
                tvAmount = v.findViewById(R.id.tvPayAmount);
                tvDate = v.findViewById(R.id.tvPayDate);
                tvMethod = v.findViewById(R.id.tvPayMethod);
                tvStatus = v.findViewById(R.id.tvPayStatus);
                tvReceiptId = v.findViewById(R.id.tvReceiptId);
                btnDownload = v.findViewById(R.id.btnDownloadReceipt);
            }
        }
    }
}