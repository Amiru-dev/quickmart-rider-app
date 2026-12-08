package com.sparkflow.quickmart.rider.ui.nointernet;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.ui.auth.LoginActivity;
import com.sparkflow.quickmart.rider.ui.main.MainActivity;
import com.sparkflow.quickmart.rider.util.NetworkUtils;

public class NoInternetActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_no_internet);

        Button btnRetry = findViewById(R.id.btn_retry);
        btnRetry.setOnClickListener(v -> retry());
    }

    private void retry() {
        if (NetworkUtils.isConnected(this)) {
            PreferenceManager prefs = PreferenceManager.getInstance(this);
            Intent intent;
            if (prefs.isLoggedIn()) {
                intent = new Intent(this, MainActivity.class);
            } else {
                intent = new Intent(this, LoginActivity.class);
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        } else {
            Button btn = findViewById(R.id.btn_retry);
            btn.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100)
                    .withEndAction(() -> btn.animate().scaleX(1f).scaleY(1f).setDuration(100).start())
                    .start();
        }
    }
}
