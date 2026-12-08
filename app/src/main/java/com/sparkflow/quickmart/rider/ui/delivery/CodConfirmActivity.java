package com.sparkflow.quickmart.rider.ui.delivery;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.util.Constants;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CodConfirmActivity extends AppCompatActivity {

    private TextView tvAmount, tvOrderNum, tvInstruction;
    private Button btnConfirm;
    private ProgressBar progressBar;

    private ApiService apiService;
    private PreferenceManager prefs;
    private long orderId;
    private double amount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cod_confirm);

        apiService = ApiClient.getApiService();
        prefs = PreferenceManager.getInstance(this);
        orderId = getIntent().getLongExtra(Constants.EXTRA_ORDER_ID, -1);
        amount = getIntent().getDoubleExtra(Constants.EXTRA_AMOUNT, 0);
        String orderNum = getIntent().getStringExtra(Constants.EXTRA_ORDER_NUMBER);

        tvAmount = findViewById(R.id.tv_amount);
        tvOrderNum = findViewById(R.id.tv_order_num);
        tvInstruction = findViewById(R.id.tv_instruction);
        btnConfirm = findViewById(R.id.btn_confirm);
        progressBar = findViewById(R.id.progress_bar);

        tvAmount.setText("LKR " + String.format("%.2f", amount));
        tvOrderNum.setText("Order #" + orderNum);
        tvInstruction.setText("Please collect LKR " + String.format("%.2f", amount)
                + " cash from the customer and confirm below.");

        btnConfirm.setOnClickListener(v -> confirmPayment());
        findViewById(R.id.iv_back).setOnClickListener(v -> finish());
    }

    private void confirmPayment() {
        if (orderId == -1) return;
        showLoading(true);
        apiService.confirmCodPayment(orderId, prefs.getUserId()).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call,
                                   Response<ApiResponse<Void>> resp) {
                showLoading(false);
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    Toast.makeText(CodConfirmActivity.this,
                            "✅ Cash payment confirmed!", Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    Toast.makeText(CodConfirmActivity.this,
                            "Confirmation failed. Please try again.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> c, Throwable t) {
                showLoading(false);
                Toast.makeText(CodConfirmActivity.this,
                        "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnConfirm.setEnabled(!show);
    }
}
