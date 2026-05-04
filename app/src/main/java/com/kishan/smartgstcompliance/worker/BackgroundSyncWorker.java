package com.kishan.smartgstcompliance.worker;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.kishan.smartgstcompliance.database.AppDatabase;
import com.kishan.smartgstcompliance.database.InvoiceDao;
import com.kishan.smartgstcompliance.database.InvoiceEntity;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

public class BackgroundSyncWorker extends Worker {

    private static final String UPLOAD_URL = "https://gst-server-sn8q.onrender.com/upload";
    private static final String TAG = "BackgroundSyncWorker";

    public BackgroundSyncWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Log.d(TAG, "Starting background sync job...");
        InvoiceDao dao = AppDatabase.getDatabase(getApplicationContext()).invoiceDao();
        List<InvoiceEntity> pending = dao.getPendingInvoices();

        if (pending == null || pending.isEmpty()) {
            Log.d(TAG, "No pending invoices to sync.");
            return Result.success();
        }

        boolean allSuccess = true;

        for (InvoiceEntity entity : pending) {
            try {
                Bitmap bitmap = BitmapFactory.decodeFile(entity.imagePath);
                if (bitmap == null) {
                    entity.syncStatus = "FAILED";
                    dao.updateInvoice(entity);
                    continue;
                }

                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos);
                byte[] imageBytes = baos.toByteArray();

                URL url = new URL(UPLOAD_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/octet-stream");
                conn.setRequestProperty("X-API-KEY", "sk_live_smartgst2026");
                conn.setDoOutput(true);
                conn.setConnectTimeout(60000);
                conn.setReadTimeout(60000);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(imageBytes);
                    os.flush();
                }

                if (conn.getResponseCode() == 200) {
                    InputStream is = conn.getInputStream();
                    ByteArrayOutputStream resultBaos = new ByteArrayOutputStream();
                    byte[] buffer = new byte[1024];
                    int length;
                    while ((length = is.read(buffer)) != -1) {
                        resultBaos.write(buffer, 0, length);
                    }
                    String responseString = resultBaos.toString("UTF-8");
                    
                    String finalResponse = responseString;
                    if (responseString.contains("{")) {
                        finalResponse = responseString.substring(responseString.indexOf("{"));
                    }
                    
                    JSONObject json = new JSONObject(finalResponse);
                    
                    entity.syncStatus = "SYNCED";
                    entity.validationStatus = json.optString("status");
                    entity.gstNumber = json.optString("gst", "N/A");
                    entity.invoiceDate = json.optString("date", "N/A");
                    entity.totalAmount = json.optString("total_amount", "N/A");
                    entity.invoiceNumber = json.optString("invoice_number", "N/A");
                    
                    dao.updateInvoice(entity);
                    Log.d(TAG, "Successfully synced invoice ID: " + entity.id);
                } else {
                    allSuccess = false;
                    Log.e(TAG, "Server returned " + conn.getResponseCode() + " for invoice ID: " + entity.id);
                }

            } catch (Exception e) {
                Log.e(TAG, "Failed to sync invoice ID: " + entity.id, e);
                allSuccess = false;
            }
        }

        if (allSuccess) {
            return Result.success();
        } else {
            return Result.retry();
        }
    }
}
