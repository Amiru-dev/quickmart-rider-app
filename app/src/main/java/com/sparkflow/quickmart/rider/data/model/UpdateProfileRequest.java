package com.sparkflow.quickmart.rider.data.model;

import com.google.gson.annotations.SerializedName;

public class UpdateProfileRequest {
    @SerializedName("firstName")      private String firstName;
    @SerializedName("lastName")       private String lastName;
    @SerializedName("email")          private String email;
    @SerializedName("profileImageUrl") private String profileImageUrl;
    @SerializedName("deviceToken")    private String deviceToken;

    public UpdateProfileRequest(String firstName, String lastName,
                                 String email, String profileImageUrl) {
        this.firstName = firstName;
        this.lastName  = lastName;
        this.email     = email;
        this.profileImageUrl = profileImageUrl;
    }
}
