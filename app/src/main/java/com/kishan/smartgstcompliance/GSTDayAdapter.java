package com.kishan.smartgstcompliance;
import android.view.*;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import java.util.*;

public class GSTDayAdapter extends RecyclerView.Adapter<GSTDayAdapter.VH> {

    ArrayList<GSTDayModel> list;

    public GSTDayAdapter(ArrayList<GSTDayModel> list) {
        this.list = list;
    }

    public static class VH extends RecyclerView.ViewHolder {
        TextView t1, t2;
        VH(View v) {
            super(v);
            t1 = v.findViewById(android.R.id.text1);
            t2 = v.findViewById(android.R.id.text2);
        }
    }

    @Override
    public VH onCreateViewHolder(ViewGroup p, int v) {
        View view = LayoutInflater.from(p.getContext())
                .inflate(android.R.layout.simple_list_item_2, p, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(VH h, int i) {
        h.t1.setText(list.get(i).date);
        h.t2.setText("GST: ₹" + list.get(i).gst);
    }

    @Override
    public int getItemCount() { return list.size(); }
}