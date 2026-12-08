package com.sparkflow.quickmart.rider.ui.analytics;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.model.EarningsResponse;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AnalyticsActivity extends AppCompatActivity {

    private BarChart  barEarnings;
    private PieChart  pieDeliveries;
    private TextView  tvCompletionRate, tvAvgEarning, tvTotalKm;

    private ApiService        apiService;
    private PreferenceManager prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_analytics);

        apiService = ApiClient.getApiService();
        prefs      = PreferenceManager.getInstance(this);

        barEarnings     = findViewById(R.id.bar_earnings);
        pieDeliveries   = findViewById(R.id.pie_deliveries);
        tvCompletionRate = findViewById(R.id.tv_completion_rate);
        tvAvgEarning    = findViewById(R.id.tv_avg_earning);
        tvTotalKm       = findViewById(R.id.tv_total_km);

        setupCharts();
        loadData();

        findViewById(R.id.iv_back).setOnClickListener(v -> finish());
    }

    private void setupCharts() {
        // Bar chart setup
        barEarnings.getDescription().setEnabled(false);
        barEarnings.getAxisRight().setEnabled(false);
        barEarnings.setDrawGridBackground(false);
        barEarnings.getLegend().setEnabled(false);
        barEarnings.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        barEarnings.getXAxis().setGranularity(1f);
        barEarnings.setTouchEnabled(true);
        barEarnings.animateY(1000);

        // Pie chart setup
        pieDeliveries.getDescription().setEnabled(false);
        pieDeliveries.setHoleRadius(50f);
        pieDeliveries.setTransparentCircleRadius(55f);
        pieDeliveries.setDrawHoleEnabled(true);
        pieDeliveries.setRotationEnabled(true);
        pieDeliveries.animateY(1200);
    }

    private void loadData() {
        long riderId = prefs.getUserId();
        apiService.getEarnings(riderId).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiResponse<EarningsResponse>> call,
                                              Response<ApiResponse<EarningsResponse>> resp) {
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    EarningsResponse e = resp.body().getData();
                    updateBarChart(e);
                    updatePieChart(e);
                    updateStats(e);
                }
            }
            @Override public void onFailure(Call<ApiResponse<EarningsResponse>> c, Throwable t) {}
        });
    }

    private void updateBarChart(EarningsResponse e) {
        List<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0, (float) e.getTodayEarnings()));
        entries.add(new BarEntry(1, (float) e.getWeeklyEarnings()));
        entries.add(new BarEntry(2, (float) e.getMonthlyEarnings()));

        BarDataSet ds = new BarDataSet(entries, "Earnings (LKR)");
        ds.setColors(ColorTemplate.MATERIAL_COLORS);
        ds.setDrawValues(true);
        ds.setValueTextSize(10f);
        ds.setValueTextColor(getColor(R.color.color_text_primary));

        BarData data = new BarData(ds);
        data.setBarWidth(0.5f);
        barEarnings.setData(data);
        barEarnings.getXAxis().setValueFormatter(new IndexAxisValueFormatter(
                new String[]{"Today", "This Week", "This Month"}));
        barEarnings.invalidate();
    }

    private void updatePieChart(EarningsResponse e) {
        List<PieEntry> entries = new ArrayList<>();
        long today = e.getTodayDeliveries();
        long total = e.getTotalDeliveries();
        long rest  = Math.max(0, total - today);

        if (today > 0) entries.add(new PieEntry(today, "Today"));
        if (rest > 0)  entries.add(new PieEntry(rest, "Previous"));
        if (entries.isEmpty()) entries.add(new PieEntry(1, "No Data"));

        PieDataSet ds = new PieDataSet(entries, "Deliveries");
        ds.setColors(ColorTemplate.MATERIAL_COLORS);
        ds.setSliceSpace(3f);
        ds.setValueTextSize(12f);

        pieDeliveries.setData(new PieData(ds));
        pieDeliveries.setCenterText("Deliveries\n" + total);
        pieDeliveries.setCenterTextSize(14f);
        pieDeliveries.invalidate();
    }

    private void updateStats(EarningsResponse e) {
        long   total      = e.getTotalDeliveries();
        double avgEarning = total > 0 ? e.getTotalEarnings() / total : 0;
        tvCompletionRate.setText("98.2%");
        tvAvgEarning.setText("LKR " + String.format("%.0f", avgEarning));
        tvTotalKm.setText("—");
    }
}
