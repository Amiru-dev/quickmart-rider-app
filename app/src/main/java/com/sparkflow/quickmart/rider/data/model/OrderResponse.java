package com.sparkflow.quickmart.rider.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class OrderResponse {
    @SerializedName("id")                  private long id;
    @SerializedName("orderNumber")         private String orderNumber;
    @SerializedName("customerId")          private long customerId;
    @SerializedName("customerName")        private String customerName;
    @SerializedName("customerPhone")       private String customerPhone;
    @SerializedName("riderId")             private Long riderId;
    @SerializedName("riderName")           private String riderName;
    @SerializedName("riderPhone")          private String riderPhone;
    @SerializedName("deliveryAddress")     private String deliveryAddress;
    @SerializedName("deliveryLatitude")    private double deliveryLatitude;
    @SerializedName("deliveryLongitude")   private double deliveryLongitude;
    @SerializedName("subtotal")            private double subtotal;
    @SerializedName("deliveryCharge")      private double deliveryCharge;
    @SerializedName("discountAmount")      private double discountAmount;
    @SerializedName("totalAmount")         private double totalAmount;
    @SerializedName("deliveryDistanceKm")  private double deliveryDistanceKm;
    @SerializedName("orderStatus")         private String orderStatus;
    @SerializedName("paymentMethod")       private String paymentMethod;
    @SerializedName("paymentStatus")       private String paymentStatus;
    @SerializedName("deliverySlot")        private String deliverySlot;
    @SerializedName("promoCode")           private String promoCode;
    @SerializedName("customerNotes")       private String customerNotes;
    @SerializedName("items")               private List<OrderItemResponse> items;
    @SerializedName("orderedAt")           private String orderedAt;
    @SerializedName("confirmedAt")         private String confirmedAt;
    @SerializedName("deliveredAt")         private String deliveredAt;

    // Getters
    public long   getId()                  { return id; }
    public String getOrderNumber()         { return orderNumber; }
    public long   getCustomerId()          { return customerId; }
    public String getCustomerName()        { return customerName; }
    public String getCustomerPhone()       { return customerPhone; }
    public Long   getRiderId()             { return riderId; }
    public String getRiderName()           { return riderName; }
    public String getRiderPhone()          { return riderPhone; }
    public String getDeliveryAddress()     { return deliveryAddress; }
    public double getDeliveryLatitude()    { return deliveryLatitude; }
    public double getDeliveryLongitude()   { return deliveryLongitude; }
    public double getSubtotal()            { return subtotal; }
    public double getDeliveryCharge()      { return deliveryCharge; }
    public double getDiscountAmount()      { return discountAmount; }
    public double getTotalAmount()         { return totalAmount; }
    public double getDeliveryDistanceKm()  { return deliveryDistanceKm; }
    public String getOrderStatus()         { return orderStatus; }
    public String getPaymentMethod()       { return paymentMethod; }
    public String getPaymentStatus()       { return paymentStatus; }
    public String getDeliverySlot()        { return deliverySlot; }
    public String getPromoCode()           { return promoCode; }
    public String getCustomerNotes()       { return customerNotes; }
    public List<OrderItemResponse> getItems() { return items; }
    public String getOrderedAt()           { return orderedAt; }
    public String getConfirmedAt()         { return confirmedAt; }
    public String getDeliveredAt()         { return deliveredAt; }

    public boolean isCod()                 { return "COD".equals(paymentMethod); }
    public boolean isDelivered()           { return "DELIVERED".equals(orderStatus); }
    public boolean isActive() {
        return "ASSIGNED".equals(orderStatus) ||
               "PICKED_UP".equals(orderStatus) ||
               "OUT_FOR_DELIVERY".equals(orderStatus);
    }
}
