package com.example.campusride;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "campus_ride.db";
    private static final int DB_VERSION = 11; // DO NOT CHANGE

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    // =====================================================
    // CREATE TABLES
    // =====================================================
    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE users (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "email TEXT UNIQUE," +
                        "username TEXT," +
                        "password TEXT," +
                        "role TEXT," +
                        "register_no TEXT," +
                        "contact_no TEXT)"
        );

        db.execSQL(
                "CREATE TABLE route_requests (" +
                        "request_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "bus_number TEXT," +
                        "total_seats INTEGER," +
                        "route_name TEXT," +
                        "sector TEXT," +
                        "start_point TEXT," +
                        "end_point TEXT," +
                        "incharge_name TEXT," +
                        "incharge_contact TEXT," +
                        "incharge_id INTEGER," +
                        "status TEXT)"
        );

        db.execSQL(
                "CREATE TABLE route_stops (" +
                        "stop_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "request_id INTEGER," +
                        "stop_name TEXT," +
                        "morning_time TEXT," +
                        "evening_time TEXT," +
                        "fee TEXT)"
        );

        // Approved students
        db.execSQL(
                "CREATE TABLE student_bus_selection (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "student_id INTEGER," +
                        "request_id INTEGER)"
        );

        // Pending / Approved / Rejected student requests
        db.execSQL(
                "CREATE TABLE student_bus_requests (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "student_id INTEGER," +
                        "request_id INTEGER," +
                        "id_card TEXT," +
                        "status TEXT," +
                        "date TEXT)"
        );
    }

    // =====================================================
    // NO DATA LOSS
    // =====================================================
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // DO NOTHING – DATA IS SAFE
    }

    // =====================================================
    // AUTH
    // =====================================================
    public Cursor loginUser(String email, String password) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM users WHERE email=? AND password=?",
                new String[]{email, password}
        );
    }
    // ================= CHECK EMAIL EXISTS =================
    public boolean emailExists(String email) {

        Cursor c = getReadableDatabase().rawQuery(
                "SELECT 1 FROM users WHERE email=? LIMIT 1",
                new String[]{email}
        );

        boolean exists = c.moveToFirst();
        c.close();
        return exists;
    }


    public boolean registerUser(String email, String username, String password,
                                String role, String registerNo, String contactNo) {

        ContentValues cv = new ContentValues();
        cv.put("email", email);
        cv.put("username", username);
        cv.put("password", password);
        cv.put("role", role);
        cv.put("register_no", registerNo);
        cv.put("contact_no", contactNo);

        return getWritableDatabase().insert("users", null, cv) != -1;
    }
    // ================= STUDENT → REQUEST BUS CHANGE =================
    // ================= STUDENT DASHBOARD =================
    public Cursor getApprovedRoutesForStudents() {

        return getReadableDatabase().rawQuery(
                "SELECT rr.request_id, rr.bus_number, rr.route_name, " +
                        "rr.start_point, rr.end_point, rr.total_seats, " +
                        "(rr.total_seats - IFNULL((" +
                        "SELECT COUNT(*) FROM student_bus_selection s " +
                        "WHERE s.request_id = rr.request_id),0)) AS available_seats " +
                        "FROM route_requests rr " +
                        "WHERE rr.status='APPROVED'",
                null
        );
    }

    public void requestChange(int requestId) {

        ContentValues cv = new ContentValues();
        cv.put("status", "CHANGE_REQUESTED");

        getWritableDatabase().update(
                "route_requests",
                cv,
                "request_id=?",
                new String[]{String.valueOf(requestId)}
        );
    }


    // =====================================================
    // ADMIN → ROUTE APPROVAL
    // =====================================================
    public void approveRequest(int requestId) {
        ContentValues cv = new ContentValues();
        cv.put("status", "APPROVED");
        getWritableDatabase().update(
                "route_requests",
                cv,
                "request_id=?",
                new String[]{String.valueOf(requestId)}
        );
    }

    public void rejectRequest(int requestId) {
        getWritableDatabase().delete(
                "route_requests",
                "request_id=?",
                new String[]{String.valueOf(requestId)}
        );
        getWritableDatabase().delete(
                "route_stops",
                "request_id=?",
                new String[]{String.valueOf(requestId)}
        );
    }

    // =====================================================
    // ROUTE REQUEST
    // =====================================================
    public long submitRouteRequest(String busNumber, int totalSeats,
                                   String routeName, String startPoint,
                                   String endPoint, String sector,
                                   String inchargeName, String inchargeContact,
                                   int inchargeId) {

        ContentValues cv = new ContentValues();
        cv.put("bus_number", busNumber);
        cv.put("total_seats", totalSeats);
        cv.put("route_name", routeName);
        cv.put("sector", sector);
        cv.put("start_point", startPoint);
        cv.put("end_point", endPoint);
        cv.put("incharge_name", inchargeName);
        cv.put("incharge_contact", inchargeContact);
        cv.put("incharge_id", inchargeId);
        cv.put("status", "PENDING");

        return getWritableDatabase().insert("route_requests", null, cv);
    }

    // =====================================================
    // ROUTE STOPS
    // =====================================================
    // ================= FEE RANGE (MIN–MAX) =================
    public String getFeeRange(int requestId) {

        Cursor c = getReadableDatabase().rawQuery(
                "SELECT MIN(CAST(fee AS INTEGER)), MAX(CAST(fee AS INTEGER)) " +
                        "FROM route_stops WHERE request_id=?",
                new String[]{String.valueOf(requestId)}
        );

        String range = "₹0";
        if (c.moveToFirst()) {
            range = "₹" + c.getInt(0) + " - ₹" + c.getInt(1);
        }

        c.close();
        return range;
    }

    public void insertStop(int requestId, String stopName,
                           String morningTime, String eveningTime, String fee) {

        ContentValues cv = new ContentValues();
        cv.put("request_id", requestId);
        cv.put("stop_name", stopName);
        cv.put("morning_time", morningTime);
        cv.put("evening_time", eveningTime);
        cv.put("fee", fee);

        getWritableDatabase().insert("route_stops", null, cv);
    }

    public Cursor getRouteStops(int requestId) {
        return getReadableDatabase().rawQuery(
                "SELECT stop_name, morning_time, evening_time, fee " +
                        "FROM route_stops WHERE request_id=?",
                new String[]{String.valueOf(requestId)}
        );
    }
    // ================= ROUTE STOPS (FOR STAFF / DETAILS) =================
    public List<String> getStopsByRequest(int requestId) {

        List<String> stops = new ArrayList<>();

        Cursor c = getReadableDatabase().rawQuery(
                "SELECT stop_name, morning_time, evening_time, fee " +
                        "FROM route_stops WHERE request_id=? ORDER BY stop_id",
                new String[]{String.valueOf(requestId)}
        );

        while (c.moveToNext()) {
            String row =
                    c.getString(0) + " | " +
                            c.getString(1) + " - " +
                            c.getString(2) + " | ₹" +
                            c.getString(3);
            stops.add(row);
        }

        c.close();
        return stops;
    }
    // ================= STUDENT → CURRENT APPROVED BUS =================
    public Cursor getStudentCurrentBus(int studentId) {

        return getReadableDatabase().rawQuery(
                "SELECT rr.bus_number, rr.route_name, " +
                        "rr.start_point, rr.end_point, " +
                        "rr.incharge_name, rr.incharge_contact " +
                        "FROM student_bus_selection sb " +
                        "JOIN route_requests rr ON sb.request_id = rr.request_id " +
                        "WHERE sb.student_id=?",
                new String[]{String.valueOf(studentId)}
        );
    }



    // =====================================================
    // STUDENT → SEND REQUEST (WITH ID CARD)
    // =====================================================
    public boolean selectBus(int studentId, int requestId, String idCardPath) {

        ContentValues cv = new ContentValues();
        cv.put("student_id", studentId);
        cv.put("request_id", requestId);
        cv.put("id_card", idCardPath);
        cv.put("status", "PENDING");
        cv.put("date", String.valueOf(System.currentTimeMillis()));

        return getWritableDatabase()
                .insert("student_bus_requests", null, cv) != -1;
    }

    // =====================================================
    // STAFF → VERIFY STUDENT
    // =====================================================
    public Cursor getPendingStudentBusRequests() {
        return getReadableDatabase().rawQuery(
                "SELECT sbr.id, u.username, u.register_no, u.contact_no, " +
                        "rr.bus_number, rr.route_name, sbr.id_card, sbr.date " +
                        "FROM student_bus_requests sbr " +
                        "JOIN users u ON sbr.student_id=u.id " +
                        "JOIN route_requests rr ON sbr.request_id=rr.request_id " +
                        "WHERE sbr.status='PENDING'",
                null
        );
    }

    public void approveStudentBusRequest(int rowId, int studentId, int requestId) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues cv = new ContentValues();
        cv.put("status", "APPROVED");
        db.update("student_bus_requests", cv,
                "id=?", new String[]{String.valueOf(rowId)});

        ContentValues assign = new ContentValues();
        assign.put("student_id", studentId);
        assign.put("request_id", requestId);
        db.insert("student_bus_selection", null, assign);
    }

    public void rejectStudentBusRequest(int rowId) {
        ContentValues cv = new ContentValues();
        cv.put("status", "REJECTED");
        getWritableDatabase().update(
                "student_bus_requests",
                cv,
                "id=?",
                new String[]{String.valueOf(rowId)}
        );
    }

    // =====================================================
    // BUS → STUDENTS
    // =====================================================
    public List<String> getBusNumbers() {
        List<String> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT DISTINCT bus_number FROM route_requests WHERE status='APPROVED'",
                null
        );
        while (c.moveToNext()) list.add(c.getString(0));
        c.close();
        return list;
    }

    public List<StudentModel> getStudentsByBus(String busNumber) {

        List<StudentModel> list = new ArrayList<>();

        Cursor c = getReadableDatabase().rawQuery(
                "SELECT u.id, u.username, u.register_no, u.contact_no, " +
                        "rr.bus_number, 'Paid', 'Uploaded' " +
                        "FROM student_bus_selection sb " +
                        "JOIN users u ON sb.student_id=u.id " +
                        "JOIN route_requests rr ON sb.request_id=rr.request_id " +
                        "WHERE rr.bus_number=?",
                new String[]{busNumber}
        );

        while (c.moveToNext()) {
            list.add(new StudentModel(
                    c.getInt(0),
                    c.getString(1),
                    c.getString(2),
                    c.getString(3),
                    c.getString(4),
                    c.getString(5),
                    c.getString(6)
            ));
        }
        c.close();
        return list;
    }

    // =====================================================
    // DASHBOARD COUNTS
    // =====================================================
    public int getTotalRequestsCount() {
        return getCount("SELECT COUNT(*) FROM route_requests");
    }

    public int getPendingCount() {
        return getCount("SELECT COUNT(*) FROM route_requests WHERE status='PENDING'");
    }

    public int getApprovedCount() {
        return getCount("SELECT COUNT(*) FROM route_requests WHERE status='APPROVED'");
    }

    public int getDistinctInchargeCount() {
        return getCount(
                "SELECT COUNT(DISTINCT incharge_id) FROM route_requests WHERE status='APPROVED'"
        );
    }

    public Cursor getPendingRequests() {
        return getReadableDatabase().rawQuery(
                "SELECT request_id, route_name, bus_number, sector, " +
                        "start_point, end_point, incharge_name, incharge_contact " +
                        "FROM route_requests WHERE status='PENDING'",
                null
        );
    }

    // =====================================================
    // BUS IN-CHARGE DASHBOARD
    // =====================================================
    public int getBusCount(int inchargeId) {
        return getCount(
                "SELECT COUNT(DISTINCT bus_number) FROM route_requests " +
                        "WHERE incharge_id=" + inchargeId + " AND status='APPROVED'"
        );
    }

    public int getRouteCountByIncharge(int inchargeId) {
        return getCount(
                "SELECT COUNT(*) FROM route_requests " +
                        "WHERE incharge_id=" + inchargeId + " AND status='APPROVED'"
        );
    }

    public int getPendingCountByIncharge(int inchargeId) {
        return getCount(
                "SELECT COUNT(*) FROM route_requests " +
                        "WHERE incharge_id=" + inchargeId + " AND status='PENDING'"
        );
    }

    public Cursor getRecentSubmissionsByIncharge(int inchargeId) {
        return getReadableDatabase().rawQuery(
                "SELECT route_name, bus_number, status " +
                        "FROM route_requests WHERE incharge_id=? " +
                        "ORDER BY request_id DESC LIMIT 5",
                new String[]{String.valueOf(inchargeId)}
        );
    }

    // =====================================================
    // HELPER
    // =====================================================
    private int getCount(String q) {
        Cursor c = getReadableDatabase().rawQuery(q, null);
        int count = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return count;
    }
}
