package com.kishan.smartgstcompliance;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;

public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.VH> {

    ArrayList<ItemModel> list;

    public ItemAdapter(ArrayList<ItemModel> list) {
        this.list = list;
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView txt;

        VH(View v) {
            super(v);
            txt = v.findViewById(android.R.id.text1);
        }
    }

    @Override
    public VH onCreateViewHolder(ViewGroup p, int v) {
        View view = LayoutInflater.from(p.getContext())
                .inflate(android.R.layout.simple_list_item_1, p, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(VH h, int i) {
        ItemModel m = list.get(i);
        h.txt.setText(
                m.name + " | " + m.qty + " " + m.unit + " | ₹" + m.amount
        );
    }

    @Override
    public int getItemCount() {
        return list.size();
    }
}