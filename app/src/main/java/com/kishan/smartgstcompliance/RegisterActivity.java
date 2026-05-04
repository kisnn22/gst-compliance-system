package com.kishan.smartgstcompliance;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class RegisterActivity extends AppCompatActivity {

    EditText etName, etEmail, etPassword, etConfirmPassword;
    RadioButton radioCustomer, radioShopkeeper;
    Button btnRegister, btnBack;
    TextView txtLogin;

    FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // 🔗 Bind views
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

        radioCustomer = findViewById(R.id.radioCustomer);
        radioShopkeeper = findViewById(R.id.radioShopkeeper);

        btnRegister = findViewById(R.id.btnRegister);
        btnBack = findViewById(R.id.btnBack);
        txtLogin = findViewById(R.id.txtLogin);

        auth = FirebaseAuth.getInstance();

        // ✅ Back
        btnBack.setOnClickListener(v -> finish());

        // ✅ Register
        btnRegister.setOnClickListener(v -> registerUser());

        // ✅ FIX: Login text navigation
        txtLogin.setOnClickListener(v -> {
            startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
            finish();
        });
    }

    private void registerUser() {

        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String pass = etPassword.getText().toString().trim();
        String confirmPass = etConfirmPassword.getText().toString().trim();

        if (name.isEmpty() || email.isEmpty() || pass.isEmpty() || confirmPass.isEmpty()) {
            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!pass.equals(confirmPass)) {
            etConfirmPassword.setError("Passwords do not match");
            return;
        }

        // 🔐 Role
        String role = radioShopkeeper.isChecked() ? "SHOPKEEPER" : "CUSTOMER";

        // Security Validation
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Enter valid email", Toast.LENGTH_SHORT).show();
            return;
        }
        if (pass.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        auth.createUserWithEmailAndPassword(email, pass)
                .addOnSuccessListener(authResult -> {
                    String uid = auth.getUid();

                    java.util.HashMap<String, Object> userMap = new java.util.HashMap<>();
                    userMap.put("name", name);
                    userMap.put("email", email);
                    userMap.put("role", role);

                    com.google.firebase.database.FirebaseDatabase.getInstance()
                            .getReference("Users")
                            .child(uid)
                            .setValue(userMap);

                    // 💾 Save role and name
                    SharedPreferences sp = getSharedPreferences("USER", MODE_PRIVATE);
                    sp.edit()
                            .putString("role", role)
                            .putString("name", name)
                            .apply();

                    Toast.makeText(this, "Registration Successful", Toast.LENGTH_SHORT).show();

                    startActivity(new Intent(this, LoginActivity.class));
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
    }
}