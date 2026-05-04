package com.kishan.smartgstcompliance;

public class HSNModel {

    public String hsnCode;
    public String itemName;
    public double gstPercent;

    // Firebase empty constructor
    public HSNModel() {}

    public HSNModel(String hsnCode, String itemName, double gstPercent) {
        this.hsnCode = hsnCode;
        this.itemName = itemName;
        this.gstPercent = gstPercent;
    }
}