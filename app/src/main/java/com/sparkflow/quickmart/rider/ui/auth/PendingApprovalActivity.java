package com.sparkflow.quickmart.rider.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.model.RiderResponse;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.ui.main.MainActivity;
import com.sparkflow.quickmart.rider.util.Constants;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PendingApprovalActivity extends AppCompatActivity {

    private PreferenceManager prefs;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pending_approval);

        prefs = PreferenceManager.getInstance(this);
        apiService = ApiClient.getApiService();

        TextView tvName = findViewById(R.id.tv_name);
        Button btnCheckStatus = findViewById(R.id.btn_check_status);
        Button btnLogout = findViewById(R.id.btn_logout);

        tvName.setText("Hi, " + prefs.getFirstName() + "!");

        btnCheckStatus.setOnClickListener(v -> checkApprovalStatus());
        btnLogout.setOnClickListener(v -> logout());
    }

    private void checkApprovalStatus() {
        long userId = prefs.getUserId();
        apiService.getRider(userId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<RiderResponse>> call,
                                   Response<ApiResponse<RiderResponse>> resp) {
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    String status = resp.body().getData().getStatus();
                    prefs.setStatus(status);
                    if (Constants.USER_STATUS_ACTIVE.equals(status)) {
                        startActivity(new Intent(PendingApprovalActivity.this, MainActivity.class));
                        finish();
                    } else if (Constants.USER_STATUS_REJECTED.equals(status)) {
                        android.widget.Toast.makeText(PendingApprovalActivity.this,
                                "Your account was rejected. Please contact support.",
                                android.widget.Toast.LENGTH_LONG).show();
                        logout();
                    } else {
                        android.widget.Toast.makeText(PendingApprovalActivity.this,
                                "Still pending. Please wait for admin approval.",
                                android.widget.Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<RiderResponse>> call, Throwable t) {
                android.widget.Toast.makeText(PendingApprovalActivity.this,
                        "Network error. Please try again.", android.widget.Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void logout() {
        prefs.logout();
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }
}
