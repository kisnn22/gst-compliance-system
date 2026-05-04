package com.kishan.smartgstcompliance;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;
public class MainActivity extends AppCompatActivity {
    Button btnShopkeeper, btnInspector;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        btnShopkeeper = findViewById(R.id.btnShopkeeper);
        btnInspector = findViewById(R.id.btnInspector);
        btnShopkeeper.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(MainActivity.this, DashboardActivity.class);
                i.putExtra("ROLE", "SHOPKEEPER");
                startActivity(i);
            }
        });

        btnInspector.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(MainActivity.this, DashboardActivity.class);
                i.putExtra("ROLE", "INSPECTOR");
                startActivity(i);
            }
        });
    }
}
