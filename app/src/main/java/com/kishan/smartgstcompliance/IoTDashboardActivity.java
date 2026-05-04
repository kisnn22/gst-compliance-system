package com.kishan.smartgstcompliance;

import android.os.Bundle;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;
import android.view.View;

public class IoTDashboardActivity extends AppCompatActivity {

    private WebView webViewIoT;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_iot_dashboard);

        webViewIoT = findViewById(R.id.webViewIoT);

        // Configure WebView settings
        WebSettings webSettings = webViewIoT.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setLoadWithOverviewMode(true);
        webSettings.setUseWideViewPort(true);

        webViewIoT.setWebViewClient(new WebViewClient());

        // 🔙 Back
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Load the Render.com Python backend dashboard
        webViewIoT.loadUrl("https://gst-server-sn8q.onrender.com/dashboard");
    }

    @Override
    public void onBackPressed() {
        if (webViewIoT.canGoBack()) {
            webViewIoT.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
