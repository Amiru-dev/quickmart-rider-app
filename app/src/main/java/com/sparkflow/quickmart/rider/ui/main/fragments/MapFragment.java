package com.sparkflow.quickmart.rider.ui.main.fragments;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;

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
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.maps.android.SphericalUtil;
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

public class MapFragment extends Fragment implements OnMapReadyCallback {

    private GoogleMap googleMap;
    private FusedLocationProviderClient fusedLocation;
    private LocationCallback locationCallback;

    private Marker riderMarker, shopMarker, customerMarker;
    private Polyline routePolyline;

    private ApiService apiService;
    private PreferenceManager prefs;

    private CardView layoutActiveDelivery;
    private TextView tvMapOrderNum, tvMapCustomer, tvMapEta, tvMapDistance;
    private Button btnNavigate;

    private OrderResponse activeOrder;

    private long lastLocationSent = 0;

    private LatLng lastRouteOrigin;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        apiService = ApiClient.getApiService();
        prefs = PreferenceManager.getInstance(requireContext());
        fusedLocation = LocationServices.getFusedLocationProviderClient(requireContext());

        layoutActiveDelivery = view.findViewById(R.id.layout_active_delivery);
        tvMapOrderNum = view.findViewById(R.id.tv_map_order_num);
        tvMapCustomer = view.findViewById(R.id.tv_map_customer);
        tvMapEta = view.findViewById(R.id.tv_map_eta);
        tvMapDistance = view.findViewById(R.id.tv_map_distance);
        btnNavigate = view.findViewById(R.id.btn_navigate);

        SupportMapFragment mapFrag = (SupportMapFragment)
                getChildFragmentManager().findFragmentById(R.id.map);
        if (mapFrag != null) mapFrag.getMapAsync(this);

        loadActiveDelivery();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setMyLocationButtonEnabled(true);

        // Shop marker
        LatLng shopLatLng = new LatLng(Constants.SHOP_LAT, Constants.SHOP_LNG);
        shopMarker = googleMap.addMarker(new MarkerOptions()
                .position(shopLatLng)
                .title("QuickMart Shop")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE)));
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(shopLatLng, 13f));

        startLocationUpdates();
    }

    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 102);
            return;
        }
        try {
            googleMap.setMyLocationEnabled(true);
        } catch (Exception ignored) {
        }

        LocationRequest req = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY,
                Constants.LOCATION_UPDATE_INTERVAL).build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                Location loc = result.getLastLocation();
                if (loc == null || googleMap == null) return;

                if (loc.getAccuracy() > 40) return;

                LatLng riderPos = new LatLng(loc.getLatitude(), loc.getLongitude());
                if (riderMarker == null) {
                    riderMarker = googleMap.addMarker(new MarkerOptions()
                            .position(riderPos)
                            .title("You")
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE)));
                } else {
                    riderMarker.setPosition(riderPos);
                }

                // Send location to backend
                long now = System.currentTimeMillis();

                if (now - lastLocationSent > 10000) {
                    updateLocationToServer(loc.getLatitude(), loc.getLongitude());
                    lastLocationSent = now;
                }

                // Update route if active delivery
                if (activeOrder != null) {
                    if (lastRouteOrigin == null ||
                            SphericalUtil.computeDistanceBetween(lastRouteOrigin, riderPos) > 150) {

                        lastRouteOrigin = riderPos;
                        fetchRoute(riderPos,
                                new LatLng(activeOrder.getDeliveryLatitude(),
                                        activeOrder.getDeliveryLongitude()));
                    }
                }
            }
        };
        fusedLocation.requestLocationUpdates(req, locationCallback,
                requireActivity().getMainLooper());
    }

    private void loadActiveDelivery() {
        long riderId = prefs.getUserId();
        apiService.getActiveDeliveries(riderId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<List<OrderResponse>>> call,
                                   Response<ApiResponse<List<OrderResponse>>> resp) {
                if (!isAdded()) return;
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    List<OrderResponse> orders = resp.body().getData();
                    if (orders != null && !orders.isEmpty()) {
                        activeOrder = orders.get(0);
                        showActiveDeliveryCard(activeOrder);
                    } else {
                        layoutActiveDelivery.setVisibility(View.GONE);
                    }
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<OrderResponse>>> c, Throwable t) {
                Log.e("MapFragment", "loadActiveDelivery() error", t);
            }
        });
    }

    private void showActiveDeliveryCard(OrderResponse order) {
        layoutActiveDelivery.setVisibility(View.VISIBLE);
        tvMapOrderNum.setText("#" + order.getOrderNumber());
        tvMapCustomer.setText(order.getCustomerName() + " • " + order.getDeliveryAddress());

        // Place customer marker
        if (googleMap != null) {
            LatLng customerPos = new LatLng(order.getDeliveryLatitude(), order.getDeliveryLongitude());
            if (customerMarker == null) {
                customerMarker = googleMap.addMarker(new MarkerOptions()
                        .position(customerPos)
                        .title(order.getCustomerName())
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
            }
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(customerPos, 14f));
        }

        btnNavigate.setOnClickListener(v -> {
            // Open Google Maps navigation
            android.content.Intent intent = new android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("google.navigation:q=" +
                            order.getDeliveryLatitude() + "," + order.getDeliveryLongitude()));
            intent.setPackage("com.google.android.apps.maps");
            if (intent.resolveActivity(requireActivity().getPackageManager()) != null) {
                startActivity(intent);
            } else {
                startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://maps.google.com/maps?daddr=" +
                                order.getDeliveryLatitude() + "," + order.getDeliveryLongitude())));
            }
        });
    }

    private void fetchRoute(LatLng origin, LatLng dest) {
        String originStr = origin.latitude + "," + origin.longitude;
        String destStr = dest.latitude + "," + dest.longitude;

        apiService.getDirections(originStr, destStr, Constants.MAPS_API_KEY)
                .enqueue(new Callback<>() {
                    @Override
                    public void onResponse(Call<DirectionsResponse> call,
                                           Response<DirectionsResponse> resp) {
                        if (!isAdded() || resp.body() == null) return;
                        DirectionsResponse dir = resp.body();
                        if ("OK".equals(dir.getStatus())) {
                            String points = dir.getPolylinePoints();
                            if (points != null) drawRoute(points);
                            tvMapEta.setText("ETA: " + dir.getDurationText());
                            tvMapDistance.setText(dir.getDistanceText());
                        }
                    }

                    @Override
                    public void onFailure(Call<DirectionsResponse> c, Throwable t) {
                        Log.e("MapFragment", "Directions API failed", t);
                    }
                });
    }

    private void drawRoute(String encodedPolyline) {
        if (googleMap == null) return;
        if (routePolyline != null) routePolyline.remove();
        List<LatLng> pts = PolylineDecoder.decode(encodedPolyline);
        routePolyline = googleMap.addPolyline(new PolylineOptions()
                .addAll(pts)
                .width(8f)
                .color(requireContext().getColor(R.color.color_primary))
                .geodesic(true));
    }

    private void updateLocationToServer(double lat, double lng) {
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
                Log.e("MapFragment", "updateLocationToServer() error", t);
            }
        });
    }

    @Override
    public void onPause() {
        super.onPause();
        if (fusedLocation != null && locationCallback != null) {
            fusedLocation.removeLocationUpdates(locationCallback);
            locationCallback = null;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (fusedLocation != null && locationCallback != null) {
            fusedLocation.removeLocationUpdates(locationCallback);
            locationCallback = null;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (googleMap != null && locationCallback == null) {
            startLocationUpdates();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {

        if (requestCode == 102 && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {

            startLocationUpdates();
        }
    }
}
