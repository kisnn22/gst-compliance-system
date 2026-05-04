package com.kishan.smartgstcompliance;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.*;

public class CreateBillActivity extends AppCompatActivity {

    // ===== UI =====
    EditText etCustomer, etProduct, etPrice, etQuantity;
    Spinner spinnerGst, spinnerUnit;
    TextView tvGst, tvCgst, tvSgst, tvFinal;
    Button btnCalculate, btnSave, btnViewPdf, btnBack;
    RecyclerView recyclerItems;

    // ===== DATA =====
    ArrayList<ItemModel> itemList = new ArrayList<>();
    ItemAdapter adapter;
    String lastPdfPath = null;

    HashMap<String, Double> gstSlabMap = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_bill);

        // GST SLABS
        gstSlabMap.put("rice", 5.0);
        gstSlabMap.put("shirt", 12.0);
        gstSlabMap.put("t-shirt", 5.0);
        gstSlabMap.put("mobile", 18.0);
        gstSlabMap.put("laptop", 18.0);
        gstSlabMap.put("soap", 18.0);
        gstSlabMap.put("biscuit", 18.0);

        // UI
        etCustomer = findViewById(R.id.etCustomer);
        etProduct = findViewById(R.id.etProduct);
        etPrice = findViewById(R.id.etPrice);
        etQuantity = findViewById(R.id.etQuantity);

        spinnerGst = findViewById(R.id.spinnerGst);
        spinnerUnit = findViewById(R.id.spinnerUnit);

        tvGst = findViewById(R.id.tvGst);
        tvCgst = findViewById(R.id.tvCgst);
        tvSgst = findViewById(R.id.tvSgst);
        tvFinal = findViewById(R.id.tvFinal);

        btnCalculate = findViewById(R.id.btnCalculate);
        btnSave = findViewById(R.id.btnSave);
        btnViewPdf = findViewById(R.id.btnViewPdf);
        btnBack = findViewById(R.id.btnBack);

        recyclerItems = findViewById(R.id.recyclerItems);
        recyclerItems.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ItemAdapter(itemList);
        recyclerItems.setAdapter(adapter);

        spinnerGst.setAdapter(new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{"0%", "5%", "12%", "18%", "28%"}
        ));

        spinnerUnit.setAdapter(new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{"pcs", "kg", "litre", "meter"}
        ));

        btnCalculate.setOnClickListener(v -> addItem());
        btnSave.setOnClickListener(v -> saveBill());
        btnViewPdf.setOnClickListener(v -> viewPdf());
        btnBack.setOnClickListener(v -> handleBack());
    }

    // ================= ADD ITEM =================
    private void addItem() {

        if (etProduct.getText().toString().isEmpty()
                || etPrice.getText().toString().isEmpty()
                || etQuantity.getText().toString().isEmpty()) {
            Toast.makeText(this, "Enter item, price & quantity", Toast.LENGTH_SHORT).show();
            return;
        }

        double price = Double.parseDouble(etPrice.getText().toString());
        double qty = Double.parseDouble(etQuantity.getText().toString());
        ItemModel item = new ItemModel(
                etProduct.getText().toString(),
                price,
                qty,
                spinnerUnit.getSelectedItem().toString()
        );
        itemList.add(item);
        adapter.notifyDataSetChanged();
        calculateTotals();
        etProduct.setText("");
        etPrice.setText("");
        etQuantity.setText("");
    }

    // ================= TOTAL =================
    private void calculateTotals() {

        double subTotal = 0;
        for (ItemModel i : itemList) subTotal += i.amount;

        double gstPercent = Double.parseDouble(
                spinnerGst.getSelectedItem().toString().replace("%", "")
        );
        double gst = subTotal * gstPercent / 100;
        double cgst = gst / 2;
        double sgst = gst / 2;
        double total = subTotal + gst;
        tvGst.setText("GST: ₹" + gst);
        tvCgst.setText("CGST: ₹" + cgst);
        tvSgst.setText("SGST: ₹" + sgst);
        tvFinal.setText("Final Amount: ₹" + total);
    }

    // ================= SAVE BILL =================
    private void saveBill() {

        if (itemList.isEmpty()) {
            Toast.makeText(this, "Add at least one item", Toast.LENGTH_SHORT).show();
            return;
        }

        lastPdfPath = generateInvoicePdf();

        double finalAmount = Double.parseDouble(
                tvFinal.getText().toString().replace("Final Amount: ₹", "")
        );

        double gstAmount = Double.parseDouble(
                tvGst.getText().toString().replace("GST: ₹", "")
        );

        int gstRate = Integer.parseInt(
                spinnerGst.getSelectedItem().toString().replace("%", "")
        );

        String billNumber = "BILL-" + System.currentTimeMillis();
        String date = new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(new Date());
        String month = new SimpleDateFormat("MM-yyyy", Locale.getDefault()).format(new Date());

        BillModel bill = new BillModel(
                etCustomer.getText().toString(),
                billNumber,
                finalAmount,
                gstAmount,
                gstRate,
                date,
                month
        );

        bill.status = "PENDING";

        FirebaseDatabase.getInstance()
                .getReference("Bills")
                .child(billNumber)
                .setValue(bill);

        Toast.makeText(this, "Bill saved & sent for inspection", Toast.LENGTH_SHORT).show();
    }

    // ================= VIEW PDF =================
    private void viewPdf() {
        if (lastPdfPath == null) return;

        File file = new File(lastPdfPath);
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

    // ================= BACK =================
    private void handleBack() {
        SharedPreferences sp = getSharedPreferences("USER", MODE_PRIVATE);
        String role = sp.getString("role", "");

        Intent intent;
        if ("SHOPKEEPER".equals(role)) {
            intent = new Intent(this, DashboardActivity.class);
        } else if ("CUSTOMER".equals(role)) {
            intent = new Intent(this, CustomerDashboardActivity.class);
        } else {
            intent = new Intent(this, LoginActivity.class);
        }

        startActivity(intent);
        finish();
    }

    // ================= PDF =================
    private String generateInvoicePdf() {
        try {
            File dir = new File(
                    getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
                    "SmartGST"
            );
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, "GST_" + System.currentTimeMillis() + ".pdf");
            Document doc = new Document(PageSize.A4);
            PdfWriter.getInstance(doc, new FileOutputStream(file));
            doc.open();
            doc.add(new Paragraph("GST INVOICE"));
            doc.close();
            return file.getAbsolutePath();
            }
        catch (Exception e) {
            return null;
        }
    }
}