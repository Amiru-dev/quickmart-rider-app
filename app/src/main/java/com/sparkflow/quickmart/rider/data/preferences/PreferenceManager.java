package com.sparkflow.quickmart.rider.data.preferences;

import android.content.Context;
import android.content.SharedPreferences;

import com.sparkflow.quickmart.rider.util.Constants;

public class PreferenceManager {

    private static PreferenceManager instance;
    private final SharedPreferences prefs;

    private PreferenceManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized PreferenceManager getInstance(Context context) {
        if (instance == null) instance = new PreferenceManager(context);
        return instance;
    }

    // ── Auth ──────────────────────────────────────────────────────────────────
    public void saveLoginData(long userId, String token, String phone,
                              String firstName, String lastName,
                              String role, String status, String profileImageUrl) {
        prefs.edit()
                .putBoolean(Constants.KEY_IS_LOGGED_IN, true)
                .putLong(Constants.KEY_USER_ID, userId)
                .putString(Constants.KEY_AUTH_TOKEN, token)
                .putString(Constants.KEY_PHONE, phone)
                .putString(Constants.KEY_FIRST_NAME, firstName)
                .putString(Constants.KEY_LAST_NAME, lastName)
                .putString(Constants.KEY_ROLE, role)
                .putString(Constants.KEY_STATUS, status)
                .putString(Constants.KEY_PROFILE_IMAGE, profileImageUrl)
                .apply();
    }

    public void clearAll() {
        prefs.edit().clear().apply();
    }

    public void logout() {
        boolean isFirst = isFirstLaunch();
        prefs.edit().clear().apply();
        setFirstLaunch(isFirst);
    }

    // ── Getters ───────────────────────────────────────────────────────────────
    public boolean isLoggedIn() {
        return prefs.getBoolean(Constants.KEY_IS_LOGGED_IN, false);
    }

    public long getUserId() {
        return prefs.getLong(Constants.KEY_USER_ID, -1);
    }

    public String getAuthToken() {
        return prefs.getString(Constants.KEY_AUTH_TOKEN, null);
    }

    public String getPhone() {
        return prefs.getString(Constants.KEY_PHONE, null);
    }

    public String getFirstName() {
        return prefs.getString(Constants.KEY_FIRST_NAME, null);
    }

    public String getLastName() {
        return prefs.getString(Constants.KEY_LAST_NAME, null);
    }

    public String getRole() {
        return prefs.getString(Constants.KEY_ROLE, null);
    }

    public String getStatus() {
        return prefs.getString(Constants.KEY_STATUS, null);
    }

    public String getProfileImage() {
        return prefs.getString(Constants.KEY_PROFILE_IMAGE, null);
    }

    public String getDeviceToken() {
        return prefs.getString(Constants.KEY_DEVICE_TOKEN, null);
    }

    public boolean isFirstLaunch() {
        return prefs.getBoolean(Constants.KEY_IS_FIRST_LAUNCH, true);
    }

    public String getAdminPhone() {
        return prefs.getString(Constants.KEY_ADMIN_PHONE, null);
    }

    public boolean isOnline() {
        return prefs.getBoolean(Constants.KEY_IS_ONLINE, false);
    }

    public String getFullName() {
        String first = getFirstName();
        String last = getLastName();
        if (first == null) return "";
        return last != null ? first + " " + last : first;
    }

    // ── Setters ───────────────────────────────────────────────────────────────
    public void setDeviceToken(String token) {
        prefs.edit().putString(Constants.KEY_DEVICE_TOKEN, token).apply();
    }

    public void setFirstLaunch(boolean first) {
        prefs.edit().putBoolean(Constants.KEY_IS_FIRST_LAUNCH, first).apply();
    }

    public void setAdminPhone(String phone) {
        prefs.edit().putString(Constants.KEY_ADMIN_PHONE, phone).apply();
    }

    public void setProfileImage(String url) {
        prefs.edit().putString(Constants.KEY_PROFILE_IMAGE, url).apply();
    }

    public void setStatus(String status) {
        prefs.edit().putString(Constants.KEY_STATUS, status).apply();
    }

    public void setOnlineStatus(boolean online) {
        prefs.edit().putBoolean(Constants.KEY_IS_ONLINE, online).apply();
    }

    public void updateProfile(String firstName, String lastName, String profileImageUrl) {
        prefs.edit()
                .putString(Constants.KEY_FIRST_NAME, firstName)
                .putString(Constants.KEY_LAST_NAME, lastName)
                .putString(Constants.KEY_PROFILE_IMAGE, profileImageUrl)
                .apply();
    }
}
