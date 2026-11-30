package com.example.ecowattly;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class AboutActivity extends AppCompatActivity {

    // EcoWattly GitHub repository URL
    private static final String GITHUB_URL =
            "https://github.com/ImaninaSofea123/EcoWattly";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        // GitHub website link
        TextView tvWebsite = findViewById(R.id.tvWebsite);

        tvWebsite.setOnClickListener(v -> {
            try {
                Intent intent = new Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(GITHUB_URL)
                );

                startActivity(intent);

            } catch (Exception e) {
                Toast.makeText(
                        AboutActivity.this,
                        "Unable to open website",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        // Bottom navigation: Home
        findViewById(R.id.navHome).setOnClickListener(v -> {
            openPage(MainActivity.class);
        });

        // Bottom navigation: History
        findViewById(R.id.navHistory).setOnClickListener(v -> {
            openPage(HistoryActivity.class);
        });

        // Bottom navigation: About
        findViewById(R.id.navAbout).setOnClickListener(v -> {
            // Already on About page
        });
    }

    // Navigate to another activity
    private void openPage(Class<?> destination) {
        Intent intent = new Intent(
                AboutActivity.this,
                destination
        );

        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
        finish();
    }
}
