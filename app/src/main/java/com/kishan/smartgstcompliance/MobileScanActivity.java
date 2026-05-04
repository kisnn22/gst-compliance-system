package com.kishan.smartgstcompliance;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.List;

import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.ExistingPeriodicWorkPolicy;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ExecutionException;

import com.kishan.smartgstcompliance.worker.BackgroundSyncWorker;
import com.kishan.smartgstcompliance.database.AppDatabase;
import com.kishan.smartgstcompliance.database.InvoiceEntity;
import com.kishan.smartgstcompliance.database.InvoiceDao;

import androidx.annotation.NonNull;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.core.app.ActivityCompat;
import android.Manifest;
import android.content.pm.PackageManager;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import android.location.Location;
import android.speech.tts.TextToSpeech;
import java.util.Locale;

public class MobileScanActivity extends AppCompatActivity {

    private ImageView imgPreview;
    private Button btnCapture, btnSend, btnDownloadPdf, btnBack;
    private ProgressBar progressBar;
    private TextView tvResult;
    private PreviewView viewFinder;
    private ImageCapture imageCapture;

    private String currentPhotoPath;
    private Uri photoURI;
    private Bitmap currentBitmap;

    private TextToSpeech tts;
    private FusedLocationProviderClient fusedLocationClient;
    private String lastLocation = "N/A";

