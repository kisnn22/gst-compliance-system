package com.kishan.smartgstcompliance;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.*;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.*;
import com.google.firebase.database.*;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.*;

public class GSTReportActivity extends AppCompatActivity {

    Spinner spinnerMonth;
    TextView tvMonthSales, tvMonthGST;
    Button btnExportPdf, btnDailyReport , btnBack;
    LineChart salesChart, gstChart;

    DatabaseReference billsRef;

    LinkedHashMap<String, Double> salesMap = new LinkedHashMap<>();
    LinkedHashMap<String, Double> gstMap   = new LinkedHashMap<>();

    double totalSales = 0;
    double totalGST   = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gst_report);
        btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> handleBack());

        spinnerMonth   = findViewById(R.id.spinnerMonth);
        tvMonthSales  = findViewById(R.id.tvMonthSales);
        tvMonthGST    = findViewById(R.id.tvMonthGST);
        btnExportPdf  = findViewById(R.id.btnExportPdf);
        btnDailyReport = findViewById(R.id.btnDailyReport);

        salesChart = findViewById(R.id.salesChart);
        gstChart   = findViewById(R.id.gstChart);

        billsRef = FirebaseDatabase.getInstance().getReference("Bills");

        setupChartStyle(salesChart);
        setupChartStyle(gstChart);
        setupMonthSpinner();

        btnExportPdf.setOnClickListener(v -> exportMonthlyPdf());

        btnDailyReport.setOnClickListener(v ->
                startActivity(new Intent(
                        GSTReportActivity.this,
                        DailyGSTReportActivity.class
                ))
        );
    }

    // ================= MONTH SPINNER =================
    private void setupMonthSpinner() {
        ArrayList<String> months = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("MM-yyyy", Locale.getDefault());
        Calendar cal = Calendar.getInstance();

        for (int i = 0; i < 6; i++) {
            months.add(sdf.format(cal.getTime()));
            cal.add(Calendar.MONTH, -1);
        }

        spinnerMonth.setAdapter(new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                months
        ));

        spinnerMonth.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                loadMonthlyData(months.get(pos));
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
    }

    // ================= LOAD MONTHLY DATA =================
    private void loadMonthlyData(String month) {

        salesMap.clear();
        gstMap.clear();
        totalSales = 0;
        totalGST = 0;

        billsRef.orderByChild("month").equalTo(month)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {

                        for (DataSnapshot billSnap : snapshot.getChildren()) {
                            BillModel bill = billSnap.getValue(BillModel.class);
                            if (bill == null || bill.date == null) continue;

                            totalSales += bill.finalAmount;
                            totalGST   += bill.gst;

                            salesMap.put(bill.date, salesMap.getOrDefault(bill.date, 0.0) + bill.finalAmount);
                            gstMap.put(bill.date, gstMap.getOrDefault(bill.date, 0.0) + bill.gst);
                        }

                        tvMonthSales.setText("Monthly Sales: ₹" + String.format("%.2f", totalSales));
                        tvMonthGST.setText("Monthly GST: ₹" + String.format("%.2f", totalGST));

                        drawChart(salesChart, salesMap, "Sales", Color.CYAN);
                        drawChart(gstChart, gstMap, "GST", Color.MAGENTA);
                    }

                    @Override public void onCancelled(DatabaseError error) {}
                });
    }

    // ================= CHART =================
    private void drawChart(LineChart chart,
                           LinkedHashMap<String, Double> data,
                           String label,
                           int color) {

        if (data.isEmpty()) {
            chart.clear();
            return;
        }

        ArrayList<Entry> entries = new ArrayList<>();
        int index = 0;

        // 🔥 Sort the dates before plotting to avoid zig-zag charts!
        java.util.List<String> sortedDates = new ArrayList<>(data.keySet());
        Collections.sort(sortedDates, (d1, d2) -> {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault());
                return sdf.parse(d1).compareTo(sdf.parse(d2));
            } catch (Exception e) {
                return 0;
            }
        });

        for (String dateKey : sortedDates) {
            Double v = data.get(dateKey);
            entries.add(new Entry(index++, v.floatValue()));
        }

        LineDataSet set = new LineDataSet(entries, label);
        set.setColor(color);
        set.setCircleColor(color);
        set.setLineWidth(2f);
        set.setDrawValues(true); // 🔥 Enable values so user can see what the points are 
        set.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        chart.setData(new LineData(set));
        // 🔥 Format XAxis to show at least integer increments
        chart.getXAxis().setGranularity(1f);
        chart.invalidate();
    }

    private void setupChartStyle(LineChart chart) {
        chart.getDescription().setEnabled(false);
        chart.setBackgroundColor(Color.TRANSPARENT);

        XAxis x = chart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setTextColor(Color.GRAY);
        x.setDrawGridLines(false);

        YAxis y = chart.getAxisLeft();
        y.setTextColor(Color.GRAY);
        y.setGridColor(Color.LTGRAY);

        chart.getAxisRight().setEnabled(false);
    }

    // ================= CA-LEVEL MONTHLY PDF =================
    private void exportMonthlyPdf() {
        try {
            File dir = new File(
                    getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
                    "SmartGST"
            );
            if (!dir.exists()) dir.mkdirs();

            if (spinnerMonth.getSelectedItem() == null) {
                Toast.makeText(this, "No month selected", Toast.LENGTH_SHORT).show();
                return;
            }

            String month = spinnerMonth.getSelectedItem().toString();
            File file = new File(dir, "GST_Monthly_Report_" + month + ".pdf");

            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, new FileOutputStream(file));
            doc.open();

            Font title = new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD);
            Font bold  = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD);
            Font text  = new Font(Font.FontFamily.HELVETICA, 10);

            addHeader(doc, title, text, "GST MONTHLY REPORT", month);

            PdfPTable summary = new PdfPTable(2);
            summary.setWidthPercentage(60);
            summary.setSpacingBefore(10);

            addRow(summary, "Total Sales", "₹ " + totalSales, bold);
            addRow(summary, "Total GST", "₹ " + totalGST, bold);
            addRow(summary, "CGST", "₹ " + (totalGST / 2), bold);
            addRow(summary, "SGST", "₹ " + (totalGST / 2), bold);

            doc.add(summary);
            addDeclaration(doc, text);

            doc.close();
            openPdf(file);

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Monthly PDF failed", Toast.LENGTH_SHORT).show();
        }
    }

    // ================= HELPERS =================
    private void addHeader(Document doc, Font title, Font text,
                           String reportTitle, String period) throws Exception {

        Paragraph p = new Paragraph(reportTitle + "\n\n", title);
        p.setAlignment(Element.ALIGN_CENTER);
        doc.add(p);

        doc.add(new Paragraph(
                "Business Name : ABC ENTERPRISES\n" +
                        "GSTIN         : 27ABCDE1234F1Z5\n" +
                        "Report Period : " + period + "\n\n",
                text
        ));
    }

    private void addRow(PdfPTable table, String key, String value, Font font) {
        table.addCell(new PdfPCell(new Phrase(key, font)));
        table.addCell(new PdfPCell(new Phrase(value, font)));
    }

    private void addDeclaration(Document doc, Font text) throws Exception {
        doc.add(new Paragraph(
                "\nDeclaration\n" +
                        "I hereby declare that the above details are true and correct.\n\n" +
                        "Authorized Signatory\n\n" +
                        "This is a system generated report.",
                text
        ));
    }

    private void openPdf(File file) {
        Uri uri = FileProvider.getUriForFile(
                this,
                getPackageName() + ".provider",
                file
        );
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, "application/pdf");
        i.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(i);
    }
    private void handleBack() {

        SharedPreferences sp = getSharedPreferences("USER", MODE_PRIVATE);
        String role = sp.getString("role", "");

        Intent intent;

        if (role.equals("SHOPKEEPER")) {
            intent = new Intent(this, DashboardActivity.class);
        } else if (role.equals("CUSTOMER")) {
            intent = new Intent(this, CustomerDashboardActivity.class);
        } else if (role.equals("INSPECTOR")) {
            intent = new Intent(this, InspectorDashboardActivity.class);
        } else {
            intent = new Intent(this, LoginActivity.class);
        }

        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}