package com.kishan.smartgstcompliance;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;
public class RoleActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_role);
        findViewById(R.id.btnCustomer).setOnClickListener(v -> {
            startActivity(new Intent(this, CustomerDashboardActivity.class));
            finish();
        });
        findViewById(R.id.btnShopkeeper).setOnClickListener(v -> {
            startActivity(new Intent(this, DashboardActivity.class));
            finish();
        });
        findViewById(R.id.btnInspector).setOnClickListener(v -> {
            startActivity(new Intent(this, InspectorDashboardActivity.class));
            finish();
        });
    }
}