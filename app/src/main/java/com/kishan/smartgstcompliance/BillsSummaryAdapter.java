package com.kishan.smartgstcompliance;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class BillsSummaryAdapter
        extends RecyclerView.Adapter<BillsSummaryAdapter.VH> {

    List<BillModel> list;

    public BillsSummaryAdapter(List<BillModel> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.row_bill_summary, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {

        BillModel b = list.get(position);

        h.txtDate.setText("Date: " + b.date);
        h.txtAmount.setText("Amount: ₹" + b.finalAmount);
        h.txtGST.setText("GST: ₹" + b.gst);
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class VH extends RecyclerView.ViewHolder {

        TextView txtDate, txtAmount, txtGST;

        VH(@NonNull View v) {
            super(v);
            txtDate   = v.findViewById(R.id.txtDate);
            txtAmount = v.findViewById(R.id.txtAmount);
            txtGST    = v.findViewById(R.id.txtGST);
        }
    }
}