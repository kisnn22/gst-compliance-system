package com.kishan.smartgstcompliance;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatActivity;
import android.graphics.Color; // 🔥 ADDED

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    TextView tvTotalSales, tvTotalGST, tvTotalBills, tvLastBill;
    TextView tvTodaySales, tvMonthSales;

    // 🔥 ADDED (LIVE GST UI)
    TextView textAlert, textGST;

    Button btnCreateBill, btnViewBills, btnReports, btnLogout, btnMobileScan, btnIoTUpdates;

    BarChart barChartDaily;
    LineChart lineChartMonthly;

    DatabaseReference billsRef;

    // 🔥 ADDED
    DatabaseReference gstRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        // ===== TEXT VIEWS =====
        tvTotalSales = findViewById(R.id.tvTotalSales);
        tvTotalGST   = findViewById(R.id.tvTotalGST);
        tvTotalBills = findViewById(R.id.tvTotalBills);
        tvLastBill   = findViewById(R.id.tvLastBill);
        tvTodaySales = findViewById(R.id.tvTodaySales);
        tvMonthSales = findViewById(R.id.tvMonthSales);

        // 🔥 ADDED (LIVE GST BIND)
        textAlert = findViewById(R.id.textAlert);
        textGST   = findViewById(R.id.textGST);

        // ===== BUTTONS =====
        btnCreateBill = findViewById(R.id.btnCreateBill);
        btnViewBills  = findViewById(R.id.btnViewBills);
        btnReports    = findViewById(R.id.btnReports);
        btnLogout     = findViewById(R.id.btnLogout);
        btnMobileScan = findViewById(R.id.btnMobileScan);
        btnIoTUpdates = findViewById(R.id.btnIoTUpdates);

        // ===== CHARTS =====
        barChartDaily    = findViewById(R.id.barChartDaily);
        lineChartMonthly = findViewById(R.id.lineChartMonthly);

        billsRef = FirebaseDatabase.getInstance().getReference("Bills");

        // 🔥 ADDED (GST NODE)
        gstRef = FirebaseDatabase.getInstance().getReference("GST_System");

        // ===== NAVIGATION =====
        btnCreateBill.setOnClickListener(v ->
                startActivity(new Intent(this, CreateBillActivity.class)));

        btnViewBills.setOnClickListener(v ->
                startActivity(new Intent(this, BillsListActivity.class)));

        btnMobileScan.setOnClickListener(v ->
                startActivity(new Intent(this, MobileScanActivity.class)));

        btnReports.setOnClickListener(v ->
                startActivity(new Intent(this, GSTReportActivity.class)));

        btnIoTUpdates.setOnClickListener(v ->
                startActivity(new Intent(this, IoTDashboardActivity.class)));

        btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        // 🔥🔥🔥 LIVE GST LISTENER (MAIN MAGIC)
        gstRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {

                if (snapshot.exists()) {

                    String alert = snapshot.child("alert").getValue(String.class);
                    String gst   = snapshot.child("gst_number").getValue(String.class);

                    if (alert != null) textAlert.setText(alert);
                    if (gst != null) textGST.setText("GST: " + gst);

                    // 🔥 ENHANCED COLOR LOGIC
                    if (alert != null) {
                        if (alert.contains("Missing") || alert.contains("Duplicate")) {
                            textAlert.setTextColor(Color.parseColor("#FFA500")); // Orange/Yellow
                        } else if (alert.contains("Blurry") || alert.contains("Error")) {
                            textAlert.setTextColor(Color.RED);
                        } else {
                            textAlert.setTextColor(Color.parseColor("#008000")); // Green for Valid
                        }
                    }
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                textAlert.setText("Error loading");
            }
        });
        // Calculate Dashboard Metrics
        billsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                double totalSales = 0;
                double totalGST = 0;
                int totalBillsCount = 0;
                double lastBillAmount = 0;
                
                double todaySales = 0;
                double monthSales = 0;
                
                String todayDate = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
                String currentMonth = new SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(new Date());

                // 🔥 Add HashMaps for charts
                java.util.LinkedHashMap<String, Float> dailySalesMap = new java.util.LinkedHashMap<>();
                int billIndex = 0;
                ArrayList<Entry> lineEntries = new ArrayList<>();

                for (DataSnapshot s : snapshot.getChildren()) {
                    BillModel bill = s.getValue(BillModel.class);
                    if (bill != null) {
                        totalBillsCount++;
                        totalSales += bill.finalAmount;
                        totalGST += bill.gst;
                        lastBillAmount = bill.finalAmount; // Last bill will be the last one in the loop (assuming chronological)
                        
                        if (bill.date != null) {
                            if (bill.date.equals(todayDate)) {
                                todaySales += bill.finalAmount;
                            }
                            if (bill.date.endsWith(currentMonth)) {
                                monthSales += bill.finalAmount;
                            }
                            // Chart specific aggregations
                            float existingAmt = dailySalesMap.getOrDefault(bill.date, 0f);
                            dailySalesMap.put(bill.date, existingAmt + (float) bill.finalAmount);
                        }
                        
                        // For LineChart: cumulative trend or just raw bill amounts over time
                        lineEntries.add(new Entry(billIndex++, (float) bill.finalAmount));
                    }
                }
                
                tvTotalSales.setText("Total Sales: ₹" + String.format("%.2f", totalSales));
                tvTotalGST.setText("Total GST: ₹" + String.format("%.2f", totalGST));
                tvTotalBills.setText("Total Bills: " + totalBillsCount);
                tvLastBill.setText("Last Bill Amount: ₹" + String.format("%.2f", lastBillAmount));
                tvTodaySales.setText("Today Sales: ₹" + String.format("%.2f", todaySales));
                tvMonthSales.setText("This Month Sales: ₹" + String.format("%.2f", monthSales));

                // 🔥 Update Charts
                ArrayList<BarEntry> barEntries = new ArrayList<>();
                int dayIndex = 0;
                for (Float amt : dailySalesMap.values()) {
                    barEntries.add(new BarEntry(dayIndex++, amt));
                }

                if (barEntries.size() > 0) {
                    BarDataSet barDataSet = new BarDataSet(barEntries, "Daily Sales (Aggregated)");
                    barDataSet.setColor(Color.parseColor("#3b82f6"));
                    BarData barData = new BarData(barDataSet);
                    barChartDaily.setData(barData);
                    barChartDaily.invalidate(); // refresh
                }

                if (lineEntries.size() > 0) {
                    LineDataSet lineDataSet = new LineDataSet(lineEntries, "Sales Trend (Per Bill)");
                    lineDataSet.setColor(Color.parseColor("#10b981"));
                    lineDataSet.setLineWidth(2f);
                    LineData lineData = new LineData(lineDataSet);
                    lineChartMonthly.setData(lineData);
                    lineChartMonthly.invalidate();
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
            }
        });
    }

    // Load Charts or other methods if needed

}