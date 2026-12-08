package com.sparkflow.quickmart.rider.ui.main.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.github.dhaval2404.imagepicker.ImagePicker;
import com.google.android.material.textfield.TextInputEditText;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.model.RiderResponse;
import com.sparkflow.quickmart.rider.data.model.UpdateProfileRequest;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.ui.auth.LoginActivity;
import com.sparkflow.quickmart.rider.ui.main.MainActivity;
import com.sparkflow.quickmart.rider.util.Constants;

import java.io.File;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileFragment extends Fragment {

    private CircleImageView ivProfile;
    private TextInputEditText etFirstName, etLastName, etPhone, etEmail;
    private TextView tvNicNumber, tvStatus, tvRating, tvDeliveries, tvJoined;
    private Button btnSave, btnLogout, btnCallAdmin;
    private View layoutDocuments;
    private android.widget.ImageView ivNicFront, ivNicBack, ivLicFront, ivLicBack;

    private ApiService apiService;
    private PreferenceManager prefs;
    private String newProfileImageUrl;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        apiService = ApiClient.getApiService();
        prefs = PreferenceManager.getInstance(requireContext());

        ivProfile = view.findViewById(R.id.iv_profile);
        etFirstName = view.findViewById(R.id.et_first_name);
        etLastName = view.findViewById(R.id.et_last_name);
        etPhone = view.findViewById(R.id.et_phone);
        etEmail = view.findViewById(R.id.et_email);
        tvNicNumber = view.findViewById(R.id.tv_nic_number);
        tvStatus = view.findViewById(R.id.tv_status);
        tvRating = view.findViewById(R.id.tv_rating);
        tvDeliveries = view.findViewById(R.id.tv_deliveries);
        tvJoined = view.findViewById(R.id.tv_joined);
        btnSave = view.findViewById(R.id.btn_save);
        btnLogout = view.findViewById(R.id.btn_logout);
        btnCallAdmin = view.findViewById(R.id.btn_call_admin);
        ivNicFront = view.findViewById(R.id.iv_nic_front);
        ivNicBack = view.findViewById(R.id.iv_nic_back);
        ivLicFront = view.findViewById(R.id.iv_lic_front);
        ivLicBack = view.findViewById(R.id.iv_lic_back);

        ivProfile.setOnClickListener(v -> pickProfilePhoto());
        btnSave.setOnClickListener(v -> saveProfile());
        btnLogout.setOnClickListener(v -> logout());
        btnCallAdmin.setOnClickListener(v -> callAdmin());

        loadProfile();
    }

    private void loadProfile() {
        long riderId = prefs.getUserId();
        apiService.getRiderById(riderId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<RiderResponse>> call,
                                   Response<ApiResponse<RiderResponse>> resp) {
                if (!isAdded()) return;
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    bindProfile(resp.body().getData());
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<RiderResponse>> c, Throwable t) {
                // Load from prefs as fallback
                bindFromPrefs();
            }
        });
    }

    private void bindProfile(RiderResponse r) {
        etFirstName.setText(r.getFirstName());
        etLastName.setText(r.getLastName());
        etPhone.setText(r.getPhone());
        etPhone.setEnabled(false);

        tvNicNumber.setText(r.getNicNumber() != null ? r.getNicNumber() : "—");
        tvStatus.setText(r.getStatus());
        tvRating.setText(r.getAverageRating() != null ?
                String.format("%.1f ★", r.getAverageRating()) : "No ratings");
        tvDeliveries.setText(String.valueOf(r.getTotalDeliveries()));
        tvJoined.setText(r.getCreatedAt() != null ? r.getCreatedAt().substring(0, 10) : "—");

        if (r.getProfileImageUrl() != null) {
            Glide.with(this).load(r.getProfileImageUrl()).circleCrop()
                    .placeholder(R.drawable.ic_person).into(ivProfile);
        }

        // Documents
        loadDoc(r.getNicFrontImageUrl(), ivNicFront);
        loadDoc(r.getNicBackImageUrl(), ivNicBack);
        loadDoc(r.getLicenseFrontImageUrl(), ivLicFront);
        loadDoc(r.getLicenseBackImageUrl(), ivLicBack);
    }

    private void bindFromPrefs() {
        etFirstName.setText(prefs.getFirstName());
        etLastName.setText(prefs.getLastName());
        etPhone.setText(prefs.getPhone());
        etPhone.setEnabled(false);
        if (prefs.getProfileImage() != null) {
            Glide.with(this).load(prefs.getProfileImage()).circleCrop()
                    .placeholder(R.drawable.ic_person).into(ivProfile);
        }
    }

    private void loadDoc(String url, android.widget.ImageView iv) {
        if (url != null && !url.isEmpty()) {
            Glide.with(this).load(url).centerCrop()
                    .placeholder(R.drawable.ic_document).into(iv);
        }
    }

    private void pickProfilePhoto() {
        MainActivity activity = (MainActivity) requireActivity();
        activity.requestMediaPermissionIfNeeded(() -> {
            ImagePicker.with(this).cropSquare().compress(512).start(Constants.RC_PROFILE_PHOTO);
        });
    }

    @Override
    public void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res == getActivity().RESULT_OK && data != null && req == Constants.RC_PROFILE_PHOTO) {
            Uri uri = data.getData();
            if (uri == null) return;
            Glide.with(this).load(uri).circleCrop().into(ivProfile);
            uploadProfileImage(uri);
        }
    }

    private void uploadProfileImage(Uri uri) {
        File file = new File(uri.getPath());
        MultipartBody.Part part = MultipartBody.Part.createFormData(
                "file", file.getName(),
                RequestBody.create(file, MediaType.parse("image/*")));
        apiService.uploadProfileImage(part).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, String>>> call,
                                   Response<ApiResponse<Map<String, String>>> resp) {
                if (resp.isSuccessful() && resp.body() != null) {
                    newProfileImageUrl = resp.body().getData().get("imageUrl");
                    prefs.setProfileImage(newProfileImageUrl);
                    Toast.makeText(requireContext(), "Photo updated", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, String>>> c, Throwable t) {
                Toast.makeText(requireContext(), "Upload failed", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveProfile() {
        String first = etFirstName.getText().toString().trim();
        String last = etLastName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();

        if (first.isEmpty()) {
            etFirstName.setError("Required");
            return;
        }
        if (last.isEmpty()) {
            etLastName.setError("Required");
            return;
        }

        UpdateProfileRequest req = new UpdateProfileRequest(first, last, email, newProfileImageUrl);
        apiService.updateProfile(prefs.getUserId(), req).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<RiderResponse>> call,
                                   Response<ApiResponse<RiderResponse>> resp) {
                if (!isAdded()) return;
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    prefs.updateProfile(first, last, newProfileImageUrl);
                    Toast.makeText(requireContext(), "Profile updated!", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<RiderResponse>> c, Throwable t) {
                Toast.makeText(requireContext(), "Update failed", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void callAdmin() {
        String phone = prefs.getAdminPhone();
        if (phone == null || phone.isEmpty()) {
            Toast.makeText(requireContext(), "Admin phone not available", Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone)));
    }

    private void logout() {
        if (getActivity() instanceof com.sparkflow.quickmart.rider.ui.main.MainActivity) {
            ((com.sparkflow.quickmart.rider.ui.main.MainActivity) getActivity())
                    .setOnlineStatus(false);
        }
        prefs.logout();
        ApiClient.reset();
        Intent i = new Intent(requireContext(), LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }
}
