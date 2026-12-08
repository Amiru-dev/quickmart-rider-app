package com.sparkflow.quickmart.rider.ui.main.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.model.EarningsResponse;
import com.sparkflow.quickmart.rider.data.model.WithdrawalResponse;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.ui.earnings.WithdrawActivity;
import com.sparkflow.quickmart.rider.ui.main.adapters.WithdrawalHistoryAdapter;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EarningsFragment extends Fragment {

    private TextView tvTotal, tvAvailable, tvPending, tvWithdrawn;
    private TextView tvToday, tvWeekly, tvMonthly;
    private TextView tvTotalDeliveries, tvTodayDeliveries;
    private Button btnWithdraw;
    private BarChart barChart;
    private RecyclerView rvWithdrawals;
    private SwipeRefreshLayout swipeRefresh;

    private ApiService apiService;
    private PreferenceManager prefs;
    private WithdrawalHistoryAdapter withdrawalAdapter;
    private List<WithdrawalResponse> withdrawalHistory = new ArrayList<>();
    private double availableBalance = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_earnings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        apiService = ApiClient.getApiService();
        prefs = PreferenceManager.getInstance(requireContext());

        tvTotal = view.findViewById(R.id.tv_total_earnings);
        tvAvailable = view.findViewById(R.id.tv_available_balance);
        tvPending = view.findViewById(R.id.tv_pending_amount);
        tvWithdrawn = view.findViewById(R.id.tv_withdrawn_amount);
        tvToday = view.findViewById(R.id.tv_today_earnings);
        tvWeekly = view.findViewById(R.id.tv_weekly_earnings);
        tvMonthly = view.findViewById(R.id.tv_monthly_earnings);
        tvTotalDeliveries = view.findViewById(R.id.tv_total_deliveries);
        tvTodayDeliveries = view.findViewById(R.id.tv_today_deliveries);
        btnWithdraw = view.findViewById(R.id.btn_withdraw);
        barChart = view.findViewById(R.id.bar_chart);
        rvWithdrawals = view.findViewById(R.id.rv_withdrawals);
        swipeRefresh = view.findViewById(R.id.swipe_refresh);

        withdrawalAdapter = new WithdrawalHistoryAdapter(withdrawalHistory);
        rvWithdrawals.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvWithdrawals.setAdapter(withdrawalAdapter);
        rvWithdrawals.setNestedScrollingEnabled(false);

        btnWithdraw.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), WithdrawActivity.class);
            intent.putExtra("available_balance", availableBalance);
            startActivity(intent);
        });

        swipeRefresh.setOnRefreshListener(this::loadAll);
        swipeRefresh.setColorSchemeResources(R.color.color_primary);

        setupChart();
        loadAll();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadAll();
    }

    private void loadAll() {
        loadEarnings();
        loadWithdrawals();
    }

    private void loadEarnings() {
        long riderId = prefs.getUserId();
        apiService.getEarnings(riderId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<EarningsResponse>> call,
                                   Response<ApiResponse<EarningsResponse>> resp) {
                if (!isAdded()) return;
                swipeRefresh.setRefreshing(false);
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    EarningsResponse e = resp.body().getData();
                    availableBalance = e.getAvailableBalance();

                    tvTotal.setText("LKR " + fmt(e.getTotalEarnings()));
                    tvAvailable.setText("LKR " + fmt(e.getAvailableBalance()));
                    tvPending.setText("LKR " + fmt(e.getPendingAmount()));
                    tvWithdrawn.setText("LKR " + fmt(e.getWithdrawnAmount()));
                    tvToday.setText("LKR " + fmt(e.getTodayEarnings()));
                    tvWeekly.setText("LKR " + fmt(e.getWeeklyEarnings()));
                    tvMonthly.setText("LKR " + fmt(e.getMonthlyEarnings()));
                    tvTotalDeliveries.setText(String.valueOf(e.getTotalDeliveries()));
                    tvTodayDeliveries.setText(String.valueOf(e.getTodayDeliveries()));

                    updateChart(e);
                    btnWithdraw.setEnabled(e.getAvailableBalance() > 0);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<EarningsResponse>> c, Throwable t) {
                if (!isAdded()) return;
                swipeRefresh.setRefreshing(false);
            }
        });
    }

    private void loadWithdrawals() {
        long riderId = prefs.getUserId();
        apiService.getWithdrawals(riderId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<List<WithdrawalResponse>>> call,
                                   Response<ApiResponse<List<WithdrawalResponse>>> resp) {
                if (!isAdded()) return;
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    withdrawalHistory.clear();
                    List<WithdrawalResponse> data = resp.body().getData();
                    if (data != null) withdrawalHistory.addAll(data);
                    withdrawalAdapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<WithdrawalResponse>>> c, Throwable t) {
            }
        });
    }

    private void setupChart() {
        barChart.getDescription().setEnabled(false);
        barChart.setDrawGridBackground(false);
        barChart.getAxisRight().setEnabled(false);
        barChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        barChart.getXAxis().setGranularity(1f);
        barChart.setTouchEnabled(true);
        barChart.setDragEnabled(true);
        barChart.setScaleEnabled(false);
        barChart.getLegend().setEnabled(false);
        barChart.animateY(800);
    }

    private void updateChart(EarningsResponse e) {
        List<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0, (float) e.getTodayEarnings()));
        entries.add(new BarEntry(1, (float) e.getWeeklyEarnings()));
        entries.add(new BarEntry(2, (float) e.getMonthlyEarnings()));
        entries.add(new BarEntry(3, (float) e.getTotalEarnings()));

        BarDataSet dataSet = new BarDataSet(entries, "Earnings");
        dataSet.setColor(requireContext().getColor(R.color.color_primary));
        dataSet.setValueTextColor(requireContext().getColor(R.color.color_text_primary));
        dataSet.setDrawValues(true);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);
        barChart.setData(barData);
        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(
                new String[]{"Today", "Week", "Month", "Total"}));
        barChart.invalidate();
    }

    private String fmt(double v) {
        return String.format("%.0f", v);
    }
}
