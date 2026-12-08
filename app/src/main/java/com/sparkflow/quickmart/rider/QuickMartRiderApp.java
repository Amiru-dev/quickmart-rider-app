package com.sparkflow.quickmart.rider;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import com.google.firebase.FirebaseApp;

public class QuickMartRiderApp extends Application {

    public static final String CHANNEL_DELIVERY = "delivery_channel";
    public static final String CHANNEL_ORDERS = "orders_channel";
    public static final String CHANNEL_LOCATION = "location_channel";

    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseApp.initializeApp(this);
        createNotificationChannels();
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);

            NotificationChannel deliveryChannel = new NotificationChannel(
                    CHANNEL_DELIVERY,
                    "Delivery Notifications",
                    NotificationManager.IMPORTANCE_HIGH
            );
            deliveryChannel.setDescription("Notifications for new delivery assignments and updates");
            deliveryChannel.enableVibration(true);

            NotificationChannel ordersChannel = new NotificationChannel(
                    CHANNEL_ORDERS,
                    "Order Notifications",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            ordersChannel.setDescription("Order status updates");

            NotificationChannel locationChannel = new NotificationChannel(
                    CHANNEL_LOCATION,
                    "Location Tracking",
                    NotificationManager.IMPORTANCE_LOW
            );
            locationChannel.setDescription("Ongoing location tracking for active deliveries");

            manager.createNotificationChannel(deliveryChannel);
            manager.createNotificationChannel(ordersChannel);
            manager.createNotificationChannel(locationChannel);
        }
    }
}
