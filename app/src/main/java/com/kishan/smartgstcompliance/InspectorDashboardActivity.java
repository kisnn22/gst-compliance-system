package com.kishan.smartgstcompliance;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.database.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class InspectorDashboardActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    BillsAdapter adapter;
    ArrayList<BillModel> billList = new ArrayList<>();

    Button btnLogout, btnBack;
    DatabaseReference billsRef;

    // 🔍 Bill number frequency map (for duplicate detection)
    Map<String, Integer> billNumberCount = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inspector_dashboard);

        recyclerView = findViewById(R.id.recyclerInspectorBills);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new BillsAdapter(billList , true);
        recyclerView.setAdapter(adapter);

        btnLogout = findViewById(R.id.btnLogout);
        btnBack = findViewById(R.id.btnBack);

        billsRef = FirebaseDatabase.getInstance().getReference("Bills");

        loadAndAuditBills();

        // 🔙 Back
        btnBack.setOnClickListener(v -> finish());

        // 🔐 Logout
        btnLogout.setOnClickListener(v -> {
            SharedPreferences sp = getSharedPreferences("USER", MODE_PRIVATE);
            sp.edit().clear().apply();

            Intent i = new Intent(this, LoginActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });
    }

    // ================= INSPECTOR AUDIT PIPELINE =================
    private void loadAndAuditBills() {

        billsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {

                billList.clear();
                billNumberCount.clear();

                // 🔹 PASS 1: Count bill numbers
                for (DataSnapshot s : snapshot.getChildren()) {
                    String billNo = s.child("billNumber").getValue(String.class);
                    if (billNo != null) {
                        billNumberCount.put(
                                billNo,
                                billNumberCount.getOrDefault(billNo, 0) + 1
                        );
                    }
                }

                // 🔹 PASS 2: Audit each bill
                for (DataSnapshot s : snapshot.getChildren()) {
                    BillModel bill = s.getValue(BillModel.class);
                    if (bill == null) continue;
                    bill.firebaseId = s.getKey(); // ADDED: Set ID so approve/reject can update DB
                    boolean gstMismatch = false;
                    boolean duplicateBill = false;
                    // ✅ GST mismatch check
                    if (bill.finalAmount > 0 && bill.gstRate > 0) {
                        double expectedGST =
                                (bill.finalAmount * bill.gstRate) / 100;
                        if (Math.abs(expectedGST - bill.gst) > 1) {
                            gstMismatch = true;
                        }
                    }
                    // ✅ Duplicate bill check
                    if (bill.billNumber != null &&
                            billNumberCount.containsKey(bill.billNumber) &&
                            billNumberCount.get(bill.billNumber) > 1) {
                        duplicateBill = true;
                    }
                    // 🚨 Final audit flags
                    bill.gstMismatch = gstMismatch;
                    bill.duplicateBill = duplicateBill;
                    bill.isSuspicious = gstMismatch || duplicateBill;
                    billList.add(bill);
                }
                adapter.notifyDataSetChanged();
            }
            @Override
            public void onCancelled(DatabaseError error) { }
        });
    }
}