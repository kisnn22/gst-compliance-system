package com.kishan.smartgstcompliance;

public class BillModel {

    // ===== BASIC BILL DATA =====
    public String customer;
    public String billNumber;
    public double finalAmount;
    public double gst;
    public int gstRate;
    public String date;
    public String month;
    public String firebaseId;
    public String status; // PENDING / APPROVED / REJECTED
    // ===== INSPECTOR AUDIT FLAGS =====
    public boolean isSuspicious;
    public boolean gstMismatch;
    public boolean duplicateBill;

    // 🔹 Empty constructor (Firebase required)
    public BillModel() {}

    // 🔹 Constructor
    public BillModel(String customer,
                     String billNumber,
                     double finalAmount,
                     double gst,
                     int gstRate,
                     String date,
                     String month) {

        this.customer = customer;
        this.billNumber = billNumber;
        this.finalAmount = finalAmount;
        this.gst = gst;
        this.gstRate = gstRate;
        this.date = date;
        this.month = month;

        // Default audit state
        this.isSuspicious = false;
        this.gstMismatch = false;
        this.duplicateBill = false;

        // ✅ Default approval state
        this.status = "PENDING";
    }
}