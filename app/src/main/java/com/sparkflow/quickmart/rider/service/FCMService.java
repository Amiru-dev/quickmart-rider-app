package com.sparkflow.quickmart.rider.service;

import android.app.PendingIntent;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.sparkflow.quickmart.rider.QuickMartRiderApp;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.ui.main.MainActivity;
import com.sparkflow.quickmart.rider.util.Constants;

import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FCMService extends FirebaseMessagingService {

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        PreferenceManager prefs = PreferenceManager.getInstance(this);
        prefs.setDeviceToken(token);

        if (prefs.isLoggedIn()) {
            Map<String, String> body = new java.util.HashMap<>();
            body.put("deviceToken", token);
            ApiClient.getApiService()
                    .updateDeviceToken(prefs.getUserId(), body)
                    .enqueue(new Callback<>() {
                        @Override
                        public void onResponse(Call<ApiResponse<Void>> c, Response<ApiResponse<Void>> r) {
                        }

                        @Override
                        public void onFailure(Call<ApiResponse<Void>> c, Throwable t) {
                        }
                    });
        }
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        super.onMessageReceived(message);

        String title = message.getNotification() != null ? message.getNotification().getTitle() : "QuickMart Rider";
        String body = message.getNotification() != null ? message.getNotification().getBody() : "";
        Map<String, String> data = message.getData();

        String type = data.getOrDefault("type", "");
        String orderId = data.getOrDefault("orderId", "");

        Intent intent = new Intent(this, MainActivity.class);
        if (!orderId.isEmpty()) intent.putExtra(Constants.EXTRA_ORDER_ID, Long.parseLong(orderId));
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pi = PendingIntent.getActivity(this, (int) System.currentTimeMillis(),
                intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_ONE_SHOT);

        String channel = "DELIVERY_ASSIGNMENT".equals(type) ?
                QuickMartRiderApp.CHANNEL_DELIVERY : QuickMartRiderApp.CHANNEL_ORDERS;

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channel)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pi)
                .setDefaults(NotificationCompat.DEFAULT_ALL);

        try {
            NotificationManagerCompat.from(this)
                    .notify((int) System.currentTimeMillis(), builder.build());
        } catch (SecurityException ignored) {
        }
    }
}
