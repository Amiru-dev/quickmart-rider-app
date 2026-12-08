package com.sparkflow.quickmart.rider.ui.notifications;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.sparkflow.quickmart.rider.R;
import com.sparkflow.quickmart.rider.data.api.ApiClient;
import com.sparkflow.quickmart.rider.data.api.ApiService;
import com.sparkflow.quickmart.rider.data.model.ApiResponse;
import com.sparkflow.quickmart.rider.data.model.NotificationResponse;
import com.sparkflow.quickmart.rider.data.preferences.PreferenceManager;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificationsActivity extends AppCompatActivity {

    private RecyclerView rvNotifications;
    private SwipeRefreshLayout swipeRefresh;
    private TextView tvEmpty;
    private NotifAdapter adapter;
    private List<NotificationResponse> notifications = new ArrayList<>();

    private ApiService apiService;
    private PreferenceManager prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        apiService = ApiClient.getApiService();
        prefs = PreferenceManager.getInstance(this);

        rvNotifications = findViewById(R.id.rv_notifications);
        swipeRefresh = findViewById(R.id.swipe_refresh);
        tvEmpty = findViewById(R.id.tv_empty);

        adapter = new NotifAdapter(notifications);
        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        rvNotifications.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(this::loadNotifications);
        swipeRefresh.setColorSchemeResources(R.color.color_primary);

        findViewById(R.id.iv_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_mark_all_read).setOnClickListener(v -> markAllRead());

        loadNotifications();
    }

    private void loadNotifications() {
        long userId = prefs.getUserId();
        apiService.getNotifications(userId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<List<NotificationResponse>>> call,
                                   Response<ApiResponse<List<NotificationResponse>>> resp) {
                swipeRefresh.setRefreshing(false);
                if (resp.isSuccessful() && resp.body() != null && resp.body().isSuccess()) {
                    notifications.clear();
                    List<NotificationResponse> data = resp.body().getData();
                    if (data != null) notifications.addAll(data);
                    adapter.notifyDataSetChanged();
                    tvEmpty.setVisibility(notifications.isEmpty() ? View.VISIBLE : View.GONE);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<NotificationResponse>>> c, Throwable t) {
                swipeRefresh.setRefreshing(false);
            }
        });
    }

    private void markAllRead() {
        apiService.markAllRead(prefs.getUserId()).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> c, Response<ApiResponse<Void>> r) {
                loadNotifications();
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> c, Throwable t) {
            }
        });
    }

    // ── Inner adapter ─────────────────────────────────────────────────────────
    static class NotifAdapter extends RecyclerView.Adapter<NotifAdapter.VH> {
        private final List<NotificationResponse> list;

        NotifAdapter(List<NotificationResponse> list) {
            this.list = list;
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_notification, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int pos) {
            NotificationResponse n = list.get(pos);
            h.tvTitle.setText(n.getTitle());
            h.tvMessage.setText(n.getMessage());
            h.tvTime.setText(n.getCreatedAt() != null ? n.getCreatedAt().substring(0, 16) : "");
            h.tvType.setText(n.getType());
            h.itemView.setAlpha(n.isRead() ? 0.7f : 1f);
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvTitle, tvMessage, tvTime, tvType;

            VH(View v) {
                super(v);
                tvTitle = v.findViewById(R.id.tv_title);
                tvMessage = v.findViewById(R.id.tv_message);
                tvTime = v.findViewById(R.id.tv_time);
                tvType = v.findViewById(R.id.tv_type);
            }
        }
    }
}
