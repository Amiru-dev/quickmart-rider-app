package com.sparkflow.quickmart.rider.sensor;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.sparkflow.quickmart.rider.R;

public class TiltVerificationActivity extends AppCompatActivity implements SensorEventListener {

    private int state = 0;

    private SensorManager sensorManager;
    private Sensor accelerometer;

    private TextView tvInstruction, tvStatus;
    private ImageView ivPhone;
    private ProgressBar progressBar;

    // Android accelerometer X axis:
    //   Tilt LEFT  (left edge down)  → X is POSITIVE
    //   Tilt RIGHT (right edge down) → X is NEGATIVE
    private static final float TILT_LEFT_THRESHOLD = 5f;
    private static final float TILT_RIGHT_THRESHOLD = -5f;
    private static final long HOLD_DURATION_MS = 800L;

    private long tiltStartTime = 0;
    private boolean tiltHeld = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tilt_verification);

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);

        tvInstruction = findViewById(R.id.tv_instruction);
        tvStatus = findViewById(R.id.tv_status);
        ivPhone = findViewById(R.id.iv_phone);
        progressBar = findViewById(R.id.progress_bar);
        progressBar.setMax(100);

        updateUI();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (accelerometer != null) {
            sensorManager.registerListener(this, accelerometer,
                    SensorManager.SENSOR_DELAY_UI);
        } else {
            // No sensor — skip verification
            Toast.makeText(this, "Accelerometer not available. Skipping verification.",
                    Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) return;
        float x = event.values[0]; // Left(-) / Right(+)

        switch (state) {
            case 0: // Waiting for left tilt (LEFT = positive X)
                if (x > TILT_LEFT_THRESHOLD) {
                    if (tiltStartTime == 0) tiltStartTime = System.currentTimeMillis();
                    long elapsed = System.currentTimeMillis() - tiltStartTime;
                    int progress = (int) Math.min(100, elapsed * 100 / HOLD_DURATION_MS);
                    progressBar.setProgress(progress);
                    if (elapsed >= HOLD_DURATION_MS) {
                        state = 1;
                        tiltStartTime = 0;
                        updateUI();
                    }
                } else {
                    tiltStartTime = 0;
                    progressBar.setProgress(0);
                }
                break;
            case 1: // Waiting to return to center then go right
                if (Math.abs(x) < 2f) {
                    state = 2;
                    updateUI();
                }
                break;
            case 2: // Waiting for right tilt (RIGHT = negative X)
                if (x < TILT_RIGHT_THRESHOLD) {
                    if (tiltStartTime == 0) tiltStartTime = System.currentTimeMillis();
                    long elapsed = System.currentTimeMillis() - tiltStartTime;
                    int progress = (int) Math.min(100, elapsed * 100 / HOLD_DURATION_MS);
                    progressBar.setProgress(progress);
                    if (elapsed >= HOLD_DURATION_MS) {
                        state = 3;
                        tiltStartTime = 0;
                        onVerificationComplete();
                    }
                } else {
                    tiltStartTime = 0;
                    progressBar.setProgress(0);
                }
                break;
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void updateUI() {
        switch (state) {
            case 0:
                tvInstruction.setText("Tilt phone LEFT");
                tvStatus.setText("Hold for 1 second...");
                ivPhone.setRotation(0f);
                ivPhone.animate().rotation(-30f).setDuration(500).start();
                break;
            case 1:
            case 2:
                tvInstruction.setText("Now tilt phone RIGHT");
                tvStatus.setText("Return to center first...");
                ivPhone.animate().rotation(0f).setDuration(300).start();
                break;
            case 3:
                tvInstruction.setText("✓ Verified!");
                tvStatus.setText("Human verification complete");
                ivPhone.animate().rotation(30f).setDuration(500).start();
                progressBar.setProgress(100);
                break;
        }
    }

    private void onVerificationComplete() {
        runOnUiThread(() -> {
            tvInstruction.setText("✓ Human Verification Passed!");
            tvStatus.setText("Proceeding with registration...");
            tvInstruction.setTextColor(ContextCompat.getColor(this, R.color.color_success));
            progressBar.setProgress(100);

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                setResult(RESULT_OK);
                finish();
            }, 1000L);
        });
    }
}