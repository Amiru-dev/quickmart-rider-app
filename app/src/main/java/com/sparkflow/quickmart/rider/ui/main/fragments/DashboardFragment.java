package com.sparkflow.quickmart.rider.ui.main.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.model.EarningsResponse;
import com.sparkflow.quickmart.rider.data.model.OrderResponse;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.ui.delivery.DeliveryDetailActivity;
import com.sparkflow.quickmart.rider.ui.main.MainActivity;
import com.sparkflow.quickmart.rider.ui.main.adapters.AvailableDeliveryAdapter;
import com.sparkflow.quickmart.rider.ui.notifications.NotificationsActivity;
import com.sparkflow.quickmart.rider.util.Constants;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DashboardFragment extends Fragment {

    private MaterialSwitch switchOnline;
    private TextView tvGreeting, tvOnlineStatus;
    private TextView tvTodayDeliveries, tvTodayEarnings, tvTotalDistance;
    private TextView tvActiveOrderNum, tvActiveCustomer, tvActiveAmount, tvActiveStatus;
    private MaterialCardView cardActiveDelivery;
    private LinearLayout layoutNoActive;
    private RecyclerView rvAvailable;
    private SwipeRefreshLayout swipeRefresh;
    private TextView tvAvailableCount;

    private ApiService apiService;
    private PreferenceManager prefs;
    private AvailableDeliveryAdapter availableAdapter;
    private List<OrderResponse> availableOrders = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        apiService = ApiClient.getApiService();
        prefs = PreferenceManager.getInstance(requireContext());

        switchOnline = view.findViewById(R.id.switch_online);
        tvGreeting = view.findViewById(R.id.tv_greeting);
        tvOnlineStatus = view.findViewById(R.id.tv_online_status);
        tvTodayDeliveries = view.findViewById(R.id.tv_today_deliveries);
        tvTodayEarnings = view.findViewById(R.id.tv_today_earnings);
        tvTotalDistance = view.findViewById(R.id.tv_total_distance);
        cardActiveDelivery = view.findViewById(R.id.card_active_delivery);
        tvActiveOrderNum = view.findViewById(R.id.tv_active_order_num);
        tvActiveCustomer = view.findViewById(R.id.tv_active_customer);
        tvActiveAmount = view.findViewById(R.id.tv_active_amount);
        tvActiveStatus = view.findViewById(R.id.tv_active_status);
        layoutNoActive = view.findViewById(R.id.layout_no_active);
        rvAvailable = view.findViewById(R.id.rv_available_deliveries);
        swipeRefresh = view.findViewById(R.id.swipe_refresh);
        tvAvailableCount = view.findViewById(R.id.tv_available_count);

        tvGreeting.setText("Hi, " + prefs.getFirstName() + "! 👋");

        // Online toggle
        switchOnline.setChecked(prefs.isOnline());
        updateOnlineUI(prefs.isOnline());
        switchOnline.setOnCheckedChangeListener((btn, isChecked) -> {
            updateOnlineUI(isChecked);
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).setOnlineStatus(isChecked);
            }
        });

        // Available deliveries RecyclerView
        availableAdapter = new AvailableDeliveryAdapter(availableOrders, this::onDeliveryClicked);
        rvAvailable.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvAvailable.setAdapter(availableAdapter);

        // Active delivery click
        cardActiveDelivery.setOnClickListener(v -> {
            // Open active delivery detail
        });

        // Notifications
        view.findViewById(R.id.iv_notifications).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));

        swipeRefresh.setOnRefreshListener(this::loadData);
        swipeRefresh.setColorSchemeResources(R.color.color_primary);

        loadData();
    }

    private void loadData() {
        loadActiveDelivery();
        loadEarnings();
    }

    private void loadActiveDelivery() {
        long riderId = prefs.getUserId();
        apiService.getActiveDeliveries(riderId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<List<OrderResponse>>> call,
                                   Response<ApiResponse<List<OrderResponse>>> resp) {
                if (!isAdded()) return;
                swipeRefresh.setRefreshing(false);
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    List<OrderResponse> orders = resp.body().getData();
                    if (orders != null && !orders.isEmpty()) {
                        showActiveDelivery(orders.get(0));
                        // Show remaining as "available" (ASSIGNED ones)
                    } else {
                        cardActiveDelivery.setVisibility(View.GONE);
                        layoutNoActive.setVisibility(View.VISIBLE);
                    }
                    loadAvailableFromAll(orders);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<OrderResponse>>> c, Throwable t) {
                if (!isAdded()) return;
                swipeRefresh.setRefreshing(false);
            }
        });
    }

    private void showActiveDelivery(OrderResponse order) {
        cardActiveDelivery.setVisibility(View.VISIBLE);
        layoutNoActive.setVisibility(View.GONE);
        tvActiveOrderNum.setText("#" + order.getOrderNumber());
        tvActiveCustomer.setText(order.getCustomerName());
        tvActiveAmount.setText("LKR " + String.format("%.0f", order.getTotalAmount()));
        tvActiveStatus.setText(formatStatus(order.getOrderStatus()));

        // Navigate button
        cardActiveDelivery.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), DeliveryDetailActivity.class);
            intent.putExtra(Constants.EXTRA_ORDER_ID, order.getId());
            startActivity(intent);
        });
    }

    private void loadAvailableFromAll(List<OrderResponse> activeOrders) {
        // Fetch all rider orders, filter those just assigned
        long riderId = prefs.getUserId();
        apiService.getRiderOrders(riderId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<List<OrderResponse>>> call,
                                   Response<ApiResponse<List<OrderResponse>>> resp) {
                if (!isAdded()) return;
                if (resp.isSuccessful() && resp.body() != null) {
                    List<OrderResponse> all = resp.body().getData();
                    availableOrders.clear();
                    if (all != null) {
                        for (OrderResponse o : all) {
                            if (Constants.STATUS_ASSIGNED.equals(o.getOrderStatus())) {
                                availableOrders.add(o);
                            }
                        }
                    }
                    tvAvailableCount.setText(availableOrders.size() + " new");
                    availableAdapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<OrderResponse>>> c, Throwable t) {
            }
        });
    }

    private void loadEarnings() {
        long riderId = prefs.getUserId();
        apiService.getEarnings(riderId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<EarningsResponse>> call,
                                   Response<ApiResponse<EarningsResponse>> resp) {
                if (!isAdded()) return;
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    EarningsResponse e = resp.body().getData();
                    tvTodayDeliveries.setText(String.valueOf(e.getTodayDeliveries()));
                    tvTodayEarnings.setText("LKR " + String.format("%.0f", e.getTodayEarnings()));
                    tvTotalDistance.setText("—");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<EarningsResponse>> c, Throwable t) {
            }
        });
    }

    private void onDeliveryClicked(OrderResponse order) {
        Intent intent = new Intent(requireContext(), DeliveryDetailActivity.class);
        intent.putExtra(Constants.EXTRA_ORDER_ID, order.getId());
        startActivity(intent);
    }

    private void updateOnlineUI(boolean online) {
        if (online) {
            tvOnlineStatus.setText("You're Online");
            tvOnlineStatus.setTextColor(requireContext().getColor(R.color.color_success));
        } else {
            tvOnlineStatus.setText("You're Offline");
            tvOnlineStatus.setTextColor(requireContext().getColor(R.color.color_error));
        }
    }

    private String formatStatus(String s) {
        if (s == null) return "";
        return s.replace("_", " ");
    }
}
