package com.sparkflow.quickmart.rider.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.model.AuthResponse;
import com.sparkflow.quickmart.rider.data.model.VerifyOtpRequest;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.ui.main.MainActivity;
import com.sparkflow.quickmart.rider.util.Constants;
import com.sparkflow.quickmart.rider.util.NetworkUtils;

import java.util.concurrent.TimeUnit;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private EditText etPhone;
    private Button btnSendOtp, btnRegister;
    private ProgressBar progressBar;

    private FirebaseAuth firebaseAuth;
    private ApiService apiService;
    private PreferenceManager prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        firebaseAuth = FirebaseAuth.getInstance();
        apiService = ApiClient.getApiService();
        prefs = PreferenceManager.getInstance(this);

        etPhone = findViewById(R.id.et_phone);
        btnSendOtp = findViewById(R.id.btn_send_otp);
        btnRegister = findViewById(R.id.btn_register);
        progressBar = findViewById(R.id.progress_bar);

        btnSendOtp.setOnClickListener(v -> sendOtp());
        btnRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void sendOtp() {
        String phone = etPhone.getText().toString().trim();
        if (TextUtils.isEmpty(phone) || phone.length() < 9) {
            etPhone.setError("Enter a valid phone number");
            return;
        }
        if (!phone.startsWith("+")) phone = "+94" + phone;

        if (!NetworkUtils.isConnected(this)) {
            Toast.makeText(this, "No internet connection", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if phone exists first
        final String finalPhone = phone;
        showLoading(true);
        apiService.checkPhone(finalPhone).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<java.util.Map<String, Boolean>>> call,
                                   Response<ApiResponse<java.util.Map<String, Boolean>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Boolean exists = response.body().getData().get("exists");
                    if (Boolean.TRUE.equals(exists)) {
                        sendFirebaseOtp(finalPhone);
                    } else {
                        showLoading(false);
                        Toast.makeText(LoginActivity.this,
                                "Phone not registered. Please register first.", Toast.LENGTH_LONG).show();
                    }
                } else {
                    showLoading(false);
                    Toast.makeText(LoginActivity.this, "Connection error", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<java.util.Map<String, Boolean>>> call, Throwable t) {
                showLoading(false);
                Toast.makeText(LoginActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void sendFirebaseOtp(String phone) {
        PhoneAuthOptions options = PhoneAuthOptions.newBuilder(firebaseAuth)
                .setPhoneNumber(phone)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    @Override
                    public void onVerificationCompleted(@androidx.annotation.NonNull PhoneAuthCredential cred) {
                        showLoading(false);
                        // Auto-verification: sign in immediately
                        signInWithCredential(phone, cred);
                    }

                    @Override
                    public void onVerificationFailed(@androidx.annotation.NonNull FirebaseException e) {
                        showLoading(false);
                        Toast.makeText(LoginActivity.this,
                                "OTP failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onCodeSent(@androidx.annotation.NonNull String verificationId,
                                           @androidx.annotation.NonNull PhoneAuthProvider.ForceResendingToken token) {
                        showLoading(false);
                        Intent intent = new Intent(LoginActivity.this, OtpVerificationActivity.class);
                        intent.putExtra(Constants.EXTRA_PHONE, phone);
                        intent.putExtra("verification_id", verificationId);
                        intent.putExtra(Constants.EXTRA_FROM_REGISTER, false);
                        startActivity(intent);
                    }
                }).build();
        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private void signInWithCredential(String phone, PhoneAuthCredential cred) {
        showLoading(true);
        firebaseAuth.signInWithCredential(cred).addOnCompleteListener(task -> {
            if (task.isSuccessful() && firebaseAuth.getCurrentUser() != null) {
                String uid = firebaseAuth.getCurrentUser().getUid();
                callVerifyOtp(phone, uid);
            } else {
                showLoading(false);
                Toast.makeText(this, "Authentication failed", Toast.LENGTH_SHORT).show();
            }
        });
    }

    void callVerifyOtp(String phone, String firebaseUid) {
        showLoading(true);
        VerifyOtpRequest req = new VerifyOtpRequest(phone, firebaseUid, prefs.getDeviceToken());
        apiService.verifyOtp(req).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<AuthResponse>> call,
                                   Response<ApiResponse<AuthResponse>> response) {
                showLoading(false);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    AuthResponse auth = response.body().getData();
                    prefs.saveLoginData(auth.getUserId(), auth.getToken(), auth.getPhone(),
                            auth.getFirstName(), auth.getLastName(),
                            auth.getRole(), auth.getStatus(), auth.getProfileImageUrl());
                    ApiClient.reset();

                    if (Constants.USER_STATUS_PENDING.equals(auth.getStatus())) {
                        startActivity(new Intent(LoginActivity.this, PendingApprovalActivity.class));
                    } else if (Constants.USER_STATUS_REJECTED.equals(auth.getStatus())) {
                        Toast.makeText(LoginActivity.this,
                                "Your account has been rejected. Please contact support.",
                                Toast.LENGTH_LONG).show();
                    } else {
                        startActivity(new Intent(LoginActivity.this, MainActivity.class));
                    }
                    finish();
                } else {
                    String msg = response.body() != null ? response.body().getMessage() : "Login failed";
                    Toast.makeText(LoginActivity.this, msg, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AuthResponse>> call, Throwable t) {
                showLoading(false);
                Toast.makeText(LoginActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnSendOtp.setEnabled(!show);
    }
}
