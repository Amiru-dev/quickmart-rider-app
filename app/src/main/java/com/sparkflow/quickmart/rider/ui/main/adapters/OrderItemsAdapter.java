package com.sparkflow.quickmart.rider.ui.main.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.model.OrderItemResponse;

import java.util.List;

public class OrderItemsAdapter extends RecyclerView.Adapter<OrderItemsAdapter.VH> {

    private final List<OrderItemResponse> items;

    public OrderItemsAdapter(List<OrderItemResponse> items) { this.items = items; }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order_item, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        OrderItemResponse item = items.get(pos);
        h.tvName.setText(item.getProductName());
        h.tvQty.setText("x" + item.getQuantity());
        h.tvPrice.setText("LKR " + String.format("%.2f", item.getSubtotal()));
        if (item.getProductImageUrl() != null) {
            Glide.with(h.itemView).load(item.getProductImageUrl())
                    .placeholder(R.drawable.ic_product).into(h.ivProduct);
        }
    }

    @Override public int getItemCount() { return items != null ? items.size() : 0; }

    static class VH extends RecyclerView.ViewHolder {
        android.widget.ImageView ivProduct;
        TextView tvName, tvQty, tvPrice;
        VH(View v) {
            super(v);
            ivProduct = v.findViewById(R.id.iv_product);
            tvName    = v.findViewById(R.id.tv_name);
            tvQty     = v.findViewById(R.id.tv_qty);
            tvPrice   = v.findViewById(R.id.tv_price);
        }
    }
}
