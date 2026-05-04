package com.kishan.smartgstcompliance;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.FirebaseDatabase;

import java.util.List;

public class BillsAdapter extends RecyclerView.Adapter<BillsAdapter.VH> {

    List<BillModel> list;
    boolean isInspector;

    // 🔹 pass role flag
    public BillsAdapter(List<BillModel> list, boolean isInspector) {
        this.list = list;
        this.isInspector = isInspector;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.row_bill, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {

        BillModel b = list.get(position);

        h.tvCustomer.setText("Customer: " + safe(b.customer));
        h.tvDate.setText("Date: " + safe(b.date));
        h.tvAmount.setText("Amount: ₹" + b.finalAmount);
        h.tvGST.setText("GST: ₹" + b.gst);

        // ===== STATUS =====
        String status = (b.status == null) ? "PENDING" : b.status;
        h.tvStatus.setText("Status: " + status);

        switch (status) {
            case "APPROVED":
                h.tvStatus.setTextColor(Color.parseColor("#2E7D32"));
                break;
            case "REJECTED":
                h.tvStatus.setTextColor(Color.parseColor("#C62828"));
                break;
            default:
                h.tvStatus.setTextColor(Color.parseColor("#F9A825"));
        }

        // ===== SUSPICIOUS HIGHLIGHT =====
        h.itemView.setBackgroundColor(
                b.isSuspicious
                        ? Color.parseColor("#FFF3E0")
                        : Color.WHITE
        );

        // ===== INSPECTOR CONTROLS =====
        if (isInspector && "PENDING".equals(status)) {
            h.btnApprove.setVisibility(View.VISIBLE);
            h.btnReject.setVisibility(View.VISIBLE);
        } else {
            h.btnApprove.setVisibility(View.GONE);
            h.btnReject.setVisibility(View.GONE);
        }

        h.btnApprove.setOnClickListener(v ->
                updateStatus(b, "APPROVED", position)
        );

        h.btnReject.setOnClickListener(v ->
                updateStatus(b, "REJECTED", position)
        );
    }

    private void updateStatus(BillModel b, String status, int position) {

        if (b.firebaseId == null) return;

        FirebaseDatabase.getInstance()
                .getReference("Bills")
                .child(b.firebaseId)
                .child("status")
                .setValue(status);

        b.status = status;
        notifyItemChanged(position);
    }

    private String safe(String s) {
        return s == null ? "-" : s;
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class VH extends RecyclerView.ViewHolder {

        TextView tvCustomer, tvDate, tvAmount, tvGST, tvStatus;
        Button btnApprove, btnReject;

        public VH(@NonNull View v) {
            super(v);
            tvCustomer = v.findViewById(R.id.tvCustomer);
            tvDate     = v.findViewById(R.id.tvDate);
            tvAmount   = v.findViewById(R.id.tvAmount);
            tvGST      = v.findViewById(R.id.tvGST);
            tvStatus   = v.findViewById(R.id.tvStatus);
            btnApprove = v.findViewById(R.id.btnApprove);
            btnReject  = v.findViewById(R.id.btnReject);
        }
    }
}