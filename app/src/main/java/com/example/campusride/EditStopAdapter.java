package com.example.campusride;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;
import java.util.Map;

public class EditStopAdapter extends RecyclerView.Adapter<EditStopAdapter.ViewHolder> {

    private final Context context;
    private final List<Map<String, Object>> stops;

    public EditStopAdapter(Context context, List<Map<String, Object>> stops) {
        this.context = context;
        this.stops = stops;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_stop, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Map<String, Object> stop = stops.get(position);

        holder.tvStopNumberEdit.setText(String.valueOf(position + 1));

        holder.etStopName.setText(
                stop.get("stop_name") != null ? stop.get("stop_name").toString() : "");

        holder.etMorningTime.setText(
                stop.get("morning_time") != null ? stop.get("morning_time").toString() : "");

        holder.etEveningTime.setText(
                stop.get("evening_time") != null ? stop.get("evening_time").toString() : "");

        Object feeObj = stop.get("semester_fee");
        holder.etSemesterFee.setText(feeObj != null ? feeObj.toString() : "0");

        holder.etStopLat.setText(stop.get("lat") != null ? stop.get("lat").toString() : "");
        holder.etStopLng.setText(stop.get("lng") != null ? stop.get("lng").toString() : "");

        // Fix: Use simple assignment for Times to avoid recursion
        holder.etMorningTime.setOnClickListener(v -> showTimePicker(time -> {
            holder.etMorningTime.setText(time);
            stop.put("morning_time", time);
        }));

        holder.etEveningTime.setOnClickListener(v -> showTimePicker(time -> {
            holder.etEveningTime.setText(time);
            stop.put("evening_time", time);
        }));

        // Use a more careful way to handle TextWatchers in RecyclerView
        if (holder.nameWatcher != null)
            holder.etStopName.removeTextChangedListener(holder.nameWatcher);
        holder.nameWatcher = afterText(s -> stop.put("stop_name", s));
        holder.etStopName.addTextChangedListener(holder.nameWatcher);

        if (holder.feeWatcher != null)
            holder.etSemesterFee.removeTextChangedListener(holder.feeWatcher);
        holder.feeWatcher = afterText(s -> {
            try {
                stop.put("semester_fee", Double.parseDouble(s));
            } catch (Exception e) {
            }
        });
        holder.etSemesterFee.addTextChangedListener(holder.feeWatcher);

        if (holder.latWatcher != null)
            holder.etStopLat.removeTextChangedListener(holder.latWatcher);
        holder.latWatcher = afterText(s -> {
            try {
                stop.put("lat", Double.parseDouble(s));
            } catch (Exception e) {
                stop.remove("lat");
            }
        });
        holder.etStopLat.addTextChangedListener(holder.latWatcher);

        if (holder.lngWatcher != null)
            holder.etStopLng.removeTextChangedListener(holder.lngWatcher);
        holder.lngWatcher = afterText(s -> {
            try {
                stop.put("lng", Double.parseDouble(s));
            } catch (Exception e) {
                stop.remove("lng");
            }
        });
        holder.etStopLng.addTextChangedListener(holder.lngWatcher);

        holder.btnPickLocation.setOnClickListener(v -> showMapPickerDialog(holder.etStopLat, holder.etStopLng, stop));

        holder.btnDeleteStop.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                stops.remove(pos);
                notifyItemRemoved(pos);
                notifyItemRangeChanged(pos, stops.size());
            }
        });
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void showMapPickerDialog(TextInputEditText etLat, TextInputEditText etLng, Map<String, Object> stop) {
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_map_picker, null);

        WebView webView = dialogView.findViewById(R.id.webViewPicker);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);

        Dialog dialog = new Dialog(context);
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
                if (context instanceof android.app.Activity) {
                    ((android.app.Activity) context).runOnUiThread(() -> {
                        try {
                            double lat = Double.parseDouble(latStr);
                            double lng = Double.parseDouble(lngStr);
                            etLat.setText(String.valueOf(lat));
                            etLng.setText(String.valueOf(lng));
                            stop.put("lat", lat);
                            stop.put("lng", lng);
                            dialog.dismiss();
                            Toast.makeText(context, "Location Set: " + lat + ", " + lng, Toast.LENGTH_SHORT).show();
                        } catch (Exception e) {
                            Toast.makeText(context, "Error setting coordinates", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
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

    private void showTimePicker(TimeSelected listener) {
        new TimePickerDialog(context,
                (view, hour, minute) -> listener.onSelected(String.format("%02d:%02d", hour, minute)),
                7, 0, false).show();
    }

    @Override
    public int getItemCount() {
        return stops.size();
    }

    interface TimeSelected {
        void onSelected(String time);
    }

    private TextWatcher afterText(AfterText callback) {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                callback.run(s.toString());
            }
        };
    }

    interface AfterText {
        void run(String value);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvStopNumberEdit;
        TextInputEditText etStopName, etMorningTime, etEveningTime, etSemesterFee, etStopLat, etStopLng;
        MaterialButton btnPickLocation;
        ImageView btnDeleteStop;
        TextWatcher nameWatcher, feeWatcher, latWatcher, lngWatcher;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStopNumberEdit = itemView.findViewById(R.id.tvStopNumberEdit);
            etStopName = itemView.findViewById(R.id.etStopName);
            etMorningTime = itemView.findViewById(R.id.etMorningTime);
            etEveningTime = itemView.findViewById(R.id.etEveningTime);
            etSemesterFee = itemView.findViewById(R.id.etSemesterFee);
            etStopLat = itemView.findViewById(R.id.etStopLat);
            etStopLng = itemView.findViewById(R.id.etStopLng);
            btnPickLocation = itemView.findViewById(R.id.btnPickLocation);
            btnDeleteStop = itemView.findViewById(R.id.btnDeleteStop);
        }
    }
}
