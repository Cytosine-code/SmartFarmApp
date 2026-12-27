package com.example.smartfarm.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartfarm.R;
import com.example.smartfarm.model.SensorDevice;

import java.util.Objects;

/**
 * 环境监测页的传感器列表适配器（RecyclerView + ListAdapter + DiffUtil）。
 */
public class SensorAdapter extends ListAdapter<SensorDevice, SensorAdapter.Holder> {

    private static final DiffUtil.ItemCallback<SensorDevice> DIFF =
            new DiffUtil.ItemCallback<SensorDevice>() {
                @Override
                public boolean areItemsTheSame(@NonNull SensorDevice a, @NonNull SensorDevice b) {
                    return Objects.equals(a.getId(), b.getId());
                }

                @Override
                public boolean areContentsTheSame(@NonNull SensorDevice a, @NonNull SensorDevice b) {
                    return a.isOnline() == b.isOnline()
                            && a.getValue() == b.getValue()
                            && Objects.equals(a.getMetric(), b.getMetric());
                }
            };

    public SensorAdapter() {
        super(DIFF);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_sensor, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        SensorDevice item = getItem(position);
        Context ctx = holder.itemView.getContext();
        String metric = item.getMetric();

        holder.ivIcon.setBackgroundResource(MetricMeta.iconBgRes(metric));
        holder.ivIcon.setImageResource(MetricMeta.iconRes(metric));
        holder.ivIcon.setImageTintList(ColorStateList.valueOf(
                ContextCompat.getColor(ctx, MetricMeta.tintRes(metric))));
        holder.tvName.setText(item.getName());
        holder.tvLocation.setText(item.getLocation());
        holder.tvValue.setText(String.format("%s %s",
                MetricMeta.format(metric, item.getValue()), MetricMeta.unit(metric)));
        holder.tvState.setText(item.isOnline() ? R.string.device_online : R.string.device_offline);
        holder.tvState.setTextColor(ContextCompat.getColor(ctx,
                item.isOnline() ? R.color.success : R.color.offline));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final TextView tvName;
        final TextView tvLocation;
        final TextView tvValue;
        final TextView tvState;

        Holder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_sensor_icon);
            tvName = itemView.findViewById(R.id.tv_sensor_name);
            tvLocation = itemView.findViewById(R.id.tv_sensor_location);
            tvValue = itemView.findViewById(R.id.tv_sensor_value);
            tvState = itemView.findViewById(R.id.tv_sensor_state);
        }
    }
}
