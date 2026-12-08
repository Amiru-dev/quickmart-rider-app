package com.sparkflow.quickmart.rider.data.model;

import com.google.gson.annotations.SerializedName;

public class RiderResponse {
    @SerializedName("id")                  private long id;
    @SerializedName("firstName")           private String firstName;
    @SerializedName("lastName")            private String lastName;
    @SerializedName("phone")               private String phone;
    @SerializedName("profileImageUrl")     private String profileImageUrl;
    @SerializedName("status")              private String status;
    @SerializedName("isOnline")            private boolean isOnline;
    @SerializedName("isBusy")             private boolean isBusy;
    @SerializedName("nicNumber")           private String nicNumber;
    @SerializedName("nicFrontImageUrl")    private String nicFrontImageUrl;
    @SerializedName("nicBackImageUrl")     private String nicBackImageUrl;
    @SerializedName("licenseFrontImageUrl") private String licenseFrontImageUrl;
    @SerializedName("licenseBackImageUrl")  private String licenseBackImageUrl;
    @SerializedName("averageRating")       private Double averageRating;
    @SerializedName("totalDeliveries")     private long totalDeliveries;
    @SerializedName("createdAt")           private String createdAt;

    public long   getId()                   { return id; }
    public String getFirstName()            { return firstName; }
    public String getLastName()             { return lastName; }
    public String getPhone()                { return phone; }
    public String getProfileImageUrl()      { return profileImageUrl; }
    public String getStatus()               { return status; }
    public boolean isOnline()               { return isOnline; }
    public boolean isBusy()                 { return isBusy; }
    public String getNicNumber()            { return nicNumber; }
    public String getNicFrontImageUrl()     { return nicFrontImageUrl; }
    public String getNicBackImageUrl()      { return nicBackImageUrl; }
    public String getLicenseFrontImageUrl() { return licenseFrontImageUrl; }
    public String getLicenseBackImageUrl()  { return licenseBackImageUrl; }
    public Double getAverageRating()        { return averageRating; }
    public long   getTotalDeliveries()      { return totalDeliveries; }
    public String getCreatedAt()            { return createdAt; }
    public String getFullName()             { return firstName + " " + lastName; }
}
