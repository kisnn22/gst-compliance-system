package com.kishan.smartgstcompliance;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class CustomerDashboardActivity extends AppCompatActivity {

    Button btnMyBills, btnLogout, btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_dashboard);

        btnMyBills = findViewById(R.id.btnMyBills);
        btnLogout  = findViewById(R.id.btnLogout);
        btnBack    = findViewById(R.id.btnBack);

        // 📄 View My Bills
        btnMyBills.setOnClickListener(v -> {
            SharedPreferences sp = getSharedPreferences("USER", MODE_PRIVATE);
            String name = sp.getString("name", "");

            Intent intent = new Intent(CustomerDashboardActivity.this, BillsListActivity.class);
            intent.putExtra("CUSTOMER_NAME", name);
            startActivity(intent);
        });

        // 🔙 Back
        btnBack.setOnClickListener(v -> finish());

        // 🔐 Logout
        btnLogout.setOnClickListener(v -> {
            SharedPreferences sp =
                    getSharedPreferences("USER", MODE_PRIVATE);
            sp.edit().clear().apply();

            Intent i = new Intent(
                    CustomerDashboardActivity.this,
                    LoginActivity.class
            );
            i.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );
            startActivity(i);
        });
    }
}