package com.sparkflow.quickmart.rider.data.model;

import com.google.gson.annotations.SerializedName;

public class OrderItemResponse {
    @SerializedName("id")              private long id;
    @SerializedName("productId")       private long productId;
    @SerializedName("productName")     private String productName;
    @SerializedName("productPrice")    private double productPrice;
    @SerializedName("productImageUrl") private String productImageUrl;
    @SerializedName("quantity")        private int quantity;
    @SerializedName("subtotal")        private double subtotal;

    public long   getId()              { return id; }
    public long   getProductId()       { return productId; }
    public String getProductName()     { return productName; }
    public double getProductPrice()    { return productPrice; }
    public String getProductImageUrl() { return productImageUrl; }
    public int    getQuantity()        { return quantity; }
    public double getSubtotal()        { return subtotal; }
}
