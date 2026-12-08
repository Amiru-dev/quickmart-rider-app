package com.sparkflow.quickmart.rider.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;

public class SmsReceiver extends BroadcastReceiver {

    public static final String OTP_RECEIVED_ACTION = "com.sparkflow.quickmart.rider.OTP_RECEIVED";
    public static final String EXTRA_OTP = "otp";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!"android.provider.Telephony.SMS_RECEIVED".equals(intent.getAction())) return;

        Bundle extras = intent.getExtras();
        if (extras == null) return;

        Object[] pdus = (Object[]) extras.get("pdus");
        if (pdus == null) return;

        for (Object pdu : pdus) {
            SmsMessage sms = SmsMessage.createFromPdu((byte[]) pdu);
            String body = sms.getMessageBody();
            if (body != null && (body.contains("QuickMart") || body.contains("OTP"))) {
                java.util.regex.Matcher m = java.util.regex.Pattern
                        .compile("\\d{6}").matcher(body);
                if (m.find()) {
                    Intent broadcast = new Intent(OTP_RECEIVED_ACTION);
                    broadcast.putExtra(EXTRA_OTP, m.group());
                    context.sendBroadcast(broadcast);
                    abortBroadcast();
                    break;
                }
            }
        }
    }
}
