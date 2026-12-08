package com.sparkflow.quickmart.rider.ui.splash;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.ScaleAnimation;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.ui.auth.LoginActivity;
import com.sparkflow.quickmart.rider.ui.main.MainActivity;
import com.sparkflow.quickmart.rider.ui.onboarding.OnboardingActivity;
import com.sparkflow.quickmart.rider.util.Constants;
import com.sparkflow.quickmart.rider.util.NetworkUtils;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DURATION = 2500L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        setContentView(R.layout.activity_splash);

        ApiClient.init(this);

        ImageView logo   = findViewById(R.id.iv_logo);
        TextView  tagline = findViewById(R.id.tv_tagline);

        // Animate logo scale + fade
        ScaleAnimation scale = new ScaleAnimation(
                0.5f, 1f, 0.5f, 1f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f);
        scale.setDuration(800);
        AlphaAnimation fadeIn = new AlphaAnimation(0f, 1f);
        fadeIn.setDuration(800);
        AnimationSet set = new AnimationSet(true);
        set.addAnimation(scale);
        set.addAnimation(fadeIn);
        logo.startAnimation(set);

        // Tagline delayed fade
        AlphaAnimation tagAnim = new AlphaAnimation(0f, 1f);
        tagAnim.setDuration(600);
        tagAnim.setStartOffset(600);
        tagAnim.setFillAfter(true);
        tagline.startAnimation(tagAnim);

        new Handler(Looper.getMainLooper()).postDelayed(this::navigate, SPLASH_DURATION);
    }

    private void navigate() {
        PreferenceManager prefs = PreferenceManager.getInstance(this);

        if (!NetworkUtils.isConnected(this)) {
            startActivity(new Intent(this,
                    com.sparkflow.quickmart.rider.ui.nointernet.NoInternetActivity.class));
            finish();
            return;
        }

        if (prefs.isFirstLaunch()) {
            startActivity(new Intent(this, OnboardingActivity.class));
        } else if (prefs.isLoggedIn()) {
            String status = prefs.getStatus();
            if (Constants.USER_STATUS_PENDING.equals(status)) {
                startActivity(new Intent(this,
                        com.sparkflow.quickmart.rider.ui.auth.PendingApprovalActivity.class));
            } else {
                startActivity(new Intent(this, MainActivity.class));
            }
        } else {
            startActivity(new Intent(this, LoginActivity.class));
        }
        finish();
    }
}
