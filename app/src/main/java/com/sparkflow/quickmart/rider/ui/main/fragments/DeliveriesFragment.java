package com.sparkflow.quickmart.rider.ui.main.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.tabs.TabLayout;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.model.OrderResponse;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.ui.delivery.DeliveryDetailActivity;
import com.sparkflow.quickmart.rider.ui.main.adapters.DeliveryListAdapter;
import com.sparkflow.quickmart.rider.util.Constants;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DeliveriesFragment extends Fragment {

    private RecyclerView    rvDeliveries;
    private SwipeRefreshLayout swipeRefresh;
    private TabLayout       tabLayout;
    private TextView        tvEmpty;

    private ApiService        apiService;
    private PreferenceManager prefs;
    private DeliveryListAdapter adapter;
    private List<OrderResponse> allOrders   = new ArrayList<>();
    private List<OrderResponse> shown       = new ArrayList<>();

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                              @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_deliveries, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        apiService   = ApiClient.getApiService();
        prefs        = PreferenceManager.getInstance(requireContext());
        rvDeliveries = view.findViewById(R.id.rv_deliveries);
        swipeRefresh = view.findViewById(R.id.swipe_refresh);
        tabLayout    = view.findViewById(R.id.tab_layout);
        tvEmpty      = view.findViewById(R.id.tv_empty);

        adapter = new DeliveryListAdapter(shown, order -> {
            Intent intent = new Intent(requireContext(), DeliveryDetailActivity.class);
            intent.putExtra(Constants.EXTRA_ORDER_ID, order.getId());
            startActivity(intent);
        });
        rvDeliveries.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvDeliveries.setAdapter(adapter);

        tabLayout.addTab(tabLayout.newTab().setText("Active"));
        tabLayout.addTab(tabLayout.newTab().setText("Delivered"));
        tabLayout.addTab(tabLayout.newTab().setText("All"));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) { filterOrders(tab.getPosition()); }
            @Override public void onTabUnselected(TabLayout.Tab t) {}
            @Override public void onTabReselected(TabLayout.Tab t) {}
        });

        swipeRefresh.setOnRefreshListener(this::loadOrders);
        swipeRefresh.setColorSchemeResources(R.color.color_primary);

        loadOrders();
    }

    @Override public void onResume() {
        super.onResume();
        loadOrders();
    }

    private void loadOrders() {
        long riderId = prefs.getUserId();
        apiService.getRiderOrders(riderId).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiResponse<List<OrderResponse>>> call,
                                              Response<ApiResponse<List<OrderResponse>>> resp) {
                if (!isAdded()) return;
                swipeRefresh.setRefreshing(false);
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    allOrders.clear();
                    List<OrderResponse> data = resp.body().getData();
                    if (data != null) allOrders.addAll(data);
                    filterOrders(tabLayout.getSelectedTabPosition());
                }
            }
            @Override public void onFailure(Call<ApiResponse<List<OrderResponse>>> c, Throwable t) {
                if (!isAdded()) return;
                swipeRefresh.setRefreshing(false);
            }
        });
    }

    private void filterOrders(int tab) {
        shown.clear();
        for (OrderResponse o : allOrders) {
            if (tab == 0 && o.isActive())      shown.add(o);
            else if (tab == 1 && o.isDelivered()) shown.add(o);
            else if (tab == 2)                 shown.add(o);
        }
        adapter.notifyDataSetChanged();
        tvEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
