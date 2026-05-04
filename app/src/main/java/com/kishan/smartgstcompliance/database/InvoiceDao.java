package com.kishan.smartgstcompliance.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface InvoiceDao {

    @Insert
    long insertInvoice(InvoiceEntity invoice);

    @Update
    void updateInvoice(InvoiceEntity invoice);

    @Query("SELECT * FROM invoices WHERE syncStatus = 'PENDING'")
    List<InvoiceEntity> getPendingInvoices();
    
    @Query("SELECT * FROM invoices ORDER BY timestamp DESC")
    List<InvoiceEntity> getAllInvoices();
}
