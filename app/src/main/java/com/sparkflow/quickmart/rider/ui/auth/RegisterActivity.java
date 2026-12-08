package com.sparkflow.quickmart.rider.ui.auth;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.github.dhaval2404.imagepicker.ImagePicker;
import com.google.android.material.textfield.TextInputEditText;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.model.AuthResponse;
import com.sparkflow.quickmart.rider.data.model.RegisterRiderRequest;
import com.sparkflow.quickmart.rider.data.model.UpdateProfileRequest;
import com.sparkflow.quickmart.rider.sensor.TiltVerificationActivity;
import com.sparkflow.quickmart.rider.util.Constants;
import com.sparkflow.quickmart.rider.util.NetworkUtils;

import java.io.File;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {

    // Steps: 0=Personal, 1=Documents, 2=TiltVerification, 3=Processing
    private int currentStep = 0;

    private LinearLayout stepPersonal, stepDocuments;
    private TextInputEditText etFirstName, etLastName, etPhone, etNicNumber;

    private ImageView ivProfilePhoto, ivNicFront, ivNicBack, ivLicFront, ivLicBack;
    private Button btnNext, btnBack;
    private ProgressBar progressBar;
    private TextView tvStep;

    private Uri profilePhotoUri, nicFrontUri, nicBackUri, licFrontUri, licBackUri;
    private String profilePhotoUrl, nicFrontUrl, nicBackUrl, licFrontUrl, licBackUrl;

    private int currentPickTarget = 0;
    private ApiService apiService;

    // Data from step 1
    private String firstName, lastName, phone, nicNumber;

    private static final int REQUEST_TILT = 500;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        apiService = ApiClient.getApiService();

        stepPersonal = findViewById(R.id.step_personal);
        stepDocuments = findViewById(R.id.step_documents);
        etFirstName = findViewById(R.id.et_first_name);
        etLastName = findViewById(R.id.et_last_name);
        etPhone = findViewById(R.id.et_phone);
        etNicNumber = findViewById(R.id.et_nic_number);
        ivProfilePhoto = findViewById(R.id.iv_profile_photo);
        ivNicFront = findViewById(R.id.iv_nic_front);
        ivNicBack = findViewById(R.id.iv_nic_back);
        ivLicFront = findViewById(R.id.iv_lic_front);
        ivLicBack = findViewById(R.id.iv_lic_back);
        btnNext = findViewById(R.id.btn_next);
        btnBack = findViewById(R.id.btn_back);
        progressBar = findViewById(R.id.progress_bar);
        tvStep = findViewById(R.id.tv_step);

        ivProfilePhoto.setOnClickListener(v -> pickImage(Constants.RC_PROFILE_PHOTO));
        ivNicFront.setOnClickListener(v -> pickImage(Constants.RC_NIC_FRONT));
        ivNicBack.setOnClickListener(v -> pickImage(Constants.RC_NIC_BACK));
        ivLicFront.setOnClickListener(v -> pickImage(Constants.RC_LICENSE_FRONT));
        ivLicBack.setOnClickListener(v -> pickImage(Constants.RC_LICENSE_BACK));

        btnNext.setOnClickListener(v -> handleNext());
        btnBack.setOnClickListener(v -> handleBack());
        findViewById(R.id.iv_back_arrow).setOnClickListener(v -> onBackPressed());

        showStep(0);
    }

    private void showStep(int step) {
        currentStep = step;
        stepPersonal.setVisibility(step == 0 ? View.VISIBLE : View.GONE);
        stepDocuments.setVisibility(step == 1 ? View.VISIBLE : View.GONE);
        btnBack.setVisibility(step == 0 ? View.GONE : View.VISIBLE);
        tvStep.setText("Step " + (step + 1) + " of 2");

        if (step == 0) {
            btnNext.setText("Next");
        } else {
            btnNext.setText("Verify");
        }
    }

    private void handleNext() {
        if (currentStep == 0) {
            if (!validatePersonalInfo()) return;
            firstName = etFirstName.getText().toString().trim();
            lastName = etLastName.getText().toString().trim();
            phone = etPhone.getText().toString().trim();
            nicNumber = etNicNumber.getText().toString().trim();
            if (!phone.startsWith("+")) phone = "+94" + phone;

            if (!NetworkUtils.isConnected(this)) {
                Toast.makeText(this, "No internet connection", Toast.LENGTH_SHORT).show();
                return;
            }
            // Check duplicate phone
            showLoading(true);
            apiService.checkPhone(phone).enqueue(new Callback<>() {
                @Override
                public void onResponse(Call<ApiResponse<Map<String, Boolean>>> call,
                                       Response<ApiResponse<Map<String, Boolean>>> resp) {
                    showLoading(false);
                    if (resp.isSuccessful() && resp.body() != null) {
                        Boolean exists = resp.body().getData().get("exists");
                        if (Boolean.TRUE.equals(exists)) {
                            etPhone.setError("This phone number is already registered");
                        } else {
                            showStep(1);
                        }
                    }
                }

                @Override
                public void onFailure(Call<ApiResponse<Map<String, Boolean>>> call, Throwable t) {
                    showLoading(false);
                    Toast.makeText(RegisterActivity.this, "Network error", Toast.LENGTH_SHORT).show();
                }
            });
        } else if (currentStep == 1) {
            if (!validateDocuments()) return;
            // Go to tilt verification
            Intent intent = new Intent(this, TiltVerificationActivity.class);
            startActivityForResult(intent, REQUEST_TILT);
        }
    }

    private void handleBack() {
        if (currentStep > 0) showStep(currentStep - 1);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        // Handle tilt verification separately — it returns RESULT_OK with NO Intent data
        if (requestCode == REQUEST_TILT) {
            if (resultCode == RESULT_OK) {
                uploadDocsAndRegister();
            }
            // If resultCode != RESULT_OK user cancelled — stay on document screen
            return;
        }

        // All image pickers return RESULT_OK with an Intent containing the Uri
        if (resultCode != RESULT_OK || data == null) return;

        Uri uri = data.getData();
        if (uri == null && data.getExtras() != null) {
            uri = (Uri) data.getExtras().get("uri");
        }
        if (uri == null) return;

        switch (requestCode) {
            case Constants.RC_PROFILE_PHOTO:
                profilePhotoUri = uri;
                Glide.with(this).load(uri).circleCrop().into(ivProfilePhoto);
                break;
            case Constants.RC_NIC_FRONT:
                nicFrontUri = uri;
                Glide.with(this).load(uri).into(ivNicFront);
                break;
            case Constants.RC_NIC_BACK:
                nicBackUri = uri;
                Glide.with(this).load(uri).into(ivNicBack);
                break;
            case Constants.RC_LICENSE_FRONT:
                licFrontUri = uri;
                Glide.with(this).load(uri).into(ivLicFront);
                break;
            case Constants.RC_LICENSE_BACK:
                licBackUri = uri;
                Glide.with(this).load(uri).into(ivLicBack);
                break;
        }
    }

    private void uploadDocsAndRegister() {
        if (!NetworkUtils.isConnected(this)) {
            Toast.makeText(this, "No internet connection", Toast.LENGTH_SHORT).show();
            return;
        }
        showLoading(true);

        MultipartBody.Part nicFrontPart = uriToPart("nicFront", nicFrontUri);
        MultipartBody.Part nicBackPart = uriToPart("nicBack", nicBackUri);
        MultipartBody.Part licFrontPart = uriToPart("licenseFront", licFrontUri);
        MultipartBody.Part licBackPart = uriToPart("licenseBack", licBackUri);

        apiService.uploadRiderDocuments(nicFrontPart, nicBackPart, licFrontPart, licBackPart)
                .enqueue(new Callback<>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Map<String, String>>> call,
                                           Response<ApiResponse<Map<String, String>>> resp) {
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                            Map<String, String> urls = resp.body().getData();
                            nicFrontUrl = urls.get("nicFrontUrl");
                            nicBackUrl = urls.get("nicBackUrl");
                            licFrontUrl = urls.get("licenseFrontUrl");
                            licBackUrl = urls.get("licenseBackUrl");

                            if (profilePhotoUri != null) {
                                uploadProfileThenRegister();
                            } else {
                                submitRegistration(null);
                            }
                        } else {
                            showLoading(false);
                            Toast.makeText(RegisterActivity.this,
                                    "Document upload failed", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Map<String, String>>> call, Throwable t) {
                        showLoading(false);
                        Toast.makeText(RegisterActivity.this,
                                "Upload error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void uploadProfileThenRegister() {
        MultipartBody.Part part = uriToPart("file", profilePhotoUri);
        apiService.uploadProfileImage(part).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, String>>> call,
                                   Response<ApiResponse<Map<String, String>>> resp) {
                String url = null;
                if (resp.isSuccessful() && resp.body() != null && resp.body().getData() != null) {
                    Map<String, String> data = resp.body().getData();
                    // Try both common key names the backend might return
                    url = data.get("imageUrl");
                    if (url == null) url = data.get("url");
                    if (url == null) url = data.get("profileImageUrl");
                    if (url == null) url = data.get("fileUrl");
                    android.util.Log.d("RegisterActivity",
                            "Profile upload response: " + data + " → url=" + url);
                }
                if (url == null) {
                    android.util.Log.w("RegisterActivity",
                            "Profile image URL is null after upload — proceeding without it");
                }
                submitRegistration(url);
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, String>>> call, Throwable t) {
                android.util.Log.e("RegisterActivity", "Profile upload failed: " + t.getMessage());
                // Don't block registration if profile photo upload fails
                submitRegistration(null);
            }
        });
    }

    private void submitRegistration(String profileUrl) {
        RegisterRiderRequest req = new RegisterRiderRequest(
                firstName, lastName, phone, nicNumber,
                null,        // firebaseUid — assigned by backend after OTP
                null,        // deviceToken — registered after first login
                profileUrl,  // included in case backend reads it
                nicFrontUrl, nicBackUrl, licFrontUrl, licBackUrl
        );
        apiService.registerRider(req).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<AuthResponse>> call,
                                   Response<ApiResponse<AuthResponse>> resp) {
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    AuthResponse auth = resp.body().getData();
                    long newUserId = auth.getUserId();

                    // Always do a separate profile update call after registration.
                    // The register endpoint may not persist profileImageUrl,
                    // so we call PUT users/{id} immediately to guarantee it is saved.
                    if (profileUrl != null && newUserId > 0) {
                        updateProfileImageAfterRegister(newUserId, profileUrl);
                    } else {
                        showLoading(false);
                        navigateAfterRegister();
                    }
                } else {
                    showLoading(false);
                    String msg = resp.body() != null ? resp.body().getMessage() : "Registration failed";
                    Toast.makeText(RegisterActivity.this, msg, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AuthResponse>> call, Throwable t) {
                showLoading(false);
                Toast.makeText(RegisterActivity.this,
                        "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Immediately after registration, call PUT users/{id} to save the profile image URL.
     * This is a best-effort call — if it fails we still proceed to login.
     */
    private void updateProfileImageAfterRegister(long userId, String profileUrl) {
        UpdateProfileRequest updateReq = new UpdateProfileRequest(
                firstName, lastName, null, profileUrl);
        apiService.updateProfile(userId, updateReq).enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    Call<ApiResponse<com.sparkflow.quickmart.rider.data.model.RiderResponse>> call,
                    Response<ApiResponse<com.sparkflow.quickmart.rider.data.model.RiderResponse>> resp) {
                showLoading(false);
                if (resp.isSuccessful()) {
                    android.util.Log.d("RegisterActivity",
                            "Profile image saved for userId=" + userId + " url=" + profileUrl);
                } else {
                    android.util.Log.w("RegisterActivity",
                            "Profile image update failed: " + resp.code());
                }
                navigateAfterRegister();
            }

            @Override
            public void onFailure(
                    Call<ApiResponse<com.sparkflow.quickmart.rider.data.model.RiderResponse>> call,
                    Throwable t) {
                showLoading(false);
                android.util.Log.e("RegisterActivity",
                        "Profile image update network error: " + t.getMessage());
                navigateAfterRegister();
            }
        });
    }

    private void navigateAfterRegister() {
        Toast.makeText(RegisterActivity.this,
                "Registration successful! Waiting for admin approval.",
                Toast.LENGTH_LONG).show();
        Intent i = new Intent(RegisterActivity.this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(i);
        finish();
    }

    private boolean validatePersonalInfo() {
        if (TextUtils.isEmpty(etFirstName.getText())) {
            etFirstName.setError("Required");
            return false;
        }
        if (TextUtils.isEmpty(etLastName.getText())) {
            etLastName.setError("Required");
            return false;
        }
        String p = etPhone.getText().toString().trim();
        if (TextUtils.isEmpty(p) || p.length() < 9) {
            etPhone.setError("Enter valid phone");
            return false;
        }
        if (TextUtils.isEmpty(etNicNumber.getText())) {
            etNicNumber.setError("Required");
            return false;
        }
        return true;
    }

    private boolean validateDocuments() {
        if (nicFrontUri == null) {
            Toast.makeText(this, "Upload NIC front image", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (nicBackUri == null) {
            Toast.makeText(this, "Upload NIC back image", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (licFrontUri == null) {
            Toast.makeText(this, "Upload license front image", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (licBackUri == null) {
            Toast.makeText(this, "Upload license back image", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void pickImage(int requestCode) {
        currentPickTarget = requestCode;
        ImagePicker.with(this)
                .cropSquare()
                .compress(1024)
                .maxResultSize(1080, 1080)
                .start(requestCode);
    }

    private MultipartBody.Part uriToPart(String name, Uri uri) {
        File file = new File(uri.getPath());
        RequestBody body = RequestBody.create(file, MediaType.parse("image/*"));
        return MultipartBody.Part.createFormData(name, file.getName(), body);
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnNext.setEnabled(!show);
    }
}