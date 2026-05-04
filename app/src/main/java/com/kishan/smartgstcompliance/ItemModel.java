package com.kishan.smartgstcompliance;

public class ItemModel {

    public String name;
    public double price;
    public double qty;
    public String unit;
    public double amount;

    // Firebase needs empty constructor
    public ItemModel() {
    }

    // THIS is the constructor your CreateBillActivity uses
    public ItemModel(String name, double price, double qty, String unit) {
        this.name = name;
        this.price = price;
        this.qty = qty;
        this.unit = unit;
        this.amount = price * qty;
    }
}