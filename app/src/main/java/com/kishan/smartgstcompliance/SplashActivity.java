package com.kishan.smartgstcompliance;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.animation.AlphaAnimation;
import android.view.animation.ScaleAnimation;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        ImageView logo = findViewById(R.id.imgLogo);
        TextView appName = findViewById(R.id.tvAppName);
        TextView tagline = findViewById(R.id.tvTagline);

        /* ================= LOGO PULSE (Netflix feel) ================= */
        ScaleAnimation pulse = new ScaleAnimation(
                1f, 1.08f,
                1f, 1.08f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f
        );
        pulse.setDuration(700);
        pulse.setRepeatCount(1);
        pulse.setRepeatMode(ScaleAnimation.REVERSE);
        logo.startAnimation(pulse);

        /* ================= TEXT FADE IN ================= */
        AlphaAnimation fadeIn = new AlphaAnimation(0f, 1f);
        fadeIn.setDuration(600);
        fadeIn.setStartOffset(400);
        appName.startAnimation(fadeIn);
        tagline.startAnimation(fadeIn);


        /* ================= NAVIGATION ================= */
        new Handler().postDelayed(() -> {

            SharedPreferences sp = getSharedPreferences("USER", MODE_PRIVATE);
            String role = sp.getString("role", "");

            Intent intent;
            switch (role) {
                case "SHOPKEEPER":
                    intent = new Intent(this, DashboardActivity.class);
                    break;
                case "CUSTOMER":
                    intent = new Intent(this, CustomerDashboardActivity.class);
                    break;
                case "INSPECTOR":
                    intent = new Intent(this, InspectorDashboardActivity.class);
                    break;
                default:
                    intent = new Intent(this, LoginActivity.class);
            }

            startActivity(intent);
            finish();

        }, 1400);
    }
}