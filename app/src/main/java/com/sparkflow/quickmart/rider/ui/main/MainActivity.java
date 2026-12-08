package com.sparkflow.quickmart.rider.ui.main;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.messaging.FirebaseMessaging;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.service.LocationTrackingService;
import com.sparkflow.quickmart.rider.ui.main.fragments.DashboardFragment;
import com.sparkflow.quickmart.rider.ui.main.fragments.DeliveriesFragment;
import com.sparkflow.quickmart.rider.ui.main.fragments.EarningsFragment;
import com.sparkflow.quickmart.rider.ui.main.fragments.MapFragment;
import com.sparkflow.quickmart.rider.ui.main.fragments.ProfileFragment;
import com.sparkflow.quickmart.rider.ui.nointernet.NoInternetActivity;
import com.sparkflow.quickmart.rider.util.NetworkUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private BottomNavigationView bottomNav;
    private PreferenceManager prefs;
    private ApiService apiService;
    private BroadcastReceiver networkReceiver;
    private boolean wasOffline = false;
    private Runnable pendingMediaAction;
    private Runnable pendingCameraAction;
    private Runnable pendingCallAction;
    private Runnable pendingSmsAction;

    private final ActivityResultLauncher<String[]> multiplePermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    results -> {

                        // ── NOTIFICATION ──
                        Boolean notifGranted = results.get(Manifest.permission.POST_NOTIFICATIONS);
                        if (notifGranted != null && notifGranted) {
                            Log.d(TAG, "POST_NOTIFICATIONS granted");
                        } else if (notifGranted != null) {
                            Log.w(TAG, "POST_NOTIFICATIONS denied");
                            Toast.makeText(this,
                                    "Notifications disabled — you may miss delivery alerts",
                                    Toast.LENGTH_LONG).show();
                        }
                        // Always register FCM token regardless
                        registerDeviceToken();

                        // ── FOREGROUND LOCATION ──
                        Boolean fineLocGranted = results.get(Manifest.permission.ACCESS_FINE_LOCATION);
                        Boolean coarseLocGranted = results.get(Manifest.permission.ACCESS_COARSE_LOCATION);
                        boolean locationGranted = (fineLocGranted != null && fineLocGranted)
                                || (coarseLocGranted != null && coarseLocGranted);

                        if (locationGranted) {
                            Log.d(TAG, "Foreground location permission granted");
                            // Now request background location separately
                            requestBackgroundLocationIfNeeded();
                            if (!prefs.isOnline()) {
                                setOnlineStatus(true);
                            }
                        } else if (fineLocGranted != null) {
                            Log.w(TAG, "Location permission denied");
                            Toast.makeText(this,
                                    "Location permission required for deliveries. " +
                                            "Please enable in Settings.",
                                    Toast.LENGTH_LONG).show();
                        }

                        // ── MEDIA / STORAGE ──
                        Boolean mediaGranted;
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            mediaGranted = results.get(Manifest.permission.READ_MEDIA_IMAGES);
                        } else {
                            mediaGranted = results.get(Manifest.permission.READ_EXTERNAL_STORAGE);
                        }
                        if (mediaGranted != null && mediaGranted) {
                            Log.d(TAG, "Media/storage permission granted");
                        } else if (mediaGranted != null) {
                            Log.w(TAG, "Media/storage permission denied");
                        }

                        // ── CAMERA ──
                        Boolean cameraGranted = results.get(Manifest.permission.CAMERA);
                        if (cameraGranted != null && cameraGranted) {
                            Log.d(TAG, "Camera permission granted");
                        } else if (cameraGranted != null) {
                            Log.w(TAG, "Camera permission denied");
                        }

                        // ── CALL_PHONE ──
                        Boolean callGranted = results.get(Manifest.permission.CALL_PHONE);
                        if (callGranted != null && callGranted) {
                            Log.d(TAG, "CALL_PHONE permission granted");
                        } else if (callGranted != null) {
                            Log.w(TAG, "CALL_PHONE permission denied");
                        }

                        // ── READ_PHONE_STATE ──
                        Boolean phoneStateGranted = results.get(Manifest.permission.READ_PHONE_STATE);
                        if (phoneStateGranted != null && phoneStateGranted) {
                            Log.d(TAG, "READ_PHONE_STATE granted");
                        } else if (phoneStateGranted != null) {
                            Log.w(TAG, "READ_PHONE_STATE denied");
                        }

                        // ── SMS (RECEIVE_SMS + READ_SMS) ──
                        Boolean receiveSmsGranted = results.get(Manifest.permission.RECEIVE_SMS);
                        Boolean readSmsGranted = results.get(Manifest.permission.READ_SMS);
                        if ((receiveSmsGranted != null && receiveSmsGranted)
                                && (readSmsGranted != null && readSmsGranted)) {
                            Log.d(TAG, "SMS permissions granted");
                        } else if (receiveSmsGranted != null || readSmsGranted != null) {
                            Log.w(TAG, "Some SMS permissions denied — OTP auto-read may not work");
                        }

                        // ── WRITE_EXTERNAL_STORAGE (API ≤ 28) ──
                        Boolean writeStorageGranted = results.get(Manifest.permission.WRITE_EXTERNAL_STORAGE);
                        if (writeStorageGranted != null && writeStorageGranted) {
                            Log.d(TAG, "WRITE_EXTERNAL_STORAGE granted");
                        } else if (writeStorageGranted != null) {
                            Log.w(TAG, "WRITE_EXTERNAL_STORAGE denied");
                        }
                    }
            );

    /**
     * Background location launcher — used AFTER foreground location is granted (API 29-30).
     */
    private final ActivityResultLauncher<String> backgroundLocationLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    isGranted -> {
                        if (isGranted) {
                            Log.d(TAG, "ACCESS_BACKGROUND_LOCATION granted");
                        } else {
                            Log.w(TAG, "ACCESS_BACKGROUND_LOCATION denied");
                            Toast.makeText(this,
                                    "Background location helps track deliveries when the app is minimized",
                                    Toast.LENGTH_LONG).show();
                        }
                    }
            );

    /**
     * On-demand foreground location launcher.
     */
    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    results -> {
                        Boolean fineGranted = results.get(Manifest.permission.ACCESS_FINE_LOCATION);
                        if (fineGranted != null && fineGranted) {
                            requestBackgroundLocationIfNeeded();
                            setOnlineStatus(true);
                        } else {
                            Toast.makeText(this,
                                    "Location permission is required to go online",
                                    Toast.LENGTH_LONG).show();
                        }
                    }
            );

    /**
     * On-demand media/storage permission launcher.
     */
    private final ActivityResultLauncher<String> mediaPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    isGranted -> {
                        if (isGranted) {
                            Log.d(TAG, "Media permission granted on demand");
                            if (pendingMediaAction != null) {
                                pendingMediaAction.run();
                            }
                        } else {
                            Toast.makeText(this,
                                    "Storage permission needed to select a photo",
                                    Toast.LENGTH_LONG).show();
                        }
                        pendingMediaAction = null;
                    }
            );

    /**
     * On-demand camera permission launcher.
     */
    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    isGranted -> {
                        if (isGranted) {
                            Log.d(TAG, "Camera permission granted on demand");
                            if (pendingCameraAction != null) {
                                pendingCameraAction.run();
                            }
                        } else {
                            Toast.makeText(this,
                                    "Camera permission needed to take photos",
                                    Toast.LENGTH_LONG).show();
                        }
                        pendingCameraAction = null;
                    }
            );

    /**
     * On-demand CALL_PHONE permission launcher.
     */
    private final ActivityResultLauncher<String> callPhonePermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    isGranted -> {
                        if (isGranted) {
                            Log.d(TAG, "CALL_PHONE permission granted on demand");
                            if (pendingCallAction != null) {
                                pendingCallAction.run();
                            }
                        } else {
                            Toast.makeText(this,
                                    "Phone call permission denied. You can still dial manually.",
                                    Toast.LENGTH_LONG).show();
                        }
                        pendingCallAction = null;
                    }
            );

    /**
     * On-demand SMS permissions launcher.
     */
    private final ActivityResultLauncher<String[]> smsPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    results -> {
                        Boolean receiveGranted = results.get(Manifest.permission.RECEIVE_SMS);
                        Boolean readGranted = results.get(Manifest.permission.READ_SMS);
                        boolean anyGranted = (receiveGranted != null && receiveGranted)
                                || (readGranted != null && readGranted);
                        if (anyGranted) {
                            Log.d(TAG, "SMS permissions granted on demand");
                            if (pendingSmsAction != null) {
                                pendingSmsAction.run();
                            }
                        } else {
                            Toast.makeText(this,
                                    "SMS permissions denied — OTP auto-read won't work",
                                    Toast.LENGTH_LONG).show();
                        }
                        pendingSmsAction = null;
                    }
            );

    // ══════════════════════════════════════════════════════════════
    //  LIFECYCLE
    // ══════════════════════════════════════════════════════════════

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = PreferenceManager.getInstance(this);
        apiService = ApiClient.getApiService();
        bottomNav = findViewById(R.id.bottom_navigation);

        if (!NetworkUtils.isConnected(this)) {
            startActivity(new Intent(this, NoInternetActivity.class));
            return;
        }

        setupBottomNav();
        loadFragment(new DashboardFragment());

        requestAllPermissions();

        fetchUnreadCount();
        fetchAdminPhone();
        registerNetworkReceiver();
    }

    // ══════════════════════════════════════════════════════════════
    //  BULK PERMISSION REQUEST (startup)
    // ══════════════════════════════════════════════════════════════

    private void requestAllPermissions() {
        List<String> permissionsNeeded = new ArrayList<>();
        List<String> rationales = new ArrayList<>();

        // 1) POST_NOTIFICATIONS — API 33+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.POST_NOTIFICATIONS);
                if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                        Manifest.permission.POST_NOTIFICATIONS)) {
                    rationales.add("• Notifications — to alert you about new delivery requests");
                }
            }
        }

        // 2) ACCESS_FINE_LOCATION + ACCESS_COARSE_LOCATION
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.ACCESS_FINE_LOCATION);
            permissionsNeeded.add(Manifest.permission.ACCESS_COARSE_LOCATION);
            if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                    Manifest.permission.ACCESS_FINE_LOCATION)) {
                rationales.add("• Location — to track deliveries and show your position on the map");
            }
        }

        // 3) READ_MEDIA_IMAGES (API 33+) or READ_EXTERNAL_STORAGE (API <33)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.READ_MEDIA_IMAGES);
                if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                        Manifest.permission.READ_MEDIA_IMAGES)) {
                    rationales.add("• Photos — to update your profile picture");
                }
            }
        } else {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.READ_EXTERNAL_STORAGE);
                if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                        Manifest.permission.READ_EXTERNAL_STORAGE)) {
                    rationales.add("• Storage — to select a profile photo");
                }
            }
        }

        // 4) WRITE_EXTERNAL_STORAGE — API ≤ 28 only
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
                // rationale already covered by storage/photos above
            }
        }

        // 5) CAMERA
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.CAMERA);
            if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                    Manifest.permission.CAMERA)) {
                rationales.add("• Camera — to take photos for delivery proof");
            }
        }

        // 6) CALL_PHONE
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.CALL_PHONE);
            if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                    Manifest.permission.CALL_PHONE)) {
                rationales.add("• Phone calls — to contact customers or support directly");
            }
        }

        // 7) READ_PHONE_STATE
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.READ_PHONE_STATE);
            if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                    Manifest.permission.READ_PHONE_STATE)) {
                rationales.add("• Phone state — to manage calls during deliveries");
            }
        }

        // 8) RECEIVE_SMS + READ_SMS (for OTP auto-read)
        boolean needReceiveSms = ContextCompat.checkSelfPermission(this,
                Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED;
        boolean needReadSms = ContextCompat.checkSelfPermission(this,
                Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED;

        if (needReceiveSms) {
            permissionsNeeded.add(Manifest.permission.RECEIVE_SMS);
        }
        if (needReadSms) {
            permissionsNeeded.add(Manifest.permission.READ_SMS);
        }
        if (needReceiveSms || needReadSms) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                    Manifest.permission.RECEIVE_SMS)
                    || ActivityCompat.shouldShowRequestPermissionRationale(this,
                    Manifest.permission.READ_SMS)) {
                rationales.add("• SMS — to auto-read OTP verification codes");
            }
        }

        // NOTE: ACCESS_BACKGROUND_LOCATION is requested separately
        //       AFTER foreground location is granted (Android requirement).

        // ── All already granted ──
        if (permissionsNeeded.isEmpty()) {
            registerDeviceToken();
            requestBackgroundLocationIfNeeded();
            if (!prefs.isOnline()) {
                setOnlineStatus(true);
            }
            return;
        }

        String[] permissionsArray = permissionsNeeded.toArray(new String[0]);

        if (!rationales.isEmpty()) {
            String message = "QuickMart Rider needs the following permissions:\n\n"
                    + String.join("\n", rationales)
                    + "\n\nPlease grant them to ensure the app works correctly.";

            new AlertDialog.Builder(this)
                    .setTitle("Permissions Required")
                    .setMessage(message)
                    .setPositiveButton("Continue", (dialog, which) ->
                            multiplePermissionLauncher.launch(permissionsArray))
                    .setNegativeButton("Not Now", (dialog, which) -> {
                        dialog.dismiss();
                        handlePermissionsDeniedFallback();
                    })
                    .setCancelable(false)
                    .show();
        } else {
            multiplePermissionLauncher.launch(permissionsArray);
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  BACKGROUND LOCATION (must be requested separately, API 29+)
    // ══════════════════════════════════════════════════════════════

    private void requestBackgroundLocationIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return; // Not needed below Android 10
        }

        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            Log.d(TAG, "Background location already granted");
            return;
        }

        if (!hasLocationPermission()) {
            Log.w(TAG, "Foreground location not granted — skipping background location request");
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11+: system won't show a runtime dialog for background location.
            // We must guide the user to Settings → "Allow all the time".
            new AlertDialog.Builder(this)
                    .setTitle("Background Location Needed")
                    .setMessage("To track deliveries when the app is minimized, " +
                            "please select \"Allow all the time\" in location settings.")
                    .setPositiveButton("Open Settings", (d, w) -> {
                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        intent.setData(Uri.fromParts("package", getPackageName(), null));
                        startActivity(intent);
                    })
                    .setNegativeButton("Not Now", (d, w) -> d.dismiss())
                    .show();
        } else {
            // Android 10 (API 29): can request via runtime dialog
            if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
                new AlertDialog.Builder(this)
                        .setTitle("Background Location Needed")
                        .setMessage("To track deliveries when the app is minimized, " +
                                "background location access is required.")
                        .setPositiveButton("Grant", (d, w) ->
                                backgroundLocationLauncher.launch(
                                        Manifest.permission.ACCESS_BACKGROUND_LOCATION))
                        .setNegativeButton("Not Now", (d, w) -> d.dismiss())
                        .show();
            } else {
                backgroundLocationLauncher.launch(
                        Manifest.permission.ACCESS_BACKGROUND_LOCATION);
            }
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  FALLBACK
    // ══════════════════════════════════════════════════════════════

    private void handlePermissionsDeniedFallback() {
        registerDeviceToken();
        if (hasLocationPermission()) {
            requestBackgroundLocationIfNeeded();
            if (!prefs.isOnline()) {
                setOnlineStatus(true);
            }
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  PERMISSION CHECK HELPERS
    // ══════════════════════════════════════════════════════════════

    public boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public boolean hasBackgroundLocationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return hasLocationPermission(); // no separate background permission before API 29
        }
        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public boolean hasNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true;
        }
        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    public boolean hasMediaPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this,
                    Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED;
        } else {
            return ContextCompat.checkSelfPermission(this,
                    Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        }
    }

    public boolean hasCameraPermission() {
        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    public boolean hasCallPhonePermission() {
        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED;
    }

    public boolean hasSmsPermission() {
        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this,
                Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    public boolean hasPhoneStatePermission() {
        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED;
    }

    // ══════════════════════════════════════════════════════════════
    //  ON-DEMAND PERMISSION REQUESTS (called from fragments/activities)
    // ══════════════════════════════════════════════════════════════

    public void requestLocationPermission() {
        if (hasLocationPermission()) return;

        if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                Manifest.permission.ACCESS_FINE_LOCATION)) {
            new AlertDialog.Builder(this)
                    .setTitle("Location Required")
                    .setMessage("Location access is needed to receive and deliver orders. " +
                            "Your location is shared only while you are online.")
                    .setPositiveButton("Grant", (d, w) ->
                            locationPermissionLauncher.launch(new String[]{
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                            }))
                    .setNegativeButton("Cancel", (d, w) -> d.dismiss())
                    .show();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    public void requestMediaPermissionIfNeeded(Runnable onGranted) {
        if (hasMediaPermission()) {
            onGranted.run();
            return;
        }

        pendingMediaAction = onGranted;

        String permission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;

        if (ActivityCompat.shouldShowRequestPermissionRationale(this, permission)) {
            new AlertDialog.Builder(this)
                    .setTitle("Photo Access Required")
                    .setMessage("Permission is needed to select a profile photo from your gallery.")
                    .setPositiveButton("Grant", (d, w) ->
                            mediaPermissionLauncher.launch(permission))
                    .setNegativeButton("Cancel", (d, w) -> {
                        d.dismiss();
                        pendingMediaAction = null;
                    })
                    .show();
        } else {
            mediaPermissionLauncher.launch(permission);
        }
    }

    public void requestCameraPermissionIfNeeded(Runnable onGranted) {
        if (hasCameraPermission()) {
            onGranted.run();
            return;
        }

        pendingCameraAction = onGranted;

        if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                Manifest.permission.CAMERA)) {
            new AlertDialog.Builder(this)
                    .setTitle("Camera Access Required")
                    .setMessage("Camera permission is needed to take photos for delivery proof.")
                    .setPositiveButton("Grant", (d, w) ->
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA))
                    .setNegativeButton("Cancel", (d, w) -> {
                        d.dismiss();
                        pendingCameraAction = null;
                    })
                    .show();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    public void requestCallPhonePermissionIfNeeded(Runnable onGranted) {
        if (hasCallPhonePermission()) {
            onGranted.run();
            return;
        }

        pendingCallAction = onGranted;

        if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                Manifest.permission.CALL_PHONE)) {
            new AlertDialog.Builder(this)
                    .setTitle("Phone Call Permission")
                    .setMessage("Permission is needed to directly call customers or support.")
                    .setPositiveButton("Grant", (d, w) ->
                            callPhonePermissionLauncher.launch(Manifest.permission.CALL_PHONE))
                    .setNegativeButton("Cancel", (d, w) -> {
                        d.dismiss();
                        pendingCallAction = null;
                    })
                    .show();
        } else {
            callPhonePermissionLauncher.launch(Manifest.permission.CALL_PHONE);
        }
    }

    public void requestSmsPermissionsIfNeeded(Runnable onGranted) {
        if (hasSmsPermission()) {
            onGranted.run();
            return;
        }

        pendingSmsAction = onGranted;

        String[] smsPerms = {Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS};

        if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                Manifest.permission.RECEIVE_SMS)) {
            new AlertDialog.Builder(this)
                    .setTitle("SMS Permission Required")
                    .setMessage("SMS access is needed to auto-read OTP verification codes.")
                    .setPositiveButton("Grant", (d, w) ->
                            smsPermissionLauncher.launch(smsPerms))
                    .setNegativeButton("Cancel", (d, w) -> {
                        d.dismiss();
                        pendingSmsAction = null;
                    })
                    .show();
        } else {
            smsPermissionLauncher.launch(smsPerms);
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  BOTTOM NAVIGATION
    // ══════════════════════════════════════════════════════════════

    private void setupBottomNav() {
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment frag = null;
            int id = item.getItemId();
            if (id == R.id.nav_home) frag = new DashboardFragment();
            else if (id == R.id.nav_deliveries) frag = new DeliveriesFragment();
            else if (id == R.id.nav_map) frag = new MapFragment();
            else if (id == R.id.nav_earnings) frag = new EarningsFragment();
            else if (id == R.id.nav_profile) frag = new ProfileFragment();
            if (frag != null) loadFragment(frag);
            return true;
        });
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    public void navigateToDeliveries() {
        bottomNav.setSelectedItemId(R.id.nav_deliveries);
    }

    public void navigateToMap() {
        bottomNav.setSelectedItemId(R.id.nav_map);
    }

    // ══════════════════════════════════════════════════════════════
    //  FCM TOKEN
    // ══════════════════════════════════════════════════════════════

    private void registerDeviceToken() {
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token -> {
            if (token != null) {
                prefs.setDeviceToken(token);
                long userId = prefs.getUserId();
                Map<String, String> body = new HashMap<>();
                body.put("deviceToken", token);
                apiService.updateDeviceToken(userId, body).enqueue(new Callback<>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Void>> c,
                                           Response<ApiResponse<Void>> r) {
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Void>> c, Throwable t) {
                    }
                });
            }
        });
    }

    // ══════════════════════════════════════════════════════════════
    //  API CALLS
    // ══════════════════════════════════════════════════════════════

    private void fetchUnreadCount() {
        long userId = prefs.getUserId();
        apiService.getUnreadCount(userId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Long>>> call,
                                   Response<ApiResponse<Map<String, Long>>> resp) {
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    Long count = resp.body().getData().get("count");
                    if (count != null && count > 0) {
                        BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_home);
                        badge.setNumber(count.intValue());
                        badge.setVisible(true);
                    }
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Long>>> call, Throwable t) {
            }
        });
    }

    private void fetchAdminPhone() {
        apiService.getSettings().enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, String>>> call,
                                   Response<ApiResponse<Map<String, String>>> resp) {
                if (resp.isSuccessful() && resp.body() != null) {
                    Map<String, String> settings = resp.body().getData();
                    if (settings != null && settings.containsKey("admin_phone")) {
                        prefs.setAdminPhone(settings.get("admin_phone"));
                    }
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, String>>> call, Throwable t) {
            }
        });
    }

    // ══════════════════════════════════════════════════════════════
    //  ONLINE STATUS & LOCATION SERVICE
    // ══════════════════════════════════════════════════════════════

    public void setOnlineStatus(boolean online) {
        if (online && !hasLocationPermission()) {
            requestLocationPermission();
            return;
        }

        long userId = prefs.getUserId();
        Map<String, Boolean> body = new HashMap<>();
        body.put("isOnline", online);
        apiService.updateOnlineStatus(userId, body).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> c, Response<ApiResponse<Void>> r) {
                prefs.setOnlineStatus(online);
                if (online) {
                    startLocationService();
                } else {
                    stopLocationService();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> c, Throwable t) {
            }
        });
    }

    private void startLocationService() {
        if (!hasLocationPermission()) {
            Log.e(TAG, "Cannot start location service — permission not granted");
            return;
        }
        Intent intent = new Intent(this, LocationTrackingService.class);
        startForegroundService(intent);
    }

    private void stopLocationService() {
        stopService(new Intent(this, LocationTrackingService.class));
    }

    // ══════════════════════════════════════════════════════════════
    //  NETWORK RECEIVER
    // ══════════════════════════════════════════════════════════════

    private void registerNetworkReceiver() {
        networkReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context ctx, Intent intent) {
                boolean connected = NetworkUtils.isConnected(MainActivity.this);
                if (!connected && !wasOffline) {
                    wasOffline = true;
                    startActivity(new Intent(MainActivity.this, NoInternetActivity.class));
                } else if (connected && wasOffline) {
                    wasOffline = false;
                    Toast.makeText(MainActivity.this, "Back online!",
                            Toast.LENGTH_SHORT).show();
                }
            }
        };
        IntentFilter filter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        registerReceiver(networkReceiver, filter);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(networkReceiver);
        } catch (Exception ignored) {
        }
    }
}