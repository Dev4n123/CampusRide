package com.example.campusride;

import android.database.Cursor;

import java.util.ArrayList;
import java.util.List;

public class SubmissionFetcher {

    public static List<Submission> fetch(DatabaseHelper db, String status) {

        List<Submission> list = new ArrayList<>();

        Cursor c = db.getReadableDatabase().rawQuery(
                "SELECT * FROM route_requests WHERE status=? ORDER BY request_id DESC",
                new String[]{status}
        );

        while (c.moveToNext()) {

            Submission s = new Submission();
            s.requestId = c.getInt(c.getColumnIndexOrThrow("request_id"));
            s.busNumber = c.getString(c.getColumnIndexOrThrow("bus_number"));
            s.routeName = c.getString(c.getColumnIndexOrThrow("route_name"));
            s.sector = c.getString(c.getColumnIndexOrThrow("sector"));
            s.startPoint = c.getString(c.getColumnIndexOrThrow("start_point"));
            s.endPoint = c.getString(c.getColumnIndexOrThrow("end_point"));
            s.inchargeName = c.getString(c.getColumnIndexOrThrow("incharge_name"));
            s.inchargeContact = c.getString(c.getColumnIndexOrThrow("incharge_contact"));

            // 🔥 FETCH STOPS
            s.stops = db.getStopsByRequest(s.requestId);

            list.add(s);
        }

        c.close();
        return list;
    }
}