    private static final String UPLOAD_URL = "https://gst-server-sn8q.onrender.com/upload";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mobile_scan);

        imgPreview = findViewById(R.id.imgPreview);
        btnCapture = findViewById(R.id.btnCapture);
        btnSend = findViewById(R.id.btnSend);
        btnDownloadPdf = findViewById(R.id.btnDownloadPdf);
        btnBack = findViewById(R.id.btnBack);
        progressBar = findViewById(R.id.progressBar);
        tvResult = findViewById(R.id.tvResult);
        viewFinder = findViewById(R.id.viewFinder);

        btnCapture.setOnClickListener(v -> takePhoto());
        btnSend.setOnClickListener(v -> uploadImage());
        btnDownloadPdf.setOnClickListener(v -> generatePdfReport());
        btnBack.setOnClickListener(v -> finish());
        
        // --- PHASE 2: Start Background OFFLINE Sync Worker ---
        PeriodicWorkRequest syncWorkRequest = new PeriodicWorkRequest.Builder(
                BackgroundSyncWorker.class, 15, TimeUnit.MINUTES)
                .build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "OfflineSyncJob", 
                ExistingPeriodicWorkPolicy.KEEP, 
                syncWorkRequest);

        // --- PHASE 4: TTS & Location ---
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) tts.setLanguage(Locale.US);
        });
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        updateLocation();

        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.CAMERA,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, 10);
        }
    }

    private boolean allPermissionsGranted() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
               ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void updateLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                if (location != null) {
                    lastLocation = location.getLatitude() + "," + location.getLongitude();
                }
            });
        }
    }

    private void speak(String text) {
        if (tts != null) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(viewFinder.getSurfaceProvider());

                imageCapture = new ImageCapture.Builder().build();

                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture);

            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void takePhoto() {
        if (imageCapture == null) return;
        
        File photoFile = null;
        try {
            photoFile = createImageFile();
        } catch (IOException ex) {
            Toast.makeText(this, "Error creating file", Toast.LENGTH_SHORT).show();
            return;
        }

        ImageCapture.OutputFileOptions outputOptions = new ImageCapture.OutputFileOptions.Builder(photoFile).build();

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            new ImageCapture.OnImageSavedCallback() {
                @Override
                public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                    runOnUiThread(() -> {
                        viewFinder.setVisibility(View.GONE);
                        imgPreview.setVisibility(View.VISIBLE);
                        processCapturedImage();
                    });
                }

                @Override
                public void onError(@NonNull ImageCaptureException exception) {
                    Toast.makeText(MobileScanActivity.this, "Capture failed", Toast.LENGTH_SHORT).show();
                }
            }
        );
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(
                imageFileName,
                ".jpg",
                storageDir
        );
        currentPhotoPath = image.getAbsolutePath();
        return image;
    }

    private void processCapturedImage() {
        try {
            // Options to read bounds
            BitmapFactory.Options bmOptions = new BitmapFactory.Options();
            bmOptions.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(currentPhotoPath, bmOptions);
            
            // Similar to ESP32 FRAMESIZE_SXGA (1280x1024), limit max dimension to 1280 for fast bandwidth
            int photoW = bmOptions.outWidth;
            int photoH = bmOptions.outHeight;
            int maxDim = Math.max(photoW, photoH);
            int scaleFactor = 1;
            
            if (maxDim > 1280) {
                scaleFactor = maxDim / 1280;
            }

            // Decode with scaling
            bmOptions.inJustDecodeBounds = false;
            bmOptions.inSampleSize = scaleFactor;

            currentBitmap = BitmapFactory.decodeFile(currentPhotoPath, bmOptions);

            imgPreview.setImageBitmap(currentBitmap);
            tvResult.setText("Image Ready. Tap Upload to Server.");
            tvResult.setTextColor(Color.DKGRAY);
            btnSend.setVisibility(View.VISIBLE);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
        }
    }

    private void uploadImage() {
        if (currentBitmap == null) {
            Toast.makeText(this, "Capture an image first!", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSend.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        tvResult.setText("Processing with AI Server...");
        tvResult.setTextColor(Color.BLUE);

        new Thread(() -> {
            try {
                // --- PHASE 2 OFFLINE DB: Insert PENDING row ---
                InvoiceDao dao = AppDatabase.getDatabase(getApplicationContext()).invoiceDao();
                InvoiceEntity entity = new InvoiceEntity();
                entity.imagePath = currentPhotoPath;
                entity.timestamp = System.currentTimeMillis();
                entity.syncStatus = "PENDING";
                dao.insertInvoice(entity);

                // 🔥 COMPRESSION
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                currentBitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos);
                byte[] imageBytes = baos.toByteArray();

                URL url = new URL(UPLOAD_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                // The server expects exact raw binary as application/octet-stream
                conn.setRequestProperty("Content-Type", "application/octet-stream");
                // --- PHASE 1: DEVICE AUTHENTICATION ---
                conn.setRequestProperty("X-API-KEY", "sk_live_smartgst2026");
                conn.setDoOutput(true);
                conn.setConnectTimeout(120000);
                conn.setReadTimeout(120000);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(imageBytes);
                    os.flush();
                }

                int responseCode = conn.getResponseCode();
                if (responseCode == 200) {
                    InputStream is = conn.getInputStream();
                    ByteArrayOutputStream resultBaos = new ByteArrayOutputStream();
                    byte[] buffer = new byte[1024];
                    int length;
                    while ((length = is.read(buffer)) != -1) {
                        resultBaos.write(buffer, 0, length);
                    }
                    String responseString = resultBaos.toString("UTF-8");
                    // --- PHASE 2 OFFLINE DB: Update SYNCED ---
                    entity.syncStatus = "SYNCED";
                    dao.updateInvoice(entity);
                    
                    parseResponse(responseString);
                } else {
                    handleError("Server HTTP Error " + responseCode);
                }

            } catch (Exception e) {
                e.printStackTrace();
                // --- PHASE 2 OFFLINE UI FEEDBACK ---
                handleError("OFFLINE MODE: Securely saved to local database. Will auto-sync in background!");
            }
        }).start();
    }

    private void parseResponse(String response) {
        // 1. Create a final variable for use inside the lambda
        final String finalResponse;

        // 2. Perform the trimming logic OUTSIDE the lambda
        if (response != null && response.contains("{")) {
            finalResponse = response.substring(response.indexOf("{"));
        } else {
            finalResponse = response;
        }

        runOnUiThread(() -> {
            progressBar.setVisibility(View.GONE);
            btnSend.setEnabled(true);
            try {
                // 3. Use the final variable here
                JSONObject json = new JSONObject(finalResponse);
                String status = json.optString("status");
                String gst = json.optString("gst", "N/A");
                
                // Extract additional structured data from the Phase 1 Backend Upgrade
                String date = json.optString("date", "N/A");
                String totalAmt = json.optString("total_amount", "N/A");
                String invNum = json.optString("invoice_number", "N/A");

                switch (status) {
                    case "VALID_INVOICE":
                        String details = String.format("GST: %s\nDate: %s\nTotal: %s\nInv No: %s", gst, date, totalAmt, invNum);
                        tvResult.setText("✅ VALID INVOICE\n" + details + "\n📍 Loc: " + lastLocation);
                        tvResult.setTextColor(Color.parseColor("#008000")); // Green
                        speak("Invoice valid. GST " + gst + " detected.");
                        break;
                    case "HIGH_RISK_FRAUD":
                        String fraudDetails = String.format("GST: %s\nDate: %s\nTotal: %s\nInv No: %s", gst, date, totalAmt, invNum);
                        tvResult.setText("🚨 HIGH RISK FRAUD DETECTED!\nScanned 5+ times recently.\n" + fraudDetails);
                        tvResult.setTextColor(Color.parseColor("#FF0000")); // Red
                        speak("Warning! High risk fraud detected.");
                        break;
                    case "DUPLICATE_IMAGE":
                        tvResult.setText("🛑 DUPLICATE IMAGE\nThis exact receipt has already been scanned.");
                        tvResult.setTextColor(Color.parseColor("#FF0000"));
                        speak("Duplicate image detected.");
                        break;
                    case "GST_MISSING":
                        tvResult.setText("⚠️ GST MISSING\nGST string not detected in invoice.");
                        tvResult.setTextColor(Color.parseColor("#FFA500")); // Orange
                        speak("G S T number missing.");
                        break;
                    case "DUPLICATE_GST":
                        String dupDetails = String.format("GST: %s (ALREADY LOGGED)\nDate: %s\nTotal: %s\nInv No: %s", gst, date, totalAmt, invNum);
                        tvResult.setText("⚠️ DUPLICATE GST\n" + dupDetails);
                        tvResult.setTextColor(Color.parseColor("#FFA500"));
                        speak("Warning, duplicate G S T.");
                        break;
                    case "NOT_INVOICE":
                        int conf = json.optInt("confidence", 0);
                        String msg = "❌ NOT AN INVOICE\nScore: " + conf + "%\nDocument rejected.";
                        if (conf < 20) {
                            msg += "\n\n💡 TIP: For better results, try using the IoT IR Scan Mode!";
                        }
                        tvResult.setText(msg);
                        tvResult.setTextColor(Color.parseColor("#FF0000")); // Red
                        speak("Document rejected. Not an invoice. Try using IoT mode.");
                        break;
                    case "BLUR":
                        tvResult.setText("❌ BLURRY IMAGE\nPlease hold steady and retake.\n\n💡 TIP: IoT Mode provides stable tripod capture!");
                        tvResult.setTextColor(Color.parseColor("#FF0000"));
                        speak("Image blurry, please retake or use IoT mode.");
                        break;
                    case "FIREBASE_CRASH":
                    case "PYTHON_CRASH":
                    case "ERROR":
                        tvResult.setText("🔥 API/SERVER ERROR\n" + json.optString("error", json.optString("msg", "Unknown error")));
                        tvResult.setTextColor(Color.parseColor("#FF0000"));
                        speak("Server error.");
                        break;
                    default:
                        tvResult.setText("❓ UNKNOWN RESPONSE:\n" + status);
                        tvResult.setTextColor(Color.DKGRAY);
                        break;
                }
            } catch (Exception e) {
                e.printStackTrace();
                tvResult.setText("❌ Error parsing response: " + finalResponse);
                tvResult.setTextColor(Color.RED);
            }
        });
    }

    private void handleError(String error) {
        runOnUiThread(() -> {
            progressBar.setVisibility(View.GONE);
            btnSend.setEnabled(true);
            tvResult.setText("❌ " + error);
            tvResult.setTextColor(Color.RED);
        });
    }

    private void generatePdfReport() {
        new Thread(() -> {
            InvoiceDao dao = AppDatabase.getDatabase(getApplicationContext()).invoiceDao();
            List<InvoiceEntity> invoices = dao.getAllInvoices();
            
            Uri pdfUri = GSTPdfGenerator.generateComplianceReport(this, invoices);
            
            runOnUiThread(() -> {
                if (pdfUri != null) {
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setDataAndType(pdfUri, "application/pdf");
                    intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    try {
                        startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(this, "No compatible app to view PDF", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, "Failed to generate report", Toast.LENGTH_SHORT).show();
                }
            });
        }).start();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 10) {
            if (allPermissionsGranted()) {
                startCamera();
            } else {
                Toast.makeText(this, "Camera/Storage permissions are required to use this feature.", Toast.LENGTH_LONG).show();
            }
        }
    }
}
