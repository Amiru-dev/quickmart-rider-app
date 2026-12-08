package com.sparkflow.quickmart.rider.data.api;

import com.sparkflow.quickmart.rider.data.model.*;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.*;

public interface ApiService {

    // ── Auth ─────────────────────────────────────────────────────────────────
    @POST("auth/register/rider")
    Call<ApiResponse<AuthResponse>> registerRider(@Body RegisterRiderRequest request);

    @POST("auth/verify-otp")
    Call<ApiResponse<AuthResponse>> verifyOtp(@Body VerifyOtpRequest request);

    @GET("auth/check-phone")
    Call<ApiResponse<Map<String, Boolean>>> checkPhone(@Query("phone") String phone);

    // ── User/Rider Profile ────────────────────────────────────────────────────
    @GET("users/{id}")
    Call<ApiResponse<RiderResponse>> getRider(@Path("id") long id);

    @PUT("users/{id}")
    Call<ApiResponse<RiderResponse>> updateProfile(@Path("id") long id,
                                                   @Body UpdateProfileRequest request);

    @PUT("users/{userId}/device-token")
    Call<ApiResponse<Void>> updateDeviceToken(@Path("userId") long userId,
                                              @Body Map<String, String> body);

    // ── Rider Status ──────────────────────────────────────────────────────────
    @PUT("riders/{id}/status")
    Call<ApiResponse<Void>> updateOnlineStatus(@Path("id") long id,
                                               @Body Map<String, Boolean> body);

    @PUT("riders/{id}/location")
    Call<ApiResponse<Void>> updateLocation(@Path("id") long id,
                                           @Body Map<String, Double> body);

    @GET("riders/{id}")
    Call<ApiResponse<RiderResponse>> getRiderById(@Path("id") long id);

    // ── Orders ────────────────────────────────────────────────────────────────
    @GET("orders/rider/{riderId}")
    Call<ApiResponse<List<OrderResponse>>> getRiderOrders(@Path("riderId") long riderId);

    @GET("orders/rider/{riderId}/active")
    Call<ApiResponse<List<OrderResponse>>> getActiveDeliveries(@Path("riderId") long riderId);

    @GET("orders/{id}")
    Call<ApiResponse<OrderResponse>> getOrder(@Path("id") long id);

    @PUT("orders/{id}/status")
    Call<ApiResponse<OrderResponse>> updateOrderStatus(@Path("id") long id,
                                                       @Body Map<String, String> body);

    // ── COD Payment ───────────────────────────────────────────────────────────
    @POST("payments/cod/confirm/{orderId}")
    Call<ApiResponse<Void>> confirmCodPayment(@Path("orderId") long orderId,
                                              @Query("riderId") long riderId);

    // ── Earnings ──────────────────────────────────────────────────────────────
    @GET("earnings/rider/{riderId}")
    Call<ApiResponse<EarningsResponse>> getEarnings(@Path("riderId") long riderId);

    @POST("earnings/rider/{riderId}/withdraw")
    Call<ApiResponse<WithdrawalResponse>> requestWithdrawal(@Path("riderId") long riderId,
                                                            @Body WithdrawalRequest request);

    @GET("earnings/rider/{riderId}/withdrawals")
    Call<ApiResponse<List<WithdrawalResponse>>> getWithdrawals(@Path("riderId") long riderId);

    // ── Notifications ─────────────────────────────────────────────────────────
    @GET("notifications/{userId}")
    Call<ApiResponse<List<NotificationResponse>>> getNotifications(@Path("userId") long userId);

    @GET("notifications/{userId}/unread-count")
    Call<ApiResponse<Map<String, Long>>> getUnreadCount(@Path("userId") long userId);

    @PUT("notifications/read/{notificationId}")
    Call<ApiResponse<Void>> markRead(@Path("notificationId") long notificationId);

    @PUT("notifications/{userId}/read-all")
    Call<ApiResponse<Void>> markAllRead(@Path("userId") long userId);

    // ── Settings ──────────────────────────────────────────────────────────────
    @GET("settings")
    Call<ApiResponse<Map<String, String>>> getSettings();

    // ── File Upload ───────────────────────────────────────────────────────────
    @Multipart
    @POST("upload/profile")
    Call<ApiResponse<Map<String, String>>> uploadProfileImage(
            @Part MultipartBody.Part file);

    @Multipart
    @POST("upload/rider/documents")
    Call<ApiResponse<Map<String, String>>> uploadRiderDocuments(
            @Part MultipartBody.Part nicFront,
            @Part MultipartBody.Part nicBack,
            @Part MultipartBody.Part licenseFront,
            @Part MultipartBody.Part licenseBack);

    // ── Google Directions API ─────────────────────────────────────────────────
    @GET("https://maps.googleapis.com/maps/api/directions/json")
    Call<DirectionsResponse> getDirections(
            @Query("origin") String origin,
            @Query("destination") String destination,
            @Query("key") String apiKey);
}
