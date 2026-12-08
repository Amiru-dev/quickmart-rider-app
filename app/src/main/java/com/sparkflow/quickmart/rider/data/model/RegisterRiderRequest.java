package com.sparkflow.quickmart.rider.data.model;

import com.google.gson.annotations.SerializedName;

public class RegisterRiderRequest {
    @SerializedName("firstName")
    private String firstName;
    @SerializedName("lastName")
    private String lastName;
    @SerializedName("phone")
    private String phone;
    @SerializedName("nicNumber")
    private String nicNumber;
    @SerializedName("firebaseUid")
    private String firebaseUid;
    @SerializedName("deviceToken")
    private String deviceToken;
    @SerializedName("profileImageUrl")
    private String profileImageUrl;
    @SerializedName("nicFrontImageUrl")
    private String nicFrontImageUrl;
    @SerializedName("nicBackImageUrl")
    private String nicBackImageUrl;
    @SerializedName("licenseFrontImageUrl")
    private String licenseFrontImageUrl;
    @SerializedName("licenseBackImageUrl")
    private String licenseBackImageUrl;

    public RegisterRiderRequest(String firstName, String lastName, String phone,
                                String nicNumber, String firebaseUid, String deviceToken,
                                String profileImageUrl,
                                String nicFrontImageUrl, String nicBackImageUrl,
                                String licenseFrontImageUrl, String licenseBackImageUrl) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
        this.nicNumber = nicNumber;
        this.firebaseUid = firebaseUid;
        this.deviceToken = deviceToken;
        this.profileImageUrl = profileImageUrl;
        this.nicFrontImageUrl = nicFrontImageUrl;
        this.nicBackImageUrl = nicBackImageUrl;
        this.licenseFrontImageUrl = licenseFrontImageUrl;
        this.licenseBackImageUrl = licenseBackImageUrl;
    }
}