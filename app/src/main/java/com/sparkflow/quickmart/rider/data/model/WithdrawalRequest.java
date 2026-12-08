package com.sparkflow.quickmart.rider.data.model;

import com.google.gson.annotations.SerializedName;

public class WithdrawalRequest {
    @SerializedName("amount")           private double amount;
    @SerializedName("withdrawalMethod") private String withdrawalMethod;
    @SerializedName("bankName")         private String bankName;
    @SerializedName("accountNumber")    private String accountNumber;

    public WithdrawalRequest(double amount, String withdrawalMethod,
                              String bankName, String accountNumber) {
        this.amount = amount;
        this.withdrawalMethod = withdrawalMethod;
        this.bankName = bankName;
        this.accountNumber = accountNumber;
    }
}
