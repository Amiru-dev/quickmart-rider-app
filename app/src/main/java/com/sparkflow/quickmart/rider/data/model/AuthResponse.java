package com.sparkflow.quickmart.rider.data.model;

import com.google.gson.annotations.SerializedName;

public class AuthResponse {
    @SerializedName("userId")         private long userId;
    @SerializedName("token")          private String token;
    @SerializedName("phone")          private String phone;
    @SerializedName("firstName")      private String firstName;
    @SerializedName("lastName")       private String lastName;
    @SerializedName("role")           private String role;
    @SerializedName("status")         private String status;
    @SerializedName("profileImageUrl") private String profileImageUrl;

    public long   getUserId()         { return userId; }
    public String getToken()          { return token; }
    public String getPhone()          { return phone; }
    public String getFirstName()      { return firstName; }
    public String getLastName()       { return lastName; }
    public String getRole()           { return role; }
    public String getStatus()         { return status; }
    public String getProfileImageUrl(){ return profileImageUrl; }
    public String getFullName()       { return firstName + " " + lastName; }
}
