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
import com.example.smartfarm.model.AlarmRule;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.HashMap;
import java.util.Map;

/**
 * 阈值预警规则列表适配器：开关直接启停规则，点击整行弹出编辑对话框。
 */
public class RuleAdapter extends ListAdapter<AlarmRule, RuleAdapter.Holder> {

    public interface Listener {
        void onToggle(AlarmRule rule, boolean enabled);

        void onEdit(AlarmRule rule);
    }

    private final Listener listener;
    private final Map<String, String> deviceNames = new HashMap<>();

    private static final DiffUtil.ItemCallback<AlarmRule> DIFF =
            new DiffUtil.ItemCallback<AlarmRule>() {
                @Override
                public boolean areItemsTheSame(@NonNull AlarmRule a, @NonNull AlarmRule b) {
                    return a == b || (a.getId() != null && a.getId().equals(b.getId()));
                }

                @Override
                public boolean areContentsTheSame(@NonNull AlarmRule a, @NonNull AlarmRule b) {
                    return a.isEnabled() == b.isEnabled()
                            && a.isAutoLink() == b.isAutoLink()
                            && a.getLow() == b.getLow()
                            && a.getHigh() == b.getHigh()
                            && a.getLinkValue() == b.getLinkValue()
                            && (a.getLinkDeviceId() == null ? b.getLinkDeviceId() == null
                            : a.getLinkDeviceId().equals(b.getLinkDeviceId()));
                }
            };

    public RuleAdapter(Listener listener) {
        super(DIFF);
        this.listener = listener;
    }

    public void setDeviceNames(Map<String, String> names) {
        deviceNames.clear();
        if (names != null) {
            deviceNames.putAll(names);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_rule, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        AlarmRule item = getItem(position);
        Context ctx = holder.itemView.getContext();
        String metric = item.getMetric();

        holder.ivIcon.setBackgroundResource(MetricMeta.iconBgRes(metric));
        holder.ivIcon.setImageResource(MetricMeta.iconRes(metric));
        holder.ivIcon.setImageTintList(ColorStateList.valueOf(
                ContextCompat.getColor(ctx, MetricMeta.tintRes(metric))));
        holder.tvName.setText(item.getName());
        holder.tvRange.setText(ctx.getString(R.string.rule_range,
                AlarmRule.trim(item.getLow()), AlarmRule.trim(item.getHigh()),
                item.getUnit() == null ? "" : item.getUnit()));

        boolean linked = item.isAutoLink() && item.getLinkDeviceId() != null
                && !item.getLinkDeviceId().isEmpty();
        if (linked) {
            String name = deviceNames.get(item.getLinkDeviceId());
            if (name == null) {
                name = item.getLinkDeviceId();
            }
            holder.tvLink.setText(ctx.getString(R.string.rule_link_target, name, item.getLinkValue()));
            holder.tvLink.setTextColor(ContextCompat.getColor(ctx, R.color.brand));
        } else {
            holder.tvLink.setText(R.string.rule_no_link);
            holder.tvLink.setTextColor(ContextCompat.getColor(ctx, R.color.textHint));
        }

        holder.tvState.setText(item.isEnabled() ? R.string.rule_enabled : R.string.rule_disabled);
        holder.tvState.setTextColor(ContextCompat.getColor(ctx,
                item.isEnabled() ? R.color.brand : R.color.textHint));

        holder.swRule.setOnCheckedChangeListener(null);
        holder.swRule.setChecked(item.isEnabled());
        holder.swRule.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (listener != null) {
                listener.onToggle(item, isChecked);
            }
        });
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEdit(item);
            }
        });
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final TextView tvName;
        final TextView tvRange;
        final TextView tvLink;
        final SwitchMaterial swRule;
        final TextView tvState;

        Holder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_rule_icon);
            tvName = itemView.findViewById(R.id.tv_rule_name);
            tvRange = itemView.findViewById(R.id.tv_rule_range);
            tvLink = itemView.findViewById(R.id.tv_rule_link);
            swRule = itemView.findViewById(R.id.sw_rule);
            tvState = itemView.findViewById(R.id.tv_rule_state);
        }
    }
}
