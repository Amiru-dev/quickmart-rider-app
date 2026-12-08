package com.sparkflow.quickmart.rider.ui.main.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.model.OrderResponse;

import java.util.List;

public class AvailableDeliveryAdapter extends RecyclerView.Adapter<AvailableDeliveryAdapter.VH> {

    public interface OnItemClick { void onClick(OrderResponse order); }

    private final List<OrderResponse> orders;
    private final OnItemClick listener;

    public AvailableDeliveryAdapter(List<OrderResponse> orders, OnItemClick listener) {
        this.orders   = orders;
        this.listener = listener;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_available_delivery, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        OrderResponse o = orders.get(pos);
        h.tvOrderNum.setText("#" + o.getOrderNumber());
        h.tvCustomer.setText(o.getCustomerName() + " • " + o.getDeliveryAddress());
        h.tvAmount.setText("LKR " + String.format("%.0f", o.getTotalAmount()));
        h.tvDistance.setText(String.format("%.1f km", o.getDeliveryDistanceKm()));
        h.btnAccept.setOnClickListener(v -> listener.onClick(o));
    }

    @Override public int getItemCount() { return orders.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvOrderNum, tvCustomer, tvAmount, tvDistance;
        Button btnAccept;
        VH(View v) {
            super(v);
            tvOrderNum = v.findViewById(R.id.tv_order_num);
            tvCustomer = v.findViewById(R.id.tv_customer);
            tvAmount   = v.findViewById(R.id.tv_amount);
            tvDistance = v.findViewById(R.id.tv_distance);
            btnAccept  = v.findViewById(R.id.btn_accept);
        }
    }
}
