package com.sparkflow.quickmart.rider.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;

import com.sparkflow.quickmart.rider.util.NetworkUtils;

public class NetworkChangeReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // Handled locally in MainActivity for foreground;
        // Background apps just log the state
        boolean connected = NetworkUtils.isConnected(context);
        android.util.Log.d("NetworkReceiver", "Network: " + (connected ? "connected" : "disconnected"));
    }
}
