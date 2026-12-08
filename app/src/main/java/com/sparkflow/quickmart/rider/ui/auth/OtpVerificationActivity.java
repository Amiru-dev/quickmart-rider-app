package com.sparkflow.quickmart.rider.ui.auth;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.telephony.SmsMessage;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthProvider;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.util.Constants;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OtpVerificationActivity extends AppCompatActivity {

    private EditText[] otpFields;
    private Button btnVerify, btnResend;
    private TextView tvTimer, tvPhone;
    private ProgressBar progressBar;

    private String verificationId, phone;
    private boolean fromRegister;
    private String firebaseUidFromRegister;

    private FirebaseAuth firebaseAuth;
    private PreferenceManager prefs;
    private CountDownTimer timer;

    private BroadcastReceiver smsReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp_verification);

        firebaseAuth = FirebaseAuth.getInstance();
        prefs = PreferenceManager.getInstance(this);

        verificationId = getIntent().getStringExtra("verification_id");
        phone = getIntent().getStringExtra(Constants.EXTRA_PHONE);
        fromRegister = getIntent().getBooleanExtra(Constants.EXTRA_FROM_REGISTER, false);
        firebaseUidFromRegister = getIntent().getStringExtra(Constants.EXTRA_FIREBASE_UID);

        tvPhone = findViewById(R.id.tv_phone);
        btnVerify = findViewById(R.id.btn_verify);
        btnResend = findViewById(R.id.btn_resend);
        tvTimer = findViewById(R.id.tv_timer);
        progressBar = findViewById(R.id.progress_bar);

        tvPhone.setText("OTP sent to " + phone);

        // Setup 6 individual OTP boxes
        otpFields = new EditText[]{
                findViewById(R.id.et_otp1), findViewById(R.id.et_otp2),
                findViewById(R.id.et_otp3), findViewById(R.id.et_otp4),
                findViewById(R.id.et_otp5), findViewById(R.id.et_otp6)
        };
        setupOtpFields();
        startTimer();
        registerSmsReceiver();

        btnVerify.setOnClickListener(v -> verifyOtp());
        btnResend.setOnClickListener(v -> resendOtp());

        // Back button
        findViewById(R.id.iv_back).setOnClickListener(v -> onBackPressed());
    }

    private void setupOtpFields() {
        for (int i = 0; i < otpFields.length; i++) {
            final int idx = i;
            otpFields[i].addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int st, int c, int a) {
                }

                @Override
                public void onTextChanged(CharSequence s, int st, int b, int c) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (s.length() == 1 && idx < otpFields.length - 1) {
                        otpFields[idx + 1].requestFocus();
                    }
                }
            });
            otpFields[i].setOnKeyListener((v, key, event) -> {
                if (key == KeyEvent.KEYCODE_DEL && event.getAction() == KeyEvent.ACTION_DOWN
                        && otpFields[idx].getText().toString().isEmpty() && idx > 0) {
                    otpFields[idx - 1].requestFocus();
                    otpFields[idx - 1].setText("");
                }
                return false;
            });
        }
    }

    private void startTimer() {
        btnResend.setEnabled(false);
        btnResend.setAlpha(0.4f);
        timer = new CountDownTimer(60000, 1000) {
            @Override
            public void onTick(long ms) {
                tvTimer.setText("Resend in " + (ms / 1000) + "s");
            }

            @Override
            public void onFinish() {
                tvTimer.setText("You can resend OTP now");
                btnResend.setEnabled(true);
                btnResend.setAlpha(1.0f);
            }
        }.start();
    }

    private void registerSmsReceiver() {
        smsReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context ctx, Intent intent) {
                if ("android.provider.Telephony.SMS_RECEIVED".equals(intent.getAction())) {
                    Object[] pdus = (Object[]) intent.getExtras().get("pdus");
                    if (pdus == null) return;
                    for (Object pdu : pdus) {
                        SmsMessage sms = SmsMessage.createFromPdu((byte[]) pdu);
                        String body = sms.getMessageBody();
                        Matcher matcher = Pattern.compile("\\d{6}").matcher(body);
                        if (matcher.find()) {
                            autoFillOtp(matcher.group());
                        }
                    }
                }
            }
        };
        IntentFilter filter = new IntentFilter("android.provider.Telephony.SMS_RECEIVED");
        filter.setPriority(999);
        registerReceiver(smsReceiver, filter);
    }

    private void autoFillOtp(String otp) {
        if (otp.length() == 6) {
            for (int i = 0; i < 6; i++) {
                otpFields[i].setText(String.valueOf(otp.charAt(i)));
            }
            otpFields[5].requestFocus();
        }
    }

    private String getOtp() {
        StringBuilder sb = new StringBuilder();
        for (EditText f : otpFields) sb.append(f.getText().toString().trim());
        return sb.toString();
    }

    private void verifyOtp() {
        String otp = getOtp();
        if (otp.length() != 6) {
            Toast.makeText(this, "Enter the complete 6-digit OTP", Toast.LENGTH_SHORT).show();
            return;
        }
        showLoading(true);

        if (fromRegister && firebaseUidFromRegister != null) {
            // During registration, firebase UID already known
            LoginActivity loginActivity = new LoginActivity();
            loginActivity.callVerifyOtp(phone, firebaseUidFromRegister);
        } else {
            PhoneAuthCredential cred = PhoneAuthProvider.getCredential(verificationId, otp);
            firebaseAuth.signInWithCredential(cred).addOnCompleteListener(task -> {
                if (task.isSuccessful() && firebaseAuth.getCurrentUser() != null) {
                    String uid = firebaseAuth.getCurrentUser().getUid();
                    callBackendVerify(phone, uid);
                } else {
                    showLoading(false);
                    Toast.makeText(this, "Invalid OTP. Please try again.", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void callBackendVerify(String phone, String uid) {
        // Delegate to LoginActivity's method via Intent to avoid duplication
        showLoading(false);
        // Re-use LoginActivity logic: post to backend verify-otp
        com.sparkflow.quickmart.rider.data.model.VerifyOtpRequest req =
                new com.sparkflow.quickmart.rider.data.model.VerifyOtpRequest(phone, uid, prefs.getDeviceToken());
        ApiClient.getApiService().verifyOtp(req).enqueue(
                new retrofit2.Callback<>() {
                    @Override
                    public void onResponse(
                            retrofit2.Call<com.sparkflow.quickmart.rider.data.model.ApiResponse<
                                    com.sparkflow.quickmart.rider.data.model.AuthResponse>> call,
                            retrofit2.Response<com.sparkflow.quickmart.rider.data.model.ApiResponse<
                                    com.sparkflow.quickmart.rider.data.model.AuthResponse>> response) {
                        showLoading(false);
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            com.sparkflow.quickmart.rider.data.model.AuthResponse auth = response.body().getData();
                            prefs.saveLoginData(auth.getUserId(), auth.getToken(), auth.getPhone(),
                                    auth.getFirstName(), auth.getLastName(),
                                    auth.getRole(), auth.getStatus(), auth.getProfileImageUrl());
                            ApiClient.reset();

                            if (Constants.USER_STATUS_PENDING.equals(auth.getStatus())) {
                                Intent i = new Intent(OtpVerificationActivity.this,
                                        PendingApprovalActivity.class);
                                startActivity(i);
                            } else {
                                Intent i = new Intent(OtpVerificationActivity.this,
                                        com.sparkflow.quickmart.rider.ui.main.MainActivity.class);
                                startActivity(i);
                            }
                            finishAffinity();
                        } else {
                            String msg = response.body() != null ? response.body().getMessage() : "Verification failed";
                            Toast.makeText(OtpVerificationActivity.this, msg, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            retrofit2.Call<com.sparkflow.quickmart.rider.data.model.ApiResponse<
                                    com.sparkflow.quickmart.rider.data.model.AuthResponse>> call,
                            Throwable t) {
                        showLoading(false);
                        Toast.makeText(OtpVerificationActivity.this,
                                "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void resendOtp() {
        // Re-send OTP to same phone number via Firebase
        com.google.firebase.auth.PhoneAuthOptions options =
                com.google.firebase.auth.PhoneAuthOptions.newBuilder(firebaseAuth)
                        .setPhoneNumber(phone)
                        .setTimeout(60L, java.util.concurrent.TimeUnit.SECONDS)
                        .setActivity(this)
                        .setCallbacks(new com.google.firebase.auth.PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                            @Override
                            public void onVerificationCompleted(
                                    @androidx.annotation.NonNull com.google.firebase.auth.PhoneAuthCredential cred) {
                                firebaseAuth.signInWithCredential(cred).addOnCompleteListener(task -> {
                                    if (task.isSuccessful() && firebaseAuth.getCurrentUser() != null) {
                                        callBackendVerify(phone, firebaseAuth.getCurrentUser().getUid());
                                    }
                                });
                            }

                            @Override
                            public void onVerificationFailed(
                                    @androidx.annotation.NonNull com.google.firebase.FirebaseException e) {
                                android.widget.Toast.makeText(OtpVerificationActivity.this,
                                        "Failed to resend OTP: " + e.getMessage(),
                                        android.widget.Toast.LENGTH_LONG).show();
                            }

                            @Override
                            public void onCodeSent(
                                    @androidx.annotation.NonNull String newVerificationId,
                                    @androidx.annotation.NonNull com.google.firebase.auth.PhoneAuthProvider.ForceResendingToken token) {
                                verificationId = newVerificationId;
                                // Clear OTP fields
                                for (android.widget.EditText f : otpFields) f.setText("");
                                otpFields[0].requestFocus();
                                // Restart timer and disable resend again
                                btnResend.setEnabled(false);
                                startTimer();
                                android.widget.Toast.makeText(OtpVerificationActivity.this,
                                        "OTP resent successfully", android.widget.Toast.LENGTH_SHORT).show();
                            }
                        }).build();
        com.google.firebase.auth.PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnVerify.setEnabled(!show);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
        try {
            unregisterReceiver(smsReceiver);
        } catch (Exception ignored) {
        }
    }
}