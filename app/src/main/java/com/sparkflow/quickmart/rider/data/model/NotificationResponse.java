package com.sparkflow.quickmart.rider.data.model;

import com.google.gson.annotations.SerializedName;

public class NotificationResponse {
    @SerializedName("id")          private long id;
    @SerializedName("title")       private String title;
    @SerializedName("message")     private String message;
    @SerializedName("type")        private String type;
    @SerializedName("referenceId") private Long referenceId;
    @SerializedName("isRead")      private boolean isRead;
    @SerializedName("createdAt")   private String createdAt;

    public long   getId()          { return id; }
    public String getTitle()       { return title; }
    public String getMessage()     { return message; }
    public String getType()        { return type; }
    public Long   getReferenceId() { return referenceId; }
    public boolean isRead()        { return isRead; }
    public String getCreatedAt()   { return createdAt; }
}
