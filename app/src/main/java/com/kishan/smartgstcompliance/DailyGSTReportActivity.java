package com.kishan.smartgstcompliance;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.widget.*;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.firebase.database.*;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;

import java.io.File;
import java.io.FileOutputStream;
import java.util.*;

public class DailyGSTReportActivity extends AppCompatActivity {

    EditText etDate;
    TextView tvDailySales, tvDailyGST, tvCgst, tvSgst;
    Button btnExportDailyPdf , btnBack;

    DatabaseReference billsRef;

    double totalSales = 0;
    double totalGST = 0;
    String selectedDate = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_daily_gstreport);
        btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> handleBack());
        etDate = findViewById(R.id.etDate);
        tvDailySales = findViewById(R.id.tvDailySales);
        tvDailyGST = findViewById(R.id.tvDailyGST);
        tvCgst = findViewById(R.id.tvCgst);
        tvSgst = findViewById(R.id.tvSgst);
        btnExportDailyPdf = findViewById(R.id.btnExportDailyPdf);

        billsRef = FirebaseDatabase.getInstance().getReference("Bills");

        etDate.setOnClickListener(v -> openDatePicker());
        btnExportDailyPdf.setOnClickListener(v -> exportDailyPdf());
    }

    // ================= DATE PICKER =================
    private void openDatePicker() {
        Calendar c = Calendar.getInstance();

        new DatePickerDialog(
                this,
                (view, year, month, day) -> {
                    selectedDate = String.format(
                            Locale.getDefault(),
                            "%02d-%02d-%04d",
                            day, month + 1, year
                    );
                    etDate.setText(selectedDate);
                    loadDailyData();
                },
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH),
                c.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    // ================= LOAD DATA =================
    private void loadDailyData() {

        totalSales = 0;
        totalGST = 0;

        billsRef.orderByChild("date").equalTo(selectedDate)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {

                        for (DataSnapshot billSnap : snapshot.getChildren()) {
                             BillModel bill = billSnap.getValue(BillModel.class);
                             if (bill != null) {
                                 totalSales += bill.finalAmount;
                                 totalGST += bill.gst;
                             }
                         }

                        tvDailySales.setText("Daily Sales: ₹" + String.format("%.2f", totalSales));
                        tvDailyGST.setText("Daily GST: ₹" + String.format("%.2f", totalGST));
                        tvCgst.setText("CGST: ₹" + String.format("%.2f", (totalGST / 2)));
                        tvSgst.setText("SGST: ₹" + String.format("%.2f", (totalGST / 2)));
                    }

                    @Override public void onCancelled(DatabaseError error) {}
                });
    }

    // ================= CA-LEVEL DAILY PDF =================
    private void exportDailyPdf() {

        if (selectedDate.isEmpty()) {
            Toast.makeText(this, "Please select a date first", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            File dir = new File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "SmartGST"
            );
            if (!dir.exists()) dir.mkdirs();

            File file = new File(dir, "Daily_GST_Report_" + selectedDate + ".pdf");

            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, new FileOutputStream(file));
            doc.open();

            Font title = new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD);
            Font bold  = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD);
            Font text  = new Font(Font.FontFamily.HELVETICA, 10);

            // ===== HEADER =====
            addHeader(doc, title, text, "DAILY GST REPORT", selectedDate);

            // ===== SUMMARY TABLE =====
            PdfPTable summary = new PdfPTable(2);
            summary.setWidthPercentage(55);
            summary.setSpacingBefore(12);

            summary.addCell(new Phrase("Total Sales", bold));
            summary.addCell(new Phrase("₹ " + totalSales, text));

            summary.addCell(new Phrase("Total GST", bold));
            summary.addCell(new Phrase("₹ " + totalGST, text));

            summary.addCell(new Phrase("CGST", bold));
            summary.addCell(new Phrase("₹ " + (totalGST / 2), text));

            summary.addCell(new Phrase("SGST", bold));
            summary.addCell(new Phrase("₹ " + (totalGST / 2), text));

            doc.add(summary);

            // ===== DECLARATION =====
            addDeclaration(doc, text);

            doc.close();
            openPdf(file);

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Daily PDF failed", Toast.LENGTH_SHORT).show();
        }
    }

    // ================= PDF HELPERS =================
    private void addHeader(Document doc, Font title, Font text,
                           String reportTitle, String period) throws Exception {

        Paragraph p = new Paragraph(reportTitle + "\n\n", title);
        p.setAlignment(Element.ALIGN_CENTER);
        doc.add(p);

        doc.add(new Paragraph(
                "Business Name : ABC ENTERPRISES\n" +
                        "GSTIN         : 27ABCDE1234F1Z5\n" +
                        "Report Date   : " + period + "\n\n",
                text
        ));
    }

    private void addDeclaration(Document doc, Font text) throws Exception {
        doc.add(new Paragraph(
                "\nDeclaration\n" +
                        "I hereby declare that the above information is true and correct.\n\n" +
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