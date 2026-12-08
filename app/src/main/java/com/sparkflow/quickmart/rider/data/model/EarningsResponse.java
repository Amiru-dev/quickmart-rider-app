package com.sparkflow.quickmart.rider.data.model;

import com.google.gson.annotations.SerializedName;

public class EarningsResponse {
    @SerializedName("totalEarnings")     private double totalEarnings;
    @SerializedName("availableBalance")  private double availableBalance;
    @SerializedName("pendingAmount")     private double pendingAmount;
    @SerializedName("withdrawnAmount")   private double withdrawnAmount;
    @SerializedName("todayEarnings")     private double todayEarnings;
    @SerializedName("weeklyEarnings")    private double weeklyEarnings;
    @SerializedName("monthlyEarnings")   private double monthlyEarnings;
    @SerializedName("totalDeliveries")   private long totalDeliveries;
    @SerializedName("todayDeliveries")   private long todayDeliveries;

    public double getTotalEarnings()    { return totalEarnings; }
    public double getAvailableBalance() { return availableBalance; }
    public double getPendingAmount()    { return pendingAmount; }
    public double getWithdrawnAmount()  { return withdrawnAmount; }
    public double getTodayEarnings()    { return todayEarnings; }
    public double getWeeklyEarnings()   { return weeklyEarnings; }
    public double getMonthlyEarnings()  { return monthlyEarnings; }
    public long   getTotalDeliveries()  { return totalDeliveries; }
    public long   getTodayDeliveries()  { return todayDeliveries; }
}
