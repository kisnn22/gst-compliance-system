package com.kishan.smartgstcompliance;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class BusinessProfileActivity extends AppCompatActivity {

    EditText etBusinessName, etAddress, etGstin, etOwner, etPhone, etEmail;
    Button btnSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_business_profile);

        etBusinessName = findViewById(R.id.etBusinessName);
        etAddress = findViewById(R.id.etAddress);
        etGstin = findViewById(R.id.etGstin);
        etOwner = findViewById(R.id.etOwner);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        btnSave = findViewById(R.id.btnSaveBusiness);

        loadData();

        btnSave.setOnClickListener(v -> saveData());
    }

    private void saveData() {
        SharedPreferences sp = getSharedPreferences("BUSINESS", MODE_PRIVATE);
        SharedPreferences.Editor ed = sp.edit();

        ed.putString("name", etBusinessName.getText().toString());
        ed.putString("address", etAddress.getText().toString());
        ed.putString("gstin", etGstin.getText().toString());
        ed.putString("owner", etOwner.getText().toString());
        ed.putString("phone", etPhone.getText().toString());
        ed.putString("email", etEmail.getText().toString());

        ed.apply();

        Toast.makeText(this, "Business Profile Saved", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void loadData() {
        SharedPreferences sp = getSharedPreferences("BUSINESS", MODE_PRIVATE);

        etBusinessName.setText(sp.getString("name", ""));
        etAddress.setText(sp.getString("address", ""));
        etGstin.setText(sp.getString("gstin", ""));
        etOwner.setText(sp.getString("owner", ""));
        etPhone.setText(sp.getString("phone", ""));
        etEmail.setText(sp.getString("email", ""));
    }
}