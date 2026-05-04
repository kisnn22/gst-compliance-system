package com.kishan.smartgstcompliance;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;
import java.util.HashMap;

public class LoginActivity extends AppCompatActivity {

    EditText etEmail, etPassword;
    RadioButton rbCustomer, rbShopkeeper, rbInspector;
    Button btnLogin;
    TextView tvForgot, tvRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        
        rbCustomer = findViewById(R.id.rbCustomer);
        rbShopkeeper = findViewById(R.id.rbShopkeeper);
        rbInspector = findViewById(R.id.rbInspector);
        
        btnLogin = findViewById(R.id.btnLogin);
        tvForgot = findViewById(R.id.tvForgotPassword);
        tvRegister = findViewById(R.id.tvRegister);

        btnLogin.setOnClickListener(v -> loginUser());

        tvRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        tvForgot.setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));
    }

    private void loginUser() {
        String email = etEmail.getText().toString().trim();
        String pass  = etPassword.getText().toString().trim();

        if (email.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this, "Enter email & password", Toast.LENGTH_SHORT).show();
            return;
        }

        btnLogin.setEnabled(false);
        btnLogin.setText("Verifying...");

        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, pass)
                .addOnSuccessListener(authResult -> {
                    String uid = authResult.getUser().getUid();

                    // 🔒 Try to fetch role from Database
                    FirebaseDatabase.getInstance().getReference("Users")
                            .child(uid)
                            .get()
                            .addOnSuccessListener(snapshot -> {
                                String role;
                                String name = "";

                                if (snapshot.exists()) {
                                    // Case A: User profile already exists in DB (New/Secure way)
                                    role = snapshot.child("role").getValue(String.class);
                                    name = snapshot.child("name").getValue(String.class);
                                } else {
                                    // Case B: Profile Missing (Existing account workaround)
                                    // Use the selected radio button and SELF-HEAL the database
                                    if (rbShopkeeper.isChecked()) role = "SHOPKEEPER";
                                    else if (rbInspector.isChecked()) role = "INSPECTOR";
                                    else role = "CUSTOMER";

                                    HashMap<String, Object> map = new HashMap<>();
                                    map.put("email", email);
                                    map.put("role", role);
                                    map.put("name", email.split("@")[0]); // Temporary name from email

                                    FirebaseDatabase.getInstance().getReference("Users")
                                            .child(uid)
                                            .setValue(map);
                                    
                                    name = (String) map.get("name");
                                }

                                // Save to local preferences
                                getSharedPreferences("USER", MODE_PRIVATE).edit()
                                        .putString("role", role)
                                        .putString("name", name)
                                        .apply();

                                redirect(role);
                            });
                })
                .addOnFailureListener(e -> {
                    btnLogin.setEnabled(true);
                    btnLogin.setText("Login");
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void redirect(String role) {
        Intent intent;
        if ("SHOPKEEPER".equals(role)) {
            intent = new Intent(this, DashboardActivity.class);
        } else if ("INSPECTOR".equals(role)) {
            intent = new Intent(this, InspectorDashboardActivity.class);
        } else {
            intent = new Intent(this, CustomerDashboardActivity.class);
        }
        startActivity(intent);
        finish();
    }
}