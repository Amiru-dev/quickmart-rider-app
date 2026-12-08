package com.sparkflow.quickmart.rider.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        PreferenceManager prefs = PreferenceManager.getInstance(context);
        // Reset online status on reboot
        if (prefs.isLoggedIn()) prefs.setOnlineStatus(false);
    }
}
