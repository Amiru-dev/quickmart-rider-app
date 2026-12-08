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
import com.sparkflow.quickmart.rider.data.model.WithdrawalResponse;

import java.util.List;

public class WithdrawalHistoryAdapter extends RecyclerView.Adapter<WithdrawalHistoryAdapter.VH> {

    private final List<WithdrawalResponse> list;

    public WithdrawalHistoryAdapter(List<WithdrawalResponse> list) { this.list = list; }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_withdrawal, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        WithdrawalResponse w = list.get(pos);
        h.tvAmount.setText("LKR " + String.format("%.0f", w.getAmount()));
        h.tvMethod.setText(w.getWithdrawalMethod() != null ? w.getWithdrawalMethod() : "—");
        h.tvBank.setText(w.getBankName() != null ? w.getBankName() + " • " + w.getAccountNumber() : "—");
        h.tvDate.setText(w.getCreatedAt() != null ? w.getCreatedAt().substring(0, 10) : "");

        String status = w.getStatus();
        h.chipStatus.setText(status);
        int colorRes = "COMPLETED".equals(status) ? R.color.color_success :
                       "REJECTED".equals(status)  ? R.color.color_error :
                       "APPROVED".equals(status)  ? R.color.color_primary : R.color.color_warning;
        int color = ContextCompat.getColor(h.itemView.getContext(), colorRes);
        h.chipStatus.setChipBackgroundColor(ColorStateList.valueOf(color & 0x33FFFFFF | 0x22000000));
        h.chipStatus.setTextColor(color);
    }

    @Override public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvAmount, tvMethod, tvBank, tvDate;
        Chip chipStatus;
        VH(View v) {
            super(v);
            tvAmount = v.findViewById(R.id.tv_amount);
            tvMethod = v.findViewById(R.id.tv_method);
            tvBank   = v.findViewById(R.id.tv_bank);
            tvDate   = v.findViewById(R.id.tv_date);
            chipStatus = v.findViewById(R.id.chip_status);
        }
    }
}
