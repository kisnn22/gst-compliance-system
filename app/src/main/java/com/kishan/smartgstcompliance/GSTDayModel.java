package com.kishan.smartgstcompliance;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
public class GSTDayModel {
    public String date;
    public double gst;

    public GSTDayModel(String date, double gst) {
        this.date = date;
        this.gst = gst;
    }
}