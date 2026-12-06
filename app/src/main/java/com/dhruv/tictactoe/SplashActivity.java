package com.dhruv.tictactoe;

import android.content.Intent;
import android.os.Bundle;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Prefs.applyAutoRotate(this);
        setContentView(R.layout.activity_splash);

        TextView cross = findViewById(R.id.tvLogoCross);
        TextView zero = findViewById(R.id.tvLogoZero);
        TextView title = findViewById(R.id.tvTitle);
        Button start = findViewById(R.id.btnStart);

        Animation pop = AnimationUtils.loadAnimation(this, R.anim.pop_in);
        Animation fade = AnimationUtils.loadAnimation(this, R.anim.fade_in);

        cross.startAnimation(pop);
        zero.startAnimation(pop);
        title.startAnimation(fade);
        start.startAnimation(fade);

        start.setOnClickListener(v -> {
            startActivity(new Intent(SplashActivity.this, MenuActivity.class));
        });
    }
}
