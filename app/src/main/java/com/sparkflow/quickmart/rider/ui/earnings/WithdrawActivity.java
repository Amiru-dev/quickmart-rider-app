package com.sparkflow.quickmart.rider.ui.earnings;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.model.WithdrawalRequest;
import com.sparkflow.quickmart.rider.data.model.WithdrawalResponse;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class WithdrawActivity extends AppCompatActivity {

    private TextView tvAvailableBalance;
    private TextInputEditText etAmount, etBankName, etAccountNumber;
    private AutoCompleteTextView actvMethod;
    private Button btnWithdraw;
    private ProgressBar progressBar;

    private ApiService apiService;
    private PreferenceManager prefs;
    private double availableBalance;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_withdraw);

        apiService = ApiClient.getApiService();
        prefs = PreferenceManager.getInstance(this);
        availableBalance = getIntent().getDoubleExtra("available_balance", 0);

        tvAvailableBalance = findViewById(R.id.tv_available_balance);
        etAmount = findViewById(R.id.et_amount);
        etBankName = findViewById(R.id.et_bank_name);
        etAccountNumber = findViewById(R.id.et_account_number);
        actvMethod = findViewById(R.id.actv_method);
        btnWithdraw = findViewById(R.id.btn_withdraw);
        progressBar = findViewById(R.id.progress_bar);

        tvAvailableBalance.setText("Available: LKR " + String.format("%.2f", availableBalance));

        String[] methods = {"Bank Transfer", "Cash", "Mobile Wallet"};
        actvMethod.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, methods));
        actvMethod.setText(methods[0], false);

        btnWithdraw.setOnClickListener(v -> requestWithdrawal());
        findViewById(R.id.iv_back).setOnClickListener(v -> finish());
    }

    private void requestWithdrawal() {
        String amountStr = etAmount.getText().toString().trim();
        String bank = etBankName.getText().toString().trim();
        String account = etAccountNumber.getText().toString().trim();
        String method = actvMethod.getText().toString().trim();

        if (TextUtils.isEmpty(amountStr)) {
            etAmount.setError("Required");
            return;
        }
        double amount = Double.parseDouble(amountStr);
        if (amount <= 0) {
            etAmount.setError("Enter a valid amount");
            return;
        }
        if (amount > availableBalance) {
            etAmount.setError("Exceeds available balance");
            return;
        }
        if (TextUtils.isEmpty(bank)) {
            etBankName.setError("Required");
            return;
        }
        if (TextUtils.isEmpty(account)) {
            etAccountNumber.setError("Required");
            return;
        }

        showLoading(true);
        WithdrawalRequest req = new WithdrawalRequest(amount, method, bank, account);
        apiService.requestWithdrawal(prefs.getUserId(), req).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<WithdrawalResponse>> call,
                                   Response<ApiResponse<WithdrawalResponse>> resp) {
                showLoading(false);
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    Toast.makeText(WithdrawActivity.this,
                            "✅ Withdrawal request submitted!", Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    String msg = resp.body() != null ? resp.body().getMessage() : "Request failed";
                    Toast.makeText(WithdrawActivity.this, msg, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<WithdrawalResponse>> c, Throwable t) {
                showLoading(false);
                Toast.makeText(WithdrawActivity.this, "Network error", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnWithdraw.setEnabled(!show);
    }
}
