package com.sparkflow.quickmart.rider.ui.delivery;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.model.OrderResponse;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;
import com.sparkflow.quickmart.rider.ui.main.adapters.OrderItemsAdapter;
import com.sparkflow.quickmart.rider.util.Constants;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DeliveryDetailActivity extends AppCompatActivity {

    private TextView tvOrderNum, tvStatus, tvPayment, tvAmount, tvCustomerName,
            tvCustomerPhone, tvAddress, tvDistance, tvDeliverySlot, tvNotes;
    private Button   btnUpdateStatus, btnCallCustomer, btnNavigate, btnConfirmCod;
    private LinearLayout layoutCod;
    private RecyclerView rvItems;

    private ApiService        apiService;
    private PreferenceManager prefs;
    private OrderResponse     order;
    private long              orderId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_delivery_detail);

        apiService = ApiClient.getApiService();
        prefs      = PreferenceManager.getInstance(this);
        orderId    = getIntent().getLongExtra(Constants.EXTRA_ORDER_ID, -1);

        tvOrderNum      = findViewById(R.id.tv_order_num);
        tvStatus        = findViewById(R.id.tv_status);
        tvPayment       = findViewById(R.id.tv_payment);
        tvAmount        = findViewById(R.id.tv_amount);
        tvCustomerName  = findViewById(R.id.tv_customer_name);
        tvCustomerPhone = findViewById(R.id.tv_customer_phone);
        tvAddress       = findViewById(R.id.tv_address);
        tvDistance      = findViewById(R.id.tv_distance);
        tvDeliverySlot  = findViewById(R.id.tv_delivery_slot);
        tvNotes         = findViewById(R.id.tv_notes);
        btnUpdateStatus = findViewById(R.id.btn_update_status);
        btnCallCustomer = findViewById(R.id.btn_call_customer);
        btnNavigate     = findViewById(R.id.btn_navigate);
        btnConfirmCod   = findViewById(R.id.btn_confirm_cod);
        layoutCod       = findViewById(R.id.layout_cod);
        rvItems         = findViewById(R.id.rv_items);

        rvItems.setLayoutManager(new LinearLayoutManager(this));
        rvItems.setNestedScrollingEnabled(false);

        findViewById(R.id.iv_back).setOnClickListener(v -> finish());

        if (orderId != -1) loadOrder();
    }

    @Override protected void onResume() {
        super.onResume();
        if (orderId != -1) loadOrder();
    }

    private void loadOrder() {
        apiService.getOrder(orderId).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiResponse<OrderResponse>> call,
                                              Response<ApiResponse<OrderResponse>> resp) {
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    order = resp.body().getData();
                    bindOrder();
                }
            }
            @Override public void onFailure(Call<ApiResponse<OrderResponse>> c, Throwable t) {
                Toast.makeText(DeliveryDetailActivity.this,
                        "Failed to load order", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void bindOrder() {
        tvOrderNum.setText("#" + order.getOrderNumber());
        tvStatus.setText(order.getOrderStatus().replace("_", " "));
        tvPayment.setText(order.isCod() ? "💵 Cash on Delivery" : "💳 PayHere");
        tvAmount.setText("LKR " + String.format("%.2f", order.getTotalAmount()));
        tvCustomerName.setText(order.getCustomerName());
        tvCustomerPhone.setText(order.getCustomerPhone());
        tvAddress.setText(order.getDeliveryAddress());
        tvDistance.setText(String.format("%.1f km", order.getDeliveryDistanceKm()));
        tvDeliverySlot.setText(order.getDeliverySlot() != null ? order.getDeliverySlot() : "ASAP");
        tvNotes.setText(order.getCustomerNotes() != null ? order.getCustomerNotes() : "No notes");

        // Items
        if (order.getItems() != null) {
            rvItems.setAdapter(new OrderItemsAdapter(order.getItems()));
        }

        // COD button visibility
        boolean showCod = order.isCod()
                && "OUT_FOR_DELIVERY".equals(order.getOrderStatus())
                && "PENDING".equals(order.getPaymentStatus());
        layoutCod.setVisibility(showCod ? View.VISIBLE : View.GONE);

        // Update status button
        String nextStatus = getNextStatus(order.getOrderStatus());
        if (nextStatus != null) {
            btnUpdateStatus.setVisibility(View.VISIBLE);
            btnUpdateStatus.setText("Mark as " + nextStatus.replace("_", " "));
            btnUpdateStatus.setOnClickListener(v -> confirmStatusUpdate(nextStatus));
        } else {
            btnUpdateStatus.setVisibility(View.GONE);
        }

        btnCallCustomer.setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_DIAL,
                        Uri.parse("tel:" + order.getCustomerPhone()))));

        btnNavigate.setOnClickListener(v -> {
            Intent navIntent = new Intent(DeliveryDetailActivity.this,
                    NavigationActivity.class);
            navIntent.putExtra(Constants.EXTRA_ORDER_ID,
                    order.getId());
            startActivity(navIntent);
        });

        btnConfirmCod.setOnClickListener(v -> confirmCodPayment());
    }

    private String getNextStatus(String current) {
        return switch (current) {
            case "ASSIGNED"        -> "PICKED_UP";
            case "PICKED_UP"       -> "OUT_FOR_DELIVERY";
            case "OUT_FOR_DELIVERY"-> "DELIVERED";
            default                -> null;
        };
    }

    private void confirmStatusUpdate(String newStatus) {
        new AlertDialog.Builder(this)
                .setTitle("Update Status")
                .setMessage("Mark order as " + newStatus.replace("_", " ") + "?")
                .setPositiveButton("Confirm", (d, w) -> updateStatus(newStatus))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateStatus(String newStatus) {
        Map<String, String> body = new HashMap<>();
        body.put("status", newStatus);
        body.put("updatedBy", String.valueOf(prefs.getUserId()));

        apiService.updateOrderStatus(orderId, body).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiResponse<OrderResponse>> call,
                                              Response<ApiResponse<OrderResponse>> resp) {
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    order = resp.body().getData();
                    bindOrder();
                    Toast.makeText(DeliveryDetailActivity.this,
                            "Status updated to " + newStatus.replace("_", " "),
                            Toast.LENGTH_SHORT).show();
                    if ("DELIVERED".equals(newStatus)) finish();
                } else {
                    Toast.makeText(DeliveryDetailActivity.this,
                            "Update failed", Toast.LENGTH_SHORT).show();
                }
            }
            @Override public void onFailure(Call<ApiResponse<OrderResponse>> c, Throwable t) {
                Toast.makeText(DeliveryDetailActivity.this, "Network error", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void confirmCodPayment() {
        Intent intent = new Intent(this, CodConfirmActivity.class);
        intent.putExtra(Constants.EXTRA_ORDER_ID, orderId);
        intent.putExtra(Constants.EXTRA_AMOUNT, order.getTotalAmount());
        intent.putExtra(Constants.EXTRA_ORDER_NUMBER, order.getOrderNumber());
        startActivity(intent);
    }
}
