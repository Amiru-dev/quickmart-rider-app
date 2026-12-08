package com.sparkflow.quickmart.rider.ui.main.adapters;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.model.OrderResponse;

import java.util.List;

public class DeliveryListAdapter extends RecyclerView.Adapter<DeliveryListAdapter.VH> {

    public interface OnClick { void onClick(OrderResponse o); }

    private final List<OrderResponse> orders;
    private final OnClick listener;

    public DeliveryListAdapter(List<OrderResponse> orders, OnClick listener) {
        this.orders   = orders;
        this.listener = listener;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_delivery, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        OrderResponse o = orders.get(pos);
        h.tvOrderNum.setText("#" + o.getOrderNumber());
        h.tvCustomer.setText(o.getCustomerName());
        h.tvAddress.setText(o.getDeliveryAddress());
        h.tvAmount.setText("LKR " + String.format("%.0f", o.getTotalAmount()));
        h.tvDate.setText(o.getOrderedAt() != null ? o.getOrderedAt().substring(0, 10) : "");

        String status = o.getOrderStatus();
        h.chipStatus.setText(status != null ? status.replace("_", " ") : "");

        int colorRes;
        if ("DELIVERED".equals(status))       colorRes = R.color.color_success;
        else if ("CANCELLED".equals(status))  colorRes = R.color.color_error;
        else if (o.isActive())                colorRes = R.color.color_primary;
        else                                  colorRes = R.color.color_text_secondary;

        h.chipStatus.setChipBackgroundColor(ColorStateList.valueOf(
                ContextCompat.getColor(h.itemView.getContext(), colorRes) & 0x33FFFFFF | 0x22000000));
        h.chipStatus.setTextColor(ContextCompat.getColor(h.itemView.getContext(), colorRes));

        h.tvPayment.setText(o.isCod() ? "💵 COD" : "💳 PayHere");
        h.itemView.setOnClickListener(v -> listener.onClick(o));
    }

    @Override public int getItemCount() { return orders.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvOrderNum, tvCustomer, tvAddress, tvAmount, tvDate, tvPayment;
        Chip     chipStatus;
        VH(View v) {
            super(v);
            tvOrderNum = v.findViewById(R.id.tv_order_num);
            tvCustomer = v.findViewById(R.id.tv_customer);
            tvAddress  = v.findViewById(R.id.tv_address);
            tvAmount   = v.findViewById(R.id.tv_amount);
            tvDate     = v.findViewById(R.id.tv_date);
            tvPayment  = v.findViewById(R.id.tv_payment);
            chipStatus = v.findViewById(R.id.chip_status);
        }
    }
}
