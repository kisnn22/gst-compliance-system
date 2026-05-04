package com.kishan.smartgstcompliance.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "invoices")
public class InvoiceEntity {
    
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String imagePath;
    public long timestamp;
    
    // PENDING, SYNCED, FAILED
    public String syncStatus;

    // Extracted Data (Updated by BackgroundSyncWorker if successful)
    public String gstNumber;
    public String invoiceDate;
    public String totalAmount;
    public String invoiceNumber;
    public String validationStatus; 
}
