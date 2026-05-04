package com.kishan.smartgstcompliance;

import android.content.Context;
import android.net.Uri;
import android.os.Environment;

import androidx.core.content.FileProvider;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.kishan.smartgstcompliance.database.InvoiceEntity;

public class GSTPdfGenerator {

    public static Uri generateMonthlyGSTReport(
            Context context,
            String companyName,
            String gstin,
            String address,
            String monthYear,
            List<BillModel> bills
    ) {
        try {
            File dir = new File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
                    "SmartGST"
            );
            if (!dir.exists()) dir.mkdirs();

            File file = new File(
                    dir,
                    "GST_Report_" + monthYear + ".pdf"
            );

            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, new FileOutputStream(file));
            doc.open();

            Font title = new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD);
            Font bold  = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD);
            Font text  = new Font(Font.FontFamily.HELVETICA, 10);

            // ================= HEADER =================
            Paragraph header = new Paragraph(companyName + "\n", title);
            header.setAlignment(Element.ALIGN_CENTER);
            doc.add(header);

            doc.add(new Paragraph(
                    "GSTIN: " + gstin + "\n" +
                            address + "\n" +
                            "GST Monthly Report: " + monthYear + "\n\n",
                    text
            ));

            // ================= SUMMARY =================
            double totalSales = 0;
            double totalGST   = 0;

            for (BillModel b : bills) {
                totalSales += b.finalAmount;
                totalGST   += b.gst;
            }

            PdfPTable summary = new PdfPTable(2);
            summary.setWidthPercentage(100);
            summary.setSpacingBefore(10);
            summary.setWidths(new float[]{3, 2});

            addRow(summary, "Total Bills", String.valueOf(bills.size()), bold);
            addRow(summary, "Taxable Amount", "₹" + format(totalSales - totalGST), bold);
            addRow(summary, "Total GST", "₹" + format(totalGST), bold);
            addRow(summary, "Grand Total", "₹" + format(totalSales), bold);

            doc.add(summary);

            // ================= BILL TABLE =================
            doc.add(new Paragraph("\nInvoice Details\n", bold));

            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{2, 3, 2, 2, 2});

            addHeader(table, "Date");
            addHeader(table, "Customer");
            addHeader(table, "Taxable");
            addHeader(table, "GST");
            addHeader(table, "Total");

            for (BillModel b : bills) {
                table.addCell(b.date);
                table.addCell(b.customer);
                table.addCell("₹" + format(b.finalAmount - b.gst));
                table.addCell("₹" + format(b.gst));
                table.addCell("₹" + format(b.finalAmount));
            }

            doc.add(table);

            // ================= DECLARATION =================
            doc.add(new Paragraph("\nDeclaration\n", bold));
            doc.add(new Paragraph(
                    "I hereby declare that the above information is true and correct.\n\n" +
                            "Authorized Signatory\n" +
                            "Date: " + new SimpleDateFormat(
                            "dd-MM-yyyy",
                            Locale.getDefault()
                    ).format(new Date()),
                    text
            ));

            doc.close();

            return FileProvider.getUriForFile(
                    context,
                    context.getPackageName() + ".provider",
                    file
            );

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static Uri generateComplianceReport(Context context, List<InvoiceEntity> invoices) {
        try {
            File dir = new File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
                    "SmartGST"
            );
            if (!dir.exists()) dir.mkdirs();

            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            File file = new File(dir, "Compliance_Report_" + timeStamp + ".pdf");

            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, new FileOutputStream(file));
            doc.open();

            Font title = new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD);
            Font bold = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD);
            Font text = new Font(Font.FontFamily.HELVETICA, 10);

            // Header
            Paragraph header = new Paragraph("Strict Compliance Audit Log\n\n", title);
            header.setAlignment(Element.ALIGN_CENTER);
            doc.add(header);

            doc.add(new Paragraph("Generated on: " + new SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(new Date()) + "\n\n", text));
            doc.add(new Paragraph("SQLite Event Logs (" + invoices.size() + " Records)\n\n", bold));

            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{2, 3, 2, 2, 2});

            addHeader(table, "Timestamp");
            addHeader(table, "GST Number");
            addHeader(table, "Invoice Date");
            addHeader(table, "Invoice No");
            addHeader(table, "Sync Status");

            for (InvoiceEntity inv : invoices) {
                String dateStr = new SimpleDateFormat("dd/MM/yy HH:mm", Locale.getDefault()).format(new Date(inv.timestamp));
                table.addCell(new PdfPCell(new Phrase(dateStr, text)));
                table.addCell(new PdfPCell(new Phrase(inv.gstNumber != null ? inv.gstNumber : "N/A", text)));
                table.addCell(new PdfPCell(new Phrase(inv.invoiceDate != null ? inv.invoiceDate : "N/A", text)));
                table.addCell(new PdfPCell(new Phrase(inv.invoiceNumber != null ? inv.invoiceNumber : "N/A", text)));
                
                PdfPCell statusCell = new PdfPCell(new Phrase(inv.syncStatus != null ? inv.syncStatus : "N/A", text));
                if ("PENDING".equals(inv.syncStatus)) {
                    statusCell.setBackgroundColor(BaseColor.YELLOW);
                } else if ("SYNCED".equals(inv.syncStatus)) {
                    statusCell.setBackgroundColor(BaseColor.GREEN);
                } else {
                    statusCell.setBackgroundColor(BaseColor.LIGHT_GRAY);
                }
                table.addCell(statusCell);
            }

            doc.add(table);
            doc.close();

            return FileProvider.getUriForFile(
                    context,
                    context.getPackageName() + ".provider",
                    file
            );

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // ================= HELPERS =================
    private static void addRow(PdfPTable t, String k, String v, Font f) {
        t.addCell(new PdfPCell(new Phrase(k, f)));
        t.addCell(new PdfPCell(new Phrase(v, f)));
    }

    private static void addHeader(PdfPTable t, String txt) {
        PdfPCell c = new PdfPCell(new Phrase(txt));
        c.setBackgroundColor(BaseColor.LIGHT_GRAY);
        t.addCell(c);
    }

    private static String format(double v) {
        return String.format(Locale.getDefault(), "%.2f", v);
    }
}