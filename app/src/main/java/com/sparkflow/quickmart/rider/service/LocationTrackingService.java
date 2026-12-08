package com.sparkflow.quickmart.rider.service;

import android.Manifest;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.IBinder;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.sparkflow.quickmart.rider.QuickMartRiderApp;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.ui.main.MainActivity;
import com.sparkflow.quickmart.rider.util.Constants;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LocationTrackingService extends Service {

    private FusedLocationProviderClient fusedLocation;
    private LocationCallback locationCallback;
    private ApiService apiService;
    private PreferenceManager prefs;

    @Override
    public void onCreate() {
        super.onCreate();
        fusedLocation = LocationServices.getFusedLocationProviderClient(this);
        apiService = ApiClient.getApiService();
        prefs = PreferenceManager.getInstance(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(Constants.NOTIF_ID_FOREGROUND_SERVICE, buildNotification());
        startLocationUpdates();
        return START_STICKY;
    }

    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            stopSelf();
            return;
        }

        LocationRequest req = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                Constants.LOCATION_UPDATE_INTERVAL)
                .setMinUpdateIntervalMillis(Constants.LOCATION_MIN_INTERVAL)
                .setMinUpdateDistanceMeters(Constants.LOCATION_MIN_DISTANCE)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult result) {
                Location loc = result.getLastLocation();
                if (loc == null) return;

                double lat = loc.getLatitude();
                double lng = loc.getLongitude();

                // Only send location if accuracy is good AND rider is moving
                if (loc.getAccuracy() < 50 && loc.getSpeed() > 0.5) {
                    sendLocationUpdate(lat, lng);
                    updateFirebaseLocation(lat, lng);
                } else {
                    android.util.Log.d(
                            "LocationTracking",
                            "Location ignored. Accuracy: " + loc.getAccuracy() +
                                    " Speed: " + loc.getSpeed()
                    );
                }
            }
        };

        fusedLocation.requestLocationUpdates(req, locationCallback, Looper.getMainLooper());
    }

    private void sendLocationUpdate(double lat, double lng) {
        long riderId = prefs.getUserId();
        Map<String, Double> body = new HashMap<>();
        body.put("latitude", lat);
        body.put("longitude", lng);
        apiService.updateLocation(riderId, body).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> c, Response<ApiResponse<Void>> r) {
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> c, Throwable t) {
            }
        });
    }

    private void updateFirebaseLocation(double lat, double lng) {
        try {
            DatabaseReference db = FirebaseDatabase.getInstance().getReference();

            Map<String, Object> update = new HashMap<>();
            update.put("latitude", lat);
            update.put("longitude", lng);
            update.put("timestamp", System.currentTimeMillis());

            db.child(Constants.DB_RIDER_STATUS)
                    .child(String.valueOf(prefs.getUserId()))
                    .updateChildren(update)
                    .addOnSuccessListener(unused -> {
                        // Success
                        android.util.Log.d("FirebaseLocation", "Location updated successfully");
                    })
                    .addOnFailureListener(e -> {
                        // Failure
                        android.util.Log.e("FirebaseLocation", "Location update failed", e);
                    });

        } catch (Exception e) {
            android.util.Log.e("FirebaseLocation", "Exception updating location", e);
        }
    }

    private Notification buildNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, QuickMartRiderApp.CHANNEL_LOCATION)
                .setContentTitle("QuickMart Rider")
                .setContentText("Location tracking active — You're online")
                .setSmallIcon(R.drawable.ic_location)
                .setContentIntent(pi)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (fusedLocation != null && locationCallback != null)
            fusedLocation.removeLocationUpdates(locationCallback);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
