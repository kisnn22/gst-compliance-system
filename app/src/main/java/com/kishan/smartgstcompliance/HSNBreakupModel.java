package com.kishan.smartgstcompliance;

public class HSNBreakupModel {

    public String hsn;
    public String itemName;
    public double taxableValue;
    public double gstPercent;
    public double gstAmount;
    public double cgst;
    public double sgst;

    // Firebase
    public HSNBreakupModel() {}

    public HSNBreakupModel(String hsn,
                           String itemName,
                           double taxableValue,
                           double gstPercent,
                           double gstAmount) {

        this.hsn = hsn;
        this.itemName = itemName;
        this.taxableValue = taxableValue;
        this.gstPercent = gstPercent;
        this.gstAmount = gstAmount;
        this.cgst = gstAmount / 2;
        this.sgst = gstAmount / 2;
    }
}