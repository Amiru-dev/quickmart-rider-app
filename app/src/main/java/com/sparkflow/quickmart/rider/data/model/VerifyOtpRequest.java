package com.sparkflow.quickmart.rider.data.model;

import com.google.gson.annotations.SerializedName;

public class VerifyOtpRequest {
    @SerializedName("phone")       private String phone;
    @SerializedName("firebaseUid") private String firebaseUid;
    @SerializedName("deviceToken") private String deviceToken;

    public VerifyOtpRequest(String phone, String firebaseUid, String deviceToken) {
        this.phone = phone;
        this.firebaseUid = firebaseUid;
        this.deviceToken = deviceToken;
    }
}
