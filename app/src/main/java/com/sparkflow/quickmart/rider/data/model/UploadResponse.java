package com.sparkflow.quickmart.rider.data.model;

import com.google.gson.annotations.SerializedName;

public class UploadResponse {
    @SerializedName("imageUrl")  private String imageUrl;
    @SerializedName("nicFrontUrl")    private String nicFrontUrl;
    @SerializedName("nicBackUrl")     private String nicBackUrl;
    @SerializedName("licenseFrontUrl") private String licenseFrontUrl;
    @SerializedName("licenseBackUrl")  private String licenseBackUrl;

    public String getImageUrl()        { return imageUrl; }
    public String getNicFrontUrl()     { return nicFrontUrl; }
    public String getNicBackUrl()      { return nicBackUrl; }
    public String getLicenseFrontUrl() { return licenseFrontUrl; }
    public String getLicenseBackUrl()  { return licenseBackUrl; }
}
