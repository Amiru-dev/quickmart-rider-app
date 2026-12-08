package com.sparkflow.quickmart.rider.ui.delivery;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.model.DirectionsResponse;
import com.sparkflow.quickmart.rider.data.model.OrderResponse;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.util.Constants;
import com.sparkflow.quickmart.rider.util.PolylineDecoder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NavigationActivity extends AppCompatActivity implements OnMapReadyCallback {

    // ── Views ─────────────────────────────────────────────────────────────────
    private GoogleMap googleMap;
    private TextView tvCustomerName, tvAddress, tvEta, tvDistance, tvOrderNum;
    private TextView tvCurrentStep;
    private Button btnOpenGoogleMaps, btnCallCustomer, btnArrived;
    private ImageView ivBack;
    private LinearLayout layoutRouteInfo;

    // ── Location ──────────────────────────────────────────────────────────────
    private FusedLocationProviderClient fusedLocation;
    private LocationCallback locationCallback;
    private LatLng riderPosition;

    // ── Map markers / polyline ────────────────────────────────────────────────
    private Marker riderMarker, customerMarker, shopMarker;
    private Polyline routePolyline;

    // ── Data ──────────────────────────────────────────────────────────────────
    private ApiService apiService;
    private PreferenceManager prefs;
    private OrderResponse order;
    private long orderId;

    // ── State ─────────────────────────────────────────────────────────────────
    private boolean mapReady = false;
    private boolean followRider = true;   // camera follows rider by default
    private boolean orderLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_navigation);

        apiService = ApiClient.getApiService();
        prefs = PreferenceManager.getInstance(this);
        fusedLocation = LocationServices.getFusedLocationProviderClient(this);

        orderId = getIntent().getLongExtra(Constants.EXTRA_ORDER_ID, -1);

        bindViews();
        setupMap();
        setupListeners();

        if (orderId != -1) {
            loadOrder();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    private void bindViews() {
        tvCustomerName = findViewById(R.id.tv_customer_name);
        tvAddress = findViewById(R.id.tv_address);
        tvEta = findViewById(R.id.tv_eta);
        tvDistance = findViewById(R.id.tv_distance);
        tvOrderNum = findViewById(R.id.tv_order_num);
        tvCurrentStep = findViewById(R.id.tv_current_step);
        btnOpenGoogleMaps = findViewById(R.id.btn_open_google_maps);
        btnCallCustomer = findViewById(R.id.btn_call_customer);
        btnArrived = findViewById(R.id.btn_arrived);
        ivBack = findViewById(R.id.iv_back);
        layoutRouteInfo = findViewById(R.id.layout_route_info);
    }

    private void setupMap() {
        SupportMapFragment mapFrag = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFrag != null) mapFrag.getMapAsync(this);
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> finish());

        btnOpenGoogleMaps.setOnClickListener(v -> {
            if (order == null) return;
            Uri uri = Uri.parse("google.navigation:q="
                    + order.getDeliveryLatitude() + "," + order.getDeliveryLongitude()
                    + "&mode=d");
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.setPackage("com.google.android.apps.maps");
            if (intent.resolveActivity(getPackageManager()) != null) {
                startActivity(intent);
            } else {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://maps.google.com/maps?daddr="
                                + order.getDeliveryLatitude() + "," + order.getDeliveryLongitude())));
            }
        });

        btnCallCustomer.setOnClickListener(v -> {
            if (order == null) return;
            startActivity(new Intent(Intent.ACTION_DIAL,
                    Uri.parse("tel:" + order.getCustomerPhone())));
        });

        btnArrived.setOnClickListener(v -> {
            Toast.makeText(this, "Marked as arrived at customer location!", Toast.LENGTH_SHORT).show();
            finish();
        });

        // Toggle follow-rider on map drag
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        mapReady = true;

        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setCompassEnabled(true);
        googleMap.getUiSettings().setMyLocationButtonEnabled(false);
        googleMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);

        // Camera drag disables auto-follow
        googleMap.setOnCameraMoveStartedListener(reason -> {
            if (reason == GoogleMap.OnCameraMoveStartedListener.REASON_GESTURE) {
                followRider = false;
                // Show "re-center" button
                findViewById(R.id.btn_recenter).setVisibility(View.VISIBLE);
            }
        });

        // Shop marker
        LatLng shopLatLng = new LatLng(Constants.SHOP_LAT, Constants.SHOP_LNG);
        shopMarker = googleMap.addMarker(new MarkerOptions()
                .position(shopLatLng)
                .title("QuickMart Shop")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE))
                .snippet("Pickup point"));

        // Re-center button
        findViewById(R.id.btn_recenter).setOnClickListener(v -> {
            followRider = true;
            v.setVisibility(View.GONE);
            if (riderPosition != null) {
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(riderPosition, 16f));
            }
        });

        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            googleMap.setMyLocationEnabled(true);
        }

        startLocationUpdates();

        // Draw customer marker if order already loaded
        if (orderLoaded && order != null) {
            addCustomerMarker();
        }
    }

    private void loadOrder() {
        apiService.getOrder(orderId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<OrderResponse>> call,
                                   Response<ApiResponse<OrderResponse>> resp) {
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    order = resp.body().getData();
                    orderLoaded = true;
                    bindOrderInfo();
                    if (mapReady) addCustomerMarker();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<OrderResponse>> c, Throwable t) {
                Toast.makeText(NavigationActivity.this,
                        "Failed to load order details", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void bindOrderInfo() {
        tvCustomerName.setText(order.getCustomerName());
        tvAddress.setText(order.getDeliveryAddress());
        tvOrderNum.setText("#" + order.getOrderNumber());

        String payment = order.isCod() ? "💵 COD — collect cash" : "💳 Already paid";
        tvCurrentStep.setText(payment);
    }

    private void addCustomerMarker() {
        if (googleMap == null || order == null) return;

        LatLng customerPos = new LatLng(order.getDeliveryLatitude(), order.getDeliveryLongitude());

        if (customerMarker != null) customerMarker.remove();
        customerMarker = googleMap.addMarker(new MarkerOptions()
                .position(customerPos)
                .title(order.getCustomerName())
                .snippet(order.getDeliveryAddress())
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));

        // Zoom to show both shop and customer
        LatLngBounds.Builder bounds = new LatLngBounds.Builder();
        bounds.include(new LatLng(Constants.SHOP_LAT, Constants.SHOP_LNG));
        bounds.include(customerPos);
        if (riderPosition != null) bounds.include(riderPosition);

        try {
            googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), 120));
        } catch (Exception e) {
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(customerPos, 13f));
        }

        // Fetch route if we already have rider position
        if (riderPosition != null) fetchRoute(riderPosition, customerPos);
    }

    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, Constants.RC_LOCATION);
            return;
        }

        LocationRequest req = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY,
                Constants.LOCATION_UPDATE_INTERVAL)
                .setMinUpdateIntervalMillis(Constants.LOCATION_MIN_INTERVAL)
                .setMinUpdateDistanceMeters(Constants.LOCATION_MIN_DISTANCE)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                Location loc = result.getLastLocation();
                if (loc == null || googleMap == null) return;

                riderPosition = new LatLng(loc.getLatitude(), loc.getLongitude());

                // Update or create rider marker
                if (riderMarker == null) {
                    riderMarker = googleMap.addMarker(new MarkerOptions()
                            .position(riderPosition)
                            .title("You")
                            .icon(BitmapDescriptorFactory.defaultMarker(
                                    BitmapDescriptorFactory.HUE_BLUE)));
                } else {
                    riderMarker.setPosition(riderPosition);
                }

                // Animate camera to follow rider
                if (followRider) {
                    googleMap.animateCamera(CameraUpdateFactory.newCameraPosition(
                            new CameraPosition.Builder()
                                    .target(riderPosition)
                                    .zoom(16f)
                                    .bearing(loc.getBearing())
                                    .tilt(30f)
                                    .build()));
                }

                // Update backend + Firebase
                pushLocationToServer(loc.getLatitude(), loc.getLongitude());

                // Re-fetch route periodically when near customer
                if (orderLoaded && order != null) {
                    LatLng customerPos = new LatLng(
                            order.getDeliveryLatitude(), order.getDeliveryLongitude());
                    fetchRoute(riderPosition, customerPos);
                }
            }
        };

        fusedLocation.requestLocationUpdates(req, locationCallback, getMainLooper());
    }

    private void fetchRoute(LatLng origin, LatLng dest) {
        String originStr = origin.latitude + "," + origin.longitude;
        String destStr = dest.latitude + "," + dest.longitude;

        apiService.getDirections(originStr, destStr, Constants.MAPS_API_KEY)
                .enqueue(new Callback<>() {
                    @Override
                    public void onResponse(Call<DirectionsResponse> call,
                                           Response<DirectionsResponse> resp) {
                        if (resp.body() == null) return;
                        DirectionsResponse dir = resp.body();
                        if (!"OK".equals(dir.getStatus())) return;

                        // Update ETA & distance
                        String eta = dir.getDurationText();
                        String dist = dir.getDistanceText();
                        runOnUiThread(() -> {
                            tvEta.setText("⏱ " + (eta.isEmpty() ? "—" : eta));
                            tvDistance.setText("📍 " + (dist.isEmpty() ? "—" : dist));
                            layoutRouteInfo.setVisibility(View.VISIBLE);
                        });

                        // Draw polyline
                        String points = dir.getPolylinePoints();
                        if (points != null) drawRoute(points);
                    }

                    @Override
                    public void onFailure(Call<DirectionsResponse> c, Throwable t) {
                        // Silently fail — map still usable
                    }
                });
    }

    private void drawRoute(String encodedPolyline) {
        if (googleMap == null) return;
        runOnUiThread(() -> {
            if (routePolyline != null) routePolyline.remove();
            List<LatLng> pts = PolylineDecoder.decode(encodedPolyline);
            routePolyline = googleMap.addPolyline(new PolylineOptions()
                    .addAll(pts)
                    .width(10f)
                    .color(ContextCompat.getColor(NavigationActivity.this, R.color.color_primary))
                    .geodesic(true)
                    .zIndex(1f));
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    private void pushLocationToServer(double lat, double lng) {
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

        // Also push to Firebase Realtime Database for live customer tracking
        try {
            com.google.firebase.database.DatabaseReference db =
                    com.google.firebase.database.FirebaseDatabase.getInstance().getReference();
            Map<String, Object> update = new HashMap<>();
            update.put("latitude", lat);
            update.put("longitude", lng);
            update.put("timestamp", System.currentTimeMillis());
            if (orderId != -1) {
                db.child("deliveries").child(String.valueOf(orderId))
                        .child("riderLocation").updateChildren(update);
            }
            db.child(Constants.DB_RIDER_STATUS).child(String.valueOf(riderId))
                    .updateChildren(update);
        } catch (Exception ignored) {
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == Constants.RC_LOCATION
                && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startLocationUpdates();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (fusedLocation != null && locationCallback != null)
            fusedLocation.removeLocationUpdates(locationCallback);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (googleMap != null) startLocationUpdates();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (fusedLocation != null && locationCallback != null)
            fusedLocation.removeLocationUpdates(locationCallback);
    }
}
