package com.sparkflow.quickmart.rider.ui.onboarding;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.ui.auth.LoginActivity;

public class OnboardingActivity extends AppCompatActivity {

    private ViewPager2 viewPager;
    private LinearLayout indicatorContainer;
    private Button btnNext;
    private TextView tvSkip;

    private final int[] IMAGES = {
            R.drawable.onboard_1,
            R.drawable.onboard_2,
            R.drawable.onboard_3,
            R.drawable.onboard_4
    };
    private final String[] TITLES = {
            "Welcome to QuickMart Rider",
            "Earn Great Income",
            "Navigate with Ease",
            "Deliver & Grow"
    };
    private final String[] DESCRIPTIONS = {
            "Join QuickMart's rider network and start delivering groceries to customers across your area.",
            "Earn delivery charges for every completed order. The more you deliver, the more you earn!",
            "Get real-time navigation to customer locations with Google Maps Directions & live tracking.",
            "Build your reputation with great ratings and track your earnings, deliveries & performance."
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        viewPager = findViewById(R.id.viewPager);
        indicatorContainer = findViewById(R.id.indicator_container);
        btnNext = findViewById(R.id.btn_next);
        tvSkip = findViewById(R.id.tv_skip);

        viewPager.setAdapter(new OnboardAdapter());
        setupIndicators(TITLES.length);
        updateIndicators(0);

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateIndicators(position);
                if (position == TITLES.length - 1) {
                    btnNext.setText("Accept & Continue");
                    tvSkip.setVisibility(View.GONE);
                } else {
                    btnNext.setText("Next");
                    tvSkip.setVisibility(View.VISIBLE);
                }
            }
        });

        btnNext.setOnClickListener(v -> {
            int current = viewPager.getCurrentItem();
            if (current < TITLES.length - 1) {
                viewPager.setCurrentItem(current + 1);
            } else {
                finishOnboarding();
            }
        });

        tvSkip.setOnClickListener(v -> finishOnboarding());
    }

    private void finishOnboarding() {
        PreferenceManager.getInstance(this).setFirstLaunch(false);
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    private void setupIndicators(int count) {
        ImageView[] indicators = new ImageView[count];
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(8, 0, 8, 0);
        for (int i = 0; i < count; i++) {
            indicators[i] = new ImageView(this);
            indicators[i].setImageDrawable(ContextCompat.getDrawable(this,
                    R.drawable.indicator_inactive));
            indicators[i].setLayoutParams(params);
            indicatorContainer.addView(indicators[i]);
        }
    }

    private void updateIndicators(int position) {
        int count = indicatorContainer.getChildCount();
        for (int i = 0; i < count; i++) {
            ImageView iv = (ImageView) indicatorContainer.getChildAt(i);
            iv.setImageDrawable(ContextCompat.getDrawable(this,
                    i == position ? R.drawable.indicator_active : R.drawable.indicator_inactive));
        }
    }

    // ── Adapter ───────────────────────────────────────────────────────────────
    private class OnboardAdapter extends RecyclerView.Adapter<OnboardAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_onboarding, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            h.image.setImageResource(IMAGES[pos]);
            h.title.setText(TITLES[pos]);
            h.desc.setText(DESCRIPTIONS[pos]);
        }

        @Override
        public int getItemCount() {
            return TITLES.length;
        }

        class VH extends RecyclerView.ViewHolder {
            ImageView image;
            TextView title, desc;

            VH(View v) {
                super(v);
                image = v.findViewById(R.id.iv_onboard);
                title = v.findViewById(R.id.tv_onboard_title);
                desc = v.findViewById(R.id.tv_onboard_desc);
            }
        }
    }
}
