package com.example.campusride;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.cardview.widget.CardView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// ✅ FIXED: extends BaseAdminActivity (not AppCompatActivity)
public class AddBusAndRouteActivity extends BaseAdminActivity {

    private TextInputEditText etDriverName, etDriverContact;
    private TextInputEditText etBusNumber, etSeats;
    private TextInputEditText etRouteName, etSector, etStartPoint, etEndPoint;
    private LinearLayout stopsContainer, emptyStopsLayout;
    private TextView tvStopCount;
    private MaterialButton btnAddStop, btnSubmit;
    private CardView successNotificationCard;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // ✅ inflateContent instead of setContentView
        inflateContent(R.layout.activity_add_bus_and_route);
        setToolbarTitle("Add Bus & Route");
        highlightMenu(navAddBusRoute);

        db = FirebaseFirestore.getInstance();

        bindViews();
        setupActions();
    }

    private void bindViews() {
        etDriverName = findViewById(R.id.etDriverName);
        etDriverContact = findViewById(R.id.etDriverContact);
        etBusNumber = findViewById(R.id.etBusNumber);
        etSeats = findViewById(R.id.etSeats);
        etRouteName = findViewById(R.id.etRouteName);
        etSector = findViewById(R.id.etSector);
        etStartPoint = findViewById(R.id.etStartPoint);
        etEndPoint = findViewById(R.id.etEndPoint);

        stopsContainer = findViewById(R.id.stopsContainer);
        emptyStopsLayout = findViewById(R.id.emptyStopsLayout);
        tvStopCount = findViewById(R.id.tvStopCount);

        btnAddStop = findViewById(R.id.btnAddStop);
        btnSubmit = findViewById(R.id.btnSubmitRoute);

        successNotificationCard = findViewById(R.id.successNotificationCard);
    }

    private void setupActions() {
        btnAddStop.setOnClickListener(v -> addStopCard());
        btnSubmit.setOnClickListener(v -> submitRouteToFirestore());
    }

    private void addStopCard() {
        stopsContainer.setVisibility(View.VISIBLE);
        emptyStopsLayout.setVisibility(View.GONE);

        View stopView = LayoutInflater.from(this)
                .inflate(R.layout.item_stop, stopsContainer, false);

        ImageView delete = stopView.findViewById(R.id.btnDeleteStop);
        TextInputEditText etMorning = stopView.findViewById(R.id.etMorningTime);
        TextInputEditText etEvening = stopView.findViewById(R.id.etEveningTime);
        TextInputEditText etLat = stopView.findViewById(R.id.etStopLat);
        TextInputEditText etLng = stopView.findViewById(R.id.etStopLng);
        MaterialButton btnMap = stopView.findViewById(R.id.btnPickLocation);

        etMorning.setOnClickListener(v -> showTimePicker(etMorning));
        etEvening.setOnClickListener(v -> showTimePicker(etEvening));

        if (btnMap != null) {
            btnMap.setOnClickListener(v -> showMapPickerDialog(etLat, etLng));
        }

        delete.setOnClickListener(v -> {
            stopsContainer.removeView(stopView);
            updateStopNumbers();
            if (stopsContainer.getChildCount() == 0) {
                stopsContainer.setVisibility(View.GONE);
                emptyStopsLayout.setVisibility(View.VISIBLE);
            }
        });

        stopsContainer.addView(stopView);
        updateStopNumbers();
    }

    private void showTimePicker(TextInputEditText target) {
        Calendar calendar = Calendar.getInstance();
        new TimePickerDialog(this, (view, hour, minute) -> {
            target.setText(String.format(Locale.getDefault(), "%02d:%02d", hour, minute));
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show();
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void showMapPickerDialog(TextInputEditText etLat, TextInputEditText etLng) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_map_picker, null);

        WebView webView = dialogView.findViewById(R.id.webViewPicker);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);

        Dialog dialog = new Dialog(this);
        dialog.setContentView(dialogView);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().clearFlags(
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }

        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void onLocationSelected(String latStr, String lngStr) {
                runOnUiThread(() -> {
                    try {
                        double lat = Double.parseDouble(latStr);
                        double lng = Double.parseDouble(lngStr);
                        etLat.setText(String.valueOf(lat));
                        etLng.setText(String.valueOf(lng));
                        dialog.dismiss();
                        Toast.makeText(AddBusAndRouteActivity.this, "Location Set: " + lat + ", " + lng,
                                Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Toast.makeText(AddBusAndRouteActivity.this, "Error setting location", Toast.LENGTH_SHORT)
                                .show();
                    }
                });
            }
        }, "Android");

        webView.loadDataWithBaseURL("https://example.com", buildPickerHtml(), "text/html", "UTF-8", null);

        dialogView.findViewById(R.id.btnCancelPicker).setOnClickListener(v -> dialog.dismiss());

        dialog.show();

        webView.setOnTouchListener((v, event) -> {
            v.requestFocus();
            return false;
        });
    }

    private String buildPickerHtml() {
        return "<!DOCTYPE html><html><head>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1.0, maximum-scale=1.0, user-scalable=no'>"
                + "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>"
                + "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>"
                + "<style>"
                + "body,html{margin:0;padding:0;height:100%;} #map{height:100vh;width:100%;} "
                + ".search-container{position:absolute;top:50px;left:10px;right:10px;z-index:2000;display:flex;gap:5px;}"
                + ".search-input{flex:1;padding:12px;border:none;border-radius:25px;box-shadow:0 4px 15px rgba(0,0,0,0.15);font-size:14px;outline:none;}"
                + ".search-btn{padding:10px 20px;background:#2196F3;color:white;border:none;border-radius:25px;font-weight:bold;box-shadow:0 4px 10px rgba(33,150,243,0.3);}"
                + ".msg{position:absolute;top:10px;left:50%;transform:translateX(-50%);z-index:1000;"
                + "background:white;padding:8px 15px;border-radius:20px;box-shadow:0 2px 5px rgba(0,0,0,0.2);"
                + "font-family:sans-serif;font-size:12px;font-weight:bold;color:#1565C0;}"
                + ".results{position:absolute;top:100px;left:10px;right:10px;z-index:2000;background:white;border-radius:12px;max-height:200px;overflow-y:auto;box-shadow:0 4px 15px rgba(0,0,0,0.2);display:none;}"
                + ".result-item{padding:12px 15px;border-bottom:1px solid #eee;font-size:13px;cursor:pointer;}"
                + ".result-item:last-child{border-bottom:none;}"
                + ".confirm-btn{position:absolute;bottom:30px;left:50%;transform:translateX(-50%);z-index:2000;"
                + "background:#4CAF50;color:white;padding:12px 30px;border-radius:30px;font-weight:bold;border:none;"
                + "box-shadow:0 4px 15px rgba(0,0,0,0.3);display:none;font-family:sans-serif;font-size:14px;}"
                + "</style></head><body>"
                + "<div class='msg'>Tap map or search to select stop</div>"
                + "<div class='search-container'>"
                + "  <input type='text' id='searchInp' class='search-input' placeholder='Search place name...'>"
                + "  <button onclick='doSearch()' class='search-btn'>Go</button>"
                + "</div>"
                + "<div id='results' class='results'></div>"
                + "<button id='confirmBtn' class='confirm-btn' onclick='doConfirm()'>SELECT THIS LOCATION</button>"
                + "<div id='map'></div>"
                + "<script>"
                + "var map=L.map('map').setView([13.0827,80.2707],11);"
                + "L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png').addTo(map);"
                + "var marker, selectedLat, selectedLng;"
                + "function setMarker(lat, lng) {"
                + "  selectedLat = lat; selectedLng = lng;"
                + "  if(marker) map.removeLayer(marker);"
                + "  marker = L.marker([lat, lng]).addTo(map);"
                + "  map.setView([lat, lng], 16);"
                + "  document.getElementById('confirmBtn').style.display = 'block';"
                + "}"
                + "function doConfirm() {"
                + "  if(selectedLat != null && selectedLng != null) {"
                + "    Android.onLocationSelected(selectedLat.toString(), selectedLng.toString());"
                + "  }"
                + "}"
                + "map.on('click', function(e) {"
                + "  setMarker(e.latlng.lat, e.latlng.lng);"
                + "});"
                + "function doSearch() {"
                + "  var q = document.getElementById('searchInp').value;"
                + "  if(!q) return;"
                + "  fetch('https://nominatim.openstreetmap.org/search?format=json&q=' + encodeURIComponent(q))"
                + "    .then(r => r.json())"
                + "    .then(data => {"
                + "       var resDiv = document.getElementById('results');"
                + "       resDiv.innerHTML = '';"
                + "       if(data.length > 0) {"
                + "         resDiv.style.display = 'block';"
                + "         data.forEach(item => {"
                + "           var d = document.createElement('div');"
                + "           d.className = 'result-item';"
                + "           d.innerText = item.display_name;"
                + "           d.onclick = function() {"
                + "              setMarker(parseFloat(item.lat), parseFloat(item.lon));"
                + "              resDiv.style.display = 'none';"
                + "           };"
                + "           resDiv.appendChild(d);"
                + "         });"
                + "       } else { alert('No results found'); }"
                + "    });"
                + "}"
                + "if(navigator.geolocation) { navigator.geolocation.getCurrentPosition(function(position) {"
                + "  map.setView([position.coords.latitude, position.coords.longitude], 15);"
                + "}); }"
                + "</script></body></html>";
    }

    private void updateStopNumbers() {
        int count = stopsContainer.getChildCount();
        for (int i = 0; i < count; i++) {
            View v = stopsContainer.getChildAt(i);
            TextView num = v.findViewById(R.id.tvStopNumberEdit); // Updated ID
            if (num != null)
                num.setText(String.valueOf(i + 1));
        }
        tvStopCount.setText(count + " Stops");
    }

    private void submitRouteToFirestore() {
        if (etBusNumber.getText() == null ||
                etSeats.getText() == null ||
                etRouteName.getText() == null) {
            Toast.makeText(this, "Fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        final String busNumber = etBusNumber.getText().toString().trim();
        final String routeName = etRouteName.getText().toString().trim();
        final String sector = etSector.getText().toString().trim();

        int totalSeats;
        try {
            totalSeats = Integer.parseInt(etSeats.getText().toString().trim());
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid seat count", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> route = new HashMap<>();
        route.put("bus_number", busNumber);
        route.put("total_seats", totalSeats);
        route.put("available_seats", totalSeats); // Initialize available seats
        route.put("route_name", routeName);
        route.put("sector", sector);
        route.put("start_point", etStartPoint.getText().toString().trim());
        route.put("end_point", etEndPoint.getText().toString().trim());
        route.put("driver_name", etDriverName.getText().toString().trim());
        route.put("driver_contact", etDriverContact.getText().toString().trim());
        route.put("created_by", "ADMIN");
        route.put("status", "ACTIVE");
        route.put("created_at", Timestamp.now());

        db.collection("routes")
                .add(route)
                .addOnSuccessListener(docRef -> {
                    saveStops(docRef.getId());
                    NotificationHelper.saveBusAddedNotification(busNumber, sector, routeName);
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to add route",
                        Toast.LENGTH_LONG).show());
    }

    private void saveStops(String routeId) {
        for (int i = 0; i < stopsContainer.getChildCount(); i++) {
            View v = stopsContainer.getChildAt(i);

            TextInputEditText etStop = v.findViewById(R.id.etStopName);
            TextInputEditText etMorning = v.findViewById(R.id.etMorningTime);
            TextInputEditText etEvening = v.findViewById(R.id.etEveningTime);
            TextInputEditText etFee = v.findViewById(R.id.etSemesterFee);
            TextInputEditText etLat = v.findViewById(R.id.etStopLat);
            TextInputEditText etLng = v.findViewById(R.id.etStopLng);

            if (etStop == null || etFee == null)
                continue;

            Map<String, Object> stop = new HashMap<>();
            stop.put("stop_order", i + 1);
            stop.put("stop_name", etStop.getText().toString().trim());
            stop.put("morning_time", etMorning.getText().toString().trim());
            stop.put("evening_time", etEvening.getText().toString().trim());

            try {
                stop.put("semester_fee", Double.parseDouble(etFee.getText().toString().trim()));
            } catch (Exception e) {
                stop.put("semester_fee", 0.0);
            }

            try {
                if (etLat != null && !etLat.getText().toString().isEmpty())
                    stop.put("lat", Double.parseDouble(etLat.getText().toString().trim()));
                if (etLng != null && !etLng.getText().toString().isEmpty())
                    stop.put("lng", Double.parseDouble(etLng.getText().toString().trim()));
            } catch (Exception e) {
                // Ignore parsing errors for coords
            }

            db.collection("routes")
                    .document(routeId)
                    .collection("stops")
                    .add(stop);
        }
        showSuccessNotification();
    }

    private void showSuccessNotification() {
        successNotificationCard.setVisibility(View.VISIBLE);
        successNotificationCard.postDelayed(() -> {
            successNotificationCard.setVisibility(View.GONE);
            finish();
        }, 4000);
    }
}