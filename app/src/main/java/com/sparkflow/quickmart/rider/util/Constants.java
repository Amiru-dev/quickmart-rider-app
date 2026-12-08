package com.sparkflow.quickmart.rider.util;

import com.sparkflow.quickmart.rider.BuildConfig;

public class Constants {
    // API Base URL - configured via local.properties (defaults to 10.0.2.2 for emulator)
    public static final String BASE_URL = BuildConfig.BASE_URL;

    // Shop location (Colombo 07, Sri Lanka)
    public static final double SHOP_LAT = 6.9271;
    public static final double SHOP_LNG = 79.8612;
    public static final String SHOP_ADDRESS = "No 123, Main Street, Colombo 07, Sri Lanka";

    // Currency
    public static final String CURRENCY = "LKR";

    // Google Maps API Key (configured via local.properties)
    public static final String MAPS_API_KEY = BuildConfig.MAPS_API_KEY;

    // SharedPreferences Keys
    public static final String PREF_NAME = "quickmart_rider_prefs";
    public static final String KEY_IS_LOGGED_IN = "is_logged_in";
    public static final String KEY_USER_ID = "user_id";
    public static final String KEY_AUTH_TOKEN = "auth_token";
    public static final String KEY_PHONE = "phone";
    public static final String KEY_FIRST_NAME = "first_name";
    public static final String KEY_LAST_NAME = "last_name";
    public static final String KEY_ROLE = "role";
    public static final String KEY_STATUS = "status";
    public static final String KEY_PROFILE_IMAGE = "profile_image_url";
    public static final String KEY_DEVICE_TOKEN = "device_token";
    public static final String KEY_IS_FIRST_LAUNCH = "is_first_launch";
    public static final String KEY_ADMIN_PHONE = "admin_phone";
    public static final String KEY_IS_ONLINE = "is_online";

    // Intent Extras
    public static final String EXTRA_ORDER_ID = "order_id";
    public static final String EXTRA_ORDER_NUMBER = "order_number";
    public static final String EXTRA_USER_ID = "user_id";
    public static final String EXTRA_PHONE = "phone";
    public static final String EXTRA_FIREBASE_UID = "firebase_uid";
    public static final String EXTRA_AMOUNT = "amount";
    public static final String EXTRA_FROM_REGISTER = "from_register";

    // Order Statuses
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_CONFIRMED = "CONFIRMED";
    public static final String STATUS_PACKED = "PACKED";
    public static final String STATUS_ASSIGNED = "ASSIGNED";
    public static final String STATUS_PICKED_UP = "PICKED_UP";
    public static final String STATUS_OUT_FOR_DELIVERY = "OUT_FOR_DELIVERY";
    public static final String STATUS_DELIVERED = "DELIVERED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    // User Status
    public static final String USER_STATUS_ACTIVE = "ACTIVE";
    public static final String USER_STATUS_PENDING = "PENDING";
    public static final String USER_STATUS_REJECTED = "REJECTED";
    public static final String USER_STATUS_BLOCKED = "BLOCKED";

    // Request Codes
    public static final int RC_CAMERA = 100;
    public static final int RC_GALLERY = 101;
    public static final int RC_LOCATION = 102;
    public static final int RC_PHONE = 103;
    public static final int RC_NIC_FRONT = 201;
    public static final int RC_NIC_BACK = 202;
    public static final int RC_LICENSE_FRONT = 203;
    public static final int RC_LICENSE_BACK = 204;
    public static final int RC_PROFILE_PHOTO = 205;

    // Tilt Verification
    public static final float TILT_THRESHOLD_LEFT = -15f;
    public static final float TILT_THRESHOLD_RIGHT = 15f;

    // Firebase Realtime DB paths
    public static final String DB_RIDER_STATUS = "riderStatus";
    public static final String DB_DELIVERIES = "deliveries";
    public static final String DB_ORDER_UPDATES = "orderUpdates";

    // Location update intervals
    public static final long LOCATION_UPDATE_INTERVAL = 5000L;  // 5 seconds
    public static final long LOCATION_MIN_INTERVAL = 3000L;  // 3 seconds
    public static final float LOCATION_MIN_DISTANCE = 10f;    // 10 meters

    // Notification IDs
    public static final int NOTIF_ID_FOREGROUND_SERVICE = 1001;
    public static final int NOTIF_ID_NEW_DELIVERY = 1002;
    public static final int NOTIF_ID_ORDER_UPDATE = 1003;
}
