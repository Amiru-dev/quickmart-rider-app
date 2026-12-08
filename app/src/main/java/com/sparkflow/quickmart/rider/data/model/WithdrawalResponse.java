package com.sparkflow.quickmart.rider.data.model;

import com.google.gson.annotations.SerializedName;

public class WithdrawalResponse {
    @SerializedName("id")               private long id;
    @SerializedName("amount")           private double amount;
    @SerializedName("withdrawalMethod") private String withdrawalMethod;
    @SerializedName("bankName")         private String bankName;
    @SerializedName("accountNumber")    private String accountNumber;
    @SerializedName("referenceNumber")  private String referenceNumber;
    @SerializedName("status")           private String status;
    @SerializedName("createdAt")        private String createdAt;
    @SerializedName("processedAt")      private String processedAt;

    public long   getId()               { return id; }
    public double getAmount()           { return amount; }
    public String getWithdrawalMethod() { return withdrawalMethod; }
    public String getBankName()         { return bankName; }
    public String getAccountNumber()    { return accountNumber; }
    public String getReferenceNumber()  { return referenceNumber; }
    public String getStatus()           { return status; }
    public String getCreatedAt()        { return createdAt; }
    public String getProcessedAt()      { return processedAt; }
}
