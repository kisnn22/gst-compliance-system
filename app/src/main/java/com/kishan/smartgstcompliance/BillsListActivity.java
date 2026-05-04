package com.kishan.smartgstcompliance;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class BillsListActivity extends AppCompatActivity {

    RecyclerView recycler;
    ArrayList<BillModel> list;
    BillsSummaryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bills_list);

        recycler = findViewById(R.id.recyclerBills);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        list = new ArrayList<>();
        adapter = new BillsSummaryAdapter(list);
        recycler.setAdapter(adapter);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        loadBills();
    }

    private void loadBills() {
        String filterName = getIntent().getStringExtra("CUSTOMER_NAME");

        FirebaseDatabase.getInstance()
                .getReference("Bills")
                .addValueEventListener(new ValueEventListener() {

                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        list.clear();

                        for (DataSnapshot billSnap : snapshot.getChildren()) {
                            BillModel bill = billSnap.getValue(BillModel.class);
                            if (bill != null) {
                                // 🔍 Filter logic
                                if (filterName != null && !filterName.isEmpty()) {
                                    if (filterName.equalsIgnoreCase(bill.customer)) {
                                        list.add(bill);
                                    }
                                } else {
                                    list.add(bill);
                                }
                            }
                        }
                        adapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        Toast.makeText(
                                BillsListActivity.this,
                                "Failed to load bills",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }
}